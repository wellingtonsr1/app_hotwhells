package br.com.diecastcollector.feature.reports

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import br.com.diecastcollector.testing.WindowSizeFrame
import br.com.diecastcollector.domain.model.CompositionOptionsBuilder
import br.com.diecastcollector.domain.model.ReportExemplar
import br.com.diecastcollector.domain.model.ValuationFilter
import br.com.diecastcollector.domain.model.ValuationReportCalculator
import br.com.diecastcollector.domain.model.ValuationSortOrder
import br.com.diecastcollector.ui.theme.DiecastTheme
import com.google.common.truth.Truth.assertThat
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** RF05 Modelos mais valorizados: indicadores, sinal, ordenação e ficha (T030). */
@RunWith(AndroidJUnit4::class)
public class ValuationReportUiTest {

    @get:Rule
    public val composeRule = createComposeRule()

    @Test
    public fun indicadoresSinalDesvalorizacaoEAberturaDaFicha() {
        var opened: String? = null
        composeRule.setContent {
            DiecastTheme { StatefulValuations(onOpenExemplar = { opened = it }) }
        }

        scrollToTag(ValuationTags.metric("complete"))
        composeRule.onNodeWithTag(ValuationTags.metric("complete")).assertIsDisplayed()
        composeRule.onNodeWithTag(ValuationTags.metric("appreciated")).assertExists()
        composeRule.onNodeWithTag(ValuationTags.metric("depreciated")).assertExists()
        composeRule.onNodeWithTag(ValuationTags.metric("stable")).assertExists()
        composeRule.onNodeWithTag(ValuationTags.metric("insufficient")).assertExists()
        composeRule.onNodeWithTag(ValuationTags.metric("inconsistent")).assertExists()
        composeRule.onNodeWithText("Com base completa").assertExists()
        composeRule.onNodeWithText("Sem dados suficientes").assertExists()

        scrollToTag(ValuationTags.item("e2"))
        composeRule.onNodeWithTag(ValuationTags.item("e2"))
            .assertIsDisplayed()
        composeRule.onNodeWithText("Variação percentual: -20,0% · desvalorização")
            .assertExists()
        scrollToTag(ValuationTags.item("e1"))
        composeRule.onNodeWithTag(ValuationTags.item("e1")).performClick()
        assertThat(opened).isEqualTo("e1")
    }

    @Test
    public fun custoZeroMostraPercentualNaoCalculavelEAlternaOrdem() {
        composeRule.setContent {
            DiecastTheme { StatefulValuations() }
        }

        scrollToTag(ValuationTags.item("e4"))
        composeRule.onNodeWithText(
            "Variação percentual: não calculável (aquisição igual a zero)",
        ).assertExists()

        scrollToTag(ValuationTags.order(ValuationSortOrder.ABSOLUTE))
        composeRule.onNodeWithTag(ValuationTags.order(ValuationSortOrder.ABSOLUTE))
            .performClick()
        composeRule.onNodeWithTag(ValuationTags.order(ValuationSortOrder.ABSOLUTE))
            .assertIsSelected()
    }

    @Test
    public fun exportacaoVisivelCompactaComFonte200EExpandida() {
        val width = mutableStateOf(360.dp)
        val fontScale = mutableStateOf(2f)
        composeRule.setContent {
            DiecastTheme {
                WindowSizeFrame(width = width.value, height = 600.dp, fontScale = fontScale.value) {
                    StatefulValuations()
                }
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag(ValuationTags.LIST)
            .performScrollToNode(hasTestTag(ValuationTags.EXPORT))
        composeRule.onNodeWithTag(ValuationTags.EXPORT)
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)

        width.value = 1000.dp
        fontScale.value = 1f
        composeRule.waitForIdle()
        composeRule.onNodeWithTag(ValuationTags.LIST)
            .performScrollToNode(hasTestTag(ValuationTags.EXPORT))
        composeRule.onNodeWithTag(ValuationTags.EXPORT).assertIsDisplayed()
    }

    @Test
    public fun filtrosRecolhemPreservamSelecaoEClearReinicia() {
        composeRule.setContent {
            DiecastTheme { StatefulValuations() }
        }

        scrollToText("Limpar filtros")
        composeRule.onNodeWithText("Limpar filtros").assertIsNotEnabled()
        scrollToTag(ValuationTags.filterHeader("manufacturer"))
        composeRule.onNodeWithTag(ValuationTags.filterOption("manufacturer", "mf1"))
            .assertDoesNotExist()

        composeRule.onNodeWithTag(ValuationTags.filterHeader("manufacturer"))
            .performClick()
        composeRule.onNodeWithTag(ValuationTags.filterOption("manufacturer", "mf1"))
            .performClick()
            .assertIsSelected()
        composeRule.onNodeWithTag(ValuationTags.filterHeader("manufacturer"))
            .assertTextContains("1 selecionado", substring = true)

        scrollToTag(ValuationTags.filterHeader("period"))
        composeRule.onNodeWithText("De (dd/mm/aaaa)").assertDoesNotExist()
        composeRule.onNodeWithTag(ValuationTags.filterHeader("period")).performClick()
        composeRule.onNodeWithText("De (dd/mm/aaaa)").assertExists()

        scrollToText("Limpar filtros")
        composeRule.onNodeWithText("Limpar filtros")
            .assertIsEnabled()
            .performClick()
        scrollToText("Limpar filtros")
        composeRule.onNodeWithText("Limpar filtros").assertIsNotEnabled()
        composeRule.onNodeWithText("1 selecionado").assertDoesNotExist()
        composeRule.onNodeWithText("De (dd/mm/aaaa)").assertDoesNotExist()
    }

    private fun scrollToTag(tag: String) {
        composeRule.onNodeWithTag(ValuationTags.LIST).performScrollToNode(hasTestTag(tag))
    }

    private fun scrollToText(text: String) {
        composeRule.onNodeWithTag(ValuationTags.LIST).performScrollToNode(hasText(text))
    }

    @Composable
    private fun StatefulValuations(onOpenExemplar: (String) -> Unit = {}) {
        var order by remember { mutableStateOf(ValuationSortOrder.PERCENT) }
        var filter by remember { mutableStateOf(ValuationFilter()) }
        val exemplars = remember { sampleExemplars() }
        val report = remember(order) {
            ValuationReportCalculator.build(
                exemplars = exemplars,
                order = order,
                filter = filter,
            )
        }
        val options = remember { CompositionOptionsBuilder.from(exemplars, emptyList()) }
        ValuationContent(
            state = ValuationUiState(
                loading = false,
                baseIsEmpty = false,
                order = order,
                filter = filter,
                options = options,
                report = report,
            ),
            onBack = {},
            onSelectOrder = { order = it },
            onFilterChange = { filter = it },
            onClearFilters = { filter = ValuationFilter() },
            onFromDateChange = {},
            onToDateChange = {},
            onMinValueChange = {},
            onMaxValueChange = {},
            onOpenExemplar = onOpenExemplar,
        )
    }

    private fun sampleExemplars(): List<ReportExemplar> = listOf(
        exemplar("e1", "HW-1", price = 10000, valuation = 13000),
        exemplar("e2", "HW-2", price = 10000, valuation = 8000),
        exemplar("e3", "HW-3", price = 10000, valuation = 10000),
        exemplar("e4", "HW-4", price = 0, valuation = 5000),
        exemplar("e5", "HW-5", price = null, valuation = 5000),
        exemplar("e6", "HW-6", price = 10000, valuation = null),
        exemplar(
            "e7",
            "HW-7",
            price = 10000,
            valuation = 9000,
            acquisitionDate = "2026-03-01",
            valuationDate = "2026-02-01",
        ),
    )

    private fun exemplar(
        id: String,
        code: String,
        price: Long?,
        valuation: Long?,
        acquisitionDate: String = "2026-01-10",
        valuationDate: String = "2026-01-15",
    ): ReportExemplar = ReportExemplar(
        exemplarId = id,
        internalCode = code,
        modelId = "cm-$id",
        modelName = "Modelo $id",
        manufacturerId = "mf1",
        manufacturerName = "Hot Wheels",
        seriesId = "s1",
        seriesName = "Mainline",
        scale = "1:64",
        variantId = "v-$id",
        colorName = "Vermelho",
        releaseYear = 2024,
        condition = "SEALED",
        status = "OWNED",
        acquisitionDate = if (price != null) acquisitionDate else null,
        acquisitionPriceCents = price,
        valuationValueCents = valuation,
        valuationDate = if (valuation != null) valuationDate else null,
        valuationSource = if (valuation != null) "Fonte" else null,
    )
}
