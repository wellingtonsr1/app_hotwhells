package br.com.diecastcollector.diagnostic

import br.com.diecastcollector.data.diagnostics.CorrelationId
import br.com.diecastcollector.data.diagnostics.DiagnosticField

/** Tracker de teste: registra início, fim/falha/cancelamento sem tocar em arquivos. */
class RecordingOperationTracker : OperationTracker {

    enum class Outcome { STARTED, FINISHED, FAILED, CANCELLED }

    data class Record(
        val kind: OperationKind,
        val outcome: Outcome,
        val correlationId: String,
    )

    val records: MutableList<Record> = mutableListOf()

    override fun start(
        kind: OperationKind,
        screen: String?,
        fields: Map<DiagnosticField, String>,
    ): TrackedOperation {
        val id = CorrelationId.new()
        records += Record(kind, Outcome.STARTED, id.value)
        return object : TrackedOperation {
            override val correlationId: CorrelationId = id
            override fun finish(fields: Map<DiagnosticField, String>) {
                records += Record(kind, Outcome.FINISHED, id.value)
            }
            override fun fail(
                cause: Throwable?,
                errorCode: String?,
                fields: Map<DiagnosticField, String>,
            ) {
                records += Record(kind, Outcome.FAILED, id.value)
            }
            override fun cancel(fields: Map<DiagnosticField, String>) {
                records += Record(kind, Outcome.CANCELLED, id.value)
            }
        }
    }

    fun outcomes(kind: OperationKind): List<Outcome> =
        records.filter { it.kind == kind }.map { it.outcome }
}
