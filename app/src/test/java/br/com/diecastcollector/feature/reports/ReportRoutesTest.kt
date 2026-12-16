package br.com.diecastcollector.feature.reports

import br.com.diecastcollector.navigation.Destination
import com.google.common.truth.Truth.assertThat
import java.io.File
import org.junit.Test

/** Rotas do hub e dos seis relatórios (T005, FR-6001/FR-6002/FR-6003). */
public class ReportRoutesTest {

    @Test
    public fun `hub mantem a rota atual e as cinco abas`() {
        assertThat(Destination.Reports.route).isEqualTo("settings/reports")
        val tabs = listOf(
            Destination.Dashboard,
            Destination.Catalog,
            Destination.Wishlist,
            Destination.Finance,
            Destination.Settings,
        )
        assertThat(tabs.map { it.route }).containsExactly(
            "dashboard", "catalog", "wishlist", "finance", "settings",
        )
    }

    @Test
    public fun `seis relatorios tem rotas proprias abaixo do hub`() {
        val routes = listOf(
            Destination.ReportComposition,
            Destination.ReportPriciest,
            Destination.ReportSpending,
            Destination.ReportDuplicates,
            Destination.ReportValuations,
            Destination.ReportCompletion,
        ).map { it.route }

        assertThat(routes).containsExactly(
            "settings/reports/composition",
            "settings/reports/priciest",
            "settings/reports/spending",
            "settings/reports/duplicates",
            "settings/reports/valuations",
            "settings/reports/completion",
        )
        assertThat(routes).containsNoDuplicates()
        assertThat(routes).doesNotContain(Destination.Reports.route)
    }

    @Test
    public fun `AppNavHost declara o hub e os seis relatorios`() {
        val source = listOf(
            File("src/main/java/br/com/diecastcollector/navigation/AppNavHost.kt"),
            File("app/src/main/java/br/com/diecastcollector/navigation/AppNavHost.kt"),
        ).first { it.isFile }.readText()

        listOf(
            "Destination.Reports.route",
            "Destination.ReportComposition.route",
            "Destination.ReportPriciest.route",
            "Destination.ReportSpending.route",
            "Destination.ReportDuplicates.route",
            "Destination.ReportValuations.route",
            "Destination.ReportCompletion.route",
        ).forEach { route ->
            assertThat(source).contains("composable($route)")
        }
    }
}
