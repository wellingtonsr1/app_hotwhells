package br.com.diecastcollector.feature.transfer

import android.app.ForegroundServiceStartNotAllowedException
import android.content.Intent
import android.content.pm.ProviderInfo
import android.net.Uri
import androidx.work.ForegroundUpdater
import androidx.work.ListenableWorker.Result
import androidx.work.workDataOf
import br.com.diecastcollector.R
import br.com.diecastcollector.data.diagnostics.DiagnosticField
import br.com.diecastcollector.diagnostic.OperationKind
import br.com.diecastcollector.diagnostic.RecordingOperationTracker
import br.com.diecastcollector.domain.backup.BackupCheckStatus
import br.com.diecastcollector.domain.backup.BackupService
import br.com.diecastcollector.domain.backup.BackupSummary
import br.com.diecastcollector.domain.backup.BackupValidation
import br.com.diecastcollector.domain.backup.BackupValidationItem
import br.com.diecastcollector.domain.backup.RestoreMode
import br.com.diecastcollector.domain.backup.RestoreReport
import br.com.diecastcollector.domain.backup.ValidatedBackup
import br.com.diecastcollector.feature.settings.BackupReminderStore
import com.google.common.truth.Truth.assertThat
import com.google.common.util.concurrent.Futures
import java.io.File
import java.io.IOException
import java.io.OutputStream
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.async
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/**
 * A-07 — execução do backup automático agendado.
 *
 * Cobre desligado, pasta sem permissão, sucesso com registro, retenção que preserva
 * arquivo manual, falha de escrita com limpeza do parcial e cancelamento.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class ScheduledBackupWorkerTest {

    private val application get() = RuntimeEnvironment.getApplication()
    private val clock: Clock =
        Clock.fixed(Instant.parse("2026-12-22T03:04:05Z"), ZoneOffset.UTC)
    private val expectedName = "colecao-backup-auto-20261222-030405.zip"

    private lateinit var backupRoot: File
    private lateinit var treeUri: Uri
    private lateinit var tracker: RecordingOperationTracker
    private lateinit var backupService: StubBackupService

    @Before
    fun setUp() {
        backupRoot = File(application.cacheDir, "saf-${System.nanoTime()}").apply { mkdirs() }
        FakeDocumentsProvider.install(backupRoot)
        val info = ProviderInfo().apply {
            authority = FakeDocumentsProvider.AUTHORITY
            exported = true
            grantUriPermissions = true
            readPermission = "android.permission.MANAGE_DOCUMENTS"
            writePermission = "android.permission.MANAGE_DOCUMENTS"
            packageName = application.packageName
            name = FakeDocumentsProvider::class.java.name
        }
        Robolectric.buildContentProvider(FakeDocumentsProvider::class.java).create(info)
        treeUri = FakeDocumentsProvider.treeUri()
        application.contentResolver.takePersistableUriPermission(
            treeUri,
            Intent.FLAG_GRANT_WRITE_URI_PERMISSION,
        )
        tracker = RecordingOperationTracker()
        backupService = StubBackupService()
    }

    @After
    fun tearDown() {
        runCatching {
            application.contentResolver.releasePersistableUriPermission(
                treeUri,
                Intent.FLAG_GRANT_WRITE_URI_PERMISSION,
            )
        }
        backupRoot.deleteRecursively()
    }

    @Test
    fun desligadoTerminaSemCriarArquivoNemRegistrarExecucao() = runBlocking<Unit> {
        val store = newStore(enabled = false)

        val result = newWorker(store).doWork()

        assertThat(result).isInstanceOf(Result.Success::class.java)
        assertThat(FakeDocumentsProvider.names()).isEmpty()
        assertThat(store.config.value.lastRunAt).isNull()
        assertThat(tracker.records).isEmpty()
    }

    @Test
    fun pastaSemPermissaoFalhaERegistraMotivoVisivel() = runBlocking<Unit> {
        application.contentResolver.releasePersistableUriPermission(
            treeUri,
            Intent.FLAG_GRANT_WRITE_URI_PERMISSION,
        )
        val store = newStore()

        val result = newWorker(store).doWork()

        assertThat(result).isInstanceOf(Result.Failure::class.java)
        assertThat(FakeDocumentsProvider.names()).isEmpty()
        val config = store.config.value
        assertThat(config.lastRunSucceeded).isFalse()
        assertThat(config.lastRunDetail)
            .isEqualTo(application.getString(R.string.backup_scheduled_error_permission))
        assertThat(config.lastRunAt).isNotNull()
        val failed = tracker.records.single {
            it.outcome == RecordingOperationTracker.Outcome.FAILED
        }
        assertThat(failed.kind).isEqualTo(OperationKind.BACKUP)
        assertThat(failed.fields[DiagnosticField.RESULT_STATE]).isEqualTo("failure")
    }

    @Test
    fun sucessoGravaPacoteRegistraExecucaoERecentStore() = runBlocking<Unit> {
        val store = newStore()

        val result = newWorker(store).doWork()

        assertThat(result).isInstanceOf(Result.Success::class.java)
        val success = result as Result.Success
        assertThat(success.outputData.getString(TransferOutput.RESULT_STATE))
            .isEqualTo("validated")
        assertThat(success.outputData.getInt(TransferOutput.ROW_COUNT, -1)).isEqualTo(3)
        assertThat(FakeDocumentsProvider.names()).containsExactly(expectedName)
        assertThat(FakeDocumentsProvider.fileOf(expectedName)?.readText()).isEqualTo("PK")

        val config = store.config.value
        assertThat(config.lastRunSucceeded).isTrue()
        assertThat(config.lastRunDetail).isEqualTo(expectedName)
        assertThat(config.lastRunAt).isEqualTo(clock.instant())

        val backup = RecentOperationsStore(application).operations.value.lastBackup
        assertThat(backup).isNotNull()
        assertThat(backup!!.source).isEqualTo(BackupSource.AUTOMATIC)
        assertThat(backup.fileName).isEqualTo(expectedName)
        assertThat(backup.folderName).isEqualTo("Backups")
        assertThat(backup.counts).containsEntry("exemplar", 3)
        assertThat(backup.validation?.warningCount).isEqualTo(1)

        val finished = tracker.records.single {
            it.outcome == RecordingOperationTracker.Outcome.FINISHED
        }
        assertThat(finished.fields[DiagnosticField.RESULT_STATE]).isEqualTo("validated")
        assertThat(finished.fields[DiagnosticField.FILE_BYTES]).isEqualTo("2048")
        assertThat(finished.fields[DiagnosticField.ROW_COUNT]).isEqualTo("3")
    }

    @Test
    fun notificacaoPermitidaConcluiBackup() = runBlocking<Unit> {
        val calls = java.util.concurrent.atomic.AtomicInteger(0)
        val store = newStore()

        val result = newWorker(
            store,
            ForegroundUpdater { _, _, _ ->
                calls.incrementAndGet()
                Futures.immediateVoidFuture()
            },
        ).doWork()

        assertThat(result).isInstanceOf(Result.Success::class.java)
        assertThat(calls.get()).isEqualTo(1)
        assertThat(FakeDocumentsProvider.names()).containsExactly(expectedName)
        assertThat(store.config.value.lastRunSucceeded).isTrue()
    }

    @Test
    fun notificacaoBloqueadaPeloSistemaNaoImpedeBackup() = runBlocking<Unit> {
        val store = newStore()

        val result = newWorker(
            store,
            ForegroundUpdater { _, _, _ ->
                Futures.immediateFailedFuture<Void>(
                    ForegroundServiceStartNotAllowedException(
                        "startForegroundService() not allowed due to mAllowStartForeground false",
                    ),
                )
            },
        ).doWork()

        assertThat(result).isInstanceOf(Result.Success::class.java)
        assertThat(FakeDocumentsProvider.names()).containsExactly(expectedName)
        assertThat(FakeDocumentsProvider.fileOf(expectedName)?.readText()).isEqualTo("PK")
        assertThat(store.config.value.lastRunSucceeded).isTrue()
    }

    @Test
    fun retencaoApagaCopiasAutomaticasAntigasEPreservaArquivoManual() = runBlocking<Unit> {
        val oldest = "colecao-backup-auto-20260101-000000.zip"
        val middle = "colecao-backup-auto-20260201-000000.zip"
        val newest = "colecao-backup-auto-20260301-000000.zip"
        val manual = "colecao-backup-20260101-000000.zip"
        FakeDocumentsProvider.addFile(oldest, "old")
        FakeDocumentsProvider.addFile(middle, "middle")
        FakeDocumentsProvider.addFile(newest, "newer")
        FakeDocumentsProvider.addFile(manual, "manual")
        val store = newStore(keepCopies = 2)

        val result = newWorker(store).doWork()

        assertThat(result).isInstanceOf(Result.Success::class.java)
        assertThat(FakeDocumentsProvider.names()).containsAtLeast(expectedName, newest, manual)
        assertThat(FakeDocumentsProvider.names()).doesNotContain(oldest)
        assertThat(FakeDocumentsProvider.names()).doesNotContain(middle)
        assertThat(FakeDocumentsProvider.names()).hasSize(3)
        assertThat(FakeDocumentsProvider.fileOf(manual)?.readText()).isEqualTo("manual")
    }

    @Test
    fun falhaNaGravacaoRemoveDocumentoParcialERegistraFalha() = runBlocking<Unit> {
        backupService.onCreate = { throw IOException("disco cheio") }
        val store = newStore()

        val result = newWorker(store).doWork()

        assertThat(result).isInstanceOf(Result.Failure::class.java)
        assertThat(FakeDocumentsProvider.names()).isEmpty()
        val config = store.config.value
        assertThat(config.lastRunSucceeded).isFalse()
        assertThat(config.lastRunDetail).isEqualTo("disco cheio")
        assertThat(tracker.records.none {
            it.outcome == RecordingOperationTracker.Outcome.FINISHED
        }).isTrue()
    }

    @Test
    fun cancelamentoRegistraFalhaCanceladaERemoveDocumentoParcial() = runBlocking<Unit> {
        val entered = CompletableDeferred<Unit>()
        val hold = CompletableDeferred<Unit>()
        backupService.onCreate = {
            entered.complete(Unit)
            hold.await()
        }
        val store = newStore()
        val worker = newWorker(store)

        val job = async { worker.doWork() }
        entered.await()
        job.cancel()
        val thrown = runCatching { job.await() }.exceptionOrNull()

        assertThat(thrown).isInstanceOf(CancellationException::class.java)
        assertThat(FakeDocumentsProvider.names()).isEmpty()
        val config = store.config.value
        assertThat(config.lastRunSucceeded).isFalse()
        assertThat(config.lastRunDetail)
            .isEqualTo(application.getString(R.string.backup_scheduled_error_cancelled))
        val cancelled = tracker.records.single {
            it.outcome == RecordingOperationTracker.Outcome.CANCELLED
        }
        assertThat(cancelled.kind).isEqualTo(OperationKind.BACKUP)
        assertThat(cancelled.fields[DiagnosticField.RESULT_STATE]).isEqualTo("cancelled")
    }

    private fun newStore(
        enabled: Boolean = true,
        keepCopies: Int = 5,
    ): ScheduledBackupStore {
        val store = ScheduledBackupStore(application, clock)
        store.setFolder(treeUri.toString(), "Backups")
        store.setKeepCopies(keepCopies)
        if (enabled) store.setEnabled(true)
        return store
    }

    private fun newWorker(
        store: ScheduledBackupStore,
        foregroundUpdater: ForegroundUpdater? = null,
    ): ScheduledBackupWorker =
        ScheduledBackupWorker(
            context = application,
            params = if (foregroundUpdater == null) {
                TestWorkerParams.create(workDataOf(), 0)
            } else {
                TestWorkerParams.create(workDataOf(), 0, foregroundUpdater)
            },
            backupService = backupService,
            reminderStore = BackupReminderStore(application, clock),
            scheduledStore = store,
            recentStore = RecentOperationsStore(application),
            operations = tracker,
            clock = clock,
        )

    private class StubBackupService : BackupService {
        var onCreate: (suspend () -> Unit)? = null

        private val summary = BackupSummary(
            createdAt = Instant.parse("2026-12-22T03:04:05Z"),
            schemaVersion = 5,
            appVersion = "0.1.0-debug",
            device = "test",
            counts = mapOf("exemplar" to 3),
            imageCount = 1,
            totalBytes = 2048L,
            missingImages = 0,
            validation = BackupValidation(
                items = listOf(
                    BackupValidationItem("FORMAT", BackupCheckStatus.OK),
                    BackupValidationItem("PHOTOS", BackupCheckStatus.WARN),
                ),
                warningCount = 1,
            ),
        )

        override suspend fun create(
            output: OutputStream,
            appVersion: String,
            deviceName: String?,
        ): BackupSummary {
            onCreate?.invoke()
            output.write("PK".toByteArray())
            return summary
        }

        override suspend fun inspect(packageFile: File): ValidatedBackup =
            ValidatedBackup(packageFile, summary, emptyList())

        override suspend fun restore(packageFile: File, mode: RestoreMode): RestoreReport =
            error("restauração não usada no backup automático")
    }
}
