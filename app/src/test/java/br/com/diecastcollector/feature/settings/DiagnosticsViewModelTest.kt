package br.com.diecastcollector.feature.settings

import br.com.diecastcollector.data.diagnostics.DiagnosticCategory
import br.com.diecastcollector.data.diagnostics.DiagnosticEventDetail
import br.com.diecastcollector.data.diagnostics.DiagnosticEventSummary
import br.com.diecastcollector.data.diagnostics.DiagnosticField
import br.com.diecastcollector.data.diagnostics.DiagnosticLevel
import br.com.diecastcollector.data.diagnostics.DiagnosticOrigin
import br.com.diecastcollector.data.diagnostics.DiagnosticLevelFilter
import br.com.diecastcollector.data.diagnostics.DiagnosticsFilter
import br.com.diecastcollector.data.diagnostics.DiagnosticsPage
import br.com.diecastcollector.data.diagnostics.DiagnosticsPeriod
import br.com.diecastcollector.data.diagnostics.DiagnosticsRepository
import br.com.diecastcollector.data.diagnostics.DiagnosticsSummary
import br.com.diecastcollector.data.diagnostics.ExportFailure
import br.com.diecastcollector.data.diagnostics.ExportResult
import br.com.diecastcollector.data.diagnostics.IntegrityLastRun
import br.com.diecastcollector.data.diagnostics.LastBackupState
import br.com.diecastcollector.data.diagnostics.LastRestoreState
import br.com.diecastcollector.diagnostic.RecordingOperationTracker
import br.com.diecastcollector.domain.model.DatabaseIntegrity
import br.com.diecastcollector.domain.repository.DatabaseIntegrityRepository
import com.google.common.truth.Truth.assertThat
import java.io.ByteArrayOutputStream
import java.io.OutputStream
import java.time.Instant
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
 * Tela de diagnóstico (Spec 033, T006, FR-001–FR-005, FR-017, FR-021):
 * resumo, estado vazio, filtros e contagem, paginação, detalhe e exportação.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class DiagnosticsViewModelTest {

    private val repository = FakeDiagnosticsRepository()
    private lateinit var viewModel: DiagnosticsViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        viewModel = DiagnosticsViewModel(
            context = RuntimeEnvironment.getApplication(),
            repository = repository,
            integrityRepository = FakeIntegrityRepository(),
            operationTracker = RecordingOperationTracker(),
        )
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `abre com o resumo completo e a primeira pagina em ordem`() = runBlocking<Unit> {
        repository.summary = DiagnosticsSummary(
            eventCount = 3,
            oldestTimestamp = Instant.parse("2026-12-05T10:00:00Z"),
            newestTimestamp = Instant.parse("2026-12-06T10:00:00Z"),
            errorCount = 1,
            warningCount = 1,
            totalBytes = 2048,
        )
        repository.items = listOf(summary(0), summary(1), summary(2))

        viewModel.refreshSummary()
        viewModel.applyFilter(DiagnosticsFilter())
        awaitState { it.events.size == 3 }

        val state = viewModel.state.value
        assertThat(state.summary.eventCount).isEqualTo(3)
        assertThat(state.summary.errorCount).isEqualTo(1)
        assertThat(state.summary.warningCount).isEqualTo(1)
        assertThat(state.summary.newestTimestamp).isEqualTo(Instant.parse("2026-12-06T10:00:00Z"))
        assertThat(state.events.map { it.description }).containsExactly("evento-0", "evento-1", "evento-2")
            .inOrder()
        assertThat(state.totalFound).isEqualTo(3)
        assertThat(state.loading).isFalse()
    }

    @Test
    fun `sem eventos mostra estado vazio`() = runBlocking<Unit> {
        repository.items = emptyList()
        repository.summary = DiagnosticsSummary()

        viewModel.applyFilter(DiagnosticsFilter())
        awaitState { !it.loading }

        val state = viewModel.state.value
        assertThat(state.events).isEmpty()
        assertThat(state.totalFound).isEqualTo(0)
        assertThat(state.hasMore).isFalse()
        assertThat(state.summary.eventCount).isEqualTo(0)
    }

    @Test
    fun `aplicar filtro recomeca a paginacao e atualiza a contagem`() = runBlocking<Unit> {
        repository.items = (0 until 120).map { summary(it) }
        viewModel.applyFilter(DiagnosticsFilter())
        awaitState { it.events.size == 100 && it.hasMore }

        val filter = DiagnosticsFilter(
            level = DiagnosticLevelFilter.WARN,
            period = DiagnosticsPeriod.Last7Days,
            category = DiagnosticCategory.BACKUP,
        )
        repository.filtered = repository.items.take(2)
        viewModel.applyFilter(filter)
        awaitState { it.events.size == 2 && !it.loading }

        val state = viewModel.state.value
        assertThat(repository.lastFilter).isEqualTo(filter)
        assertThat(repository.lastOffset).isEqualTo(0)
        assertThat(state.events).hasSize(2)
        assertThat(state.totalFound).isEqualTo(2)
        assertThat(state.hasMore).isFalse()
    }

    @Test
    fun `mostrar mais acrescenta a pagina seguinte sem duplicar`() = runBlocking<Unit> {
        repository.items = (0 until 120).map { summary(it) }

        viewModel.applyFilter(DiagnosticsFilter())
        awaitState { it.events.size == 100 && it.hasMore }

        viewModel.loadMore()
        awaitState { it.events.size == 120 }

        val state = viewModel.state.value
        assertThat(state.events.map { it.eventId }.distinct()).hasSize(120)
        assertThat(state.totalFound).isEqualTo(120)
        assertThat(state.hasMore).isFalse()
        assertThat(state.loadingMore).isFalse()

        // Sem mais páginas, "Mostrar mais" não chama o repositório de novo.
        val callsBefore = repository.pageCalls
        viewModel.loadMore()
        delay(20)
        assertThat(repository.pageCalls).isEqualTo(callsBefore)
    }

    @Test
    fun `abrir e fechar o detalhe de um evento`() = runBlocking<Unit> {
        repository.detail = DiagnosticEventDetail(
            eventId = "e-1",
            timestamp = "2026-12-20T10:00:00Z",
            instant = Instant.parse("2026-12-20T10:00:00Z"),
            level = DiagnosticLevel.ERROR,
            category = DiagnosticCategory.BACKUP,
            origin = DiagnosticOrigin.BACKUP,
            eventCode = "BACKUP_FAILED",
            message = "Falha ao gravar",
            exceptionType = "java.io.IOException",
            fields = mapOf(DiagnosticField.OPERATION to "backup"),
        )

        viewModel.openDetail("e-1")
        awaitState { it.detail != null }
        assertThat(viewModel.state.value.detail?.eventId).isEqualTo("e-1")
        assertThat(viewModel.state.value.detail?.fields)
            .containsExactly(DiagnosticField.OPERATION, "backup")

        viewModel.closeDetail()
        assertThat(viewModel.state.value.detail).isNull()

        // Evento expirado: detalhe nulo, sem erro.
        repository.detail = null
        viewModel.openDetail("e-sumiu")
        awaitState { it.detail == null }
        assertThat(repository.lastDetailId).isEqualTo("e-sumiu")
    }

    @Test
    fun `exporta com sucesso, vazio e falha sem travar o estado`() = runBlocking<Unit> {
        repository.result = ExportResult.Success(eventCount = 4, skippedCount = 0, bytes = 4096)
        viewModel.exportDiagnosticsTo(ByteArrayOutputStream())
        awaitState { !it.exporting && it.exportResult is DiagnosticsExportUiResult.Success }
        val success = viewModel.state.value.exportResult as DiagnosticsExportUiResult.Success
        assertThat(success.eventCount).isEqualTo(4)
        assertThat(success.bytes).isEqualTo(4096)

        repository.result = ExportResult.Empty
        viewModel.exportDiagnosticsTo(ByteArrayOutputStream())
        awaitState { !it.exporting && it.exportResult is DiagnosticsExportUiResult.Empty }

        repository.result = ExportResult.Failure(ExportFailure.WRITE_FAILED)
        viewModel.exportDiagnosticsTo(ByteArrayOutputStream())
        awaitState { !it.exporting && it.exportResult is DiagnosticsExportUiResult.Failure }
        val failure = viewModel.state.value.exportResult as DiagnosticsExportUiResult.Failure
        assertThat(failure.reason).isEqualTo(ExportFailure.WRITE_FAILED)
        assertThat(viewModel.state.value.exporting).isFalse()
    }

    private fun summary(index: Int): DiagnosticEventSummary = DiagnosticEventSummary(
        eventId = "e-$index",
        timestamp = Instant.parse("2026-12-20T10:00:00Z").minusSeconds(index.toLong()).toString(),
        instant = Instant.parse("2026-12-20T10:00:00Z").minusSeconds(index.toLong()),
        level = DiagnosticLevel.INFO,
        category = DiagnosticCategory.APP,
        origin = DiagnosticOrigin.APP,
        eventCode = "OPERATION_STARTED",
        description = "evento-$index",
    )

    private suspend fun awaitState(predicate: (DiagnosticsScreenState) -> Boolean) {
        withTimeout(3_000) {
            while (!predicate(viewModel.state.value)) delay(10)
        }
    }

    private class FakeIntegrityRepository : DatabaseIntegrityRepository {
        override suspend fun check(): DatabaseIntegrity = DatabaseIntegrity(state = br.com.diecastcollector.domain.model.IntegrityState.INTACT)
    }

    private class FakeDiagnosticsRepository : DiagnosticsRepository {
        var summary = DiagnosticsSummary()
        var items: List<DiagnosticEventSummary> = emptyList()
        var filtered: List<DiagnosticEventSummary>? = null
        var detail: DiagnosticEventDetail? = null
        var result: ExportResult = ExportResult.Success(0, 0, 0)
        var lastFilter: DiagnosticsFilter? = null
        var lastOffset: Int = 0
        var pageCalls: Int = 0
        var lastDetailId: String? = null

        override suspend fun summary(): DiagnosticsSummary = summary

        override suspend fun exportTo(output: OutputStream): ExportResult = result

        override suspend fun page(filter: DiagnosticsFilter, offset: Int, limit: Int): DiagnosticsPage {
            pageCalls++
            lastFilter = filter
            lastOffset = offset
            val source = filtered ?: items
            val slice = source.drop(offset).take(limit)
            return DiagnosticsPage(
                items = slice,
                totalFound = source.size,
                hasMore = offset + slice.size < source.size,
            )
        }

        override suspend fun detail(eventId: String): DiagnosticEventDetail? {
            lastDetailId = eventId
            return detail?.takeIf { it.eventId == eventId }
        }

        override suspend fun latestIntegrity(): IntegrityLastRun? = null

        override suspend fun latestBackup(): LastBackupState? = null

        override suspend fun latestRestore(): LastRestoreState? = null
    }
}
