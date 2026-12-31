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
import br.com.diecastcollector.domain.model.ReceiptDrawOp
import br.com.diecastcollector.domain.model.ReceiptIdentity
import br.com.diecastcollector.domain.model.ReceiptItemRole
import br.com.diecastcollector.domain.model.ReceiptOptions
import br.com.diecastcollector.domain.model.ReceiptSnapshotSource
import com.google.common.truth.Truth.assertThat
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import org.junit.Test

/** T020 — conteúdo da venda (SPEC 040, US1/US3): disclamer, aviso de legado, sem dados proibidos. */
public class ReceiptContentBuilderTest {

    private val now: Instant = Instant.parse("2026-05-01T15:30:00Z")
    private val zone: ZoneOffset = ZoneOffset.UTC

    @Test
    public fun `venda gera titulo, subtitulo, data, item e valor registrado`(): Unit {
        val document = ReceiptContentBuilder.build(
            snapshot = sale(),
            options = ReceiptOptions(),
            identity = ReceiptIdentity(displayName = "João", collectionName = "Coleção Hot Wheels", alias = "joao"),
            displayCode = "CP-A1B2C3D4E5F6",
            revisionNumber = 1,
            zone = zone,
        )

        assertThat(document.title).isEqualTo(ReceiptDocument.TITLE)
        assertThat(document.subtitle).isEqualTo(ReceiptDocument.SUBTITLE_SALE)
        assertThat(document.dateTimeText).isEqualTo("01/05/2026 15:20")
        assertThat(document.displayCode).isEqualTo("CP-A1B2C3D4E5F6")
        assertThat(document.revisionNumber).isEqualTo(1)
        assertThat(document.disclaimer).isEqualTo(ReceiptDocument.DISCLAIMER)
        assertThat(document.disclaimer).contains("Não substitui documento fiscal")
        assertThat(document.legacyNotice).isNull()
        assertThat(document.identity.displayName).isEqualTo("João")
        assertThat(document.blocks.first()).isEqualTo(ReceiptBlock.Heading("Miniaturas vendidas"))
        val item = document.blocks.filterIsInstance<ReceiptBlock.Item>().single()
        assertThat(item.lines.map { it.label }).containsExactly(
            "Modelo", "Fabricante", "Série", "Escala", "Código do fabricante",
            "Cor", "Variante", "Estado de conservação", "Quantidade", "Observações",
        )
        assertThat(item.lines.first { it.label == "Modelo" }.value).isEqualTo("Twin Mill")
        assertThat(item.lines.first { it.label == "Estado de conservação" }.value).isEqualTo("Solto")
        val amount = document.blocks.filterIsInstance<ReceiptBlock.SummaryLine>().single()
        assertThat(amount.label).isEqualTo("Valor registrado da negociação")
        assertThat(amount.value).isEqualTo("R$ 120,00")
        assertThat(amount.emphasized).isTrue()
    }

    @Test
    public fun `venda nao exibe participantes por padrao e exibe ao ligar`(): Unit {
        val hidden = ReceiptContentBuilder.build(
            snapshot = sale(),
            options = ReceiptOptions(includeParticipants = false),
            identity = ReceiptIdentity(displayName = "João"),
            displayCode = "CP-A1B2C3D4E5F6",
            revisionNumber = 1,
            zone = zone,
        )
        assertThat(hidden.blocks.filterIsInstance<ReceiptBlock.Heading>().map { it.text })
            .doesNotContain("Participantes")
        assertThat(hidden.blocks.filterIsInstance<ReceiptBlock.FieldLine>().map { it.field.value })
            .doesNotContain("Ana")

        val shown = ReceiptContentBuilder.build(
            snapshot = sale(),
            options = ReceiptOptions(includeParticipants = true),
            identity = ReceiptIdentity(displayName = "João"),
            displayCode = "CP-A1B2C3D4E5F6",
            revisionNumber = 1,
            zone = zone,
        )
        assertThat(shown.blocks.filterIsInstance<ReceiptBlock.Heading>().map { it.text })
            .contains("Participantes")
        assertThat(shown.blocks.filterIsInstance<ReceiptBlock.FieldLine>().map { it.field.value })
            .contains("Ana")
        assertThat(shown.blocks.filterIsInstance<ReceiptBlock.FieldLine>().map { it.field.label to it.field.value })
            .containsAtLeast("Vendedor" to "João", "Comprador" to "Ana")
    }

    @Test
    public fun `nota de legado aparece apenas para snapshot legado`(): Unit {
        val legacy = ReceiptContentBuilder.build(
            snapshot = sale().copy(source = ReceiptSnapshotSource.LEGACY_AT_EMISSION),
            options = ReceiptOptions(),
            identity = ReceiptIdentity(),
            displayCode = "CP-A1B2C3D4E5F6",
            revisionNumber = 1,
            zone = zone,
        )
        assertThat(legacy.legacyNotice).isEqualTo(ReceiptDocument.LEGACY_NOTICE)
        assertThat(legacy.blocks.filterIsInstance<ReceiptBlock.Notice>().single().text)
            .isEqualTo(ReceiptDocument.LEGACY_NOTICE)
    }

    @Test
    public fun `foto ausente ou indisponivel vira marcador sem foto`(): Unit {
        val unavailable = ReceiptContentBuilder.build(
            snapshot = sale().copy(
                items = listOf(sale().items.single().copy(photoSnapshotPath = null, photoUnavailable = true)),
            ),
            options = ReceiptOptions(includePhotos = true),
            identity = ReceiptIdentity(),
            displayCode = "CP-A1B2C3D4E5F6",
            revisionNumber = 1,
            zone = zone,
        )
        val item = unavailable.blocks.filterIsInstance<ReceiptBlock.Item>().single()
        assertThat(item.photoPath).isNull()
        assertThat(item.photoUnavailable).isTrue()
        assertThat(item.showPhoto).isTrue()

        val noPhotos = ReceiptContentBuilder.build(
            snapshot = sale().copy(
                items = listOf(sale().items.single().copy(photoSnapshotPath = "receipts/photos/n1/e1.jpg")),
            ),
            options = ReceiptOptions(includePhotos = false),
            identity = ReceiptIdentity(),
            displayCode = "CP-A1B2C3D4E5F6",
            revisionNumber = 1,
            zone = zone,
        )
        val hidden = noPhotos.blocks.filterIsInstance<ReceiptBlock.Item>().single()
        assertThat(hidden.showPhoto).isFalse()
        assertThat(hidden.photoPath).isNull()
        assertThat(hidden.photoUnavailable).isFalse()
    }

    @Test
    public fun `documento nao contem dados internos nem promessa de pagamento`(): Unit {
        val document = ReceiptContentBuilder.build(
            snapshot = sale().copy(
                notes = "Entrega em mãos.",
                items = listOf(
                    sale().items.single().copy(
                        estimatedValue = MoneyCents(15_000),
                        estimatedValueDate = IsoDate(LocalDate.of(2026, 4, 10)),
                    ),
                ),
            ),
            options = ReceiptOptions(includeParticipants = true),
            identity = ReceiptIdentity(displayName = "João"),
            displayCode = "CP-A1B2C3D4E5F6",
            revisionNumber = 1,
            zone = zone,
        )
        val text = allText(document)
        assertThat(text).doesNotContain("e1")
        assertThat(text).doesNotContain("neg-1")
        assertThat(text).doesNotContain("PIX")
        assertThat(text).doesNotContain("pago")
        assertThat(text).doesNotContain("pagamento confirmado")
        assertThat(text).contains("Entrega em mãos.")
        // Venda não mostra valor estimado de avaliação.
        assertThat(text).doesNotContain("Valor estimado")
    }

    @Test
    public fun `resumo acessivel inclui codigo, tipo e aviso`(): Unit {
        val document = ReceiptContentBuilder.build(
            snapshot = sale(),
            options = ReceiptOptions(),
            identity = ReceiptIdentity(),
            displayCode = "CP-A1B2C3D4E5F6",
            revisionNumber = 2,
            zone = zone,
        )
        val summary = ReceiptContentBuilder.accessibleSummary(document)
        assertThat(summary).contains(ReceiptDocument.TITLE)
        assertThat(summary).contains(ReceiptDocument.SUBTITLE_SALE)
        assertThat(summary).contains("CP-A1B2C3D4E5F6")
        assertThat(summary).contains("rev. 2")
        assertThat(summary).doesNotContain("neg-1")
        assertThat(summary).contains(ReceiptDocument.DISCLAIMER)
    }

    @Test
    public fun `resumo acessivel na primeira emissao nao mostra revisao`(): Unit {
        val document = ReceiptContentBuilder.build(
            snapshot = sale(),
            options = ReceiptOptions(),
            identity = ReceiptIdentity(),
            displayCode = "CP-A1B2C3D4E5F6",
            revisionNumber = 1,
            zone = zone,
        )
        val summary = ReceiptContentBuilder.accessibleSummary(document)
        assertThat(summary).contains("CP-A1B2C3D4E5F6")
        assertThat(summary).doesNotContain("rev.")
        assertThat(summary).doesNotContain("neg-1")
    }

    private fun allText(document: ReceiptDocument): String = buildString {
        document.blocks.forEach { block ->
            when (block) {
                is ReceiptBlock.Heading -> appendLine(block.text)
                is ReceiptBlock.Paragraph -> appendLine(block.text)
                is ReceiptBlock.Notice -> appendLine(block.text)
                is ReceiptBlock.FieldLine -> appendLine("${block.field.label}: ${block.field.value}")
                is ReceiptBlock.SummaryLine -> appendLine("${block.label}: ${block.value} ${block.note.orEmpty()}")
                is ReceiptBlock.Item -> block.lines.forEach { appendLine("${it.label}: ${it.value}") }
            }
        }
    }

    @Test
    public fun `data sem hora 00h00 aparece apenas como data`(): Unit {
        val document = ReceiptContentBuilder.build(
            snapshot = sale().copy(closedAt = Instant.parse("2026-05-01T00:00:00Z")),
            options = ReceiptOptions(),
            identity = ReceiptIdentity(),
            displayCode = "CP-A1B2C3D4E5F6",
            revisionNumber = 1,
            zone = zone,
        )
        assertThat(document.dateTimeText).isEqualTo("01/05/2026")
    }

    @Test
    public fun `troca com valor zero mostra valor registrado sem tratar como complemento valido`(): Unit {
        val trade = sale().copy(
            negotiationType = NegotiationType.TRADE,
            amount = MoneyCents(0),
            receivedExemplarId = "e2",
        )
        val document = ReceiptContentBuilder.build(
            snapshot = trade,
            options = ReceiptOptions(includeValues = true),
            identity = ReceiptIdentity(),
            displayCode = "CP-A1B2C3D4E5F6",
            revisionNumber = 1,
            zone = zone,
        )
        val line = document.blocks.filterIsInstance<ReceiptBlock.SummaryLine>()
            .single { it.label == "Valor informado na negociação" }
        assertThat(line.value).isEqualTo("R$ 0,00")
        assertThat(line.note).isNull()
        assertThat(allText(document)).doesNotContain("Complemento informado")
    }

    @Test
    public fun `cores do documento mantem contraste minimo de leitura`(): Unit {
        val pairs = listOf(
            ReceiptDrawOp.TEXT_COLOR to ReceiptDrawOp.BACKGROUND_COLOR,
            ReceiptDrawOp.MUTED_COLOR to ReceiptDrawOp.BACKGROUND_COLOR,
            ReceiptDrawOp.BRAND_WHITE to ReceiptDrawOp.BRAND_RED,
            ReceiptDrawOp.BRAND_WHITE to ReceiptDrawOp.BRAND_BLACK,
        )
        pairs.forEach { (foreground, background) ->
            assertThat(contrastRatio(foreground, background)).isAtLeast(4.5)
        }
    }

    private fun contrastRatio(foreground: Long, background: Long): Double {
        val first = relativeLuminance(foreground)
        val second = relativeLuminance(background)
        val lighter = maxOf(first, second)
        val darker = minOf(first, second)
        return (lighter + 0.05) / (darker + 0.05)
    }

    private fun relativeLuminance(color: Long): Double {
        fun channel(shift: Int): Double {
            val value = ((color shr shift) and 0xFF).toInt() / 255.0
            return if (value <= 0.04045) value / 12.92 else Math.pow((value + 0.055) / 1.055, 2.4)
        }
        return 0.2126 * channel(16) + 0.7152 * channel(8) + 0.0722 * channel(0)
    }

    private fun sale(): NegotiationSnapshot = NegotiationSnapshot(
        negotiationId = "neg-1",
        source = ReceiptSnapshotSource.NEGOTIATION_CLOSE,
        capturedAt = now,
        negotiationType = NegotiationType.SALE,
        negotiationStatus = NegotiationStatus.CLOSED,
        startedAt = now.minusSeconds(3600),
        closedAt = now.minusSeconds(600),
        counterparty = "Ana",
        amount = MoneyCents(12_000),
        currency = "BRL",
        deliveredExemplarId = "e1",
        items = listOf(
            NegotiationSnapshotItem(
                id = "item-1",
                negotiationId = "neg-1",
                role = ReceiptItemRole.DELIVERED,
                sortOrder = 1,
                exemplarId = "e1",
                internalCode = "HW-001",
                modelName = "Twin Mill",
                manufacturerName = "Mattel",
                seriesName = "HW Mainline",
                scale = "1:64",
                manufacturerCode = "HW-001",
                colorName = "Azul",
                variantName = "Twin Mill Azul",
                condition = Condition.LOOSE,
                quantity = 1,
                notes = "Com caixa.",
            ),
        ),
    )
}
