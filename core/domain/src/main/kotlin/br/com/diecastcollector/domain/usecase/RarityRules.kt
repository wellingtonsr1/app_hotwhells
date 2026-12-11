package br.com.diecastcollector.domain.usecase

import br.com.diecastcollector.domain.error.DomainError
import br.com.diecastcollector.domain.model.RarityClassificationDraft
import br.com.diecastcollector.domain.model.RaritySourceDraft
import br.com.diecastcollector.domain.model.RarityStatus
import br.com.diecastcollector.domain.model.RarityTargetScope
import br.com.diecastcollector.domain.model.RarityType
import java.text.Normalizer

/**
 * Regras puras de raridade (data-model.md §2, §3.3, §6; RN-02–RN-09).
 *
 * Vive no domínio, sem Android, para que a mesma regra valha na tela, na importação e nos
 * testes. A única via para `CONFIRMED` é uma fonte de categoria elegível (FR-3072).
 */
public object RarityRules {

    public const val MAX_NAME_LENGTH: Int = 80
    public const val MAX_SOURCE_TITLE_LENGTH: Int = 160
    public const val MAX_EDITION_CODE_LENGTH: Int = 60
    public const val MIN_DISPUTE_NOTE_LENGTH: Int = 10
    public const val MIN_YEAR: Int = 1900
    public const val MAX_YEAR: Int = 2100

    /** Ordem de força: confirmada > contestada > informada > pendente (RN-08). */
    private val strength: Map<RarityStatus, Int> = mapOf(
        RarityStatus.CONFIRMED to 3,
        RarityStatus.DISPUTED to 2,
        RarityStatus.REPORTED to 1,
        RarityStatus.PENDING to 0,
    )

    /** Situação mais forte de uma lista; lista vazia devolve `PENDING`. */
    public fun strongest(statuses: Collection<RarityStatus>): RarityStatus =
        statuses.maxByOrNull { strength.getValue(it) } ?: RarityStatus.PENDING

    /** Compara duas situações; positivo quando a primeira é mais forte. */
    public fun compareStrength(first: RarityStatus, second: RarityStatus): Int =
        strength.getValue(first) - strength.getValue(second)

    /** Fonte capaz de confirmar a classificação (FR-3072, RN-03). */
    public fun isEligibleSource(draft: RaritySourceDraft): Boolean = draft.category.isEligible

    public fun hasEligibleSource(sources: Collection<RaritySourceDraft>): Boolean =
        sources.any(::isEligibleSource)

    /** Nome comparável: sem caixa e sem acento, para impedir tipo repetido (FR-3062). */
    public fun normalizeName(name: String): String =
        Normalizer.normalize(name.trim(), Normalizer.Form.NFD)
            .replace(Regex("\\p{Mn}+"), "")
            .lowercase()

    /** Valida e devolve o nome trimado de um tipo. */
    public fun requireValidTypeName(name: String): String {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) throw DomainError.Validation("Dê um nome ao tipo de raridade.")
        if (trimmed.length > MAX_NAME_LENGTH) {
            throw DomainError.Validation("O nome do tipo deve ter até $MAX_NAME_LENGTH caracteres.")
        }
        return trimmed
    }

    /** Tiragem oficial: inteiro positivo; ausente é desconhecido, nunca zero (FR-3068). */
    public fun requireValidQuantity(quantity: Int?): Int? {
        if (quantity != null && quantity <= 0) {
            throw DomainError.Validation("A tiragem deve ser um número maior que zero.")
        }
        return quantity
    }

    public fun requireValidYear(year: Int?): Int? {
        if (year != null && (year < MIN_YEAR || year > MAX_YEAR)) {
            throw DomainError.Validation("O ano deve ficar entre $MIN_YEAR e $MAX_YEAR.")
        }
        return year
    }

    public fun requireValidEditionCode(code: String?): String? {
        val trimmed = code?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        if (trimmed.length > MAX_EDITION_CODE_LENGTH) {
            throw DomainError.Validation(
                "O código da edição deve ter até $MAX_EDITION_CODE_LENGTH caracteres.",
            )
        }
        return trimmed
    }

    /**
     * Regras do contrato §1 antes de gravar:
     * escopo do tipo, fonte obrigatória para CONFIRMED, motivo para DISPUTED, tiragem/ano.
     */
    public fun requireValidDraft(draft: RarityClassificationDraft, type: RarityType) {
        when (type.targetScope) {
            RarityTargetScope.VARIANT -> if (draft.exemplarId != null) {
                throw DomainError.Validation(
                    "Este tipo é da variante e não pode ser ligado a um exemplar.",
                )
            }
            RarityTargetScope.EXEMPLAR -> if (draft.exemplarId == null) {
                throw DomainError.Validation("Escolha o exemplar para este tipo de raridade.")
            }
        }
        if (draft.status == RarityStatus.CONFIRMED && !hasEligibleSource(draft.sources)) {
            throw DomainError.Validation(
                "Para confirmar, registre uma fonte oficial, de distribuidor ou especializada.",
            )
        }
        if (draft.status == RarityStatus.DISPUTED &&
            draft.sources.isEmpty() &&
            (draft.notes?.trim()?.length ?: 0) < MIN_DISPUTE_NOTE_LENGTH
        ) {
            throw DomainError.Validation(
                "Para contestar, registre uma fonte ou explique o motivo em observações.",
            )
        }
        if (draft.notes != null && draft.notes.length > 2000) {
            throw DomainError.Validation("As observações devem ter até 2000 caracteres.")
        }
        draft.sources.forEach { source ->
            if (source.title.trim().isEmpty()) {
                throw DomainError.Validation("Toda fonte precisa de um título.")
            }
            if (source.title.trim().length > MAX_SOURCE_TITLE_LENGTH) {
                throw DomainError.Validation(
                    "O título da fonte deve ter até $MAX_SOURCE_TITLE_LENGTH caracteres.",
                )
            }
        }
        requireValidQuantity(draft.productionQuantity)
        requireValidYear(draft.year)
        requireValidEditionCode(draft.editionCode)
    }

    /** Situação máxima permitida depois de perder/ganhar fontes (data-model.md §6). */
    public fun settleStatus(
        requested: RarityStatus,
        sources: Collection<RaritySourceDraft>,
    ): RarityStatus = when {
        requested == RarityStatus.CONFIRMED && !hasEligibleSource(sources) -> RarityStatus.REPORTED
        requested == RarityStatus.DISPUTED && sources.isEmpty() -> RarityStatus.REPORTED
        else -> requested
    }
}
