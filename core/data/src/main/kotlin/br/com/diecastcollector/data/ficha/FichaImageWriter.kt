package br.com.diecastcollector.data.ficha

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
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
 * escuro fixos: o visual do documento não segue o tema do app. Usa só a foto principal;
 * o QR é desenhado módulo a módulo a partir do `QrEncoder`, com lado ≥ 200 px.
 */
public class FichaImageWriter(
    private val qrEncoder: ZxingQrEncoder = ZxingQrEncoder(),
    private val zone: ZoneId = ZoneId.systemDefault(),
) {

    private data class TextOp(
        val text: String,
        val left: Float,
        val top: Float,
        val size: Float,
        val bold: Boolean,
        val gray: Boolean,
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
            drawPlan(canvas, plan.ops, content, height)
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

        fun text(
            value: String,
            size: Float,
            bold: Boolean = false,
            gray: Boolean = false,
            lineHeight: Float = size * 1.35f,
            maxLines: Int? = null,
            x: Float = left,
            width: Float = maxWidth,
        ): Int {
            var lines = wrap(value, size, width)
            if (maxLines != null && lines.size > maxLines) {
                lines = lines.take(maxLines)
                val lastIndex = lines.lastIndex
                lines = lines.toMutableList().also { list ->
                    list[lastIndex] = list[lastIndex].trimEnd() + "…"
                }
            }
            lines.forEach { line ->
                plan.ops.add(TextOp(line, x, y, size, bold, gray))
                y += lineHeight
            }
            return lines.size
        }

        fun section(title: String) {
            y += 18f
            text(title, SECTION_SIZE, bold = true, lineHeight = SECTION_SIZE * 1.35f)
            y += 4f
        }

        fun row(label: String, value: String, maxLines: Int? = null) {
            text("$label: $value", BODY_SIZE, bold = false, maxLines = maxLines)
            y += 4f
        }

        // Cabeçalho.
        text(FichaTexts.DOCUMENT_TITLE, TITLE_SIZE, bold = true, lineHeight = TITLE_SIZE * 1.25f)
        text("${FichaTexts.LABEL_CODE}: ${content.internalCode}", SUBTITLE_SIZE, bold = true,
            lineHeight = SUBTITLE_SIZE * 1.3f)
        text(FichaTexts.generatedAt(content.generatedAt, zone), SMALL_SIZE, gray = true)

        section(FichaTexts.SECTION_IDENTIFICATION)
        FichaTexts.identificationRows(content).forEach { (label, value) -> row(label, value) }

        if (primaryPhoto != null && photoBitmap != null) {
            section(FichaTexts.SECTION_PHOTOS)
            val ratio = photoBitmap.width.toFloat() / photoBitmap.height.toFloat().coerceAtLeast(1f)
            var drawWidth = maxWidth
            var drawHeight = drawWidth / ratio
            if (drawHeight > photoMaxHeight) {
                drawHeight = photoMaxHeight
                drawWidth = drawHeight * ratio
            }
            val imgLeft = left + (maxWidth - drawWidth) / 2f
            plan.ops.add(
                ImageOp(
                    bitmap = photoBitmap,
                    left = imgLeft,
                    top = y,
                    width = drawWidth,
                    height = drawHeight,
                ),
            )
            y += drawHeight + 6f
            text(FichaTexts.angleLabel(primaryPhoto.angle), SMALL_SIZE, gray = true)
            y += 6f
        }

        section(FichaTexts.SECTION_CONDITION)
        FichaTexts.conditionRows(content).forEach { (label, value) -> row(label, value) }

        val optional = FichaTexts.optionalRows(content)
        if (optional.isNotEmpty()) {
            section(FichaTexts.SECTION_OPTIONAL)
            optional.forEach { (label, value) ->
                val isNotes = label == FichaTexts.LABEL_NOTES
                if (isNotes) {
                    row(label, value, maxLines = notesMaxLines)
                } else {
                    row(label, value)
                }
            }
        }

        // QR de identificação, com o código interno embaixo.
        y += 16f
        val matrix = qrEncoder.encode(content.qrPayload, 1)
        plan.ops.add(QrOp(matrix, left, y, QR_SIDE))
        y += QR_SIDE + 6f
        text(content.internalCode, BODY_SIZE, bold = true)
        y += 14f

        // Rodapé.
        text(FichaTexts.footerText(content, zone), FOOTER_SIZE, gray = true)
        y += PADDING

        plan.height = y
        return plan
    }

    private fun drawPlan(
        canvas: Canvas,
        ops: List<Any>,
        content: FichaContent,
        height: Int,
    ) {
        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { textSize = BODY_SIZE }
        val dark = Color.rgb(33, 33, 33)
        val gray = Color.rgb(97, 97, 97)
        ops.forEach { op ->
            when (op) {
                is TextOp -> {
                    textPaint.textSize = op.size
                    textPaint.typeface = if (op.bold) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
                    textPaint.color = if (op.gray) gray else dark
                    canvas.drawText(op.text, op.left, op.top + op.size, textPaint)
                }

                is ImageOp -> {
                    val dest = Rect(
                        op.left.toInt(),
                        op.top.toInt(),
                        (op.left + op.width).toInt(),
                        (op.top + op.height).toInt(),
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

    private fun wrap(text: String, size: Float, maxWidth: Float): List<String> {
        val maxChars = (maxWidth / (size * CHAR_WIDTH_FACTOR)).toInt().coerceAtLeast(10)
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

    private companion object {
        const val WIDTH = 1080
        const val MIN_HEIGHT = 1080
        const val MAX_HEIGHT = 2400
        const val PADDING = 48f
        const val TITLE_SIZE = 46f
        const val SUBTITLE_SIZE = 30f
        const val SECTION_SIZE = 32f
        const val BODY_SIZE = 27f
        const val SMALL_SIZE = 22f
        const val FOOTER_SIZE = 22f
        const val CHAR_WIDTH_FACTOR = 0.55f
        const val PHOTO_MAX_HEIGHT = 560f
        const val PHOTO_MIN_HEIGHT = 180f
        const val QR_SIDE = 240f
    }
}
