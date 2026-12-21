package br.com.diecastcollector.data.diagnostics

import android.util.Log
import java.time.Instant
import java.util.UUID
import java.util.concurrent.atomic.AtomicLong
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.launch

/**
 * API de log estruturado (Spec 015, RF-01).
 *
 * Não existe sobrecarga de texto livre: os campos vêm da allowlist e a mensagem/stack só
 * podem vir de uma exceção sanitizada. A thread chamadora nunca espera I/O.
 */
@Singleton
public class DiagnosticsLogger @Inject constructor(
    private val store: DiagnosticsStore,
) {

    private sealed interface Message {
        data class Entry(val entry: DiagnosticEntry) : Message
        data class Barrier(val done: CompletableDeferred<Unit>) : Message
    }

    private val channel = Channel<Message>(capacity = 256)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val dropped = AtomicLong(0)

    init {
        scope.launch {
            for (message in channel) {
                when (message) {
                    is Message.Entry -> store.append(message.entry)
                    is Message.Barrier -> message.done.complete(Unit)
                }
            }
        }
    }

    public fun log(
        level: DiagnosticLevel,
        category: DiagnosticCategory,
        event: DiagnosticEvent,
        correlationId: CorrelationId,
        occurrenceId: String? = null,
        origin: DiagnosticOrigin = DiagnosticOrigin.APP,
        fields: Map<DiagnosticField, String> = emptyMap(),
        cause: Throwable? = null,
    ) {
        val sanitized = LinkedHashMap<DiagnosticField, String>()
        val rejected = LinkedHashSet<DiagnosticField>()
        fields.forEach { (field, value) ->
            val clean = DiagnosticSanitizer.sanitizeField(field, value)
            if (clean == null) rejected += field else sanitized[field] = clean
        }

        rejected.forEach { field ->
            enqueue(
                DiagnosticEntry(
                    eventId = UUID.randomUUID().toString(),
                    timestamp = Instant.now().toString(),
                    level = DiagnosticLevel.WARN,
                    category = DiagnosticCategory.DIAGNOSTICS,
                    origin = DiagnosticOrigin.CORE_DATA,
                    event = DiagnosticEvent.DIAGNOSTICS_FIELD_REJECTED,
                    correlationId = correlationId.value,
                    fields = mapOf(DiagnosticField.FIELD to field.key),
                ),
            )
        }

        val droppedNow = dropped.getAndSet(0)
        if (droppedNow > 0) {
            sanitized[DiagnosticField.DROPPED_COUNT] = droppedNow.toString()
        }

        enqueue(
            DiagnosticEntry(
                eventId = UUID.randomUUID().toString(),
                timestamp = Instant.now().toString(),
                level = level,
                category = category,
                origin = origin,
                event = event,
                correlationId = correlationId.value,
                occurrenceId = occurrenceId,
                fields = sanitized,
                exceptionType = cause?.let { DiagnosticSanitizer.sanitizeExceptionType(it.javaClass.name) },
                message = cause?.let { DiagnosticSanitizer.sanitizeMessage(it.message) },
                stack = cause?.let { DiagnosticSanitizer.sanitizeStack(it) },
            ),
        )
    }

    public fun debug(
        event: DiagnosticEvent,
        correlationId: CorrelationId,
        origin: DiagnosticOrigin = DiagnosticOrigin.APP,
        fields: Map<DiagnosticField, String> = emptyMap(),
    ): Unit = log(DiagnosticLevel.DEBUG, categoryOf(event), event, correlationId, origin = origin, fields = fields)

    public fun info(
        event: DiagnosticEvent,
        correlationId: CorrelationId,
        origin: DiagnosticOrigin = DiagnosticOrigin.APP,
        fields: Map<DiagnosticField, String> = emptyMap(),
    ): Unit = log(DiagnosticLevel.INFO, categoryOf(event), event, correlationId, origin = origin, fields = fields)

    public fun warn(
        event: DiagnosticEvent,
        correlationId: CorrelationId,
        occurrenceId: String? = null,
        origin: DiagnosticOrigin = DiagnosticOrigin.APP,
        fields: Map<DiagnosticField, String> = emptyMap(),
        cause: Throwable? = null,
    ): Unit = log(
        DiagnosticLevel.WARN,
        categoryOf(event),
        event,
        correlationId,
        occurrenceId = occurrenceId,
        origin = origin,
        fields = fields,
        cause = cause,
    )

    public fun error(
        event: DiagnosticEvent,
        correlationId: CorrelationId,
        occurrenceId: String? = null,
        origin: DiagnosticOrigin = DiagnosticOrigin.APP,
        fields: Map<DiagnosticField, String> = emptyMap(),
        cause: Throwable? = null,
    ): Unit = log(
        DiagnosticLevel.ERROR,
        categoryOf(event),
        event,
        correlationId,
        occurrenceId = occurrenceId,
        origin = origin,
        fields = fields,
        cause = cause,
    )

    public fun fatal(
        event: DiagnosticEvent,
        correlationId: CorrelationId,
        occurrenceId: String? = null,
        origin: DiagnosticOrigin = DiagnosticOrigin.APP,
        fields: Map<DiagnosticField, String> = emptyMap(),
        cause: Throwable? = null,
    ): Unit = log(
        DiagnosticLevel.FATAL,
        categoryOf(event),
        event,
        correlationId,
        occurrenceId = occurrenceId,
        origin = origin,
        fields = fields,
        cause = cause,
    )

    /** Espera a fila drenar; usado nos testes e no fechamento de sessão. */
    public suspend fun flush() {
        val done = CompletableDeferred<Unit>()
        channel.send(Message.Barrier(done))
        done.await()
    }

    public fun close() {
        channel.close()
        scope.cancel()
    }

    private fun enqueue(entry: DiagnosticEntry) {
        if (channel.trySend(Message.Entry(entry)).isFailure) {
            dropped.incrementAndGet()
            Log.w(TAG, "Fila de diagnóstico cheia; evento descartado.")
        }
    }

    private fun categoryOf(event: DiagnosticEvent): DiagnosticCategory = when (event) {
        DiagnosticEvent.IMPORT_STARTED,
        DiagnosticEvent.IMPORT_FAILED,
        DiagnosticEvent.IMPORT_FINISHED,
        -> DiagnosticCategory.IMPORT

        DiagnosticEvent.BACKUP_STARTED,
        DiagnosticEvent.BACKUP_FAILED,
        DiagnosticEvent.RESTORE_STARTED,
        DiagnosticEvent.RESTORE_FAILED,
        -> DiagnosticCategory.BACKUP

        DiagnosticEvent.DATA_DELETE_STARTED,
        DiagnosticEvent.DATA_DELETE_FAILED,
        DiagnosticEvent.INTEGRITY_CHECK_STARTED,
        DiagnosticEvent.INTEGRITY_CHECK_FINISHED,
        DiagnosticEvent.INTEGRITY_CHECK_FAILED,
        -> DiagnosticCategory.DATA

        DiagnosticEvent.RECOGNITION_FAILED -> DiagnosticCategory.RECOGNITION

        DiagnosticEvent.DIAGNOSTICS_FIELD_REJECTED,
        DiagnosticEvent.DIAGNOSTICS_DROPPED,
        DiagnosticEvent.DIAGNOSTICS_WRITE_FAILED,
        DiagnosticEvent.EXPORT_STARTED,
        DiagnosticEvent.EXPORT_SUCCEEDED,
        DiagnosticEvent.EXPORT_FAILED,
        -> DiagnosticCategory.DIAGNOSTICS

        else -> DiagnosticCategory.APP
    }

    private companion object {
        private const val TAG = "DiecastDiagnostics"
    }
}
