package br.com.diecastcollector.feature.transfer

import android.content.Context
import android.net.Uri
import android.os.storage.StorageManager
import android.provider.DocumentsContract
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.workDataOf
import br.com.diecastcollector.R
import br.com.diecastcollector.domain.backup.BackupFailure
import br.com.diecastcollector.domain.backup.BackupSummary
import br.com.diecastcollector.domain.backup.RestoreMode
import br.com.diecastcollector.domain.backup.RestoreReport
import br.com.diecastcollector.domain.backup.ValidatedBackup
import dagger.hilt.android.lifecycle.HiltViewModel
import android.text.format.Formatter
import java.io.File
import java.util.UUID
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Backup manual (T119/T120) — estado da tela.
 *
 * As operações rodam no `TransferWorker` (T134): continuam com a tela fechada e o resultado
 * é recuperado do WorkManager quando a tela volta. O texto fica em `strings.xml`; aqui só
 * trafegam dados e o motivo da falha.
 *
 * A restauração fecha o banco: depois de concluída, o app precisa ser reaberto.
 */
@HiltViewModel
public class BackupViewModel @Inject constructor(
    @dagger.hilt.android.qualifiers.ApplicationContext private val context: Context,
    private val workManager: WorkManager,
    private val scheduledStore: ScheduledBackupStore,
    private val scheduledScheduler: ScheduledBackupScheduler,
    private val recentStore: RecentOperationsStore,
) : ViewModel() {

    /** Operação cujo progresso a tela mostra (a tela escolhe o texto). */
    public enum class Operation { BACKUP, INSPECT, RESTORE }

    public data class State(
        val busy: Boolean = false,
        val operation: Operation? = null,
        val created: BackupSummary? = null,
        val pending: ValidatedBackup? = null,
        val restored: RestoreReport? = null,
        val merged: RestoreReport? = null,
        val failure: BackupFailure? = null,
        val failureDetail: String? = null,
        val failurePreserved: Boolean? = null,
        val scheduled: ScheduledBackupConfig = ScheduledBackupConfig(),
        val recent: RecentOperations = RecentOperations(),
        val scheduledValidationMessage: String? = null,
        val scheduledEstimatedSize: String? = null,
        val scheduledSpaceWarning: String? = null,
    )

    private val _state: MutableStateFlow<State> = MutableStateFlow(State())
    public val state: StateFlow<State> = _state.asStateFlow()

    private var restoreMode: RestoreMode = RestoreMode.REPLACE

    init {
        observeBackup()
        observeInspection()
        observeRestore()
        viewModelScope.launch {
            scheduledStore.config.collect { config ->
                _state.update { it.copy(scheduled = config) }
            }
        }
        viewModelScope.launch {
            recentStore.operations.collect { recent ->
                _state.update { it.copy(recent = recent) }
            }
        }
    }

    /** Pasta escolhida no seletor de diretórios (SAF); a permissão já foi persistida na tela. */
    public fun setScheduledFolder(uri: Uri, displayName: String?) {
        viewModelScope.launch(Dispatchers.IO) {
            val validation = validateScheduledFolder(uri)
            scheduledStore.setFolder(uri.toString(), displayName)
            scheduledScheduler.sync()
            _state.update {
                it.copy(
                    scheduledValidationMessage = validation.message,
                    scheduledEstimatedSize = validation.estimatedBytes?.let { bytes ->
                        Formatter.formatFileSize(context, bytes)
                    },
                    scheduledSpaceWarning = validation.spaceWarning,
                )
            }
        }
    }

    public fun setScheduledEnabled(enabled: Boolean) {
        if (!enabled) {
            scheduledStore.setEnabled(false)
            scheduledScheduler.sync()
            _state.update {
                it.copy(
                    scheduledValidationMessage = null,
                    scheduledEstimatedSize = null,
                    scheduledSpaceWarning = null,
                )
            }
            return
        }
        viewModelScope.launch(Dispatchers.IO) {
            val uri = _state.value.scheduled.folderUri?.let { Uri.parse(it) }
            val validation = if (uri != null) validateScheduledFolder(uri) else null
            if (validation?.message != null) {
                _state.update {
                    it.copy(
                        scheduledValidationMessage = validation.message,
                        scheduledEstimatedSize = validation.estimatedBytes?.let { bytes ->
                            Formatter.formatFileSize(context, bytes)
                        },
                        scheduledSpaceWarning = validation.spaceWarning,
                    )
                }
                return@launch
            }
            scheduledStore.setEnabled(true)
            scheduledScheduler.sync()
            _state.update {
                it.copy(
                    scheduledValidationMessage = null,
                    scheduledEstimatedSize = validation?.estimatedBytes?.let { bytes ->
                        Formatter.formatFileSize(context, bytes)
                    },
                    scheduledSpaceWarning = validation?.spaceWarning,
                )
            }
        }
    }

    public fun setScheduledInterval(days: Int) {
        scheduledStore.setIntervalDays(days)
        scheduledScheduler.sync()
    }

    public fun setScheduledKeep(copies: Int) {
        scheduledStore.setKeepCopies(copies)
        scheduledScheduler.sync()
    }

    private data class FolderValidation(
        val message: String?,
        val estimatedBytes: Long?,
        val spaceWarning: String? = null,
    )

    private fun validateScheduledFolder(uri: Uri): FolderValidation {
        // Teste de gravação: cria e apaga um arquivo temporário na pasta escolhida.
        val hasWritePermission = context.contentResolver.persistedUriPermissions.any { permission ->
            permission.uri == uri && permission.isWritePermission
        }
        if (!hasWritePermission) {
            return FolderValidation(
                message = context.getString(R.string.backup_scheduled_folder_not_writable),
                estimatedBytes = null,
            )
        }

        // Teste de gravação best-effort: se o provedor não permitir criar o arquivo de teste,
        // não bloqueamos a ativação; a permissão persistida e a execução real validam depois.
        val testUri = runCatching {
            DocumentsContract.createDocument(
                context.contentResolver,
                uri,
                "text/plain",
                ".diecast-write-test-${UUID.randomUUID()}",
            )
        }.getOrNull()
        if (testUri != null) {
            val writeOk = runCatching {
                context.contentResolver.openOutputStream(testUri, "w")?.use { stream ->
                    stream.write(1)
                    stream.flush()
                    true
                } ?: false
            }.getOrDefault(false)
            runCatching { DocumentsContract.deleteDocument(context.contentResolver, testUri) }
            if (!writeOk) {
                return FolderValidation(
                    message = context.getString(R.string.backup_scheduled_folder_not_writable),
                    estimatedBytes = null,
                )
            }
        }

        // Estimativa do tamanho do pacote: banco + fotos + margem de 10%.
        val database = context.getDatabasePath("diecast.db")
        val databaseSize = if (database.exists()) database.length() else 0L
        val photosSize = context.filesDir.walkTopDown()
            .filter { it.isFile }
            .sumOf { it.length() }
        val estimated = (databaseSize + photosSize) * 11 / 10 + 1_048_576L

        // Verificação best-effort de espaço livre no volume de destino.
        val storageManager = context.getSystemService(Context.STORAGE_SERVICE) as StorageManager
        val available = runCatching {
            val storageVolume = storageManager.getStorageVolume(uri)
            val uuid = storageVolume?.uuid?.let { runCatching { UUID.fromString(it) }.getOrNull() }
                ?: StorageManager.UUID_DEFAULT
            storageManager.getAllocatableBytes(uuid)
        }.getOrNull()
        if (available != null && available < estimated) {
            return FolderValidation(
                message = context.getString(R.string.backup_scheduled_folder_not_enough_space),
                estimatedBytes = estimated,
            )
        }
        val spaceWarning = if (available == null) {
            context.getString(R.string.backup_scheduled_space_not_verified)
        } else {
            null
        }
        return FolderValidation(
            message = null,
            estimatedBytes = estimated,
            spaceWarning = spaceWarning,
        )
    }

    /** Escreve o pacote direto no destino escolhido no seletor de arquivos (SAF). */
    public fun create(target: Uri) {
        if (_state.value.busy) return
        _state.update {
            it.copy(
                busy = true,
                operation = Operation.BACKUP,
                created = null,
                failure = null,
                failureDetail = null,
            )
        }
        val request = OneTimeWorkRequestBuilder<TransferWorker>().apply {
            setInputData(
                workDataOf(
                    TransferOutput.ACTION to TransferOutput.ACTION_BACKUP,
                    TransferOutput.URI to target.toString(),
                ),
            )
        }.build()
        workManager.enqueueUniqueWork(
            UNIQUE_BACKUP,
            ExistingWorkPolicy.KEEP,
            request,
        )
    }

    /** Lê o pacote escolhido e mostra o resumo; nada é gravado ainda. */
    public fun inspect(source: Uri) {
        if (_state.value.busy) return
        _state.update {
            it.copy(
                busy = true,
                operation = Operation.INSPECT,
                pending = null,
                restored = null,
                merged = null,
                failure = null,
                failureDetail = null,
            )
        }
        val request = OneTimeWorkRequestBuilder<TransferWorker>().apply {
            setInputData(
                workDataOf(
                    TransferOutput.ACTION to TransferOutput.ACTION_INSPECT,
                    TransferOutput.URI to source.toString(),
                ),
            )
        }.build()
        workManager.enqueueUniqueWork(UNIQUE_INSPECT, ExistingWorkPolicy.KEEP, request)
    }

    /** Só depois da confirmação explícita (FR-163): substitui tudo pelo backup. */
    public fun confirmRestore() {
        restore(RestoreMode.REPLACE)
    }

    /** Mescla os dois lados sem sobrescrever nada (FR-144). */
    public fun confirmMerge() {
        restore(RestoreMode.MERGE)
    }

    private fun restore(mode: RestoreMode) {
        val pending = _state.value.pending ?: return
        if (_state.value.busy) return
        restoreMode = mode
        _state.update { it.copy(busy = true, operation = Operation.RESTORE, pending = null) }
        val request = OneTimeWorkRequestBuilder<TransferWorker>().apply {
            setInputData(
                workDataOf(
                    TransferOutput.ACTION to TransferOutput.ACTION_RESTORE,
                    TransferOutput.FILE to pending.file.absolutePath,
                    TransferOutput.MODE to mode.name,
                ),
            )
        }.build()
        workManager.enqueueUniqueWork(UNIQUE_RESTORE, ExistingWorkPolicy.KEEP, request)
    }

    public fun dismissPending() {
        val file = _state.value.pending?.file
        _state.update { it.copy(pending = null) }
        if (file != null) {
            // Cancelar não grava nada e não deixa o pacote validado no cache (FR-629).
            viewModelScope.launch(Dispatchers.IO) { deleteRestoreFile(file) }
        }
    }

    public fun clearMessage() {
        _state.update {
            it.copy(failure = null, failureDetail = null, failurePreserved = null, created = null, merged = null)
        }
    }

    private fun observeBackup() {
        viewModelScope.launch {
            var active: UUID? = null
            workManager.getWorkInfosForUniqueWorkFlow(UNIQUE_BACKUP).collect { infos ->
                val info = infos.lastOrNull() ?: return@collect
                if (info.state.isActive) {
                    active = info.id
                    _state.update { it.copy(busy = true, operation = Operation.BACKUP) }
                    return@collect
                }
                if (info.id != active) return@collect
                active = null
                when (info.state) {
                    WorkInfo.State.SUCCEEDED -> {
                        val summary = TransferOutput.readSummary(info.outputData)
                        _state.update {
                            it.copy(
                                busy = false,
                                operation = null,
                                created = summary,
                                failure = if (summary == null) BackupFailure.WRITE_FAILED else null,
                            )
                        }
                    }
                    WorkInfo.State.FAILED -> _state.update {
                        it.copy(busy = false, operation = null).fail(info.outputData)
                    }
                    else -> _state.update { it.copy(busy = false, operation = null) }
                }
            }
        }
    }

    private fun observeInspection() {
        viewModelScope.launch {
            var active: UUID? = null
            workManager.getWorkInfosForUniqueWorkFlow(UNIQUE_INSPECT).collect { infos ->
                val info = infos.lastOrNull() ?: return@collect
                if (info.state.isActive) {
                    active = info.id
                    _state.update { it.copy(busy = true, operation = Operation.INSPECT) }
                    return@collect
                }
                if (info.id != active) return@collect
                active = null
                _state.update { current ->
                    if (info.state == WorkInfo.State.SUCCEEDED) {
                        val summary = TransferOutput.readSummary(info.outputData)
                        val path = info.outputData.getString(TransferOutput.FILE)
                        if (summary != null && path != null) {
                            current.copy(
                                busy = false,
                                operation = null,
                                pending = ValidatedBackup(File(path), summary, emptyList()),
                            )
                        } else {
                            current.copy(busy = false, operation = null, failure = BackupFailure.WRITE_FAILED)
                        }
                    } else if (info.state == WorkInfo.State.FAILED) {
                        current.copy(busy = false, operation = null).fail(info.outputData)
                    } else {
                        current.copy(busy = false, operation = null)
                    }
                }
            }
        }
    }

    private fun observeRestore() {
        viewModelScope.launch {
            var active: UUID? = null
            var mode = RestoreMode.REPLACE
            workManager.getWorkInfosForUniqueWorkFlow(UNIQUE_RESTORE).collect { infos ->
                val info = infos.lastOrNull() ?: return@collect
                if (info.state.isActive) {
                    active = info.id
                    mode = restoreMode
                    _state.update { it.copy(busy = true, operation = Operation.RESTORE) }
                    return@collect
                }
                if (info.id != active) return@collect
                active = null
                _state.update { current ->
                    if (info.state == WorkInfo.State.SUCCEEDED) {
                        val report = TransferOutput.readRestoreReport(info.outputData)
                        when {
                            report == null -> current.copy(busy = false, operation = null, failure = BackupFailure.WRITE_FAILED)
                            mode == RestoreMode.MERGE -> current.copy(busy = false, operation = null, merged = report)
                            else -> current.copy(busy = false, operation = null, restored = report)
                        }
                    } else if (info.state == WorkInfo.State.FAILED) {
                        current.copy(busy = false, operation = null).fail(info.outputData)
                    } else {
                        current.copy(busy = false, operation = null)
                    }
                }
            }
        }
    }

    private fun State.fail(data: androidx.work.Data): State = copy(
        busy = false,
        operation = null,
        failure = TransferOutput.readFailure(data) ?: BackupFailure.WRITE_FAILED,
        failureDetail = TransferOutput.readDetail(data),
        failurePreserved = TransferOutput.readPreserved(data),
    )

    private companion object {
        const val UNIQUE_BACKUP = "transfer-backup"
        const val UNIQUE_INSPECT = "transfer-inspect"
        const val UNIQUE_RESTORE = "transfer-restore"
    }
}

private val WorkInfo.State.isActive: Boolean
    get() = this == WorkInfo.State.ENQUEUED ||
        this == WorkInfo.State.RUNNING ||
        this == WorkInfo.State.BLOCKED
