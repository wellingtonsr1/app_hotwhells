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
 * Layout: cabeçalho com ícone vermelho «DC», app/título à esquerda e código/modelo com
 * selo de condição à direita; foto principal em cartão arredondado à esquerda com cartão
 * do QR centralizado verticalmente à direita; identificação (duas sub-colunas) e condição
 * em duas colunas; informações adicionais; registro fotográfico em grade de três colunas
 * com legenda dentro do cartão; rodapé.
 *
 * Escrito em Kotlin puro, como `PdfReportWriter` e `PdfLabelWriter`: texto Helvetica
 * WinAnsi (com métricas AFM exatas para centralização e alinhamento à direita), QR vetorial
 * módulo a módulo e fotos JPEG embutidas via `/DCTDecode` com os bytes originais do
 * carregador. A4 retrato 595×842 pt, margem 38 pt.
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
        // Ícone vermelho "DC" arredondado (mesma identidade visual de FichaImageWriter).
        val iconSize = 28f
        drawRoundedRect(MARGIN, y, iconSize, iconSize, 6f, fillRgb = "0.827 0.184 0.184")
        drawText(
            text = "DC",
            x = MARGIN + iconSize / 2f,
            top = y + iconSize / 2f - 10f * CAP_CENTER_OFFSET,
            size = 10f,
            bold = true,
            colorCmd = "1 1 1 rg",
            align = Align.CENTER,
        )
        val leftTextX = MARGIN + iconSize + 10f
        drawText(content.appName, leftTextX, y + 1f, 12f, bold = true)
        drawText(FichaTexts.DOCUMENT_TITLE, leftTextX, y + 15f, 9f, gray = true)

        // À direita: selo verde da condição + código e modelo alinhados à direita.
        val badgeText = FichaTexts.conditionLabel(content.condition)
        val badgeH = 18f
        val badgeW = textWidth(badgeText, 8.5f, bold = true) + 18f
        val badgeX = PAGE_WIDTH - MARGIN - badgeW
        val badgeTop = y + (iconSize - badgeH) / 2f
        drawRoundedRect(
            x = badgeX,
            top = badgeTop,
            w = badgeW,
            h = badgeH,
            r = badgeH / 2f,
            fillRgb = "0.910 0.961 0.914",
            strokeRgb = "0.180 0.490 0.196",
            strokeWidth = 0.7f,
        )
        drawText(
            text = badgeText,
            x = badgeX + badgeW / 2f,
            top = badgeTop + badgeH / 2f - 8.5f * CAP_CENTER_OFFSET,
            size = 8.5f,
            bold = true,
            colorCmd = "0.106 0.369 0.125 rg",
            align = Align.CENTER,
        )
        val leftEnd = leftTextX + maxOf(
            textWidth(content.appName, 12f, bold = true),
            textWidth(FichaTexts.DOCUMENT_TITLE, 9f),
        )
        val rightMaxW = (badgeX - 10f - leftEnd - 16f).coerceAtLeast(80f)
        drawText(
            text = truncate(content.internalCode, 12f, rightMaxW, bold = true),
            x = badgeX - 10f,
            top = y + 1f,
            size = 12f,
            bold = true,
            align = Align.RIGHT,
        )
        drawText(
            text = truncate(content.modelName, 9f, rightMaxW),
            x = badgeX - 10f,
            top = y + 15f,
            size = 9f,
            gray = true,
            align = Align.RIGHT,
        )

        y += iconSize + 10f
        drawLine(MARGIN, y, PAGE_WIDTH - MARGIN, y)
        y += 12f
    }

    private fun drawTopSection(content: FichaContent, photoLoader: (String) -> ByteArray?) {
        val primary = content.photos.firstOrNull { it.isPrimary } ?: content.photos.firstOrNull()
        val primaryBytes = primary?.let { runCatching { photoLoader(it.path) }.getOrNull() }
            ?.takeIf { it.isNotEmpty() }

        val qrCardW = QR_CARD_WIDTH
        val qrCardH = QR_CARD_HEIGHT
        val qrCardX = PAGE_WIDTH - MARGIN - qrCardW
        val photoAreaWidth = qrCardX - MARGIN - 18f

        var photoCardH = 0f
        var captionBottom = y

        if (primary != null && primaryBytes != null) {
            val dims = jpegDimensions(primaryBytes) ?: dimensionsOrFallback(primary.width, primary.height)
            val ratio = dims.first.toFloat() / dims.second.toFloat().coerceAtLeast(1f)
            val inner = 8f
            val availW = (photoAreaWidth - inner * 2).coerceAtLeast(60f)
            var drawWidth = availW
            var drawHeight = drawWidth / ratio
            if (drawHeight > PHOTO_MAX_HEIGHT) {
                drawHeight = PHOTO_MAX_HEIGHT
                drawWidth = drawHeight * ratio
            }
            val cardW = drawWidth + inner * 2
            photoCardH = drawHeight + inner * 2
            val cardX = MARGIN + (photoAreaWidth - cardW) / 2f
            drawCard(cardX, y, cardW, photoCardH)
            imageCounter++
            val image = EmbeddedImage(
                id = imageCounter,
                name = "Im$imageCounter",
                bytes = primaryBytes,
                width = dims.first,
                height = dims.second,
            )
            current.images.add(image)
            val imgLeft = cardX + inner
            val top = y + inner
            val bottom = PAGE_HEIGHT - (top + drawHeight)
            current.content.append(
                "q ${fmt(drawWidth)} 0 0 ${fmt(drawHeight)} ${fmt(imgLeft)} ${fmt(bottom)} cm /${image.name} Do Q\n",
            )
            val angle = FichaTexts.angleLabel(primary.angle)
            drawText(
                text = "$angle (vista principal)",
                x = cardX + cardW / 2f,
                top = y + photoCardH + 5f,
                size = 8.5f,
                gray = true,
                align = Align.CENTER,
            )
            captionBottom = y + photoCardH + 18f
        }

        // Cartão do QR arredondado à direita, centralizado verticalmente frente à foto.
        val qrTop = if (photoCardH > qrCardH) y + (photoCardH - qrCardH) / 2f else y
        val matrix = qrEncoder.encode(content.qrPayload, 1)
        val qrSide = QR_SIDE
        val qrX = qrCardX + (qrCardW - qrSide) / 2f
        val qrY = qrTop + 12f
        drawCard(qrCardX, qrTop, qrCardW, qrCardH)
        drawRoundedRect(qrX - 4f, qrY - 4f, qrSide + 8f, qrSide + 8f, 4f, fillRgb = "1 1 1")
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
            text = content.internalCode,
            x = qrCardX + qrCardW / 2f,
            top = qrY + qrSide + 10f,
            size = 9f,
            bold = true,
            align = Align.CENTER,
        )
        drawText(
            text = "Escaneie para abrir a ficha",
            x = qrCardX + qrCardW / 2f,
            top = qrY + qrSide + 23f,
            size = 7.5f,
            gray = true,
            align = Align.CENTER,
        )

        y = maxOf(captionBottom, qrTop + qrCardH) + 12f
    }

    private fun drawIdentificationAndCondition(content: FichaContent) {
        ensureSpace(40f)
        drawLine(MARGIN, y, PAGE_WIDTH - MARGIN, y)
        y += 10f

        val idWidth = 310f
        val condX = MARGIN + idWidth + 24f
        val condWidth = PAGE_WIDTH - MARGIN - condX
        drawText(FichaTexts.SECTION_IDENTIFICATION, MARGIN, y, 11f, bold = true)
        drawText(FichaTexts.SECTION_CONDITION, condX, y, 11f, bold = true)
        y += 16f

        val idRows = FichaTexts.identificationRows(content)
        val condRows = FichaTexts.conditionRows(content)

        val colGap = 14f
        val subColWidth = (idWidth - colGap) / 2f
        val subColX = listOf(MARGIN, MARGIN + subColWidth + colGap)
        val startY = y

        var yLeft = startY
        idRows.chunked(2).forEach { pair ->
            pair.forEachIndexed { index, (label, value) ->
                drawText(label, subColX[index], yLeft, 7.5f, gray = true)
                drawText(truncate(value, 9.5f, subColWidth, bold = true), subColX[index], yLeft + 9.5f, 9.5f, bold = true)
            }
            yLeft += 24f
        }

        var yCond = startY
        condRows.forEach { (label, value) ->
            yCond = drawLabelValueRow(condX, yCond, label, value, condWidth)
        }
        y = maxOf(yLeft, yCond) + 8f
    }

    private fun drawOptional(content: FichaContent) {
        val rows = FichaTexts.optionalRows(content)
        if (rows.isEmpty()) return
        ensureSpace(40f)
        drawLine(MARGIN, y, PAGE_WIDTH - MARGIN, y)
        y += 10f
        drawText(FichaTexts.SECTION_OPTIONAL, MARGIN, y, 11f, bold = true)
        y += 16f
        rows.forEach { (label, value) ->
            if (label == FichaTexts.LABEL_NOTES) {
                drawText(label, MARGIN, y, 9f, gray = true)
                y += 12f
                wrapText(value, 9.5f, USABLE_WIDTH).forEach { line ->
                    drawText(line, MARGIN, y, 9.5f)
                    y += 12f
                }
                y += 4f
            } else {
                y = drawLabelValueRow(MARGIN, y, label, value, USABLE_WIDTH)
            }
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
        ensureSpace(CARD_HEIGHT + 34f)
        drawLine(MARGIN, y, PAGE_WIDTH - MARGIN, y)
        y += 10f
        drawText("Registro fotográfico", MARGIN, y, 11f, bold = true)
        y += 16f

        val cols = 3
        val gap = 10f
        val colWidth = (USABLE_WIDTH - gap * (cols - 1)) / cols
        val captionHeight = 16f
        val innerPad = 6f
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

    /** Linha com rótulo cinza à esquerda e valor em negrito alinhado à direita. */
    private fun drawLabelValueRow(
        x: Float,
        top: Float,
        label: String,
        value: String,
        maxWidth: Float,
        labelSize: Float = 9f,
        valueSize: Float = 9.5f,
    ): Float {
        val labelWidth = textWidth(label, labelSize)
        val valueArea = (maxWidth - labelWidth - 16f).coerceAtLeast(50f)
        val lines = wrapText(value, valueSize, valueArea, bold = true).take(2)
        drawText(label, x, top, labelSize, gray = true)
        val lineHeight = 12f
        lines.forEachIndexed { index, line ->
            drawText(
                text = truncate(line, valueSize, valueArea, bold = true),
                x = x + maxWidth,
                top = top + index * lineHeight,
                size = valueSize,
                bold = true,
                align = Align.RIGHT,
            )
        }
        return top + maxOf(lineHeight, lines.size * lineHeight) + 4f
    }

    private fun wrapText(text: String, size: Float, maxWidth: Float, bold: Boolean = false): List<String> {
        if (text.isEmpty()) return listOf("")
        if (textWidth(text, size, bold) <= maxWidth) return listOf(text)
        val words = text.split(" ")
        val lines = mutableListOf<String>()
        var line = StringBuilder()
        words.forEach { word ->
            val candidate = if (line.isEmpty()) word else "$line $word"
            if (line.isNotEmpty() && textWidth(candidate, size, bold) > maxWidth) {
                lines += line.toString()
                line = StringBuilder(word)
            } else {
                line = StringBuilder(candidate)
            }
        }
        if (line.isNotEmpty()) lines += line.toString()
        return lines.ifEmpty { listOf("") }
    }

    private fun truncate(text: String, size: Float, maxWidth: Float, bold: Boolean = false): String {
        if (textWidth(text, size, bold) <= maxWidth) return text
        var cut = text.length
        while (cut > 1 && textWidth(text.substring(0, cut) + "...", size, bold) > maxWidth) cut--
        return text.substring(0, cut).trimEnd() + "..."
    }

    private fun drawCard(x: Float, top: Float, w: Float, h: Float) {
        drawRoundedRect(
            x = x,
            top = top,
            w = w,
            h = h,
            r = 8f,
            fillRgb = "0.980 0.980 0.980",
            strokeRgb = "0.878 0.878 0.878",
            strokeWidth = 0.7f,
        )
    }

    private fun drawRoundedRect(
        x: Float,
        top: Float,
        w: Float,
        h: Float,
        r: Float,
        fillRgb: String? = null,
        strokeRgb: String? = null,
        strokeWidth: Float = 0.6f,
    ) {
        val rr = r.coerceAtMost(minOf(w, h) / 2f)
        val k = 0.5522847f * rr
        val y0 = PAGE_HEIGHT - top - h
        val y1 = PAGE_HEIGHT - top
        val x1 = x + w
        val sb = current.content
        sb.append("q ")
        if (fillRgb != null) sb.append("$fillRgb rg ")
        if (strokeRgb != null) sb.append("$strokeRgb RG ${fmt(strokeWidth)} w ")
        sb.append("${fmt(x + rr)} ${fmt(y0)} m ")
        sb.append("${fmt(x1 - rr)} ${fmt(y0)} l ")
        sb.append("${fmt(x1 - rr + k)} ${fmt(y0)} ${fmt(x1)} ${fmt(y0 + rr - k)} ${fmt(x1)} ${fmt(y0 + rr)} c ")
        sb.append("${fmt(x1)} ${fmt(y1 - rr)} l ")
        sb.append("${fmt(x1)} ${fmt(y1 - rr + k)} ${fmt(x1 - rr + k)} ${fmt(y1)} ${fmt(x1 - rr)} ${fmt(y1)} c ")
        sb.append("${fmt(x + rr)} ${fmt(y1)} l ")
        sb.append("${fmt(x + rr - k)} ${fmt(y1)} ${fmt(x)} ${fmt(y1 - rr + k)} ${fmt(x)} ${fmt(y1 - rr)} c ")
        sb.append("${fmt(x)} ${fmt(y0 + rr)} l ")
        sb.append("${fmt(x)} ${fmt(y0 + rr - k)} ${fmt(x + rr - k)} ${fmt(y0)} ${fmt(x + rr)} ${fmt(y0)} c ")
        sb.append(
            when {
                fillRgb != null && strokeRgb != null -> "B "
                fillRgb != null -> "f "
                else -> "S "
            },
        )
        sb.append("Q\n")
    }

    private fun drawLine(x1: Float, y1: Float, x2: Float, y2: Float, gray: Boolean = true) {
        val color = if (gray) "0.878 G" else "0.600 G"
        current.content.append(
            "q $color 0.6 w ${fmt(x1)} ${fmt(PAGE_HEIGHT - y1)} m ${fmt(x2)} ${fmt(PAGE_HEIGHT - y2)} l S Q\n",
        )
    }

    private fun drawText(
        text: String,
        x: Float,
        top: Float,
        size: Float,
        bold: Boolean = false,
        gray: Boolean = false,
        colorCmd: String? = null,
        align: Align = Align.LEFT,
    ) {
        val font = if (bold) "F2" else "F1"
        val ax = when (align) {
            Align.CENTER -> x - textWidth(text, size, bold) / 2f
            Align.RIGHT -> x - textWidth(text, size, bold)
            Align.LEFT -> x
        }
        val color = colorCmd ?: if (gray) "0.380 g" else "0.129 g"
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

        // Rodapé em todas as páginas (linha cinza suave com G maiúsculo para traço!).
        out.append("q 0.878 G 0.6 w ${fmt(MARGIN)} ${fmt(PAGE_HEIGHT - 800f)} m ")
            .append("${fmt(PAGE_WIDTH - MARGIN)} ${fmt(PAGE_HEIGHT - 800f)} l S Q\n")
        val footer = FichaTexts.footerText(content, zone)
        out.append("0.380 g\nBT /F1 8 Tf 1 0 0 1 ${fmt(MARGIN)} ${fmt(PAGE_HEIGHT - 814f)} Tm (")
            .append(escape(footer)).append(") Tj ET\n")
        val pageText = FichaTexts.pageLabel(pageNumber, totalPages)
        val pageWidth = textWidth(pageText, 8f)
        out.append("BT /F1 8 Tf 1 0 0 1 ${fmt(PAGE_WIDTH - MARGIN - pageWidth)} ${fmt(PAGE_HEIGHT - 814f)} Tm (")
            .append(escape(pageText)).append(") Tj ET\n")
        return out.toString()
    }

    /** Largura real em pt usando as métricas AFM Adobe Core 14 de Helvetica / Helvetica-Bold. */
    private fun textWidth(text: String, size: Float, bold: Boolean = false): Float {
        val normalized = normalizeForPdf(text)
        val table = if (bold) HELVETICA_BOLD_WIDTHS else HELVETICA_WIDTHS
        var totalUnits = 0
        for (ch in normalized) {
            totalUnits += glyphWidthUnits(ch, table)
        }
        return totalUnits * size / 1000f
    }

    private fun glyphWidthUnits(ch: Char, table: IntArray): Int {
        val base = when (ch) {
            'À', 'Á', 'Â', 'Ã', 'Ä' -> 'A'
            'Ç' -> 'C'
            'È', 'É', 'Ê', 'Ë' -> 'E'
            'Ì', 'Í', 'Î', 'Ï' -> 'I'
            'Ñ' -> 'N'
            'Ò', 'Ó', 'Ô', 'Õ', 'Ö' -> 'O'
            'Ù', 'Ú', 'Û', 'Ü' -> 'U'
            'à', 'á', 'â', 'ã', 'ä' -> 'a'
            'ç' -> 'c'
            'è', 'é', 'ê', 'ë' -> 'e'
            'ì', 'í', 'î', 'ï' -> 'i'
            'ñ' -> 'n'
            'ò', 'ó', 'ô', 'õ', 'ö' -> 'o'
            'ù', 'ú', 'û', 'ü' -> 'u'
            '°' -> return 400
            '·' -> return 278
            '«', '»' -> return 556
            'ª' -> return 370
            'º' -> return 365
            else -> ch
        }
        val code = base.code
        return if (code in 32..126) table[code - 32] else 556
    }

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

    /** Normaliza sinais fora do WinAnsi básico antes da medição e do escape PDF. */
    private fun normalizeForPdf(value: String): String = value
        .replace("\u2026", "...")
        .replace("\u201a", ">")
        .replace("\u203a", ">")
        .replace("\u2014", "-")
        .replace("\u2013", "-")
        .replace("\u201c", "\"")
        .replace("\u201d", "\"")
        .replace("\u2018", "'")
        .replace("\u2019", "'")

    /** Escapa parênteses/barras após normalizar sinais fora do WinAnsi básico. */
    private fun escape(value: String): String = normalizeForPdf(value)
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
        const val MARGIN = 38f
        const val USABLE_WIDTH = PAGE_WIDTH - MARGIN * 2
        const val BODY_BOTTOM = 796f
        // Helvetica CapHeight = 718 em 1000: deslocamento de `top` para centralizar a maiúscula no bloco.
        const val CAP_CENTER_OFFSET = 1f - 0.718f / 2f
        const val PHOTO_MAX_HEIGHT = 186f
        const val QR_SIDE = 96f
        const val QR_CARD_WIDTH = 140f
        const val QR_CARD_HEIGHT = 152f
        const val CARD_HEIGHT = 104f

        // Larguras oficiais AFM (Adobe Core 14) em milésimos de em para ASCII 0x20..0x7E.
        val HELVETICA_WIDTHS = intArrayOf(
            278, 278, 355, 556, 556, 889, 667, 222, 333, 333, 389, 584, 278, 333, 278, 278,
            556, 556, 556, 556, 556, 556, 556, 556, 556, 556, 278, 278, 584, 584, 584, 556,
            1015, 667, 667, 722, 722, 667, 611, 778, 722, 278, 500, 667, 556, 833, 722, 778,
            667, 778, 722, 667, 611, 722, 667, 944, 667, 667, 611, 278, 278, 278, 469, 556,
            222, 556, 556, 500, 556, 556, 278, 556, 556, 222, 222, 500, 222, 833, 556, 556,
            556, 556, 333, 500, 278, 556, 500, 722, 500, 500, 500, 334, 260, 334, 584,
        )
        val HELVETICA_BOLD_WIDTHS = intArrayOf(
            278, 333, 474, 556, 556, 889, 722, 278, 333, 333, 389, 584, 278, 333, 278, 278,
            556, 556, 556, 556, 556, 556, 556, 556, 556, 556, 333, 333, 584, 584, 584, 611,
            975, 722, 722, 722, 722, 667, 611, 778, 722, 278, 556, 722, 611, 833, 722, 778,
            667, 778, 722, 667, 611, 722, 667, 944, 667, 667, 611, 333, 278, 333, 584, 556,
            278, 556, 611, 556, 611, 556, 333, 611, 611, 278, 278, 556, 278, 889, 611, 611,
            611, 611, 389, 556, 333, 611, 556, 778, 556, 556, 500, 389, 280, 389, 584,
        )
    }
}
