package br.com.diecastcollector.feature.settings

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import br.com.diecastcollector.data.diagnostics.DiagnosticEventDetail
import br.com.diecastcollector.data.diagnostics.DiagnosticEventSummary
import br.com.diecastcollector.data.diagnostics.DiagnosticsFilter
import br.com.diecastcollector.data.diagnostics.DiagnosticsPage
import br.com.diecastcollector.data.diagnostics.DiagnosticsRepository
import br.com.diecastcollector.data.diagnostics.DiagnosticsSummary
import br.com.diecastcollector.data.diagnostics.IntegrityLastRun
import br.com.diecastcollector.data.diagnostics.LastBackupState
import br.com.diecastcollector.data.diagnostics.LastRestoreState
import br.com.diecastcollector.diagnostic.OperationKind
import br.com.diecastcollector.diagnostic.OperationTracker
import br.com.diecastcollector.domain.model.DatabaseIntegrity
import br.com.diecastcollector.domain.repository.DatabaseIntegrityRepository
import br.com.diecastcollector.data.diagnostics.ExportFailure
import br.com.diecastcollector.data.diagnostics.ExportResult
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

public data class DiagnosticsScreenState(
    public val summary: DiagnosticsSummary = DiagnosticsSummary(),
    public val filter: DiagnosticsFilter = DiagnosticsFilter(),
    public val events: List<DiagnosticEventSummary> = emptyList(),
    public val totalFound: Int = 0,
    public val hasMore: Boolean = false,
    public val loading: Boolean = false,
    public val loadingMore: Boolean = false,
    public val detail: DiagnosticEventDetail? = null,
    public val exporting: Boolean = false,
    public val exportResult: DiagnosticsExportUiResult? = null,
    public val integrityLast: IntegrityLastRun? = null,
    public val integrityRunning: Boolean = false,
    public val integrityResult: DatabaseIntegrity? = null,
    public val integrityFailed: Boolean = false,
    public val backupLast: LastBackupState? = null,
    public val restoreLast: LastRestoreState? = null,
)

@HiltViewModel
public class DiagnosticsViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val repository: DiagnosticsRepository,
    private val integrityRepository: DatabaseIntegrityRepository,
    private val operationTracker: OperationTracker,
) : ViewModel() {

    private val _state = MutableStateFlow(DiagnosticsScreenState())
    public val state: StateFlow<DiagnosticsScreenState> = _state.asStateFlow()

    init {
        refreshSummary()
        refreshIntegrityLast()
        refreshBackupLast()
        refreshRestoreLast()
        loadPage(reset = true)
    }

    public fun refreshBackupLast() {
        viewModelScope.launch {
            runCatching { repository.latestBackup() }
                .onSuccess { last -> _state.update { it.copy(backupLast = last) } }
        }
    }

    public fun refreshRestoreLast() {
        viewModelScope.launch {
            runCatching { repository.latestRestore() }
                .onSuccess { last -> _state.update { it.copy(restoreLast = last) } }
        }
    }

    public fun refreshIntegrityLast() {
        viewModelScope.launch {
            runCatching { repository.latestIntegrity() }
                .onSuccess { last -> _state.update { it.copy(integrityLast = last) } }
        }
    }

    public fun runIntegrityCheck() {
        val current = _state.value
        if (current.integrityRunning) return
        viewModelScope.launch {
            _state.update { it.copy(integrityRunning = true, integrityResult = null, integrityFailed = false) }
            val tracked = operationTracker.start(
                kind = OperationKind.INTEGRITY,
                screen = "settings/diagnostics",
            )
            val result = runCatching { integrityRepository.check() }.getOrElse { error ->
                tracked.fail(
                    cause = error,
                    errorCode = "INTEGRITY_FAILED",
                    fields = mapOf(
                        br.com.diecastcollector.data.diagnostics.DiagnosticField.RESULT_STATE to "failed",
                    ),
                )
                _state.update { it.copy(integrityRunning = false, integrityFailed = true) }
                refreshIntegrityLast()
                return@launch
            }
            val fields = mapOf(
                br.com.diecastcollector.data.diagnostics.DiagnosticField.RESULT_STATE to result.state.name.lowercase(),
                br.com.diecastcollector.data.diagnostics.DiagnosticField.ISSUE_COUNT to result.issueCount.toString(),
                br.com.diecastcollector.data.diagnostics.DiagnosticField.VIOLATION_COUNT to result.violationCount.toString(),
                br.com.diecastcollector.data.diagnostics.DiagnosticField.SCHEMA_VERSION to result.schemaVersion.toString(),
                br.com.diecastcollector.data.diagnostics.DiagnosticField.MISSING_COUNT to result.missingPhotos.toString(),
                br.com.diecastcollector.data.diagnostics.DiagnosticField.ORPHAN_COUNT to result.orphanPhotos.toString(),
                br.com.diecastcollector.data.diagnostics.DiagnosticField.DURATION_MS to result.durationMs.toString(),
            )
            when (result.state) {
                br.com.diecastcollector.domain.model.IntegrityState.INTACT,
                br.com.diecastcollector.domain.model.IntegrityState.ATTENTION -> tracked.finish(
                    fields = fields,
                )
                br.com.diecastcollector.domain.model.IntegrityState.FAILED -> tracked.finishWarn(
                    fields = fields + mapOf(
                        br.com.diecastcollector.data.diagnostics.DiagnosticField.STATUS to "failure",
                        br.com.diecastcollector.data.diagnostics.DiagnosticField.ERROR_CODE to "INTEGRITY_FAILED",
                    ),
                )
                br.com.diecastcollector.domain.model.IntegrityState.NOT_COMPLETED -> tracked.fail(
                    errorCode = "INTEGRITY_NOT_COMPLETED",
                    fields = fields,
                )
            }
            _state.update { it.copy(integrityRunning = false, integrityResult = result, integrityLast = repository.latestIntegrity() ?: it.integrityLast) }
            refreshSummary()
        }
    }

    public fun refreshSummary() {
        viewModelScope.launch {
            runCatching { repository.summary() }
                .onSuccess { summary -> _state.update { it.copy(summary = summary) } }
        }
    }

    public fun applyFilter(filter: DiagnosticsFilter) {
        _state.update { it.copy(filter = filter, events = emptyList(), totalFound = 0, hasMore = false) }
        loadPage(reset = true)
    }

    public fun loadMore() {
        val current = _state.value
        if (current.loadingMore || !current.hasMore) return
        loadPage(reset = false)
    }

    public fun openDetail(eventId: String) {
        viewModelScope.launch {
            val detail = runCatching { repository.detail(eventId) }.getOrNull()
            _state.update { it.copy(detail = detail) }
        }
    }

    public fun closeDetail() {
        _state.update { it.copy(detail = null) }
    }

    public fun exportDiagnostics(uri: Uri) {
        startExport(
            deleteTarget = {
                runCatching { DocumentsContract.deleteDocument(context.contentResolver, uri) }.getOrDefault(false)
            },
        ) {
            context.contentResolver.openOutputStream(uri, "wt")
        }
    }

    internal fun exportDiagnosticsTo(
        output: OutputStream,
        deleteTarget: (() -> Boolean)? = null,
    ) {
        startExport(deleteTarget) { output }
    }

    private fun startExport(
        deleteTarget: (() -> Boolean)?,
        open: () -> OutputStream?,
    ) {
        viewModelScope.launch {
            _state.update { it.copy(exporting = true, exportResult = null) }
            val stream = open()
            if (stream == null) {
                _state.update {
                    it.copy(
                        exporting = false,
                        exportResult = DiagnosticsExportUiResult.Failure(ExportFailure.OPEN_FAILED),
                    )
                }
                return@launch
            }
            val result = withContext(Dispatchers.IO) {
                repository.exportTo(stream)
            }
            runCatching { stream.close() }
            val uiResult = when (result) {
                is ExportResult.Success -> DiagnosticsExportUiResult.Success(result.eventCount, result.bytes)
                ExportResult.Empty -> DiagnosticsExportUiResult.Empty
                is ExportResult.Failure -> {
                    val leftover = if (deleteTarget != null) {
                        runCatching { deleteTarget() }.getOrDefault(false).not()
                    } else {
                        false
                    }
                    DiagnosticsExportUiResult.Failure(result.reason, leftoverPossible = leftover)
                }
            }
            _state.update { it.copy(exporting = false, exportResult = uiResult) }
        }
    }

    private fun loadPage(reset: Boolean) {
        viewModelScope.launch {
            _state.update { if (reset) it.copy(loading = true) else it.copy(loadingMore = true) }
            val current = _state.value
            val offset = if (reset) 0 else current.events.size
            val page: DiagnosticsPage = runCatching {
                repository.page(current.filter, offset, 100)
            }.getOrDefault(DiagnosticsPage(emptyList(), current.totalFound, false))
            _state.update { state ->
                val merged = if (reset) page.items else state.events + page.items
                state.copy(
                    events = merged,
                    totalFound = page.totalFound,
                    hasMore = page.hasMore,
                    loading = false,
                    loadingMore = false,
                )
            }
        }
    }
}
