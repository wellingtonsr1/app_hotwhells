package br.com.diecastcollector.diagnostic

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import br.com.diecastcollector.data.diagnostics.CorrelationId
import br.com.diecastcollector.data.diagnostics.DiagnosticCategory
import br.com.diecastcollector.data.diagnostics.DiagnosticEntry
import br.com.diecastcollector.data.diagnostics.DiagnosticEvent
import br.com.diecastcollector.data.diagnostics.DiagnosticField
import br.com.diecastcollector.data.diagnostics.DiagnosticLevel
import br.com.diecastcollector.data.diagnostics.DiagnosticOrigin
import br.com.diecastcollector.data.diagnostics.DiagnosticsLogger
import br.com.diecastcollector.data.diagnostics.DiagnosticsStore
import java.io.ByteArrayOutputStream
import java.io.File
import java.time.Instant
import java.util.UUID
import org.junit.After
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class DiagnosticsPrivacyDeviceTest {

    private val context
        get() = InstrumentationRegistry.getInstrumentation().targetContext
    private lateinit var store: DiagnosticsStore

    @Before
    fun setUp() {
        cleanup()
        DiagnosticsDataSnapshot.seed(context)
        store = DiagnosticsStore(context)
    }

    @After
    fun tearDown() {
        DiagnosticsDataSnapshot.removeSeed(context)
        cleanup()
    }

    @Test
    fun arquivoExportadoNaoTemPrecoNotaFotoNemCaminho() {
        val before = DiagnosticsDataSnapshot.capture(context)
        store.append(
            DiagnosticEntry(
                eventId = UUID.randomUUID().toString(),
                timestamp = Instant.now().toString(),
                level = DiagnosticLevel.INFO,
                category = DiagnosticCategory.IMPORT,
                origin = DiagnosticOrigin.CORE_DATA,
                event = DiagnosticEvent.IMPORT_STARTED,
                correlationId = UUID.randomUUID().toString(),
                fields = mapOf(
                    DiagnosticField.ROW_COUNT to "12",
                    DiagnosticField.APP_VERSION to "0.1.0",
                ),
            ),
        )
        // Execução real: a mensagem da exceção não chega ao arquivo.
        val logger = DiagnosticsLogger(store)
        logger.error(
            event = DiagnosticEvent.IMPORT_FAILED,
            correlationId = CorrelationId.new(),
            cause = IllegalStateException("senha=SENTINELA-SENHA token=SENTINELA-TOKEN"),
        )
        kotlinx.coroutines.runBlocking { logger.flush() }

        // Linha adulterada no armazenamento: a leitura reaplica a allowlist.
        val file = File(context.filesDir, DiagnosticsStore.DIRECTORY).listFiles()!!.single()
        file.appendText(
            """{"schemaVersion":1,"eventId":"${UUID.randomUUID()}","timestamp":"${Instant.now()}","level":"INFO","category":"IMPORT","origin":"CORE_DATA","event":"IMPORT_STARTED","correlationId":"${UUID.randomUUID()}","fields":{"preco":"999999","nota":"SENTINELA-NOTA","photoUri":"content://segredo","rowCount":"1"}}""" + "\n",
        )
        val output = ByteArrayOutputStream()

        store.exportTo(output)
        val text = output.toString(Charsets.UTF_8.name())

        assertFalse(text.contains("999999"))
        assertFalse(text.contains("SENTINELA-NOTA"))
        assertFalse(text.contains("SENTINELA-SENHA"))
        assertFalse(text.contains("SENTINELA-TOKEN"))
        assertFalse(text.contains("content://segredo"))
        assertFalse(text.contains(context.filesDir.absolutePath))
        assertTrue(text.contains("rowCount"))
        DiagnosticsDataSnapshot.assertUnchanged(context, before)
        logger.close()
    }

    @Test
    fun eventosNovosDeIntegridadeBackupERestauracaoNaoVazamDadosDoAcevo() {
        val before = DiagnosticsDataSnapshot.capture(context)
        store.append(
            DiagnosticEntry(
                eventId = UUID.randomUUID().toString(),
                timestamp = Instant.now().toString(),
                level = DiagnosticLevel.INFO,
                category = DiagnosticCategory.DATA,
                origin = DiagnosticOrigin.CORE_DATA,
                event = DiagnosticEvent.INTEGRITY_CHECK_FINISHED,
                correlationId = UUID.randomUUID().toString(),
                fields = mapOf(
                    DiagnosticField.OPERATION to "integrity_check",
                    DiagnosticField.STATUS to "success",
                    DiagnosticField.RESULT_STATE to "attention",
                    DiagnosticField.ISSUE_COUNT to "2",
                    DiagnosticField.VIOLATION_COUNT to "0",
                    DiagnosticField.SCHEMA_VERSION to "5",
                    DiagnosticField.MISSING_COUNT to "1",
                    DiagnosticField.ORPHAN_COUNT to "1",
                    DiagnosticField.DURATION_MS to "150",
                ),
            ),
        )
        store.append(
            DiagnosticEntry(
                eventId = UUID.randomUUID().toString(),
                timestamp = Instant.now().toString(),
                level = DiagnosticLevel.INFO,
                category = DiagnosticCategory.BACKUP,
                origin = DiagnosticOrigin.BACKUP,
                event = DiagnosticEvent.OPERATION_FINISHED,
                correlationId = UUID.randomUUID().toString(),
                fields = mapOf(
                    DiagnosticField.OPERATION to "restore",
                    DiagnosticField.STATUS to "success",
                    DiagnosticField.MODE to "merge",
                    DiagnosticField.RESULT_STATE to "success",
                    DiagnosticField.ENTITY_COUNTS_BEFORE to "exemplars:1 photos:1",
                    DiagnosticField.ENTITY_COUNTS_AFTER to "exemplars:2 photos:2",
                    DiagnosticField.PHOTO_COUNT to "2",
                    DiagnosticField.WARNING_COUNT to "0",
                    DiagnosticField.PRESERVED to "true",
                ),
            ),
        )
        val output = ByteArrayOutputStream()

        store.exportTo(output)
        val text = output.toString(Charsets.UTF_8.name())

        assertTrue(text.contains("integrity_check"))
        assertTrue(text.contains("resultState"))
        assertTrue(text.contains("entityCountsBefore"))
        assertFalse(text.contains("R$"))
        assertFalse(text.contains("preco"))
        assertFalse(text.contains("observacao"))
        assertFalse(text.contains(context.filesDir.absolutePath))
        DiagnosticsDataSnapshot.assertUnchanged(context, before)
    }

    private fun cleanup() {
        File(context.filesDir, DiagnosticsStore.DIRECTORY).deleteRecursively()
    }
}
