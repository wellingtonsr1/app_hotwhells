package br.com.diecastcollector.domain.model

import com.google.common.truth.Truth.assertThat
import org.junit.Test

/** Spec 029 — derivados de leitura das duplicatas e contagem de filtros ativos. */
public class DuplicatesReportMetricsTest {

    @Test
    public fun `adicionais somam total menos um por grupo sem contar o principal`() {
        val exemplars = listOf(
            exemplar("a1", "HW-1", variantId = "v1"),
            exemplar("a2", "HW-2", variantId = "v1"),
            exemplar("a3", "HW-3", variantId = "v1"),
            exemplar("b1", "HW-4", variantId = "v2"),
            exemplar("b2", "HW-5", variantId = "v2"),
            exemplar("c1", "HW-6", variantId = "v3"),
        )

        val report = DuplicatesReportCalculator.build(exemplars)

        assertThat(report.groups).hasSize(2)
        assertThat(report.groups.first { it.variantId == "v1" }.additionalExemplars).isEqualTo(2)
        assertThat(report.groups.first { it.variantId == "v2" }.additionalExemplars).isEqualTo(1)
        assertThat(report.additionalExemplarCount).isEqualTo(3)
    }

    @Test
    public fun `disponiveis somam grupo available incluindo principal com oferta`() {
        val exemplars = listOf(
            exemplar("a1", "HW-1", variantId = "v1", offerAvailability = "SALE"),
            exemplar("a2", "HW-2", variantId = "v1", offerAvailability = null),
            exemplar("b1", "HW-3", variantId = "v2", offerAvailability = "UNAVAILABLE"),
            exemplar("b2", "HW-4", variantId = "v2", offerAvailability = null),
        )

        val report = DuplicatesReportCalculator.build(exemplars)

        assertThat(report.availableExemplarCount).isEqualTo(1)
        assertThat(report.additionalExemplarCount).isEqualTo(2)
        assertThat(report.availableGroupCount).isEqualTo(1)
    }

    @Test
    public fun `distribuicao por modalidade cobre as cinco linhas e soma o total`() {
        val exemplars = listOf(
            exemplar("a1", "HW-1", variantId = "v1", offerAvailability = "TRADE"),
            exemplar("a2", "HW-2", variantId = "v1", offerAvailability = "SALE"),
            exemplar("a3", "HW-3", variantId = "v1", offerAvailability = "BOTH"),
            exemplar("a4", "HW-4", variantId = "v1", offerAvailability = "UNAVAILABLE"),
            exemplar("a5", "HW-5", variantId = "v1", offerAvailability = null),
        )

        val report = DuplicatesReportCalculator.build(exemplars)
        val counts = report.availabilityCounts

        assertThat(counts.trade).isEqualTo(1)
        assertThat(counts.sale).isEqualTo(1)
        assertThat(counts.both).isEqualTo(1)
        assertThat(counts.unavailable).isEqualTo(1)
        assertThat(counts.none).isEqualTo(1)
        assertThat(counts.total).isEqualTo(5)
        assertThat(counts.total).isEqualTo(report.duplicateExemplars)
        assertThat(counts.trade + counts.sale + counts.both).isEqualTo(report.availableExemplarCount)
    }

    @Test
    public fun `sem oferta e nao disponivel ficam separados e negociacao nao altera disponibilidade`() {
        val exemplars = listOf(
            exemplar(
                "a1",
                "HW-1",
                variantId = "v1",
                offerAvailability = "UNAVAILABLE",
                negotiationType = "SALE",
                negotiationStatus = "OPEN",
            ),
            exemplar(
                "a2",
                "HW-2",
                variantId = "v1",
                offerAvailability = null,
                negotiationType = "TRADE",
                negotiationStatus = "RESERVED",
            ),
        )

        val report = DuplicatesReportCalculator.build(exemplars)

        assertThat(report.availabilityCounts.unavailable).isEqualTo(1)
        assertThat(report.availabilityCounts.none).isEqualTo(1)
        assertThat(report.availabilityCounts.both).isEqualTo(0)
        assertThat(report.availableExemplarCount).isEqualTo(0)
        assertThat(report.additionalExemplarCount).isEqualTo(1)
    }

    @Test
    public fun `adicional nao se confunde com disponivel em grupo sem oferta`() {
        val exemplars = listOf(
            exemplar("a1", "HW-1", variantId = "v1"),
            exemplar("a2", "HW-2", variantId = "v1"),
            exemplar("a3", "HW-3", variantId = "v1"),
        )

        val report = DuplicatesReportCalculator.build(exemplars)

        assertThat(report.additionalExemplarCount).isEqualTo(2)
        assertThat(report.availableExemplarCount).isEqualTo(0)
    }

    @Test
    public fun `contagem de dimensoes ativas vai de zero a seis`() {
        assertThat(DuplicatesFilter().activeDimensionCount).isEqualTo(0)
        assertThat(DuplicatesFilter(manufacturerId = "mf1").activeDimensionCount).isEqualTo(1)
        assertThat(
            DuplicatesFilter(
                manufacturerId = "mf1",
                seriesId = CompositionFilter.NO_SERIES,
                scale = "1:64",
                variantId = "v1",
                locationId = "loc1",
                condition = "SEALED",
            ).activeDimensionCount,
        ).isEqualTo(6)
    }

    private fun exemplar(
        id: String,
        code: String,
        variantId: String,
        offerAvailability: String? = null,
        negotiationType: String? = null,
        negotiationStatus: String? = null,
    ): ReportExemplar = ReportExemplar(
        exemplarId = id,
        internalCode = code,
        modelId = "cm1",
        modelName = "Twin Mill",
        manufacturerId = "mf1",
        manufacturerName = "Hot Wheels",
        scale = "1:64",
        variantId = variantId,
        colorName = "Vermelho",
        releaseYear = 2024,
        condition = "SEALED",
        status = "OWNED",
        offerAvailability = offerAvailability,
        activeNegotiationType = negotiationType,
        activeNegotiationStatus = negotiationStatus,
    )
}
