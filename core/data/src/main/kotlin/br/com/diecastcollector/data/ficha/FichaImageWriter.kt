package br.com.diecastcollector.data.ficha

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import br.com.diecastcollector.data.label.ZxingQrEncoder
import br.com.diecastcollector.domain.model.FichaContent
import br.com.diecastcollector.domain.model.FichaPhoto
import java.io.ByteArrayOutputStream
import java.time.ZoneId

/**
 * Imagem PNG de página única da ficha (spec 037, T017, R-004, contrato `ficha-format.md`).
 *
 * Largura fixa de 1080 px, altura pelo conteúdo entre 1080 e 2400 px. Fundo branco e texto
 * escuro fixos: o visual do documento não segue o tema do app e imprime bem. Usa só a foto
 * principal; o QR é desenhado módulo a módulo a partir do `QrEncoder`, com lado ≥ 200 px.
 *
 * Layout: cabeçalho com o app, título do modelo com a condição em destaque, foto em cartão
 * com o ângulo, identificação em duas colunas, condição e situação, opcionais confirmados
 * e rodapé com QR, código e data/hora.
 */
public class FichaImageWriter(
    private val qrEncoder: ZxingQrEncoder = ZxingQrEncoder(),
    private val zone: ZoneId = ZoneId.systemDefault(),
) {

    private enum class Align { LEFT, CENTER, RIGHT }

    private data class TextOp(
        val text: String,
        val x: Float,
        val top: Float,
        val size: Float,
        val bold: Boolean,
        val gray: Boolean,
        val color: Int? = null,
        val align: Align = Align.LEFT,
    )

    private data class RectOp(
        val left: Float,
        val top: Float,
        val width: Float,
        val height: Float,
        val radius: Float,
        val fill: Int,
        val stroke: Int? = null,
        val strokeWidth: Float = 0f,
    )

    private data class ImageOp(
        val bitmap: Bitmap,
        val left: Float,
        val top: Float,
        val width: Float,
        val height: Float,
    )

    private data class QrOp(
        val matrix: br.com.diecastcollector.domain.label.QrMatrix,
        val left: Float,
        val top: Float,
        val side: Float,
    )

    private class Plan(
        val ops: MutableList<Any> = mutableListOf(),
        var height: Float = 0f,
    )

    private val measurePaint = Paint(Paint.ANTI_ALIAS_FLAG)

    private fun widthOf(text: String, size: Float, bold: Boolean): Float {
        measurePaint.textSize = size
        measurePaint.typeface = if (bold) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
        return measurePaint.measureText(text)
    }

    /** Gera o PNG. [photoLoader] devolve os bytes da foto principal; `null` é omitido. */
    public fun write(
        content: FichaContent,
        photoLoader: (String) -> ByteArray? = { null },
    ): ByteArray {
        val primaryPhoto = content.photos.firstOrNull { it.isPrimary } ?: content.photos.firstOrNull()
        val photoBitmap = primaryPhoto?.let { photo ->
            val bytes = runCatching { photoLoader(photo.path) }.getOrNull()
            bytes?.let { BitmapFactory.decodeByteArray(it, 0, it.size) }
        }

        var photoMaxHeight = PHOTO_MAX_HEIGHT
        var plan = buildPlan(content, primaryPhoto, photoBitmap, photoMaxHeight, notesMaxLines = null)
        if (plan.height > MAX_HEIGHT) {
            // Primeiro reduz a foto.
            val excess = plan.height - MAX_HEIGHT
            photoMaxHeight = (photoMaxHeight - excess).coerceAtLeast(PHOTO_MIN_HEIGHT)
            plan = buildPlan(content, primaryPhoto, photoBitmap, photoMaxHeight, notesMaxLines = null)
        }
        var notesMaxLines: Int? = null
        if (plan.height > MAX_HEIGHT) {
            // Se ainda passar, trunca as notas com reticências.
            notesMaxLines = 6
            while (plan.height > MAX_HEIGHT && notesMaxLines > 0) {
                plan = buildPlan(content, primaryPhoto, photoBitmap, photoMaxHeight, notesMaxLines)
                notesMaxLines--
            }
        }

        val height = plan.height.toInt().coerceIn(MIN_HEIGHT, MAX_HEIGHT)
        val bitmap = Bitmap.createBitmap(WIDTH, height, Bitmap.Config.ARGB_8888)
        try {
            val canvas = Canvas(bitmap)
            canvas.drawColor(Color.WHITE)
            drawPlan(canvas, plan.ops)
            val out = ByteArrayOutputStream()
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            return out.toByteArray()
        } finally {
            bitmap.recycle()
            photoBitmap?.recycle()
        }
    }

    private fun buildPlan(
        content: FichaContent,
        primaryPhoto: FichaPhoto?,
        photoBitmap: Bitmap?,
        photoMaxHeight: Float,
        notesMaxLines: Int?,
    ): Plan {
        val plan = Plan()
        val left = PADDING
        val maxWidth = WIDTH - PADDING * 2
        var y = PADDING

        fun drawText(
            value: String,
            x: Float,
            top: Float,
            size: Float,
            bold: Boolean = false,
            gray: Boolean = false,
            color: Int? = null,
            align: Align = Align.LEFT,
            width: Float = maxWidth,
            maxLines: Int? = null,
            lineHeight: Float = size * 1.35f,
        ): Float {
            var lines = wrap(value, size, bold, width)
            if (maxLines != null && lines.size > maxLines) {
                lines = lines.take(maxLines).toMutableList().also { list ->
                    list[list.lastIndex] = list.last().trimEnd() + "…"
                }
            }
            lines.forEachIndexed { index, line ->
                plan.ops.add(TextOp(line, x, top + index * lineHeight, size, bold, gray, color, align))
            }
            return top + lines.size * lineHeight
        }

        fun divider() {
            plan.ops.add(RectOp(left, y, maxWidth, 2f, 0f, LINE))
            y += 2f
        }

        fun section(title: String) {
            y += 26f
            divider()
            y += 24f
            y = drawText(title, left, y, SECTION_SIZE, bold = true)
            y += 14f
        }

        fun labelValue(label: String, value: String, valueBold: Boolean = true) {
            val lineHeight = BODY_SIZE * 1.35f
            val labelWidth = widthOf(label, BODY_SIZE, false)
            val valueWidth = (maxWidth - labelWidth - 40f).coerceAtLeast(120f)
            val lines = wrap(value, BODY_SIZE, valueBold, valueWidth).take(2)
            plan.ops.add(TextOp(label, left, y, BODY_SIZE, false, true))
            lines.forEachIndexed { index, line ->
                plan.ops.add(
                    TextOp(line, left + maxWidth, y + index * lineHeight, BODY_SIZE, valueBold, false, null, Align.RIGHT),
                )
            }
            y += maxOf(lineHeight, lines.size * lineHeight) + 16f
        }

        // Cabeçalho: ícone, nome do app e nome do documento.
        plan.ops.add(RectOp(left, y, 64f, 64f, 16f, BRAND))
        plan.ops.add(TextOp("DC", left + 32f, y + 16f, 24f, true, false, WHITE, Align.CENTER))
        plan.ops.add(TextOp(content.appName, left + 88f, y + 2f, 30f, true, false))
        plan.ops.add(TextOp(FichaTexts.DOCUMENT_TITLE, left + 88f, y + 40f, 22f, false, true))
        y += 64f + 24f
        divider()
        y += 28f

        // Título do modelo, subtítulo e condição em destaque.
        val titleTop = y
        y = drawText(
            value = content.modelName,
            x = left,
            top = y,
            size = TITLE_SIZE,
            bold = true,
            width = maxWidth - 220f,
            maxLines = 2,
            lineHeight = TITLE_SIZE * 1.2f,
        )
        val subtitle = listOfNotNull(
            content.variantName?.takeIf { it.isNotBlank() },
            content.releaseYear?.toString(),
        ).joinToString(" · ")
        if (subtitle.isNotBlank()) {
            y += 2f
            y = drawText(subtitle, left, y, 28f, gray = true, width = maxWidth - 220f)
        }
        val badgeText = FichaTexts.conditionLabel(content.condition)
        val badgeH = 44f
        val badgeW = widthOf(badgeText, 24f, true) + 44f
        val badgeTop = titleTop + 4f
        plan.ops.add(
            RectOp(WIDTH - PADDING - badgeW, badgeTop, badgeW, badgeH, badgeH / 2f, SUCCESS_BG, SUCCESS_STROKE, 2f),
        )
        plan.ops.add(
            TextOp(
                text = badgeText,
                x = WIDTH - PADDING - badgeW / 2f,
                top = badgeTop + (badgeH - 24f * 1.35f) / 2f,
                size = 24f,
                bold = true,
                gray = false,
                color = SUCCESS_TEXT,
                align = Align.CENTER,
            ),
        )
        y += 22f

        // Foto principal em cartão abraçando a proporção da foto, com legenda do ângulo abaixo.
        if (primaryPhoto != null && photoBitmap != null) {
            val inner = 20f
            val ratio = photoBitmap.width.toFloat() / photoBitmap.height.toFloat().coerceAtLeast(1f)
            val availableWidth = maxWidth - inner * 2
            var drawWidth = availableWidth
            var drawHeight = drawWidth / ratio
            if (drawHeight > photoMaxHeight) {
                drawHeight = photoMaxHeight
                drawWidth = drawHeight * ratio
            }
            val cardWidth = drawWidth + inner * 2
            val cardLeft = left + (maxWidth - cardWidth) / 2f
            val cardHeight = drawHeight + inner * 2
            plan.ops.add(RectOp(cardLeft, y, cardWidth, cardHeight, 18f, CARD_FILL, CARD_STROKE, 2f))
            plan.ops.add(
                ImageOp(
                    bitmap = photoBitmap,
                    left = cardLeft + inner,
                    top = y + inner,
                    width = drawWidth,
                    height = drawHeight,
                ),
            )
            val angle = FichaTexts.angleLabel(primaryPhoto.angle)
            y += cardHeight + 14f
            y = drawText(angle, WIDTH / 2f, y, 24f, gray = true, align = Align.CENTER)
            y += 6f
        }

        // Identificação em duas colunas.
        section(FichaTexts.SECTION_IDENTIFICATION)
        val colGap = 36f
        val colWidth = (maxWidth - colGap) / 2f
        FichaTexts.identificationRows(content).chunked(2).forEach { pair ->
            var bottom = y
            pair.forEachIndexed { index, (label, value) ->
                val cx = left + index * (colWidth + colGap)
                var cy = drawText(label, cx, y, SMALL_SIZE, gray = true, width = colWidth)
                cy = drawText(value, cx, cy + 2f, 27f, bold = true, width = colWidth, maxLines = 2)
                if (cy > bottom) bottom = cy
            }
            y = bottom + 22f
        }

        // Condição e situação.
        section(FichaTexts.SECTION_CONDITION)
        FichaTexts.conditionRows(content).forEach { (label, value) -> labelValue(label, value) }
        y += 6f

        // Dados opcionais confirmados.
        val optional = FichaTexts.optionalRows(content)
        if (optional.isNotEmpty()) {
            section(FichaTexts.SECTION_OPTIONAL)
            optional.forEach { (label, value) ->
                if (label == FichaTexts.LABEL_NOTES) {
                    plan.ops.add(TextOp(label, left, y, BODY_SIZE, false, true))
                    y += BODY_SIZE * 1.35f + 2f
                    y = drawText(value, left, y, BODY_SIZE, width = maxWidth, maxLines = notesMaxLines)
                    y += 18f
                } else {
                    labelValue(label, value)
                }
            }
            y += 6f
        }

        // Rodapé com QR em cartão discreto, código e data/hora.
        y += 20f
        val qrCardPad = 24f
        val qrCardH = QR_SIDE + qrCardPad * 2
        plan.ops.add(RectOp(left, y, maxWidth, qrCardH, 18f, CARD_FILL, CARD_STROKE, 2f))
        val qrTop = y + qrCardPad
        val qrLeft = left + qrCardPad
        val matrix = qrEncoder.encode(content.qrPayload, 1)
        plan.ops.add(RectOp(qrLeft, qrTop, QR_SIDE, QR_SIDE, 8f, WHITE))
        plan.ops.add(QrOp(matrix, qrLeft, qrTop, QR_SIDE))
        val textX = qrLeft + QR_SIDE + 36f
        val textWidth = maxWidth - qrCardPad * 2 - QR_SIDE - 36f
        val blockHeight = 30f * 1.35f + 4f + 24f * 1.35f
        var ty = qrTop + (QR_SIDE - blockHeight) / 2f
        ty = drawText(content.internalCode, textX, ty, 30f, bold = true, width = textWidth)
        drawText("Identificação do exemplar", textX, ty + 4f, 24f, gray = true, width = textWidth)
        y += qrCardH + 28f
        divider()
        y += 18f
        y = drawText("Gerado por ${content.appName}", left, y, 24f, gray = true)
        y = drawText(FichaTexts.generatedAt(content.generatedAt, zone), left, y, 22f, gray = true)
        y += PADDING

        plan.height = y
        return plan
    }

    private fun drawPlan(
        canvas: Canvas,
        ops: List<Any>,
    ) {
        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { textSize = BODY_SIZE }
        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
        ops.forEach { op ->
            when (op) {
                is TextOp -> {
                    textPaint.textSize = op.size
                    textPaint.typeface = if (op.bold) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
                    textPaint.color = op.color ?: if (op.gray) GRAY else DARK
                    val measured = textPaint.measureText(op.text)
                    val x = when (op.align) {
                        Align.LEFT -> op.x
                        Align.CENTER -> op.x - measured / 2f
                        Align.RIGHT -> op.x - measured
                    }
                    canvas.drawText(op.text, x, op.top + op.size, textPaint)
                }

                is RectOp -> {
                    val rect = RectF(op.left, op.top, op.left + op.width, op.top + op.height)
                    fillPaint.color = op.fill
                    canvas.drawRoundRect(rect, op.radius, op.radius, fillPaint)
                    val stroke = op.stroke
                    if (stroke != null && op.strokeWidth > 0f) {
                        strokePaint.color = stroke
                        strokePaint.strokeWidth = op.strokeWidth
                        canvas.drawRoundRect(rect, op.radius, op.radius, strokePaint)
                    }
                }

                is ImageOp -> {
                    val dest = Rect(
                        op.left.toInt(), op.top.toInt(),
                        (op.left + op.width).toInt(), (op.top + op.height).toInt(),
                    )
                    canvas.drawBitmap(op.bitmap, null, dest, null)
                }

                is QrOp -> {
                    val module = op.side / op.matrix.size
                    val paint = Paint().apply { color = Color.BLACK; style = Paint.Style.FILL }
                    for (linha in 0 until op.matrix.size) {
                        for (coluna in 0 until op.matrix.size) {
                            if (!op.matrix.isDark(coluna, linha)) continue
                            val x = op.left + coluna * module
                            val yTop = op.top + linha * module
                            canvas.drawRect(x, yTop, x + module + 0.5f, yTop + module + 0.5f, paint)
                        }
                    }
                }
            }
        }
    }

    private fun wrap(text: String, size: Float, bold: Boolean, maxWidth: Float): List<String> {
        val out = mutableListOf<String>()
        text.split('\n').forEach { paragraph ->
            if (paragraph.isEmpty()) {
                out.add("")
                return@forEach
            }
            var rest = paragraph
            while (widthOf(rest, size, bold) > maxWidth && rest.isNotEmpty()) {
                var cut = rest.length
                while (cut > 1 && widthOf(rest.substring(0, cut), size, bold) > maxWidth) cut--
                val space = rest.lastIndexOf(' ', cut - 1)
                val breakAt = if (space > 0) space else cut
                out.add(rest.substring(0, breakAt).trimEnd())
                rest = rest.substring(breakAt).trimStart()
            }
            out.add(rest)
        }
        return out.ifEmpty { listOf("") }
    }

    private companion object {
        const val WIDTH = 1080
        const val MIN_HEIGHT = 1080
        const val MAX_HEIGHT = 2400
        const val PADDING = 56f
        const val TITLE_SIZE = 46f
        const val SECTION_SIZE = 32f
        const val BODY_SIZE = 26f
        const val SMALL_SIZE = 22f
        const val PHOTO_MAX_HEIGHT = 600f
        const val PHOTO_MIN_HEIGHT = 200f
        const val QR_SIDE = 240f

        val WHITE = Color.WHITE
        val DARK = Color.rgb(33, 33, 33)
        val GRAY = Color.rgb(97, 97, 97)
        val LINE = Color.rgb(224, 224, 224)
        val CARD_FILL = Color.rgb(250, 250, 250)
        val CARD_STROKE = Color.rgb(224, 224, 224)
        val BRAND = Color.rgb(211, 47, 47)
        val SUCCESS_BG = Color.rgb(232, 245, 233)
        val SUCCESS_STROKE = Color.rgb(46, 125, 50)
        val SUCCESS_TEXT = Color.rgb(27, 94, 32)
    }
}
