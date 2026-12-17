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
import androidx.compose.ui.test.assertIsNotSelected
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
import br.com.diecastcollector.domain.model.PriceBase
import br.com.diecastcollector.domain.model.PriceRankingFilter
import br.com.diecastcollector.domain.model.PriceRankingReportCalculator
import br.com.diecastcollector.domain.model.PriceSortOrder
import br.com.diecastcollector.domain.model.ReportExemplar
import br.com.diecastcollector.ui.theme.DiecastTheme
import br.com.diecastcollector.ui.theme.ThemeMode
import com.google.common.truth.Truth.assertThat
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** RF02 Miniaturas mais caras: troca de base, ordem e abertura da ficha (T017). */
@RunWith(AndroidJUnit4::class)
public class PriceRankingReportUiTest {

    @get:Rule
    public val composeRule = createComposeRule()

    @Test
    public fun trocaDeBaseMostraValoresAusentesERessalva() {
        composeRule.setContent {
            DiecastTheme { StatefulRanking() }
        }

        scrollToTag(PriceRankingTags.base(PriceBase.ESTIMATED))
        composeRule.onNodeWithTag(PriceRankingTags.base(PriceBase.ESTIMATED))
            .assertIsSelected()
        scrollToText("Estimativa do colecionador — não é preço de mercado.")
        composeRule.onNodeWithText("Estimativa do colecionador — não é preço de mercado.")
            .assertIsDisplayed()
        scrollToTag(PriceRankingTags.item("e1"))
        composeRule.onNodeWithTag(PriceRankingTags.item("e1"))
            .assertIsDisplayed()
        composeRule.onNodeWithText("Diferença: R$ 27,00").assertExists()
        composeRule.onNodeWithTag(PriceRankingTags.item("e2")).assertDoesNotExist()
        scrollToText("1 exemplar sem avaliação")
        composeRule.onNodeWithText("1 exemplar sem avaliação")
            .assertIsDisplayed()

        scrollToTag(PriceRankingTags.base(PriceBase.PAID))
        composeRule.onNodeWithTag(PriceRankingTags.base(PriceBase.PAID)).performClick()

        scrollToTag(PriceRankingTags.base(PriceBase.PAID))
        composeRule.onNodeWithTag(PriceRankingTags.base(PriceBase.PAID))
            .assertIsSelected()
        scrollToTag(PriceRankingTags.item("e2"))
        composeRule.onNodeWithTag(PriceRankingTags.item("e2"))
            .assertIsDisplayed()
        composeRule.onNodeWithTag(PriceRankingTags.item("e3")).assertDoesNotExist()
        scrollToText("1 exemplar sem valor de aquisição")
        composeRule.onNodeWithText("1 exemplar sem valor de aquisição")
            .assertIsDisplayed()
        composeRule.onNodeWithText("Estimativa do colecionador — não é preço de mercado.")
            .assertDoesNotExist()
    }

    @Test
    public fun indicadoresEmMetricCardSeguemABaseAtiva() {
        composeRule.setContent {
            DiecastTheme { StatefulRanking() }
        }

        scrollToTag(PriceRankingTags.metric("considered"))
        composeRule.onNodeWithTag(PriceRankingTags.metric("considered")).assertIsDisplayed()
        composeRule.onNodeWithTag(PriceRankingTags.metric("ranked")).assertExists()
        composeRule.onNodeWithTag(PriceRankingTags.metric("missing")).assertExists()
        composeRule.onNodeWithText("Considerados").assertExists()
        composeRule.onNodeWithText("No ranking").assertExists()
        composeRule.onNodeWithText("Sem avaliação").assertExists()

        scrollToTag(PriceRankingTags.base(PriceBase.PAID))
        composeRule.onNodeWithTag(PriceRankingTags.base(PriceBase.PAID)).performClick()
        scrollToTag(PriceRankingTags.metric("missing"))
        composeRule.onNodeWithText("Sem valor de aquisição").assertExists()
    }

    @Test
    public fun alternaOrdemEntreMaiorEMenor() {
        composeRule.setContent {
            DiecastTheme { StatefulRanking() }
        }

        scrollToTag(PriceRankingTags.ORDER)
        composeRule.onNodeWithTag(PriceRankingTags.ORDER)
            .assertTextContains("Maior → menor")
            .performClick()
        composeRule.onNodeWithTag(PriceRankingTags.ORDER)
            .assertTextContains("Menor → maior")
            .performClick()
        composeRule.onNodeWithTag(PriceRankingTags.ORDER)
            .assertTextContains("Maior → menor")
    }

    @Test
    public fun linhaAbreFichaDoExemplar() {
        var opened: String? = null
        composeRule.setContent {
            DiecastTheme { StatefulRanking(onOpenExemplar = { opened = it }) }
        }

        scrollToTag(PriceRankingTags.item("e1"))
        composeRule.onNodeWithTag(PriceRankingTags.item("e1")).performClick()

        assertThat(opened).isEqualTo("e1")
    }

    @Test
    public fun filtrosRecolhemPreservamSelecaoEClearReinicia() {
        composeRule.setContent {
            DiecastTheme { StatefulRanking() }
        }

        scrollToText("Limpar filtros")
        composeRule.onNodeWithText("Limpar filtros")
            .assertIsNotEnabled()
        scrollToTag(PriceRankingTags.filterHeader("manufacturer"))
        composeRule.onNodeWithTag(PriceRankingTags.filterOption("manufacturer", "mf1"))
            .assertDoesNotExist()

        expandFilter("manufacturer")
        composeRule.onNodeWithTag(PriceRankingTags.filterOption("manufacturer", "mf2"))
            .performClick()
            .assertIsSelected()
        composeRule.onNodeWithTag(PriceRankingTags.filterHeader("manufacturer"))
            .assertTextContains("Matchbox", substring = true)
            .assertTextContains("1 selecionado", substring = true)
        composeRule.onNodeWithTag(PriceRankingTags.item("e1")).assertDoesNotExist()
        scrollToTag(PriceRankingTags.item("e3"))
        composeRule.onNodeWithTag(PriceRankingTags.item("e3")).assertIsDisplayed()

        scrollToTag(PriceRankingTags.filterHeader("manufacturer"))
        composeRule.onNodeWithTag(PriceRankingTags.filterHeader("manufacturer")).performClick()
        composeRule.onNodeWithTag(PriceRankingTags.filterOption("manufacturer", "mf2"))
            .assertDoesNotExist()
        scrollToTag(PriceRankingTags.filterHeader("manufacturer"))
        composeRule.onNodeWithTag(PriceRankingTags.filterHeader("manufacturer"))
            .assertTextContains("Matchbox", substring = true)
            .performClick()
        composeRule.onNodeWithTag(PriceRankingTags.filterOption("manufacturer", "mf2"))
            .assertIsSelected()

        scrollToTag(PriceRankingTags.filterHeader("period"))
        composeRule.onNodeWithText("De (dd/mm/aaaa)").assertDoesNotExist()
        composeRule.onNodeWithTag(PriceRankingTags.filterHeader("period")).performClick()
        composeRule.onNodeWithText("De (dd/mm/aaaa)").assertExists()

        scrollToText("Limpar filtros")
        composeRule.onNodeWithText("Limpar filtros")
            .assertIsEnabled()
            .performClick()
        scrollToText("Limpar filtros")
        composeRule.onNodeWithText("Limpar filtros").assertIsNotEnabled()
        composeRule.onNodeWithText("1 selecionado").assertDoesNotExist()
        composeRule.onNodeWithText("De (dd/mm/aaaa)").assertDoesNotExist()
        composeRule.onNodeWithTag(PriceRankingTags.filterHeader("manufacturer"))
            .assertExists()
        scrollToTag(PriceRankingTags.item("e1"))
        composeRule.onNodeWithTag(PriceRankingTags.item("e1")).assertIsDisplayed()
    }

    @Test
    public fun dimensoesComMaisDe20OpcoesMostramMaisEPreservamSelecao() {
        val base = sampleExemplars()[0]
        val many = (1..25).map { index ->
            val suffix = index.toString().padStart(2, '0')
            base.copy(
                exemplarId = "manual-$suffix",
                internalCode = "HW-M$suffix",
                modelId = "cm-$suffix",
                modelName = "Modelo $suffix",
                manufacturerId = "mf-$suffix",
                manufacturerName = "Marca $suffix",
                variantId = "v-$suffix",
            )
        }
        composeRule.setContent {
            DiecastTheme { StatefulRanking(exemplars = many) }
        }

        expandFilter("manufacturer")
        composeRule.onNodeWithTag(PriceRankingTags.filterOption("manufacturer", "mf-25"))
            .assertDoesNotExist()
        scrollToTag(PriceRankingTags.filterShowMore("manufacturer"))
        composeRule.onNodeWithTag(PriceRankingTags.filterShowMore("manufacturer")).performClick()
        composeRule.onNodeWithTag(PriceRankingTags.filterOption("manufacturer", "mf-25"))
            .assertExists()
    }

    @Test
    public fun origemFicaNoFimEUsaSingular() {
        composeRule.setContent {
            DiecastTheme { StatefulRanking(exemplars = listOf(sampleExemplars()[0])) }
        }

        scrollToTag(PriceRankingTags.ORIGIN)
        composeRule.onNodeWithTag(PriceRankingTags.ORIGIN).assertIsDisplayed()
        composeRule.onNodeWithText("Base: 1 exemplar considerado", substring = true)
            .assertExists()
        composeRule.onNodeWithText("1 no ranking", substring = true)
            .assertExists()
        scrollToTag("report-export")
        composeRule.onNodeWithTag("report-export").assertIsDisplayed()
    }

    @Test
    public fun exportacaoVisivelCompactaComFonte200EExpandida() {
        val width = mutableStateOf(360.dp)
        val fontScale = mutableStateOf(2f)
        val theme = mutableStateOf(ThemeMode.DARK)
        composeRule.setContent {
            DiecastTheme(mode = theme.value) {
                WindowSizeFrame(width = width.value, height = 600.dp, fontScale = fontScale.value) {
                    StatefulRanking()
                }
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag(PriceRankingTags.LIST)
            .performScrollToNode(hasTestTag("report-export"))
        composeRule.onNodeWithTag("report-export")
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)

        theme.value = ThemeMode.LIGHT
        width.value = 1000.dp
        fontScale.value = 1f
        composeRule.waitForIdle()
        composeRule.onNodeWithTag(PriceRankingTags.LIST)
            .performScrollToNode(hasTestTag("report-export"))
        composeRule.onNodeWithTag("report-export").assertIsDisplayed()
    }

    private fun scrollToTag(tag: String) {
        composeRule.onNodeWithTag(PriceRankingTags.LIST).performScrollToNode(hasTestTag(tag))
    }

    private fun expandFilter(dimension: String) {
        scrollToTag(PriceRankingTags.filterHeader(dimension))
        composeRule.onNodeWithTag(PriceRankingTags.filterHeader(dimension)).performClick()
    }

    private fun scrollToText(text: String) {
        composeRule.onNodeWithTag(PriceRankingTags.LIST).performScrollToNode(hasText(text))
    }

    @Composable
    private fun StatefulRanking(
        exemplars: List<ReportExemplar> = sampleExemplars(),
        onOpenExemplar: (String) -> Unit = {},
    ) {
        var base by remember { mutableStateOf(PriceBase.ESTIMATED) }
        var order by remember { mutableStateOf(PriceSortOrder.DESC) }
        var filter by remember { mutableStateOf(PriceRankingFilter()) }
        val report = remember(base, order, filter, exemplars) {
            PriceRankingReportCalculator.build(
                exemplars = exemplars,
                base = base,
                order = order,
                filter = filter,
            )
        }
        val options = remember(exemplars) { CompositionOptionsBuilder.from(exemplars, emptyList()) }
        PriceRankingContent(
            state = PriceRankingUiState(
                loading = false,
                baseExemplarCount = exemplars.size,
                baseIsEmpty = false,
                base = base,
                order = order,
                filter = filter,
                options = options,
                report = report,
            ),
            onBack = {},
            onSelectBase = { base = it },
            onToggleOrder = {
                order = if (order == PriceSortOrder.DESC) PriceSortOrder.ASC else PriceSortOrder.DESC
            },
            onFilterChange = { filter = it },
            onClearFilters = { filter = PriceRankingFilter() },
            onFromDateChange = {},
            onToDateChange = {},
            onMinValueChange = {},
            onMaxValueChange = {},
            onOpenExemplar = onOpenExemplar,
        )
    }

    private fun sampleExemplars(): List<ReportExemplar> = listOf(
        ReportExemplar(
            exemplarId = "e1",
            internalCode = "HW-1",
            modelId = "cm1",
            modelName = "Twin Mill",
            manufacturerId = "mf1",
            manufacturerName = "Hot Wheels",
            seriesId = "s1",
            seriesName = "Mainline",
            scale = "1:64",
            variantId = "v1",
            colorName = "Vermelho",
            releaseYear = 2024,
            condition = "SEALED",
            status = "OWNED",
            locationId = "loc1",
            locationName = "Estante A",
            primaryPhotoPath = null,
            acquisitionDate = "2026-01-10",
            acquisitionPriceCents = 10000,
            acquisitionShippingCents = 500,
            acquisitionDiscountCents = 200,
            valuationValueCents = 13000,
            valuationDate = "2026-02-01",
            valuationSource = "Fonte",
        ),
        ReportExemplar(
            exemplarId = "e2",
            internalCode = "HW-2",
            modelId = "cm2",
            modelName = "Bone Shaker",
            manufacturerId = "mf1",
            manufacturerName = "Hot Wheels",
            seriesId = null,
            seriesName = null,
            scale = "1:64",
            variantId = "v2",
            colorName = "Preto",
            releaseYear = 2022,
            condition = "LOOSE",
            status = "SOLD",
            locationId = null,
            locationName = null,
            acquisitionDate = "2026-01-15",
            acquisitionPriceCents = 5000,
            valuationValueCents = null,
            valuationDate = null,
        ),
        ReportExemplar(
            exemplarId = "e3",
            internalCode = "MB-1",
            modelId = "cm3",
            modelName = "MBX",
            manufacturerId = "mf2",
            manufacturerName = "Matchbox",
            seriesId = "s2",
            seriesName = "Premium",
            scale = "1:18",
            variantId = "v3",
            colorName = "Azul",
            releaseYear = 2023,
            condition = "SEALED",
            status = "TRADED",
            locationId = "loc2",
            locationName = "Caixa",
            acquisitionDate = null,
            acquisitionPriceCents = null,
            valuationValueCents = 8000,
            valuationDate = "2026-01-20",
            valuationSource = "Fonte",
        ),
    )
}
