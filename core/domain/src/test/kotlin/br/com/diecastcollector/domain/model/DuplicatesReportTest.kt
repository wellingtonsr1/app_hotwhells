package br.com.diecastcollector.domain.model

import com.google.common.truth.Truth.assertThat
import org.junit.Test

/** RF04 Duplicatas disponíveis (T024): itens 10–11 da estratégia de testes. */
public class DuplicatesReportTest {

    @Test
    public fun `grupo so existe com mais de um exemplar da mesma variante`() {
        val exemplars = listOf(
            exemplar("e1", "HW-1", variantId = "v1", modelId = "cm1", status = "OWNED"),
            exemplar("e2", "HW-2", variantId = "v1", modelId = "cm1", status = "SOLD"),
            exemplar("e3", "HW-3", variantId = "v2", modelId = "cm1", status = "OWNED"),
            exemplar("e4", "MB-1", variantId = "v3", modelId = "cm2", manufacturerName = "Matchbox"),
        )

        val report = DuplicatesReportCalculator.build(exemplars)

        assertThat(report.groups.map { it.variantId }).containsExactly("v1")
        assertThat(report.groups.single().total).isEqualTo(2)
        assertThat(report.groups.single().exemplars.map { it.internalCode })
            .containsExactly("HW-1", "HW-2").inOrder()
        assertThat(report.consideredCount).isEqualTo(4)
        assertThat(report.exitedCount).isEqualTo(1)
    }

    @Test
    public fun `variantes diferentes do mesmo modelo nunca sao duplicata`() {
        val exemplars = listOf(
            exemplar("e1", "HW-1", variantId = "v1", modelId = "cm1", releaseYear = 2024),
            exemplar("e2", "HW-2", variantId = "v2", modelId = "cm1", releaseYear = 2023),
        )

        val report = DuplicatesReportCalculator.build(exemplars)

        assertThat(report.groups).isEmpty()
        assertThat(report.isEmpty).isTrue()
    }

    @Test
    public fun `disponivel e oferta trade sale both e demais nao`() {
        val exemplars = listOf(
            exemplar("e1", "HW-1", variantId = "v1", offerAvailability = "TRADE"),
            exemplar("e2", "HW-2", variantId = "v1", offerAvailability = "SALE", askingPriceCents = 7000),
            exemplar("e3", "HW-3", variantId = "v1", offerAvailability = "BOTH"),
            exemplar("e4", "HW-4", variantId = "v1", offerAvailability = "UNAVAILABLE"),
            exemplar("e5", "HW-5", variantId = "v1", offerAvailability = null),
        )

        val report = DuplicatesReportCalculator.build(exemplars)
        val group = report.groups.single()

        assertThat(group.total).isEqualTo(5)
        assertThat(group.available).isEqualTo(3)
        assertThat(group.exemplars.map { it.offerStatus }).containsExactly(
            ReportAvailability.TRADE,
            ReportAvailability.SALE,
            ReportAvailability.BOTH,
            ReportAvailability.UNAVAILABLE,
            ReportAvailability.NONE,
        ).inOrder()
        assertThat(group.exemplars.map { it.isAvailable })
            .containsExactly(true, true, true, false, false).inOrder()
        assertThat(group.exemplars.first { it.internalCode == "HW-2" }.askingPriceCents)
            .isEqualTo(7000L)
        assertThat(group.exemplars.first { it.internalCode == "HW-1" }.askingPriceCents).isNull()
        assertThat(report.availableGroupCount).isEqualTo(1)
    }

    @Test
    public fun `grupo sem disponivel aparece com zero disponiveis`() {
        val exemplars = listOf(
            exemplar("e1", "HW-1", variantId = "v1", offerAvailability = "UNAVAILABLE"),
            exemplar("e2", "HW-2", variantId = "v1", offerAvailability = null),
        )

        val report = DuplicatesReportCalculator.build(exemplars)
        val group = report.groups.single()

        assertThat(group.total).isEqualTo(2)
        assertThat(group.available).isEqualTo(0)
        assertThat(group.isAvailable).isFalse()
        assertThat(report.availableGroupCount).isEqualTo(0)
    }

    @Test
    public fun `negociacao ativa fica separada da disponibilidade e nao remove contagem`() {
        val exemplars = listOf(
            exemplar(
                "e1",
                "HW-1",
                variantId = "v1",
                offerAvailability = "SALE",
                negotiationType = "SALE",
                negotiationStatus = "OPEN",
            ),
            exemplar(
                "e2",
                "HW-2",
                variantId = "v1",
                offerAvailability = null,
                negotiationType = "TRADE",
                negotiationStatus = "RESERVED",
            ),
        )

        val report = DuplicatesReportCalculator.build(exemplars)
        val group = report.groups.single()

        assertThat(group.total).isEqualTo(2)
        assertThat(group.available).isEqualTo(1)
        assertThat(group.activeNegotiationCount).isEqualTo(2)
        val e1 = group.exemplars.first { it.exemplarId == "e1" }
        val e2 = group.exemplars.first { it.exemplarId == "e2" }
        assertThat(e1.isAvailable).isTrue()
        assertThat(e1.hasActiveNegotiation).isTrue()
        assertThat(e1.negotiationType).isEqualTo("SALE")
        assertThat(e2.isAvailable).isFalse()
        assertThat(e2.hasActiveNegotiation).isTrue()
    }

    @Test
    public fun `ordenacao padrao total disponivel e nomes`() {
        val exemplars = listOf(
            // v1: 2 exemplares, 0 disponíveis — Hot Wheels / Twin Mill
            exemplar("a1", "HW-1", variantId = "v1", modelName = "Twin Mill"),
            exemplar("a2", "HW-2", variantId = "v1", modelName = "Twin Mill"),
            // v2: 2 exemplares, 1 disponível — Hot Wheels / Bone Shaker
            exemplar("b1", "HW-3", variantId = "v2", modelName = "Bone Shaker", offerAvailability = "SALE"),
            exemplar("b2", "HW-4", variantId = "v2", modelName = "Bone Shaker"),
            // v3: 3 exemplares, 0 disponíveis — Matchbox / MBX
            exemplar("c1", "MB-1", variantId = "v3", manufacturerName = "Matchbox", modelName = "MBX"),
            exemplar("c2", "MB-2", variantId = "v3", manufacturerName = "Matchbox", modelName = "MBX"),
            exemplar("c3", "MB-3", variantId = "v3", manufacturerName = "Matchbox", modelName = "MBX"),
            // v4 e v5: 2 exemplares, 0 disponíveis — empate de total/disponível, ordem alfabética
            exemplar("d1", "HW-5", variantId = "v4", modelName = "Aero", colorName = "Azul"),
            exemplar("d2", "HW-6", variantId = "v4", modelName = "Aero", colorName = "Azul"),
            exemplar("f1", "HW-7", variantId = "v5", modelName = "Aero", colorName = "Branco"),
            exemplar("f2", "HW-8", variantId = "v5", modelName = "Aero", colorName = "Branco"),
        )

        val report = DuplicatesReportCalculator.build(exemplars)

        assertThat(report.groups.map { it.variantId })
            .containsExactly("v3", "v2", "v4", "v5", "v1").inOrder()
        assertThat(report.groups.map { it.available })
            .containsExactly(0, 1, 0, 0, 0).inOrder()
    }

    @Test
    public fun `filtros aplicaveis por dimensao e grupo some se sobrar um exemplar`() {
        val exemplars = listOf(
            exemplar("e1", "HW-1", variantId = "v1", manufacturerId = "mf1", condition = "SEALED"),
            exemplar("e2", "HW-2", variantId = "v1", manufacturerId = "mf1", condition = "LOOSE"),
            exemplar("e3", "MB-1", variantId = "v2", manufacturerId = "mf2", manufacturerName = "Matchbox", condition = "SEALED"),
            exemplar("e4", "MB-2", variantId = "v2", manufacturerId = "mf2", manufacturerName = "Matchbox", condition = "SEALED"),
        )

        val sealed = DuplicatesReportCalculator.build(exemplars, DuplicatesFilter(condition = "SEALED"))
        assertThat(sealed.groups.map { it.variantId }).containsExactly("v2")
        assertThat(sealed.consideredCount).isEqualTo(3)

        val matchbox = DuplicatesReportCalculator.build(exemplars, DuplicatesFilter(manufacturerId = "mf2"))
        assertThat(matchbox.groups.map { it.variantId }).containsExactly("v2")

        val noDuplicates = DuplicatesReportCalculator.build(exemplars, DuplicatesFilter(condition = "DAMAGED"))
        assertThat(noDuplicates.groups).isEmpty()
        assertThat(noDuplicates.isEmpty).isTrue()
        assertThat(noDuplicates.consideredCount).isEqualTo(0)
    }

    private fun exemplar(
        id: String,
        code: String,
        variantId: String,
        modelId: String = "cm1",
        modelName: String = "Twin Mill",
        manufacturerId: String = "mf1",
        manufacturerName: String = "Hot Wheels",
        colorName: String? = "Vermelho",
        releaseYear: Int? = 2024,
        condition: String = "SEALED",
        status: String = "OWNED",
        offerAvailability: String? = null,
        askingPriceCents: Long? = null,
        negotiationType: String? = null,
        negotiationStatus: String? = null,
    ): ReportExemplar = ReportExemplar(
        exemplarId = id,
        internalCode = code,
        modelId = modelId,
        modelName = modelName,
        manufacturerId = manufacturerId,
        manufacturerName = manufacturerName,
        scale = "1:64",
        variantId = variantId,
        colorName = colorName,
        releaseYear = releaseYear,
        condition = condition,
        status = status,
        offerAvailability = offerAvailability,
        offerAskingPriceCents = askingPriceCents,
        activeNegotiationType = negotiationType,
        activeNegotiationStatus = negotiationStatus,
    )
}
