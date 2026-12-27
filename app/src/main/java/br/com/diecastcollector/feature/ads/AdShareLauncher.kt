package br.com.diecastcollector.feature.ads

import android.app.Activity
import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider

/**
 * Abre o seletor do Android com a imagem do anúncio (spec 038, FR-034/FR-036, R-007).
 *
 * Mesmo padrão de `FichaShareLauncher`: `ACTION_SEND` com `EXTRA_STREAM` via `FileProvider`
 * e grant de leitura temporária; nenhuma permissão nova e nenhum destino escolhido pelo app.
 */
public object AdShareLauncher {

    public fun buildShareIntent(
        context: Context,
        file: java.io.File,
        mimeType: String = "image/jpeg",
    ): Intent {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file,
        )
        return Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }

    public fun share(
        context: Context,
        file: java.io.File,
        displayName: String,
        mimeType: String = "image/jpeg",
    ) {
        val chooser = Intent.createChooser(buildShareIntent(context, file, mimeType), displayName)
        if (context !is Activity) {
            chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
    }
}
