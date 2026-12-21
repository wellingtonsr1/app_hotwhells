package br.com.diecastcollector.data.diagnostics

/** Tipo de validação aplicado ao valor de um campo permitido. */
public enum class DiagnosticFieldKind {
    TEXT,
    INTEGER,
    DEVICE,
    VERSION,
}

/**
 * Allowlist de campos de contexto (Spec 015, data-model §4).
 *
 * Não existe campo de texto livre, preço, nota, nome do acervo, credencial, caminho ou
 * URI. O chamador não consegue nem compilar uma tentativa de registrar esses dados.
 */
public enum class DiagnosticField(
    public val key: String,
    public val maxLength: Int,
    public val kind: DiagnosticFieldKind,
) {
    OPERATION("operation", 40, DiagnosticFieldKind.TEXT),
    SCREEN("screen", 40, DiagnosticFieldKind.TEXT),
    MODULE("module", 20, DiagnosticFieldKind.TEXT),
    STATUS("status", 20, DiagnosticFieldKind.TEXT),
    REASON("reason", 40, DiagnosticFieldKind.TEXT),
    ERROR_CODE("errorCode", 16, DiagnosticFieldKind.TEXT),
    ROW_COUNT("rowCount", 12, DiagnosticFieldKind.INTEGER),
    LINE_COUNT("lineCount", 12, DiagnosticFieldKind.INTEGER),
    ITEM_COUNT("itemCount", 12, DiagnosticFieldKind.INTEGER),
    PHOTO_COUNT("photoCount", 12, DiagnosticFieldKind.INTEGER),
    FILE_BYTES("fileBytes", 20, DiagnosticFieldKind.INTEGER),
    DURATION_MS("durationMs", 20, DiagnosticFieldKind.INTEGER),
    EVENT_COUNT("eventCount", 12, DiagnosticFieldKind.INTEGER),
    EXPORT_BYTES("exportBytes", 20, DiagnosticFieldKind.INTEGER),
    DROPPED_COUNT("droppedCount", 12, DiagnosticFieldKind.INTEGER),
    RESULT_STATE("resultState", 24, DiagnosticFieldKind.TEXT),
    ISSUE_COUNT("issueCount", 12, DiagnosticFieldKind.INTEGER),
    VIOLATION_COUNT("violationCount", 12, DiagnosticFieldKind.INTEGER),
    SCHEMA_VERSION("schemaVersion", 6, DiagnosticFieldKind.INTEGER),
    WARNING_COUNT("warningCount", 12, DiagnosticFieldKind.INTEGER),
    MISSING_COUNT("missingCount", 12, DiagnosticFieldKind.INTEGER),
    ORPHAN_COUNT("orphanCount", 12, DiagnosticFieldKind.INTEGER),
    VALIDATION_CHECKS("validationChecks", 200, DiagnosticFieldKind.TEXT),
    ENTITY_COUNTS_BEFORE("entityCountsBefore", 512, DiagnosticFieldKind.TEXT),
    ENTITY_COUNTS_AFTER("entityCountsAfter", 512, DiagnosticFieldKind.TEXT),
    MODE("mode", 12, DiagnosticFieldKind.TEXT),
    PRESERVED("preserved", 8, DiagnosticFieldKind.TEXT),
    ATTEMPT("attempt", 4, DiagnosticFieldKind.INTEGER),
    THREAD("thread", 64, DiagnosticFieldKind.TEXT),
    API_LEVEL("apiLevel", 3, DiagnosticFieldKind.INTEGER),
    APP_VERSION("appVersion", 32, DiagnosticFieldKind.VERSION),
    BUILD_TYPE("buildType", 16, DiagnosticFieldKind.TEXT),
    DEVICE("device", 64, DiagnosticFieldKind.DEVICE),
    EXIT_REASON("exitReason", 4, DiagnosticFieldKind.INTEGER),
    /** Nome do campo rejeitado; nunca o valor dele. */
    FIELD("field", 40, DiagnosticFieldKind.TEXT),
}
