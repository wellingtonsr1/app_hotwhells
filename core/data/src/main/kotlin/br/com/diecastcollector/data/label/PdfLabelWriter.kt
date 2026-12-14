package br.com.diecastcollector.data.label

import br.com.diecastcollector.domain.label.LabelPage
import br.com.diecastcollector.domain.label.PlacedLabel
import br.com.diecastcollector.domain.label.TextBlock
import java.io.ByteArrayOutputStream
import java.util.Locale
import java.util.zip.Deflater

/** Resultado da escrita: bytes do PDF, páginas e total de etiquetas desenhado. */
public data class PdfLabelResult(
    public val bytes: ByteArray,
    public val pageCount: Int,
    public val labelCount: Int,
)

/**
 * Escritor do PDF das etiquetas (T021, FR-4032–FR-4034, NFR-4004).
 *
 * Escreve o PDF 1.4 diretamente, em Kotlin puro, como o relatório de inventário: o
 * `PdfDocument` depende de código nativo e não roda nos testes JVM. Consome a lista de
 * `LabelPage` do domínio: não calcula layout, só desenha (D-07).
 *
 * Regras de desenho, iguais para a prévia do incremento 5:
 * - margem interna de 2 mm em cada etiqueta;
 * - QR alinhado à esquerda e ao topo da área interna;
 * - texto à direita do QR, empilhado a partir do topo (código, depois as linhas);
 * - contorno de 0,2 mm em cada etiqueta quando o modelo não é folha adesiva (FR-4034).
 *
 * Texto vetorial com Helvetica, sem bitmap intermediário: o QR é desenhado módulo a módulo.
 */
public object PdfLabelWriter {

    private const val PT_PER_MM: Float = 72f / 25.4f
    private const val MM_PER_PT: Float = 25.4f / 72f
    private const val PADDING_MM: Float = 2f
    private const val LINE_FACTOR: Float = 1.35f
    private const val GUIDE_WIDTH: Float = 0.2f
    private const val FALLBACK_WIDTH_MM: Float = 210f
    private const val FALLBACK_HEIGHT_MM: Float = 297f

    /**
     * Desenha as páginas e devolve o PDF. [onProgress] recebe 0..1 ao fim de cada página,
     * para a tela mostrar o andamento de 1.000 etiquetas sem bloquear.
     */
    public fun write(
        pages: List<LabelPage>,
        onProgress: (Float) -> Unit = {},
    ): PdfLabelResult {
        val contents = ArrayList<String>(pages.size)
        var labels = 0
        pages.forEachIndexed { indice, page ->
            val content = StringBuilder()
            page.labels.forEach { etiqueta -> drawLabel(content, page, etiqueta) }
            labels += page.labels.size
            contents += content.toString()
            onProgress(if (pages.isEmpty()) 1f else (indice + 1).toFloat() / pages.size)
        }
        if (pages.isEmpty()) onProgress(1f)

        val bytes = assemble(pages, contents)
        return PdfLabelResult(bytes = bytes, pageCount = pages.size, labelCount = labels)
    }

    private fun drawLabel(content: StringBuilder, page: LabelPage, label: PlacedLabel) {
        val pageHeightPt = page.heightMm * PT_PER_MM
        val leftPt = label.xMm * PT_PER_MM
        val topPt = pageHeightPt - label.yMm * PT_PER_MM

        if (page.cutGuides) {
            content.append("q ").append(fmt(GUIDE_WIDTH)).append(" w ")
                .append(fmt(leftPt)).append(' ')
                .append(fmt(topPt - label.heightMm * PT_PER_MM)).append(' ')
                .append(fmt(label.widthMm * PT_PER_MM)).append(' ')
                .append(fmt(label.heightMm * PT_PER_MM)).append(" re S Q\n")
        }

        val innerLeftMm = label.xMm + PADDING_MM
        val innerTopMm = label.yMm + PADDING_MM

        label.qr?.let { qr ->
            val lado = qr.matrix.size
            val moduloMm = qr.sideMm / lado
            val moduloPt = fmt(moduloMm * PT_PER_MM)
            val qrTopPt = pageHeightPt - innerTopMm * PT_PER_MM
            content.append("q 0 g\n")
            for (linha in 0 until lado) {
                val y = qrTopPt - (linha + 1) * moduloMm * PT_PER_MM
                for (coluna in 0 until lado) {
                    if (!qr.matrix.isDark(coluna, linha)) continue
                    val x = (innerLeftMm + coluna * moduloMm) * PT_PER_MM
                    content.append(fmt(x)).append(' ').append(fmt(y)).append(' ')
                        .append(moduloPt).append(' ').append(moduloPt).append(" re f\n")
                }
            }
            content.append("Q\n")
        }

        val deslocamentoMm: Float = label.qr?.let { it.sideMm + PADDING_MM } ?: 0f
        val textLeftMm = innerLeftMm + deslocamentoMm
        var topMm = innerTopMm
        val blocks = buildList {
            label.code?.let { add(it) }
            addAll(label.lines)
        }
        blocks.forEach { block ->
            drawText(content, page, textLeftMm, topMm + block.sizePt * MM_PER_PT, block)
            topMm += block.sizePt * LINE_FACTOR * MM_PER_PT
        }
    }

    private fun drawText(
        content: StringBuilder,
        page: LabelPage,
        xMm: Float,
        baselineMm: Float,
        block: TextBlock,
    ) {
        val pageHeightPt = page.heightMm * PT_PER_MM
        val fonte = if (block.bold) "F2" else "F1"
        content.append("BT /").append(fonte).append(' ').append(fmt(block.sizePt))
            .append(" Tf 1 0 0 1 ").append(fmt(xMm * PT_PER_MM)).append(' ')
            .append(fmt(pageHeightPt - baselineMm * PT_PER_MM))
            .append(" Tm (").append(escape(block.text)).append(") Tj ET\n")
    }

    private fun assemble(pages: List<LabelPage>, contents: List<String>): ByteArray {
        val objects = ArrayList<ByteArray>()
        val pageCount = pages.size

        objects.add("<< /Type /Catalog /Pages 2 0 R >>".toIso())
        val kids = (0 until pageCount).joinToString(" ") { "${5 + it * 2} 0 R" }
        objects.add("<< /Type /Pages /Kids [$kids] /Count $pageCount >>".toIso())
        objects.add(
            "<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica /Encoding /WinAnsiEncoding >>".toIso(),
        )
        objects.add(
            "<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica-Bold /Encoding /WinAnsiEncoding >>".toIso(),
        )

        pages.forEachIndexed { indice, page ->
            val contentNumber = objects.size + 2
            val widthPt = (page.widthMm.takeIf { it > 0f } ?: FALLBACK_WIDTH_MM) * PT_PER_MM
            val heightPt = (page.heightMm.takeIf { it > 0f } ?: FALLBACK_HEIGHT_MM) * PT_PER_MM
            objects.add(
                ("<< /Type /Page /Parent 2 0 R /MediaBox [0 0 ${fmt(widthPt)} ${fmt(heightPt)}] " +
                    "/Resources << /Font << /F1 3 0 R /F2 4 0 R >> >> " +
                    "/Contents $contentNumber 0 R >>").toIso(),
            )
            objects.add(compress(contents[indice]))
        }

        val output = ByteArrayOutputStream()
        output.write("%PDF-1.4\n".toIso())

        val offsets = IntArray(objects.size)
        objects.forEachIndexed { indice, body ->
            offsets[indice] = output.size()
            output.write("${indice + 1} 0 obj\n".toIso())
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
            ("trailer\n<< /Size $total /Root 1 0 R >>\nstartxref\n$xrefOffset\n%%EOF").toIso(),
        )

        return output.toByteArray()
    }

    /** Fluxo comprimido com FlateDecode: 1.000 etiquetas com QR ficam num arquivo manejável. */
    private fun compress(content: String): ByteArray {
        val entrada = content.toByteArray(Charsets.ISO_8859_1)
        val deflater = Deflater(Deflater.BEST_COMPRESSION)
        return try {
            deflater.setInput(entrada)
            deflater.finish()
            val saida = ByteArrayOutputStream(entrada.size / 4 + 64)
            val buffer = ByteArray(16 * 1024)
            while (!deflater.finished()) {
                val total = deflater.deflate(buffer)
                saida.write(buffer, 0, total)
            }
            val comprimido = saida.toByteArray()
            ByteArrayOutputStream().apply {
                write("<< /Length ${comprimido.size} /Filter /FlateDecode >>\nstream\n".toIso())
                write(comprimido)
                write("\nendstream".toIso())
            }.toByteArray()
        } finally {
            deflater.end()
        }
    }

    private fun fmt(value: Float): String = String.format(Locale.ROOT, "%.2f", value)

    /**
     * Escapa parênteses e barras. A reticência não existe em WinAnsi como byte Latin-1, então
     * é escrita como três pontos: o texto truncado continua legível no papel.
     */
    private fun escape(value: String): String = value
        .replace("\u2026", "...")
        .replace("\\", "\\\\")
        .replace("(", "\\(")
        .replace(")", "\\)")

    private fun String.toIso(): ByteArray = toByteArray(Charsets.ISO_8859_1)
}
