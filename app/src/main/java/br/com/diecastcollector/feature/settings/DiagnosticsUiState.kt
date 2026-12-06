package br.com.diecastcollector.feature.settings

import br.com.diecastcollector.data.diagnostics.DiagnosticsSummary
import br.com.diecastcollector.data.diagnostics.ExportFailure

/** Estado do cartão de diagnóstico em Ajustes. Não carrega evento nem conteúdo. */
public data class DiagnosticsUiState(
    public val summary: DiagnosticsSummary = DiagnosticsSummary(),
    public val exporting: Boolean = false,
    public val result: DiagnosticsExportUiResult? = null,
)

public sealed interface DiagnosticsExportUiResult {
    public data class Success(
        public val eventCount: Int,
        public val bytes: Long,
    ) : DiagnosticsExportUiResult

    public data object Empty : DiagnosticsExportUiResult

    public data class Failure(public val reason: ExportFailure) : DiagnosticsExportUiResult
}
