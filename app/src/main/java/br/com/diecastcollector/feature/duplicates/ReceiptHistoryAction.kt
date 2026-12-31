package br.com.diecastcollector.feature.duplicates

import br.com.diecastcollector.domain.model.AdvertisementClosure
import br.com.diecastcollector.domain.model.Negotiation
import br.com.diecastcollector.domain.model.NegotiationStatus
import br.com.diecastcollector.domain.model.NegotiationType

/** Ação contextual de comprovante no histórico da negociação (SPEC 040, ui-contract.md). */
public enum class ReceiptHistoryAction { EMIT, VIEW }

/**
 * Ação contextual por cartão: apenas negociação `CLOSED` de venda/troca.
 * `OPEN`, `RESERVED` e `CANCELLED` não mostram ação.
 */
public fun receiptHistoryAction(
    negotiation: Negotiation,
    hasReceipt: Boolean = false,
): ReceiptHistoryAction? {
    if (negotiation.status != NegotiationStatus.CLOSED) return null
    if (negotiation.type != NegotiationType.SALE && negotiation.type != NegotiationType.TRADE) {
        return null
    }
    return if (hasReceipt) ReceiptHistoryAction.VIEW else ReceiptHistoryAction.EMIT
}

/**
 * Ação contextual de comprovante no **Histórico de encerramentos** do anúncio (FR-746a).
 * Só aparece com vínculo de negociação concluída de venda/troca; vínculo inválido ou
 * inelegível não mostra ação.
 */
public fun closureReceiptAction(closure: AdvertisementClosure): ReceiptHistoryAction? {
    if (closure.negotiationId.isNullOrBlank() || !closure.receiptEligible) return null
    return if (closure.hasReceipt) ReceiptHistoryAction.VIEW else ReceiptHistoryAction.EMIT
}
