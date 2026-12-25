package br.com.diecastcollector.feature.catalog

import android.app.Activity
import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider

/**
 * Monta e abre o seletor do Android para o arquivo gerado (spec 037, T019, R-006).
 *
 * `ACTION_SEND` com o MIME do formato, `EXTRA_STREAM` como URI do `FileProvider` e
 * `FLAG_GRANT_READ_URI_PERMISSION`. Sem permissão nova e sem `<queries>`: o app não
 * escolhe destino nem envia nada por conta própria.
 */
public object FichaShareLauncher {

    public fun buildShareIntent(
        context: Context,
        fichaFile: br.com.diecastcollector.domain.model.FichaFile,
    ): Intent {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            fichaFile.file,
        )
        return Intent(Intent.ACTION_SEND).apply {
            type = fichaFile.mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TITLE, fichaFile.displayName)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }

    public fun share(
        context: Context,
        fichaFile: br.com.diecastcollector.domain.model.FichaFile,
    ) {
        val chooser = Intent.createChooser(
            buildShareIntent(context, fichaFile),
            fichaFile.displayName,
        )
        if (context !is Activity) {
            chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
    }
}
