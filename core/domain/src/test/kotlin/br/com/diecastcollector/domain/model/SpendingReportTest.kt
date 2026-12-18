package br.com.diecastcollector.domain.model

import com.google.common.truth.Truth.assertThat
import org.junit.Test

/**
 * RF03 — gastos por período (T020, FR-6060–FR-6074, RC-07 a RC-09, itens 8–9 do §12).
 */
public class SpendingReportTest {

    private val today: IsoDate = IsoDate.parseIsoOrNull("2026-03-15")!!

    @Test
    public fun `cada preset resolve a janela inclusiva e a janela anterior`() {
        val cases = listOf(
            Triple(SpendingPeriodPreset.LAST_7_DAYS, "2026-03-09", "2026-03-15"),
            Triple(SpendingPeriodPreset.LAST_30_DAYS, "2026-02-14", "2026-03-15"),
            Triple(SpendingPeriodPreset.LAST_90_DAYS, "2025-12-16", "2026-03-15"),
            Triple(SpendingPeriodPreset.LAST_12_MONTHS, "2025-04-01", "2026-03-15"),
            Triple(SpendingPeriodPreset.CURRENT_YEAR, "2026-01-01", "2026-03-15"),
            Triple(SpendingPeriodPreset.PREVIOUS_YEAR, "2025-01-01", "2025-12-31"),
        )
        cases.forEach { (preset, expectedFrom, expectedTo) ->
            val window = SpendingPeriodCalculator.resolve(SpendingPeriod(preset), today)
            assertThat(window.from?.toIsoString()).isEqualTo(expectedFrom)
            assertThat(window.to?.toIsoString()).isEqualTo(expectedTo)
        }

        val currentYear = SpendingPeriodCalculator.resolve(
            SpendingPeriod(SpendingPeriodPreset.CURRENT_YEAR),
            today,
        )
        assertThat(currentYear.previousFrom?.toIsoString()).isEqualTo("2025-01-01")
        assertThat(currentYear.previousTo?.toIsoString()).isEqualTo("2025-03-15")
        assertThat(currentYear.comparable).isTrue()

        val previousYear = SpendingPeriodCalculator.resolve(
            SpendingPeriod(SpendingPeriodPreset.PREVIOUS_YEAR),
            today,
        )
        assertThat(previousYear.previousFrom?.toIsoString()).isEqualTo("2024-01-01")
        assertThat(previousYear.previousTo?.toIsoString()).isEqualTo("2024-12-31")

        val last30 = SpendingPeriodCalculator.resolve(
            SpendingPeriod(SpendingPeriodPreset.LAST_30_DAYS),
            today,
        )
        assertThat(last30.previousFrom?.toIsoString()).isEqualTo("2026-01-15")
        assertThat(last30.previousTo?.toIsoString()).isEqualTo("2026-02-13")
    }

    @Test
    public fun `personalizado aceita pontas abertas e rejeita periodo invertido`() {
        val both = SpendingPeriod(
            SpendingPeriodPreset.CUSTOM,
            from = IsoDate.parseIsoOrNull("2026-02-01"),
            to = IsoDate.parseIsoOrNull("2026-02-28"),
        )
        assertThat(SpendingPeriodCalculator.isValid(both)).isTrue()
        val bothWindow = SpendingPeriodCalculator.resolve(both, today)
        assertThat(bothWindow.from?.toIsoString()).isEqualTo("2026-02-01")
        assertThat(bothWindow.to?.toIsoString()).isEqualTo("2026-02-28")
        assertThat(bothWindow.comparable).isTrue()
        assertThat(bothWindow.previousFrom?.toIsoString()).isEqualTo("2026-01-04")
        assertThat(bothWindow.previousTo?.toIsoString()).isEqualTo("2026-01-31")

        val openStart = SpendingPeriod(SpendingPeriodPreset.CUSTOM, to = IsoDate.parseIsoOrNull("2026-02-10"))
        val openStartWindow = SpendingPeriodCalculator.resolve(openStart, today)
        assertThat(openStartWindow.from).isNull()
        assertThat(openStartWindow.to?.toIsoString()).isEqualTo("2026-02-10")
        assertThat(openStartWindow.comparable).isFalse()

        val openEnd = SpendingPeriod(SpendingPeriodPreset.CUSTOM, from = IsoDate.parseIsoOrNull("2026-03-01"))
        val openEndWindow = SpendingPeriodCalculator.resolve(openEnd, today)
        assertThat(openEndWindow.from?.toIsoString()).isEqualTo("2026-03-01")
        assertThat(openEndWindow.to).isNull()
        assertThat(openEndWindow.comparable).isTrue()
        assertThat(openEndWindow.previousFrom?.toIsoString()).isEqualTo("2026-02-14")
        assertThat(openEndWindow.previousTo?.toIsoString()).isEqualTo("2026-02-28")

        val all = SpendingPeriod(SpendingPeriodPreset.CUSTOM)
        val allWindow = SpendingPeriodCalculator.resolve(all, today)
        assertThat(allWindow.from).isNull()
        assertThat(allWindow.to).isNull()
        assertThat(allWindow.comparable).isFalse()

        val inverted = SpendingPeriod(
            SpendingPeriodPreset.CUSTOM,
            from = IsoDate.parseIsoOrNull("2026-03-10"),
            to = IsoDate.parseIsoOrNull("2026-02-01"),
        )
        assertThat(SpendingPeriodCalculator.isValid(inverted)).isFalse()
    }

    @Test
    public fun `total compras agrupamentos e sem valor somam sem duplicar`() {
        val exemplars = listOf(
            exemplar("e1", "HW-1", date = "2026-03-10", price = 10000, shipping = 500, discount = 200),
            exemplar("e2", "HW-2", date = "2026-03-12", price = 5000, status = "SOLD"),
            exemplar("e3", "HW-3", date = "2026-02-20", price = 2000, seriesId = null, seriesName = null),
            exemplar("e4", "HW-4", date = "2026-03-14", price = null, shipping = 300),
            exemplar("e5", "HW-5", date = "2026-01-01", price = 99999),
            exemplar("e6", "HW-6", date = null, price = 7777, status = "TRADED"),
        )

        val report = SpendingReportCalculator.build(
            exemplars = exemplars,
            period = SpendingPeriod(SpendingPeriodPreset.LAST_30_DAYS),
            today = today,
        )

        assertThat(report.from?.toIsoString()).isEqualTo("2026-02-14")
        assertThat(report.to?.toIsoString()).isEqualTo("2026-03-15")
        assertThat(report.totalCents).isEqualTo(17300L)
        assertThat(report.purchases).isEqualTo(3)
        assertThat(report.withoutValue.map { it.internalCode }).containsExactly("HW-4")
        assertThat(report.consideredCount).isEqualTo(4)
        assertThat(report.exitedCount).isEqualTo(1)

        assertThat(report.byMonth.map { it.yearMonth }).containsExactly("2026-02", "2026-03").inOrder()
        assertThat(report.byMonth.map { it.totalCents }).containsExactly(2000L, 15300L).inOrder()
        assertThat(report.byManufacturer.sumOf { it.totalCents }).isEqualTo(report.totalCents)
        assertThat(report.bySeries.sumOf { it.totalCents }).isEqualTo(report.totalCents)
        assertThat(report.byMonth.sumOf { it.totalCents }).isEqualTo(report.totalCents)
        assertThat(report.byManufacturer.single().label).isEqualTo("Hot Wheels")
        assertThat(report.byManufacturer.single().purchases).isEqualTo(3)
        assertThat(report.bySeries.map { it.label }).containsExactly("Mainline", "Sem série").inOrder()
        assertThat(report.bySeries.first { it.label == "Mainline" }.totalCents).isEqualTo(15300L)
        assertThat(report.bySeries.first { it.label == "Sem série" }.totalCents).isEqualTo(2000L)
        assertThat(report.byManufacturer.single().members.map { it.internalCode })
            .containsExactly("HW-1", "HW-2", "HW-3")
        assertThat(report.bySeries.flatMap { it.members }.map { it.exemplarId }.distinct()).hasSize(3)
    }

    @Test
    public fun `meses zerados aparecem so quando as duas pontas estao definidas`() {
        val exemplars = listOf(
            exemplar("e1", "HW-1", date = "2026-02-10", price = 1000),
            exemplar("e2", "HW-2", date = "2026-04-05", price = 2000),
        )

        val closed = SpendingReportCalculator.build(
            exemplars = exemplars,
            period = SpendingPeriod(
                SpendingPeriodPreset.CUSTOM,
                from = IsoDate.parseIsoOrNull("2026-01-15"),
                to = IsoDate.parseIsoOrNull("2026-04-10"),
            ),
            today = today,
        )
        assertThat(closed.byMonth.map { it.yearMonth })
            .containsExactly("2026-01", "2026-02", "2026-03", "2026-04").inOrder()
        assertThat(closed.byMonth.map { it.totalCents })
            .containsExactly(0L, 1000L, 0L, 2000L).inOrder()
        assertThat(closed.byMonth.first { it.yearMonth == "2026-01" }.purchases).isEqualTo(0)
        assertThat(closed.byMonth.sumOf { it.totalCents }).isEqualTo(closed.totalCents)

        val open = SpendingReportCalculator.build(
            exemplars = exemplars,
            period = SpendingPeriod(
                SpendingPeriodPreset.CUSTOM,
                from = IsoDate.parseIsoOrNull("2026-01-15"),
            ),
            today = today,
        )
        assertThat(open.byMonth.map { it.yearMonth }).containsExactly("2026-02", "2026-04").inOrder()
        assertThat(open.byMonth.map { it.totalCents }).containsExactly(1000L, 2000L).inOrder()
    }

    @Test
    public fun `comparacao usa janela anterior e trata anterior zero`() {
        val exemplars = listOf(
            exemplar("e1", "HW-1", date = "2026-03-10", price = 10000),
            exemplar("e2", "HW-2", date = "2026-01-20", price = 4000),
        )

        val report = SpendingReportCalculator.build(
            exemplars = exemplars,
            period = SpendingPeriod(SpendingPeriodPreset.LAST_30_DAYS),
            today = today,
        )
        assertThat(report.totalCents).isEqualTo(10000L)
        val comparison = report.comparison!!
        assertThat(comparison.comparable).isTrue()
        assertThat(comparison.previousTotalCents).isEqualTo(4000L)
        assertThat(comparison.differenceCents).isEqualTo(6000L)
        assertThat(comparison.percentTenths).isEqualTo(1500L)

        val withoutPrevious = SpendingReportCalculator.build(
            exemplars = listOf(exemplar("e1", "HW-1", date = "2026-03-10", price = 10000)),
            period = SpendingPeriod(SpendingPeriodPreset.CURRENT_YEAR),
            today = today,
        )
        val noBase = withoutPrevious.comparison!!
        assertThat(noBase.comparable).isTrue()
        assertThat(noBase.previousTotalCents).isEqualTo(0L)
        assertThat(noBase.differenceCents).isEqualTo(10000L)
        assertThat(noBase.percentTenths).isNull()

        val noStart = SpendingReportCalculator.build(
            exemplars = exemplars,
            period = SpendingPeriod(SpendingPeriodPreset.CUSTOM),
            today = today,
        )
        assertThat(noStart.comparison).isNull()
    }

    @Test
    public fun `filtros por dimensao faixa e localizacao recalculam totais`() {
        val locations = listOf(
            ReportLocation("loc1", "Estante", null),
            ReportLocation("loc2", "Prateleira", "loc1"),
        )
        val exemplars = listOf(
            exemplar(
                "e1",
                "HW-1",
                date = "2026-03-10",
                price = 10000,
                manufacturer = "mf1",
                manufacturerName = "Hot Wheels",
                condition = "SEALED",
                locationId = "loc2",
            ),
            exemplar(
                "e2",
                "HW-2",
                date = "2026-03-11",
                price = 5000,
                manufacturer = "mf1",
                manufacturerName = "Hot Wheels",
                condition = "LOOSE",
                locationId = null,
            ),
            exemplar(
                "e3",
                "MB-1",
                date = "2026-03-12",
                price = 3000,
                manufacturer = "mf2",
                manufacturerName = "Matchbox",
                condition = "SEALED",
                locationId = "loc1",
            ),
        )

        val filtered = SpendingReportCalculator.build(
            exemplars = exemplars,
            period = SpendingPeriod(SpendingPeriodPreset.LAST_30_DAYS),
            filter = SpendingFilter(
                manufacturerId = "mf1",
                condition = "SEALED",
                locationId = "loc1",
                minValueCents = 10000,
                maxValueCents = 10000,
            ),
            locations = locations,
            today = today,
        )
        assertThat(filtered.totalCents).isEqualTo(10000L)
        assertThat(filtered.purchases).isEqualTo(1)
        assertThat(filtered.byManufacturer.single().totalCents).isEqualTo(10000L)

        val empty = SpendingReportCalculator.build(
            exemplars = exemplars,
            period = SpendingPeriod(SpendingPeriodPreset.LAST_30_DAYS),
            filter = SpendingFilter(condition = "DAMAGED"),
            today = today,
        )
        assertThat(empty.isEmpty).isTrue()
        assertThat(empty.totalCents).isEqualTo(0L)
        assertThat(empty.purchases).isEqualTo(0)
        assertThat(empty.byMonth).isEmpty()
        assertThat(empty.byManufacturer).isEmpty()
    }

    @Test
    public fun `preco zero e compra valida e ausencia de preco nao`() {
        val exemplars = listOf(
            exemplar("e1", "HW-1", date = "2026-03-10", price = 0),
            exemplar("e2", "HW-2", date = "2026-03-11", price = null, shipping = 500),
        )

        val report = SpendingReportCalculator.build(
            exemplars = exemplars,
            period = SpendingPeriod(SpendingPeriodPreset.LAST_30_DAYS),
            today = today,
        )

        assertThat(report.purchases).isEqualTo(1)
        assertThat(report.totalCents).isEqualTo(0L)
        assertThat(report.withoutValue.map { it.internalCode }).containsExactly("HW-2")
        assertThat(report.byMonth.map { it.yearMonth }).containsExactly("2026-02", "2026-03").inOrder()
        assertThat(report.byMonth.map { it.purchases }).containsExactly(0, 1).inOrder()
        assertThat(report.byMonth.last().totalCents).isEqualTo(0L)
    }

    @Test
    public fun `normalizacao e so de exibicao e ticket medio fecha com o total`() {
        val exemplars = listOf(
            exemplar("a", "HW-A", date = "2026-03-10", price = 3000, manufacturerName = "Hot Wheels"),
            exemplar("b", "HW-B", date = "2026-03-11", price = 2000, manufacturerName = "hotwheels", seriesName = "HW Race Day"),
        )
        val report = SpendingReportCalculator.build(
            exemplars = exemplars,
            period = SpendingPeriod(SpendingPeriodPreset.CURRENT_YEAR),
            today = today,
        )

        val group = report.byManufacturer.single()
        assertThat(group.normalized).isTrue()
        assertThat(group.members.map { it.manufacturerName })
            .containsExactly("Hot Wheels", "hotwheels").inOrder()
        assertThat(group.averageTicketCents).isEqualTo(2500L)
        assertThat(report.byMonth.sumOf { it.totalCents }).isEqualTo(report.totalCents)
        assertThat(report.bySeries.sumOf { it.totalCents }).isEqualTo(report.totalCents)
        val shareTenths = ReportMath.percentTenths(group.totalCents, report.totalCents)
        assertThat(shareTenths).isEqualTo(1000L)
    }

    private fun exemplar(
        id: String,
        code: String,
        date: String?,
        price: Long?,
        shipping: Long? = null,
        discount: Long? = null,
        status: String = "OWNED",
        manufacturer: String = "mf1",
        manufacturerName: String = "Hot Wheels",
        seriesId: String? = "s1",
        seriesName: String? = "Mainline",
        condition: String = "SEALED",
        locationId: String? = null,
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
        acquisitionDate = date,
        acquisitionPriceCents = price,
        acquisitionShippingCents = shipping,
        acquisitionDiscountCents = discount,
    )
}
