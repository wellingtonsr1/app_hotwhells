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

    /**
     * A exportação falhou. [leftoverPossible] fica verdadeiro quando o documento criado pelo SAF
     * não pôde ser removido e pode ter ficado vazio (FR-3042/C10); a tela então orienta apagá-lo.
     */
    public data class Failure(
        public val reason: ExportFailure,
        public val leftoverPossible: Boolean = false,
    ) : DiagnosticsExportUiResult
}
