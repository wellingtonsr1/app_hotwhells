package br.com.diecastcollector.feature.transfer

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.pm.ServiceInfo
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.OpenableColumns
import androidx.core.app.NotificationCompat
import androidx.core.net.toUri
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.Data
import androidx.work.ForegroundInfo
import androidx.work.ListenableWorker.Result
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import br.com.diecastcollector.R
import br.com.diecastcollector.data.diagnostics.DiagnosticField
import br.com.diecastcollector.data.importexport.CsvImportService
import br.com.diecastcollector.diagnostic.OperationKind
import br.com.diecastcollector.diagnostic.OperationTracker
import br.com.diecastcollector.domain.backup.BackupService
import br.com.diecastcollector.domain.backup.RestoreMode
import br.com.diecastcollector.domain.backup.RestoreReport
import br.com.diecastcollector.feature.settings.BackupReminderStore
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import java.io.File
import kotlinx.coroutines.CancellationException

/**
 * Operações longas de transferência (T134, FR-150).
 *
 * Backup, validação de pacote, restauração e importação rodam fora do ViewModel: continuam
 * se a tela fechar ou o processo for recriado, e o resultado fica no WorkManager até a tela
 * voltar a observar o trabalho. Cada ação usa um nome único, então tocar duas vezes não
 * duplica a operação.
 *
 * A restauração continua fechando o banco: quem recebe o sucesso precisa reabrir o app.
 */
@HiltWorker
public class TransferWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val backupService: BackupService,
    private val importService: CsvImportService,
    private val reminderStore: BackupReminderStore,
    private val recentStore: RecentOperationsStore,
    private val operations: OperationTracker,
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val action = inputData.getString(TransferOutput.ACTION)
            ?: return fail(IllegalStateException("Ação de transferência ausente."))
        val title = when (action) {
            TransferOutput.ACTION_BACKUP -> R.string.transfer_notification_backup
            TransferOutput.ACTION_INSPECT -> R.string.transfer_notification_inspect
            TransferOutput.ACTION_RESTORE -> R.string.transfer_notification_restore
            TransferOutput.ACTION_IMPORT -> R.string.transfer_notification_import
            else -> return fail(IllegalStateException("Ação de transferência desconhecida."))
        }
        val kind = when (action) {
            TransferOutput.ACTION_BACKUP -> OperationKind.BACKUP
            TransferOutput.ACTION_INSPECT -> OperationKind.INSPECT
            TransferOutput.ACTION_RESTORE -> OperationKind.RESTORE
            else -> null
        }
        val operation = kind?.let {
            operations.start(
                kind = it,
                screen = "transfer",
                fields = mapOf(
                    DiagnosticField.ATTEMPT to (runAttemptCount + 1).toString(),
                ),
            )
        }
        return try {
            showProgress(title)
            val result = when (action) {
                TransferOutput.ACTION_BACKUP -> backup()
                TransferOutput.ACTION_INSPECT -> inspect()
                TransferOutput.ACTION_RESTORE -> restore()
                else -> import()
            }
            operation?.finish(fields = resultFields(result))
            Result.success(result)
        } catch (cancelled: CancellationException) {
            val cancelledFields = buildMap {
                put(DiagnosticField.RESULT_STATE, "cancelled")
                if (kind == OperationKind.RESTORE) {
                    put(
                        DiagnosticField.MODE,
                        (inputData.getString(TransferOutput.MODE) ?: RestoreMode.REPLACE.name).lowercase(),
                    )
                    put(DiagnosticField.PRESERVED, "true")
                }
            }
            operation?.cancel(fields = cancelledFields)
            throw cancelled
        } catch (error: Throwable) {
            val failure = error as? br.com.diecastcollector.domain.backup.BackupException
            val failureFields = when (action) {
                TransferOutput.ACTION_BACKUP -> buildMap {
                    put(DiagnosticField.RESULT_STATE, "failure")
                    failure?.preserved?.let { put(DiagnosticField.PRESERVED, it.toString()) }
                }
                TransferOutput.ACTION_RESTORE -> buildMap {
                    put(
                        DiagnosticField.MODE,
                        (inputData.getString(TransferOutput.MODE) ?: RestoreMode.REPLACE.name).lowercase(),
                    )
                    put(DiagnosticField.RESULT_STATE, "failure")
                    failure?.preserved?.let { put(DiagnosticField.PRESERVED, it.toString()) }
                }
                else -> emptyMap()
            }
            operation?.fail(
                cause = error,
                errorCode = failure?.failure?.name,
                fields = failureFields,
            )
            fail(error)
        } finally {
            operation?.close()
        }
    }

    private suspend fun backup(): Data {
        val uri = (inputData.getString(TransferOutput.URI)
            ?: error("Destino do backup ausente.")).toUri()
        persist(uri, write = true)
        val output = applicationContext.contentResolver.openOutputStream(uri)
            ?: error("Não foi possível abrir o destino escolhido.")
        val summary = output.use { stream ->
            backupService.create(stream, appVersion(applicationContext), deviceName())
        }
        // Só um pacote gravado com sucesso conta como backup feito (T120).
        reminderStore.markBackup()
        recentStore.recordBackup(
            summary = summary,
            source = BackupSource.MANUAL,
            fileName = queryDisplayName(applicationContext, uri),
            folderName = null,
        )
        return Data.Builder()
            .putAll(TransferOutput.summary(summary))
            .putInt(TransferOutput.ROW_COUNT, summary.counts["exemplar"] ?: 0)
            .putString(
                TransferOutput.RESULT_STATE,
                if (summary.validation?.validated == true) "validated" else "invalid",
            )
            .build()
    }

    private suspend fun inspect(): Data {
        val uri = (inputData.getString(TransferOutput.URI)
            ?: error("Arquivo de backup ausente.")).toUri()
        persist(uri, write = false)
        sweepRestoreCache(applicationContext)
        val copy = copyUriToCache(applicationContext, uri, "backup-restore-")
        return try {
            val validated = backupService.inspect(copy)
            Data.Builder()
                .putAll(TransferOutput.summary(validated.summary))
                .putString(TransferOutput.FILE, validated.file.absolutePath)
                .build()
        } catch (failure: Throwable) {
            // Inspeção inválida não deixa pacote residual no cache (SC-609).
            deleteRestoreFile(copy)
            throw failure
        }
    }

    private suspend fun restore(): Data {
        val path = inputData.getString(TransferOutput.FILE) ?: error("Pacote validado ausente.")
        val file = File(path)
        val cache = applicationContext.cacheDir.canonicalFile
        require(file.canonicalFile.parentFile == cache || file.canonicalPath.startsWith("${cache.path}/")) {
            "O pacote validado precisa estar no cache do aplicativo."
        }
        val mode = inputData.getString(TransferOutput.MODE)
            ?.let { name -> RestoreMode.entries.firstOrNull { it.name == name } }
            ?: RestoreMode.REPLACE
        val report = try {
            backupService.restore(file, mode)
        } finally {
            // Sucesso ou falha: o temporário validado já cumpriu o papel.
            deleteRestoreFile(file)
        }
        recentStore.recordRestore(report)
        return TransferOutput.restoreReport(report)
    }

    private suspend fun import(): Data {
        val uri = (inputData.getString(TransferOutput.URI)
            ?: error("Arquivo de importação ausente.")).toUri()
        persist(uri, write = false)
        val text = readImportText(applicationContext, uri)
        return TransferOutput.imported(importService.apply(text))
    }

    private fun persist(uri: Uri, write: Boolean) {
        // Nem todo contrato do SAF concede permissão persistente; sem ela o trabalho ainda
        // roda no mesmo processo, e a falha de acesso vira erro visível na tela.
        runCatching {
            applicationContext.contentResolver.takePersistableUriPermission(
                uri,
                if (write) {
                    Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                } else {
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                },
            )
        }
    }

    private suspend fun showProgress(titleRes: Int) {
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
        val launch = applicationContext.packageManager.getLaunchIntentForPackage(applicationContext.packageName)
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
            .setContentTitle(applicationContext.getString(titleRes))
            .setContentText(applicationContext.getString(R.string.transfer_notification_running))
            .setOngoing(true)
            .setProgress(0, 0, true)
            .setCategory(NotificationCompat.CATEGORY_PROGRESS)
            .apply { pending?.let(::setContentIntent) }
            .build()
        setForeground(
            ForegroundInfo(
                NOTIFICATION_ID,
                notification,
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
                } else {
                    0
                },
            ),
        )
        setProgress(workDataOf(TransferOutput.STAGE to "running"))
    }

    private fun resultFields(data: Data): Map<DiagnosticField, String> =
        buildMap {
            put(DiagnosticField.FILE_BYTES, data.getLong(TransferOutput.TOTAL_BYTES, 0).toString())
            data.getString(TransferOutput.VALIDATION_CHECKS)?.let {
                put(DiagnosticField.VALIDATION_CHECKS, it)
                val warnings = it.split(Regex("\\s+")).count { part -> part.endsWith(":WARN") }
                put(DiagnosticField.WARNING_COUNT, warnings.toString())
            }
            (data.keyValueMap[TransferOutput.SCHEMA_VERSION] as? Int)?.let {
                put(DiagnosticField.SCHEMA_VERSION, it.toString())
            }
            (data.keyValueMap[TransferOutput.BACKUP_SCHEMA_VERSION] as? Int)?.let {
                put(DiagnosticField.SCHEMA_VERSION, it.toString())
            }
            (data.keyValueMap[TransferOutput.ROW_COUNT] as? Int)?.let {
                put(DiagnosticField.ROW_COUNT, it.toString())
            }
            data.getString(TransferOutput.MODE)?.let { put(DiagnosticField.MODE, it.lowercase()) }
            data.getString(TransferOutput.RESULT_STATE)?.let { put(DiagnosticField.RESULT_STATE, it) }
            (data.keyValueMap[TransferOutput.PRESERVED] as? Boolean)?.let {
                put(DiagnosticField.PRESERVED, it.toString())
            }
            data.getString(TransferOutput.BEFORE_COUNTS)?.let {
                put(DiagnosticField.ENTITY_COUNTS_BEFORE, toDiagnosticCounts(it))
            }
            data.getString(TransferOutput.AFTER_COUNTS)?.let {
                put(DiagnosticField.ENTITY_COUNTS_AFTER, toDiagnosticCounts(it))
            }
            (data.keyValueMap[TransferOutput.RESTORED_PHOTOS] as? Int)?.let {
                put(DiagnosticField.PHOTO_COUNT, it.toString())
            }
            (data.keyValueMap[TransferOutput.WARNING_COUNT] as? Int)?.let {
                put(DiagnosticField.WARNING_COUNT, it.toString())
            }
            put(DiagnosticField.MISSING_COUNT, data.getInt(TransferOutput.MISSING_IMAGES, 0).toString())
            if (data.getString(TransferOutput.RESULT_STATE).isNullOrBlank()) {
                put(
                    DiagnosticField.RESULT_STATE,
                    if (data.getInt(TransferOutput.MISSING_IMAGES, 0) > 0) "WARN" else "OK",
                )
            }
        }

    private fun toDiagnosticCounts(raw: String): String =
        raw.split(";").mapNotNull { entry ->
            val separator = entry.indexOf('=')
            if (separator <= 0) return@mapNotNull null
            val key = br.com.diecastcollector.domain.backup.ReportEntity.keyForTable(
                entry.substring(0, separator),
            )
            "$key:${entry.substring(separator + 1)}"
        }.joinToString(" ")

    private fun fail(error: Throwable): Result =
        Result.failure(TransferOutput.failure(error))

    private companion object {
        const val CHANNEL_ID = "transfer"
        const val NOTIFICATION_ID = 0x5452
    }
}

/** Nome visível do arquivo SAF escolhido; `null` quando o provedor não informa. */
internal fun queryDisplayName(context: Context, uri: Uri): String? = runCatching {
    context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
        ?.use { cursor ->
            if (cursor.moveToFirst()) cursor.getString(0) else null
        }
}.getOrNull()
