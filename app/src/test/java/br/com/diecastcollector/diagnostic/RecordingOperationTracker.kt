package br.com.diecastcollector.diagnostic

import br.com.diecastcollector.data.diagnostics.CorrelationId
import br.com.diecastcollector.data.diagnostics.DiagnosticField
import java.util.concurrent.atomic.AtomicBoolean

/** Tracker de teste: registra início, fim/falha/cancelamento sem tocar em arquivos. */
class RecordingOperationTracker : OperationTracker {

    enum class Outcome { STARTED, FINISHED, FAILED, CANCELLED }

    data class Record(
        val kind: OperationKind,
        val outcome: Outcome,
        val correlationId: String,
        val fields: Map<DiagnosticField, String> = emptyMap(),
    )

    val records: MutableList<Record> = mutableListOf()

    override fun start(
        kind: OperationKind,
        screen: String?,
        fields: Map<DiagnosticField, String>,
    ): TrackedOperation {
        val id = CorrelationId.new()
        val closed = AtomicBoolean(false)
        records += Record(kind, Outcome.STARTED, id.value, fields)
        return object : TrackedOperation {
            override val correlationId: CorrelationId = id
            override fun finish(fields: Map<DiagnosticField, String>) {
                if (closed.compareAndSet(false, true)) {
                    records += Record(kind, Outcome.FINISHED, id.value, fields)
                }
            }
            override fun fail(
                cause: Throwable?,
                errorCode: String?,
                fields: Map<DiagnosticField, String>,
            ) {
                if (closed.compareAndSet(false, true)) {
                    val detail = if (errorCode == null) fields else fields + mapOf(DiagnosticField.ERROR_CODE to errorCode)
                    records += Record(kind, Outcome.FAILED, id.value, detail)
                }
            }
            override fun cancel(fields: Map<DiagnosticField, String>) {
                if (closed.compareAndSet(false, true)) {
                    records += Record(kind, Outcome.CANCELLED, id.value, fields)
                }
            }
        }
    }

    fun outcomes(kind: OperationKind): List<Outcome> =
        records.filter { it.kind == kind }.map { it.outcome }
}
