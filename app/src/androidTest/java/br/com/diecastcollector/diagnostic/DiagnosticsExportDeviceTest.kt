package br.com.diecastcollector.diagnostic

import android.content.ContentValues
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import br.com.diecastcollector.data.diagnostics.DiagnosticCategory
import br.com.diecastcollector.data.diagnostics.DiagnosticCodec
import br.com.diecastcollector.data.diagnostics.DiagnosticEntry
import br.com.diecastcollector.data.diagnostics.DiagnosticEvent
import br.com.diecastcollector.data.diagnostics.DiagnosticField
import br.com.diecastcollector.data.diagnostics.DiagnosticLevel
import br.com.diecastcollector.data.diagnostics.DiagnosticOrigin
import br.com.diecastcollector.data.diagnostics.DiagnosticsStore
import br.com.diecastcollector.data.diagnostics.ExportResult
import java.io.File
import java.time.Instant
import java.util.UUID
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/** Cobre o caminho de `ContentResolver` usado pelo SAF sem depender do seletor do sistema. */
@RunWith(AndroidJUnit4::class)
class DiagnosticsExportDeviceTest {

    private val context
        get() = InstrumentationRegistry.getInstrumentation().targetContext
    private lateinit var store: DiagnosticsStore

    @Before
    fun setUp() {
        cleanup()
        store = DiagnosticsStore(context)
    }

    @After
    fun tearDown() {
        cleanup()
    }

    @Test
    fun exportaParaDocumentoRealELeDeVolta() {
        store.append(
            DiagnosticEntry(
                eventId = UUID.randomUUID().toString(),
                timestamp = Instant.now().toString(),
                level = DiagnosticLevel.INFO,
                category = DiagnosticCategory.APP,
                origin = DiagnosticOrigin.APP,
                event = DiagnosticEvent.APP_START,
                correlationId = UUID.randomUUID().toString(),
                fields = mapOf(DiagnosticField.APP_VERSION to "0.1.0"),
            ),
        )
        var fallbackFile: File? = null
        val uri: Uri = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            context.contentResolver.insert(
                MediaStore.Downloads.EXTERNAL_CONTENT_URI,
                ContentValues().apply {
                    put(MediaStore.Downloads.DISPLAY_NAME, "diagnostico-teste.jsonl")
                    put(MediaStore.Downloads.MIME_TYPE, "application/x-ndjson")
                    put(
                        MediaStore.Downloads.RELATIVE_PATH,
                        "${Environment.DIRECTORY_DOWNLOADS}/diecast-teste",
                    )
                },
            )!!
        } else {
            val file = File(context.cacheDir, "diagnostico-teste-${System.nanoTime()}.jsonl")
                .apply { createNewFile() }
            fallbackFile = file
            FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        }

        try {
            val result = context.contentResolver.openOutputStream(uri, "wt")!!.use {
                store.exportTo(it)
            }
            assertTrue(result is ExportResult.Success)
            val text = context.contentResolver.openInputStream(uri)!!
                .bufferedReader()
                .use { it.readText() }
            assertTrue(text.contains("\"type\":\"export\""))
            assertTrue(text.contains("APP_START"))
            // O processo do app também grava no mesmo diretório (APP_START na abertura), então
            // o teste confere o contrato: metadados + exatamente os eventos anunciados.
            val lines = text.trim().lines()
            assertEquals(1 + (result as ExportResult.Success).eventCount, lines.size)
            assertTrue(
                "linha de evento ilegível no arquivo exportado",
                lines.drop(1).all { DiagnosticCodec.decode(it) != null },
            )
        } finally {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                context.contentResolver.delete(uri, null, null)
            }
            fallbackFile?.delete()
        }
    }

    private fun cleanup() {
        File(context.filesDir, DiagnosticsStore.DIRECTORY).deleteRecursively()
    }
}
