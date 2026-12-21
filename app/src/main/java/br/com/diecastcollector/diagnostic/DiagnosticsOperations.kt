package br.com.diecastcollector.diagnostic

import br.com.diecastcollector.data.diagnostics.CorrelationId
import br.com.diecastcollector.data.diagnostics.DiagnosticCategory
import br.com.diecastcollector.data.diagnostics.DiagnosticEvent
import br.com.diecastcollector.data.diagnostics.DiagnosticField
import br.com.diecastcollector.data.diagnostics.DiagnosticLevel
import br.com.diecastcollector.data.diagnostics.DiagnosticsCorrelation
import br.com.diecastcollector.data.diagnostics.DiagnosticsLogger
import java.util.UUID
import java.util.concurrent.atomic.AtomicBoolean
import javax.inject.Inject
import javax.inject.Singleton

/** Operações de usuário que recebem correlação (Spec 015, US3). */
public enum class OperationKind(
    public val operation: String,
    public val category: DiagnosticCategory,
    public val startEvent: DiagnosticEvent,
    public val finishEvent: DiagnosticEvent,
    public val failureEvent: DiagnosticEvent,
    public val failureLevel: DiagnosticLevel = DiagnosticLevel.ERROR,
) {
    IMPORT(
        operation = "import",
        category = DiagnosticCategory.IMPORT,
        startEvent = DiagnosticEvent.IMPORT_STARTED,
        finishEvent = DiagnosticEvent.IMPORT_FINISHED,
        failureEvent = DiagnosticEvent.IMPORT_FAILED,
    ),
    BACKUP(
        operation = "backup",
        category = DiagnosticCategory.BACKUP,
        startEvent = DiagnosticEvent.BACKUP_STARTED,
        finishEvent = DiagnosticEvent.OPERATION_FINISHED,
        failureEvent = DiagnosticEvent.BACKUP_FAILED,
    ),
    RESTORE(
        operation = "restore",
        category = DiagnosticCategory.BACKUP,
        startEvent = DiagnosticEvent.RESTORE_STARTED,
        finishEvent = DiagnosticEvent.OPERATION_FINISHED,
        failureEvent = DiagnosticEvent.RESTORE_FAILED,
    ),
    INSPECT(
        operation = "restore_inspect",
        category = DiagnosticCategory.BACKUP,
        startEvent = DiagnosticEvent.RESTORE_STARTED,
        finishEvent = DiagnosticEvent.OPERATION_FINISHED,
        failureEvent = DiagnosticEvent.RESTORE_FAILED,
    ),
    DATA_DELETE(
        operation = "delete_all",
        category = DiagnosticCategory.DATA,
        startEvent = DiagnosticEvent.DATA_DELETE_STARTED,
        finishEvent = DiagnosticEvent.OPERATION_FINISHED,
        failureEvent = DiagnosticEvent.DATA_DELETE_FAILED,
    ),
    CATALOG_SAVE(
        operation = "catalog_save",
        category = DiagnosticCategory.APP,
        startEvent = DiagnosticEvent.OPERATION_STARTED,
        finishEvent = DiagnosticEvent.OPERATION_FINISHED,
        failureEvent = DiagnosticEvent.OPERATION_FAILED,
    ),
    RECOGNITION(
        operation = "recognition",
        category = DiagnosticCategory.RECOGNITION,
        startEvent = DiagnosticEvent.OPERATION_STARTED,
        finishEvent = DiagnosticEvent.OPERATION_FINISHED,
        failureEvent = DiagnosticEvent.RECOGNITION_FAILED,
        failureLevel = DiagnosticLevel.WARN,
    ),
    INTEGRITY(
        operation = "integrity_check",
        category = DiagnosticCategory.DATA,
        startEvent = DiagnosticEvent.INTEGRITY_CHECK_STARTED,
        finishEvent = DiagnosticEvent.INTEGRITY_CHECK_FINISHED,
        failureEvent = DiagnosticEvent.INTEGRITY_CHECK_FAILED,
    ),
}

/** Borda injetável para que os testes não dependam de arquivos de diagnóstico. */
public interface OperationTracker {
    public fun start(
        kind: OperationKind,
        screen: String? = null,
        fields: Map<DiagnosticField, String> = emptyMap(),
    ): TrackedOperation
}

/** Uma operação correlacionada; `finish`, `fail` e `cancel` são idempotentes. */
public interface TrackedOperation {
    public val correlationId: CorrelationId
    public fun finish(fields: Map<DiagnosticField, String> = emptyMap())

    /** Conclusão com nível explícito (ex.: aviso na verificação de integridade). */
    public fun finishWarn(fields: Map<DiagnosticField, String> = emptyMap()) {
        finish(fields)
    }
    public fun fail(
        cause: Throwable? = null,
        errorCode: String? = null,
        fields: Map<DiagnosticField, String> = emptyMap(),
    )
    public fun cancel(fields: Map<DiagnosticField, String> = emptyMap())
    public fun close(): Unit = finish()
}

@Singleton
public class DefaultOperationTracker @Inject constructor(
    private val logger: DiagnosticsLogger,
) : OperationTracker {

    override fun start(
        kind: OperationKind,
        screen: String?,
        fields: Map<DiagnosticField, String>,
    ): TrackedOperation = Tracked(kind, screen, fields, logger)
}

private class Tracked(
    private val kind: OperationKind,
    screen: String?,
    fields: Map<DiagnosticField, String>,
    private val logger: DiagnosticsLogger,
) : TrackedOperation {

    private val scope = DiagnosticsCorrelation.start()
    private val done = AtomicBoolean(false)
    private val baseFields: Map<DiagnosticField, String> = buildMap {
        put(DiagnosticField.OPERATION, kind.operation)
        screen?.let { put(DiagnosticField.SCREEN, it) }
        putAll(fields)
    }

    override val correlationId: CorrelationId get() = scope.id

    init {
        logger.log(
            level = DiagnosticLevel.INFO,
            category = kind.category,
            event = kind.startEvent,
            correlationId = scope.id,
            fields = baseFields,
        )
    }

    override fun finish(fields: Map<DiagnosticField, String>) {
        complete(
            event = kind.finishEvent,
            level = DiagnosticLevel.INFO,
            fields = mapOf(DiagnosticField.STATUS to "success") + fields,
        )
    }

    override fun finishWarn(fields: Map<DiagnosticField, String>) {
        complete(
            event = kind.finishEvent,
            level = DiagnosticLevel.WARN,
            fields = mapOf(DiagnosticField.STATUS to "success") + fields,
        )
    }

    override fun fail(
        cause: Throwable?,
        errorCode: String?,
        fields: Map<DiagnosticField, String>,
    ) {
        complete(
            event = kind.failureEvent,
            level = kind.failureLevel,
            fields = buildMap {
                putAll(fields)
                put(DiagnosticField.STATUS, "failure")
                errorCode?.let { put(DiagnosticField.ERROR_CODE, it) }
            },
            cause = cause,
            occurrenceId = UUID.randomUUID().toString(),
        )
    }

    override fun cancel(fields: Map<DiagnosticField, String>) {
        complete(
            event = kind.finishEvent,
            level = DiagnosticLevel.INFO,
            fields = fields + mapOf(DiagnosticField.STATUS to "cancelled"),
        )
    }

    override fun close() {
        if (!done.get()) finish()
        scope.close()
    }

    private fun complete(
        event: DiagnosticEvent,
        level: DiagnosticLevel,
        fields: Map<DiagnosticField, String>,
        cause: Throwable? = null,
        occurrenceId: String? = null,
    ) {
        if (!done.compareAndSet(false, true)) {
            scope.close()
            return
        }
        try {
            logger.log(
                level = level,
                category = kind.category,
                event = event,
                correlationId = scope.id,
                occurrenceId = occurrenceId,
                fields = baseFields + fields,
                cause = cause,
            )
        } finally {
            scope.close()
        }
    }
}

/** Implementação segura para testes e previews; não escreve nada. */
public object NoopOperationTracker : OperationTracker {
    override fun start(
        kind: OperationKind,
        screen: String?,
        fields: Map<DiagnosticField, String>,
    ): TrackedOperation = object : TrackedOperation {
        override val correlationId: CorrelationId = CorrelationId.new()
        override fun finish(fields: Map<DiagnosticField, String>) = Unit

        override fun finishWarn(fields: Map<DiagnosticField, String>) = Unit
        override fun fail(
            cause: Throwable?,
            errorCode: String?,
            fields: Map<DiagnosticField, String>,
        ) = Unit
        override fun cancel(fields: Map<DiagnosticField, String>) = Unit
    }
}
