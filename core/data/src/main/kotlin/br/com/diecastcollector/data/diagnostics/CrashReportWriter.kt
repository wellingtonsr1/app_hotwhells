package br.com.diecastcollector.data.diagnostics

import java.time.Instant
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Caminho síncrono da falha fatal (Spec 015, FR-3012).
 *
 * Não usa a fila do logger: quando o processo está morrendo, uma escrita assíncrona
 * perderia justamente o registro que interessa. É uma única linha, uma única tentativa.
 */
@Singleton
public class CrashReportWriter @Inject constructor(
    private val store: DiagnosticsStore,
) {

    public fun record(
        threadName: String,
        throwable: Throwable,
        correlationId: CorrelationId,
        extraFields: Map<DiagnosticField, String> = emptyMap(),
    ): Boolean {
        val fields = LinkedHashMap<DiagnosticField, String>()
        extraFields.forEach { (field, value) ->
            DiagnosticSanitizer.sanitizeField(field, value)?.let { fields[field] = it }
        }
        DiagnosticSanitizer.sanitizeField(DiagnosticField.THREAD, threadName)
            ?.let { fields[DiagnosticField.THREAD] = it }

        val entry = DiagnosticEntry(
            eventId = UUID.randomUUID().toString(),
            timestamp = Instant.now().toString(),
            level = DiagnosticLevel.FATAL,
            category = DiagnosticCategory.APP,
            origin = DiagnosticOrigin.APP,
            event = DiagnosticEvent.APP_CRASH,
            correlationId = correlationId.value,
            occurrenceId = UUID.randomUUID().toString(),
            fields = fields,
            exceptionType = DiagnosticSanitizer.sanitizeExceptionType(throwable.javaClass.name),
            message = DiagnosticSanitizer.sanitizeMessage(throwable.message),
            stack = DiagnosticSanitizer.sanitizeStack(throwable),
        )
        return store.appendSync(entry)
    }
}
