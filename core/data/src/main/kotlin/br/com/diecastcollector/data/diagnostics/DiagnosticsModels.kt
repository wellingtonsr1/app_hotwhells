package br.com.diecastcollector.data.diagnostics

import java.time.Instant

/** Resumo exibido em Ajustes; não carrega eventos nem conteúdo. */
public data class DiagnosticsSummary(
    public val eventCount: Int = 0,
    public val oldestTimestamp: Instant? = null,
    public val newestTimestamp: Instant? = null,
    public val errorCount: Int = 0,
    public val warningCount: Int = 0,
    public val totalBytes: Long = 0,
)

/** Primeira linha do arquivo exportado (Spec 015, data-model §2.5). */
public data class ExportMetadata(
    public val exportedAt: String,
    public val appVersion: String,
    public val apiLevel: Int,
    public val device: String,
    public val from: String?,
    public val to: String?,
)

public enum class ExportFailure {
    OPEN_FAILED,
    WRITE_FAILED,
    CANCELLED,
    UNKNOWN,
}

public sealed interface ExportResult {
    public data class Success(
        public val eventCount: Int,
        public val skippedCount: Int,
        public val bytes: Long,
    ) : ExportResult

    public data object Empty : ExportResult

    public data class Failure(public val reason: ExportFailure) : ExportResult
}
