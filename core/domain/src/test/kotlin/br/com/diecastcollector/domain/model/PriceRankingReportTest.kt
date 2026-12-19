package br.com.diecastcollector.domain.model

import com.google.common.truth.Truth.assertThat
import org.junit.Test

/**
 * RF02 — miniaturas mais caras (T015, FR-6040–FR-6046, itens 6–7 do §12).
 *
 * Bases «Valor estimado» (padrão) e «Valor pago», ordem desc/asc, ausentes fora do
 * ranking e diferença só quando os dois valores existem.
 */
public class PriceRankingReportTest {

    @Test
    public fun `ordena por valor estimado e pago em desc e asc`() {
        val exemplars = listOf(
            exemplar("e1", code = "HW-1", valuation = 13000, price = 10000, shipping = 500, discount = 200),
            exemplar("e2", code = "HW-2", valuation = 8000, price = 5000),
            exemplar("e3", code = "MB-1", valuation = 15000, price = 20000, shipping = 1000, discount = 500),
        )

        val estimatedDesc = PriceRankingReportCalculator.build(exemplars, PriceBase.ESTIMATED)
        assertThat(estimatedDesc.base).isEqualTo(PriceBase.ESTIMATED)
        assertThat(estimatedDesc.order).isEqualTo(PriceSortOrder.DESC)
        assertThat(estimatedDesc.items.map { it.exemplarId }).containsExactly("e3", "e1", "e2").inOrder()
        assertThat(estimatedDesc.items.map { it.baseValueCents })
            .containsExactly(15000L, 13000L, 8000L).inOrder()

        val estimatedAsc = PriceRankingReportCalculator.build(
            exemplars,
            PriceBase.ESTIMATED,
            PriceSortOrder.ASC,
        )
        assertThat(estimatedAsc.items.map { it.exemplarId }).containsExactly("e2", "e1", "e3").inOrder()

        val paidDesc = PriceRankingReportCalculator.build(exemplars, PriceBase.PAID)
        assertThat(paidDesc.items.map { it.exemplarId }).containsExactly("e3", "e1", "e2").inOrder()
        assertThat(paidDesc.items.map { it.baseValueCents })
            .containsExactly(20500L, 10300L, 5000L).inOrder()
    }

    @Test
    public fun `sem valor na base fica fora do ranking e e contado`() {
        val exemplars = listOf(
            exemplar("e1", valuation = 13000, price = 10300),
            exemplar("e2", valuation = null, price = 5000),
            exemplar("e3", valuation = 8000, price = null),
            exemplar("e4", valuation = null, price = null),
        )

        val estimated = PriceRankingReportCalculator.build(exemplars, PriceBase.ESTIMATED)
        assertThat(estimated.items.map { it.exemplarId }).containsExactly("e1", "e3").inOrder()
        assertThat(estimated.withoutBaseValueCount).isEqualTo(2)
        assertThat(estimated.items).hasSize(2)
        assertThat(estimated.items.none { it.baseValueCents == 0L }).isTrue()

        val paid = PriceRankingReportCalculator.build(exemplars, PriceBase.PAID)
        assertThat(paid.items.map { it.exemplarId }).containsExactly("e1", "e2").inOrder()
        assertThat(paid.withoutBaseValueCount).isEqualTo(2)
    }

    @Test
    public fun `diferenca so existe quando os dois valores existem`() {
        val exemplars = listOf(
            exemplar("e1", valuation = 13000, price = 10000, shipping = 500, discount = 200),
            exemplar("e2", valuation = null, price = 5000),
            exemplar("e3", valuation = 8000, price = null),
        )

        val estimated = PriceRankingReportCalculator.build(exemplars, PriceBase.ESTIMATED)
        val byId = estimated.items.associateBy { it.exemplarId }
        assertThat(byId.getValue("e1").paidCents).isEqualTo(10300L)
        assertThat(byId.getValue("e1").estimatedCents).isEqualTo(13000L)
        assertThat(byId.getValue("e1").differenceCents).isEqualTo(2700L)
        assertThat(byId.getValue("e3").paidCents).isNull()
        assertThat(byId.getValue("e3").differenceCents).isNull()

        val paid = PriceRankingReportCalculator.build(exemplars, PriceBase.PAID)
        val paidById = paid.items.associateBy { it.exemplarId }
        assertThat(paidById.getValue("e2").estimatedCents).isNull()
        assertThat(paidById.getValue("e2").differenceCents).isNull()
        assertThat(paidById.getValue("e1").differenceCents).isEqualTo(2700L)
    }

    @Test
    public fun `avaliacao zero e valor valido e nao ausencia`() {
        val exemplars = listOf(
            exemplar("e1", valuation = 0, price = 5000),
            exemplar("e2", valuation = null, price = 5000),
        )

        val report = PriceRankingReportCalculator.build(exemplars, PriceBase.ESTIMATED)

        assertThat(report.items.map { it.exemplarId }).containsExactly("e1")
        assertThat(report.items.single().baseValueCents).isEqualTo(0L)
        assertThat(report.items.single().differenceCents).isEqualTo(-5000L)
        assertThat(report.withoutBaseValueCount).isEqualTo(1)
    }

    @Test
    public fun `periodo usa a data da base escolhida com bordas inclusivas`() {
        val exemplars = listOf(
            exemplar(
                "e1",
                valuation = 13000,
                valuationDate = "2025-12-01",
                price = 10000,
                acquisitionDate = "2026-01-10",
            ),
            exemplar(
                "e2",
                valuation = 8000,
                valuationDate = "2026-02-05",
                price = 5000,
                acquisitionDate = "2026-02-10",
            ),
        )
        val january = PriceRankingFilter(
            fromDate = IsoDate.parseIsoOrNull("2026-01-01"),
            toDate = IsoDate.parseIsoOrNull("2026-01-31"),
        )

        val estimatedJanuary = PriceRankingReportCalculator.build(
            exemplars,
            PriceBase.ESTIMATED,
            filter = january,
        )
        assertThat(estimatedJanuary.items).isEmpty()

        val paidJanuary = PriceRankingReportCalculator.build(
            exemplars,
            PriceBase.PAID,
            filter = january,
        )
        assertThat(paidJanuary.items.map { it.exemplarId }).containsExactly("e1")

        val sameDay = PriceRankingFilter(
            fromDate = IsoDate.parseIsoOrNull("2026-01-10"),
            toDate = IsoDate.parseIsoOrNull("2026-01-10"),
        )
        val edge = PriceRankingReportCalculator.build(
            exemplars,
            PriceBase.PAID,
            filter = sameDay,
        )
        assertThat(edge.items.map { it.exemplarId }).containsExactly("e1")
    }

    @Test
    public fun `faixa de valores e filtros de dimensao combinam pela base escolhida`() {
        val locations = listOf(
            ReportLocation("loc1", "Estante", null),
            ReportLocation("loc2", "Prateleira", "loc1"),
        )
        val exemplars = listOf(
            exemplar(
                "e1",
                manufacturer = "mf1",
                manufacturerName = "Hot Wheels",
                seriesId = "s1",
                seriesName = "Mainline",
                condition = "SEALED",
                locationId = "loc2",
                valuation = 13000,
                price = 10300,
            ),
            exemplar(
                "e2",
                manufacturer = "mf1",
                manufacturerName = "Hot Wheels",
                seriesId = null,
                seriesName = null,
                condition = "LOOSE",
                locationId = null,
                valuation = 8000,
                price = 5000,
            ),
            exemplar(
                "e3",
                manufacturer = "mf2",
                manufacturerName = "Matchbox",
                seriesId = null,
                seriesName = null,
                condition = "SEALED",
                locationId = "loc1",
                valuation = 20000,
                price = 15000,
            ),
        )

        val rangeAndFilters = PriceRankingReportCalculator.build(
            exemplars,
            PriceBase.ESTIMATED,
            filter = PriceRankingFilter(
                manufacturerId = "mf1",
                fromDate = IsoDate.parseIsoOrNull("2026-01-01"),
                toDate = IsoDate.parseIsoOrNull("2026-12-31"),
                minValueCents = 10000,
                maxValueCents = 15000,
            ),
        )
        assertThat(rangeAndFilters.items.map { it.exemplarId }).containsExactly("e1")
        assertThat(rangeAndFilters.withoutBaseValueCount).isEqualTo(0)

        val parentLocationAndCondition = PriceRankingReportCalculator.build(
            exemplars,
            PriceBase.PAID,
            filter = PriceRankingFilter(locationId = "loc1", condition = "SEALED"),
            locations = locations,
        )
        assertThat(parentLocationAndCondition.items.map { it.exemplarId })
            .containsExactly("e3", "e1").inOrder()

        val noSeries = PriceRankingReportCalculator.build(
            exemplars,
            PriceBase.ESTIMATED,
            filter = PriceRankingFilter(seriesId = CompositionFilter.NO_SERIES),
        )
        assertThat(noSeries.items.map { it.exemplarId }).containsExactly("e3", "e2").inOrder()
    }

    @Test
    public fun `populacao inclui todos os status e marca saidas`() {
        val exemplars = listOf(
            exemplar("e1", status = "OWNED", valuation = 10000),
            exemplar("e2", status = "SOLD", valuation = 9000),
            exemplar("e3", status = "TRADED", valuation = 8000),
            exemplar("e4", status = "ARCHIVED", valuation = 7000),
        )

        val report = PriceRankingReportCalculator.build(exemplars, PriceBase.ESTIMATED)

        assertThat(report.items.map { it.exemplarId })
            .containsExactly("e1", "e2", "e3", "e4").inOrder()
        assertThat(report.items.map { it.status })
            .containsExactly("OWNED", "SOLD", "TRADED", "ARCHIVED").inOrder()
        assertThat(report.exitedCount).isEqualTo(3)
    }

    @Test
    public fun `pendentes listam sem valor na base ativa com caminho da localizacao`() {
        val locations = listOf(
            ReportLocation("loc1", "Estante A", null),
            ReportLocation("loc2", "Caixa 12", "loc1"),
        )
        val exemplars = listOf(
            exemplar("e1", code = "HW-1", valuation = 13000, price = 10000),
            exemplar("e2", code = "HW-2", valuation = null, price = 5000, locationId = "loc2"),
            exemplar("e3", code = "HW-3", valuation = 8000, price = null),
        )

        val estimated = PriceRankingReportCalculator.build(
            exemplars,
            PriceBase.ESTIMATED,
            locations = locations,
        )
        assertThat(estimated.items.map { it.exemplarId }).containsExactly("e1", "e3").inOrder()
        assertThat(estimated.withoutBaseValueCount).isEqualTo(1)
        assertThat(estimated.pendingItems.map { it.exemplarId }).containsExactly("e2")
        assertThat(estimated.pendingItems.single().locationName).isEqualTo("Estante A / Caixa 12")

        val paid = PriceRankingReportCalculator.build(
            exemplars,
            PriceBase.PAID,
            locations = locations,
        )
        assertThat(paid.items.map { it.exemplarId }).containsExactly("e1", "e2").inOrder()
        assertThat(paid.pendingItems.map { it.exemplarId }).containsExactly("e3")

        val filteredByOther = PriceRankingReportCalculator.build(
            exemplars,
            PriceBase.ESTIMATED,
            filter = PriceRankingFilter(manufacturerId = "outro"),
            locations = locations,
        )
        assertThat(filteredByOther.pendingItems).isEmpty()
    }

    private fun exemplar(
        id: String,
        code: String = "CODE-$id",
        manufacturer: String = "mf1",
        manufacturerName: String = "Hot Wheels",
        seriesId: String? = "s1",
        seriesName: String? = "Mainline",
        condition: String = "SEALED",
        locationId: String? = null,
        status: String = "OWNED",
        valuation: Long? = null,
        valuationDate: String? = if (valuation != null) "2026-01-15" else null,
        price: Long? = null,
        shipping: Long? = null,
        discount: Long? = null,
        acquisitionDate: String? = if (price != null) "2026-01-10" else null,
    ): ReportExemplar = ReportExemplar(
        exemplarId = id,
        internalCode = code,
        modelId = "model-$id",
        modelName = "Modelo $id",
        manufacturerId = manufacturer,
        manufacturerName = manufacturerName,
        seriesId = seriesId,
        seriesName = seriesName,
        scale = "1:64",
        variantId = "variant-$id",
        colorName = "Vermelho",
        releaseYear = 2024,
        condition = condition,
        status = status,
        locationId = locationId,
        valuationValueCents = valuation,
        valuationDate = valuationDate,
        valuationSource = if (valuation != null) "Fonte" else null,
        acquisitionDate = acquisitionDate,
        acquisitionPriceCents = price,
        acquisitionShippingCents = shipping,
        acquisitionDiscountCents = discount,
    )
}
