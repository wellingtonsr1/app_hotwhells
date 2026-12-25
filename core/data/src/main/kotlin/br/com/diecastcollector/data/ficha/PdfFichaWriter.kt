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
 * Layout: cabeçalho com app/título à esquerda e código/modelo à direita; foto principal
 * em cartão à esquerda com cartão de QR à direita; identificação (duas sub-colunas) e
 * condição em duas colunas; dados opcionais; registro fotográfico em grade de três
 * colunas com legenda dentro do cartão; rodapé.
 *
 * Escrito em Kotlin puro, como `PdfReportWriter` e `PdfLabelWriter`: texto Helvetica
 * WinAnsi, QR vetorial módulo a módulo e fotos JPEG embutidas via `/DCTDecode` com os
 * bytes originais do carregador. A4 retrato 595×842 pt, margem 45 pt.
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
    private var y = 0f
    private var imageCounter = 0

    private enum class Align { LEFT, CENTER, RIGHT }

    /** Gera o PDF completo. [photoLoader] recebe o caminho relativo da foto. */
    public fun write(
        content: FichaContent,
        photoLoader: (String) -> ByteArray? = { null },
    ): ByteArray {
        pages = mutableListOf()
        current = PageBody()
        y = MARGIN
        imageCounter = 0

        drawHeader(content)
        drawTopSection(content, photoLoader)
        drawIdentificationAndCondition(content)
        drawOptional(content)
        drawPhotos(content, photoLoader)

        pages.add(current)
        return assemble(content, pages)
    }

    // ---- Blocos do documento --------------------------------------------------------

    private fun drawHeader(content: FichaContent) {
        drawText(content.appName.uppercase(Locale("pt", "BR")), MARGIN, y, 9f, bold = true, gray = true)
        drawText("Ficha do exemplar", MARGIN, y + 13f, 15f, bold = true)

        drawText(content.internalCode, PAGE_WIDTH - MARGIN, y, 18f, bold = true, align = Align.RIGHT)
        drawText(content.modelName, PAGE_WIDTH - MARGIN, y + 22f, 10f, bold = true, align = Align.RIGHT)

        y += 40f
        drawLine(MARGIN, y, PAGE_WIDTH - MARGIN, y, gray = true)
        y += 12f
    }

    private fun drawTopSection(content: FichaContent, photoLoader: (String) -> ByteArray?) {
        val primary = content.photos.firstOrNull { it.isPrimary } ?: content.photos.firstOrNull()
        val primaryBytes = primary?.let { runCatching { photoLoader(it.path) }.getOrNull() }
        val hasPhoto = primary != null && primaryBytes != null && primaryBytes.isNotEmpty()

        val photoWidth = PHOTO_CARD_WIDTH
        var photoHeight = 0f
        var dims: Pair<Int, Int>? = null
        if (hasPhoto && primary != null && primaryBytes != null) {
            dims = jpegDimensions(primaryBytes) ?: dimensionsOrFallback(primary.width, primary.height)
            val ratio = dims.first.toFloat() / dims.second.toFloat().coerceAtLeast(1f)
            photoHeight = photoWidth / ratio
            if (photoHeight > PHOTO_MAX_HEIGHT) photoHeight = PHOTO_MAX_HEIGHT
        }

        val qrTop = y
        val qrCardW = QR_CARD_WIDTH
        val qrCardH = QR_CARD_HEIGHT
        val qrCardX = PAGE_WIDTH - MARGIN - qrCardW

        var captionBottom = y

        if (hasPhoto && primary != null && primaryBytes != null && dims != null) {
            val ratio = dims.first.toFloat() / dims.second.toFloat().coerceAtLeast(1f)
            val drawHeight = if (photoHeight == PHOTO_MAX_HEIGHT) PHOTO_MAX_HEIGHT else photoHeight
            var drawWidth = if (photoHeight == PHOTO_MAX_HEIGHT) drawHeight * ratio else photoWidth
            if (drawWidth > photoWidth) {
                drawWidth = photoWidth
            }
            val imgLeft = MARGIN + (photoWidth - drawWidth) / 2f
            drawCard(MARGIN, y, photoWidth, drawHeight + 6f)
            imageCounter++
            val image = EmbeddedImage(
                id = imageCounter,
                name = "Im$imageCounter",
                bytes = primaryBytes,
                width = dims.first,
                height = dims.second,
            )
            current.images.add(image)
            val top = y + 3f
            val bottom = PAGE_HEIGHT - (top + drawHeight)
            current.content.append(
                "q ${fmt(drawWidth)} 0 0 ${fmt(drawHeight)} ${fmt(imgLeft)} ${fmt(bottom)} cm /${image.name} Do Q\n",
            )
            val angle = FichaTexts.angleLabel(primary.angle)
            drawText(
                text = "$angle (vista principal)",
                x = MARGIN + photoWidth / 2f,
                top = y + drawHeight + 10f,
                size = 9f,
                gray = true,
                align = Align.CENTER,
            )
            captionBottom = y + drawHeight + 24f
        }

        // Cartão do QR, alinhado à direita.
        val matrix = qrEncoder.encode(content.qrPayload, 1)
        val qrSide = QR_SIDE
        val qrX = qrCardX + (qrCardW - qrSide) / 2f
        val qrY = qrTop + 10f
        drawCard(qrCardX, qrTop, qrCardW, qrCardH)
        val module = qrSide / matrix.size
        current.content.append("q 0 g\n")
        for (linha in 0 until matrix.size) {
            val bottom = PAGE_HEIGHT - (qrY + (linha + 1) * module)
            for (coluna in 0 until matrix.size) {
                if (!matrix.isDark(coluna, linha)) continue
                val x = qrX + coluna * module
                current.content.append("${fmt(x)} ${fmt(bottom)} ${fmt(module)} ${fmt(module)} re f\n")
            }
        }
        current.content.append("Q\n")
        drawText(
            text = "Escaneie p/ abrir ficha",
            x = qrCardX + qrCardW / 2f,
            top = qrY + qrSide + 8f,
            size = 8f,
            gray = true,
            align = Align.CENTER,
        )

        y = maxOf(captionBottom, qrTop + qrCardH) + 12f
    }

    private fun drawIdentificationAndCondition(content: FichaContent) {
        ensureSpace(24f)
        drawText(FichaTexts.SECTION_IDENTIFICATION, MARGIN, y, 11f, bold = true)
        val condX = MARGIN + 310f
        drawText(FichaTexts.SECTION_CONDITION, condX, y, 11f, bold = true)
        y += 16f

        val idRows = FichaTexts.identificationRows(content)
        val condRows = FichaTexts.conditionRows(content)

        val subColX = listOf(MARGIN, MARGIN + 155f)
        val subColWidth = 148f
        val startY = y

        var yLeft = startY
        idRows.chunked(2).forEach { pair ->
            pair.forEachIndexed { index, (label, value) ->
                drawInlineRow(subColX[index], yLeft, label, value, subColWidth)
            }
            yLeft += 16f
        }

        var yCond = startY
        condRows.forEach { (label, value) ->
            yCond = drawInlineRow(condX, yCond, label, value, PAGE_WIDTH - MARGIN - condX)
            yCond += 4f
        }
        y = maxOf(yLeft, yCond) + 10f
    }

    private fun drawOptional(content: FichaContent) {
        val rows = FichaTexts.optionalRows(content)
        if (rows.isEmpty()) return
        ensureSpace(24f)
        drawText(FichaTexts.SECTION_OPTIONAL, MARGIN, y, 11f, bold = true)
        y += 16f
        rows.forEach { (label, value) ->
            y = drawInlineRow(MARGIN, y, label, value, USABLE_WIDTH)
            y += 4f
        }
        y += 6f
    }

    private fun drawPhotos(content: FichaContent, photoLoader: (String) -> ByteArray?) {
        val primary = content.photos.firstOrNull { it.isPrimary } ?: content.photos.firstOrNull()
        val gridPhotos = content.photos.filter { it !== primary }
        val loaded = gridPhotos.mapNotNull { photo ->
            val bytes = runCatching { photoLoader(photo.path) }.getOrNull()
            if (bytes == null || bytes.isEmpty()) null else photo to bytes
        }
        if (loaded.isEmpty()) return
        ensureSpace(CARD_HEIGHT + 24f)
        drawText("Registro fotográfico", MARGIN, y, 11f, bold = true)
        y += 16f

        val cols = 3
        val gap = 10f
        val colWidth = (USABLE_WIDTH - gap * (cols - 1)) / cols
        val captionHeight = 16f
        val innerPad = 4f
        val imageMaxHeight = CARD_HEIGHT - captionHeight - innerPad * 2

        loaded.chunked(cols).forEach { row ->
            val rowInfo = row.map { (photo, bytes) ->
                val dimensions = jpegDimensions(bytes)
                    ?: dimensionsOrFallback(photo.width, photo.height)
                val ratio = dimensions.first.toFloat() / dimensions.second.toFloat().coerceAtLeast(1f)
                var drawWidth = colWidth - innerPad * 2
                var drawHeight = drawWidth / ratio
                if (drawHeight > imageMaxHeight) {
                    drawHeight = imageMaxHeight
                    drawWidth = drawHeight * ratio
                }
                Tuple5(photo, bytes, dimensions, drawWidth, drawHeight)
            }
            ensureSpace(CARD_HEIGHT + 8f)
            val rowTop = y
            rowInfo.forEachIndexed { index, info ->
                val cardLeft = MARGIN + index * (colWidth + gap)
                drawCard(cardLeft, rowTop, colWidth, CARD_HEIGHT)
                val imgLeft = cardLeft + (colWidth - info.drawWidth) / 2f
                val imgTop = rowTop + innerPad + (imageMaxHeight - info.drawHeight) / 2f
                imageCounter++
                val image = EmbeddedImage(
                    id = imageCounter,
                    name = "Im$imageCounter",
                    bytes = info.bytes,
                    width = info.dimensions.first,
                    height = info.dimensions.second,
                )
                current.images.add(image)
                val bottom = PAGE_HEIGHT - (imgTop + info.drawHeight)
                current.content.append(
                    "q ${fmt(info.drawWidth)} 0 0 ${fmt(info.drawHeight)} ${fmt(imgLeft)} ${fmt(bottom)} cm /${image.name} Do Q\n",
                )
                drawText(
                    text = FichaTexts.angleLabel(info.photo.angle),
                    x = cardLeft + colWidth / 2f,
                    top = rowTop + CARD_HEIGHT - captionHeight + 2f,
                    size = 8f,
                    gray = true,
                    align = Align.CENTER,
                )
            }
            y = rowTop + CARD_HEIGHT + 8f
        }
    }

    // ---- Desenho de texto -----------------------------------------------------------

    /** Linha «Rótulo: valor» com quebra de linha do valor na largura [maxWidth]. */
    private fun drawInlineRow(
        x: Float,
        top: Float,
        label: String,
        value: String,
        maxWidth: Float,
        labelSize: Float = 9f,
        valueSize: Float = 9.5f,
    ): Float {
        val labelText = "$label: "
        val labelWidth = textWidth(labelText, labelSize)
        drawText(labelText, x, top, labelSize, gray = true)
        val lineHeight = 12f
        val paragraphs = value.split("\n")
        var cursor = top
        var first = true
        paragraphs.forEach { paragraph ->
            val available = if (first) (maxWidth - labelWidth).coerceAtLeast(40f) else maxWidth
            val lines = wrapText(paragraph, valueSize, available)
            lines.forEachIndexed { lineIndex, line ->
                val lineX = if (first && lineIndex == 0) x + labelWidth else x
                drawText(truncate(line, valueSize, available), lineX, cursor, valueSize, bold = true)
                cursor += lineHeight
            }
            first = false
        }
        return cursor
    }

    private fun wrapText(text: String, size: Float, maxWidth: Float): List<String> {
        if (text.isEmpty()) return listOf("")
        if (textWidth(text, size) <= maxWidth) return listOf(text)
        val words = text.split(" ")
        val lines = mutableListOf<String>()
        var line = StringBuilder()
        words.forEach { word ->
            val candidate = if (line.isEmpty()) word else "$line $word"
            if (line.isNotEmpty() && textWidth(candidate, size) > maxWidth) {
                lines += line.toString()
                line = StringBuilder(word)
            } else {
                line = StringBuilder(candidate)
            }
        }
        if (line.isNotEmpty()) lines += line.toString()
        return lines.ifEmpty { listOf("") }
    }

    private fun truncate(text: String, size: Float, maxWidth: Float): String {
        if (textWidth(text, size) <= maxWidth) return text
        var cut = text.length
        while (cut > 1 && textWidth(text.substring(0, cut) + "...", size) > maxWidth) cut--
        return text.substring(0, cut).trimEnd() + "..."
    }

    private fun drawCard(x: Float, top: Float, w: Float, h: Float) {
        current.content.append(
            "0.85 g 0.6 w ${fmt(x)} ${fmt(PAGE_HEIGHT - top - h)} ${fmt(w)} ${fmt(h)} re S 0 g\n",
        )
    }

    private fun drawLine(x1: Float, y1: Float, x2: Float, y2: Float, gray: Boolean = false) {
        val color = if (gray) "0.7 g" else "0.4 g"
        current.content.append(
            "$color 0.5 w ${fmt(x1)} ${fmt(PAGE_HEIGHT - y1)} m ${fmt(x2)} ${fmt(PAGE_HEIGHT - y2)} l S 0 g\n",
        )
    }

    private fun drawText(
        text: String,
        x: Float,
        top: Float,
        size: Float,
        bold: Boolean = false,
        gray: Boolean = false,
        align: Align = Align.LEFT,
    ) {
        val font = if (bold) "F2" else "F1"
        val ax = when (align) {
            Align.CENTER -> x - textWidth(text, size, bold) / 2f
            Align.RIGHT -> x - textWidth(text, size, bold)
            Align.LEFT -> x
        }
        val color = if (gray) "0.45 g" else "0 g"
        val baseline = PAGE_HEIGHT - (top + size)
        current.content.append(
            "$color\nBT /$font ${fmt(size)} Tf 1 0 0 1 ${fmt(ax)} ${fmt(baseline)} Tm (${escape(text)}) Tj ET\n",
        )
    }

    private fun ensureSpace(needed: Float) {
        if (y + needed > BODY_BOTTOM) {
            pages.add(current)
            current = PageBody()
            y = MARGIN
        }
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
        out.append(page.content)

        // Rodapé em todas as páginas.
        out.append("0.7 g 0.5 w ${fmt(MARGIN)} ${fmt(PAGE_HEIGHT - 800f)} m ")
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

    private fun textWidth(text: String, size: Float, bold: Boolean = false): Float =
        text.length * size * (if (bold) BOLD_CHAR_WIDTH_FACTOR else CHAR_WIDTH_FACTOR)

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

    // Helper data class for photo row info.
    private data class Tuple5(
        val photo: FichaPhoto,
        val bytes: ByteArray,
        val dimensions: Pair<Int, Int>,
        val drawWidth: Float,
        val drawHeight: Float,
    )

    private companion object {
        const val PAGE_WIDTH = 595f
        const val PAGE_HEIGHT = 842f
        const val MARGIN = 45f
        const val USABLE_WIDTH = PAGE_WIDTH - MARGIN * 2
        const val BODY_BOTTOM = 790f
        const val CHAR_WIDTH_FACTOR = 0.54f
        const val BOLD_CHAR_WIDTH_FACTOR = 0.56f
        const val PHOTO_CARD_WIDTH = 350f
        const val PHOTO_MAX_HEIGHT = 210f
        const val QR_SIDE = 96f
        const val QR_CARD_WIDTH = 135f
        const val QR_CARD_HEIGHT = 140f
        const val CARD_HEIGHT = 110f
    }
}
