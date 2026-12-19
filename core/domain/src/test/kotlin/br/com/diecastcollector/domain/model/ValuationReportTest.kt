package br.com.diecastcollector.domain.model

import com.google.common.truth.Truth.assertThat
import org.junit.Test

/** RF05 — modelos mais valorizados (T028, FR-6100–FR-6110, itens 12–14 do §12). */
public class ValuationReportTest {

    @Test
    public fun `calcula variacao absoluta e percentual com datas`() {
        val exemplars = listOf(
            exemplar("e1", price = 10000, valuation = 13000),
            exemplar("e2", price = 10000, valuation = 7000),
            exemplar("e3", price = 10000, valuation = 10000),
        )

        val report = ValuationReportCalculator.build(exemplars)

        assertThat(report.items.map { it.exemplarId }).containsExactly("e1", "e3", "e2").inOrder()
        val up = report.items.first { it.exemplarId == "e1" }
        assertThat(up.absoluteDiffCents).isEqualTo(3000L)
        assertThat(up.percentTenths).isEqualTo(300L)
        assertThat(ReportMath.formatSignedPercent(up.percentTenths!!)).isEqualTo("+30,0%")
        assertThat(up.acquisitionDate).isEqualTo(IsoDate.parseIsoOrNull("2026-01-10"))
        assertThat(up.valuationDate).isEqualTo(IsoDate.parseIsoOrNull("2026-01-15"))
        assertThat(up.valuationSource).isEqualTo("Fonte")

        val down = report.items.first { it.exemplarId == "e2" }
        assertThat(down.absoluteDiffCents).isEqualTo(-3000L)
        assertThat(down.percentTenths).isEqualTo(-300L)
        assertThat(ReportMath.formatSignedPercent(down.percentTenths!!)).isEqualTo("-30,0%")

        val stable = report.items.first { it.exemplarId == "e3" }
        assertThat(stable.absoluteDiffCents).isEqualTo(0L)
        assertThat(stable.percentTenths).isEqualTo(0L)

        assertThat(report.appreciatedCount).isEqualTo(1)
        assertThat(report.depreciatedCount).isEqualTo(1)
        assertThat(report.stableCount).isEqualTo(1)
        assertThat(report.consideredCount).isEqualTo(3)
    }

    @Test
    public fun `aquisicao zero tem absoluta e percentual nao calculavel`() {
        val exemplars = listOf(
            exemplar("e1", price = 0, valuation = 5000),
            exemplar("e2", price = 10000, valuation = 11000),
        )

        val report = ValuationReportCalculator.build(exemplars)

        val zeroCost = report.items.first { it.exemplarId == "e1" }
        assertThat(zeroCost.isCalculable).isTrue()
        assertThat(zeroCost.absoluteDiffCents).isEqualTo(5000L)
        assertThat(zeroCost.percentTenths).isNull()
        assertThat(zeroCost.percentNotCalculableZeroCost).isTrue()
        // Percentual não calculável não é ordenado como 0%: fica depois do calculável.
        assertThat(report.items.map { it.exemplarId }).containsExactly("e2", "e1").inOrder()

        val absolute = ValuationReportCalculator.build(exemplars, ValuationSortOrder.ABSOLUTE)
        assertThat(absolute.items.map { it.exemplarId }).containsExactly("e1", "e2").inOrder()
    }

    @Test
    public fun `sem dados e datas inconsistentes ficam fora do ranking com motivo`() {
        val exemplars = listOf(
            exemplar("e1", price = 10000, valuation = 13000),
            exemplar("e2", price = 10000, valuation = null),
            exemplar("e3", price = null, valuation = 8000),
            exemplar(
                "e4",
                price = 10000,
                acquisitionDate = "2026-03-01",
                valuation = 9000,
                valuationDate = "2026-02-01",
            ),
        )

        val report = ValuationReportCalculator.build(exemplars)

        assertThat(report.items.map { it.exemplarId }).containsExactly("e1")
        assertThat(report.exclusions.map { it.exemplarId })
            .containsExactly("e2", "e3", "e4").inOrder()
        assertThat(report.exclusions.first { it.exemplarId == "e2" }.exclusion)
            .isEqualTo(ValuationExclusion.SEM_AVALIACAO)
        assertThat(report.exclusions.first { it.exemplarId == "e3" }.exclusion)
            .isEqualTo(ValuationExclusion.SEM_AQUISICAO)
        assertThat(report.exclusions.first { it.exemplarId == "e4" }.exclusion)
            .isEqualTo(ValuationExclusion.DATAS_INCONSISTENTES)
        assertThat(report.exclusions.first { it.exemplarId == "e4" }.absoluteDiffCents).isNull()
        assertThat(report.exclusions.first { it.exemplarId == "e4" }.percentTenths).isNull()

        assertThat(report.insufficientDataCount).isEqualTo(2)
        assertThat(report.inconsistentDatesCount).isEqualTo(1)
        // Os indicadores somam a base considerada (FR-6109).
        assertThat(
            report.completeBaseCount + report.insufficientDataCount + report.inconsistentDatesCount,
        ).isEqualTo(report.consideredCount)
    }

    @Test
    public fun `ordena por absoluto e mantem empate pelo modelo`() {
        val exemplars = listOf(
            exemplar("e1", code = "B", price = 10000, valuation = 10500),
            exemplar("e2", code = "A", price = 10000, valuation = 12000),
            exemplar("e3", code = "C", price = 10000, valuation = 7000),
        )

        val report = ValuationReportCalculator.build(exemplars, ValuationSortOrder.ABSOLUTE)

        assertThat(report.items.map { it.exemplarId }).containsExactly("e2", "e1", "e3").inOrder()
        assertThat(report.items.map { it.absoluteDiffCents })
            .containsExactly(2000L, 500L, -3000L).inOrder()
    }

    @Test
    public fun `filtros aplicam periodo pela avaliacao faixa pelo valor atual e dimensoes`() {
        val locations = listOf(
            ReportLocation("loc1", "Estante", null),
            ReportLocation("loc2", "Prateleira", "loc1"),
        )
        val exemplars = listOf(
            exemplar(
                "e1",
                manufacturer = "mf1",
                seriesId = "s1",
                locationId = "loc2",
                price = 10000,
                valuation = 13000,
                valuationDate = "2026-01-10",
            ),
            exemplar(
                "e2",
                manufacturer = "mf1",
                seriesId = null,
                locationId = null,
                price = 10000,
                valuation = 9000,
                valuationDate = "2026-02-10",
            ),
            exemplar(
                "e3",
                manufacturer = "mf2",
                seriesId = null,
                locationId = "loc1",
                price = 10000,
                valuation = 30000,
                valuationDate = "2026-01-20",
            ),
        )

        val january = ValuationFilter(
            fromDate = IsoDate.parseIsoOrNull("2026-01-01"),
            toDate = IsoDate.parseIsoOrNull("2026-01-31"),
        )
        val inJanuary = ValuationReportCalculator.build(exemplars, filter = january)
        assertThat(inJanuary.items.map { it.exemplarId }).containsExactly("e3", "e1").inOrder()

        val rangeAndDimensions = ValuationReportCalculator.build(
            exemplars,
            filter = ValuationFilter(
                manufacturerId = "mf1",
                locationId = "loc1",
                minValueCents = 10000,
                maxValueCents = 15000,
            ),
            locations = locations,
        )
        assertThat(rangeAndDimensions.items.map { it.exemplarId }).containsExactly("e1")

        val noSeries = ValuationReportCalculator.build(
            exemplars,
            filter = ValuationFilter(seriesId = CompositionFilter.NO_SERIES),
        )
        assertThat(noSeries.items.map { it.exemplarId }).containsExactly("e3", "e2").inOrder()
    }

    @Test
    public fun `populacao inclui todos os status e marca saidas`() {
        val exemplars = listOf(
            exemplar("e1", status = "OWNED", price = 10000, valuation = 11000),
            exemplar("e2", status = "SOLD", price = 10000, valuation = 12000),
            exemplar("e3", status = "TRADED", price = 10000, valuation = 13000),
        )

        val report = ValuationReportCalculator.build(exemplars)

        assertThat(report.exitedCount).isEqualTo(2)
        assertThat(report.items.first { it.exemplarId == "e2" }.isExit).isTrue()
        assertThat(report.items.first { it.exemplarId == "e1" }.isExit).isFalse()
    }

    @Test
    public fun `escala e preenchida a partir do exemplar sem mudar regras`() {
        val exemplars = listOf(
            exemplar("e1", price = 10000, valuation = 13000),
            exemplar("e2", price = 10000, valuation = 7000),
        )

        val report = ValuationReportCalculator.build(exemplars)

        assertThat(report.items.map { it.scale }).containsExactly("1:64", "1:64").inOrder()
        assertThat(report.items.map { it.exemplarId }).containsExactly("e1", "e2").inOrder()
        assertThat(report.items.first { it.exemplarId == "e1" }.absoluteDiffCents).isEqualTo(3000L)
        assertThat(report.items.first { it.exemplarId == "e1" }.percentTenths).isEqualTo(300L)
        assertThat(report.items.first { it.exemplarId == "e2" }.percentTenths).isEqualTo(-300L)
        assertThat(report.consideredCount).isEqualTo(2)
        assertThat(report.exclusions).isEmpty()
    }

    @Test
    public fun `base vazia nao inventa itens`() {
        val report = ValuationReportCalculator.build(emptyList())

        assertThat(report.isEmpty).isTrue()
        assertThat(report.items).isEmpty()
        assertThat(report.exclusions).isEmpty()
        assertThat(report.consideredCount).isEqualTo(0)
    }

    private fun exemplar(
        id: String,
        code: String = "CODE-$id",
        manufacturer: String = "mf1",
        seriesId: String? = "s1",
        locationId: String? = null,
        condition: String = "SEALED",
        status: String = "OWNED",
        price: Long? = null,
        acquisitionDate: String? = "2026-01-10",
        valuation: Long? = null,
        valuationDate: String? = "2026-01-15",
    ): ReportExemplar = ReportExemplar(
        exemplarId = id,
        internalCode = code,
        modelId = "model-$id",
        modelName = "Modelo $id",
        manufacturerId = manufacturer,
        manufacturerName = if (manufacturer == "mf2") "Matchbox" else "Hot Wheels",
        seriesId = seriesId,
        seriesName = seriesId?.let { "Mainline" },
        scale = "1:64",
        variantId = "variant-$id",
        colorName = "Vermelho",
        releaseYear = 2024,
        condition = condition,
        status = status,
        locationId = locationId,
        valuationValueCents = valuation,
        valuationDate = if (valuation != null) valuationDate else null,
        valuationSource = if (valuation != null) "Fonte" else null,
        acquisitionDate = if (price != null) acquisitionDate else null,
        acquisitionPriceCents = price,
    )
}
