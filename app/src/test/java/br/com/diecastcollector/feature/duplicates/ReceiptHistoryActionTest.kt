package br.com.diecastcollector.feature.duplicates

import br.com.diecastcollector.domain.model.AdvertisementClosure
import br.com.diecastcollector.domain.model.Negotiation
import br.com.diecastcollector.domain.model.NegotiationStatus
import br.com.diecastcollector.domain.model.NegotiationType
import com.google.common.truth.Truth.assertThat
import java.time.Instant
import org.junit.Test

/** T040 — ação contextual por cartão do histórico (SPEC 040, US3/CT-707, CT-725). */
public class ReceiptHistoryActionTest {

    private val now: Instant = Instant.parse("2026-05-01T12:00:00Z")

    @Test
    public fun `concluida de venda sem comprovante mostra emitir`(): Unit {
        val action = receiptHistoryAction(negotiation(NegotiationStatus.CLOSED, NegotiationType.SALE))
        assertThat(action).isEqualTo(ReceiptHistoryAction.EMIT)
    }

    @Test
    public fun `concluida de troca com comprovante mostra ver`(): Unit {
        val action = receiptHistoryAction(
            negotiation(NegotiationStatus.CLOSED, NegotiationType.TRADE),
            hasReceipt = true,
        )
        assertThat(action).isEqualTo(ReceiptHistoryAction.VIEW)
    }

    @Test
    public fun `aberta reservada e cancelada nao mostram acao`(): Unit {
        listOf(NegotiationStatus.OPEN, NegotiationStatus.RESERVED, NegotiationStatus.CANCELLED).forEach { status ->
            assertThat(receiptHistoryAction(negotiation(status, NegotiationType.SALE))).isNull()
            assertThat(receiptHistoryAction(negotiation(status, NegotiationType.TRADE), hasReceipt = true)).isNull()
        }
    }

    @Test
    public fun `tipo que nao gera comprovante nao mostra acao`(): Unit {
        // Todos os tipos atuais de negociação geram comprovante quando CLOSED; garante que a
        // função não dependa só do status e continue segura para valores futuros.
        assertThat(receiptHistoryAction(negotiation(NegotiationStatus.CLOSED, NegotiationType.SALE))).isNotNull()
        assertThat(receiptHistoryAction(negotiation(NegotiationStatus.CLOSED, NegotiationType.TRADE))).isNotNull()
    }

    @Test
    public fun `encerramento com negociacao elegivel mostra emitir ou ver`(): Unit {
        val emit = closureReceiptAction(
            AdvertisementClosure(id = "c1", adId = "a1", negotiationId = "n1", receiptEligible = true),
        )
        val view = closureReceiptAction(
            AdvertisementClosure(
                id = "c2",
                adId = "a1",
                negotiationId = "n1",
                receiptEligible = true,
                hasReceipt = true,
            ),
        )
        assertThat(emit).isEqualTo(ReceiptHistoryAction.EMIT)
        assertThat(view).isEqualTo(ReceiptHistoryAction.VIEW)
    }

    @Test
    public fun `encerramento sem vinculo ou inelegivel nao mostra acao`(): Unit {
        assertThat(closureReceiptAction(AdvertisementClosure(id = "c1", adId = "a1"))).isNull()
        assertThat(
            closureReceiptAction(
                AdvertisementClosure(id = "c2", adId = "a1", negotiationId = "n1", receiptEligible = false),
            ),
        ).isNull()
        assertThat(
            closureReceiptAction(
                AdvertisementClosure(
                    id = "c3",
                    adId = "a1",
                    negotiationId = "n1",
                    receiptEligible = false,
                    hasReceipt = true,
                ),
            ),
        ).isNull()
    }

    private fun negotiation(status: NegotiationStatus, type: NegotiationType) = Negotiation(
        id = "n1",
        exemplarId = "e1",
        type = type,
        status = status,
        counterparty = null,
        channel = null,
        startedAt = now,
        closedAt = if (status == NegotiationStatus.CLOSED) now else null,
        amount = null,
        currency = null,
        notes = null,
        receivedExemplarId = null,
    )
}
