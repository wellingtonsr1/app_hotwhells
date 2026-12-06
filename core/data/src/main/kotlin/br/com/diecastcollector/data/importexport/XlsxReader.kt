package br.com.diecastcollector.data.importexport

import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.StringReader
import java.util.zip.ZipException
import java.util.zip.ZipInputStream
import javax.xml.parsers.DocumentBuilderFactory
import org.w3c.dom.Document
import org.w3c.dom.Element
import org.w3c.dom.Node
import org.xml.sax.InputSource

/** Resultado da leitura de um XLSX: a primeira aba convertida em CSV e o que foi ignorado. */
public data class XlsxReadResult(
    val csv: String,
    val ignoredSheetCount: Int,
    val warnings: List<String>,
)

/**
 * Recusa de arquivo da importação de planilha (E011–E014).
 *
 * O código é o prefixo da mensagem e o texto é fixo: nunca contém caminho, nome de entrada,
 * parte interna, URI, hash ou trecho do conteúdo (FR-1211, III.8).
 */
public enum class FileFailure(public val code: String, public val message: String) {
    /** DTD/entidade em qualquer parte XML/`.rels`, inclusive comentário ou CDATA (D-01). */
    DTD("E011", "E011: pacote XLSX com DTD ou entidade não é aceito."),

    /** Compactado acima do teto, entradas demais ou bytes descompactados acima do teto (D-03). */
    LIMIT("E012", "E012: pacote XLSX acima do limite de tamanho."),

    /** ZIP inválido/truncado, entrada corrompida ou arquivo que não é pacote (D-05). */
    PACKAGE("E013", "E013: pacote XLSX inválido ou truncado."),

    /** XML malformado ou profundidade acima do limite (D-12). */
    STRUCTURE("E014", "E014: planilha XLSX com estrutura inválida."),
}

/**
 * Política de limites da leitura de XLSX (data-model §1).
 *
 * Interna e não persistida: [PRODUCTION] é fixa para o aplicativo e os testes injetam valores
 * reduzidos para provar as bordas sem alocar o limite real (R-10).
 */
internal data class XlsxLimits(
    val maxCompressedBytes: Long,
    val maxEntries: Int,
    val maxEntryBytes: Long,
    val maxTotalBytes: Long,
    val maxDepth: Int,
) {
    init {
        require(maxEntries > 0) { "maxEntries deve ser positivo" }
        require(maxEntryBytes > 0) { "maxEntryBytes deve ser positivo" }
        require(maxTotalBytes >= maxEntryBytes) { "maxTotalBytes deve cobrir uma entrada" }
        require(maxCompressedBytes > 0) { "maxCompressedBytes deve ser positivo" }
        require(maxDepth > 0) { "maxDepth deve ser positivo" }
    }

    companion object {
        val PRODUCTION: XlsxLimits = XlsxLimits(
            maxCompressedBytes = XlsxReader.MAX_COMPRESSED_BYTES,
            maxEntries = 512,
            maxEntryBytes = 32L * 1024 * 1024,
            maxTotalBytes = 96L * 1024 * 1024,
            maxDepth = 256,
        )
    }
}

/**
 * Leitor XLSX do contrato de importação (T112, FR-134–FR-139) endurecido pela feature 014.
 *
 * Abre o pacote OOXML (ZIP) e lê **apenas a primeira aba**, convertendo-a em CSV para
 * reaproveitar o mesmo pipeline de validação do CSV. Abas adicionais são ignoradas e
 * reportadas como aviso. A leitura é em fluxo com contador real de entradas e de bytes:
 * o `size` declarado pelo ZIP nunca decide, e nada é extraído para disco.
 *
 * Antes de qualquer parse, cada parte `.xml`/`.rels` é inspecionada por texto em busca de
 * `<!DOCTYPE`/`<!ENTITY` (E011) e a profundidade é contada (E014). O parser ainda é
 * endurecido como defesa em profundidade, mas a garantia portátil é a inspeção textual.
 */
public object XlsxReader {

    /** Limite do arquivo compactado (20 MB), aplicado antes de ler o pacote inteiro (FR-1228). */
    public const val MAX_COMPRESSED_BYTES: Long = 20L * 1024 * 1024

    private const val BUFFER_SIZE = 32 * 1024
    private val SHEET_PATTERN = Regex("""xl/worksheets/sheet(\d+)\.xml""")

    public fun toCsv(bytes: ByteArray): XlsxReadResult = toCsv(bytes, XlsxLimits.PRODUCTION)

    /** Sobrecarga usada pelos testes para injetar limites reduzidos (R-10). */
    internal fun toCsv(bytes: ByteArray, limits: XlsxLimits): XlsxReadResult {
        if (bytes.size.toLong() > limits.maxCompressedBytes) refuse(FileFailure.LIMIT)

        val entries = readEntries(bytes, limits)
        val sheets = entries
            .filter { SHEET_PATTERN.matches(it.name) }
            .sortedBy { SHEET_PATTERN.matchEntire(it.name)?.groupValues?.get(1)?.toIntOrNull() ?: 0 }
        if (sheets.isEmpty()) throw CsvFormatException("Planilha XLSX sem aba de dados.")

        // Ordem de verificação (D-16): bytes/entradas já foram contados; agora DTD antes do parse.
        entries.filter { isXmlPart(it.name) }.forEach { inspectDtdAndEntities(it.bytes) }
        entries.filter { isXmlPart(it.name) }.forEach { guardDepth(it.bytes, limits.maxDepth) }

        val sharedStrings = entries
            .firstOrNull { it.name == "xl/sharedStrings.xml" }
            ?.let { parseSharedStrings(it.bytes) }
            .orEmpty()
        val rows = parseSheet(sheets.first().bytes, sharedStrings)

        val ignored = sheets.size - 1
        val warnings = if (ignored > 0) listOf("Abas adicionais ignoradas: $ignored") else emptyList()
        return XlsxReadResult(csv = toCsvText(rows), ignoredSheetCount = ignored, warnings = warnings)
    }

    private data class Entry(val name: String, val bytes: ByteArray)

    /**
     * Lê o ZIP em fluxo, contando cada `nextEntry` (inclusive diretório) e cada byte real.
     * ZIP inválido/truncado ou entrada corrompida vira E013, sem interpolar o nome da entrada.
     */
    private fun readEntries(bytes: ByteArray, limits: XlsxLimits): List<Entry> {
        if (bytes.size < 4 ||
            bytes[0] != 'P'.code.toByte() ||
            bytes[1] != 'K'.code.toByte()
        ) {
            refuse(FileFailure.PACKAGE)
        }

        val result = ArrayList<Entry>()
        var totalBytes = 0L
        try {
            ZipInputStream(ByteArrayInputStream(bytes)).use { zip ->
                var entryCount = 0
                while (true) {
                    val entry = zip.nextEntry ?: break
                    entryCount++
                    if (entryCount > limits.maxEntries) refuse(FileFailure.LIMIT)
                    if (entry.isDirectory) {
                        zip.closeEntry()
                        continue
                    }

                    val entryBytes = readEntryBytes(zip, limits, entryBytesAlreadyRead = totalBytes)
                    totalBytes += entryBytes.size
                    result += Entry(entry.name, entryBytes)
                    zip.closeEntry()
                }
            }
        } catch (failure: CsvFormatException) {
            throw failure
        } catch (corrupted: ZipException) {
            refuse(FileFailure.PACKAGE)
        } catch (truncated: IOException) {
            refuse(FileFailure.PACKAGE)
        } catch (invalid: RuntimeException) {
            refuse(FileFailure.PACKAGE)
        }
        return result
    }

    private fun readEntryBytes(zip: ZipInputStream, limits: XlsxLimits, entryBytesAlreadyRead: Long): ByteArray {
        val output = ByteArrayOutputStream()
        val buffer = ByteArray(BUFFER_SIZE)
        var entryBytes = 0L
        while (true) {
            val read = zip.read(buffer)
            if (read < 0) break
            if (read == 0) continue
            entryBytes += read
            if (entryBytes > limits.maxEntryBytes) refuse(FileFailure.LIMIT)
            if (entryBytesAlreadyRead + entryBytes > limits.maxTotalBytes) refuse(FileFailure.LIMIT)
            output.write(buffer, 0, read)
        }
        return output.toByteArray()
    }

    private fun isXmlPart(name: String): Boolean =
        name.endsWith(".xml", ignoreCase = true) || name.endsWith(".rels", ignoreCase = true)

    /**
     * Reconhece `<!` seguido de espaços opcionais e de `DOCTYPE`/`ENTITY`, sem diferenciar
     * caixa. É fail closed: vale também dentro de comentário e CDATA (D-18). A palavra solta
     * no texto da célula não tem `<!` e é aceita.
     */
    private fun inspectDtdAndEntities(bytes: ByteArray) {
        val text = String(bytes, Charsets.ISO_8859_1)
        var index = 0
        while (index < text.length) {
            val open = text.indexOf('<', index)
            if (open < 0 || open + 1 >= text.length) return
            if (text[open + 1] != '!') {
                index = open + 1
                continue
            }
            var cursor = open + 2
            while (cursor < text.length && isXmlSpace(text[cursor])) cursor++
            if (text.startsWith("DOCTYPE", cursor, ignoreCase = true) ||
                text.startsWith("ENTITY", cursor, ignoreCase = true)
            ) {
                refuse(FileFailure.DTD)
            }
            index = open + 2
        }
    }

    private fun isXmlSpace(char: Char): Boolean =
        char == ' ' || char == '\t' || char == '\r' || char == '\n'

    /** Conta a profundidade de elementos ignorando comentário, CDATA e instrução de processamento. */
    private fun guardDepth(bytes: ByteArray, maxDepth: Int) {
        val text = String(bytes, Charsets.UTF_8)
        var depth = 0
        var index = 0
        while (index < text.length) {
            if (text[index] != '<') {
                index++
                continue
            }
            when {
                text.startsWith("<!--", index) -> index = skipUntil(text, index + 4, "-->")
                text.startsWith("<![CDATA[", index) -> index = skipUntil(text, index + 9, "]]>")
                text.startsWith("<?", index) -> index = skipUntil(text, index + 2, "?>")
                text.startsWith("<!", index) -> {
                    val end = text.indexOf('>', index + 2)
                    if (end < 0) refuse(FileFailure.STRUCTURE)
                    index = end + 1
                }
                text.startsWith("</", index) -> {
                    val end = text.indexOf('>', index + 2)
                    if (end < 0) refuse(FileFailure.STRUCTURE)
                    depth--
                    if (depth < 0) refuse(FileFailure.STRUCTURE)
                    index = end + 1
                }
                else -> {
                    val nameStart = text.getOrNull(index + 1)
                    if (nameStart == null || !isNameStart(nameStart)) refuse(FileFailure.STRUCTURE)
                    val end = findTagEnd(text, index)
                    val selfClosing = end > index + 1 && text[end - 1] == '/'
                    if (!selfClosing) {
                        depth++
                        if (depth > maxDepth) refuse(FileFailure.STRUCTURE)
                    }
                    index = end + 1
                }
            }
        }
        if (depth != 0) refuse(FileFailure.STRUCTURE)
    }

    private fun isNameStart(char: Char): Boolean =
        char.isLetter() || char == '_' || char == ':'

    private fun skipUntil(text: String, from: Int, terminator: String): Int {
        val end = text.indexOf(terminator, from)
        if (end < 0) refuse(FileFailure.STRUCTURE)
        return end + terminator.length
    }

    /** Fim da tag `>`, respeitando valores entre aspas. */
    private fun findTagEnd(text: String, open: Int): Int {
        var quote: Char? = null
        var index = open + 1
        while (index < text.length) {
            val char = text[index]
            when {
                quote != null -> if (char == quote) quote = null
                char == '"' || char == '\'' -> quote = char
                char == '>' -> return index
            }
            index++
        }
        refuse(FileFailure.STRUCTURE)
    }

    private fun parseSharedStrings(bytes: ByteArray): List<String> {
        val document = newDocument(bytes)
        val nodes = document.getElementsByTagName("si")
        return buildList(nodes.length) {
            for (index in 0 until nodes.length) {
                add(collectText(nodes.item(index)))
            }
        }
    }

    private fun parseSheet(bytes: ByteArray, sharedStrings: List<String>): List<List<String>> {
        val document = newDocument(bytes)
        val rowNodes = document.getElementsByTagName("row")
        val rows = ArrayList<List<String>>()

        for (rowIndex in 0 until rowNodes.length) {
            val rowElement = rowNodes.item(rowIndex) as? Element ?: continue
            val cells = sortedMapOf<Int, String>()
            for (cell in rowElement.childElements()) {
                if (cell.tagName != "c") continue
                val column = columnIndex(cell.getAttribute("r"))
                val value = when (cell.getAttribute("t")) {
                    "s" -> sharedStrings.getOrNull(childText(cell, "v")?.toIntOrNull() ?: -1).orEmpty()
                    "inlineStr" -> childElement(cell, "is")?.let(::collectText).orEmpty()
                    else -> childText(cell, "v").orEmpty()
                }
                cells[column] = value
            }
            if (cells.isEmpty()) continue
            val width = (cells.keys.maxOrNull() ?: 0) + 1
            rows.add(List(width) { cells[it].orEmpty() })
        }
        return rows
    }

    private fun newDocument(bytes: ByteArray): Document {
        val factory = DocumentBuilderFactory.newInstance().apply {
            isNamespaceAware = false
            runCatching { isExpandEntityReferences = false }
            runCatching { isXIncludeAware = false }
            trySetFeature("http://apache.org/xml/features/disallow-doctype-decl", true)
            trySetFeature("http://xml.org/sax/features/external-general-entities", false)
            trySetFeature("http://xml.org/sax/features/external-parameter-entities", false)
            trySetFeature("http://apache.org/xml/features/nonvalidating/load-external-dtd", false)
        }
        val builder = factory.newDocumentBuilder().apply {
            setEntityResolver { _, _ -> InputSource(StringReader("")) }
        }
        return try {
            builder.parse(ByteArrayInputStream(bytes))
        } catch (failure: Exception) {
            refuse(FileFailure.STRUCTURE)
        }
    }

    private fun DocumentBuilderFactory.trySetFeature(name: String, value: Boolean) {
        runCatching { setFeature(name, value) }
    }

    private fun toCsvText(rows: List<List<String>>): String {
        if (rows.isEmpty()) throw CsvFormatException("Planilha XLSX sem linhas.")
        val builder = StringBuilder()
        rows.forEach { row ->
            builder.append(row.joinToString(",") { escapeCsv(it) }).append('\n')
        }
        return builder.toString()
    }

    private fun escapeCsv(value: String): String {
        val needsQuoting = value.any { it == ',' || it == '"' || it == '\n' || it == '\r' }
        if (!needsQuoting) return value
        return "\"" + value.replace("\"", "\"\"") + "\""
    }

    private fun columnIndex(reference: String): Int {
        var column = 0
        var index = 0
        while (index < reference.length && reference[index].isLetter()) {
            column = column * 26 + (reference[index].uppercaseChar() - 'A' + 1)
            index++
        }
        return if (column == 0) 0 else column - 1
    }

    private fun Element.childElements(): List<Element> {
        val result = ArrayList<Element>()
        val children = childNodes
        for (index in 0 until children.length) {
            (children.item(index) as? Element)?.let(result::add)
        }
        return result
    }

    private fun childElement(parent: Element, name: String): Element? {
        val children = parent.childNodes
        for (index in 0 until children.length) {
            val node = children.item(index)
            if (node is Element && node.tagName == name) return node
        }
        return null
    }

    private fun childText(parent: Element, name: String): String? =
        childElement(parent, name)?.textContent

    /** Texto do DOM entregue como está: rich text concatena os `t` na ordem, sem segunda decodificação. */
    private fun collectText(node: Node): String {
        if (node is Element && node.tagName == "t") return node.textContent.orEmpty()
        val builder = StringBuilder()
        val children = node.childNodes
        for (index in 0 until children.length) {
            val child = children.item(index)
            if (child is Element) builder.append(collectText(child))
        }
        return builder.toString()
    }

    private fun refuse(failure: FileFailure): Nothing =
        throw CsvFormatException(failure.message)
}
