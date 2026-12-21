package br.com.diecastcollector.data.diagnostics

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.io.OutputStream
import java.time.Instant
import java.time.temporal.ChronoUnit
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Arquivos JSONL privados, com rotação, teto e retenção (Spec 015, RF-04).
 *
 * O banco Room da coleção não é lido nem escrito aqui. A escrita normal vem de um único
 * consumidor; a escrita de crash usa [appendSync] porque o processo está morrendo.
 */
@Singleton
public class DiagnosticsStore @Inject constructor(
    @ApplicationContext private val context: Context,
) {

    private val lock: Any = Any()

    private val root: File
        get() = File(context.filesDir, DIRECTORY)

    public fun append(entry: DiagnosticEntry): Boolean = synchronized(lock) {
        runCatching {
            ensureDirectory()
            val line = DiagnosticCodec.encode(entry)
            rotateIfNeeded(line.toByteArray(Charsets.UTF_8).size.toLong())
            activeFileOrCreate().appendLine(line)
        }.isSuccess
    }

    /** Caminho da falha fatal: uma linha, sem fila e sem rotação. */
    public fun appendSync(entry: DiagnosticEntry): Boolean = synchronized(lock) {
        val ok = runCatching {
            ensureDirectory()
            activeFileOrCreate().appendLine(DiagnosticCodec.encode(entry))
        }.isSuccess
        if (!ok) Log.w(TAG, "Falha ao persistir o diagnóstico de crash.")
        ok
    }

    public fun summary(): DiagnosticsSummary = synchronized(lock) {
        val entries = readValidEntries().toList()
        val timestamps = entries.mapNotNull { entry -> runCatching { Instant.parse(entry.timestamp) }.getOrNull() }
        DiagnosticsSummary(
            eventCount = entries.size,
            oldestTimestamp = timestamps.minOrNull(),
            newestTimestamp = timestamps.maxOrNull(),
            errorCount = entries.count { it.level == DiagnosticLevel.ERROR || it.level == DiagnosticLevel.FATAL },
            warningCount = entries.count { it.level == DiagnosticLevel.WARN },
            totalBytes = files().sumOf { it.length() },
        )
    }

    public fun readValidEntries(): Sequence<DiagnosticEntry> {
        val snapshot = synchronized(lock) { files() }
        return sequence {
            for (file in snapshot) {
                val lines = runCatching { file.readLines() }.getOrDefault(emptyList())
                for (line in lines) {
                    DiagnosticCodec.decode(line)?.let { yield(it) }
                }
            }
        }
    }

    public fun prune(now: Instant = Instant.now()) {
        synchronized(lock) {
            pruneLocked(now)
        }
    }

    public fun exportTo(output: OutputStream): ExportResult {
        val entries = readValidEntries().toList()
        val snapshot = synchronized(lock) { files() }
        val skipped = snapshot.sumOf { file ->
            runCatching { file.readLines() }.getOrDefault(emptyList())
                .count { DiagnosticCodec.decode(it) == null }
        }
        val metadata = ExportMetadata(
            exportedAt = Instant.now().toString(),
            appVersion = packageVersion(),
            apiLevel = Build.VERSION.SDK_INT,
            device = DiagnosticSanitizer.sanitizeDevice(
                "${Build.MANUFACTURER} ${Build.MODEL}".trim(),
            ) ?: "desconhecido",
            from = entries.firstOrNull()?.timestamp,
            to = entries.lastOrNull()?.timestamp,
        )

        return try {
            var bytes = 0L
            val header = DiagnosticCodec.encodeMetadata(metadata) + "\n"
            val headerBytes = header.toByteArray(Charsets.UTF_8)
            output.write(headerBytes)
            bytes += headerBytes.size
            entries.forEach { entry ->
                val line = (DiagnosticCodec.encode(entry) + "\n").toByteArray(Charsets.UTF_8)
                output.write(line)
                bytes += line.size
            }
            output.flush()
            if (entries.isEmpty()) {
                ExportResult.Empty
            } else {
                ExportResult.Success(
                    eventCount = entries.size,
                    skippedCount = skipped,
                    bytes = bytes,
                )
            }
        } catch (error: Exception) {
            ExportResult.Failure(ExportFailure.WRITE_FAILED)
        }
    }

    private fun ensureDirectory() {
        if (!root.exists() && !root.mkdirs()) {
            throw IllegalStateException("Não foi possível criar o diretório de diagnóstico.")
        }
    }

    private fun rotateIfNeeded(incomingBytes: Long) {
        val active = activeFile() ?: return
        if (active.length() == 0L || active.length() + incomingBytes <= MAX_FILE_BYTES) return
        newFile()
        pruneLocked(Instant.now())
    }

    private fun activeFileOrCreate(): File = activeFile() ?: newFile()

    private fun activeFile(): File? = files().maxByOrNull { it.name }

    private fun newFile(): File {
        val base = System.currentTimeMillis()
        var candidate = File(root, "$FILE_PREFIX$base$FILE_SUFFIX")
        var suffix = 1
        while (candidate.exists()) {
            candidate = File(root, "$FILE_PREFIX$base-$suffix$FILE_SUFFIX")
            suffix++
        }
        candidate.createNewFile()
        return candidate
    }

    private fun files(): List<File> {
        val all = root.listFiles() ?: return emptyList()
        return all.filter { it.isFile && it.name.startsWith(FILE_PREFIX) && it.name.endsWith(FILE_SUFFIX) }
            .sortedBy { it.name }
    }

    private fun pruneLocked(now: Instant) {
        val cutoff = now.minus(RETENTION_DAYS, ChronoUnit.DAYS).toEpochMilli()
        files().filter { it.lastModified() < cutoff }.forEach { it.delete() }

        var remaining = files()
        var total = remaining.sumOf { it.length() }
        while (remaining.size > MAX_FILES || total > MAX_TOTAL_BYTES) {
            val active = activeFile()
            val oldest = remaining.firstOrNull { it != active } ?: break
            total -= oldest.length()
            oldest.delete()
            remaining = remaining.filter { it != oldest }
        }
    }

    @Suppress("DEPRECATION")
    private fun packageVersion(): String {
        val packageManager = context.packageManager
        val info = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            packageManager.getPackageInfo(
                context.packageName,
                PackageManager.PackageInfoFlags.of(0),
            )
        } else {
            packageManager.getPackageInfo(context.packageName, 0)
        }
        return info.versionName ?: "desconhecida"
    }

    private fun File.appendLine(line: String) {
        java.io.FileOutputStream(this, true).use { output ->
            // Um arquivo truncado externamente pode não terminar em `\n`; sem isto o
            // próximo evento ficaria colado à linha inválida e também seria descartado.
            if (length() > 0 && !endsWithNewline()) {
                output.write("\n".toByteArray(Charsets.UTF_8))
            }
            output.write((line + "\n").toByteArray(Charsets.UTF_8))
            output.flush()
        }
    }

    private fun File.endsWithNewline(): Boolean = runCatching {
        java.io.RandomAccessFile(this, "r").use { file ->
            file.seek(length() - 1)
            file.readByte().toInt() == '\n'.code
        }
    }.getOrDefault(false)

    public companion object {
        public const val DIRECTORY: String = "diagnostics"
        public const val FILE_PREFIX: String = "diagnostics-"
        public const val FILE_SUFFIX: String = ".jsonl"
        public const val MAX_FILE_BYTES: Long = 512L * 1024
        public const val MAX_FILES: Int = 4
        public const val MAX_TOTAL_BYTES: Long = 2L * 1024 * 1024
        public const val RETENTION_DAYS: Long = 14
        private const val TAG = "DiecastDiagnostics"
    }
}
