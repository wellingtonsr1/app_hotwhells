package br.com.diecastcollector.domain.repository

import br.com.diecastcollector.domain.error.DomainResult

/**
 * Tipo do registro etiquetado: o mesmo texto de `entity_type` da trilha de auditoria.
 */
public enum class LabelEntityType(public val wire: String) {
    EXEMPLAR("exemplar"),
    LOCATION("location"),
}

/**
 * Elemento etiquetado e quantas etiquetas saíram para ele.
 */
public data class LabelPrintRecord(
    val entityType: LabelEntityType,
    val entityId: String,
    val copies: Int,
)

/**
 * Registro da geração de etiquetas (FR-4045–FR-4046, D-09).
 *
 * A geração não é dado do acervo: o lote inteiro vira uma linha de `history_entry` por
 * elemento, com `source = "label"`, em transação única. Não existe log paralelo e nenhuma
 * outra tabela é escrita.
 */
public interface LabelRepository {

    public suspend fun recordPrint(records: List<LabelPrintRecord>): DomainResult<Unit>

    public companion object {
        /** Campo da trilha que marca a geração de etiquetas. */
        public const val FIELD: String = "label_printed"

        /** Origem do registro na trilha. */
        public const val SOURCE: String = "label"

        /** Faixa de cópias por elemento (FR-4016). */
        public const val MIN_COPIES: Int = 1
        public const val MAX_COPIES: Int = 50
    }
}
