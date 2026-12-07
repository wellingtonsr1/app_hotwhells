package br.com.diecastcollector.feature.transfer

import android.net.Uri
import androidx.room.Room
import androidx.work.Constraints
import androidx.work.Data
import androidx.work.WorkInfo
import br.com.diecastcollector.data.db.AppDatabase
import br.com.diecastcollector.data.db.AuditLogWriter
import br.com.diecastcollector.data.diagnostics.DiagnosticField
import br.com.diecastcollector.data.importexport.CsvImportService
import br.com.diecastcollector.data.importexport.ImportApplyResult
import br.com.diecastcollector.diagnostic.OperationKind
import br.com.diecastcollector.diagnostic.RecordingOperationTracker
import com.google.common.truth.Truth.assertThat
import java.io.File
import java.util.UUID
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
 * T045 — a importação inicia e encerra a correlação pelo caminho real do ViewModel.
 *
 * O `WorkManager` é substituído por [FakeWorkManager], que só devolve o estado do trabalho,
 * para que o teste meça a correlação (mesmo id do início ao fim, `ROW_COUNT` no sucesso e
 * `ERROR_CODE` na falha) sem depender de fila, banco de trabalho ou aparelho.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class ImportOperationCorrelationTest {

    private val application get() = RuntimeEnvironment.getApplication()

    private lateinit var database: AppDatabase
    private lateinit var workManager: FakeWorkManager
    private lateinit var tracker: RecordingOperationTracker
    private lateinit var viewModel: ImportViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        database = Room.inMemoryDatabaseBuilder(application, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        workManager = FakeWorkManager()
        tracker = RecordingOperationTracker()
        viewModel = ImportViewModel(
            context = application,
            importService = CsvImportService(database, AuditLogWriter(database.historyDao())),
            workManager = workManager,
            operations = tracker,
        )
    }

    @After
    fun tearDown() {
        database.close()
        Dispatchers.resetMain()
    }

    @Test
    fun importacaoComSucessoMantemCorrelacaoEAnotaRowCount() = runBlocking {
        escolherArquivo()
        viewModel.import()

        val started = tracker.records.single { it.outcome == RecordingOperationTracker.Outcome.STARTED }
        assertThat(started.kind).isEqualTo(OperationKind.IMPORT)
        assertThat(workManager.enqueued).hasSize(1)

        workManager.state.value = listOf(
            estado(
                id = workManager.enqueued.single().id,
                state = WorkInfo.State.SUCCEEDED,
                output = TransferOutput.imported(ImportApplyResult(7, 2, 0, 1, 1, 1, 1)),
            ),
        )
        await { viewModel.state.value.imported != null }

        val finished = tracker.records.single { it.outcome == RecordingOperationTracker.Outcome.FINISHED }
        assertThat(finished.kind).isEqualTo(OperationKind.IMPORT)
        assertThat(finished.correlationId).isEqualTo(started.correlationId)
        assertThat(finished.fields[DiagnosticField.ROW_COUNT]).isEqualTo("7")
        assertThat(viewModel.state.value.busy).isFalse()
        assertThat(viewModel.state.value.imported?.importedExemplars).isEqualTo(7)
    }

    @Test
    fun falhaDoWorkerEncerraCorrelacaoComCodigoDoArquivo() = runBlocking {
        escolherArquivo()
        viewModel.import()
        val started = tracker.records.first { it.outcome == RecordingOperationTracker.Outcome.STARTED }

        workManager.state.value = listOf(
            estado(
                id = workManager.enqueued.single().id,
                state = WorkInfo.State.FAILED,
                output = Data.Builder()
                    .putString(TransferOutput.DETAIL, "E012: limite excedido")
                    .build(),
            ),
        )
        await { viewModel.state.value.failure != null }

        val failed = tracker.records.single { it.outcome == RecordingOperationTracker.Outcome.FAILED }
        assertThat(failed.kind).isEqualTo(OperationKind.IMPORT)
        assertThat(failed.correlationId).isEqualTo(started.correlationId)
        assertThat(failed.fields[DiagnosticField.ERROR_CODE]).isEqualTo("E012")
        val failure = viewModel.state.value.failure.orEmpty()
        assertThat(failure.contains("E012")).isTrue()
        assertThat(failure.contains(application.cacheDir.path)).isFalse()
        assertThat(viewModel.state.value.busy).isFalse()
    }

    @Test
    fun trabalhoCanceladoEncerraCorrelacaoSemFicarPreso() = runBlocking {
        escolherArquivo()
        viewModel.import()
        val started = tracker.records.first { it.outcome == RecordingOperationTracker.Outcome.STARTED }

        workManager.state.value = listOf(
            estado(id = workManager.enqueued.single().id, state = WorkInfo.State.CANCELLED),
        )
        await { !viewModel.state.value.busy }

        val cancelled = tracker.records.single {
            it.outcome == RecordingOperationTracker.Outcome.CANCELLED
        }
        assertThat(cancelled.correlationId).isEqualTo(started.correlationId)
    }

    @Test
    fun toqueRepetidoNaoAbreSegundaCorrelacao() = runBlocking {
        escolherArquivo()
        viewModel.import()
        viewModel.import()

        assertThat(workManager.enqueued).hasSize(1)
        assertThat(tracker.records.count { it.outcome == RecordingOperationTracker.Outcome.STARTED })
            .isEqualTo(1)
    }

    @Test
    fun novaImportacaoUsaCorrelacaoDiferenteDaAnterior() = runBlocking {
        escolherArquivo()
        viewModel.import()
        workManager.state.value = listOf(
            estado(id = workManager.enqueued.single().id, state = WorkInfo.State.SUCCEEDED),
        )
        await { !viewModel.state.value.busy }

        viewModel.import()
        workManager.state.value = listOf(
            estado(id = workManager.enqueued.last().id, state = WorkInfo.State.SUCCEEDED),
        )
        await {
            tracker.records.count { it.outcome == RecordingOperationTracker.Outcome.FINISHED } == 2
        }

        val ids = tracker.records
            .filter { it.outcome == RecordingOperationTracker.Outcome.STARTED }
            .map { it.correlationId }
        assertThat(ids).hasSize(2)
        assertThat(ids.toSet()).hasSize(2)
    }

    /** A pré-visualização define a origem; o conteúdo em si não importa para a correlação. */
    private suspend fun escolherArquivo() {
        val file = File(application.cacheDir, "import-${System.nanoTime()}.csv").apply {
            writeText("fabricante,modelo\n")
        }
        viewModel.load(Uri.fromFile(file))
        await { !viewModel.state.value.busy && viewModel.state.value.preview != null }
    }

    private suspend fun await(condition: () -> Boolean) = withTimeout(5_000) {
        while (!condition()) delay(10)
    }

    private fun estado(
        id: UUID,
        state: WorkInfo.State,
        output: Data = Data.EMPTY,
    ): WorkInfo = WorkInfo(
        id,
        state,
        emptySet(),
        output,
        Data.EMPTY,
        0,
        0,
        Constraints.NONE,
        0,
        null,
        Long.MAX_VALUE,
        WorkInfo.STOP_REASON_NOT_STOPPED,
    )
}
