package br.com.diecastcollector.feature.receipts

import android.content.ContentValues
import android.content.Context
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import java.io.File

/**
 * Salvamento de PNG de comprovante em `Pictures/DiecastCollector` (SPEC 040).
 *
 * Android 10+: `MediaStore`, sem permissão. Android 8–9: pasta pública de imagens com o
 * mesmo tratamento de permissão existente em `AdImageSaver`.
 */
public object ReceiptImageSaver {

    public const val ALBUM_NAME: String = "DiecastCollector"
    public const val MIME_TYPE: String = "image/png"

    public fun save(context: Context, file: File, displayName: String): Result<Unit> =
        runCatching {
            if (!file.isFile) error("ARQUIVO_AUSENTE")
            val bytes = file.readBytes()
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.Images.Media.DISPLAY_NAME, displayName)
                    put(MediaStore.Images.Media.MIME_TYPE, MIME_TYPE)
                    put(
                        MediaStore.Images.Media.RELATIVE_PATH,
                        "${Environment.DIRECTORY_PICTURES}/$ALBUM_NAME",
                    )
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
                val resolver = context.contentResolver
                val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                    ?: error("FALHA_ESCRITA")
                resolver.openOutputStream(uri)?.use { output -> output.write(bytes) }
                    ?: error("FALHA_ESCRITA")
                values.clear()
                values.put(MediaStore.Images.Media.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
            } else {
                @Suppress("DEPRECATION")
                val pictures = Environment.getExternalStoragePublicDirectory(
                    Environment.DIRECTORY_PICTURES,
                )
                val album = File(pictures, ALBUM_NAME)
                if (!album.exists() && !album.mkdirs()) error("FALHA_ESCRITA")
                val target = File(album, displayName)
                target.writeBytes(bytes)
                android.os.Handler(android.os.Looper.getMainLooper()).post {
                    runCatching {
                        android.media.MediaScannerConnection.scanFile(
                            context.applicationContext,
                            arrayOf(target.absolutePath),
                            arrayOf(MIME_TYPE),
                            null,
                        )
                    }
                }
            }
            Unit
        }
}
