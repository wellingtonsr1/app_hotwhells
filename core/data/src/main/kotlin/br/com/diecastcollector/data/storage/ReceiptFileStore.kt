package br.com.diecastcollector.data.storage

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.security.MessageDigest
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Arquivos privados de comprovante (SPEC 040).
 *
 * - `filesDir/receipts/photos/<negotiationId>/`: cópia congelada da foto (downscale até
 *   1600 px no maior lado, SHA-256, promoção atômica por `rename`);
 * - `filesDir/receipts/logos/`: cópia congelada do logotipo por revisão;
 * - `cacheDir/receipts/`: temporários PDF/PNG, nunca vão para o backup.
 *
 * Falha de cópia de foto devolve `null` (marca `photo_unavailable`), nunca lança para a
 * transação de conclusão da negociação.
 */
@Singleton
public class ReceiptFileStore @Inject constructor(
    @ApplicationContext private val context: Context,
) {

    public data class StoredFile(
        val relativePath: String,
        val sha256: String,
        val bytes: Long,
    )

    private val filesRoot: File get() = File(context.filesDir, "receipts")
    private val photosRoot: File get() = File(filesRoot, "photos")
    private val logosRoot: File get() = File(filesRoot, "logos")
    private val cacheRoot: File get() = File(context.cacheDir, "receipts")

    public fun photosDir(negotiationId: String): File =
        File(photosRoot, sanitizeSegment(negotiationId)).apply { mkdirs() }

    public fun logosDir(): File = logosRoot.apply { mkdirs() }

    public fun cacheDir(): File = cacheRoot.apply { mkdirs() }

    /**
     * Copia a foto do exemplar para o armazenamento privado, com downscale até 1600 px.
     * Devolve `null` em qualquer falha, sem deixar temporário.
     */
    public fun storePhoto(
        negotiationId: String,
        exemplarId: String,
        source: File,
    ): StoredFile? = runCatching {
        if (!source.isFile) return@runCatching null
        val dir = photosDir(negotiationId)
        val target = File(dir, "${sanitizeSegment(exemplarId)}.jpg")
        val temp = File(dir, ".tmp-${System.nanoTime()}.jpg")
        try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(source.absolutePath, bounds)
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@runCatching null
            val sample = sampleSize(bounds.outWidth, bounds.outHeight)
            val options = BitmapFactory.Options().apply { inSampleSize = sample }
            val decoded = BitmapFactory.decodeFile(source.absolutePath, options) ?: return@runCatching null
            val scaled = scaleToMaxSide(decoded, MAX_PHOTO_SIDE)
            val bitmap = scaled ?: decoded
            temp.outputStream().use { output ->
                val ok = bitmap.compress(Bitmap.CompressFormat.JPEG, 90, output)
                if (!ok) error("Falha ao comprimir a foto.")
            }
            if (bitmap !== decoded) bitmap.recycle()
            decoded.recycle()
            if (!temp.renameTo(target)) error("Falha ao promover a foto.")
            val sha = sha256(target)
            StoredFile(
                relativePath = target.relativeTo(context.filesDir).invariantSeparatorsPath,
                sha256 = sha,
                bytes = target.length(),
            )
        } catch (error: Throwable) {
            temp.delete()
            null
        }
    }.getOrNull()

    /** Grava o logotipo congelado da revisão com promoção atômica. */
    public fun storeLogo(revisionId: String, bytes: ByteArray, mimeType: String): StoredFile? =
        runCatching {
            val dir = logosDir()
            val extension = when (mimeType.lowercase()) {
                "image/png" -> "png"
                "image/webp" -> "webp"
                else -> "jpg"
            }
            val target = File(dir, "${sanitizeSegment(revisionId)}.$extension")
            val temp = File(dir, ".tmp-${System.nanoTime()}.$extension")
            try {
                temp.writeBytes(bytes)
                if (!temp.renameTo(target)) error("Falha ao promover o logotipo.")
                StoredFile(
                    relativePath = target.relativeTo(context.filesDir).invariantSeparatorsPath,
                    sha256 = sha256(target),
                    bytes = target.length(),
                )
            } catch (error: Throwable) {
                temp.delete()
                null
            }
        }.getOrNull()

    /** Caminho relativo válido: dentro de `filesDir/receipts`, sem `..` e sem absoluto. */
    public fun isValidRelativePath(path: String): Boolean {
        if (path.isBlank() || path.startsWith("/") || path.contains("..")) return false
        val normalized = path.replace('\\', '/')
        if (!normalized.startsWith("receipts/")) return false
        val root = context.filesDir.canonicalFile
        val resolved = File(context.filesDir, normalized).canonicalFile
        return resolved.path.startsWith(root.path + File.separator)
    }

    /** Resolve um caminho de foto existente (relativo a `filesDir`, ex.: `images/...`). */
    public fun resolvePhotoSource(relativePath: String): File? {
        if (relativePath.isBlank() || relativePath.startsWith("/") || relativePath.contains("..")) return null
        val root = context.filesDir.canonicalFile
        val file = File(context.filesDir, relativePath.replace('\\', '/')).canonicalFile
        if (!file.path.startsWith(root.path + File.separator)) return null
        return file.takeIf { it.isFile }
    }

    /** Resolve um caminho relativo seguro para arquivo privado; `null` se inválido. */
    public fun resolve(relativePath: String?): File? {
        if (relativePath.isNullOrBlank() || !isValidRelativePath(relativePath)) return null
        val file = File(context.filesDir, relativePath.replace('\\', '/'))
        return file.takeIf { it.isFile }
    }

    /** Cria um temporário seguro em `cacheDir/receipts/` (extensão restrita). */
    public fun newTempFile(prefix: String, extension: String): File {
        val safeExtension = extension.lowercase().filter { it.isLetterOrDigit() }.take(4)
            .ifEmpty { "tmp" }
        val dir = cacheDir()
        return File(dir, "${sanitizeSegment(prefix)}-${System.nanoTime()}.$safeExtension")
    }

    /** Remove temporários de `cacheDir/receipts/`. */
    public fun cleanCache() {
        runCatching {
            val dir = File(context.cacheDir, "receipts")
            if (dir.exists()) dir.listFiles()?.forEach { it.deleteRecursively() }
        }
    }

    /** Exclusão total de dados: remove arquivos privados e o cache de comprovantes. */
    public fun deleteAll() {
        runCatching { File(context.filesDir, "receipts").deleteRecursively() }
        cleanCache()
    }

    private fun sampleSize(width: Int, height: Int): Int {
        var sample = 1
        while (maxOf(width, height) / sample > MAX_PHOTO_SIDE * 2) sample *= 2
        return sample
    }

    private fun scaleToMaxSide(bitmap: Bitmap, maxSide: Int): Bitmap? {
        val largest = maxOf(bitmap.width, bitmap.height)
        if (largest <= maxSide) return null
        val ratio = maxSide.toFloat() / largest
        val width = (bitmap.width * ratio).toInt().coerceAtLeast(1)
        val height = (bitmap.height * ratio).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(bitmap, width, height, true)
    }

    private fun sanitizeSegment(value: String): String {
        val cleaned = value.map { if (it.isLetterOrDigit() || it == '-' || it == '_') it else '_' }
            .joinToString("")
            .take(80)
        return cleaned.ifEmpty { "x" }
    }

    public companion object {
        public const val MAX_PHOTO_SIDE: Int = 1600
        public const val CACHE_DIR: String = "receipts"

        public fun sha256(file: File): String = sha256(file.readBytes())

        public fun sha256(bytes: ByteArray): String =
            MessageDigest.getInstance("SHA-256").digest(bytes)
                .joinToString("") { "%02x".format(it) }
    }
}
