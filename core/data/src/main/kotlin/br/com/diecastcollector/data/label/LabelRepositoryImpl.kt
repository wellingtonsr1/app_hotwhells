package br.com.diecastcollector.data.label

import br.com.diecastcollector.data.db.AuditLogWriter
import br.com.diecastcollector.data.db.PendingAuditEntry
import br.com.diecastcollector.data.db.TransactionRunner
import br.com.diecastcollector.domain.error.DomainError
import br.com.diecastcollector.domain.error.DomainResult
import br.com.diecastcollector.domain.repository.LabelPrintRecord
import br.com.diecastcollector.domain.repository.LabelRepository
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Histórico da geração de etiquetas (T042, FR-4045–FR-4046, D-09).
 *
 * O lote inteiro é uma transação: ou todas as linhas entram, ou nenhuma entra. A trilha é a
 * mesma de todas as escritas do app (`history_entry`), com `source = "label"`; nenhuma tabela
 * do acervo é tocada, porque gerar etiqueta não muda o acervo (NFR-4010).
 */
@Singleton
public class LabelRepositoryImpl @Inject constructor(
    private val transactions: TransactionRunner,
    private val auditLogWriter: AuditLogWriter,
) : LabelRepository {

    override suspend fun recordPrint(records: List<LabelPrintRecord>): DomainResult<Unit> {
        if (records.isEmpty()) return Result.success(Unit)

        // Valida o lote antes de abrir a transação: um item inválido recusa o lote todo.
        records.firstOrNull { !it.isValid() }?.let { invalido ->
            return Result.failure(
                DomainError.Validation(
                    "Quantidade de etiquetas fora da faixa para ${invalido.entityId}.",
                ),
            )
        }

        return try {
            transactions.inTransaction {
                auditLogWriter.recordAll(
                    records.map { registro ->
                        PendingAuditEntry(
                            entityType = registro.entityType.wire,
                            entityId = registro.entityId,
                            field = LabelRepository.FIELD,
                            oldValue = null,
                            newValue = registro.copies.toString(),
                            source = LabelRepository.SOURCE,
                        )
                    },
                )
            }
            Result.success(Unit)
        } catch (error: Throwable) {
            Result.failure(
                DomainError.Storage(error.message ?: "Falha ao registrar a geração de etiquetas."),
            )
        }
    }

    private fun LabelPrintRecord.isValid(): Boolean =
        entityId.isNotBlank() && copies in LabelRepository.MIN_COPIES..LabelRepository.MAX_COPIES
}
