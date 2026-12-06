package br.com.diecastcollector.feature.settings

import br.com.diecastcollector.data.diagnostics.DiagnosticEvent
import br.com.diecastcollector.data.diagnostics.DiagnosticField
import br.com.diecastcollector.data.diagnostics.DiagnosticLevel
import br.com.diecastcollector.data.diagnostics.DiagnosticsLogger
import br.com.diecastcollector.data.diagnostics.DiagnosticsStore
import br.com.diecastcollector.diagnostic.DefaultOperationTracker
import br.com.diecastcollector.diagnostic.OperationKind
import br.com.diecastcollector.diagnostic.OperationTracker
import com.google.common.truth.Truth.assertThat
import java.io.File
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class DiagnosticsOperationCorrelationTest {

    private val application get() = RuntimeEnvironment.getApplication()
    private lateinit var store: DiagnosticsStore
    private lateinit var logger: DiagnosticsLogger
    private lateinit var tracker: OperationTracker

    @Before
    fun setUp() {
        cleanup()
        store = DiagnosticsStore(application)
        logger = DiagnosticsLogger(store)
        tracker = DefaultOperationTracker(logger)
    }

    @After
    fun tearDown() {
        logger.close()
        cleanup()
    }

    @Test
    fun importacaoCompartilhaCorrelacaoDoInicioAoFim() = runBlocking {
        val operation = tracker.start(
            OperationKind.IMPORT,
            screen = "import",
            fields = mapOf(DiagnosticField.ROW_COUNT to "12"),
        )
        operation.finish(fields = mapOf(DiagnosticField.ROW_COUNT to "10"))
        operation.close()
        logger.flush()

        val entries = store.readValidEntries().toList()
        val start = entries.first { it.event == DiagnosticEvent.IMPORT_STARTED }
        val finish = entries.first { it.event == DiagnosticEvent.IMPORT_FINISHED }
        assertThat(start.correlationId).isEqualTo(operation.correlationId.value)
        assertThat(finish.correlationId).isEqualTo(operation.correlationId.value)
        assertThat(finish.fields[DiagnosticField.ROW_COUNT]).isEqualTo("10")
        assertThat(finish.fields[DiagnosticField.STATUS]).isEqualTo("success")
        assertThat(entries.count { it.event == DiagnosticEvent.IMPORT_FINISHED }).isEqualTo(1)
    }

    @Test
    fun falhaTemOccurrenceIdECodigoSemSegundoEvento() = runBlocking {
        val operation = tracker.start(OperationKind.IMPORT)
        operation.fail(
            cause = IllegalStateException("E012: limite excedido"),
            errorCode = "E012",
        )
        operation.close()
        logger.flush()

        val failure = store.readValidEntries()
            .first { it.event == DiagnosticEvent.IMPORT_FAILED }
        assertThat(failure.correlationId).isEqualTo(operation.correlationId.value)
        assertThat(failure.occurrenceId).isNotNull()
        assertThat(failure.fields[DiagnosticField.ERROR_CODE]).isEqualTo("E012")
        assertThat(failure.fields[DiagnosticField.STATUS]).isEqualTo("failure")
        assertThat(failure.level).isEqualTo(DiagnosticLevel.ERROR)
    }

    @Test
    fun cancelamentoEncerraComStatusCancelado() = runBlocking {
        val operation = tracker.start(OperationKind.CATALOG_SAVE)
        operation.cancel()
        operation.close()
        logger.flush()

        val finish = store.readValidEntries()
            .first { it.event == DiagnosticEvent.OPERATION_FINISHED }
        assertThat(finish.correlationId).isEqualTo(operation.correlationId.value)
        assertThat(finish.fields[DiagnosticField.STATUS]).isEqualTo("cancelled")
    }

    @Test
    fun categoriasEEncerramentosDeCadaOperacao() = runBlocking {
        OperationKind.entries.forEach { kind ->
            tracker.start(kind).finish()
        }
        logger.flush()

        val entries = store.readValidEntries().toList()
        OperationKind.entries.forEach { kind ->
            assertThat(entries.any { it.event == kind.startEvent }).isTrue()
            assertThat(entries.any { it.event == kind.finishEvent }).isTrue()
        }
    }

    @Test
    fun reconhecimentoFalhaComoWarnENaoComoError() = runBlocking {
        val operation = tracker.start(OperationKind.RECOGNITION)
        operation.fail(cause = IllegalStateException("leitura falhou"))
        logger.flush()

        val failure = store.readValidEntries()
            .first { it.event == DiagnosticEvent.RECOGNITION_FAILED }
        assertThat(failure.level).isEqualTo(DiagnosticLevel.WARN)
    }

    private fun cleanup() {
        File(application.filesDir, DiagnosticsStore.DIRECTORY).deleteRecursively()
    }
}
