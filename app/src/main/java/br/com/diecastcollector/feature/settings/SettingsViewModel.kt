package br.com.diecastcollector.feature.settings

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import br.com.diecastcollector.appearance.AppearancePreferences
import br.com.diecastcollector.data.diagnostics.DiagnosticsRepository
import br.com.diecastcollector.data.diagnostics.DiagnosticsSummary
import br.com.diecastcollector.domain.model.PhotoIntegrity
import br.com.diecastcollector.domain.repository.PhotoIntegrityRepository
import br.com.diecastcollector.data.diagnostics.ExportFailure
import br.com.diecastcollector.data.diagnostics.ExportResult
import br.com.diecastcollector.ui.theme.ThemeMode
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.OutputStream
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Estado de Ajustes: lembrete de backup (T120) e aparência (Spec 006).
 *
 * O tema não é resolvido aqui — o ViewModel só guarda/expõe o modo escolhido; a paleta é
 * decidida em `DiecastTheme` (FR-405).
 */
@HiltViewModel
public class SettingsViewModel @Inject constructor(
    private val reminderStore: BackupReminderStore,
    private val appearancePreferences: AppearancePreferences,
    @ApplicationContext private val context: Context,
    private val diagnosticsRepository: DiagnosticsRepository,
    private val photoIntegrityRepository: PhotoIntegrityRepository,
) : ViewModel() {

    private val _photoIntegrity = MutableStateFlow(PhotoIntegrity())

    /**
     * Auditoria de fotos do aparelho (spec 017, FR-007): restauração sem imagens aparece
     * como ausência recuperável, com contagem, em vez de silêncio.
     */
    public val photoIntegrity: StateFlow<PhotoIntegrity> = _photoIntegrity.asStateFlow()

    public val reminder: StateFlow<BackupReminder> = reminderStore.reminder

    /** Modo efetivamente aplicado; a seção Aparência mostra exatamente este valor. */
    public val appearance: StateFlow<ThemeMode> = appearancePreferences.mode
        .stateIn(viewModelScope, SharingStarted.Eagerly, ThemeMode.SYSTEM)

    private val _appearanceWriteFailed = MutableStateFlow(false)

    /** Aviso não bloqueante de falha de escrita (FR-414); nenhum diálogo modal. */
    public val appearanceWriteFailed: StateFlow<Boolean> = _appearanceWriteFailed.asStateFlow()

    public fun setIntervalDays(days: Int) {
        reminderStore.setIntervalDays(days)
    }

    public fun setAppearance(mode: ThemeMode) {
        viewModelScope.launch {
            val ok = runCatching { appearancePreferences.setMode(mode) }.isSuccess
            // Em falha o fluxo não muda: a aparência anterior continua valendo.
            _appearanceWriteFailed.value = !ok
        }
    }

    private val _diagnostics = MutableStateFlow(DiagnosticsUiState())

    /** Resumo e resultado da exportação; a tela só apresenta este estado. */
    public val diagnostics: StateFlow<DiagnosticsUiState> = _diagnostics.asStateFlow()

    init {
        refreshDiagnosticsSummary()
        refreshPhotoIntegrity()
    }

    public fun refreshPhotoIntegrity() {
        viewModelScope.launch {
            runCatching { photoIntegrityRepository.audit() }
                .onSuccess { _photoIntegrity.value = it }
        }
    }

    /** Exporta para o destino escolhido no seletor de documentos (SAF). */
    public fun exportDiagnostics(uri: Uri) {
        startExport(
            deleteTarget = {
                // O SAF pode ter criado um documento vazio antes da falha (C10).
                DocumentsContract.deleteDocument(context.contentResolver, uri)
            },
        ) {
            context.contentResolver.openOutputStream(uri, "wt")
        }
    }

    /** Borda usada pelos testes; não abre SAF e só apaga se o teste fornecer o destino. */
    internal fun exportDiagnosticsTo(
        output: OutputStream,
        deleteTarget: (() -> Boolean)? = null,
    ) {
        startExport(deleteTarget) { output }
    }

    /**
     * [deleteTarget] devolve `true` quando o documento criado pelo SAF foi removido; se lançar
     * ou devolver `false`, a mensagem avisa que o arquivo pode ter ficado vazio (FR-3042/C10).
     */
    private fun startExport(
        deleteTarget: (() -> Boolean)? = null,
        open: () -> OutputStream?,
    ) {
        if (_diagnostics.value.exporting) return
        viewModelScope.launch {
            _diagnostics.update { it.copy(exporting = true, result = null) }
            val result = runCatching {
                withContext(Dispatchers.IO) {
                    val output = open()
                        ?: return@withContext ExportResult.Failure(ExportFailure.OPEN_FAILED)
                    output.use { diagnosticsRepository.exportTo(it) }
                }
            }.getOrElse { error ->
                if (error is CancellationException) throw error
                ExportResult.Failure(ExportFailure.UNKNOWN)
            }

            val leftoverPossible = if (result is ExportResult.Failure && deleteTarget != null) {
                withContext(Dispatchers.IO) {
                    !runCatching { deleteTarget() }.getOrDefault(false)
                }
            } else {
                false
            }

            val summary = runCatching { diagnosticsRepository.summary() }
                .getOrDefault(DiagnosticsSummary())
            _diagnostics.update {
                it.copy(
                    exporting = false,
                    summary = summary,
                    result = result.toUiResult(leftoverPossible),
                )
            }
        }
    }

    private fun refreshDiagnosticsSummary() {
        viewModelScope.launch {
            val summary = runCatching { diagnosticsRepository.summary() }
                .getOrDefault(DiagnosticsSummary())
            _diagnostics.update { it.copy(summary = summary) }
        }
    }

    private fun ExportResult.toUiResult(
        leftoverPossible: Boolean = false,
    ): DiagnosticsExportUiResult = when (this) {
        is ExportResult.Success -> DiagnosticsExportUiResult.Success(eventCount, bytes)
        is ExportResult.Empty -> DiagnosticsExportUiResult.Empty
        is ExportResult.Failure -> DiagnosticsExportUiResult.Failure(reason, leftoverPossible)
    }
}
