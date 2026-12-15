package br.com.diecastcollector.feature.labels

import android.content.Context
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import br.com.diecastcollector.data.label.PdfLabelWriter
import br.com.diecastcollector.domain.label.LabelPage

/**
 * Impressão pelo diálogo do sistema (T023, FR-4036, FR-4037).
 *
 * Usa o mesmo PDF da exportação: uma única composição, dois destinos. Sem serviço de
 * impressão no aparelho, [print] devolve `false` e a exportação por SAF continua disponível.
 */
public object LabelPrint {

    public const val JOB_NAME: String = "Etiquetas Diecast Collector"

    public fun isAvailable(context: Context): Boolean =
        context.getSystemService(Context.PRINT_SERVICE) as? PrintManager != null

    /** Abre o diálogo de impressão. Devolve `false` quando não há impressão disponível. */
    public fun print(
        context: Context,
        pages: List<LabelPage>,
        jobName: String = JOB_NAME,
    ): Boolean {
        if (pages.isEmpty()) return false
        val manager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager ?: return false

        val pdf = PdfLabelWriter.write(pages)
        manager.print(
            jobName,
            LabelPrintAdapter(pdf.bytes, pdf.pageCount),
            PrintAttributes.Builder().setMediaSize(PrintAttributes.MediaSize.ISO_A4).build(),
        )
        return true
    }

    private class LabelPrintAdapter(
        private val bytes: ByteArray,
        private val pageCount: Int,
    ) : PrintDocumentAdapter() {

        override fun onLayout(
            oldAttributes: PrintAttributes?,
            newAttributes: PrintAttributes?,
            cancellationSignal: CancellationSignal?,
            callback: LayoutResultCallback,
            extras: Bundle?,
        ) {
            if (cancellationSignal?.isCanceled == true) {
                callback.onLayoutCancelled()
                return
            }
            val info = PrintDocumentInfo.Builder("etiquetas-diecast.pdf")
                .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                .setPageCount(pageCount)
                .build()
            callback.onLayoutFinished(info, true)
        }

        override fun onWrite(
            pages: Array<out PageRange>?,
            destination: ParcelFileDescriptor,
            cancellationSignal: CancellationSignal?,
            callback: WriteResultCallback,
        ) {
            try {
                ParcelFileDescriptor.AutoCloseOutputStream(destination).use { saida ->
                    saida.write(bytes)
                    saida.flush()
                }
                callback.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
            } catch (erro: Exception) {
                callback.onWriteFailed(erro.message)
            }
        }
    }
}
