package br.com.diecastcollector.domain.usecase

import br.com.diecastcollector.domain.model.Condition
import br.com.diecastcollector.domain.model.MoneyCents
import br.com.diecastcollector.domain.model.NegotiationSnapshot
import br.com.diecastcollector.domain.model.NegotiationSnapshotItem
import br.com.diecastcollector.domain.model.NegotiationStatus
import br.com.diecastcollector.domain.model.NegotiationType
import br.com.diecastcollector.domain.model.ReceiptBlock
import br.com.diecastcollector.domain.model.ReceiptIdentity
import br.com.diecastcollector.domain.model.ReceiptItemRole
import br.com.diecastcollector.domain.model.ReceiptOptions
import br.com.diecastcollector.domain.model.ReceiptSnapshotSource
import java.time.Instant
import org.junit.Test

/** T067 — cada opção liga/desliga apenas o seu bloco (SPEC 040, FR-014/US5). */
public class ReceiptOptionsContentTest {

    private val now: Instant = Instant.parse("2026-05-01T12:00:00Z")

    @Test
    public fun `desligar fotos remove foto e placeholder`(): Unit {
        val block = itemBlock(ReceiptOptions(includePhotos = false))
        check(!block.showPhoto && block.photoPath == null && !block.photoUnavailable)
        val on = itemBlock(ReceiptOptions(includePhotos = true))
        check(on.showPhoto && on.photoPath == "receipts/photos/n1/e1.jpg" && !on.photoUnavailable)
    }

    @Test
    public fun `desligar valores remove resumo e valor estimado`(): Unit {
        val document = build(ReceiptOptions(includeValues = false))
        check(document.blocks.filterIsInstance<ReceiptBlock.SummaryLine>().isEmpty())
        val labels = document.blocks.filterIsInstance<ReceiptBlock.Item>().flatMap { it.lines }.map { it.label }
        check("Valor estimado" !in labels)
    }

    @Test
    public fun `desligar participantes remove secao`(): Unit {
        val document = build(ReceiptOptions(includeParticipants = false))
        val headings = document.blocks.filterIsInstance<ReceiptBlock.Heading>().map { it.text }
        check("Participantes" !in headings)
    }

    @Test
    public fun `desligar observacoes remove notas do item e da negociacao`(): Unit {
        val document = build(ReceiptOptions(includeNotes = false))
        val headings = document.blocks.filterIsInstance<ReceiptBlock.Heading>().map { it.text }
        check("Observações" !in headings)
        val labels = document.blocks.filterIsInstance<ReceiptBlock.Item>().flatMap { it.lines }.map { it.label }
        check("Observações" !in labels)
    }

    @Test
    public fun `desligar detalhes remove somente os campos correspondentes`(): Unit {
        val options = ReceiptOptions(
            includeManufacturerCode = false,
            includeSeries = false,
            includeScale = false,
            includeColor = false,
            includeVariant = false,
            includeCondition = false,
        )
        val block = itemBlock(options)
        val labels = block.lines.map { it.label }
        check(labels == listOf("Modelo", "Fabricante", "Quantidade", "Observações"))
        // Ligar de volta restaura todos.
        val all = itemBlock(ReceiptOptions()).lines.map { it.label }
        check(all.containsAll(listOf("Série", "Escala", "Código do fabricante", "Cor", "Variante", "Estado de conservação")))
    }

    @Test
    public fun `desligar identificacao do app remove a marca`(): Unit {
        val document = build(ReceiptOptions(includeAppBranding = false))
        check(!document.includeAppBranding)
        check(build(ReceiptOptions(includeAppBranding = true)).includeAppBranding)
    }

    private fun itemBlock(options: ReceiptOptions): ReceiptBlock.Item =
        build(options).blocks.filterIsInstance<ReceiptBlock.Item>().single()

    private fun build(options: ReceiptOptions) = ReceiptContentBuilder.build(
        snapshot = NegotiationSnapshot(
            negotiationId = "n1",
            source = ReceiptSnapshotSource.NEGOTIATION_CLOSE,
            capturedAt = now,
            negotiationType = NegotiationType.SALE,
            negotiationStatus = NegotiationStatus.CLOSED,
            startedAt = now,
            closedAt = now,
            counterparty = "Ana",
            amount = MoneyCents(10_000),
            notes = "Nota da negociação",
            items = listOf(
                NegotiationSnapshotItem(
                    id = "i1",
                    negotiationId = "n1",
                    role = ReceiptItemRole.DELIVERED,
                    sortOrder = 1,
                    exemplarId = "e1",
                    modelName = "Twin Mill",
                    manufacturerName = "Mattel",
                    seriesName = "Mainline",
                    scale = "1:64",
                    manufacturerCode = "HW-1",
                    colorName = "Azul",
                    variantName = "Azul 2020",
                    condition = Condition.LOOSE,
                    notes = "Nota do item",
                    photoSnapshotPath = "receipts/photos/n1/e1.jpg",
                ),
            ),
        ),
        options = options,
        identity = ReceiptIdentity(displayName = "João"),
        displayCode = "CP-A1B2C3D4E5F6",
        revisionNumber = 1,
    )
}
