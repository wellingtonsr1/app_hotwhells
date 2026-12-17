package br.com.diecastcollector.feature.reports

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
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
        scrollToText("1 exemplares sem avaliação")
        composeRule.onNodeWithText("1 exemplares sem avaliação")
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
        scrollToText("1 exemplares sem valor de aquisição")
        composeRule.onNodeWithText("1 exemplares sem valor de aquisição")
            .assertIsDisplayed()
        composeRule.onNodeWithText("Estimativa do colecionador — não é preço de mercado.")
            .assertDoesNotExist()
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
    public fun exportacaoVisivelCompactaComFonte200EExpandida() {
        val width = mutableStateOf(360.dp)
        val fontScale = mutableStateOf(2f)
        composeRule.setContent {
            DiecastTheme {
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

    private fun scrollToText(text: String) {
        composeRule.onNodeWithTag(PriceRankingTags.LIST).performScrollToNode(hasText(text))
    }

    @Composable
    private fun StatefulRanking(onOpenExemplar: (String) -> Unit = {}) {
        var base by remember { mutableStateOf(PriceBase.ESTIMATED) }
        var order by remember { mutableStateOf(PriceSortOrder.DESC) }
        val filter = remember { PriceRankingFilter() }
        val exemplars = remember { sampleExemplars() }
        val report = remember(base, order) {
            PriceRankingReportCalculator.build(
                exemplars = exemplars,
                base = base,
                order = order,
                filter = filter,
            )
        }
        val options = remember { CompositionOptionsBuilder.from(exemplars, emptyList()) }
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
            onFilterChange = {},
            onClearFilters = {},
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
