package br.com.diecastcollector.feature.transfer

import android.content.Context
import android.net.Uri
import br.com.diecastcollector.data.importexport.XlsxReader
import br.com.diecastcollector.domain.backup.BackupException
import br.com.diecastcollector.domain.backup.BackupFailure
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Leitura dos arquivos escolhidos no seletor (SAF), compartilhada entre tela e worker. */
internal suspend fun copyUriToCache(
    context: Context,
    source: Uri,
    prefix: String,
): File = withContext(Dispatchers.IO) {
    val copy = File.createTempFile(prefix, ".bin", context.cacheDir)
    context.contentResolver.openInputStream(source)?.use { input ->
        copy.outputStream().use { output -> input.copyTo(output) }
    } ?: throw BackupException(
        BackupFailure.NOT_A_PACKAGE,
        "Não foi possível ler o arquivo escolhido.",
    )
    copy
}

/** Remove o temporário de restauração; já removido ou inacessível não é erro (T635). */
internal fun deleteRestoreFile(file: File) {
    runCatching {
        if (file.exists()) file.delete()
    }
}

/**
 * Remove temporários de restauração abandonados por processo encerrado (FR-630).
 *
 * Só arquivos com mais de 24 h saem: um `backup-restore-*` recente pode ser a inspeção que
 * o usuário está prestes a confirmar. Falhas de remoção são ignoradas para não derrubar a
 * operação principal.
 */
internal fun sweepRestoreCache(context: Context, now: Long = System.currentTimeMillis()) {
    val cutoff = now - RESTORE_CACHE_MAX_AGE_MS
    context.cacheDir.listFiles()
        ?.filter { file ->
            file.isFile &&
                file.name.startsWith(RESTORE_CACHE_PREFIX) &&
                file.lastModified() < cutoff
        }
        ?.forEach(::deleteRestoreFile)
}

private const val RESTORE_CACHE_PREFIX = "backup-restore-"
private const val RESTORE_CACHE_MAX_AGE_MS = 24L * 60 * 60 * 1000

/** Aceita CSV ou XLSX, como a tela de importação já fazia (T113). */
internal suspend fun readImportText(context: Context, source: Uri): String =
    withContext(Dispatchers.IO) {
        val bytes = context.contentResolver.openInputStream(source)?.use { it.readBytes() }
            ?: throw IllegalStateException("Não foi possível ler o arquivo escolhido.")
        val mime = context.contentResolver.getType(source)
        val zipSignature =
            bytes.size >= 2 && bytes[0] == 'P'.code.toByte() && bytes[1] == 'K'.code.toByte()
        if (zipSignature || mime?.contains("spreadsheet") == true) {
            XlsxReader.toCsv(bytes).csv
        } else {
            String(bytes, Charsets.UTF_8)
        }
    }
