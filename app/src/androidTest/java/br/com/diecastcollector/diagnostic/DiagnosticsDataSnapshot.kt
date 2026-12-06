package br.com.diecastcollector.diagnostic

import android.content.Context
import java.io.File
import java.security.MessageDigest
import org.junit.Assert.assertEquals

/** Prova que o diagnóstico só escreve em `filesDir/diagnostics`. */
internal object DiagnosticsDataSnapshot {

    data class Snapshot(
        val databases: Map<String, String>,
        val photos: Map<String, String>,
    )

    fun capture(context: Context): Snapshot = Snapshot(
        databases = hashes(File(context.applicationInfo.dataDir, "databases")),
        photos = hashes(File(context.filesDir, "images")),
    )

    fun assertUnchanged(context: Context, before: Snapshot) {
        val after = capture(context)
        assertEquals("algo em databases mudou", before.databases, after.databases)
        assertEquals("algo em images mudou", before.photos, after.photos)
    }

    fun seed(context: Context) {
        File(context.applicationInfo.dataDir, "databases").mkdirs()
        File(context.filesDir, "images").mkdirs()
        File(context.applicationInfo.dataDir, "databases/sentinela-diagnostico.db")
            .writeText("conteudo-do-banco")
        File(context.filesDir, "images/sentinela-diagnostico.jpg")
            .writeText("conteudo-da-foto")
    }

    fun removeSeed(context: Context) {
        File(context.applicationInfo.dataDir, "databases/sentinela-diagnostico.db").delete()
        File(context.filesDir, "images/sentinela-diagnostico.jpg").delete()
    }

    private fun hashes(directory: File): Map<String, String> {
        if (!directory.isDirectory) return emptyMap()
        return directory.walkTopDown()
            .filter { it.isFile }
            .associate { file ->
                file.relativeTo(directory).path to sha256(file)
            }
    }

    private fun sha256(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        file.inputStream().use { input ->
            val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
            while (true) {
                val read = input.read(buffer)
                if (read <= 0) break
                digest.update(buffer, 0, read)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }
}
