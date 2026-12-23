package br.com.diecastcollector.feature.transfer

import android.app.ForegroundServiceStartNotAllowedException
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.ContentResolver
import android.content.Context
import android.content.pm.ServiceInfo
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.DocumentsContract
import androidx.core.app.NotificationCompat
import androidx.core.net.toUri
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.Data
import androidx.work.ForegroundInfo
import androidx.work.ListenableWorker.Result
import androidx.work.WorkerParameters
import br.com.diecastcollector.R
import br.com.diecastcollector.data.diagnostics.DiagnosticField
import br.com.diecastcollector.diagnostic.OperationKind
import br.com.diecastcollector.diagnostic.OperationTracker
import br.com.diecastcollector.domain.backup.BackupException
import br.com.diecastcollector.domain.backup.BackupService
import br.com.diecastcollector.feature.settings.BackupReminderStore
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import java.io.IOException
import java.time.Clock
import java.time.LocalDateTime
import kotlinx.coroutines.CancellationException

/**
 * Backup automático agendado (WorkManager, periódico).
 *
 * Grava o mesmo pacote completo do backup manual direto na pasta autorizada pelo usuário,
 * em streaming, e mantém as últimas N cópias automáticas. Se a permissão da pasta sumir ou
 * a gravação falhar, registra o motivo no [ScheduledBackupStore] para a tela mostrar.
 */
@HiltWorker
public class ScheduledBackupWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val backupService: BackupService,
    private val reminderStore: BackupReminderStore,
    private val scheduledStore: ScheduledBackupStore,
    private val recentStore: RecentOperationsStore,
    private val operations: OperationTracker,
    private val clock: Clock,
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val config = scheduledStore.config.value
        if (!config.active) return Result.success()
        val treeUri = config.folderUri?.toUri() ?: return Result.success()
        val operation = operations.start(
            kind = OperationKind.BACKUP,
            screen = "transfer",
            fields = mapOf(DiagnosticField.ATTEMPT to (runAttemptCount + 1).toString()),
        )
        return try {
            showProgress()
            val resolver = applicationContext.contentResolver
            if (resolver.persistedUriPermissions.none { it.uri == treeUri && it.isWritePermission }) {
                throw IOException(applicationContext.getString(R.string.backup_scheduled_error_permission))
            }
            val parentId = DocumentsContract.getTreeDocumentId(treeUri)
            val displayName = ScheduledBackupFiles.name(LocalDateTime.now(clock))
            val documentUri = DocumentsContract.createDocument(
                resolver,
                DocumentsContract.buildDocumentUriUsingTree(treeUri, parentId),
                ZIP_MIME,
                displayName,
            ) ?: throw IOException(applicationContext.getString(R.string.backup_scheduled_error_create))

            val summary = try {
                resolver.openOutputStream(documentUri)?.use { output ->
                    backupService.create(output, appVersion(applicationContext), deviceName())
                } ?: throw IOException(applicationContext.getString(R.string.backup_scheduled_error_write))
            } catch (failure: Throwable) {
                // Nada de arquivo pela metade na pasta do usuário.
                runCatching { DocumentsContract.deleteDocument(resolver, documentUri) }
                throw failure
            }

            reminderStore.markBackup()
            runCatching {
                pruneOldCopies(
                    resolver = resolver,
                    treeUri = treeUri,
                    parentId = parentId,
                    keepCopies = config.keepCopies,
                    keepDocumentId = DocumentsContract.getDocumentId(documentUri),
                )
            }
            scheduledStore.recordRun(succeeded = true, detail = displayName)
            recentStore.recordBackup(
                summary = summary,
                source = BackupSource.AUTOMATIC,
                fileName = displayName,
                folderName = config.folderName,
            )
            operation.finish(
                fields = mapOf(
                    DiagnosticField.RESULT_STATE to
                        if (summary.validation?.validated == true) "validated" else "invalid",
                    DiagnosticField.FILE_BYTES to summary.totalBytes.toString(),
                    DiagnosticField.ROW_COUNT to (summary.counts["exemplar"] ?: 0).toString(),
                    DiagnosticField.SCHEMA_VERSION to summary.schemaVersion.toString(),
                    DiagnosticField.MISSING_COUNT to summary.missingImages.toString(),
                ),
            )
            Result.success(
                Data.Builder()
                    .putAll(TransferOutput.summary(summary))
                    .putInt(TransferOutput.ROW_COUNT, summary.counts["exemplar"] ?: 0)
                    .putString(
                        TransferOutput.RESULT_STATE,
                        if (summary.validation?.validated == true) "validated" else "invalid",
                    )
                    .build(),
            )
        } catch (cancelled: CancellationException) {
            operation.cancel(fields = mapOf(DiagnosticField.RESULT_STATE to "cancelled"))
            scheduledStore.recordRun(
                succeeded = false,
                detail = applicationContext.getString(R.string.backup_scheduled_error_cancelled),
            )
            throw cancelled
        } catch (error: Throwable) {
            val detail = error.message
                ?: applicationContext.getString(R.string.backup_scheduled_error_write)
            scheduledStore.recordRun(succeeded = false, detail = detail)
            operation.fail(
                cause = error,
                errorCode = (error as? BackupException)?.failure?.name,
                fields = mapOf(DiagnosticField.RESULT_STATE to "failure"),
            )
            Result.failure(TransferOutput.failure(error))
        } finally {
            operation.close()
        }
    }

    /** Apaga só cópias automáticas antigas; arquivos manuais e de outros apps ficam intactos. */
    private fun pruneOldCopies(
        resolver: ContentResolver,
        treeUri: Uri,
        parentId: String,
        keepCopies: Int,
        keepDocumentId: String,
    ) {
        val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, parentId)
        val previous = mutableListOf<Pair<String, String>>()
        // Consulta com Bundle (API 26+): é o formato aceito por DocumentsProvider.
        resolver.query(
            childrenUri,
            arrayOf(
                DocumentsContract.Document.COLUMN_DOCUMENT_ID,
                DocumentsContract.Document.COLUMN_DISPLAY_NAME,
            ),
            Bundle(),
            null,
        )?.use { cursor ->
            while (cursor.moveToNext()) {
                val id = cursor.getString(0)
                val name = cursor.getString(1) ?: continue
                if (id != keepDocumentId && ScheduledBackupFiles.isAutomaticBackup(name)) {
                    previous += name to id
                }
            }
        }
        ScheduledBackupFiles.excess(previous.map { it.first }, keepCopies).forEach { name ->
            val id = previous.firstOrNull { it.first == name }?.second ?: return@forEach
            runCatching {
                DocumentsContract.deleteDocument(
                    resolver,
                    DocumentsContract.buildDocumentUriUsingTree(treeUri, id),
                )
            }
        }
    }

    private suspend fun showProgress() {
        val manager = applicationContext.getSystemService(NotificationManager::class.java)
        if (manager.getNotificationChannel(CHANNEL_ID) == null) {
            manager.createNotificationChannel(
                NotificationChannel(
                    CHANNEL_ID,
                    applicationContext.getString(R.string.transfer_notification_channel),
                    NotificationManager.IMPORTANCE_LOW,
                ),
            )
        }
        val launch = applicationContext.packageManager
            .getLaunchIntentForPackage(applicationContext.packageName)
        val pending = launch?.let {
            PendingIntent.getActivity(
                applicationContext,
                0,
                it,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
        }
        val notification = NotificationCompat.Builder(applicationContext, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_transfer)
            .setContentTitle(applicationContext.getString(R.string.backup_scheduled_notification_title))
            .setContentText(applicationContext.getString(R.string.transfer_notification_running))
            .setOngoing(true)
            .setProgress(0, 0, true)
            .setCategory(NotificationCompat.CATEGORY_PROGRESS)
            .apply { pending?.let(::setContentIntent) }
            .build()
        val foregroundInfo = ForegroundInfo(
            NOTIFICATION_ID,
            notification,
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
            } else {
                0
            },
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            try {
                setForeground(foregroundInfo)
            } catch (_: ForegroundServiceStartNotAllowedException) {
                // Android 12+ bloqueia o serviço em primeiro plano quando o backup
                // automático parte do segundo plano. Segue como trabalho comum,
                // sem notificação de progresso.
            }
        } else {
            setForeground(foregroundInfo)
        }
    }

    private companion object {
        const val CHANNEL_ID = "transfer"
        const val NOTIFICATION_ID = 0x5453
        const val ZIP_MIME = "application/zip"
    }
}
