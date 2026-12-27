package br.com.diecastcollector.data.ads

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import br.com.diecastcollector.domain.model.AdsFormat
import br.com.diecastcollector.domain.model.AdsTemplate
import br.com.diecastcollector.domain.model.AdvertisementContent
import br.com.diecastcollector.domain.model.AdvertisementKind
import java.io.ByteArrayOutputStream
import kotlin.math.max
import kotlin.math.min

/**
 * Arte do anúncio em JPEG (spec 038, R-005/R-006, contrato `ad-format.md`).
 *
 * Largura 1080 px; altura 1920 (vertical) ou 1080 (quadrado). Composição:
 * fundo decorativo em toda a peça, cabeçalho, título, fotografia como elemento principal
 * (ocupa a altura disponível, sem distorcer), preço em destaque, informações comerciais em
 * blocos com ícones e rodapé promocional. O layout mede as seções e distribui o espaço
 * restante pela altura; com mais informação reduz corpos e espaçamentos antes de reduzir a
 * foto. Cores fixas do modelo (não seguem o tema do app); JPEG sem EXIF/metadados.
 */
public class AdsImageWriter {

    private enum class InfoIcon { PAYMENT, PICKUP, CONTACT, LIST }

    private data class InfoBlock(val icon: InfoIcon, val label: String, val text: String)

    private class BlockMetrics(
        val block: InfoBlock,
        val lines: List<String>,
        val height: Float,
    )

    public fun write(
        content: AdvertisementContent,
        template: AdsTemplate,
        format: AdsFormat,
    ): ByteArray {
        val width = WIDTH
        val height = if (format == AdsFormat.VERTICAL) HEIGHT_VERTICAL else HEIGHT_SQUARE
        val palette = AdsStyle.palette(template)
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        drawBackground(canvas, width, height, palette, template)
        val heroBitmap = if (content.kind == AdvertisementKind.INDIVIDUAL) {
            content.items.first().photoBytes?.let { BitmapFactory.decodeByteArray(it, 0, it.size) }
        } else {
            null
        }
        try {
            drawContent(canvas, content, palette, format, heroBitmap)
        } finally {
            heroBitmap?.recycle()
        }
        drawFooter(canvas, content, palette, format)
        val out = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, out)
        bitmap.recycle()
        return out.toByteArray()
    }

    /** Fundo decorativo ocupando toda a arte, em todos os modelos. */
    private fun drawBackground(
        canvas: Canvas,
        width: Int,
        height: Int,
        palette: AdsPalette,
        template: AdsTemplate,
    ) {
        canvas.drawColor(palette.background)
        val w = width.toFloat()
        val h = height.toFloat()
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        when (template) {
            AdsTemplate.SPORT -> {
                paint.color = palette.primary
                // Faixa vermelha diagonal do topo direito até a base (ocupa toda a peça).
                canvas.drawPath(
                    Path().apply {
                        moveTo(w * 0.62f, 0f)
                        lineTo(w, 0f)
                        lineTo(w, h)
                        lineTo(w * 0.56f, h)
                        lineTo(w * 0.78f, h * 0.52f)
                        close()
                    },
                    paint,
                )
                paint.alpha = 200
                canvas.drawPath(
                    Path().apply {
                        moveTo(w * 0.84f, 0f)
                        lineTo(w * 0.92f, 0f)
                        lineTo(w * 0.36f, h)
                        lineTo(w * 0.28f, h)
                        close()
                    },
                    paint,
                )
                paint.alpha = 190
                paint.color = palette.secondary
                // Cunha amarela no topo esquerdo e risco diagonal na base (mais suaves para não competir com os blocos).
                canvas.drawPath(
                    Path().apply {
                        moveTo(0f, h * 0.30f)
                        lineTo(w * 0.20f, h * 0.35f)
                        lineTo(0f, h * 0.40f)
                        close()
                    },
                    paint,
                )
                canvas.drawPath(
                    Path().apply {
                        moveTo(0f, h * 0.80f)
                        lineTo(w * 0.30f, h * 0.72f)
                        lineTo(w * 0.32f, h * 0.77f)
                        lineTo(0f, h * 0.86f)
                        close()
                    },
                    paint,
                )
            }
            AdsTemplate.PREMIUM -> {
                paint.color = palette.panel
                paint.alpha = 150
                canvas.drawPath(
                    Path().apply {
                        moveTo(w * 0.52f, 0f)
                        lineTo(w, 0f)
                        lineTo(w, h)
                        lineTo(w * 0.34f, h)
                        close()
                    },
                    paint,
                )
                paint.alpha = 255
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = 5f
                paint.color = palette.primary
                canvas.drawRect(28f, 28f, w - 28f, h - 28f, paint)
                paint.strokeWidth = 2f
                canvas.drawRect(44f, 44f, w - 44f, h - 44f, paint)
            }
            AdsTemplate.PROMO -> {
                paint.color = palette.secondary
                paint.alpha = 210
                // Faixa laranja na borda direita, do topo à base.
                canvas.drawPath(
                    Path().apply {
                        moveTo(w * 0.86f, 0f)
                        lineTo(w, 0f)
                        lineTo(w, h)
                        lineTo(w * 0.70f, h)
                        close()
                    },
                    paint,
                )
                paint.color = palette.secondary
                paint.alpha = 190
                // Faixa laranja à esquerda, abaixo do bloco de título (não confunde com o preço amarelo).
                canvas.drawPath(
                    Path().apply {
                        moveTo(0f, h * 0.34f)
                        lineTo(0f, h)
                        lineTo(w * 0.12f, h)
                        lineTo(w * 0.18f, h * 0.34f)
                        close()
                    },
                    paint,
                )
                paint.color = palette.priceBackground
                paint.alpha = 110
                canvas.drawPath(
                    Path().apply {
                        moveTo(0f, h * 0.34f)
                        lineTo(w * 0.06f, h * 0.32f)
                        lineTo(0f, h * 0.52f)
                        close()
                    },
                    paint,
                )
                paint.alpha = 120
                paint.color = palette.secondary
                canvas.drawPath(
                    Path().apply {
                        moveTo(w * 0.26f, h)
                        lineTo(w * 0.46f, h)
                        lineTo(w * 0.64f, h * 0.60f)
                        lineTo(w * 0.54f, h * 0.60f)
                        close()
                    },
                    paint,
                )
            }
            AdsTemplate.BATCH -> {
                paint.color = palette.primary
                paint.alpha = 70
                canvas.drawPath(
                    Path().apply {
                        moveTo(w * 0.64f, 0f)
                        lineTo(w, 0f)
                        lineTo(w, h)
                        lineTo(w * 0.40f, h)
                        close()
                    },
                    paint,
                )
                paint.alpha = 190
                paint.color = palette.secondary
                // Risco amarelo do meio para a base, fora da área do título.
                canvas.drawPath(
                    Path().apply {
                        moveTo(w * 0.88f, h * 0.26f)
                        lineTo(w * 0.94f, h * 0.24f)
                        lineTo(w * 0.56f, h)
                        lineTo(w * 0.46f, h)
                        close()
                    },
                    paint,
                )
            }
        }
    }

    private fun drawFooter(
        canvas: Canvas,
        content: AdvertisementContent,
        palette: AdsPalette,
        format: AdsFormat,
    ) {
        val vertical = format == AdsFormat.VERTICAL
        val height = if (vertical) HEIGHT_VERTICAL.toFloat() else HEIGHT_SQUARE.toFloat()
        val footerHeight = if (vertical) FOOTER_VERTICAL else FOOTER_SQUARE
        val margin = if (vertical) 64f else 56f
        val maxWidth = WIDTH - margin * 2f
        val top = height - footerHeight

        val band = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = palette.badgeBackground }
        canvas.drawRect(0f, top, WIDTH.toFloat(), height, band)
        // Detalhe diagonal no rodapé (fecha a decoração ocupando toda a arte).
        val deco = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.priceBackground
            alpha = 110
        }
        canvas.drawPath(
            Path().apply {
                moveTo(WIDTH * 0.78f, top)
                lineTo(WIDTH * 0.90f, top)
                lineTo(WIDTH * 0.82f, height)
                lineTo(WIDTH * 0.70f, height)
                close()
            },
            deco,
        )

        val promo = content.promoText?.trim()?.takeIf { it.isNotEmpty() }
        if (promo != null) {
            val promoPaint = textPaint(palette.badgeText, if (vertical) 34f else 27f, bold = true)
            if (vertical) {
                // No vertical a marca já está no cabeçalho: o rodapé mostra só o CTA.
                val baseline = top + footerHeight / 2f + promoPaint.textSize * 0.35f
                canvas.drawText(fitText(promo, promoPaint, maxWidth), margin, baseline, promoPaint)
            } else {
                val brandPaint = textPaint(palette.badgeText, 16f, bold = false)
                brandPaint.alpha = 200
                canvas.drawText(fitText(promo, promoPaint, maxWidth), margin, top + 40f, promoPaint)
                // Nome da marca sempre em uma única linha limpa, sem quebra nem excesso.
                canvas.drawText(fitText(content.appName, brandPaint, maxWidth), margin, top + 78f, brandPaint)
            }
        } else {
            val brandPaint = textPaint(palette.badgeText, if (vertical) 32f else 26f, bold = true)
            val baseline = top + footerHeight / 2f + brandPaint.textSize * 0.35f
            canvas.drawText(fitText(content.appName, brandPaint, maxWidth), margin, baseline, brandPaint)
        }
    }

    private fun buildInfoBlocks(content: AdvertisementContent): List<InfoBlock> = buildList {
        if (content.kind == AdvertisementKind.BATCH) {
            val items = AdsContentMapper.visiblePhotos(content)
            val lines = items.map { "• " + AdsContentMapper.batchItemLine(it) }.toMutableList()
            if (content.items.size > items.size) {
                lines += "• e mais ${content.items.size - items.size} exemplares"
            }
            if (lines.isNotEmpty()) {
                add(InfoBlock(InfoIcon.LIST, "Itens do lote", lines.joinToString("\n")))
            }
        }

        val paymentLabels = AdsContentMapper.paymentLabels(
            content.paymentMethods,
            content.paymentOtherText,
        )
        val paymentParts = buildList {
            if (paymentLabels.isNotEmpty()) add(paymentLabels.joinToString(" • "))
            content.paymentCondition?.let {
                add(AdsContentMapper.paymentConditionLabel(it, content.paymentConditionText))
            }
        }
        if (paymentParts.isNotEmpty()) {
            add(InfoBlock(InfoIcon.PAYMENT, "Pagamento", paymentParts.joinToString(" • ")))
        }

        content.pickup?.let { pickup ->
            val text = AdsContentMapper.pickupLines(pickup)
                .filter { it.isNotBlank() }
                .joinToString(" • ")
            add(InfoBlock(InfoIcon.PICKUP, "Retirada", text))
        }

        content.contactText?.trim()?.takeIf { it.isNotEmpty() }?.let { contact ->
            add(InfoBlock(InfoIcon.CONTACT, "Contato", contact))
        }
    }

    private fun drawContent(
        canvas: Canvas,
        content: AdvertisementContent,
        palette: AdsPalette,
        format: AdsFormat,
        heroBitmap: Bitmap?,
    ) {
        val vertical = format == AdsFormat.VERTICAL
        val canvasHeight = if (vertical) HEIGHT_VERTICAL.toFloat() else HEIGHT_SQUARE.toFloat()
        val margin = if (vertical) 64f else 56f
        val maxWidth = WIDTH - margin * 2f
        val footerHeight = if (vertical) FOOTER_VERTICAL else FOOTER_SQUARE
        val contentTop = margin
        val contentBottom = canvasHeight - footerHeight - (if (vertical) 30f else 20f)
        val isBatch = content.kind == AdvertisementKind.BATCH

        val title = AdsContentMapper.title(content)
        val subtitle = AdsContentMapper.subtitle(content)
        val blocks = buildInfoBlocks(content)
        val hasInfo = blocks.isNotEmpty()
        val batchCount = AdsContentMapper.totalQuantity(content)
        val itemCount = content.items.size
        val summaryText = if (isBatch) {
            "$batchCount exemplares no total • $itemCount ${if (itemCount == 1) "item" else "itens"}"
        } else {
            null
        }
        val summarySize = if (vertical) 28f else 22f
        val summaryHeight = if (summaryText != null) summarySize * 1.28f else 0f

        val headerSize = if (vertical) 36f else 28f
        val accentH = if (vertical) 8f else 6f
        val accentGap = if (vertical) 14f else 10f
        val headerHeight = headerSize + accentGap + accentH
        val titleSize = if (vertical) 62f else 44f
        val subSize = if (vertical) 30f else 24f
        val titleSubGap = if (vertical) 8f else 4f
        val priceHeight = if (vertical) 204f else 146f
        val baseBody = if (vertical) 28f else 22f
        val baseLabel = if (vertical) 23f else 19f
        val baseGap = if (vertical) 24f else 15f
        val baseBlockGap = if (vertical) 14f else 10f
        val basePhotoMin = if (vertical) 380f else 210f
        val blockPadding = if (vertical) 22f else 15f
        val iconSize = if (vertical) 46f else 34f
        val iconTextGap = if (vertical) 18f else 12f

        var bodySize = baseBody
        var labelSize = baseLabel
        var sectionGap = baseGap
        var blockGap = baseBlockGap
        var photoMin = basePhotoMin
        var titlePaint = textPaint(palette.onBackground, titleSize, bold = true, serif = palette.serifTitle)
        var subPaint = textPaint(palette.primary, subSize, bold = true)
        var titleLines: List<String> = emptyList()
        var subLines: List<String> = emptyList()
        var metrics: List<BlockMetrics> = emptyList()
        var available = 0f
        val infoValueWidth = maxWidth - blockPadding * 2f - iconSize - iconTextGap

        for (attempt in 0..3) {
            val bodyFactor = 1f - attempt * 0.11f
            bodySize = baseBody * bodyFactor
            labelSize = baseLabel * max(0.72f, bodyFactor)
            sectionGap = baseGap * (1f - attempt * 0.17f)
            blockGap = baseBlockGap * (1f - attempt * 0.2f)
            photoMin = if (attempt >= 3) 0f else if (attempt >= 2) basePhotoMin * 0.6f else basePhotoMin

            titlePaint = textPaint(palette.onBackground, titleSize, bold = true, serif = palette.serifTitle)
            titleLines = wrap(title, titlePaint, maxWidth, maxLines = 2)
            subPaint = textPaint(palette.primary, subSize, bold = true)
            subLines = subtitle?.let { wrap(it, subPaint, maxWidth, maxLines = 2) } ?: emptyList()

            val valuePaint = colorPaint(palette.onPanel, bodySize)
            metrics = blocks.map { block ->
                val lines = wrap(block.text, valuePaint, infoValueWidth, maxLines = 8)
                val labelGap = if (vertical) 8f else 5f
                val h = blockPadding * 2f + labelSize + labelGap + lines.size * lineHeight(valuePaint)
                BlockMetrics(block, lines, h)
            }

            val titleH = titleLines.size * lineHeight(titlePaint)
            val subH = if (subLines.isNotEmpty()) titleSubGap + subLines.size * lineHeight(subPaint) else 0f
            val infoH = if (hasInfo) {
                metrics.sumOf { it.height.toDouble() }.toFloat() + blockGap * (metrics.size - 1)
            } else {
                0f
            }
            val gaps = (if (hasInfo) 4 else 3) + (if (summaryText != null) 1 else 0)
            val fixed = headerHeight + titleH + subH + summaryHeight + priceHeight + infoH + sectionGap * gaps
            available = contentBottom - contentTop - fixed
            if (available >= photoMin) break
        }

        val maxPhoto = max(0f, available)
        val photoH: Float = when {
            isBatch -> maxPhoto
            heroBitmap != null && !isBatch -> {
                val ideal = maxWidth * heroBitmap.height.toFloat() / heroBitmap.width.toFloat()
                ideal.coerceIn(min(photoMin, maxPhoto), maxPhoto)
            }
            else -> maxPhoto
        }
        val leftover = max(0f, maxPhoto - photoH)
        val gapSlots = (if (hasInfo) 4 else 3) + (if (summaryText != null) 1 else 0) + max(0, metrics.size - 1)
        val extra = if (gapSlots > 0) leftover / gapSlots else 0f
        val gap = sectionGap + extra

        var y = contentTop

        // Cabeçalho.
        val headerPaint = textPaint(palette.onBackground, headerSize, bold = true)
        canvas.drawText(fitText(content.appName, headerPaint, maxWidth), margin, y + headerPaint.textSize, headerPaint)
        y += headerSize + accentGap
        canvas.drawRect(
            margin,
            y,
            margin + 180f,
            y + accentH,
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = palette.primary },
        )
        y += accentH + gap

        // Título e subtítulo.
        y = drawLinesAt(canvas, titleLines, margin, y, titlePaint, maxWidth)
        if (subLines.isNotEmpty()) {
            y += titleSubGap
            y = drawLinesAt(canvas, subLines, margin, y, subPaint, maxWidth)
        }
        y += gap

        // Fotografia como elemento principal.
        val photoRect = RectF(margin, y, margin + maxWidth, y + photoH)
        if (isBatch) {
            drawPhotoGrid(canvas, content, photoRect, palette, vertical)
        } else {
            drawPhoto(canvas, heroBitmap, photoRect, palette, vertical)
        }
        y += photoH + gap

        // Resumo de quantidade do lote.
        if (summaryText != null) {
            val summaryPaint = textPaint(palette.onBackground, summarySize, bold = true)
            summaryPaint.textAlign = Paint.Align.CENTER
            canvas.drawText(
                fitText(summaryText, summaryPaint, maxWidth),
                margin + maxWidth / 2f,
                y + summaryPaint.textSize,
                summaryPaint,
            )
            y += summaryHeight + gap
        }

        // Preço em maior destaque.
        drawPriceBlock(canvas, content, palette, margin, y, maxWidth, priceHeight, vertical)
        y += priceHeight

        // Informações comerciais em blocos com ícones.
        if (hasInfo) {
            y += gap
            val valuePaint = colorPaint(palette.onPanel, bodySize)
            val labelPaint = textPaint(palette.primary, labelSize, bold = true)
            val labelGap = if (vertical) 8f else 5f
            metrics.forEachIndexed { index, item ->
                drawInfoBlock(
                    canvas = canvas,
                    metrics = item,
                    palette = palette,
                    left = margin,
                    top = y,
                    width = maxWidth,
                    height = item.height,
                    padding = blockPadding,
                    iconSize = iconSize,
                    iconTextGap = iconTextGap,
                    labelGap = labelGap,
                    labelPaint = labelPaint,
                    valuePaint = valuePaint,
                )
                y += item.height
                if (index < metrics.lastIndex) y += blockGap + extra
            }
        }
    }

    private fun drawPriceBlock(
        canvas: Canvas,
        content: AdvertisementContent,
        palette: AdsPalette,
        left: Float,
        top: Float,
        width: Float,
        height: Float,
        vertical: Boolean,
    ) {
        val rect = RectF(left, top, left + width, top + height)
        val bg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = palette.priceBackground }
        canvas.drawRoundRect(rect, 30f, 30f, bg)
        // Brilho diagonal discreto no bloco de preço.
        val sheen = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.onBackground
            alpha = 22
        }
        canvas.save()
        canvas.clipRect(rect)
        canvas.drawPath(
            Path().apply {
                moveTo(left + width * 0.62f, top)
                lineTo(left + width * 0.78f, top)
                lineTo(left + width * 0.60f, top + height)
                lineTo(left + width * 0.44f, top + height)
                close()
            },
            sheen,
        )
        canvas.restore()

        val isBatch = content.kind == AdvertisementKind.BATCH
        val batchTotal = if (isBatch) content.batchPrice else null
        val priceLabel: String? = when {
            isBatch && batchTotal != null -> "Preço do lote completo"
            isBatch -> "Preço por unidade"
            else -> null
        }
        val priceText: String = when (content.kind) {
            AdvertisementKind.INDIVIDUAL -> AdsContentMapper.priceText(content.items.first().unitPrice)
            AdvertisementKind.BATCH -> {
                if (batchTotal != null) {
                    AdsContentMapper.priceText(batchTotal)
                } else {
                    val lowest = content.items.mapNotNull { it.unitPrice }.minByOrNull { it.cents }
                    if (lowest != null) "a partir de ${AdsContentMapper.priceText(lowest)}" else null
                }
            }
        }.orEmpty()

        val conditionLabel = AdsContentMapper.priceModeLabel(content.priceMode)
        val conditionPaint = textPaint(
            palette.priceConditionText,
            if (vertical) 28f else 21f,
            bold = false,
        )
        conditionPaint.textAlign = Paint.Align.CENTER
        val centerX = left + width / 2f
        val conditionBaseline = top + height - (if (vertical) 22f else 16f)

        val labelPaint = if (priceLabel != null) {
            textPaint(
                palette.priceConditionText,
                if (vertical) 26f else 20f,
                bold = true,
            ).apply { textAlign = Paint.Align.CENTER }
        } else {
            null
        }
        if (priceLabel != null && labelPaint != null) {
            val labelBaseline = top + (if (vertical) 22f else 16f) + labelPaint.textSize
            canvas.drawText(fitText(priceLabel, labelPaint, width - 72f), centerX, labelBaseline, labelPaint)
        }

        val maxPriceWidth = width - 72f
        var priceSize = if (vertical) 104f else 78f
        val minPriceSize = if (vertical) 56f else 42f
        while (priceSize > minPriceSize && measureText(priceText, priceSize) > maxPriceWidth) {
            priceSize -= 4f
        }
        val pricePaint = textPaint(
            palette.priceText,
            priceSize,
            bold = true,
        )
        val selected = fitText(priceText, pricePaint, maxPriceWidth)
        pricePaint.textAlign = Paint.Align.CENTER
        val priceAreaTop = if (priceLabel != null && labelPaint != null) {
            top + (if (vertical) 22f else 16f) + labelPaint.textSize
        } else {
            top
        }
        val priceAreaCenter = (priceAreaTop + top + height - conditionPaint.textSize) / 2f
        val baseline = priceAreaCenter + pricePaint.textSize * 0.34f
        if (selected.isNotEmpty()) canvas.drawText(selected, centerX, baseline, pricePaint)
        canvas.drawText(conditionLabel, centerX, conditionBaseline, conditionPaint)
    }

    private fun drawInfoBlock(
        canvas: Canvas,
        metrics: BlockMetrics,
        palette: AdsPalette,
        left: Float,
        top: Float,
        width: Float,
        height: Float,
        padding: Float,
        iconSize: Float,
        iconTextGap: Float,
        labelGap: Float,
        labelPaint: Paint,
        valuePaint: Paint,
    ) {
        val rect = RectF(left, top, left + width, top + height)
        // Bloco opaco: a decoração do fundo não atravessa o painel de informação.
        val bg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = palette.panel }
        canvas.drawRoundRect(rect, 26f, 26f, bg)

        val iconCx = left + padding + iconSize / 2f
        val iconCy = top + height / 2f
        drawIcon(canvas, metrics.block.icon, iconCx, iconCy, iconSize, palette.panel, palette.primary)

        val textX = left + padding + iconSize + iconTextGap
        val maxTextWidth = width - padding * 2f - iconSize - iconTextGap
        canvas.drawText(metrics.block.label, textX, top + padding + labelPaint.textSize, labelPaint)
        drawLinesAt(
            canvas,
            metrics.lines,
            textX,
            top + padding + labelPaint.textSize + labelGap,
            valuePaint,
            maxTextWidth,
        )
    }

    /** Ícones vetoriais simples desenhados no Canvas (sem biblioteca nem marca de terceiro). */
    private fun drawIcon(
        canvas: Canvas,
        icon: InfoIcon,
        cx: Float,
        cy: Float,
        size: Float,
        panelColor: Int,
        color: Int,
    ) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color }
        when (icon) {
            InfoIcon.PAYMENT -> {
                val halfW = size * 0.55f
                val halfH = size * 0.36f
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = size * 0.12f
                val card = RectF(cx - halfW, cy - halfH, cx + halfW, cy + halfH)
                canvas.drawRoundRect(card, size * 0.12f, size * 0.12f, paint)
                canvas.drawLine(
                    cx - halfW,
                    cy - halfH * 0.25f,
                    cx + halfW,
                    cy - halfH * 0.25f,
                    paint,
                )
                paint.style = Paint.Style.FILL
                canvas.drawCircle(cx - halfW * 0.45f, cy + halfH * 0.45f, size * 0.08f, paint)
            }
            InfoIcon.PICKUP -> {
                val r = size * 0.30f
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = size * 0.11f
                canvas.drawCircle(cx, cy - size * 0.16f, r, paint)
                paint.style = Paint.Style.FILL
                canvas.drawPath(
                    Path().apply {
                        moveTo(cx - r * 0.86f, cy - size * 0.02f)
                        lineTo(cx + r * 0.86f, cy - size * 0.02f)
                        lineTo(cx, cy + size * 0.50f)
                        close()
                    },
                    paint,
                )
                val inner = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = panelColor }
                canvas.drawCircle(cx, cy - size * 0.16f, size * 0.11f, inner)
            }
            InfoIcon.CONTACT -> {
                val halfW = size * 0.52f
                val halfH = size * 0.36f
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = size * 0.11f
                val bubble = RectF(cx - halfW, cy - halfH - size * 0.05f, cx + halfW, cy + halfH - size * 0.05f)
                canvas.drawRoundRect(bubble, size * 0.22f, size * 0.22f, paint)
                paint.style = Paint.Style.FILL
                canvas.drawPath(
                    Path().apply {
                        moveTo(cx - halfW * 0.45f, cy + halfH * 0.85f)
                        lineTo(cx - halfW * 0.20f, cy + halfH * 0.85f)
                        lineTo(cx - halfW * 0.50f, cy + halfH * 1.20f)
                        close()
                    },
                    paint,
                )
            }
            InfoIcon.LIST -> {
                paint.style = Paint.Style.FILL
                val lineH = size * 0.12f
                val dotR = size * 0.09f
                for (i in 0..2) {
                    val rowCy = cy + (i - 1) * size * 0.32f
                    canvas.drawCircle(cx - size * 0.42f, rowCy, dotR, paint)
                    canvas.drawRoundRect(
                        RectF(
                            cx - size * 0.22f,
                            rowCy - lineH / 2f,
                            cx + size * 0.50f,
                            rowCy + lineH / 2f,
                        ),
                        lineH / 2f,
                        lineH / 2f,
                        paint,
                    )
                }
            }
        }
    }

    private fun drawPhotoGrid(
        canvas: Canvas,
        content: AdvertisementContent,
        area: RectF,
        palette: AdsPalette,
        vertical: Boolean,
    ) {
        val items = AdsContentMapper.visiblePhotos(content)
        if (items.isEmpty()) return
        val maxColumns = if (vertical) 2 else 3
        val columns = min(items.size, maxColumns).coerceAtLeast(1)
        val maxRows = if (vertical) 3 else 2
        val rows = ((items.size + columns - 1) / columns).coerceIn(1, maxRows)
        val gap = if (vertical) 14f else 10f
        val cellWidth = (area.width() - gap * (columns - 1)) / columns
        val maxCellHeight = (area.height() - gap * (rows - 1)) / rows
        // Cartões quase quadrados, centralizados na área da grade (sem vãos vazios).
        val cellHeight = min(maxCellHeight, cellWidth * 1.05f)
        val gridHeight = rows * cellHeight + gap * (rows - 1)
        val startTop = area.top + max(0f, (area.height() - gridHeight) / 2f)
        items.take(columns * rows).forEachIndexed { index, item ->
            val column = index % columns
            val row = index / columns
            val left = area.left + column * (cellWidth + gap)
            val top = startTop + row * (cellHeight + gap)
            val cell = RectF(left, top, left + cellWidth, top + cellHeight)
            val bytes = item.photoBytes
            val bitmap = bytes?.let { BitmapFactory.decodeByteArray(it, 0, it.size) }
            try {
                drawPhoto(canvas, bitmap, cell, palette, vertical)
            } finally {
                bitmap?.recycle()
            }
            val label = buildString {
                append(item.modelName.trim())
                if (item.quantity > 1) append(" (${item.quantity} un.)")
            }
            drawPhotoLabel(canvas, label, cell, palette, vertical)
        }
    }

    /** Etiqueta escura sobre o canto da foto, com o nome do item do lote. */
    private fun drawPhotoLabel(
        canvas: Canvas,
        label: String,
        area: RectF,
        palette: AdsPalette,
        vertical: Boolean,
    ) {
        val textSize = if (vertical) 22f else 16f
        val padX = if (vertical) 14f else 10f
        val padY = if (vertical) 8f else 6f
        val inset = if (vertical) 14f else 10f
        val maxTextWidth = area.width() - inset * 2f - padX * 2f
        if (maxTextWidth <= 0f) return
        val paint = textPaint(palette.onBackground, textSize, bold = true)
        val text = fitText(label.trim(), paint, maxTextWidth)
        val textWidth = paint.measureText(text)
        val chipHeight = textSize * 1.28f + padY * 2f
        val chip = RectF(
            area.left + inset,
            area.top + inset,
            area.left + inset + textWidth + padX * 2f,
            area.top + inset + chipHeight,
        )
        val bg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.background
            alpha = 235
        }
        canvas.drawRoundRect(chip, chipHeight / 2f, chipHeight / 2f, bg)
        canvas.drawText(text, chip.left + padX, chip.top + padY + paint.textSize * 0.96f, paint)
    }

    private fun drawPhoto(
        canvas: Canvas,
        bitmap: Bitmap?,
        area: RectF,
        palette: AdsPalette,
        vertical: Boolean,
    ) {
        val panel = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = palette.panel }
        canvas.drawRoundRect(area, 28f, 28f, panel)
        if (bitmap == null) {
            val iconSize = if (vertical) 84f else 56f
            drawCameraPlaceholder(canvas, area.centerX(), area.centerY() - iconSize * 0.35f, iconSize, palette.onPanel)
            val placeholder = textPaint(palette.onPanel, if (vertical) 32f else 24f, bold = false)
            placeholder.textAlign = Paint.Align.CENTER
            canvas.drawText(
                "Sem foto",
                area.centerX(),
                area.centerY() + iconSize * 0.55f + placeholder.textSize,
                placeholder,
            )
            return
        }
        // Leve respiro interno para a foto não encostar na borda do painel.
        val inset = if (vertical) 20f else 14f
        val availableWidth = area.width() - inset * 2f
        val availableHeight = area.height() - inset * 2f
        if (availableWidth <= 0f || availableHeight <= 0f) return
        // Mantém a proporção original da fotografia (ajuste por contenção, nunca estica).
        val scale = min(availableWidth / bitmap.width, availableHeight / bitmap.height)
        val drawWidth = bitmap.width * scale
        val drawHeight = bitmap.height * scale
        val left = area.centerX() - drawWidth / 2f
        val top = area.centerY() - drawHeight / 2f
        val dst = RectF(left, top, left + drawWidth, top + drawHeight)
        val photoRadius = 18f
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { isFilterBitmap = true }
        // Recorte com cantos arredondados e moldura fina na cor de destaque do modelo.
        canvas.save()
        canvas.clipPath(
            Path().apply { addRoundRect(dst, photoRadius, photoRadius, Path.Direction.CW) },
        )
        canvas.drawBitmap(bitmap, null, dst, paint)
        canvas.restore()
        val frame = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = if (vertical) 4f else 3f
            color = palette.primary
            alpha = 200
        }
        canvas.drawRoundRect(dst, photoRadius, photoRadius, frame)
    }

    private fun drawCameraPlaceholder(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        size: Float,
        color: Int,
    ) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color
            alpha = 140
            style = Paint.Style.STROKE
            strokeWidth = size * 0.08f
        }
        val body = RectF(cx - size * 0.55f, cy - size * 0.34f, cx + size * 0.55f, cy + size * 0.40f)
        canvas.drawRoundRect(body, size * 0.12f, size * 0.12f, paint)
        canvas.drawCircle(cx, cy + size * 0.03f, size * 0.21f, paint)
        paint.style = Paint.Style.FILL
        canvas.drawRoundRect(
            RectF(cx - size * 0.22f, cy - size * 0.48f, cx + size * 0.10f, cy - size * 0.32f),
            size * 0.05f,
            size * 0.05f,
            paint,
        )
    }

    private fun drawLinesAt(
        canvas: Canvas,
        lines: List<String>,
        x: Float,
        top: Float,
        paint: Paint,
        maxWidth: Float,
    ): Float {
        var baseline = top + paint.textSize
        val step = lineHeight(paint)
        lines.forEachIndexed { index, line ->
            val value = if (index == lines.lastIndex) fitText(line, paint, maxWidth) else line
            canvas.drawText(value, x, baseline, paint)
            baseline += step
        }
        return top + lines.size * step
    }

    private fun lineHeight(paint: Paint): Float = paint.textSize * 1.28f

    /** Quebra em até `maxLines` linhas (respeita `\n`); o excesso vira reticências na última linha. */
    private fun wrap(text: String, paint: Paint, maxWidth: Float, maxLines: Int): List<String> {
        val paragraphs = text.trim().split('\n')
        val lines = mutableListOf<String>()
        for (paragraph in paragraphs) {
            val words = paragraph.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
            if (words.isEmpty()) continue
            var current = ""
            for (word in words) {
                val candidate = if (current.isEmpty()) word else "$current $word"
                if (current.isEmpty() || paint.measureText(candidate) <= maxWidth) {
                    current = candidate
                } else {
                    lines += current
                    current = word
                }
            }
            if (current.isNotEmpty()) lines += current
        }
        if (lines.isEmpty()) return emptyList()
        if (lines.size <= maxLines) return lines.map { fitText(it, paint, maxWidth) }
        val trimmed = lines.take(maxLines).toMutableList()
        var cut = trimmed.last()
        while (cut.isNotEmpty() && paint.measureText("$cut…") > maxWidth) cut = cut.dropLast(1)
        trimmed[trimmed.lastIndex] = "$cut…"
        return trimmed
    }

    private fun measureText(text: String, size: Float): Float {
        val paint = textPaint(0, size, bold = true)
        return paint.measureText(text)
    }

    private fun fitText(text: String, paint: Paint, maxWidth: Float): String {
        if (text.isEmpty() || paint.measureText(text) <= maxWidth) return text
        var cut = text
        while (cut.isNotEmpty() && paint.measureText("$cut…") > maxWidth) cut = cut.dropLast(1)
        return "$cut…"
    }

    private fun colorPaint(color: Int, size: Float = 28f): Paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        this.color = color
        textSize = size
    }

    private fun textPaint(
        color: Int,
        size: Float,
        bold: Boolean,
        serif: Boolean = false,
    ): Paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        this.color = color
        textSize = size
        typeface = Typeface.create(
            if (serif) Typeface.SERIF else Typeface.SANS_SERIF,
            if (bold) Typeface.BOLD else Typeface.NORMAL,
        )
    }

    public companion object {
        public const val WIDTH: Int = 1080
        public const val HEIGHT_VERTICAL: Int = 1920
        public const val HEIGHT_SQUARE: Int = 1080
        private const val FOOTER_VERTICAL: Float = 136f
        private const val FOOTER_SQUARE: Float = 104f
        public const val JPEG_QUALITY: Int = 92
        public const val MIME_TYPE: String = "image/jpeg"
    }
}
