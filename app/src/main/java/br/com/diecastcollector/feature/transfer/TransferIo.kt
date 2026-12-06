package br.com.diecastcollector.feature.transfer

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import br.com.diecastcollector.data.importexport.CsvFormatException
import br.com.diecastcollector.data.importexport.FileFailure
import br.com.diecastcollector.data.importexport.XlsxReader
import br.com.diecastcollector.domain.backup.BackupException
import br.com.diecastcollector.domain.backup.BackupFailure
import java.io.BufferedInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.InputStream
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

/**
 * Aceita CSV ou XLSX, como a tela de importação já fazia (T113, FR-1228/FR-1229, D-14).
 *
 * A assinatura é lida nos primeiros bytes, sem carregar o arquivo; o XLSX é lido com o
 * limite de 20 MB aplicado durante a leitura, então um arquivo acima do teto é recusado com
 * E012 antes de ocupar memória. O caminho CSV continua idêntico ao de antes (`readBytes` +
 * UTF-8), inclusive no consumo.
 */
internal suspend fun readImportText(context: Context, source: Uri): String =
    withContext(Dispatchers.IO) {
        val resolver = context.contentResolver
        val mime = resolver.getType(source)
        val name = displayName(resolver, source)
        resolver.openInputStream(source)?.use { input ->
            readImportStream(input, mime, name)
        } ?: throw IllegalStateException("Não foi possível ler o arquivo escolhido.")
    }

/** Decide e lê a partir de qualquer [InputStream], sem depender do `ContentResolver`. */
internal fun readImportStream(input: InputStream, mime: String?, name: String?): String {
    val stream = if (input.markSupported()) input else BufferedInputStream(input)
    return stream.use { source ->
        val prefix = readPrefix(source)
        if (looksLikeXlsx(prefix, mime, name)) {
            val bytes = readAtMost(source, XlsxReader.MAX_COMPRESSED_BYTES)
            XlsxReader.toCsv(bytes).csv
        } else {
            String(source.readBytes(), Charsets.UTF_8)
        }
    }
}

/**
 * XLSX quando o conteúdo começa com `PK`, quando o MIME é de planilha (inclusive `.xlsm`) ou
 * quando o nome termina em `.xlsx`/`.xlsm`. Nome de XLSX com conteúdo que não é ZIP vira E013
 * no leitor, e não CSV lido como texto.
 */
internal fun looksLikeXlsx(prefix: ByteArray, mime: String?, name: String?): Boolean {
    val zipSignature = prefix.size >= 2 &&
        prefix[0] == 'P'.code.toByte() && prefix[1] == 'K'.code.toByte()
    if (zipSignature) return true
    val spreadsheetMime = mime?.let {
        it.contains("spreadsheet", ignoreCase = true) ||
            it.contains("macroEnabled", ignoreCase = true)
    } == true
    val spreadsheetName = name?.lowercase()?.let {
        it.endsWith(".xlsx") || it.endsWith(".xlsm")
    } == true
    return spreadsheetMime || spreadsheetName
}

/** Lê no máximo [maxBytes]; acima disso recusa com E012 e não guarda o excedente. */
internal fun readAtMost(input: InputStream, maxBytes: Long): ByteArray {
    val output = ByteArrayOutputStream()
    val buffer = ByteArray(32 * 1024)
    var total = 0L
    while (true) {
        val read = input.read(buffer)
        if (read < 0) break
        if (read == 0) continue
        total += read
        if (total > maxBytes) throw CsvFormatException(FileFailure.LIMIT.message)
        output.write(buffer, 0, read)
    }
    return output.toByteArray()
}

private fun readPrefix(input: InputStream): ByteArray {
    input.mark(2)
    val prefix = ByteArray(2)
    var read = 0
    while (read < prefix.size) {
        val count = input.read(prefix, read, prefix.size - read)
        if (count < 0) break
        read += count
    }
    input.reset()
    return prefix.copyOf(read)
}

private fun displayName(resolver: android.content.ContentResolver, source: Uri): String? =
    runCatching {
        resolver.query(source, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
            ?.use { cursor ->
                if (cursor.moveToFirst()) cursor.getString(0) else null
            }
    }.getOrNull() ?: source.lastPathSegment
