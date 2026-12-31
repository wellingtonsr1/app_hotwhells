package br.com.diecastcollector.data.receipt

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import br.com.diecastcollector.data.storage.ReceiptFileStore
import br.com.diecastcollector.domain.model.ReceiptDocument
import br.com.diecastcollector.domain.model.ReceiptDrawOp
import br.com.diecastcollector.domain.model.ReceiptPage
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

/** Saída concreta do renderizador: arquivos temporários em `cacheDir/receipts/`. */
public data class RenderedReceipt(
    val files: List<File>,
    val mimeType: String,
    val pageCount: Int,
)

/**
 * Renderizador nativo de comprovante (SPEC 040, R-040-01).
 *
 * Executa as operações do layout puro com `PdfDocument` + Canvas (PDF A4 595×842 pt) e
 * `Bitmap` + Canvas + `Bitmap.compress(PNG)` (PNG 1080 px, até 4000 px por parte). Fundo
 * sempre claro; fotos decodificadas com downscale (até 1600 px no maior lado); foto
 * ausente/corrompida vira placeholder «Sem foto»; logotipo inválido é omitido; bitmaps
 * são reciclados; temporários ficam em `cacheDir/receipts/`.
 */
@Singleton
public open class ReceiptPdfPngRenderer @Inject constructor(
    private val fileStore: ReceiptFileStore,
) {
    private val engine = ReceiptLayoutEngine(PaintTextMeasurer())

    public fun renderPdf(document: ReceiptDocument): RenderedReceipt {
        val layout = engine.layout(document, ReceiptLayoutTarget.PdfA4)
        val pdf = PdfDocument()
        try {
            layout.pages.forEach { page ->
                val pageInfo = PdfDocument.PageInfo.Builder(
                    page.width.toInt(), page.height.toInt(), page.index + 1,
                ).create()
                val pdfPage = pdf.startPage(pageInfo)
                drawPage(pdfPage.canvas, page, document)
                pdf.finishPage(pdfPage)
            }
            val file = File(fileStore.cacheDir(), fileName(document, "pdf", null, null))
            file.outputStream().use { output -> pdf.writeTo(output) }
            return RenderedReceipt(files = listOf(file), mimeType = "application/pdf", pageCount = layout.pages.size)
        } finally {
            pdf.close()
        }
    }

    public open fun renderPng(document: ReceiptDocument): RenderedReceipt {
        val layout = engine.layout(document, ReceiptLayoutTarget.Png1080)
        val total = layout.pages.size
        val files = mutableListOf<File>()
        layout.pages.forEachIndexed { index, page ->
            val bitmap = Bitmap.createBitmap(
                page.width.toInt().coerceAtLeast(1),
                page.height.toInt().coerceAtLeast(1),
                Bitmap.Config.ARGB_8888,
            )
            try {
                drawPage(Canvas(bitmap), page, document)
                val file = File(
                    fileStore.cacheDir(),
                    fileName(
                        document, "png",
                        part = if (total > 1) index + 1 else null,
                        totalParts = if (total > 1) total else null,
                    ),
                )
                file.outputStream().use { output ->
                    if (!bitmap.compress(Bitmap.CompressFormat.PNG, 100, output)) {
                        error("Não foi possível gravar o PNG.")
                    }
                }
                files += file
            } finally {
                bitmap.recycle()
            }
        }
        return RenderedReceipt(files = files, mimeType = "image/png", pageCount = total)
    }

    /** Renderiza a pré-visualização como PNG do formato escolhido (cache temporário). */
    public fun renderPreviewPng(document: ReceiptDocument): RenderedReceipt = renderPng(document)

    private fun drawPage(canvas: Canvas, page: ReceiptPage, document: ReceiptDocument) {
        canvas.drawColor(Color.WHITE)
        page.operations.forEach { op ->
            when (op) {
                is ReceiptDrawOp.Rect -> {
                    val paint = Paint().apply { color = op.colorArgb.toInt() }
                    canvas.drawRect(op.x, op.y, op.x + op.width, op.y + op.height, paint)
                }
                is ReceiptDrawOp.Text -> {
                    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = op.colorArgb.toInt()
                        textSize = op.fontSize
                        typeface = if (op.bold) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
                    }
                    val baseline = op.y - paint.ascent()
                    canvas.drawText(op.text, op.x, baseline, paint)
                }
                is ReceiptDrawOp.Image -> drawImage(canvas, op, document)
            }
        }
    }

    private fun drawImage(canvas: Canvas, op: ReceiptDrawOp.Image, document: ReceiptDocument) {
        val bitmap = if (op.path == ReceiptDocument.APP_LOGO_PATH) {
            decodeBrandLogo()
        } else {
            resolveImage(op.path, document)?.let { decodeScaled(it) }
        }
        if (bitmap == null) {
            // Logotipo inválido é omitido; foto ausente cai no placeholder desenhado pelo layout.
            if (op.path == document.logoPath || op.path == ReceiptDocument.APP_LOGO_PATH) return
            val paint = Paint().apply { color = ReceiptDrawOp.PLACEHOLDER_COLOR.toInt() }
            canvas.drawRect(op.x, op.y, op.x + op.width, op.y + op.height, paint)
            return
        }
        try {
            val rect = fitContain(bitmap.width, bitmap.height, op.width, op.height, op.x, op.y)
            canvas.drawBitmap(bitmap, null, rect, Paint(Paint.FILTER_BITMAP_FLAG))
        } finally {
            bitmap.recycle()
        }
    }

    private fun decodeBrandLogo(): Bitmap? = runCatching {
        ReceiptPdfPngRenderer::class.java
            .getResourceAsStream(BRAND_LOGO_RESOURCE)
            ?.use { stream -> BitmapFactory.decodeStream(stream) }
    }.getOrNull()

    private fun resolveImage(path: String, document: ReceiptDocument): File? {
        // Cópias congeladas ficam em filesDir/receipts/...; na prévia de legado a foto
        // ainda aponta para `images/...`.
        return fileStore.resolve(path) ?: fileStore.resolvePhotoSource(path)
    }

    private fun decodeScaled(file: File): Bitmap? = runCatching {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@runCatching null
        var sample = 1
        while (maxOf(bounds.outWidth, bounds.outHeight) / sample > ReceiptFileStore.MAX_PHOTO_SIDE) {
            sample *= 2
        }
        BitmapFactory.decodeFile(
            file.absolutePath,
            BitmapFactory.Options().apply { inSampleSize = sample },
        )
    }.getOrNull()

    private fun fitContain(
        srcWidth: Int,
        srcHeight: Int,
        boxWidth: Float,
        boxHeight: Float,
        left: Float,
        top: Float,
    ): Rect {
        val scale = minOf(boxWidth / srcWidth, boxHeight / srcHeight)
        val width = (srcWidth * scale).toInt().coerceAtLeast(1)
        val height = (srcHeight * scale).toInt().coerceAtLeast(1)
        val offsetX = left + (boxWidth - width) / 2f
        val offsetY = top + (boxHeight - height) / 2f
        return Rect(
            offsetX.toInt(),
            offsetY.toInt(),
            (offsetX + width).toInt(),
            (offsetY + height).toInt(),
        )
    }

    private class PaintTextMeasurer : ReceiptTextMeasurer {
        private val paint = Paint(Paint.ANTI_ALIAS_FLAG)

        override fun width(text: String, fontSize: Float, bold: Boolean): Float {
            paint.textSize = fontSize
            paint.typeface = if (bold) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
            return paint.measureText(text)
        }
    }

    public companion object {
        private const val BRAND_LOGO_RESOURCE: String =
            "/br/com/diecastcollector/data/receipt/brand_logo.png"

        /** Nome seguro/ASCII do arquivo, sem dados pessoais (contrato receipt-format.md). */
        public fun fileName(
            document: ReceiptDocument,
            extension: String,
            part: Int? = null,
            totalParts: Int? = null,
        ): String {
            val base = "comprovante-${document.displayCode}-rev${document.revisionNumber}"
            val suffix = if (part != null && totalParts != null) "-parte$part-de$totalParts" else ""
            return "$base$suffix.$extension"
        }
    }
}
