package br.com.diecastcollector.data.receipt

import br.com.diecastcollector.domain.model.ReceiptBlock
import br.com.diecastcollector.domain.model.ReceiptDocument
import br.com.diecastcollector.domain.model.ReceiptDocumentLayout
import br.com.diecastcollector.domain.model.ReceiptDrawOp
import br.com.diecastcollector.domain.model.ReceiptPage
import kotlin.math.max
import kotlin.math.min

/** Medidor de texto abstrato: o renderizador usa Paint; os testes JVM usam aproximação. */
public fun interface ReceiptTextMeasurer {
    public fun width(text: String, fontSize: Float, bold: Boolean): Float
}

/** Medidor aproximado determinístico (largura média de glifo = 0,55 em). */
public object ApproxReceiptTextMeasurer : ReceiptTextMeasurer {
    override fun width(text: String, fontSize: Float, bold: Boolean): Float =
        text.length * fontSize * (if (bold) 0.60f else 0.55f)
}

/** Alvo de layout: PDF A4 (595×842 pt) ou PNG (1080 px de largura, até 4000 px por parte). */
public sealed class ReceiptLayoutTarget(
    public val width: Float,
    public val maxHeight: Float,
    public val fixedHeight: Boolean,
    public val margin: Float,
    public val titleSize: Float,
    public val subtitleSize: Float,
    public val headingSize: Float,
    public val bodySize: Float,
    public val smallSize: Float,
    public val minFontSize: Float,
    public val lineSpacing: Float,
    public val imageBox: Float,
    public val isPng: Boolean,
) {
    public data object PdfA4 : ReceiptLayoutTarget(
        width = 595f, maxHeight = 842f, fixedHeight = true, margin = 36f,
        titleSize = 17f, subtitleSize = 11f, headingSize = 12f, bodySize = 10f,
        smallSize = 8f, minFontSize = 7f, lineSpacing = 1.34f, imageBox = 132f,
        isPng = false,
    )

    public data object Png1080 : ReceiptLayoutTarget(
        width = 1080f, maxHeight = 4000f, fixedHeight = false, margin = 64f,
        titleSize = 46f, subtitleSize = 30f, headingSize = 34f, bodySize = 28f,
        smallSize = 24f, minFontSize = 22f, lineSpacing = 1.36f, imageBox = 420f,
        isPng = true,
    )
}

/**
 * Layout puro e determinístico do comprovante (SPEC 040, R-040-01/R-040-09).
 *
 * Apresentação formal: cabeçalho com filete duplo, título e identidade centralizados, quadro
 * de identificação do documento, títulos de seção em faixa, itens em cartão com borda,
 * resumo em linhas alinhadas (total em destaque) e rodapé com ressalva e numeração.
 *
 * Recebe `ReceiptDocument` + parâmetros de página + medidor de texto e devolve páginas
 * (PDF A4) ou partes (PNG 1080 px) com operações de desenho. Quebra antes de bloco que
 * não caiba, mantém títulos junto do primeiro conteúdo, repete cabeçalho mínimo/rodapé
 * (ressalva, código, revisão, numeração) e nunca corta bloco, total ou ressalva.
 */
public class ReceiptLayoutEngine(
    private val measurer: ReceiptTextMeasurer = ApproxReceiptTextMeasurer,
) {

    public fun layout(
        document: ReceiptDocument,
        target: ReceiptLayoutTarget = ReceiptLayoutTarget.PdfA4,
    ): ReceiptDocumentLayout {
        val contentWidth = target.width - 2 * target.margin
        val smallLh = lineHeight(target.smallSize, target)
        val worstLabel = if (target.isPng) "Parte 999 de 999" else "Página 999 de 999"
        val footerHeight = footerHeight(document, target, contentWidth, smallLh, worstLabel)
        val contentBottom = target.maxHeight - target.margin - footerHeight

        val units = buildUnits(document, target, contentWidth)
        val pages = mutableListOf<PageBuilder>()
        var page = PageBuilder(ops = mutableListOf(), y = target.margin)
        pages += page
        var onFirst = true

        fun startNewPage() {
            page = PageBuilder(ops = mutableListOf(), y = target.margin)
            pages += page
            onFirst = false
            drawMinimalHeader(page, document, target)
        }

        drawFullHeader(page, document, target)
        onFirst = false

        var index = 0
        while (index < units.size) {
            val unit = units[index]
            var blockHeight = unit.height
            // Título de seção não fica órfão: exige também o primeiro bloco seguinte.
            if (unit.keepWithNext && index + 1 < units.size) {
                val next = units[index + 1]
                blockHeight += min(next.height, (contentBottom - target.margin) * 0.7f)
            }
            if (page.y + blockHeight > contentBottom && page.ops.isNotEmpty()) {
                startNewPage()
            }
            page.y = unit.draw(page, target, document, contentWidth)
            index += 1
        }

        val total = pages.size
        val finalPages = pages.mapIndexed { pageIndex, builder ->
            val label = if (target.isPng) {
                "Parte ${pageIndex + 1} de $total"
            } else {
                "Página ${pageIndex + 1} de $total"
            }
            val height = if (target.fixedHeight) {
                target.maxHeight
            } else {
                (builder.y + gap(target) + footerHeight + target.margin)
                    .coerceAtMost(target.maxHeight)
                    .coerceAtLeast(target.margin * 2 + footerHeight)
            }
            val ops = builder.ops.toMutableList()
            drawFooter(ops, document, target, contentWidth, height, footerHeight, label, smallLh)
            ReceiptPage(
                index = pageIndex,
                width = target.width,
                height = height,
                operations = ops,
                label = label,
            )
        }
        return ReceiptDocumentLayout(document = document, pages = finalPages)
    }

    // ---------------------------------------------------------------- cabeçalho

    private fun drawFullHeader(
        page: PageBuilder,
        document: ReceiptDocument,
        target: ReceiptLayoutTarget,
    ) {
        val x = target.margin
        val width = target.width - 2 * target.margin
        val g = gap(target)
        val rule = thickRule(target)
        val hair = hairline(target)

        // Faixa de marca: fundo preto, nome com destaque vermelho, slogan e bandeira.
        if (document.includeAppBranding) {
            drawBrandBand(page, target, x, width, g)
        } else {
            page.ops += ReceiptDrawOp.Rect(x, page.y, width, rule, ReceiptDrawOp.BRAND_RED)
            page.y += rule + g * 0.5f
        }

        document.logoPath?.let { logoPath ->
            val box = min(target.imageBox * 0.42f, target.titleSize * 2.8f)
            page.ops += ReceiptDrawOp.Image(
                x = x + (width - box) / 2f,
                y = page.y,
                width = box,
                height = box,
                path = logoPath,
            )
            page.y += box + g * 0.5f
        }
        wrap(document.title, target.titleSize, true, width).forEach { line ->
            drawCentered(
                page, line, target.titleSize, bold = true,
                color = ReceiptDrawOp.TEXT_COLOR, target = target, maxWidth = width,
            )
        }
        wrap(document.subtitle, target.subtitleSize, false, width).forEach { line ->
            drawCentered(
                page, line, target.subtitleSize, bold = false,
                color = ReceiptDrawOp.MUTED_COLOR, target = target, maxWidth = width,
            )
        }

        page.y += g * 0.35f
        drawIdentityPanel(page, document, target, width, g)
        drawIdentificationPanel(page, document, target, width, g, hair)
        page.y += g
    }

    /** Identidade do colecionador em cartão claro com rótulos (nome, coleção e apelido). */
    private fun drawIdentityPanel(
        page: PageBuilder,
        document: ReceiptDocument,
        target: ReceiptLayoutTarget,
        width: Float,
        g: Float,
    ) {
        val rows = buildList {
            document.identity.displayName?.let { add("Nome de exibição" to it) }
            document.identity.collectionName?.let { add("Nome da coleção" to it) }
            document.identity.alias?.let { add("Nome comercial/apelido" to it) }
        }
        if (rows.isEmpty()) return
        val x = target.margin
        val padX = g * 0.7f
        val padY = g * 0.5f
        val labelSize = target.smallSize
        val valueSize = target.bodySize
        val labelLh = lineHeight(labelSize, target)
        val valueLh = lineHeight(valueSize, target)
        val innerWidth = width - 2 * padX
        val labelGap = g * 0.5f
        val maxLabel = rows.maxOf { measurer.width(it.first, labelSize, false) }
        val labelCol = min(maxLabel, innerWidth * 0.45f)
        val valueWidth = max(1f, innerWidth - labelCol - labelGap)
        val labelLines = rows.map { wrap(it.first, labelSize, false, labelCol) }
        val valueLines = rows.map { wrap(it.second, valueSize, true, valueWidth) }
        val rowHeights = rows.indices.map { index ->
            max(labelLines[index].size * labelLh, valueLines[index].size * valueLh)
        }
        val rowGap = g * 0.25f
        val panelHeight = padY * 2 + rowHeights.sum() + rowGap * (rows.size - 1)
        val top = page.y
        page.ops += ReceiptDrawOp.Rect(
            x, top, width, panelHeight, ReceiptDrawOp.PLACEHOLDER_COLOR,
        )
        var y = top + padY
        val labelOffset = max(0f, (valueLh - labelLh) / 2f)
        rows.indices.forEach { index ->
            labelLines[index].forEachIndexed { lineIndex, line ->
                page.ops += ReceiptDrawOp.Text(
                    x = x + padX, y = y + labelOffset + lineIndex * labelLh, text = line,
                    fontSize = labelSize, bold = false,
                    colorArgb = ReceiptDrawOp.MUTED_COLOR, maxWidth = labelCol,
                )
            }
            valueLines[index].forEachIndexed { lineIndex, line ->
                page.ops += ReceiptDrawOp.Text(
                    x = x + padX + labelCol + labelGap, y = y + lineIndex * valueLh,
                    text = line, fontSize = valueSize, bold = true,
                    colorArgb = ReceiptDrawOp.TEXT_COLOR, maxWidth = valueWidth,
                )
            }
            y += rowHeights[index] + rowGap
        }
        page.y = top + panelHeight + g * 0.35f
    }

    /** Faixa de marca com fundo escuro, nome em branco/vermelho, slogan e bandeira quadriculada. */
    private fun drawBrandBand(
        page: PageBuilder,
        target: ReceiptLayoutTarget,
        x: Float,
        width: Float,
        g: Float,
    ) {
        val padX = g * 0.9f
        val padY = g * 0.65f
        val brandSize = target.titleSize * 1.15f
        val taglineSize = target.smallSize
        val brandLh = lineHeight(brandSize, target)
        val tagLh = lineHeight(taglineSize, target)
        val flagCols = 4
        val flagRows = 3
        val flagSquare = brandLh * 0.34f
        val flagWidth = flagSquare * flagCols
        val logoSize = brandLh + tagLh
        val logoGap = g * 0.7f
        val bandHeight = padY * 2 + max(logoSize, brandLh + tagLh)
        val top = page.y
        page.ops += ReceiptDrawOp.Rect(x, top, width, bandHeight, ReceiptDrawOp.BRAND_BLACK)

        // Logo do app à esquerda.
        page.ops += ReceiptDrawOp.Image(
            x = x + padX, y = top + padY, width = logoSize, height = logoSize,
            path = ReceiptDocument.APP_LOGO_PATH,
        )

        // Bandeira quadriculada à direita.
        val flagX = x + width - flagWidth - padX * 0.6f
        val flagY = top + (bandHeight - flagSquare * flagRows) / 2f
        for (col in 0 until flagCols) {
            for (row in 0 until flagRows) {
                val color = if ((col + row) % 2 == 0) {
                    ReceiptDrawOp.BRAND_WHITE
                } else {
                    ReceiptDrawOp.BRAND_BLACK
                }
                page.ops += ReceiptDrawOp.Rect(
                    flagX + col * flagSquare, flagY + row * flagSquare,
                    flagSquare, flagSquare, color,
                )
            }
        }

        //Nome da marca: «Diecast» branco + «Collector» vermelho.
        val first = "Diecast"
        val second = " Collector"
        val firstWidth = measurer.width(first, brandSize, true)
        val textX = x + padX + logoSize + logoGap
        val textMaxWidth = max(1f, x + width - flagWidth - padX * 0.6f - g * 0.4f - textX)
        page.ops += ReceiptDrawOp.Text(
            x = textX, y = top + padY, text = first, fontSize = brandSize,
            bold = true, colorArgb = ReceiptDrawOp.BRAND_WHITE,
            maxWidth = textMaxWidth,
        )
        page.ops += ReceiptDrawOp.Text(
            x = textX + firstWidth, y = top + padY, text = second, fontSize = brandSize,
            bold = true, colorArgb = ReceiptDrawOp.BRAND_RED,
            maxWidth = max(1f, textMaxWidth - firstWidth),
        )
        page.ops += ReceiptDrawOp.Text(
            x = textX, y = top + padY + brandLh, text = "Sua coleção. Sua garagem",
            fontSize = taglineSize, bold = false, colorArgb = ReceiptDrawOp.BRAND_WHITE,
            maxWidth = textMaxWidth,
        )
        page.y = top + bandHeight
        page.ops += ReceiptDrawOp.Rect(x, page.y, width, thickRule(target), ReceiptDrawOp.BRAND_RED)
        page.y += thickRule(target) + g * 0.55f
    }

    /**
     * Identificação em cartões claros com ícones: Data da Negociação e Horário dividem
     * uma linha; o Nº do Comprovante ocupa um cartão largo para não quebrar o código.
     * Revisão e UUID da negociação não aparecem no documento público; o vínculo fica
     * apenas no registro interno do comprovante.
     */
    private fun drawIdentificationPanel(
        page: PageBuilder,
        document: ReceiptDocument,
        target: ReceiptLayoutTarget,
        width: Float,
        g: Float,
        @Suppress("UNUSED_PARAMETER") hair: Float = 0f,
    ) {
        val x = target.margin
        val padX = g * 0.6f
        val padY = g * 0.5f
        val labelLh = lineHeight(target.smallSize, target)
        val valueLh = lineHeight(target.bodySize, target)
        val iconSize = min(target.bodySize * 1.45f, g * 1.9f)
        val iconGap = g * 0.45f
        val cellGap = g * 0.55f
        val rowGap = g * 0.4f

        val parts = document.dateTimeText.trim().split(Regex("\\s+"), limit = 2)
        val dateText = parts.getOrElse(0) { document.dateTimeText }
        val timeText = parts.getOrNull(1)?.takeIf { it.isNotBlank() }
        val dateCell = InfoCell("Data da Negociação", dateText, IconKind.CALENDAR)
        val timeCell = timeText?.let { InfoCell("Horário", it, IconKind.CLOCK) }
        val codeCell = InfoCell("Nº do Comprovante", document.displayCode, IconKind.DOCUMENT)
        val rows: List<List<InfoCell>> = buildList {
            add(if (timeCell != null) listOf(dateCell, timeCell) else listOf(dateCell))
            add(listOf(codeCell))
        }
        var rowTop = page.y
        rows.forEachIndexed { rowIndex, row ->
            val cardWidth = (width - cellGap * (row.size - 1)) / row.size
            val textWidth = cardWidth - padX * 2 - iconSize - iconGap
            val cardLines = row.map { wrap(it.value, target.bodySize, true, textWidth) }
            val cardHeight = padY * 2 + labelLh + cardLines.maxOf { it.size } * valueLh
            row.forEachIndexed { index, cell ->
                val cardX = x + (cardWidth + cellGap) * index
                page.ops += ReceiptDrawOp.Rect(
                    cardX, rowTop, cardWidth, cardHeight, ReceiptDrawOp.PLACEHOLDER_COLOR,
                )
                drawIcon(
                    page.ops, cell.icon, cardX + padX,
                    rowTop + (cardHeight - iconSize) / 2f, iconSize, ReceiptDrawOp.BRAND_RED,
                )
                val textX = cardX + padX + iconSize + iconGap
                page.ops += ReceiptDrawOp.Text(
                    x = textX, y = rowTop + padY, text = cell.label,
                    fontSize = target.smallSize, bold = true,
                    colorArgb = ReceiptDrawOp.MUTED_COLOR, maxWidth = textWidth,
                )
                var lineY = rowTop + padY + labelLh
                cardLines[index].forEach { line ->
                    page.ops += ReceiptDrawOp.Text(
                        x = textX, y = lineY, text = line,
                        fontSize = target.bodySize, bold = true,
                        colorArgb = ReceiptDrawOp.TEXT_COLOR, maxWidth = textWidth,
                    )
                    lineY += valueLh
                }
            }
            rowTop += cardHeight + if (rowIndex != rows.lastIndex) rowGap else 0f
        }
        page.y = rowTop + g * 0.2f
    }

    private data class InfoCell(val label: String, val value: String, val icon: IconKind)

    /** Linha "rótulo: valor" do item; `inline` mantém valor na mesma linha do rótulo. */
    private data class FieldRow(
        val labelLines: List<String>,
        val valueLines: List<String>,
        val valueX: Float,
        val valueWidth: Float,
        val height: Float,
    )

    private enum class IconKind { CALENDAR, CLOCK, DOCUMENT, CART, SWAP, PERSON, CHAT }

    private fun drawMinimalHeader(
        page: PageBuilder,
        document: ReceiptDocument,
        target: ReceiptLayoutTarget,
    ) {
        val x = target.margin
        val width = target.width - 2 * target.margin
        val g = gap(target)
        val lh = lineHeight(target.smallSize, target)
        val text = buildString {
            append(document.title).append(" · ").append(document.displayCode)
            if (document.revisionNumber > 1) append(" · rev. ").append(document.revisionNumber)
        }
        val lines = wrap(text, target.smallSize, true, width - g * 1.4f)
        val bandHeight = g * 1.2f + lines.size * lh
        page.ops += ReceiptDrawOp.Rect(x, page.y, width, bandHeight, ReceiptDrawOp.BRAND_BLACK)
        var lineY = page.y + g * 0.6f
        lines.forEach { line ->
            page.ops += ReceiptDrawOp.Text(
                x = x + g * 0.7f, y = lineY, text = line, fontSize = target.smallSize, bold = true,
                colorArgb = ReceiptDrawOp.BRAND_WHITE, maxWidth = width - g * 1.4f,
            )
            lineY += lh
        }
        page.y += bandHeight
        page.ops += ReceiptDrawOp.Rect(x, page.y, width, thickRule(target), ReceiptDrawOp.BRAND_RED)
        page.y += thickRule(target) + g * 0.7f
    }

    // ---------------------------------------------------------------- rodapé

    private fun footerHeight(
        document: ReceiptDocument,
        target: ReceiptLayoutTarget,
        contentWidth: Float,
        smallLh: Float,
        label: String,
    ): Float {
        val pad = gap(target)
        val disclaimerLines = wrap(document.disclaimer, target.smallSize, false, contentWidth - pad * 2)
        val metaLines = wrap(footerMeta(document, label), target.smallSize, false, contentWidth - pad * 2)
        val bandHeight = pad * 1.65f + smallLh
        return thickRule(target) + pad * 0.4f +
            disclaimerLines.size * smallLh + pad * 0.25f +
            metaLines.size * smallLh + pad * 0.45f +
            bandHeight + pad * 0.2f
    }

    private fun footerMeta(document: ReceiptDocument, label: String): String = buildString {
        append("Comprovante ")
        append(document.displayCode)
        // Revisão efetiva (> 1) aparece de forma discreta; a primeira emissão não exibe «rev. 1».
        if (document.revisionNumber > 1) append(" · rev. ").append(document.revisionNumber)
        append(" · ")
        append(label)
    }

    private fun drawFooter(
        ops: MutableList<ReceiptDrawOp>,
        document: ReceiptDocument,
        target: ReceiptLayoutTarget,
        contentWidth: Float,
        pageHeight: Float,
        footerHeight: Float,
        label: String,
        smallLh: Float,
    ) {
        val x = target.margin
        val g = gap(target)
        val pad = g
        val disclaimerLines = wrap(document.disclaimer, target.smallSize, false, contentWidth - pad * 2)
        val metaLines = wrap(footerMeta(document, label), target.smallSize, false, contentWidth - pad * 2)
        val bandHeight = pad * 1.65f + smallLh
        var y = pageHeight - target.margin - footerHeight
        // Filete vermelho e ressalva centralizada.
        ops += ReceiptDrawOp.Rect(x, y, contentWidth, thickRule(target), ReceiptDrawOp.BRAND_RED)
        y += thickRule(target) + pad * 0.4f
        disclaimerLines.forEach { line ->
            val lineWidth = measurer.width(line, target.smallSize, false)
            val lineX = x + max(0f, (contentWidth - lineWidth) / 2f)
            ops += ReceiptDrawOp.Text(
                lineX, y, line, target.smallSize, false, ReceiptDrawOp.MUTED_COLOR, contentWidth,
            )
            y += smallLh
        }
        y += pad * 0.25f
        // Metadados discretos (código, revisão e número de página/parte).
        metaLines.forEach { line ->
            val lineWidth = measurer.width(line, target.smallSize, false)
            val lineX = x + max(0f, (contentWidth - lineWidth) / 2f)
            ops += ReceiptDrawOp.Text(
                lineX, y, line, target.smallSize, false,
                ReceiptDrawOp.MUTED_COLOR, contentWidth,
            )
            y += smallLh
        }
        y += pad * 0.45f
        // Faixa escura: bandeira quadriculada, marca central e revisão/data à direita.
        ops += ReceiptDrawOp.Rect(x, y, contentWidth, bandHeight, ReceiptDrawOp.BRAND_BLACK)
        val square = bandHeight * 0.3f
        val cols = 5
        val rows = 2
        val checkerX = x + pad * 0.5f
        val checkerY = y + (bandHeight - square * rows) / 2f
        for (col in 0 until cols) {
            for (row in 0 until rows) {
                val color = if ((col + row) % 2 == 0) {
                    ReceiptDrawOp.BRAND_WHITE
                } else {
                    ReceiptDrawOp.BRAND_BLACK
                }
                ops += ReceiptDrawOp.Rect(
                    checkerX + col * square, checkerY + row * square,
                    square, square, color,
                )
            }
        }
        val lineY = y + (bandHeight - smallLh) / 2f
        if (document.includeAppBranding) {
            val brandWidth = measurer.width(ReceiptDocument.APP_BRANDING, target.smallSize, true)
            val brandX = x + max(0f, (contentWidth - brandWidth) / 2f)
            ops += ReceiptDrawOp.Text(
                brandX, lineY, ReceiptDocument.APP_BRANDING, target.smallSize, true,
                ReceiptDrawOp.BRAND_WHITE, brandWidth,
            )
        }
        val rightText = if (document.revisionNumber > 1) {
            "rev. ${document.revisionNumber} · ${document.dateTimeText}"
        } else {
            document.dateTimeText
        }
        val rightWidth = measurer.width(rightText, target.smallSize, false)
        val rightX = x + contentWidth - pad * 0.5f - rightWidth
        ops += ReceiptDrawOp.Text(
            rightX, lineY, rightText, target.smallSize, false,
            ReceiptDrawOp.BRAND_WHITE, rightWidth,
        )
    }

    // ---------------------------------------------------------------- unidades

    private abstract class Unit(open val height: Float, val keepWithNext: Boolean = false) {
        abstract fun draw(
            page: PageBuilder,
            target: ReceiptLayoutTarget,
            document: ReceiptDocument,
            contentWidth: Float,
        ): Float
    }

    private fun buildUnits(
        document: ReceiptDocument,
        target: ReceiptLayoutTarget,
        contentWidth: Float,
    ): List<Unit> {
        val g = gap(target)
        val units = mutableListOf<Unit>()
        document.legacyNotice?.let { notice ->
            units += calloutUnit(
                notice, target, contentWidth,
                spaceBefore = 0f, spaceAfter = g * 0.5f,
            )
        }
        document.blocks.forEach { block ->
            when (block) {
                is ReceiptBlock.Heading -> units += headingUnit(
                    block.text, block.secondary, target, contentWidth,
                )
                is ReceiptBlock.Paragraph -> units += paragraphUnit(
                    block.text, target.bodySize, false, ReceiptDrawOp.TEXT_COLOR, target,
                    contentWidth, spaceBefore = 0f, spaceAfter = g / 3f,
                )
                is ReceiptBlock.FieldLine -> units += paragraphUnit(
                    "${block.field.label}: ${block.field.value}",
                    target.bodySize, true, ReceiptDrawOp.TEXT_COLOR, target, contentWidth,
                    spaceBefore = 0f, spaceAfter = g / 4f,
                )
                is ReceiptBlock.SummaryLine -> units += summaryUnit(block, target, contentWidth)
                is ReceiptBlock.Notice -> {
                    // O aviso de legado já é desenhado a partir de document.legacyNotice;
                    // evita repetir o mesmo texto quando o bloco também o traz.
                    if (block.text != document.legacyNotice) {
                        units += calloutUnit(
                            block.text, target, contentWidth,
                            spaceBefore = g * 0.4f, spaceAfter = g * 0.5f,
                        )
                    }
                }
                is ReceiptBlock.Item -> units += itemUnits(block, target, contentWidth)
            }
        }
        return units
    }

    private fun headingUnit(
        text: String,
        secondary: Boolean,
        target: ReceiptLayoutTarget,
        contentWidth: Float,
    ): Unit {
        val g = gap(target)
        val padX = g * 0.7f
        val padY = g * 0.45f
        val iconSize = min(target.headingSize * 0.9f, g * 1.35f)
        val iconGap = g * 0.45f
        val textWidth = contentWidth - 2 * padX - iconSize - iconGap
        val lines = wrap(text, target.headingSize, true, textWidth)
        val lh = lineHeight(target.headingSize, target)
        val bandHeight = max(padY * 2 + lines.size * lh, padY * 2 + iconSize)
        val before = g * 0.7f
        val after = g * 0.45f
        val bandColor = if (secondary) ReceiptDrawOp.PLACEHOLDER_COLOR else ReceiptDrawOp.BRAND_RED
        val textColor = if (secondary) ReceiptDrawOp.TEXT_COLOR else ReceiptDrawOp.BRAND_WHITE
        val iconColor = if (secondary) ReceiptDrawOp.BRAND_BLACK else ReceiptDrawOp.BRAND_WHITE
        val icon = iconForHeading(text)
        return object : Unit(height = before + bandHeight + after, keepWithNext = true) {
            override fun draw(
                page: PageBuilder,
                target: ReceiptLayoutTarget,
                document: ReceiptDocument,
                contentWidth: Float,
            ): Float {
                page.y += before
                val top = page.y
                val x = target.margin
                page.ops += ReceiptDrawOp.Rect(x, top, contentWidth, bandHeight, bandColor)
                drawIcon(
                    page.ops, icon, x + padX,
                    top + (bandHeight - iconSize) / 2f, iconSize, iconColor,
                )
                val textX = x + padX + iconSize + iconGap
                var lineY = top + (bandHeight - lines.size * lh) / 2f
                lines.forEach { line ->
                    page.ops += ReceiptDrawOp.Text(
                        x = textX, y = lineY, text = line, fontSize = target.headingSize,
                        bold = true, colorArgb = textColor, maxWidth = textWidth,
                    )
                    lineY += lh
                }
                page.y = top + bandHeight + after
                return page.y
            }
        }
    }

    private fun iconForHeading(text: String): IconKind {
        val normalized = text.lowercase()
        return when {
            "participante" in normalized -> IconKind.PERSON
            "observa" in normalized -> IconKind.CHAT
            "entregue" in normalized || "recebid" in normalized -> IconKind.SWAP
            "vendida" in normalized || "venda" in normalized -> IconKind.CART
            else -> IconKind.DOCUMENT
        }
    }

    private fun calloutUnit(
        text: String,
        target: ReceiptLayoutTarget,
        contentWidth: Float,
        spaceBefore: Float,
        spaceAfter: Float,
    ): Unit {
        val g = gap(target)
        val pad = g * 0.7f
        val accent = thickRule(target)
        val lines = wrap(text, target.smallSize, false, contentWidth - 2 * pad - accent)
        val lh = lineHeight(target.smallSize, target)
        val boxHeight = lines.size * lh + pad * 2
        return object : Unit(height = spaceBefore + boxHeight + spaceAfter) {
            override fun draw(
                page: PageBuilder,
                target: ReceiptLayoutTarget,
                document: ReceiptDocument,
                contentWidth: Float,
            ): Float {
                page.y += spaceBefore
                val top = page.y
                val x = target.margin
                page.ops += ReceiptDrawOp.Rect(
                    x, top, contentWidth, boxHeight, ReceiptDrawOp.PLACEHOLDER_COLOR,
                )
                page.ops += ReceiptDrawOp.Rect(
                    x, top, accent, boxHeight, ReceiptDrawOp.BORDER_COLOR,
                )
                var lineY = top + pad
                lines.forEach { line ->
                    page.ops += ReceiptDrawOp.Text(
                        x = x + pad + accent, y = lineY, text = line,
                        fontSize = target.smallSize, bold = false,
                        colorArgb = ReceiptDrawOp.MUTED_COLOR,
                        maxWidth = contentWidth - 2 * pad - accent,
                    )
                    lineY += lh
                }
                page.y = top + boxHeight + spaceAfter
                return page.y
            }
        }
    }

    private fun paragraphUnit(
        text: String,
        fontSize: Float,
        bold: Boolean,
        color: Long,
        target: ReceiptLayoutTarget,
        contentWidth: Float,
        spaceBefore: Float,
        spaceAfter: Float,
    ): Unit {
        val lines = wrap(text, fontSize, bold, contentWidth)
        val lh = lineHeight(fontSize, target)
        return object : Unit(height = spaceBefore + lines.size * lh + spaceAfter) {
            override fun draw(
                page: PageBuilder,
                target: ReceiptLayoutTarget,
                document: ReceiptDocument,
                contentWidth: Float,
            ): Float {
                page.y += spaceBefore
                lines.forEach { line ->
                    page.ops += ReceiptDrawOp.Text(
                        target.margin, page.y, line, fontSize, bold, color, contentWidth,
                    )
                    page.y += lh
                }
                page.y += spaceAfter
                return page.y
            }
        }
    }

    private fun summaryUnit(
        block: ReceiptBlock.SummaryLine,
        target: ReceiptLayoutTarget,
        contentWidth: Float,
    ): Unit {
        val g = gap(target)
        val pad = g * 0.75f
        val lh = lineHeight(target.bodySize, target)
        val smallLh = lineHeight(target.smallSize, target)
        val available = contentWidth - 2 * pad

        if (block.emphasized) {
            // Bloco de destaque: rótulo centralizado acima e valor grande em branco.
            val labelLh = lineHeight(target.bodySize, target)
            val valueSize = target.titleSize * 0.95f
            val valueLh = lineHeight(valueSize, target)
            val labelLines = wrap(block.label, target.bodySize, true, available)
            val valueLines = wrap(block.value, valueSize, true, available)
            val noteLines = block.note?.let { wrap(it, target.smallSize, false, available) } ?: emptyList()
            val noteHeight = if (noteLines.isEmpty()) 0f else g * 0.2f + noteLines.size * smallLh
            val bandHeight = pad * 2 + labelLines.size * labelLh +
                valueLines.size * valueLh + noteHeight
            val before = g * 0.5f
            val after = g * 0.45f
            return object : Unit(height = before + bandHeight + after) {
                override fun draw(
                    page: PageBuilder,
                    target: ReceiptLayoutTarget,
                    document: ReceiptDocument,
                    contentWidth: Float,
                ): Float {
                    page.y += before
                    val top = page.y
                    val x = target.margin
                    page.ops += ReceiptDrawOp.Rect(
                        x, top, contentWidth, bandHeight, ReceiptDrawOp.BRAND_RED,
                    )
                    var y = top + pad
                    labelLines.forEach { line ->
                        drawCenteredAt(
                            page, x, contentWidth, y, line, target.bodySize, true,
                            ReceiptDrawOp.BRAND_WHITE,
                        )
                        y += labelLh
                    }
                    valueLines.forEach { line ->
                        drawCenteredAt(
                            page, x, contentWidth, y, line, valueSize, true,
                            ReceiptDrawOp.BRAND_WHITE,
                        )
                        y += valueLh
                    }
                    if (noteLines.isNotEmpty()) {
                        y += g * 0.2f
                        noteLines.forEach { line ->
                            drawCenteredAt(
                                page, x, contentWidth, y, line, target.smallSize, false,
                                ReceiptDrawOp.BRAND_WHITE,
                            )
                            y += smallLh
                        }
                    }
                    page.y = top + bandHeight + after
                    return page.y
                }
            }
        }

        // Linha comum: cartão claro com rótulo discreto e valor em destaque.
        val labelWidth = measurer.width(block.label, target.bodySize, false)
        val valueWidth = measurer.width(block.value, target.bodySize, true)
        val singleLine = labelWidth + valueWidth + g * 0.8f <= available
        val valueLines = if (singleLine) {
            emptyList()
        } else {
            wrap(block.value, target.bodySize, true, available)
        }
        val noteLines = block.note?.let { wrap(it, target.smallSize, false, available) } ?: emptyList()
        val mainHeight = if (singleLine) lh else (1 + valueLines.size) * lh
        val noteHeight = if (noteLines.isEmpty()) 0f else g * 0.15f + noteLines.size * smallLh
        val bandHeight = pad * 2 + mainHeight + noteHeight
        val before = g * 0.2f
        val after = g * 0.3f
        return object : Unit(height = before + bandHeight + after) {
            override fun draw(
                page: PageBuilder,
                target: ReceiptLayoutTarget,
                document: ReceiptDocument,
                contentWidth: Float,
            ): Float {
                page.y += before
                val top = page.y
                val x = target.margin
                page.ops += ReceiptDrawOp.Rect(
                    x, top, contentWidth, bandHeight, ReceiptDrawOp.PLACEHOLDER_COLOR,
                )
                var y = top + pad
                if (singleLine) {
                    page.ops += ReceiptDrawOp.Text(
                        x = x + pad, y = y, text = block.label, fontSize = target.bodySize,
                        bold = false, colorArgb = ReceiptDrawOp.MUTED_COLOR,
                        maxWidth = available,
                    )
                    page.ops += ReceiptDrawOp.Text(
                        x = x + contentWidth - pad - valueWidth, y = y, text = block.value,
                        fontSize = target.bodySize, bold = true,
                        colorArgb = ReceiptDrawOp.TEXT_COLOR, maxWidth = valueWidth,
                    )
                    y += lh
                } else {
                    page.ops += ReceiptDrawOp.Text(
                        x = x + pad, y = y, text = block.label, fontSize = target.bodySize,
                        bold = false, colorArgb = ReceiptDrawOp.MUTED_COLOR,
                        maxWidth = available,
                    )
                    y += lh
                    valueLines.forEach { line ->
                        page.ops += ReceiptDrawOp.Text(
                            x = x + pad, y = y, text = line, fontSize = target.bodySize,
                            bold = true, colorArgb = ReceiptDrawOp.TEXT_COLOR,
                            maxWidth = available,
                        )
                        y += lh
                    }
                }
                if (noteLines.isNotEmpty()) {
                    y += g * 0.15f
                    noteLines.forEach { line ->
                        page.ops += ReceiptDrawOp.Text(
                            x = x + pad, y = y, text = line, fontSize = target.smallSize,
                            bold = false, colorArgb = ReceiptDrawOp.MUTED_COLOR,
                            maxWidth = available,
                        )
                        y += smallLh
                    }
                }
                page.y = top + bandHeight + after
                return page.y
            }
        }
    }

    private fun itemUnits(
        block: ReceiptBlock.Item,
        target: ReceiptLayoutTarget,
        contentWidth: Float,
    ): List<Unit> {
        val g = gap(target)
        val lh = lineHeight(target.bodySize, target)
        val pad = g * 0.8f
        val fieldGap = g * 0.22f
        val showPhoto = block.showPhoto
        val photoBox = if (showPhoto) target.imageBox else 0f
        val photoGap = if (showPhoto) g * 0.7f else 0f
        val fieldsWidth = contentWidth - 2 * pad - photoBox - photoGap
        // Primeiro campo (Modelo) vira título em destaque; os demais viram linhas com
        // rótulo discreto e valor em destaque, alinhados e fáceis de escanear.
        val titleField = block.lines.firstOrNull()?.takeIf { it.label == "Modelo" }
        val titleSize = target.bodySize * 1.15f
        val titleLh = lineHeight(titleSize, target)
        val titleLines = titleField?.let { wrap(it.value, titleSize, true, fieldsWidth) } ?: emptyList()
        val restFields = if (titleField != null) block.lines.drop(1) else block.lines
        val spaceWidth = measurer.width(" ", target.bodySize, false)
        val fieldRows = restFields.map { field ->
            val labelText = "${field.label}:"
            val labelWidth = measurer.width(labelText, target.bodySize, false)
            val valueWidthIfInline = fieldsWidth - labelWidth - spaceWidth
            val fitsInline = valueWidthIfInline > 0f &&
                measurer.width(field.value, target.bodySize, true) <= valueWidthIfInline
            if (fitsInline) {
                FieldRow(
                    labelLines = listOf(labelText),
                    valueLines = listOf(field.value),
                    valueX = labelWidth + spaceWidth,
                    valueWidth = valueWidthIfInline,
                    height = lh,
                )
            } else {
                val labelLines = wrap(labelText, target.bodySize, false, fieldsWidth)
                val valueLines = wrap(field.value, target.bodySize, true, fieldsWidth)
                FieldRow(
                    labelLines = labelLines,
                    valueLines = valueLines,
                    valueX = 0f,
                    valueWidth = fieldsWidth,
                    height = (labelLines.size + valueLines.size) * lh,
                )
            }
        }
        val titleHeight = if (titleLines.isEmpty()) 0f else titleLines.size * titleLh + fieldGap
        val restHeight = fieldRows.sumOf { it.height.toDouble() }.toFloat() +
            max(0, fieldRows.size - 1) * fieldGap
        val fieldsHeight = titleHeight + restHeight
        val contentHeight = max(photoBox, fieldsHeight)
        val cardHeight = contentHeight + 2 * pad
        val totalHeight = cardHeight + g * 0.6f

        // Item inteiro cabe com folga: vira cartão com borda e quebra junto quando não couber.
        if (totalHeight <= target.maxHeight * 0.6f) {
            val unit = object : Unit(height = totalHeight) {
                override fun draw(
                    page: PageBuilder,
                    target: ReceiptLayoutTarget,
                    document: ReceiptDocument,
                    contentWidth: Float,
                ): Float {
                    val x = target.margin
                    val cardTop = page.y
                    drawBorder(
                        page.ops, x, cardTop, contentWidth, cardHeight,
                        hairline(target), ReceiptDrawOp.BORDER_COLOR,
                    )
                    if (showPhoto) {
                        drawPhoto(page, block, target, x + pad, cardTop + pad)
                    }
                    var fieldY = cardTop + pad
                    val fieldX = x + pad + photoBox + photoGap
                    titleLines.forEach { line ->
                        page.ops += ReceiptDrawOp.Text(
                            x = fieldX, y = fieldY, text = line, fontSize = titleSize,
                            bold = true, colorArgb = ReceiptDrawOp.TEXT_COLOR,
                            maxWidth = fieldsWidth,
                        )
                        fieldY += titleLh
                    }
                    if (titleLines.isNotEmpty()) fieldY += fieldGap
                    fieldRows.forEachIndexed { index, row ->
                        val inline = row.valueX > 0f
                        var cursorY = fieldY
                        row.labelLines.forEach { line ->
                            page.ops += ReceiptDrawOp.Text(
                                x = fieldX, y = cursorY, text = line, fontSize = target.bodySize,
                                bold = false, colorArgb = ReceiptDrawOp.MUTED_COLOR,
                                maxWidth = fieldsWidth,
                            )
                            cursorY += lh
                        }
                        var valueY = if (inline) fieldY else cursorY
                        row.valueLines.forEach { line ->
                            page.ops += ReceiptDrawOp.Text(
                                x = fieldX + row.valueX, y = valueY, text = line,
                                fontSize = target.bodySize, bold = true,
                                colorArgb = ReceiptDrawOp.TEXT_COLOR, maxWidth = row.valueWidth,
                            )
                            valueY += lh
                        }
                        fieldY += row.height + if (index != fieldRows.lastIndex) fieldGap else 0f
                    }
                    page.y = cardTop + cardHeight + g * 0.6f
                    return page.y
                }
            }
            return listOf(unit)
        }
        // Item muito longo: expande em unidades (foto e cada campo) para não cortar nada.
        val result = mutableListOf<Unit>()
        if (showPhoto) {
            result += object : Unit(height = photoBox + g * 0.4f) {
                override fun draw(
                    page: PageBuilder,
                    target: ReceiptLayoutTarget,
                    document: ReceiptDocument,
                    contentWidth: Float,
                ): Float {
                    drawPhoto(page, block, target, target.margin, page.y)
                    page.y += photoBox + g * 0.4f
                    return page.y
                }
            }
        }
        if (titleField != null) {
            result += paragraphUnit(
                titleField.value, titleSize, true, ReceiptDrawOp.TEXT_COLOR, target,
                contentWidth, spaceBefore = 0f, spaceAfter = g * 0.25f,
            )
        }
        restFields.forEachIndexed { index, field ->
            result += paragraphUnit(
                "${field.label}: ${field.value}",
                target.bodySize, false, ReceiptDrawOp.TEXT_COLOR, target, contentWidth,
                spaceBefore = 0f,
                spaceAfter = if (index == restFields.lastIndex) g * 0.6f else g * 0.2f,
            )
        }
        return result
    }

    private fun drawPhoto(
        page: PageBuilder,
        block: ReceiptBlock.Item,
        target: ReceiptLayoutTarget,
        x: Float,
        y: Float,
    ) {
        val box = target.imageBox
        val photoPath = block.photoPath
        if (photoPath != null) {
            // Fundo neutro atrás da foto, como um cartão de imagem.
            page.ops += ReceiptDrawOp.Rect(
                x, y, box, box, ReceiptDrawOp.PLACEHOLDER_COLOR,
            )
            page.ops += ReceiptDrawOp.Image(
                x = x, y = y, width = box, height = box, path = photoPath,
            )
            drawBorder(
                page.ops, x, y, box, box, hairline(target), ReceiptDrawOp.BORDER_COLOR,
            )
        } else {
            page.ops += ReceiptDrawOp.Rect(
                x, y, box, box, ReceiptDrawOp.PLACEHOLDER_COLOR,
            )
            drawBorder(
                page.ops, x, y, box, box, hairline(target), ReceiptDrawOp.BORDER_COLOR,
            )
            val label = ReceiptDocument.PLACEHOLDER_PHOTO
            val size = min(target.bodySize, max(target.smallSize, box * 0.13f))
            val textWidth = measurer.width(label, size, false)
            val textHeight = lineHeight(size, target)
            page.ops += ReceiptDrawOp.Text(
                x = x + (box - textWidth) / 2f,
                y = y + (box - textHeight) / 2f,
                text = label,
                fontSize = size,
                bold = false,
                colorArgb = ReceiptDrawOp.MUTED_COLOR,
                maxWidth = box,
            )
        }
    }

    // ---------------------------------------------------------------- helpers

    private fun drawCenteredAt(
        page: PageBuilder,
        x: Float,
        width: Float,
        y: Float,
        text: String,
        fontSize: Float,
        bold: Boolean,
        color: Long,
    ) {
        val lineWidth = measurer.width(text, fontSize, bold)
        page.ops += ReceiptDrawOp.Text(
            x = x + max(0f, (width - lineWidth) / 2f), y = y, text = text,
            fontSize = fontSize, bold = bold, colorArgb = color, maxWidth = width,
        )
    }

    /** Ícones simples desenhados com retângulos (sem dependência externa). */
    private fun drawIcon(
        ops: MutableList<ReceiptDrawOp>,
        kind: IconKind,
        x: Float,
        y: Float,
        size: Float,
        color: Long,
    ) {
        fun r(rx: Float, ry: Float, rw: Float, rh: Float) {
            ops += ReceiptDrawOp.Rect(x + rx, y + ry, rw, rh, color)
        }
        val t = max(1f, size * 0.12f)
        when (kind) {
            IconKind.CALENDAR -> {
                drawBorder(ops, x, y, size, size, t, color)
                r(0f, size * 0.24f, size, t)
                r(size * 0.2f, size * 0.48f, size * 0.16f, size * 0.16f)
                r(size * 0.42f, size * 0.48f, size * 0.16f, size * 0.16f)
                r(size * 0.64f, size * 0.48f, size * 0.16f, size * 0.16f)
                r(size * 0.2f, size * 0.7f, size * 0.16f, size * 0.16f)
                r(size * 0.42f, size * 0.7f, size * 0.16f, size * 0.16f)
            }
            IconKind.CLOCK -> {
                drawBorder(ops, x, y, size, size, t, color)
                val cx = size / 2f
                val cy = size / 2f
                r(cx - t / 2f, cy - size * 0.28f, t, size * 0.28f)
                r(cx, cy - t / 2f, size * 0.22f, t)
            }
            IconKind.DOCUMENT -> {
                drawBorder(ops, x, y, size, size, t, color)
                r(size * 0.22f, size * 0.32f, size * 0.56f, t)
                r(size * 0.22f, size * 0.52f, size * 0.56f, t)
                r(size * 0.22f, size * 0.72f, size * 0.36f, t)
            }
            IconKind.CART -> {
                drawBorder(ops, x + size * 0.12f, y + size * 0.24f, size * 0.76f, size * 0.42f, t, color)
                r(size * 0.02f, size * 0.12f, size * 0.3f, t)
                r(size * 0.28f, size * 0.74f, size * 0.16f, size * 0.16f)
                r(size * 0.58f, size * 0.74f, size * 0.16f, size * 0.16f)
            }
            IconKind.SWAP -> {
                r(size * 0.08f, size * 0.28f, size * 0.84f, t)
                r(size * 0.08f, size * 0.62f, size * 0.84f, t)
                r(size * 0.08f, size * 0.28f, t, size * 0.3f)
                r(size * 0.78f, size * 0.42f, t, size * 0.3f)
            }
            IconKind.PERSON -> {
                r(size * 0.34f, size * 0.06f, size * 0.32f, size * 0.32f)
                r(size * 0.16f, size * 0.46f, size * 0.68f, size * 0.46f)
            }
            IconKind.CHAT -> {
                drawBorder(ops, x, y + size * 0.1f, size, size * 0.6f, t, color)
                r(size * 0.24f, size * 0.66f, size * 0.18f, size * 0.18f)
                r(size * 0.28f, size * 0.32f, size * 0.44f, t)
                r(size * 0.28f, size * 0.48f, size * 0.3f, t)
            }
        }
    }

    private fun drawCentered(
        page: PageBuilder,
        text: String,
        fontSize: Float,
        bold: Boolean,
        color: Long,
        target: ReceiptLayoutTarget,
        maxWidth: Float,
    ) {
        val lineWidth = measurer.width(text, fontSize, bold)
        val x = target.margin + max(0f, (maxWidth - lineWidth) / 2f)
        page.ops += ReceiptDrawOp.Text(
            x = x, y = page.y, text = text, fontSize = fontSize, bold = bold,
            colorArgb = color, maxWidth = maxWidth,
        )
        page.y += lineHeight(fontSize, target)
    }

    /** Borda por filetes finos (o renderizador só preenche retângulos). */
    private fun drawBorder(
        ops: MutableList<ReceiptDrawOp>,
        x: Float,
        y: Float,
        width: Float,
        height: Float,
        thickness: Float,
        color: Long,
    ) {
        ops += ReceiptDrawOp.Rect(x, y, width, thickness, color)
        ops += ReceiptDrawOp.Rect(x, y + height - thickness, width, thickness, color)
        ops += ReceiptDrawOp.Rect(x, y, thickness, height, color)
        ops += ReceiptDrawOp.Rect(x + width - thickness, y, thickness, height, color)
    }

    private fun gap(target: ReceiptLayoutTarget): Float = target.bodySize * 0.8f

    private fun hairline(target: ReceiptLayoutTarget): Float =
        max(0.6f, target.bodySize * 0.08f)

    private fun thickRule(target: ReceiptLayoutTarget): Float =
        max(1.2f, target.bodySize * 0.18f)

    private fun lineHeight(fontSize: Float, target: ReceiptLayoutTarget): Float =
        max(fontSize * target.lineSpacing, target.minFontSize)

    private fun wrap(
        text: String,
        fontSize: Float,
        bold: Boolean,
        maxWidth: Float,
    ): List<String> {
        val size = max(fontSize, MIN_FONT_FLOOR)
        val result = mutableListOf<String>()
        text.split('\n').forEach { paragraph ->
            val words = paragraph.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
            if (words.isEmpty()) {
                result += ""
                return@forEach
            }
            var current = StringBuilder()
            words.forEach { word ->
                val candidate = if (current.isEmpty()) word else "$current $word"
                if (current.isEmpty() || measurer.width(candidate, size, bold) <= maxWidth) {
                    if (measurer.width(word, size, bold) <= maxWidth) {
                        if (current.isNotEmpty()) current.append(' ')
                        current.append(word)
                    } else {
                        // Palavra maior que a largura: quebra por caractere.
                        if (current.isNotEmpty()) {
                            result += current.toString()
                            current = StringBuilder()
                        }
                        var chunk = StringBuilder()
                        word.forEach { char ->
                            if (measurer.width(chunk.toString() + char, size, bold) > maxWidth &&
                                chunk.isNotEmpty()
                            ) {
                                result += chunk.toString()
                                chunk = StringBuilder()
                            }
                            chunk.append(char)
                        }
                        if (chunk.isNotEmpty()) result += chunk.toString()
                    }
                } else {
                    result += current.toString()
                    current = StringBuilder(word)
                }
            }
            if (current.isNotEmpty()) result += current.toString()
        }
        return result.ifEmpty { listOf("") }
    }

    private class PageBuilder(
        val ops: MutableList<ReceiptDrawOp>,
        var y: Float,
    )

    private companion object {
        const val MIN_FONT_FLOOR: Float = 4f
    }
}
