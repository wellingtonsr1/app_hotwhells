package br.com.diecastcollector.feature.transfer

import android.net.Uri
import androidx.room.Room
import androidx.work.ListenableWorker.Result
import androidx.work.workDataOf
import br.com.diecastcollector.data.db.AppDatabase
import br.com.diecastcollector.data.db.AuditLogWriter
import br.com.diecastcollector.data.diagnostics.DiagnosticField
import br.com.diecastcollector.data.importexport.CsvImportService
import br.com.diecastcollector.diagnostic.OperationKind
import br.com.diecastcollector.diagnostic.RecordingOperationTracker
import br.com.diecastcollector.domain.backup.BackupException
import br.com.diecastcollector.domain.backup.BackupFailure
import br.com.diecastcollector.domain.backup.BackupService
import br.com.diecastcollector.domain.backup.BackupSummary
import br.com.diecastcollector.domain.backup.RestoreMode
import br.com.diecastcollector.domain.backup.RestoreReport
import br.com.diecastcollector.domain.backup.ValidatedBackup
import br.com.diecastcollector.feature.settings.BackupReminderStore
import com.google.common.truth.Truth.assertThat
import java.io.File
import java.io.OutputStream
import java.time.Clock
import java.time.Instant
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.async
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/**
 * T045 — correlação do [TransferWorker], incluindo cancelamento interno (`catch CancellationException`),
 * conclusão com `FILE_BYTES` e falha com `ERROR_CODE`.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class TransferWorkerCorrelationTest {

    private val application get() = RuntimeEnvironment.getApplication()
    private lateinit var database: AppDatabase
    private lateinit var tracker: RecordingOperationTracker
    private lateinit var backupService: StubBackupService
    private lateinit var tempFiles: MutableList<File>

    @Before
    fun setUp() {
        database = Room.inMemoryDatabaseBuilder(application, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        tracker = RecordingOperationTracker()
        backupService = StubBackupService()
        tempFiles = mutableListOf()
    }

    @After
    fun tearDown() {
        database.close()
        tempFiles.forEach { it.delete() }
    }

    @Test
    fun cancelamentoDoWorkerEncerraOperacaoComoCanceladaERepassaCancellationException() = runBlocking {
        val target = tempFile("cancel-backup-", ".zip")
        val entered = CompletableDeferred<Unit>()
        val hold = CompletableDeferred<Unit>()
        backupService.onCreate = {
            entered.complete(Unit)
            hold.await()
        }
        val worker = newWorker(
            action = TransferOutput.ACTION_BACKUP,
            uri = Uri.fromFile(target),
        )

        val job = async { worker.doWork() }
        entered.await()
        job.cancel()

        val thrown = runCatching { job.await() }.exceptionOrNull()
        assertThat(thrown).isInstanceOf(CancellationException::class.java)

        val started = tracker.records.single { it.outcome == RecordingOperationTracker.Outcome.STARTED }
        val cancelled = tracker.records.single { it.outcome == RecordingOperationTracker.Outcome.CANCELLED }
        assertThat(started.kind).isEqualTo(OperationKind.BACKUP)
        assertThat(cancelled.kind).isEqualTo(OperationKind.BACKUP)
        assertThat(cancelled.correlationId).isEqualTo(started.correlationId)
        assertThat(tracker.records.none { it.outcome == RecordingOperationTracker.Outcome.FINISHED }).isTrue()
        assertThat(tracker.records.none { it.outcome == RecordingOperationTracker.Outcome.FAILED }).isTrue()
    }

    @Test
    fun backupComSucessoFechaCorrelacaoComFileBytesEAttempt() = runBlocking {
        val target = tempFile("ok-backup-", ".zip")
        val worker = newWorker(
            action = TransferOutput.ACTION_BACKUP,
            uri = Uri.fromFile(target),
            runAttemptCount = 1,
        )

        val result = worker.doWork()

        assertThat(result).isInstanceOf(Result.Success::class.java)
        val started = tracker.records.single { it.outcome == RecordingOperationTracker.Outcome.STARTED }
        val finished = tracker.records.single { it.outcome == RecordingOperationTracker.Outcome.FINISHED }
        assertThat(started.kind).isEqualTo(OperationKind.BACKUP)
        assertThat(started.fields[DiagnosticField.ATTEMPT]).isEqualTo("2")
        assertThat(finished.correlationId).isEqualTo(started.correlationId)
        assertThat(finished.fields[DiagnosticField.FILE_BYTES]).isEqualTo("2048")
    }

    @Test
    fun falhaDoBackupRegistraCodigoSemDeixarCorrelacaoAberta() = runBlocking {
        val target = tempFile("fail-backup-", ".zip")
        backupService.onCreate = {
            throw BackupException(BackupFailure.WRITE_FAILED, "disco cheio")
        }
        val worker = newWorker(
            action = TransferOutput.ACTION_BACKUP,
            uri = Uri.fromFile(target),
        )

        val result = worker.doWork()

        assertThat(result).isInstanceOf(Result.Failure::class.java)
        val started = tracker.records.single { it.outcome == RecordingOperationTracker.Outcome.STARTED }
        val failed = tracker.records.single { it.outcome == RecordingOperationTracker.Outcome.FAILED }
        assertThat(failed.kind).isEqualTo(OperationKind.BACKUP)
        assertThat(failed.correlationId).isEqualTo(started.correlationId)
        assertThat(failed.fields[DiagnosticField.ERROR_CODE]).isEqualTo("WRITE_FAILED")
    }

    @Test
    fun inspecaoERestauracaoMantemCorrelacoesProprias() = runBlocking {
        val source = tempFile("inspect-", ".zip").apply { writeText("zip") }
        val validatedFile = File(application.cacheDir, "validated-${System.nanoTime()}.zip")
            .apply { writeText("zip") }
        tempFiles += validatedFile
        backupService.validated = ValidatedBackup(
            file = validatedFile,
            summary = backupService.defaultSummary,
            files = emptyList(),
        )

        // URI de conteúdo com fluxo registrado, não `Uri.fromFile`: no Windows o caminho do
        // `file://` sai como «/C:/…» e o `ContentResolver` não abre o arquivo (FileNotFoundException).
        // O caminho do produto (`openInputStream`) é o mesmo; só a origem do fluxo muda.
        val sourceUri = Uri.parse("content://br.com.diecastcollector.test/inspect.zip")
        Shadows.shadowOf(application.contentResolver)
            .registerInputStream(sourceUri, source.inputStream())
        val inspectResult = newWorker(
            action = TransferOutput.ACTION_INSPECT,
            uri = sourceUri,
        ).doWork()
        assertThat(inspectResult).isInstanceOf(Result.Success::class.java)

        val restoreResult = TransferWorker(
            context = application,
            params = TestWorkerParams.create(
                workDataOf(
                    TransferOutput.ACTION to TransferOutput.ACTION_RESTORE,
                    TransferOutput.FILE to validatedFile.absolutePath,
                    TransferOutput.MODE to RestoreMode.REPLACE.name,
                ),
                0,
            ),
            backupService = backupService,
            importService = CsvImportService(database, AuditLogWriter(database.historyDao())),
            reminderStore = BackupReminderStore(application, Clock.systemUTC()),
            operations = tracker,
        ).doWork()
        assertThat(restoreResult).isInstanceOf(Result.Success::class.java)

        val inspectIds = tracker.records.filter { it.kind == OperationKind.INSPECT }
        val restoreIds = tracker.records.filter { it.kind == OperationKind.RESTORE }
        assertThat(inspectIds.map { it.outcome }).containsExactly(
            RecordingOperationTracker.Outcome.STARTED,
            RecordingOperationTracker.Outcome.FINISHED,
        )
        assertThat(restoreIds.map { it.outcome }).containsExactly(
            RecordingOperationTracker.Outcome.STARTED,
            RecordingOperationTracker.Outcome.FINISHED,
        )
        assertThat(inspectIds.map { it.correlationId }.distinct()).hasSize(1)
        assertThat(restoreIds.map { it.correlationId }.distinct()).hasSize(1)
        assertThat(inspectIds.first().correlationId).isNotEqualTo(restoreIds.first().correlationId)
    }

    private fun newWorker(
        action: String,
        uri: Uri,
        runAttemptCount: Int = 0,
    ): TransferWorker = TransferWorker(
        context = application,
        params = TestWorkerParams.create(
            workDataOf(
                TransferOutput.ACTION to action,
                TransferOutput.URI to uri.toString(),
            ),
            runAttemptCount,
        ),
        backupService = backupService,
        importService = CsvImportService(database, AuditLogWriter(database.historyDao())),
        reminderStore = BackupReminderStore(application, Clock.systemUTC()),
        operations = tracker,
    )

    private fun tempFile(prefix: String, suffix: String): File =
        File.createTempFile(prefix, suffix, application.cacheDir).also { tempFiles += it }

    private class StubBackupService : BackupService {
        val defaultSummary = BackupSummary(
            createdAt = Instant.parse("2026-12-06T12:00:00Z"),
            schemaVersion = 4,
            appVersion = "0.1.0",
            device = "test",
            counts = mapOf("exemplar" to 3),
            imageCount = 1,
            totalBytes = 2048L,
        )
        var onCreate: (suspend () -> Unit)? = null
        var validated: ValidatedBackup? = null

        override suspend fun create(
            output: OutputStream,
            appVersion: String,
            deviceName: String?,
        ): BackupSummary {
            onCreate?.invoke()
            output.write("PK".toByteArray())
            return defaultSummary
        }

        override suspend fun inspect(packageFile: File): ValidatedBackup =
            validated ?: ValidatedBackup(packageFile, defaultSummary, emptyList())

        override suspend fun restore(packageFile: File, mode: RestoreMode): RestoreReport =
            RestoreReport(
                mode = mode,
                restoredAt = java.time.Instant.now(),
                backupSchemaVersion = defaultSummary.schemaVersion,
                appSchemaVersion = defaultSummary.schemaVersion,
                beforeCounts = emptyMap(),
                afterCounts = defaultSummary.counts,
                restoredPhotos = defaultSummary.imageCount,
                warningCount = defaultSummary.missingImages,
                resultState = "OK",
                preserved = true,
            )
    }
}
