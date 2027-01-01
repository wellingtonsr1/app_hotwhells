package br.com.diecastcollector.data.ads

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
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
                paint.alpha = 195
                // Faixa vermelha diagonal começando mais à direita no topo para não cruzar o título.
                canvas.drawPath(
                    Path().apply {
                        moveTo(w * 0.78f, 0f)
                        lineTo(w, 0f)
                        lineTo(w, h)
                        lineTo(w * 0.58f, h)
                        lineTo(w * 0.80f, h * 0.52f)
                        close()
                    },
                    paint,
                )
                paint.alpha = 165
                canvas.drawPath(
                    Path().apply {
                        moveTo(w * 0.88f, 0f)
                        lineTo(w * 0.95f, 0f)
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
            // SPEC 042 — Minimalista: moldura fina, linhas discretas e detalhe vermelho.
            AdsTemplate.MINIMAL -> {
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = 3f
                paint.color = palette.blockBorder ?: 0xFFD8DCE2.toInt()
                canvas.drawRect(28f, 28f, w - 28f, h - 28f, paint)
                paint.style = Paint.Style.FILL
                paint.color = palette.primary
                paint.alpha = 26
                canvas.drawRect(28f, h * 0.62f, w - 28f, h * 0.62f + 2f, paint)
                canvas.drawRect(28f, h * 0.86f, w - 28f, h * 0.86f + 2f, paint)
                paint.alpha = 255
                paint.color = palette.secondary
                canvas.drawRect(28f, 28f, w * 0.24f, 44f, paint)
            }
            // SPEC 042 — Futurista: gradiente escuro, grade digital, molduras angulares e luz.
            AdsTemplate.FUTURISTIC -> {
                paint.shader = LinearGradient(
                    0f,
                    0f,
                    w,
                    h,
                    intArrayOf(0xFF0B1930.toInt(), 0xFF05070F.toInt(), 0xFF140C28.toInt()),
                    floatArrayOf(0f, 0.55f, 1f),
                    Shader.TileMode.CLAMP,
                )
                canvas.drawRect(0f, 0f, w, h, paint)
                paint.shader = null
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = 2f
                paint.color = palette.primary
                paint.alpha = 24
                for (i in 1..7) {
                    val gx = w * i / 8f
                    canvas.drawLine(gx, 0f, gx, h, paint)
                }
                for (i in 1..9) {
                    val gy = h * i / 10f
                    canvas.drawLine(0f, gy, w, gy, paint)
                }
                paint.style = Paint.Style.FILL
                paint.alpha = 185
                paint.color = palette.secondary
                canvas.drawPath(
                    Path().apply {
                        moveTo(w, 0f)
                        lineTo(w, h * 0.32f)
                        lineTo(w * 0.74f, 0f)
                        close()
                    },
                    paint,
                )
                paint.alpha = 60
                paint.color = palette.primary
                canvas.drawPath(
                    Path().apply {
                        moveTo(0f, h)
                        lineTo(w * 0.44f, h)
                        lineTo(0f, h * 0.64f)
                        close()
                    },
                    paint,
                )
                // Cantos luminosos (molduras angulares).
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = 6f
                paint.alpha = 230
                paint.color = palette.primary
                val inset = 26f
                val arm = 84f
                fun bracket(x: Float, y: Float, dx: Float, dy: Float) {
                    canvas.drawPath(
                        Path().apply {
                            moveTo(x, y + dy * arm)
                            lineTo(x, y)
                            lineTo(x + dx * arm, y)
                        },
                        paint,
                    )
                }
                bracket(inset, inset, 1f, 1f)
                bracket(w - inset, inset, -1f, 1f)
                bracket(inset, h - inset, 1f, -1f)
                bracket(w - inset, h - inset, -1f, -1f)
                paint.style = Paint.Style.FILL
                paint.alpha = 160
                canvas.drawCircle(w - 66f, 66f, 8f, paint)
                paint.color = palette.secondary
                canvas.drawCircle(66f, h - 66f, 8f, paint)
            }
            // SPEC 042 — Racing: faixas de velocidade, bandeira quadriculada e detalhe amarelo.
            AdsTemplate.RACING -> {
                paint.color = palette.secondary
                paint.alpha = 230
                canvas.drawRect(0f, 0f, w, 14f, paint)
                paint.color = palette.primary
                paint.alpha = 215
                // Três faixas diagonais de velocidade na lateral esquerda.
                for (i in 0..2) {
                    val topY = h * (0.34f + i * 0.16f)
                    canvas.drawPath(
                        Path().apply {
                            moveTo(0f, topY)
                            lineTo(w * 0.16f, topY - w * 0.12f)
                            lineTo(w * 0.16f, topY - w * 0.12f + 26f)
                            lineTo(0f, topY + 26f)
                            close()
                        },
                        paint,
                    )
                }
                // Bandeira quadriculada no canto superior direito e faixa na lateral direita.
                val cell = 30f
                paint.color = 0xFFFFFFFF.toInt()
                paint.alpha = 235
                for (row in 0..2) {
                    for (col in 0..3) {
                        if ((row + col) % 2 == 0) {
                            val fx = w - 152f + col * cell
                            canvas.drawRect(fx, row * cell, fx + cell, (row + 1) * cell, paint)
                        }
                    }
                }
                val sideRows = (h / cell).toInt()
                for (row in 0 until sideRows) {
                    if (row % 2 == 0) {
                        canvas.drawRect(w - cell, row * cell, w, (row + 1) * cell, paint)
                    }
                }
            }
            // SPEC 042 — Vintage: moldura dupla retrô, arcos ornamentais e papel envelhecido.
            AdsTemplate.VINTAGE -> {
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = 5f
                paint.color = 0xFF6B4E33.toInt()
                canvas.drawRect(24f, 24f, w - 24f, h - 24f, paint)
                paint.strokeWidth = 2f
                paint.color = palette.primary
                canvas.drawRect(42f, 42f, w - 42f, h - 42f, paint)
                // Arcos ornamentais nos quatro cantos internos.
                paint.strokeWidth = 4f
                paint.color = palette.secondary
                paint.alpha = 170
                val r = 64f
                canvas.drawArc(RectF(42f, 42f, 42f + 2f * r, 42f + 2f * r), 0f, 90f, false, paint)
                canvas.drawArc(RectF(w - 42f - 2f * r, 42f, w - 42f, 42f + 2f * r), 90f, 90f, false, paint)
                canvas.drawArc(RectF(42f, h - 42f - 2f * r, 42f + 2f * r, h - 42f), 270f, 90f, false, paint)
                canvas.drawArc(RectF(w - 42f - 2f * r, h - 42f - 2f * r, w - 42f, h - 42f), 180f, 90f, false, paint)
                // Losangos discretos no centro das bordas superior e inferior.
                paint.style = Paint.Style.FILL
                paint.color = palette.primary
                paint.alpha = 190
                fun diamond(cx: Float, cy: Float, size: Float) {
                    canvas.drawPath(
                        Path().apply {
                            moveTo(cx, cy - size)
                            lineTo(cx + size, cy)
                            lineTo(cx, cy + size)
                            lineTo(cx - size, cy)
                            close()
                        },
                        paint,
                    )
                }
                diamond(w / 2f, 33f, 14f)
                diamond(w / 2f, h - 33f, 14f)
                // Textura de papel envelhecido determinística (pontos de baixa opacidade).
                paint.color = 0xFF8C6A3F.toInt()
                for (i in 0 until 170) {
                    val fx = ((i * 197 + 13) % 1000) / 1000f * w
                    val fy = ((i * 383 + 41) % 1000) / 1000f * h
                    val rad = 3f + ((i * 53) % 9)
                    paint.alpha = 14 + (i % 3) * 7
                    canvas.drawCircle(fx, fy, rad, paint)
                }
            }
            // SPEC 042 — Luxo: gradiente metálico, brilho diagonal, molduras finas champanhe.
            AdsTemplate.LUXURY -> {
                paint.shader = LinearGradient(
                    0f,
                    0f,
                    w,
                    h,
                    intArrayOf(
                        0xFF17171A.toInt(),
                        0xFF0A0A0B.toInt(),
                        0xFF101012.toInt(),
                        0xFF060607.toInt(),
                    ),
                    floatArrayOf(0f, 0.35f, 0.7f, 1f),
                    Shader.TileMode.CLAMP,
                )
                canvas.drawRect(0f, 0f, w, h, paint)
                paint.shader = null
                paint.color = 0xFFFFFFFF.toInt()
                paint.alpha = 12
                canvas.drawPath(
                    Path().apply {
                        moveTo(w * 0.62f, 0f)
                        lineTo(w * 0.74f, 0f)
                        lineTo(w * 0.30f, h)
                        lineTo(w * 0.18f, h)
                        close()
                    },
                    paint,
                )
                paint.color = palette.primary
                paint.alpha = 10
                canvas.drawPath(
                    Path().apply {
                        moveTo(w * 0.80f, 0f)
                        lineTo(w * 0.85f, 0f)
                        lineTo(w * 0.42f, h)
                        lineTo(w * 0.37f, h)
                        close()
                    },
                    paint,
                )
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = 2f
                paint.color = palette.secondary
                paint.alpha = 225
                canvas.drawRect(30f, 30f, w - 30f, h - 30f, paint)
                paint.strokeWidth = 1f
                paint.color = palette.primary
                paint.alpha = 160
                canvas.drawRect(44f, 44f, w - 44f, h - 44f, paint)
                paint.alpha = 55
                canvas.drawLine(w * 0.08f, 44f, w * 0.08f, h - 44f, paint)
                canvas.drawLine(w * 0.92f, 44f, w * 0.92f, h - 44f, paint)
            }
            // SPEC 042 — Catálogo: grade, divisórias, faixa azul lateral e moldura retangular.
            AdsTemplate.CATALOG -> {
                paint.color = 0xFFDCE3EA.toInt()
                var gy = 160f
                while (gy < h - 80f) {
                    canvas.drawRect(56f, gy, w - 56f, gy + 2f, paint)
                    gy += 160f
                }
                paint.color = palette.primary
                canvas.drawRect(0f, 0f, 18f, h, paint)
                paint.color = palette.secondary
                canvas.drawRect(0f, 0f, 18f, h * 0.10f, paint)
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = 4f
                paint.color = palette.blockBorder ?: 0xFFC9D2DC.toInt()
                canvas.drawRect(56f, 56f, w - 56f, h - 56f, paint)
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
        val promo = content.promoText?.trim()?.takeIf { it.isNotEmpty() }
        // Sem texto promocional a marca já está no cabeçalho: evita duplicá-la e mantém
        // apenas uma faixa decorativa compacta no rodapé (P-16).
        val footerHeight = if (promo != null) {
            if (vertical) FOOTER_VERTICAL else FOOTER_SQUARE
        } else {
            if (vertical) FOOTER_NO_PROMO_VERTICAL else FOOTER_NO_PROMO_SQUARE
        }
        val margin = if (vertical) 64f else 56f
        val maxWidth = WIDTH - margin * 2f
        val top = height - footerHeight

        val band = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = palette.badgeBackground }
        canvas.drawRect(0f, top, WIDTH.toFloat(), height, band)
        // Detalhe diagonal no rodapé (fecha a decoração ocupando toda a arte).
        if (palette.footerSlash) {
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
        }

        if (promo != null) {
            // Quebra em até 2 linhas sem truncar o limite de 80 caracteres (P-08 / ad-format.md).
            var promoSize = if (vertical) 34f else 28f
            val minPromoSize = if (vertical) 28f else 24f
            var promoPaint = textPaint(palette.badgeText, promoSize, bold = true)
            var lines = wrap(promo, promoPaint, maxWidth, maxLines = 2)
            while (promoSize > minPromoSize && (lines.lastOrNull()?.endsWith("…") == true || lines.size > 2)) {
                promoSize -= 2f
                promoPaint = textPaint(palette.badgeText, promoSize, bold = true)
                lines = wrap(promo, promoPaint, maxWidth, maxLines = 2)
            }
            val fm = promoPaint.fontMetrics
            val step = (fm.descent - fm.ascent) * 1.12f
            val blockH = if (lines.size <= 1) (fm.descent - fm.ascent) else step + (fm.descent - fm.ascent)
            val startY = top + (footerHeight - blockH) / 2f - fm.ascent
            lines.forEachIndexed { idx, line ->
                canvas.drawText(line, margin, startY + idx * step, promoPaint)
            }
        }
    }

    private fun buildInfoBlocks(content: AdvertisementContent): List<InfoBlock> = buildList {
        if (content.kind == AdvertisementKind.BATCH) {
            val items = AdsContentMapper.visiblePhotos(content)
            val lines = items.map { "• " + AdsContentMapper.batchItemLine(it) }.toMutableList()
            if (content.items.size > items.size) {
                val extraItems = content.items.size - items.size
                val extraUnits = content.items.drop(items.size).sumOf { it.quantity }
                val itemsWord = if (extraItems == 1) "item" else "itens"
                lines += if (extraUnits != extraItems) {
                    val unitsWord = if (extraUnits == 1) "exemplar" else "exemplares"
                    "• e mais $extraItems $itemsWord ($extraUnits $unitsWord)"
                } else {
                    "• e mais $extraItems $itemsWord"
                }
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
        val hasPromo = !content.promoText.isNullOrBlank()
        val footerHeight = if (hasPromo) {
            if (vertical) FOOTER_VERTICAL else FOOTER_SQUARE
        } else {
            if (vertical) FOOTER_NO_PROMO_VERTICAL else FOOTER_NO_PROMO_SQUARE
        }
        val contentTop = margin
        val contentBottom = canvasHeight - footerHeight - (if (vertical) 28f else 18f)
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
        val baseSummarySize = if (vertical) 28f else 20f

        val baseHeaderSize = if (vertical) 36f else 26f
        val accentH = if (vertical) 8f else 5f
        val accentGap = if (vertical) 12f else 8f
        val baseTitleSize = if (vertical) 62f else 42f
        val baseSubSize = if (vertical) 30f else 21f
        val titleSubGap = if (vertical) 8f else 4f
        val basePriceHeight = if (vertical) 208f else 138f
        val baseBody = if (vertical) 27f else 19f
        val baseLabel = if (vertical) 22f else 16f
        val baseGap = if (vertical) 22f else 12f
        val baseBlockGap = if (vertical) 14f else 8f
        // Garante espaço real para fotos em todos os cenários (especialmente Lote quadrado P-01).
        val basePhotoMin = when {
            isBatch && vertical -> 520f
            isBatch && !vertical -> 310f
            vertical -> 420f
            else -> 250f
        }
        val baseBlockPadding = if (vertical) 20f else 11f
        val baseIconSize = if (vertical) 44f else 28f
        val baseIconTextGap = if (vertical) 16f else 10f

        var headerSize = baseHeaderSize
        var headerHeight = headerSize + accentGap + accentH
        var summarySize = baseSummarySize
        var summaryHeight = if (summaryText != null) summarySize * 1.24f else 0f
        var priceHeight = basePriceHeight
        var bodySize = baseBody
        var labelSize = baseLabel
        var sectionGap = baseGap
        var blockGap = baseBlockGap
        var blockPadding = baseBlockPadding
        var iconSize = baseIconSize
        var iconTextGap = baseIconTextGap
        var photoMin = basePhotoMin
        var titlePaint = textPaint(palette.onBackground, baseTitleSize, bold = true, serif = palette.serifTitle)
        var subPaint = textPaint(palette.primary, baseSubSize, bold = true)
        var titleLines: List<String> = emptyList()
        var subLines: List<String> = emptyList()
        var metrics: List<BlockMetrics> = emptyList()
        var available = 0f

        for (attempt in 0..5) {
            val scaleFactor = (1f - attempt * 0.09f).coerceAtLeast(0.62f)
            val bodyFactor = (1f - attempt * 0.10f).coerceAtLeast(0.66f)
            headerSize = baseHeaderSize * scaleFactor
            headerHeight = headerSize + accentGap + accentH
            summarySize = baseSummarySize * scaleFactor
            summaryHeight = if (summaryText != null) summarySize * 1.22f else 0f
            priceHeight = if (isBatch && !vertical) {
                (basePriceHeight * (1f - attempt * 0.06f)).coerceAtLeast(116f)
            } else {
                (basePriceHeight * (1f - attempt * 0.04f)).coerceAtLeast(124f)
            }
            bodySize = baseBody * bodyFactor
            labelSize = baseLabel * max(0.72f, bodyFactor)
            sectionGap = baseGap * (1f - attempt * 0.13f).coerceAtLeast(0.45f)
            blockGap = baseBlockGap * (1f - attempt * 0.14f).coerceAtLeast(0.45f)
            blockPadding = (baseBlockPadding * scaleFactor).coerceAtLeast(8f)
            iconSize = (baseIconSize * scaleFactor).coerceAtLeast(22f)
            iconTextGap = (baseIconTextGap * scaleFactor).coerceAtLeast(8f)
            photoMin = when {
                attempt >= 5 -> if (isBatch) (if (vertical) 360f else 220f) else 180f
                attempt >= 3 -> basePhotoMin * 0.85f
                else -> basePhotoMin
            }

            val curTitleSize = baseTitleSize * (1f - attempt * 0.06f).coerceAtLeast(0.76f)
            val curSubSize = baseSubSize * (1f - attempt * 0.05f).coerceAtLeast(0.78f)
            titlePaint = textPaint(palette.onBackground, curTitleSize, bold = true, serif = palette.serifTitle)
            titleLines = wrap(title, titlePaint, maxWidth, maxLines = 2)
            subPaint = textPaint(palette.primary, curSubSize, bold = true)
            val subMaxLines = if (isBatch && !vertical && attempt >= 2) 1 else 2
            subLines = subtitle?.let { wrap(it, subPaint, maxWidth, maxLines = subMaxLines) } ?: emptyList()

            val infoValueWidth = maxWidth - blockPadding * 2f - iconSize - iconTextGap
            val valuePaint = colorPaint(palette.onPanel, bodySize)
            val infoMaxLines = when {
                isBatch && !vertical && attempt >= 3 -> 4
                isBatch && !vertical -> 6
                else -> 8
            }
            metrics = blocks.map { block ->
                val rawLines = if (isBatch && !vertical && block.icon == InfoIcon.LIST && attempt >= 2) {
                    // Em lote quadrado apertado, compacta a lista de itens em menos linhas com " • ".
                    wrap(block.text.replace('\n', ' '), valuePaint, infoValueWidth, maxLines = 3)
                } else {
                    wrap(block.text, valuePaint, infoValueWidth, maxLines = infoMaxLines)
                }
                val labelGap = if (vertical) 6f else 4f
                val h = blockPadding * 2f + labelSize + labelGap + rawLines.size * lineHeight(valuePaint)
                BlockMetrics(block, rawLines, h)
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
            heroBitmap != null -> {
                val ideal = maxWidth * heroBitmap.height.toFloat() / heroBitmap.width.toFloat()
                ideal.coerceIn(min(photoMin, maxPhoto), maxPhoto)
            }
            else -> maxPhoto
        }
        val leftover = max(0f, maxPhoto - photoH)
        val gapSlots = (if (hasInfo) 4 else 3) + (if (summaryText != null) 1 else 0) + max(0, metrics.size - 1)
        // Com foto real, os vãos internos crescem pouco e a sobra de altura vira margem
        // equilibrada acima e abaixo do conjunto: evita buracos grandes entre cabeçalho,
        // título, foto, preço e informações em fotos largas (ex.: Premium vertical).
        val hasHero = heroBitmap != null && !isBatch
        val maxExtra = if (hasHero) {
            if (vertical) 18f else 10f
        } else {
            if (vertical) 110f else 70f
        }
        val extra = if (gapSlots > 0) min(leftover / gapSlots, maxExtra) else 0f
        val leftoverAfterGaps = max(0f, leftover - extra * gapSlots)
        val centeredSlack = if (hasHero) leftoverAfterGaps else 0f
        val bodyTopSlack = if (hasHero && vertical) min(centeredSlack * 0.35f, 80f) else 0f
        // Sem foto, o painel do marcador não ocupa a arte inteira.
        val placeholderCap = if (vertical) 620f else 400f
        val photoPanelH = when {
            heroBitmap == null && !isBatch -> min(photoH, placeholderCap)
            hasHero -> photoH
            else -> photoH + leftoverAfterGaps
        }
        val placeholderRest = if (heroBitmap == null && !isBatch) photoH - photoPanelH else 0f
        val gap = sectionGap + extra + if (gapSlots > 0) placeholderRest / gapSlots else 0f

        var y = contentTop + if (hasHero && !vertical) centeredSlack / 2f else 0f

        // Cabeçalho.
        val headerPaint = textPaint(palette.onBackground, headerSize, bold = true)
        canvas.drawText(fitText(content.appName, headerPaint, maxWidth), margin, y + headerPaint.textSize, headerPaint)
        y += headerSize + accentGap
        canvas.drawRect(
            margin,
            y,
            margin + palette.headerAccentWidth,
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
        y += gap + bodyTopSlack

        // Foto retrato no individual quadrado: lado a lado com preço e dados, para a foto
        // continuar sendo o elemento principal (P-23). Se não couber, segue o empilhado.
        val tallHero = heroBitmap?.takeIf {
            !isBatch && !vertical && it.height > it.width * 1.15f
        }
        if (tallHero != null && drawSideLayout(canvas, content, palette, blocks, tallHero, margin, y, contentBottom, maxWidth)) {
            return
        }

        // Fotografia como elemento principal.
        val photoRect = RectF(margin, y, margin + maxWidth, y + photoPanelH)
        if (isBatch) {
            drawPhotoGrid(canvas, content, photoRect, palette, vertical)
        } else {
            drawPhoto(canvas, heroBitmap, photoRect, palette, vertical)
        }
        y += photoPanelH + gap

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

        // Preço em maior destaque; em anúncio só de troca o mesmo bloco mostra a modalidade.
        drawPriceBlock(canvas, content, palette, margin, y, maxWidth, priceHeight, vertical)
        y += priceHeight

        // Informações comerciais em blocos com ícones.
        if (hasInfo) {
            y += gap
            val valuePaint = colorPaint(palette.onPanel, bodySize)
            val labelPaint = textPaint(palette.primary, labelSize, bold = true)
            val labelGap = if (vertical) 6f else 4f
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

    /**
     * Composição em duas colunas para foto retrato no anúncio individual quadrado:
     * foto à esquerda, preço e blocos à direita. Devolve `false` se o conteúdo não couber,
     * para o chamador usar o layout empilhado.
     */
    private fun drawSideLayout(
        canvas: Canvas,
        content: AdvertisementContent,
        palette: AdsPalette,
        blocks: List<InfoBlock>,
        heroBitmap: Bitmap,
        margin: Float,
        top: Float,
        bottom: Float,
        maxWidth: Float,
    ): Boolean {
        val columnHeight = bottom - top
        if (columnHeight < 280f) return false
        val sideGap = 16f
        val photoColumnWidth = maxWidth * 0.42f
        val infoWidth = maxWidth - photoColumnWidth - sideGap
        if (infoWidth < 240f) return false

        var bodySize = 19f
        var labelSize = 16f
        val blockPadding = 11f
        val iconSize = 28f
        val iconTextGap = 10f
        val blockGap = 8f
        val labelGap = 4f
        var priceHeight = 138f
        var metrics: List<BlockMetrics> = emptyList()
        var valuePaint = colorPaint(palette.onPanel, bodySize)
        var fits = false

        for (attempt in 0..4) {
            bodySize = 19f * (1f - attempt * 0.10f).coerceAtLeast(0.66f)
            labelSize = 16f * (1f - attempt * 0.10f).coerceAtLeast(0.70f)
            priceHeight = (138f * (1f - attempt * 0.06f)).coerceAtLeast(112f)
            valuePaint = colorPaint(palette.onPanel, bodySize)
            val textWidth = infoWidth - blockPadding * 2f - iconSize - iconTextGap
            metrics = blocks.map { block ->
                val lines = wrap(block.text, valuePaint, textWidth, maxLines = 8)
                val height = blockPadding * 2f + labelSize + labelGap + lines.size * lineHeight(valuePaint)
                BlockMetrics(block, lines, height)
            }
            val infoHeight = if (metrics.isEmpty()) {
                0f
            } else {
                metrics.sumOf { it.height.toDouble() }.toFloat() + blockGap * (metrics.size - 1)
            }
            val total = priceHeight + (if (metrics.isEmpty()) 0f else 12f) + infoHeight
            if (total <= columnHeight) {
                fits = true
                break
            }
        }
        if (!fits) return false

        drawPhoto(
            canvas,
            heroBitmap,
            RectF(margin, top, margin + photoColumnWidth, bottom),
            palette,
            vertical = false,
        )

        val infoLeft = margin + photoColumnWidth + sideGap
        var y = top
        drawPriceBlock(canvas, content, palette, infoLeft, y, infoWidth, priceHeight, vertical = false)
        y += priceHeight
        if (metrics.isNotEmpty()) {
            y += 12f
            val labelPaint = textPaint(palette.primary, labelSize, bold = true)
            metrics.forEachIndexed { index, item ->
                drawInfoBlock(
                    canvas = canvas,
                    metrics = item,
                    palette = palette,
                    left = infoLeft,
                    top = y,
                    width = infoWidth,
                    height = item.height,
                    padding = blockPadding,
                    iconSize = iconSize,
                    iconTextGap = iconTextGap,
                    labelGap = labelGap,
                    labelPaint = labelPaint,
                    valuePaint = valuePaint,
                )
                y += item.height
                if (index < metrics.lastIndex) y += blockGap
            }
        }
        return true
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
        canvas.drawRoundRect(rect, palette.priceRadius, palette.priceRadius, bg)
        // Brilho diagonal discreto no bloco de preço.
        if (palette.priceSheen) {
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
        }

        val isBatch = content.kind == AdvertisementKind.BATCH
        val batchTotal = if (isBatch) content.batchPrice else null
        val isTradeOnly = when (content.kind) {
            AdvertisementKind.INDIVIDUAL -> content.items.firstOrNull()?.unitPrice == null
            AdvertisementKind.BATCH -> batchTotal == null && content.items.none { it.unitPrice != null }
        }
        val priceLabel: String? = when {
            isTradeOnly -> null
            isBatch && batchTotal != null -> "Preço do lote completo"
            isBatch -> "Preço por unidade"
            else -> null
        }
        val priceText: String = if (isTradeOnly) {
            "Disponível para troca"
        } else {
            when (content.kind) {
                AdvertisementKind.INDIVIDUAL -> AdsContentMapper.priceText(content.items.first().unitPrice)
                AdvertisementKind.BATCH -> {
                    if (batchTotal != null) {
                        AdsContentMapper.priceText(batchTotal)
                    } else {
                        val lowest = content.items.mapNotNull { it.unitPrice }.minByOrNull { it.cents }
                        if (lowest != null) "a partir de ${AdsContentMapper.priceText(lowest)}" else null
                    }
                }
            }
        }.orEmpty()

        val conditionLabel = if (isTradeOnly) null else AdsContentMapper.priceModeLabel(content.priceMode)
        val padV = if (vertical) 18f else 11f
        val innerGap = if (vertical) 8f else 5f
        val centerX = left + width / 2f

        val conditionPaint = textPaint(
            palette.priceConditionText,
            if (vertical) 26f else 19f,
            bold = false,
        ).apply { textAlign = Paint.Align.CENTER }
        val condFm = conditionPaint.fontMetrics
        val conditionBaseline = top + height - padV - condFm.descent
        val conditionTopY = if (conditionLabel != null) {
            conditionBaseline + condFm.ascent
        } else {
            top + height - padV
        }

        val labelPaint = if (priceLabel != null) {
            textPaint(
                palette.priceConditionText,
                if (vertical) 24f else 18f,
                bold = true,
            ).apply { textAlign = Paint.Align.CENTER }
        } else {
            null
        }
        val priceAreaTop = if (priceLabel != null && labelPaint != null) {
            val lblFm = labelPaint.fontMetrics
            val labelBaseline = top + padV - lblFm.ascent
            canvas.drawText(fitText(priceLabel, labelPaint, width - 72f), centerX, labelBaseline, labelPaint)
            labelBaseline + lblFm.descent + innerGap
        } else {
            top + padV
        }
        val priceAreaBottom = conditionTopY - innerGap
        val priceAreaHeight = max(24f, priceAreaBottom - priceAreaTop)

        // Ajusta corpo do preço por largura E altura disponível (FontMetrics) para nunca sobrepor (P-02).
        val maxPriceWidth = width - 72f
        var priceSize = if (vertical) 100f else 70f
        val minPriceSize = if (vertical) 44f else 32f
        var pricePaint = textPaint(palette.priceText, priceSize, bold = true)
        while (priceSize > minPriceSize) {
            val fm = pricePaint.fontMetrics
            val textH = fm.descent - fm.ascent
            if (pricePaint.measureText(priceText) <= maxPriceWidth && textH <= priceAreaHeight) break
            priceSize -= 3f
            pricePaint = textPaint(palette.priceText, priceSize, bold = true)
        }
        val selected = fitText(priceText, pricePaint, maxPriceWidth)
        pricePaint.textAlign = Paint.Align.CENTER
        val pFm = pricePaint.fontMetrics
        val baseline = priceAreaTop + (priceAreaHeight - (pFm.descent - pFm.ascent)) / 2f - pFm.ascent
        if (selected.isNotEmpty()) canvas.drawText(selected, centerX, baseline, pricePaint)
        if (conditionLabel != null) {
            canvas.drawText(conditionLabel, centerX, conditionBaseline, conditionPaint)
        }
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
        canvas.drawRoundRect(rect, palette.panelRadius, palette.panelRadius, bg)
        palette.blockBorder?.let { borderColor ->
            val border = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = palette.blockBorderWidth
                color = borderColor
            }
            canvas.drawRoundRect(rect, palette.panelRadius, palette.panelRadius, border)
        }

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
        // Para 4 itens usa grade simétrica 2x2 também no quadrado (evita 2 slots vazios — P-22).
        val maxColumns = if (vertical || items.size == 4) 2 else 3
        val columns = min(items.size, maxColumns).coerceAtLeast(1)
        val maxRows = if (vertical) 3 else 2
        val rows = ((items.size + columns - 1) / columns).coerceIn(1, maxRows)
        val gap = if (vertical) 14f else 10f
        val cellWidth = (area.width() - gap * (columns - 1)) / columns
        val maxCellHeight = (area.height() - gap * (rows - 1)) / rows
        val cellHeight = min(maxCellHeight, cellWidth * 1.05f)
        val gridHeight = rows * cellHeight + gap * (rows - 1)
        val startTop = area.top + max(0f, (area.height() - gridHeight) / 2f)
        // Faixa de legenda fora da área da foto: o nome nunca cobre a miniatura (P-01/P-03).
        val labelBarH = if (vertical) {
            min(38f, (cellHeight * 0.24f).coerceAtLeast(24f))
        } else {
            min(26f, (cellHeight * 0.24f).coerceAtLeast(18f))
        }
        items.take(columns * rows).forEachIndexed { index, item ->
            val column = index % columns
            val row = index / columns
            val left = area.left + column * (cellWidth + gap)
            val top = startTop + row * (cellHeight + gap)
            val cell = RectF(left, top, left + cellWidth, top + cellHeight)
            val panel = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = palette.panel }
            canvas.drawRoundRect(cell, palette.panelRadius, palette.panelRadius, panel)
            val photoArea = RectF(cell.left, cell.top, cell.right, (cell.bottom - labelBarH).coerceAtLeast(cell.top + 8f))
            val bytes = item.photoBytes
            val bitmap = bytes?.let { BitmapFactory.decodeByteArray(it, 0, it.size) }
            try {
                drawPhoto(canvas, bitmap, photoArea, palette, vertical, drawPanel = false)
            } finally {
                bitmap?.recycle()
            }
            val label = buildString {
                append(item.modelName.trim())
                if (item.quantity > 1) append(" (${item.quantity} un.)")
            }
            val labelBar = RectF(cell.left, cell.bottom - labelBarH, cell.right, cell.bottom)
            drawPhotoLabelBar(canvas, label, labelBar, palette, vertical)
        }
    }

    /** Faixa de legenda na base do cartão do lote, sem sobrepor a fotografia (P-01/P-03). */
    private fun drawPhotoLabelBar(
        canvas: Canvas,
        label: String,
        bar: RectF,
        palette: AdsPalette,
        vertical: Boolean,
    ) {
        val textSize = min(if (vertical) 20f else 15f, bar.height() * 0.62f).coerceAtLeast(11f)
        val padX = if (vertical) 12f else 8f
        val maxTextWidth = bar.width() - padX * 2f
        if (maxTextWidth <= 0f) return
        val paint = textPaint(palette.onPanel, textSize, bold = true).apply {
            textAlign = Paint.Align.CENTER
        }
        val text = fitText(label.trim(), paint, maxTextWidth)
        val fm = paint.fontMetrics
        val baseline = bar.top + (bar.height() - (fm.descent - fm.ascent)) / 2f - fm.ascent
        canvas.drawText(text, bar.centerX(), baseline, paint)
    }

    private fun drawPhoto(
        canvas: Canvas,
        bitmap: Bitmap?,
        area: RectF,
        palette: AdsPalette,
        vertical: Boolean,
        drawPanel: Boolean = true,
    ) {
        if (drawPanel) {
            val panel = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = palette.panel }
            canvas.drawRoundRect(area, palette.panelRadius, palette.panelRadius, panel)
        }
        if (bitmap == null) {
            val iconSize = min(if (vertical) 84f else 56f, min(area.width(), area.height()) * 0.34f).coerceAtLeast(22f)
            val showLabel = area.height() >= iconSize + 28f
            val iconCy = if (showLabel) area.centerY() - iconSize * 0.30f else area.centerY()
            drawCameraPlaceholder(canvas, area.centerX(), iconCy, iconSize, palette.onPanel)
            if (showLabel) {
                val placeholder = textPaint(palette.onPanel, min(if (vertical) 32f else 22f, area.height() * 0.16f).coerceAtLeast(14f), bold = false)
                placeholder.textAlign = Paint.Align.CENTER
                canvas.drawText(
                    "Sem foto",
                    area.centerX(),
                    area.centerY() + iconSize * 0.50f + placeholder.textSize,
                    placeholder,
                )
            }
            return
        }
        // Leve respiro interno para a foto não encostar na borda do painel.
        val inset = min(if (drawPanel) (if (vertical) 20f else 14f) else 8f, min(area.width(), area.height()) * 0.06f)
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
        val photoRadius = palette.photoRadius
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
        private const val FOOTER_NO_PROMO_VERTICAL: Float = 44f
        private const val FOOTER_NO_PROMO_SQUARE: Float = 32f
        public const val JPEG_QUALITY: Int = 92
        public const val MIME_TYPE: String = "image/jpeg"
    }
}
