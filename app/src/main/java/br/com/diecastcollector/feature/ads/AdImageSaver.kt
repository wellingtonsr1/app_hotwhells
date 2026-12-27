package br.com.diecastcollector.feature.ads

import android.content.ContentValues
import android.content.Context
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import java.io.File

/**
 * Salva a arte na galeria do aparelho (spec 038, FR-034/FR-038, R-009).
 *
 * Android 10+: `MediaStore` em `Pictures/DiecastCollector`, sem permissão. Android 8–9:
 * usa a pasta pública de imagens e exige `WRITE_EXTERNAL_STORAGE` (solicitada em contexto
 * pela tela antes de chamar `save`).
 */
public object AdImageSaver {

    public const val ALBUM_NAME: String = "DiecastCollector"
    public const val MIME_TYPE: String = "image/jpeg"

    public fun save(context: Context, bytes: ByteArray, displayName: String): Result<Unit> =
        runCatching {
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
                    ?: error("Não foi possível abrir a galeria.")
                resolver.openOutputStream(uri)?.use { output -> output.write(bytes) }
                    ?: error("Não foi possível gravar a imagem.")
                values.clear()
                values.put(MediaStore.Images.Media.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
            } else {
                @Suppress("DEPRECATION")
                val pictures = Environment.getExternalStoragePublicDirectory(
                    Environment.DIRECTORY_PICTURES,
                )
                val album = File(pictures, ALBUM_NAME)
                if (!album.exists() && !album.mkdirs()) {
                    error("Não foi possível criar a pasta de imagens.")
                }
                val file = File(album, displayName)
                file.writeBytes(bytes)
                // A indexação na galeria é aviso complementar e roda na thread principal;
                // o arquivo já está gravado e a gravação não espera pelo scanner.
                android.os.Handler(android.os.Looper.getMainLooper()).post {
                    runCatching {
                        android.media.MediaScannerConnection.scanFile(
                            context.applicationContext,
                            arrayOf(file.absolutePath),
                            arrayOf(MIME_TYPE),
                            null,
                        )
                    }
                }
            }
            Unit
        }
}
