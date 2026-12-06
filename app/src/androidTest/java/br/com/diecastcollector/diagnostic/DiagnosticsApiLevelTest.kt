package br.com.diecastcollector.diagnostic

import android.os.Build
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
import br.com.diecastcollector.data.diagnostics.ExportResult
import java.io.ByteArrayOutputStream
import java.io.File
import java.time.Instant
import java.util.UUID
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Cobre o comportamento em API 26 (sem `ApplicationExitInfo`) e em API 36 (com ele).
 * O mesmo arquivo roda nas duas versões; as diferenças são verificadas por `SDK_INT`.
 */
@RunWith(AndroidJUnit4::class)
class DiagnosticsApiLevelTest {

    private val context
        get() = InstrumentationRegistry.getInstrumentation().targetContext
    private lateinit var store: DiagnosticsStore
    private lateinit var logger: DiagnosticsLogger
    private lateinit var session: DiagnosticsSession

    @Before
    fun setUp() {
        cleanup()
        store = DiagnosticsStore(context)
        logger = DiagnosticsLogger(store)
        session = DiagnosticsSession(
            context = context,
            store = store,
            logger = logger,
            applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.IO),
        )
    }

    @After
    fun tearDown() {
        logger.close()
        cleanup()
    }

    @Test
    fun exportaDiagnosticoNaApiAtual() {
        // A abertura do processo também grava APP_START, em paralelo; não fixar o total.
        repeat(2) { index ->
            store.append(entry(DiagnosticEvent.IMPORT_FINISHED, index))
        }
        val output = ByteArrayOutputStream()

        val result = store.exportTo(output)

        assertTrue("resultado inesperado: $result", result is ExportResult.Success)
        result as ExportResult.Success
        assertTrue(result.eventCount >= 2)
        assertEquals(0, result.skippedCount)
        val lines = output.toString(Charsets.UTF_8.name()).trim().lines()
        assertEquals(result.eventCount + 1, lines.size)
        assertTrue(lines.first().contains("\"type\":\"export\""))
        assertTrue(lines.first().contains("\"apiLevel\":${Build.VERSION.SDK_INT}"))
        assertEquals(2, lines.count { it.contains("IMPORT_FINISHED") })
    }

    @Test
    fun recuperaEncerramentoNaoLimpo() {
        store.append(
            DiagnosticEntry(
                eventId = UUID.randomUUID().toString(),
                timestamp = Instant.now().minusSeconds(60).toString(),
                level = DiagnosticLevel.INFO,
                category = DiagnosticCategory.APP,
                origin = DiagnosticOrigin.APP,
                event = DiagnosticEvent.APP_START,
                correlationId = UUID.randomUUID().toString(),
                fields = mapOf(DiagnosticField.API_LEVEL to Build.VERSION.SDK_INT.toString()),
            ),
        )

        runBlocking { session.onStart().join() }
        runBlocking { logger.flush() }

        // O app abre a própria sessão em paralelo, então há mais de um APP_START e pode
        // haver mais de um APP_UNCLEAN_EXIT; a contagem exata é do SessionRecoveryTest.
        val events = store.readValidEntries().map { it.event }
        assertTrue("faltou APP_UNCLEAN_EXIT: $events", events.contains(DiagnosticEvent.APP_UNCLEAN_EXIT))
        assertTrue("faltou APP_START: $events", events.count { it == DiagnosticEvent.APP_START } >= 2)
    }

    @Test
    fun naoFalhaNemRegistraMotivoDeSaidaSemApplicationExitInfo() {
        runBlocking { session.onStart().join() }
        runBlocking { logger.flush() }

        val events = store.readValidEntries().map { it.event }
        assertTrue("faltou APP_START: $events", events.contains(DiagnosticEvent.APP_START))
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) {
            assertFalse(
                "APP_EXIT_REASON não existe abaixo de 30: $events",
                events.contains(DiagnosticEvent.APP_EXIT_REASON),
            )
        }
        // Em API 30+, o motivo depende do histórico do aparelho; a chamada não pode falhar.
        assertFalse(events.contains(DiagnosticEvent.DIAGNOSTICS_WRITE_FAILED))
    }

    private fun entry(event: DiagnosticEvent, index: Int): DiagnosticEntry = DiagnosticEntry(
        eventId = UUID.randomUUID().toString(),
        timestamp = Instant.now().toString(),
        level = DiagnosticLevel.INFO,
        category = DiagnosticCategory.IMPORT,
        origin = DiagnosticOrigin.APP,
        event = event,
        correlationId = CorrelationId.new().value,
        fields = mapOf(DiagnosticField.EVENT_COUNT to index.toString()),
    )

    private fun cleanup() {
        File(context.filesDir, DiagnosticsStore.DIRECTORY).deleteRecursively()
    }
}
