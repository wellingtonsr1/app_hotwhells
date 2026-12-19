package br.com.diecastcollector.feature.reports

import br.com.diecastcollector.R
import br.com.diecastcollector.domain.model.ReportGrouping
import com.google.common.truth.Truth.assertThat
import org.junit.Test

/** Hub e componentes comuns: lista dos seis relatórios e regras puras (T006/T007). */
public class ReportsHubModelTest {

    @Test
    public fun `hub lista os seis relatorios na ordem RF01 a RF06`() {
        val items = reportHubItems()

        assertThat(items.map { it.kind }).containsExactly(
            ReportKind.COMPOSITION,
            ReportKind.PRICIEST,
            ReportKind.SPENDING,
            ReportKind.DUPLICATES,
            ReportKind.VALUATIONS,
            ReportKind.COMPLETION,
        ).inOrder()
        assertThat(items.map { it.titleRes }).containsExactly(
            R.string.report_composition_screen_title,
            R.string.report_priciest_title,
            R.string.report_spending_title,
            R.string.report_duplicates_title,
            R.string.report_valuations_title,
            R.string.report_completion_title,
        ).inOrder()
        assertThat(items.map { it.descriptionRes }.distinct()).hasSize(6)
    }

    @Test
    public fun `filtro comum usa selecao unica por dimensao e limpar`() {
        val filter = ReportFilter(
            dimension = "fabricante",
            selections = mapOf("fabricante" to "Hot Wheels"),
        )

        assertThat(filter.isActive).isTrue()
        assertThat(filter.withSelection("fabricante", "Hot Wheels").selections)
            .containsExactly("fabricante", "Hot Wheels")
        assertThat(filter.withSelection("fabricante", "Hot Wheels").countActive).isEqualTo(1)
        assertThat(filter.cleared().isActive).isFalse()
        assertThat(filter.withSelection("fabricante", "Outro").isSingleValue).isTrue()
    }

    @Test
    public fun `barra nativa normaliza pelo maior valor e trata zero`() {
        assertThat(reportBarFraction(50, 100)).isWithin(0.0001f).of(0.5f)
        assertThat(reportBarFraction(100, 100)).isWithin(0.0001f).of(1f)
        assertThat(reportBarFraction(150, 100)).isWithin(0.0001f).of(1f)
        assertThat(reportBarFraction(10, 0)).isWithin(0.0001f).of(0f)
    }

    @Test
    public fun `seis agrupamentos do RF01 estao declarados`() {
        assertThat(ReportGrouping.entries).containsExactly(
            ReportGrouping.MANUFACTURER,
            ReportGrouping.SERIES,
            ReportGrouping.SCALE,
            ReportGrouping.MANUFACTURER_SERIES,
            ReportGrouping.MANUFACTURER_SCALE,
            ReportGrouping.SERIES_SCALE,
        )
    }
}
