package br.com.diecastcollector.feature.receipts

import android.app.Activity
import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider

/**
 * Compartilhamento de comprovante (SPEC 040, receipt-format.md).
 *
 * `ACTION_SEND` para PDF/PNG único; `ACTION_SEND_MULTIPLE` para PNG segmentado. URI(s) de
 * `FileProvider` com `FLAG_GRANT_READ_URI_PERMISSION`, MIME `application/pdf` ou
 * `image/png`, chooser nativo sem destino automático. Reaproveita o padrão de
 * `AdShareLauncher`.
 */
public object ReceiptShareLauncher {

    public fun buildShareIntent(
        context: Context,
        files: List<java.io.File>,
        mimeType: String,
    ): Intent {
        require(files.isNotEmpty()) { "Compartilhar comprovante exige ao menos um arquivo." }
        val uris = files.map { file ->
            FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        }
        return if (uris.size == 1) {
            Intent(Intent.ACTION_SEND).apply {
                type = mimeType
                putExtra(Intent.EXTRA_STREAM, uris.first())
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        } else {
            Intent(Intent.ACTION_SEND_MULTIPLE).apply {
                type = mimeType
                putParcelableArrayListExtra(Intent.EXTRA_STREAM, ArrayList(uris))
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        }
    }

    public fun share(
        context: Context,
        files: List<java.io.File>,
        mimeType: String,
        chooserTitle: String,
    ): Result<Unit> = runCatching {
        val chooser = Intent.createChooser(
            buildShareIntent(context, files, mimeType),
            chooserTitle,
        )
        if (context !is Activity) chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(chooser)
    }
}
