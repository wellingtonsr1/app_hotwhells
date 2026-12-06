package br.com.diecastcollector.data.diagnostics

/**
 * Evento imutável persistido como uma linha JSON (Spec 015, data-model §2.1).
 *
 * `message` e `stack` só existem quando há uma exceção; eventos sem `cause` os omitem.
 */
public data class DiagnosticEntry(
    public val eventId: String,
    public val timestamp: String,
    public val level: DiagnosticLevel,
    public val category: DiagnosticCategory,
    public val origin: DiagnosticOrigin,
    public val event: DiagnosticEvent,
    public val correlationId: String,
    public val occurrenceId: String? = null,
    public val fields: Map<DiagnosticField, String> = emptyMap(),
    public val exceptionType: String? = null,
    public val message: String? = null,
    public val stack: String? = null,
    public val schemaVersion: Int = SCHEMA_VERSION,
) {
    init {
        require(eventId.isNotBlank()) { "eventId não pode ser vazio" }
        require(timestamp.isNotBlank()) { "timestamp não pode ser vazio" }
        require(correlationId.isNotBlank()) { "correlationId não pode ser vazio" }
    }

    public companion object {
        public const val SCHEMA_VERSION: Int = 1
    }
}
