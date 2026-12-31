package br.com.diecastcollector.domain.usecase

import br.com.diecastcollector.domain.model.Condition
import br.com.diecastcollector.domain.model.IsoDate
import br.com.diecastcollector.domain.model.MoneyCents
import br.com.diecastcollector.domain.model.NegotiationSnapshot
import br.com.diecastcollector.domain.model.NegotiationSnapshotItem
import br.com.diecastcollector.domain.model.NegotiationStatus
import br.com.diecastcollector.domain.model.NegotiationType
import br.com.diecastcollector.domain.model.ReceiptBlock
import br.com.diecastcollector.domain.model.ReceiptDocument
import br.com.diecastcollector.domain.model.ReceiptIdentity
import br.com.diecastcollector.domain.model.ReceiptItemRole
import br.com.diecastcollector.domain.model.ReceiptOptions
import br.com.diecastcollector.domain.model.ReceiptSnapshotSource
import com.google.common.truth.Truth.assertThat
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import org.junit.Test

/** T035 — conteúdo da troca (SPEC 040, US2): seções, estimativas, diferença, valor informado. */
public class ReceiptTradeContentTest {

    private val now: Instant = Instant.parse("2026-05-01T15:30:00Z")
    private val zone: ZoneOffset = ZoneOffset.UTC

    @Test
    public fun `troca tem duas secoes e resumo de estimativas`(): Unit {
        val document = build()

        assertThat(document.subtitle).isEqualTo(ReceiptDocument.SUBTITLE_TRADE)
        val headings = document.blocks.filterIsInstance<ReceiptBlock.Heading>().map { it.text }
        assertThat(headings).containsAtLeast("Miniaturas entregues", "Miniaturas recebidas", "Participantes", "Observações").inOrder()

        val summaries = document.blocks.filterIsInstance<ReceiptBlock.SummaryLine>()
        assertThat(summaries.map { it.label to it.value }).containsExactly(
            "Valor estimado — entregues" to "R$ 100,00",
            "Valor estimado — recebidas" to "R$ 60,00",
            "Diferença estimada" to "R$ 40,00 a mais nas entregues",
            "Valor informado na negociação" to "R$ 20,00",
        ).inOrder()
        assertThat(summaries.last().note).isEqualTo("Complemento informado")
        assertThat(summaries.last().emphasized).isTrue()
        assertThat(summaries.dropLast(1).none { it.emphasized }).isTrue()
    }

    @Test
    public fun `estimativa vem com valor e data da avaliacao`(): Unit {
        val document = build()
        val items = document.blocks.filterIsInstance<ReceiptBlock.Item>()
        assertThat(items).hasSize(2)
        val delivered = items.first().lines.first { it.label == "Valor estimado" }.value
        assertThat(delivered).isEqualTo("R$ 100,00 (avaliação de 10/04/2026)")
        val received = items.last().lines.first { it.label == "Valor estimado" }.value
        assertThat(received).isEqualTo("R$ 60,00 (avaliação de 11/04/2026)")
    }

    @Test
    public fun `diferenca invertida aparece a mais nas recebidas`(): Unit {
        val document = build(
            deliveredEstimate = MoneyCents(10_000),
            receivedEstimate = MoneyCents(13_000),
        )
        val diff = document.blocks.filterIsInstance<ReceiptBlock.SummaryLine>()
            .first { it.label == "Diferença estimada" }
        assertThat(diff.value).isEqualTo("R$ 30,00 a mais nas recebidas")
    }

    @Test
    public fun `diferenca zero mostra valor zero`(): Unit {
        val document = build(
            deliveredEstimate = MoneyCents(10_000),
            receivedEstimate = MoneyCents(10_000),
        )
        val diff = document.blocks.filterIsInstance<ReceiptBlock.SummaryLine>()
            .first { it.label == "Diferença estimada" }
        assertThat(diff.value).isEqualTo("R$ 0,00")
    }

    @Test
    public fun `sem estimativas e sem valor informado nao ha resumo de valores`(): Unit {
        val document = build(
            deliveredEstimate = null,
            receivedEstimate = null,
            amount = null,
        )
        assertThat(document.blocks.filterIsInstance<ReceiptBlock.SummaryLine>()).isEmpty()
    }

    @Test
    public fun `sem item recebido mostra texto explicativo na secao recebidas`(): Unit {
        val document = build(receivedEstimate = null, receivedName = null)
        val headings = document.blocks.filterIsInstance<ReceiptBlock.Heading>().map { it.text }
        val receivedIndex = headings.indexOf("Miniaturas recebidas")
        assertThat(headings[receivedIndex + 1]).isEqualTo("Participantes")
        assertThat(document.blocks.filterIsInstance<ReceiptBlock.Paragraph>().map { it.text })
            .contains("Nenhum exemplar recebido informado.")
    }

    @Test
    public fun `troca nao afirma pagamento nem dados internos`(): Unit {
        val text = build().let { document ->
            buildString {
                document.blocks.forEach { block ->
                    when (block) {
                        is ReceiptBlock.Heading -> appendLine(block.text)
                        is ReceiptBlock.Paragraph -> appendLine(block.text)
                        is ReceiptBlock.Notice -> appendLine(block.text)
                        is ReceiptBlock.FieldLine -> appendLine("${block.field.label}: ${block.field.value}")
                        is ReceiptBlock.SummaryLine -> appendLine("${block.label}: ${block.value}")
                        is ReceiptBlock.Item -> block.lines.forEach { appendLine("${it.label}: ${it.value}") }
                    }
                }
            }
        }
        assertThat(text).doesNotContain("pago")
        assertThat(text).doesNotContain("PIX")
        assertThat(text).doesNotContain("neg-trade")
        assertThat(document_identityBlank()).isTrue()
    }

    private fun document_identityBlank(): Boolean =
        build().identity == ReceiptIdentity(displayName = "João", collectionName = null, alias = null)

    private fun build(
        deliveredEstimate: MoneyCents? = MoneyCents(10_000),
        receivedEstimate: MoneyCents? = MoneyCents(6_000),
        receivedName: String? = "Bone Shaker",
        amount: MoneyCents? = MoneyCents(2_000),
    ): ReceiptDocument {
        val delivered = NegotiationSnapshotItem(
            id = "d1",
            negotiationId = "neg-trade",
            role = ReceiptItemRole.DELIVERED,
            sortOrder = 1,
            exemplarId = "e1",
            modelName = "Twin Mill",
            condition = Condition.LOOSE,
            estimatedValue = deliveredEstimate,
            estimatedValueDate = deliveredEstimate?.let { IsoDate(LocalDate.of(2026, 4, 10)) },
        )
        val received = NegotiationSnapshotItem(
            id = "r1",
            negotiationId = "neg-trade",
            role = ReceiptItemRole.RECEIVED,
            sortOrder = 1,
            exemplarId = if (receivedName != null) "e2" else null,
            modelName = receivedName,
            condition = if (receivedName != null) Condition.SEALED else null,
            estimatedValue = receivedEstimate,
            estimatedValueDate = receivedEstimate?.let { IsoDate(LocalDate.of(2026, 4, 11)) },
        )
        return ReceiptContentBuilder.build(
            snapshot = NegotiationSnapshot(
                negotiationId = "neg-trade",
                source = ReceiptSnapshotSource.NEGOTIATION_CLOSE,
                capturedAt = now,
                negotiationType = NegotiationType.TRADE,
                negotiationStatus = NegotiationStatus.CLOSED,
                startedAt = now,
                closedAt = now,
                counterparty = "Ana",
                amount = amount,
                notes = "Troca combinada.",
                deliveredExemplarId = "e1",
                receivedExemplarId = if (receivedName != null) "e2" else null,
                items = if (receivedName != null) listOf(delivered, received) else listOf(delivered),
            ),
            options = ReceiptOptions(includeParticipants = true),
            identity = ReceiptIdentity(displayName = "João"),
            displayCode = "CP-A1B2C3D4E5F6",
            revisionNumber = 1,
            zone = zone,
        )
    }
}
