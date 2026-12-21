package br.com.diecastcollector.feature.settings

import br.com.diecastcollector.data.diagnostics.DiagnosticCategory
import br.com.diecastcollector.data.diagnostics.DiagnosticEventDetail
import br.com.diecastcollector.data.diagnostics.DiagnosticEventSummary
import br.com.diecastcollector.data.diagnostics.DiagnosticField
import br.com.diecastcollector.data.diagnostics.DiagnosticsFilter
import br.com.diecastcollector.data.diagnostics.DiagnosticsPage
import br.com.diecastcollector.data.diagnostics.DiagnosticsRepository
import br.com.diecastcollector.data.diagnostics.DiagnosticsSummary
import br.com.diecastcollector.data.diagnostics.ExportResult
import br.com.diecastcollector.data.diagnostics.IntegrityLastRun
import br.com.diecastcollector.data.diagnostics.LastBackupState
import br.com.diecastcollector.data.diagnostics.LastRestoreState
import br.com.diecastcollector.diagnostic.OperationKind
import br.com.diecastcollector.diagnostic.RecordingOperationTracker
import br.com.diecastcollector.domain.model.DatabaseIntegrity
import br.com.diecastcollector.domain.model.IntegrityState
import br.com.diecastcollector.domain.repository.DatabaseIntegrityRepository
import com.google.common.truth.Truth.assertThat
import java.io.OutputStream
import java.time.Instant
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/**
 * Verificação de integridade sob demanda (Spec 033, T014, FR-006–FR-009, FR-021):
 * acionamento único, estado, erro, registro no diagnóstico e último resultado.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class DiagnosticsIntegrityViewModelTest {

    private val repository = FakeDiagnosticsRepository()
    private val integrity = FakeIntegrityRepository()
    private val tracker = RecordingOperationTracker()
    private lateinit var viewModel: DiagnosticsViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        viewModel = newViewModel()
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun newViewModel(): DiagnosticsViewModel = DiagnosticsViewModel(
        context = RuntimeEnvironment.getApplication(),
        repository = repository,
        integrityRepository = integrity,
        operationTracker = tracker,
    )

    @Test
    fun `abrir a tela nao executa a verificacao automaticamente`() = runBlocking<Unit> {
        delay(30)
        assertThat(integrity.calls).isEqualTo(0)
        assertThat(viewModel.state.value.integrityRunning).isFalse()
        assertThat(tracker.records).isEmpty()
    }

    @Test
    fun `taque duplo executa a verificacao uma unica vez e registra o resultado`() = runBlocking<Unit> {
        integrity.gate = CompletableDeferred()
        integrity.result = DatabaseIntegrity(
            state = IntegrityState.INTACT,
            schemaVersion = 5,
            expectedSchemaVersion = 5,
            durationMs = 42,
            issueCount = 0,
        )
        repository.integrityLast = IntegrityLastRun(
            state = IntegrityState.INTACT,
            checkedAt = Instant.parse("2026-12-20T10:00:00Z"),
            durationMs = 42,
            issueCount = 0,
            violationCount = 0,
            missingPhotos = 0,
            orphanPhotos = 0,
            interrupted = false,
        )

        viewModel.runIntegrityCheck()
        awaitState { it.integrityRunning }
        viewModel.runIntegrityCheck()

        integrity.gate!!.complete(Unit)
        awaitState { !it.integrityRunning && it.integrityResult != null }

        assertThat(integrity.calls).isEqualTo(1)
        val state = viewModel.state.value
        assertThat(state.integrityResult?.state).isEqualTo(IntegrityState.INTACT)
        assertThat(state.integrityLast?.state).isEqualTo(IntegrityState.INTACT)
        assertThat(state.integrityLast?.durationMs).isEqualTo(42)

        val started = tracker.records.single { it.outcome == RecordingOperationTracker.Outcome.STARTED }
        val finished = tracker.records.single { it.outcome == RecordingOperationTracker.Outcome.FINISHED }
        assertThat(started.kind).isEqualTo(OperationKind.INTEGRITY)
        assertThat(finished.kind).isEqualTo(OperationKind.INTEGRITY)
        assertThat(finished.fields[DiagnosticField.RESULT_STATE]).isEqualTo("intact")
        assertThat(finished.fields[DiagnosticField.ISSUE_COUNT]).isEqualTo("0")
        assertThat(finished.fields[DiagnosticField.SCHEMA_VERSION]).isEqualTo("5")
        assertThat(finished.fields[DiagnosticField.DURATION_MS]).isEqualTo("42")
    }

    @Test
    fun `resultado com falha registra aviso e contagem de problemas`() = runBlocking<Unit> {
        integrity.result = DatabaseIntegrity(
            state = IntegrityState.FAILED,
            schemaVersion = 5,
            expectedSchemaVersion = 5,
            issueCount = 2,
            violationCount = 1,
            missingPhotos = 1,
        )

        viewModel.runIntegrityCheck()
        awaitState { !it.integrityRunning && it.integrityResult != null }

        val finished = tracker.records.single { it.outcome == RecordingOperationTracker.Outcome.FINISHED }
        assertThat(finished.fields[DiagnosticField.RESULT_STATE]).isEqualTo("failed")
        assertThat(finished.fields[DiagnosticField.ISSUE_COUNT]).isEqualTo("2")
        assertThat(finished.fields[DiagnosticField.VIOLATION_COUNT]).isEqualTo("1")
        assertThat(finished.fields[DiagnosticField.MISSING_COUNT]).isEqualTo("1")
        assertThat(finished.fields[DiagnosticField.STATUS]).isEqualTo("failure")
    }

    @Test
    fun `verificacao nao concluida registra falha e nunca aparece como integra`() = runBlocking<Unit> {
        integrity.result = DatabaseIntegrity(state = IntegrityState.NOT_COMPLETED, issueCount = 1)

        viewModel.runIntegrityCheck()
        awaitState { !it.integrityRunning && it.integrityResult != null }

        val failed = tracker.records.single { it.outcome == RecordingOperationTracker.Outcome.FAILED }
        assertThat(failed.kind).isEqualTo(OperationKind.INTEGRITY)
        assertThat(failed.fields[DiagnosticField.RESULT_STATE]).isEqualTo("not_completed")
        assertThat(failed.fields[DiagnosticField.ERROR_CODE]).isEqualTo("INTEGRITY_NOT_COMPLETED")
        assertThat(viewModel.state.value.integrityResult?.state).isEqualTo(IntegrityState.NOT_COMPLETED)
    }

    @Test
    fun `excecao do repositorio nao quebra a tela e libera o botao`() = runBlocking<Unit> {
        integrity.failure = IllegalStateException("banco indisponivel")

        viewModel.runIntegrityCheck()
        awaitState { !it.integrityRunning && tracker.records.any { r -> r.outcome == RecordingOperationTracker.Outcome.FAILED } }

        val failed = tracker.records.single { it.outcome == RecordingOperationTracker.Outcome.FAILED }
        assertThat(failed.fields[DiagnosticField.ERROR_CODE]).isEqualTo("INTEGRITY_FAILED")
        assertThat(failed.fields[DiagnosticField.RESULT_STATE]).isEqualTo("failed")
        assertThat(viewModel.state.value.integrityRunning).isFalse()
        assertThat(viewModel.state.value.integrityResult).isNull()
        assertThat(viewModel.state.value.integrityFailed).isTrue()

        // O botão volta a funcionar depois do erro.
        integrity.failure = null
        integrity.result = DatabaseIntegrity(state = IntegrityState.INTACT)
        viewModel.runIntegrityCheck()
        awaitState { it.integrityResult?.state == IntegrityState.INTACT }
        assertThat(integrity.calls).isEqualTo(2)
    }

    private suspend fun awaitState(predicate: (DiagnosticsScreenState) -> Boolean) {
        withTimeout(3_000) {
            while (!predicate(viewModel.state.value)) delay(10)
        }
    }

    private class FakeIntegrityRepository : DatabaseIntegrityRepository {
        var calls = 0
        var result: DatabaseIntegrity = DatabaseIntegrity(state = IntegrityState.INTACT)
        var failure: Throwable? = null
        var gate: CompletableDeferred<Unit>? = null

        override suspend fun check(): DatabaseIntegrity {
            calls++
            gate?.await()
            failure?.let { throw it }
            return result
        }
    }

    private class FakeDiagnosticsRepository : DiagnosticsRepository {
        var summary = DiagnosticsSummary()
        var integrityLast: IntegrityLastRun? = null

        override suspend fun summary(): DiagnosticsSummary = summary

        override suspend fun exportTo(output: OutputStream): ExportResult = ExportResult.Success(0, 0, 0)

        override suspend fun page(filter: DiagnosticsFilter, offset: Int, limit: Int): DiagnosticsPage =
            DiagnosticsPage(emptyList(), 0, false)

        override suspend fun detail(eventId: String): DiagnosticEventDetail? = null

        override suspend fun latestIntegrity(): IntegrityLastRun? = integrityLast

        override suspend fun latestBackup(): LastBackupState? = null

        override suspend fun latestRestore(): LastRestoreState? = null
    }
}
