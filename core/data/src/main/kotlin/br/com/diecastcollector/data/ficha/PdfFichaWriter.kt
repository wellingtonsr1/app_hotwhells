package br.com.diecastcollector.data.ficha

import br.com.diecastcollector.data.label.ZxingQrEncoder
import br.com.diecastcollector.domain.label.QrEncoder
import br.com.diecastcollector.domain.model.FichaContent
import br.com.diecastcollector.domain.model.FichaPhoto
import java.io.ByteArrayOutputStream
import java.time.ZoneId
import java.util.Locale
import java.util.zip.Deflater

/**
 * PDF 1.4 da ficha do exemplar (spec 037, T016, R-003, contrato `ficha-format.md`).
 *
 * Escrito em Kotlin puro, como `PdfReportWriter` e `PdfLabelWriter`: texto Helvetica
 * WinAnsi, QR vetorial módulo a módulo e fotos JPEG embutidas via `/DCTDecode` com os
 * bytes originais do carregador. A4 retrato 595×842 pt, margem 36 pt.
 *
 * O escritor só recebe o [FichaContent] já confirmado: não consulta banco e não decide
 * privacidade. Foto ausente/ilegível devolve `null` no carregador e é omitida.
 */
public class PdfFichaWriter(
    private val qrEncoder: QrEncoder = ZxingQrEncoder(),
    private val zone: ZoneId = ZoneId.systemDefault(),
) {

    private class EmbeddedImage(
        val id: Int,
        val name: String,
        val bytes: ByteArray,
        val width: Int,
        val height: Int,
    )

    private class PageBody {
        val content = StringBuilder()
        val images = mutableListOf<EmbeddedImage>()
    }

    private var pages = mutableListOf<PageBody>()
    private var current = PageBody()
    private var y = BODY_TOP
    private var imageCounter = 0

    /** Gera o PDF completo. [photoLoader] recebe o caminho relativo da foto. */
    public fun write(
        content: FichaContent,
        photoLoader: (String) -> ByteArray? = { null },
    ): ByteArray {
        pages = mutableListOf()
        current = PageBody()
        y = BODY_TOP
        imageCounter = 0

        drawIdentification(content)
        drawPhotos(content, photoLoader)
        drawCondition(content)
        drawOptional(content)
        drawQr(content)

        pages.add(current)
        return assemble(content, pages)
    }

    // ---- Blocos do documento --------------------------------------------------------

    private fun drawIdentification(content: FichaContent) {
        drawSectionTitle(FichaTexts.SECTION_IDENTIFICATION)
        FichaTexts.identificationRows(content).forEach { (label, value) ->
            drawRow(label, value)
        }
    }

    private fun drawPhotos(content: FichaContent, photoLoader: (String) -> ByteArray?) {
        val loaded = content.photos.mapNotNull { photo ->
            val bytes = runCatching { photoLoader(photo.path) }.getOrNull()
            if (bytes == null || bytes.isEmpty()) null else photo to bytes
        }
        if (loaded.isEmpty()) return
        drawSectionTitle(FichaTexts.SECTION_PHOTOS)
        loaded.forEach { (photo, bytes) ->
            drawPhoto(photo, bytes)
        }
    }

    private fun drawPhoto(photo: FichaPhoto, bytes: ByteArray) {
        val dimensions = jpegDimensions(bytes)
            ?: dimensionsOrFallback(photo.width, photo.height)
        val ratio = dimensions.first.toFloat() / dimensions.second.toFloat().coerceAtLeast(1f)
        val maxWidth = USABLE_WIDTH
        val maxHeight = PHOTO_MAX_HEIGHT
        var drawWidth = maxWidth
        var drawHeight = drawWidth / ratio
        if (drawHeight > maxHeight) {
            drawHeight = maxHeight
            drawWidth = drawHeight * ratio
        }
        val usableHeight = BODY_BOTTOM - BODY_TOP
        if (drawHeight > usableHeight) {
            drawHeight = usableHeight
            drawWidth = drawHeight * ratio
        }
        val labelHeight = 14f
        val needed = labelHeight + drawHeight + 14f
        ensureSpace(needed)

        drawText(
            text = FichaTexts.angleLabel(photo.angle),
            x = MARGIN,
            top = y,
            size = 9f,
            bold = false,
        )
        y += labelHeight

        imageCounter++
        val image = EmbeddedImage(
            id = imageCounter,
            name = "Im$imageCounter",
            bytes = bytes,
            width = dimensions.first,
            height = dimensions.second,
        )
        current.images.add(image)
        val left = MARGIN
        val bottom = PAGE_HEIGHT - (y + drawHeight)
        current.content.append("q ")
            .append(fmt(drawWidth)).append(" 0 0 ")
            .append(fmt(drawHeight)).append(' ')
            .append(fmt(left)).append(' ').append(fmt(bottom))
            .append(" cm /").append(image.name).append(" Do Q\n")
        y += drawHeight + 14f
    }

    private fun drawCondition(content: FichaContent) {
        drawSectionTitle(FichaTexts.SECTION_CONDITION)
        FichaTexts.conditionRows(content).forEach { (label, value) -> drawRow(label, value) }
    }

    private fun drawOptional(content: FichaContent) {
        val rows = FichaTexts.optionalRows(content)
        if (rows.isEmpty()) return
        drawSectionTitle(FichaTexts.SECTION_OPTIONAL)
        rows.forEach { (label, value) -> drawRow(label, value) }
    }

    private fun drawQr(content: FichaContent) {
        val matrix = qrEncoder.encode(content.qrPayload, 1)
        val side = QR_SIDE
        val needed = side + 30f
        ensureSpace(needed)
        val module = side / matrix.size
        val top = y
        current.content.append("q 0 g\n")
        for (linha in 0 until matrix.size) {
            val bottom = PAGE_HEIGHT - (top + (linha + 1) * module)
            for (coluna in 0 until matrix.size) {
                if (!matrix.isDark(coluna, linha)) continue
                val x = MARGIN + coluna * module
                current.content.append(fmt(x)).append(' ').append(fmt(bottom)).append(' ')
                    .append(fmt(module)).append(' ').append(fmt(module)).append(" re f\n")
            }
        }
        current.content.append("Q\n")
        y = top + side + 4f
        drawText(
            text = content.internalCode,
            x = MARGIN,
            top = y,
            size = 10f,
            bold = true,
        )
        y += 16f
    }

    // ---- Desenho de texto -----------------------------------------------------------

    private fun drawSectionTitle(text: String) {
        ensureSpace(26f)
        y += 12f
        drawText(text, MARGIN, y, size = 13f, bold = true)
        y += 20f
    }

    private fun drawRow(label: String, value: String) {
        val line = "$label: $value"
        val size = 10.5f
        val maxChars = ((USABLE_WIDTH / (size * CHAR_WIDTH_FACTOR)).toInt()).coerceAtLeast(10)
        val lines = wrap(line, maxChars)
        ensureSpace(lines.size * LINE_HEIGHT + 2f)
        lines.forEach { part ->
            drawText(part, MARGIN, y, size, bold = false)
            y += LINE_HEIGHT
        }
        y += 2f
    }

    private fun drawText(
        text: String,
        x: Float,
        top: Float,
        size: Float,
        bold: Boolean,
    ) {
        val font = if (bold) "F2" else "F1"
        val baseline = PAGE_HEIGHT - (top + size)
        current.content.append("BT /").append(font).append(' ').append(fmt(size))
            .append(" Tf 1 0 0 1 ").append(fmt(x)).append(' ').append(fmt(baseline))
            .append(" Tm (").append(escape(text)).append(") Tj ET\n")
    }

    private fun ensureSpace(needed: Float) {
        if (y + needed > BODY_BOTTOM) {
            pages.add(current)
            current = PageBody()
            y = BODY_TOP
        }
    }

    private fun wrap(text: String, maxChars: Int): List<String> {
        val out = mutableListOf<String>()
        text.split('\n').forEach { paragraph ->
            if (paragraph.isEmpty()) {
                out.add("")
                return@forEach
            }
            var rest = paragraph
            while (rest.length > maxChars) {
                var cut = rest.lastIndexOf(' ', maxChars)
                if (cut <= 0) cut = maxChars
                out.add(rest.substring(0, cut).trimEnd())
                rest = rest.substring(cut).trimStart()
            }
            out.add(rest)
        }
        return out.ifEmpty { listOf("") }
    }

    // ---- Montagem do arquivo PDF ----------------------------------------------------

    private fun assemble(content: FichaContent, pages: List<PageBody>): ByteArray {
        val pageCount = pages.size
        val firstPageObj = 5
        val firstImageObj = firstPageObj + pageCount * 2
        var nextImageObj = firstImageObj
        val imageObjIds = mutableMapOf<Int, Int>()
        pages.forEach { page ->
            page.images.forEach { image -> imageObjIds[image.id] = nextImageObj++ }
        }
        val infoObjId = nextImageObj

        val objects = ArrayList<ByteArray>()
        objects.add("<< /Type /Catalog /Pages 2 0 R >>".toIso())
        val kids = (0 until pageCount).joinToString(" ") { "${firstPageObj + it * 2} 0 R" }
        objects.add("<< /Type /Pages /Kids [$kids] /Count $pageCount >>".toIso())
        objects.add("<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica /Encoding /WinAnsiEncoding >>".toIso())
        objects.add("<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica-Bold /Encoding /WinAnsiEncoding >>".toIso())

        pages.forEachIndexed { index, page ->
            val contentId = firstPageObj + index * 2 + 1
            val xobjects = if (page.images.isEmpty()) {
                ""
            } else {
                " /XObject << " + page.images.joinToString(" ") { image ->
                    "/${image.name} ${imageObjIds.getValue(image.id)} 0 R"
                } + " >>"
            }
            objects.add(
                ("<< /Type /Page /Parent 2 0 R /MediaBox [0 0 ${fmt(PAGE_WIDTH)} ${fmt(PAGE_HEIGHT)}] " +
                    "/Resources << /Font << /F1 3 0 R /F2 4 0 R >>$xobjects >> " +
                    "/Contents $contentId 0 R >>").toIso(),
            )
            val stream = buildPageContent(content, page, index + 1, pageCount)
            objects.add(compress(stream))
        }

        // Imagens na mesma ordem em que os números de objeto foram atribuídos.
        pages.forEach { page ->
            page.images.forEach { image ->
                objects.add(
                    ("<< /Type /XObject /Subtype /Image /Width ${image.width} /Height ${image.height} " +
                        "/ColorSpace /DeviceRGB /BitsPerComponent 8 /Filter /DCTDecode " +
                        "/Length ${image.bytes.size} >>\nstream\n").toIso() +
                        image.bytes +
                        "\nendstream".toIso(),
                )
            }
        }

        val title = escape("Ficha ${content.internalCode}")
        val producer = escape(content.appName)
        objects.add(
            "<< /Title ($title) /Producer ($producer) >>".toIso(),
        )

        val output = ByteArrayOutputStream()
        output.write("%PDF-1.4\n".toIso())
        val offsets = IntArray(objects.size)
        objects.forEachIndexed { index, body ->
            offsets[index] = output.size()
            output.write("${index + 1} 0 obj\n".toIso())
            output.write(body)
            output.write("\nendobj\n".toIso())
        }
        val xrefOffset = output.size()
        val total = objects.size + 1
        output.write("xref\n0 $total\n".toIso())
        output.write("0000000000 65535 f \n".toIso())
        offsets.forEach { offset ->
            output.write(String.format(Locale.ROOT, "%010d 00000 n \n", offset).toIso())
        }
        output.write(
            ("trailer\n<< /Size $total /Root 1 0 R /Info $infoObjId 0 R >>\n" +
                "startxref\n$xrefOffset\n%%EOF").toIso(),
        )
        return output.toByteArray()
    }

    private fun buildPageContent(
        content: FichaContent,
        page: PageBody,
        pageNumber: Int,
        totalPages: Int,
    ): String {
        val out = StringBuilder()
        // Cabeçalho: título, app, código e data/hora.
        out.append("BT /F2 15 Tf 1 0 0 1 ${fmt(MARGIN)} ${fmt(PAGE_HEIGHT - 46f)} Tm (")
            .append(escape(FichaTexts.DOCUMENT_TITLE)).append(") Tj ET\n")
        val appWidth = textWidth(content.appName, 10f)
        out.append("BT /F1 10 Tf 1 0 0 1 ${fmt(PAGE_WIDTH - MARGIN - appWidth)} ${fmt(PAGE_HEIGHT - 44f)} Tm (")
            .append(escape(content.appName)).append(") Tj ET\n")
        out.append("BT /F1 10 Tf 1 0 0 1 ${fmt(MARGIN)} ${fmt(PAGE_HEIGHT - 62f)} Tm (")
            .append(escape("${FichaTexts.LABEL_CODE}: ${content.internalCode}")).append(") Tj ET\n")
        val dateText = FichaTexts.generatedAt(content.generatedAt, zone)
        val dateWidth = textWidth(dateText, 10f)
        out.append("BT /F1 10 Tf 1 0 0 1 ${fmt(PAGE_WIDTH - MARGIN - dateWidth)} ${fmt(PAGE_HEIGHT - 62f)} Tm (")
            .append(escape(dateText)).append(") Tj ET\n")
        out.append("0.6 g 0.5 w ${fmt(MARGIN)} ${fmt(PAGE_HEIGHT - 72f)} m ")
            .append("${fmt(PAGE_WIDTH - MARGIN)} ${fmt(PAGE_HEIGHT - 72f)} l S 0 g\n")

        out.append(page.content)

        // Rodapé em todas as páginas.
        out.append("0.6 g 0.5 w ${fmt(MARGIN)} ${fmt(PAGE_HEIGHT - 800f)} m ")
            .append("${fmt(PAGE_WIDTH - MARGIN)} ${fmt(PAGE_HEIGHT - 800f)} l S 0 g\n")
        val footer = FichaTexts.footerText(content, zone)
        out.append("BT /F1 8 Tf 1 0 0 1 ${fmt(MARGIN)} ${fmt(PAGE_HEIGHT - 814f)} Tm (")
            .append(escape(footer)).append(") Tj ET\n")
        val pageText = FichaTexts.pageLabel(pageNumber, totalPages)
        val pageWidth = textWidth(pageText, 8f)
        out.append("BT /F1 8 Tf 1 0 0 1 ${fmt(PAGE_WIDTH - MARGIN - pageWidth)} ${fmt(PAGE_HEIGHT - 814f)} Tm (")
            .append(escape(pageText)).append(") Tj ET\n")
        return out.toString()
    }

    private fun textWidth(text: String, size: Float): Float = text.length * size * CHAR_WIDTH_FACTOR

    private fun compress(content: String): ByteArray {
        val input = content.toByteArray(Charsets.ISO_8859_1)
        val deflater = Deflater(Deflater.BEST_COMPRESSION)
        return try {
            deflater.setInput(input)
            deflater.finish()
            val out = ByteArrayOutputStream(input.size / 4 + 64)
            val buffer = ByteArray(16 * 1024)
            while (!deflater.finished()) {
                val total = deflater.deflate(buffer)
                out.write(buffer, 0, total)
            }
            val compressed = out.toByteArray()
            ByteArrayOutputStream().apply {
                write("<< /Length ${compressed.size} /Filter /FlateDecode >>\nstream\n".toIso())
                write(compressed)
                write("\nendstream".toIso())
            }.toByteArray()
        } finally {
            deflater.end()
        }
    }

    /** Dimensões (largura, altura) lidas do marcador SOF do JPEG; `null` se inválido. */
    private fun jpegDimensions(bytes: ByteArray): Pair<Int, Int>? {
        if (bytes.size < 4 || bytes[0] != 0xFF.toByte() || bytes[1] != 0xD8.toByte()) return null
        var index = 2
        while (index + 9 < bytes.size) {
            if (bytes[index] != 0xFF.toByte()) {
                index++
                continue
            }
            val marker = bytes[index + 1].toInt() and 0xFF
            if (marker == 0xD9 || marker == 0xDA) break
            if (index + 4 > bytes.size) break
            val length = ((bytes[index + 2].toInt() and 0xFF) shl 8) or
                (bytes[index + 3].toInt() and 0xFF)
            val isSof = marker in 0xC0..0xCF && marker != 0xC4 && marker != 0xC8 && marker != 0xCC
            if (isSof && index + 9 < bytes.size) {
                val height = ((bytes[index + 5].toInt() and 0xFF) shl 8) or
                    (bytes[index + 6].toInt() and 0xFF)
                val width = ((bytes[index + 7].toInt() and 0xFF) shl 8) or
                    (bytes[index + 8].toInt() and 0xFF)
                if (width > 0 && height > 0) return width to height
                return null
            }
            if (length < 2) break
            index += 2 + length
        }
        return null
    }

    private fun dimensionsOrFallback(width: Int?, height: Int?): Pair<Int, Int> {
        if (width != null && height != null && width > 0 && height > 0) return width to height
        return 800 to 600
    }

    private fun fmt(value: Float): String = String.format(Locale.ROOT, "%.2f", value)

    /** Escapa parênteses/barras e normaliza sinais fora do WinAnsi básico. */
    private fun escape(value: String): String = value
        .replace("\u2026", "...")
        .replace("\u201a", ">")
        .replace("\u203a", ">")
        .replace("\u2014", "-")
        .replace("\u2013", "-")
        .replace("\u201c", "\"")
        .replace("\u201d", "\"")
        .replace("\u2018", "'")
        .replace("\u2019", "'")
        .replace("\\", "\\\\")
        .replace("(", "\\(")
        .replace(")", "\\)")

    private fun String.toIso(): ByteArray = toByteArray(Charsets.ISO_8859_1)

    private companion object {
        const val PAGE_WIDTH = 595f
        const val PAGE_HEIGHT = 842f
        const val MARGIN = 36f
        const val USABLE_WIDTH = PAGE_WIDTH - MARGIN * 2
        const val BODY_TOP = 92f
        const val BODY_BOTTOM = 790f
        const val LINE_HEIGHT = 14.2f
        const val CHAR_WIDTH_FACTOR = 0.5f
        const val PHOTO_MAX_HEIGHT = 360f
        const val QR_SIDE = 140f
    }
}
