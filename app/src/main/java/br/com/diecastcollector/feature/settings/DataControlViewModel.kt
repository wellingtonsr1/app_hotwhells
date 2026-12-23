package br.com.diecastcollector.feature.settings

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import br.com.diecastcollector.data.diagnostics.DiagnosticField
import br.com.diecastcollector.diagnostic.OperationKind
import br.com.diecastcollector.diagnostic.OperationTracker
import br.com.diecastcollector.domain.backup.BackupService
import br.com.diecastcollector.domain.repository.DataControlRepository
import br.com.diecastcollector.domain.repository.DeleteAllOutcome
import br.com.diecastcollector.domain.repository.UserDataCounts
import br.com.diecastcollector.feature.transfer.appVersion
import br.com.diecastcollector.feature.transfer.deviceName
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.OutputStream
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Controle de dados (T146, FR-142, FR-157, FR-163).
 *
 * A exportação é o mesmo pacote do backup — banco, fotos, JSON e CSV —, então o usuário
 * tem sempre uma cópia aberta antes de decidir apagar. A exclusão só é chamada depois das
 * duas confirmações da tela: aqui não existe caminho que apague sem esse aceite.
 *
 * Depois de excluir, as consultas reativas do app passam a emitir vazio sozinhas; a tela
 * só precisa informar que terminou.
 */
@HiltViewModel
public class DataControlViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val dataControlRepository: DataControlRepository,
    private val backupService: BackupService,
    private val operations: OperationTracker,
) : ViewModel() {

    /** Motivo da falha; a tela escolhe o texto, este estado não carrega apresentação. */
    public enum class Failure { EXPORT, DELETE }

    /** Operação cujo progresso a tela mostra (a tela escolhe o texto). */
    public enum class Operation { EXPORT, DELETE, RETRY_PHOTOS }

    public data class State(
        val counts: UserDataCounts = UserDataCounts(),
        val busy: Boolean = false,
        val operation: Operation? = null,
        val exportedBytes: Long? = null,
        val deleted: Boolean = false,
        /** Fotos que restaram depois de o banco já ter sido apagado (spec 017, FR-013). */
        val photosPending: Int? = null,
        val failure: Failure? = null,
        val failureDetail: String? = null,
    )

    private val _state: MutableStateFlow<State> = MutableStateFlow(State())
    public val state: StateFlow<State> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            dataControlRepository.observeCounts().collect { counts ->
                _state.update { it.copy(counts = counts) }
            }
        }
    }

    /** Exporta para o destino escolhido no seletor de arquivos (SAF). */
    public fun exportTo(target: Uri) {
        runExport { context.contentResolver.openOutputStream(target) }
    }

    /** Mesma exportação, com o destino já aberto — é a borda que os testes usam. */
    internal fun exportTo(output: OutputStream) {
        runExport { output }
    }

    /** Chamado só pela segunda confirmação da tela. */
    public fun deleteAll() {
        if (_state.value.busy) return
        val operation = operations.start(OperationKind.DATA_DELETE, screen = "data_control")
        viewModelScope.launch {
            _state.update {
                it.copy(
                    busy = true,
                    operation = Operation.DELETE,
                    deleted = false,
                    photosPending = null,
                    failure = null,
                    failureDetail = null,
                )
            }
            val result = withContext(Dispatchers.IO) { dataControlRepository.deleteAll() }
            result.fold(
                onSuccess = { outcome ->
                    operation.finish()
                    _state.update { current ->
                        current.copy(
                            busy = false,
                            operation = null,
                            deleted = true,
                            photosPending = when (outcome) {
                                DeleteAllOutcome.Complete -> null
                                is DeleteAllOutcome.PhotosPending -> outcome.remaining
                            },
                        )
                    }
                },
                onFailure = { error ->
                    operation.fail(cause = error)
                    _state.update { current ->
                        current.copy(
                            busy = false,
                            operation = null,
                            failure = Failure.DELETE,
                            failureDetail = error.message,
                        )
                    }
                },
            )
        }
    }

    /**
     * Nova tentativa **apenas** das fotos, quando o banco já foi apagado (FR-014).
     * Não mexe no banco: repetir com a pasta vazia conclui sem erro.
     */
    public fun retryRemainingPhotos() {
        if (_state.value.busy) return
        val operation = operations.start(OperationKind.DATA_DELETE, screen = "data_control")
        viewModelScope.launch {
            _state.update {
                it.copy(
                    busy = true,
                    operation = Operation.RETRY_PHOTOS,
                    failure = null,
                    failureDetail = null,
                )
            }
            val result = withContext(Dispatchers.IO) {
                dataControlRepository.deleteRemainingPhotos()
            }
            result.fold(
                onSuccess = {
                    operation.finish()
                    _state.update { current ->
                        current.copy(
                            busy = false,
                            operation = null,
                            deleted = true,
                            photosPending = null,
                        )
                    }
                },
                onFailure = { error ->
                    operation.fail(cause = error)
                    _state.update { current ->
                        current.copy(
                            busy = false,
                            operation = null,
                            failure = Failure.DELETE,
                            failureDetail = error.message,
                        )
                    }
                },
            )
        }
    }

    public fun clearMessage() {
        _state.update {
            it.copy(
                exportedBytes = null,
                failure = null,
                failureDetail = null,
                deleted = false,
                photosPending = null,
            )
        }
    }

    private fun runExport(open: () -> OutputStream?) {
        if (_state.value.busy) return
        val operation = operations.start(OperationKind.BACKUP, screen = "data_control")
        viewModelScope.launch {
            _state.update {
                it.copy(
                    busy = true,
                    operation = Operation.EXPORT,
                    exportedBytes = null,
                    failure = null,
                    failureDetail = null,
                )
            }
            val result = runCatching {
                withContext(Dispatchers.IO) {
                    val output = open()
                        ?: error("Não foi possível abrir o destino escolhido.")
                    output.use { stream ->
                        backupService.create(stream, appVersion(context), deviceName())
                    }
                }
            }
            result.fold(
                onSuccess = { summary ->
                    operation.finish(
                        fields = mapOf(
                            DiagnosticField.FILE_BYTES to summary.totalBytes.toString(),
                        ),
                    )
                    _state.update { current ->
                        current.copy(
                            busy = false,
                            operation = null,
                            exportedBytes = summary.totalBytes,
                        )
                    }
                },
                onFailure = { error ->
                    operation.fail(cause = error)
                    _state.update { current ->
                        current.copy(
                            busy = false,
                            operation = null,
                            failure = Failure.EXPORT,
                            failureDetail = error.message,
                        )
                    }
                },
            )
        }
    }
}
