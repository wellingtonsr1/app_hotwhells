package br.com.diecastcollector.domain.model

import java.time.Instant

public enum class IntegrityState {
    INTACT,
    ATTENTION,
    FAILED,
    NOT_COMPLETED,
}

public enum class IntegrityCheckKind {
    STRUCTURAL,
    FOREIGN_KEYS,
    SCHEMA_VERSION,
    REQUIRED_STRUCTURES,
    PHOTOS,
}

public data class IntegrityIssue(
    public val kind: IntegrityCheckKind,
    public val message: String,
)

public data class IntegrityCheckItem(
    public val kind: IntegrityCheckKind,
    public val passed: Boolean,
    public val detail: String? = null,
)

public data class DatabaseIntegrity(
    public val state: IntegrityState,
    public val checkedAt: Instant? = null,
    public val durationMs: Long = 0,
    public val schemaVersion: Int = 0,
    public val expectedSchemaVersion: Int = 0,
    public val issueCount: Int = 0,
    public val violationCount: Int = 0,
    public val missingPhotos: Int = 0,
    public val orphanPhotos: Int = 0,
    public val items: List<IntegrityCheckItem> = emptyList(),
    public val issues: List<IntegrityIssue> = emptyList(),
)

public object IntegrityRules {
    public fun classify(
        completed: Boolean,
        structuralOk: Boolean,
        foreignKeyViolations: Int,
        schemaVersionMatch: Boolean,
        requiredStructuresPresent: Boolean,
        missingPhotos: Int,
        orphanPhotos: Int,
    ): IntegrityState {
        if (!completed) return IntegrityState.NOT_COMPLETED
        val mandatoryFailed = !structuralOk ||
            foreignKeyViolations > 0 ||
            !schemaVersionMatch ||
            !requiredStructuresPresent
        if (mandatoryFailed) return IntegrityState.FAILED
        if (missingPhotos > 0 || orphanPhotos > 0) return IntegrityState.ATTENTION
        return IntegrityState.INTACT
    }
}
