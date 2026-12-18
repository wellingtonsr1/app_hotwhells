package br.com.diecastcollector.domain.model

import com.google.common.truth.Truth.assertThat
import org.junit.Test

/**
 * RF01 — composição da coleção (T011, FR-6020–FR-6028, RC-02/RC-03).
 *
 * Cobre os itens 1–5 da estratégia de testes: fabricante, série vs «Sem série»,
 * escala, modelos distintos vs exemplares e vazio sem 0%.
 */
public class CompositionReportTest {

    @Test
    public fun `agrupa por fabricante com contagens e percentuais exatos`() {
        val exemplars = listOf(
            exemplar("e1", model = "cm1", manufacturer = "mf1", manufacturerName = "Hot Wheels", scale = "1:64"),
            exemplar("e2", model = "cm1", manufacturer = "mf1", manufacturerName = "Hot Wheels", scale = "1:64", status = "SOLD"),
            exemplar("e3", model = "cm2", manufacturer = "mf1", manufacturerName = "Hot Wheels", scale = "1:64"),
            exemplar("e4", model = "cm3", manufacturer = "mf2", manufacturerName = "Matchbox", scale = "1:64"),
        )

        val report = CompositionReportCalculator.build(exemplars, ReportGrouping.MANUFACTURER)

        assertThat(report.totalModels).isEqualTo(3)
        assertThat(report.totalExemplars).isEqualTo(4)
        assertThat(report.groupCount).isEqualTo(2)
        assertThat(report.exitedCount).isEqualTo(1)
        assertThat(report.groups).hasSize(2)

        val hotWheels = report.groups[0]
        assertThat(hotWheels.label).isEqualTo("Hot Wheels")
        assertThat(hotWheels.distinctModels).isEqualTo(2)
        assertThat(hotWheels.exemplars).isEqualTo(3)
        assertThat(hotWheels.percentTenths).isEqualTo(750L)
        assertThat(report.membersByKey[hotWheels.key]).hasSize(3)

        val matchbox = report.groups[1]
        assertThat(matchbox.label).isEqualTo("Matchbox")
        assertThat(matchbox.distinctModels).isEqualTo(1)
        assertThat(matchbox.exemplars).isEqualTo(1)
        assertThat(matchbox.percentTenths).isEqualTo(250L)
    }

    @Test
    public fun `serie e sem serie ficam separadas`() {
        val exemplars = listOf(
            exemplar("e1", seriesId = "s1", seriesName = "Mainline"),
            exemplar("e2", seriesId = "s1", seriesName = "Mainline"),
            exemplar("e3", seriesId = null, seriesName = null, model = "cm2"),
        )

        val report = CompositionReportCalculator.build(exemplars, ReportGrouping.SERIES)

        assertThat(report.groups.map { it.label }).containsExactly("Mainline", "Sem série").inOrder()
        assertThat(report.groups[0].exemplars).isEqualTo(2)
        val withoutSeries = report.groups[1]
        assertThat(withoutSeries.key).isEqualTo("series:${CompositionFilter.NO_SERIES}")
        assertThat(withoutSeries.exemplars).isEqualTo(1)
        assertThat(withoutSeries.percentTenths).isEqualTo(333L)

        val onlyWithoutSeries = CompositionReportCalculator.build(
            exemplars,
            ReportGrouping.SERIES,
            filter = CompositionFilter(seriesId = CompositionFilter.NO_SERIES),
        )
        assertThat(onlyWithoutSeries.groups.map { it.label }).containsExactly("Sem série")
        assertThat(onlyWithoutSeries.totalExemplars).isEqualTo(1)
        assertThat(onlyWithoutSeries.groups.single().percentTenths).isEqualTo(1000L)
    }

    @Test
    public fun `agrupa por escala com o valor cadastrado`() {
        val exemplars = listOf(
            exemplar("e1", scale = "1:64"),
            exemplar("e2", scale = "1:64", model = "cm2"),
            exemplar("e3", scale = "1:18", model = "cm3"),
        )

        val report = CompositionReportCalculator.build(exemplars, ReportGrouping.SCALE)

        assertThat(report.groups.map { it.label }).containsExactly("1:64", "1:18").inOrder()
        assertThat(report.groups[0].exemplars).isEqualTo(2)
        assertThat(report.groups[0].percentTenths).isEqualTo(667L)
        assertThat(report.groups[1].exemplars).isEqualTo(1)
        assertThat(report.groups[1].percentTenths).isEqualTo(333L)

        val combined = CompositionReportCalculator.build(exemplars, ReportGrouping.MANUFACTURER_SCALE)
        assertThat(combined.groups.map { it.label })
            .containsExactly("Hot Wheels · 1:64", "Hot Wheels · 1:18").inOrder()
    }

    @Test
    public fun `modelos distintos nao confundem com exemplares`() {
        val exemplars = listOf(
            exemplar("e1", model = "cm1", variantId = "v1"),
            exemplar("e2", model = "cm1", variantId = "v1"),
            exemplar("e3", model = "cm2", variantId = "v2", seriesId = "s2", seriesName = "Premium"),
        )

        val report = CompositionReportCalculator.build(exemplars, ReportGrouping.MANUFACTURER)

        assertThat(report.totalModels).isEqualTo(2)
        assertThat(report.totalExemplars).isEqualTo(3)
        assertThat(report.groups.single().distinctModels).isEqualTo(2)
        assertThat(report.groups.single().exemplars).isEqualTo(3)
        assertThat(report.groups.single().percentTenths).isEqualTo(1000L)
    }

    @Test
    public fun `todos os status entram na contagem`() {
        val exemplars = listOf(
            exemplar("e1", status = "OWNED"),
            exemplar("e2", status = "SOLD"),
            exemplar("e3", status = "TRADED"),
            exemplar("e4", status = "ARCHIVED"),
        )

        val report = CompositionReportCalculator.build(exemplars, ReportGrouping.MANUFACTURER)

        assertThat(report.totalExemplars).isEqualTo(4)
        assertThat(report.exitedCount).isEqualTo(3)
        assertThat(report.groups.single().exemplars).isEqualTo(4)
        assertThat(report.groups.single().percentTenths).isEqualTo(1000L)
    }

    @Test
    public fun `vazio mostra sem dados e nao zero por cento`() {
        val report = CompositionReportCalculator.build(emptyList(), ReportGrouping.MANUFACTURER)

        assertThat(report.isEmpty).isTrue()
        assertThat(report.totalModels).isEqualTo(0)
        assertThat(report.totalExemplars).isEqualTo(0)
        assertThat(report.groups).isEmpty()
        assertThat(report.groups.mapNotNull { it.percentTenths }).isEmpty()
    }

    @Test
    public fun `filtros combinam por e e recalculam base e percentual`() {
        val locations = listOf(
            ReportLocation("loc1", "Estante", null),
            ReportLocation("loc2", "Prateleira", "loc1"),
            ReportLocation("loc3", "Caixa", null),
        )
        val exemplars = listOf(
            exemplar("e1", manufacturer = "mf1", manufacturerName = "Hot Wheels", condition = "SEALED", locationId = "loc2"),
            exemplar("e2", manufacturer = "mf1", manufacturerName = "Hot Wheels", condition = "LOOSE", locationId = "loc1"),
            exemplar("e3", manufacturer = "mf1", manufacturerName = "Hot Wheels", condition = "SEALED", locationId = "loc3", model = "cm2"),
            exemplar("e4", manufacturer = "mf2", manufacturerName = "Matchbox", condition = "SEALED", locationId = "loc3", model = "cm3"),
        )

        val byManufacturerAndCondition = CompositionReportCalculator.build(
            exemplars,
            ReportGrouping.MANUFACTURER,
            filter = CompositionFilter(manufacturerId = "mf1", condition = "SEALED"),
            locations = locations,
        )
        assertThat(byManufacturerAndCondition.totalExemplars).isEqualTo(2)
        assertThat(byManufacturerAndCondition.groups.single().percentTenths).isEqualTo(1000L)

        val byParentLocation = CompositionReportCalculator.build(
            exemplars,
            ReportGrouping.MANUFACTURER,
            filter = CompositionFilter(locationId = "loc1"),
            locations = locations,
        )
        assertThat(byParentLocation.totalExemplars).isEqualTo(2)
        assertThat(byParentLocation.groups.single().label).isEqualTo("Hot Wheels")

        val emptyResult = CompositionReportCalculator.build(
            exemplars,
            ReportGrouping.MANUFACTURER,
            filter = CompositionFilter(manufacturerId = "mf2", condition = "DAMAGED"),
            locations = locations,
        )
        assertThat(emptyResult.totalExemplars).isEqualTo(0)
        assertThat(emptyResult.groups).isEmpty()
    }

    @Test
    public fun `opcoes de filtro incluem sem serie e valores presentes`() {
        val exemplars = listOf(
            exemplar("e1", manufacturer = "mf1", manufacturerName = "Hot Wheels", seriesId = "s1", seriesName = "Mainline"),
            exemplar("e2", manufacturer = "mf1", manufacturerName = "Hot Wheels", seriesId = null, seriesName = null),
        )

        val options = CompositionOptionsBuilder.from(exemplars, emptyList())

        assertThat(options.manufacturers.map { it.value }).containsExactly("mf1")
        assertThat(options.series.map { it.label }).containsExactly("Mainline", "Sem série").inOrder()
        assertThat(options.series.last().value).isEqualTo(CompositionFilter.NO_SERIES)
        assertThat(options.scales.map { it.value }).containsExactly("1:64")
        assertThat(options.conditions).containsExactly("SEALED")
    }

    @Test
    public fun `combinacoes usam os nomes das dimensoes no rotulo`() {
        val exemplars = listOf(
            exemplar("e1", seriesId = "s1", seriesName = "Mainline", scale = "1:64"),
            exemplar("e2", seriesId = null, seriesName = null, scale = "1:18", model = "cm2"),
        )

        val manufacturerSeries = CompositionReportCalculator.build(exemplars, ReportGrouping.MANUFACTURER_SERIES)
        assertThat(manufacturerSeries.groups.map { it.label })
            .containsExactly("Hot Wheels · Mainline", "Hot Wheels · Sem série").inOrder()

        val seriesScale = CompositionReportCalculator.build(exemplars, ReportGrouping.SERIES_SCALE)
        assertThat(seriesScale.groups.map { it.label })
            .containsExactly("Mainline · 1:64", "Sem série · 1:18").inOrder()
    }

    @Test
    public fun `normaliza fabricante so na exibicao e preserva os dados originais`() {
        val exemplars = listOf(
            exemplar("e1", model = "cm1", manufacturer = "m1", manufacturerName = "Hot Wheels"),
            exemplar("e2", model = "cm2", manufacturer = "m2", manufacturerName = "hotwheels"),
        )

        val report = CompositionReportCalculator.build(exemplars, ReportGrouping.MANUFACTURER)

        assertThat(report.groups).hasSize(1)
        val group = report.groups.single()
        assertThat(group.key).isEqualTo("manufacturer:hotwheels")
        assertThat(group.label).isEqualTo("Hot Wheels")
        assertThat(group.exemplars).isEqualTo(2)
        assertThat(group.distinctModels).isEqualTo(2)
        assertThat(group.normalized).isTrue()
        assertThat(report.totalExemplars).isEqualTo(2)
        assertThat(report.groups.sumOf { it.exemplars }).isEqualTo(report.totalExemplars)
        assertThat(group.percentTenths).isEqualTo(1000L)

        val options = CompositionOptionsBuilder.from(exemplars, emptyList())
        assertThat(options.manufacturers.map { it.value }).containsExactly("m1", "m2")
        assertThat(options.manufacturers.map { it.label })
            .containsExactly("Hot Wheels", "hotwheels")
        assertThat(exemplars.map { it.manufacturerName })
            .containsExactly("Hot Wheels", "hotwheels").inOrder()
    }

    @Test
    public fun `normaliza serie ignorando o prefixo hw so na exibicao`() {
        val exemplars = listOf(
            exemplar("e1", seriesId = "s1", seriesName = "HW Race Day"),
            exemplar("e2", model = "cm2", seriesId = "s2", seriesName = "Race Day"),
        )

        val report = CompositionReportCalculator.build(exemplars, ReportGrouping.SERIES)

        val group = report.groups.single()
        assertThat(group.key).isEqualTo("series:raceday")
        assertThat(group.label).isEqualTo("Race Day")
        assertThat(group.exemplars).isEqualTo(2)
        assertThat(report.totalModels).isEqualTo(2)
        assertThat(exemplars.map { it.seriesName })
            .containsExactly("HW Race Day", "Race Day").inOrder()
    }

    @Test
    public fun `normaliza nos agrupamentos combinados sem juntar nomes parecidos`() {
        val exemplars = listOf(
            exemplar("e1", manufacturer = "m1", manufacturerName = "Hot Wheels", seriesId = "s1", seriesName = "HW Race Day"),
            exemplar("e2", model = "cm2", manufacturer = "m2", manufacturerName = "hotwheels", seriesId = "s2", seriesName = "Race Day"),
            exemplar("e3", model = "cm3", manufacturer = "m3", manufacturerName = "hotweels", seriesId = "s3", seriesName = "Race Day"),
        )

        val combined = CompositionReportCalculator.build(exemplars, ReportGrouping.MANUFACTURER_SERIES)
        val together = combined.groups.first { it.key == "manufacturer:hotwheels|series:raceday" }
        assertThat(together.exemplars).isEqualTo(2)
        assertThat(together.normalized).isTrue()
        assertThat(together.label).isEqualTo("Hot Wheels · Race Day")

        val apart = combined.groups.single { it.label.startsWith("hotweels") }
        assertThat(apart.exemplars).isEqualTo(1)
        assertThat(apart.normalized).isFalse()

        val byManufacturer = CompositionReportCalculator.build(exemplars, ReportGrouping.MANUFACTURER)
        assertThat(byManufacturer.groups.map { it.label })
            .containsExactly("Hot Wheels", "hotweels").inOrder()
        assertThat(byManufacturer.totalModels).isEqualTo(3)
        assertThat(byManufacturer.groups.sumOf { it.exemplars }).isEqualTo(3)
    }

    private fun exemplar(
        id: String,
        model: String = "cm1",
        manufacturer: String = "mf1",
        manufacturerName: String = "Hot Wheels",
        seriesId: String? = "s1",
        seriesName: String? = "Mainline",
        scale: String = "1:64",
        variantId: String = if (model == "cm1") "v1" else "v-$model",
        status: String = "OWNED",
        condition: String = "SEALED",
        locationId: String? = null,
    ): ReportExemplar = ReportExemplar(
        exemplarId = id,
        internalCode = "CODE-$id",
        modelId = model,
        modelName = "Modelo $model",
        manufacturerId = manufacturer,
        manufacturerName = manufacturerName,
        seriesId = seriesId,
        seriesName = seriesName,
        scale = scale,
        variantId = variantId,
        colorName = "Vermelho",
        releaseYear = 2024,
        condition = condition,
        status = status,
        locationId = locationId,
        locationName = null,
    )
}
