package br.com.diecastcollector.feature.settings

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import br.com.diecastcollector.appearance.AppearancePreferences
import br.com.diecastcollector.data.diagnostics.DiagnosticEventDetail
import br.com.diecastcollector.data.diagnostics.DiagnosticsFilter
import br.com.diecastcollector.data.diagnostics.DiagnosticsPage
import br.com.diecastcollector.data.diagnostics.DiagnosticsRepository
import br.com.diecastcollector.data.diagnostics.DiagnosticsSummary
import br.com.diecastcollector.data.diagnostics.IntegrityLastRun
import br.com.diecastcollector.data.diagnostics.LastBackupState
import br.com.diecastcollector.data.diagnostics.LastRestoreState
import br.com.diecastcollector.data.diagnostics.ExportFailure
import br.com.diecastcollector.data.diagnostics.ExportResult
import com.google.common.truth.Truth.assertThat
import java.io.ByteArrayOutputStream
import java.io.OutputStream
import java.time.Clock
import java.time.Instant
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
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

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class SettingsDiagnosticsViewModelTest {

    private val repository = FakeDiagnosticsRepository()
    private val photoIntegrity = FakePhotoIntegrityRepository()
    private lateinit var viewModel: SettingsViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        val context = RuntimeEnvironment.getApplication()
        viewModel = SettingsViewModel(
            reminderStore = BackupReminderStore(context, Clock.systemUTC()),
            appearancePreferences = AppearancePreferences(FakeDataStore()),
            context = context,
            diagnosticsRepository = repository,
            photoIntegrityRepository = photoIntegrity,
        )
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun expoeAuditoriaDeFotosAusentes() = runBlocking {
        photoIntegrity.integrity = br.com.diecastcollector.domain.model.PhotoIntegrity(
            photos = 4,
            missing = 2,
            orphans = 1,
        )

        viewModel.refreshPhotoIntegrity()
        val audit = viewModel.photoIntegrity.first { it.missing == 2 }

        assertThat(audit.photos).isEqualTo(4)
        assertThat(audit.orphans).isEqualTo(1)
        assertThat(audit.isComplete).isFalse()
    }

    @Test
    fun carregaResumoAoAbrir() = runBlocking {
        awaitState { it.summary.eventCount == 3 }
        assertThat(viewModel.diagnostics.value.summary.totalBytes).isEqualTo(512)
    }

    @Test
    fun exportaComSucessoEMostraEventosEBytes() = runBlocking {
        repository.result = ExportResult.Success(eventCount = 2, skippedCount = 0, bytes = 2048)

        viewModel.exportDiagnosticsTo(ByteArrayOutputStream())
        awaitState { !it.exporting && it.result is DiagnosticsExportUiResult.Success }

        val result = viewModel.diagnostics.value.result as DiagnosticsExportUiResult.Success
        assertThat(result.eventCount).isEqualTo(2)
        assertThat(result.bytes).isEqualTo(2048)
    }

    @Test
    fun exportacaoVaziaTemEstadoProprio() = runBlocking {
        repository.result = ExportResult.Empty

        viewModel.exportDiagnosticsTo(ByteArrayOutputStream())
        awaitState { !it.exporting && it.result is DiagnosticsExportUiResult.Empty }

        assertThat(viewModel.diagnostics.value.result).isEqualTo(DiagnosticsExportUiResult.Empty)
    }

    @Test
    fun falhaDeEscritaNaoDeixaEstadoPreso() = runBlocking {
        repository.result = ExportResult.Failure(ExportFailure.WRITE_FAILED)

        viewModel.exportDiagnosticsTo(ByteArrayOutputStream())
        awaitState { !it.exporting && it.result is DiagnosticsExportUiResult.Failure }

        val result = viewModel.diagnostics.value.result as DiagnosticsExportUiResult.Failure
        assertThat(result.reason).isEqualTo(ExportFailure.WRITE_FAILED)
    }

    @Test
    fun falhaComDocumentoRemovidoMantemMensagemDeEscrita() = runBlocking {
        repository.result = ExportResult.Failure(ExportFailure.WRITE_FAILED)

        viewModel.exportDiagnosticsTo(ByteArrayOutputStream(), deleteTarget = { true })
        awaitState { !it.exporting && it.result is DiagnosticsExportUiResult.Failure }

        val result = viewModel.diagnostics.value.result as DiagnosticsExportUiResult.Failure
        assertThat(result.reason).isEqualTo(ExportFailure.WRITE_FAILED)
        assertThat(result.leftoverPossible).isFalse()
    }

    @Test
    fun falhaSemRemoverDocumentoAlertaQueOArquivoPodeEstarVazio() = runBlocking {
        repository.result = ExportResult.Failure(ExportFailure.WRITE_FAILED)

        viewModel.exportDiagnosticsTo(
            ByteArrayOutputStream(),
            deleteTarget = { error("provedor não permite remover") },
        )
        awaitState { !it.exporting && it.result is DiagnosticsExportUiResult.Failure }

        val result = viewModel.diagnostics.value.result as DiagnosticsExportUiResult.Failure
        assertThat(result.reason).isEqualTo(ExportFailure.WRITE_FAILED)
        assertThat(result.leftoverPossible).isTrue()
        assertThat(viewModel.diagnostics.value.exporting).isFalse()
    }

    @Test
    fun falhaQuandoDeleteDocumentRetornaFalsoTambemAlertaArquivoVazio() = runBlocking {
        repository.result = ExportResult.Failure(ExportFailure.WRITE_FAILED)

        viewModel.exportDiagnosticsTo(
            ByteArrayOutputStream(),
            deleteTarget = { false },
        )
        awaitState { !it.exporting && it.result is DiagnosticsExportUiResult.Failure }

        val result = viewModel.diagnostics.value.result as DiagnosticsExportUiResult.Failure
        assertThat(result.reason).isEqualTo(ExportFailure.WRITE_FAILED)
        assertThat(result.leftoverPossible).isTrue()
        assertThat(viewModel.diagnostics.value.exporting).isFalse()
    }

    @Test
    fun exportacaoDuplicadaEhBloqueadaEnquantoExporta() = runBlocking {
        repository.suspendExport = true
        viewModel.exportDiagnosticsTo(ByteArrayOutputStream())
        awaitState { it.exporting }

        viewModel.exportDiagnosticsTo(ByteArrayOutputStream())
        repository.releaseExport()

        awaitState { !it.exporting }
        assertThat(repository.exportCalls).isEqualTo(1)
    }

    private suspend fun awaitState(predicate: (DiagnosticsUiState) -> Boolean) {
        withTimeout(3_000) {
            while (!predicate(viewModel.diagnostics.value)) delay(10)
        }
    }

    private class FakePhotoIntegrityRepository : br.com.diecastcollector.domain.repository.PhotoIntegrityRepository {
    var integrity = br.com.diecastcollector.domain.model.PhotoIntegrity()
    override suspend fun audit() = integrity
}

private class FakeDiagnosticsRepository : DiagnosticsRepository {
        var summary = DiagnosticsSummary(
            eventCount = 3,
            oldestTimestamp = Instant.parse("2026-12-05T10:00:00Z"),
            totalBytes = 512,
        )
        var result: ExportResult = ExportResult.Success(0, 0, 0)
        var suspendExport = false
        var exportCalls = 0
        private val gate = kotlinx.coroutines.CompletableDeferred<Unit>()

        override suspend fun summary(): DiagnosticsSummary = summary

        override suspend fun page(filter: DiagnosticsFilter, offset: Int, limit: Int): DiagnosticsPage =
            DiagnosticsPage(emptyList(), 0, false)

        override suspend fun detail(eventId: String): DiagnosticEventDetail? = null

        override suspend fun latestIntegrity(): IntegrityLastRun? = null

        override suspend fun latestBackup(): LastBackupState? = null

        override suspend fun latestRestore(): LastRestoreState? = null

        override suspend fun exportTo(output: OutputStream): ExportResult {
            exportCalls++
            if (suspendExport) gate.await()
            return result
        }

        fun releaseExport() {
            gate.complete(Unit)
        }
    }

    private class FakeDataStore : DataStore<Preferences> {
        private val state = MutableStateFlow<Preferences>(emptyPreferences())
        override val data: Flow<Preferences> = state

        override suspend fun updateData(
            transform: suspend (t: Preferences) -> Preferences,
        ): Preferences {
            val next = transform(state.value)
            state.value = next
            return next
        }
    }
}
