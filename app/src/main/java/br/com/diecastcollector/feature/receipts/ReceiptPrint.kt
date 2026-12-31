package br.com.diecastcollector.feature.receipts

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream

/**
 * Impressão do comprovante pelo serviço nativo (SPEC 040, receipt-format.md).
 *
 * Usa o PDF gerado (job «Comprovante Diecast Collector»). Sem serviço de impressão a ação
 * fica oculta/desabilitada, sem bloquear Salvar/Compartilhar/PNG.
 */
public object ReceiptPrint {

    private const val PRINT_SERVICE_ACTION = "android.printservice.PrintService"

    public fun isAvailable(context: Context): Boolean {
        if (context.getSystemService(Context.PRINT_SERVICE) !is PrintManager) return false
        return runCatching {
            context.packageManager.queryIntentServices(
                Intent(PRINT_SERVICE_ACTION),
                0,
            ).isNotEmpty()
        }.getOrDefault(false)
    }

    public fun print(context: Context, pdfFile: File, jobName: String): Result<Unit> = runCatching {
        if (!isAvailable(context)) error("IMPRESSAO_INDISPONIVEL")
        if (!pdfFile.isFile) error("ARQUIVO_AUSENTE")
        val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager
            ?: error("IMPRESSAO_INDISPONIVEL")
        printManager.print(
            jobName,
            PdfFilePrintAdapter(pdfFile, jobName),
            PrintAttributes.Builder()
                .setMediaSize(PrintAttributes.MediaSize.ISO_A4)
                .build(),
        )
    }

    /** Adapter mínimo: entrega o PDF já gerado ao serviço de impressão. */
    public class PdfFilePrintAdapter(
        private val file: File,
        private val jobName: String,
    ) : PrintDocumentAdapter() {

        override fun onLayout(
            oldAttributes: PrintAttributes?,
            newAttributes: PrintAttributes,
            cancellationSignal: CancellationSignal?,
            callback: LayoutResultCallback,
            extras: Bundle?,
        ) {
            if (cancellationSignal?.isCanceled == true) {
                callback.onLayoutCancelled()
                return
            }
            val info = PrintDocumentInfo.Builder(jobName)
                .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                .setPageCount(PrintDocumentInfo.PAGE_COUNT_UNKNOWN)
                .build()
            callback.onLayoutFinished(info, true)
        }

        override fun onWrite(
            pages: Array<out PageRange>,
            destination: ParcelFileDescriptor,
            cancellationSignal: CancellationSignal?,
            callback: WriteResultCallback,
        ) {
            try {
                FileInputStream(file).use { input ->
                    FileOutputStream(destination.fileDescriptor).use { output ->
                        input.copyTo(output)
                    }
                }
                if (cancellationSignal?.isCanceled == true) {
                    callback.onWriteCancelled()
                } else {
                    callback.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
                }
            } catch (error: Exception) {
                callback.onWriteFailed(error.message)
            }
        }
    }
}
