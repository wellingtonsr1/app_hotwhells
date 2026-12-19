package br.com.diecastcollector.feature.reports

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import br.com.diecastcollector.domain.model.CompositionOptionsBuilder
import br.com.diecastcollector.domain.model.PriceBase
import br.com.diecastcollector.domain.model.PriceRankingFilter
import br.com.diecastcollector.domain.model.PriceRankingReportCalculator
import br.com.diecastcollector.domain.model.PriceSortOrder
import br.com.diecastcollector.domain.model.ReportExemplar
import br.com.diecastcollector.domain.model.ReportLocation
import br.com.diecastcollector.domain.model.MoneyCents
import br.com.diecastcollector.testing.WindowSizeFrame
import br.com.diecastcollector.ui.theme.DiecastTheme
import br.com.diecastcollector.ui.theme.ThemeMode
import com.google.common.truth.Truth.assertThat
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** RF02 Miniaturas mais caras: padrão da 028 sobre a tela «Composição da coleção». */
@RunWith(AndroidJUnit4::class)
public class PriceRankingReportUiTest {

    @get:Rule
    public val composeRule = createComposeRule()

    @Test
    public fun topoIndicadoresEChipsDeBaseEOrdem() {
        composeRule.setContent {
            DiecastTheme { StatefulRanking() }
        }

        composeRule.onNodeWithText("Miniaturas mais caras").assertIsDisplayed()
        composeRule.onNodeWithTag(PriceRankingTags.FILTERS_BUTTON).assertExists()
        composeRule.onNodeWithTag(PriceRankingTags.FILTERS_BADGE).assertDoesNotExist()

        scrollToTag(PriceRankingTags.metric("considered"))
        composeRule.onNodeWithTag(PriceRankingTags.metric("considered")).assertIsDisplayed()
        composeRule.onNodeWithTag(PriceRankingTags.metric("ranked")).assertExists()
        composeRule.onNodeWithTag(PriceRankingTags.metric("missing")).assertExists()

        scrollToTag(PriceRankingTags.base(PriceBase.ESTIMATED))
        composeRule.onNodeWithTag(PriceRankingTags.base(PriceBase.ESTIMATED)).assertIsSelected()
        composeRule.onNodeWithTag(PriceRankingTags.order(PriceSortOrder.DESC)).assertIsSelected()
        composeRule.onNodeWithText("Base de valor").assertExists()
        composeRule.onNodeWithText("Ordem").assertExists()
    }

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
        scrollToTag(PriceRankingTags.metric("missing"))
        composeRule.onNodeWithTag(PriceRankingTags.metric("missing"))
            .assertTextContains("Sem valor estimado")
            .assertTextContains("1")
            .assertHasClickAction()
        composeRule.onNodeWithText("Ver ou preencher →").assertExists()

        scrollToTag(PriceRankingTags.base(PriceBase.PAID))
        composeRule.onNodeWithTag(PriceRankingTags.base(PriceBase.PAID)).performClick()

        scrollToTag(PriceRankingTags.base(PriceBase.PAID))
        composeRule.onNodeWithTag(PriceRankingTags.base(PriceBase.PAID))
            .assertIsSelected()
        scrollToTag(PriceRankingTags.item("e2"))
        composeRule.onNodeWithTag(PriceRankingTags.item("e2"))
            .assertIsDisplayed()
        composeRule.onNodeWithTag(PriceRankingTags.item("e3")).assertDoesNotExist()
        scrollToTag(PriceRankingTags.metric("missing"))
        composeRule.onNodeWithTag(PriceRankingTags.metric("missing"))
            .assertTextContains("Sem valor de aquisição")
            .assertTextContains("1")
            .assertHasClickAction()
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
        composeRule.onNodeWithText("Considerados").assertExists()
        composeRule.onNodeWithText("No ranking").assertExists()
        composeRule.onNodeWithText("Sem valor estimado").assertExists()

        scrollToTag(PriceRankingTags.base(PriceBase.PAID))
        composeRule.onNodeWithTag(PriceRankingTags.base(PriceBase.PAID)).performClick()
        scrollToTag(PriceRankingTags.metric("missing"))
        composeRule.onNodeWithText("Sem valor de aquisição").assertExists()
    }

    @Test
    public fun cardDePendenciaAbreSheetSalvaECortesia() {
        composeRule.setContent {
            DiecastTheme { StatefulRanking() }
        }

        scrollToTag(PriceRankingTags.metric("missing"))
        composeRule.onNodeWithTag(PriceRankingTags.metric("missing"))
            .assertHasClickAction()
            .performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag(PriceRankingTags.PENDING_SHEET)
                .fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag(PriceRankingTags.PENDING_SHEET).assertIsDisplayed()
        composeRule.onNodeWithTag(PriceRankingTags.pendingItem("e2")).assertIsDisplayed()
        composeRule.onNodeWithText("Bone Shaker").assertExists()
        composeRule.onNodeWithText("HW-2").assertExists()
        composeRule.onNodeWithTag(PriceRankingTags.pendingCourtesy("e2")).assertDoesNotExist()

        composeRule.onNodeWithTag(PriceRankingTags.pendingInput("e2"))
            .performTextReplacement("25,00")
        composeRule.onNodeWithTag(PriceRankingTags.pendingSave("e2"))
            .assertIsEnabled()
            .performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag(PriceRankingTags.pendingItem("e2")).assertDoesNotExist()
        composeRule.onNodeWithText("Todos os exemplares desta base já têm valor.")
            .assertExists()
        composeRule.onNodeWithText("Concluir").performClick()
        composeRule.waitForIdle()

        scrollToTag(PriceRankingTags.base(PriceBase.PAID))
        composeRule.onNodeWithTag(PriceRankingTags.base(PriceBase.PAID)).performClick()
        scrollToTag(PriceRankingTags.metric("missing"))
        composeRule.onNodeWithTag(PriceRankingTags.metric("missing")).performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag(PriceRankingTags.PENDING_SHEET)
                .fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag(PriceRankingTags.pendingItem("e3")).assertIsDisplayed()
        composeRule.onNodeWithText("Localização: Estante A / Caixa 12", substring = true)
            .assertExists()
        composeRule.onNodeWithTag(PriceRankingTags.pendingCourtesy("e3"))
            .performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag(PriceRankingTags.pendingItem("e3")).assertDoesNotExist()
        composeRule.onNodeWithText("Concluir").performClick()
        composeRule.waitForIdle()

        scrollToTag(PriceRankingTags.item("e3"))
        composeRule.onNodeWithTag(PriceRankingTags.item("e3")).assertIsDisplayed()
        composeRule.onNodeWithText("Valor pago: R$ 0,00").assertExists()
    }

    @Test
    public fun alternaOrdemEntreMaiorEMenorPorChips() {
        composeRule.setContent {
            DiecastTheme { StatefulRanking() }
        }

        scrollToTag(PriceRankingTags.order(PriceSortOrder.DESC))
        composeRule.onNodeWithTag(PriceRankingTags.order(PriceSortOrder.DESC)).assertIsSelected()
        composeRule.onNodeWithTag(PriceRankingTags.order(PriceSortOrder.ASC)).performClick()
        scrollToTag(PriceRankingTags.order(PriceSortOrder.ASC))
        composeRule.onNodeWithTag(PriceRankingTags.order(PriceSortOrder.ASC)).assertIsSelected()
        composeRule.onNodeWithTag(PriceRankingTags.order(PriceSortOrder.DESC)).performClick()
        scrollToTag(PriceRankingTags.order(PriceSortOrder.DESC))
        composeRule.onNodeWithTag(PriceRankingTags.order(PriceSortOrder.DESC)).assertIsSelected()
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
    public fun filtrosNoSheetComBadgeLimparEConcluirPreservamEstado() {
        composeRule.setContent {
            DiecastTheme { StatefulRanking() }
        }

        openFilters()
        composeRule.onNodeWithTag(PriceRankingTags.FILTER_SHEET).assertIsDisplayed()
        composeRule.onNodeWithText("Limpar filtros").assertIsNotEnabled()
        composeRule.onNodeWithTag(PriceRankingTags.filterOption("manufacturer", "mf1"))
            .assertDoesNotExist()

        composeRule.onNodeWithTag(PriceRankingTags.filterHeader("manufacturer")).performClick()
        composeRule.onNodeWithTag(PriceRankingTags.filterOption("manufacturer", "mf2"))
            .performClick()
            .assertIsSelected()
        composeRule.onNodeWithTag(PriceRankingTags.filterHeader("manufacturer"))
            .assertTextContains("Matchbox", substring = true)
            .assertTextContains("1 selecionado", substring = true)

        closeFilters()
        composeRule.onNodeWithTag(PriceRankingTags.FILTERS_BADGE).assertExists()
        composeRule.onNodeWithTag(PriceRankingTags.item("e1")).assertDoesNotExist()
        scrollToTag(PriceRankingTags.item("e3"))
        composeRule.onNodeWithTag(PriceRankingTags.item("e3")).assertIsDisplayed()

        openFilters()
        composeRule.onNodeWithTag(PriceRankingTags.filterOption("manufacturer", "mf2"))
            .assertIsSelected()
        composeRule.onNodeWithTag(PriceRankingTags.filterHeader("manufacturer")).performClick()
        composeRule.onNodeWithTag(PriceRankingTags.filterOption("manufacturer", "mf2"))
            .assertDoesNotExist()
        composeRule.onNodeWithTag(PriceRankingTags.filterHeader("period")).performClick()
        composeRule.onNodeWithText("De (dd/mm/aaaa)").assertExists()
        composeRule.onNodeWithTag(PriceRankingTags.filterHeader("value")).performClick()
        composeRule.onNodeWithText("Valor máximo (R$)").assertExists()

        composeRule.onNodeWithText("Limpar filtros")
            .assertIsEnabled()
            .performClick()
        composeRule.onNodeWithText("Limpar filtros").assertIsNotEnabled()
        composeRule.onNodeWithText("1 selecionado").assertDoesNotExist()
        closeFilters()
        composeRule.onNodeWithTag(PriceRankingTags.FILTERS_BADGE).assertDoesNotExist()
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

        openFilters()
        composeRule.onNodeWithTag(PriceRankingTags.filterHeader("manufacturer")).performClick()
        composeRule.onNodeWithTag(PriceRankingTags.filterOption("manufacturer", "mf-25"))
            .assertDoesNotExist()
        composeRule.onNodeWithTag(PriceRankingTags.filterShowMore("manufacturer")).performClick()
        composeRule.onNodeWithTag(PriceRankingTags.filterOption("manufacturer", "mf-25"))
            .assertExists()
    }

    @Test
    public fun rankingTemPosicaoTop5EVerTodos() {
        val many = (1..7).map { index ->
            val base = sampleExemplars()[0]
            base.copy(
                exemplarId = "e$index",
                internalCode = "HW-$index",
                modelId = "cm-$index",
                modelName = "Modelo $index",
                manufacturerId = "mf$index",
                manufacturerName = "Marca $index",
                variantId = "v-$index",
                valuationValueCents = index * 1000L,
                acquisitionPriceCents = index * 1000L,
                acquisitionShippingCents = 0L,
                acquisitionDiscountCents = 0L,
            )
        }
        composeRule.setContent {
            DiecastTheme { StatefulRanking(exemplars = many) }
        }

        scrollToTag(PriceRankingTags.item("e7"))
        composeRule.onNodeWithTag(PriceRankingTags.item("e7")).assertIsDisplayed()
        composeRule.onNodeWithText("1º").assertExists()
        composeRule.onNodeWithTag(PriceRankingTags.item("e2")).assertDoesNotExist()
        composeRule.onNodeWithTag(PriceRankingTags.item("e1")).assertDoesNotExist()

        scrollToTag(PriceRankingTags.seeAll())
        composeRule.onNodeWithTag(PriceRankingTags.seeAll())
            .assertTextContains("Ver todos (7)")
            .performClick()
        scrollToTag(PriceRankingTags.item("e2"))
        composeRule.onNodeWithTag(PriceRankingTags.item("e2")).assertIsDisplayed()
        scrollToTag(PriceRankingTags.seeAll())
        composeRule.onNodeWithTag(PriceRankingTags.seeAll())
            .assertTextContains("Recolher")
            .performClick()
        composeRule.onNodeWithTag(PriceRankingTags.item("e2")).assertDoesNotExist()
    }

    @Test
    public fun origemFicaNoFimEBarraDeExportacaoFicaFixa() {
        composeRule.setContent {
            DiecastTheme { StatefulRanking(exemplars = listOf(sampleExemplars()[0])) }
        }

        scrollToTag(PriceRankingTags.ORIGIN)
        composeRule.onNodeWithTag(PriceRankingTags.ORIGIN).assertIsDisplayed()
        composeRule.onNodeWithText("Base: 1 exemplar considerado", substring = true)
            .assertExists()
        composeRule.onNodeWithText("1 no ranking", substring = true)
            .assertExists()
        composeRule.onNodeWithTag(PriceRankingTags.EXPORT_BAR).assertIsDisplayed()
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
        composeRule.onNodeWithText("Miniaturas mais caras").assertIsDisplayed()
        composeRule.onNodeWithTag(PriceRankingTags.EXPORT_BAR).assertIsDisplayed()
        composeRule.onNodeWithTag("report-export")
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)
        composeRule.onNodeWithTag(PriceRankingTags.LIST)
            .performScrollToNode(hasTestTag(PriceRankingTags.ORIGIN))
        composeRule.onNodeWithTag(PriceRankingTags.ORIGIN).assertIsDisplayed()
        composeRule.onNodeWithTag(PriceRankingTags.EXPORT_BAR).assertIsDisplayed()

        theme.value = ThemeMode.LIGHT
        width.value = 1000.dp
        fontScale.value = 1f
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("report-export")
            .assertIsDisplayed()
            .assertIsEnabled()
    }

    private fun openFilters() {
        composeRule.onNodeWithTag(PriceRankingTags.FILTERS_BUTTON).performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag(PriceRankingTags.FILTER_SHEET)
                .fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.waitForIdle()
    }

    private fun closeFilters() {
        composeRule.onNodeWithTag(PriceRankingTags.FILTERS_DONE).performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag(PriceRankingTags.FILTER_SHEET)
                .fetchSemanticsNodes().isEmpty()
        }
        composeRule.waitForIdle()
    }

    private fun scrollToTag(tag: String) {
        composeRule.onNodeWithTag(PriceRankingTags.LIST).performScrollToNode(hasTestTag(tag))
    }

    private fun scrollToText(text: String) {
        composeRule.onNodeWithTag(PriceRankingTags.LIST).performScrollToNode(hasText(text))
    }

    @Composable
    private fun StatefulRanking(
        exemplars: List<ReportExemplar> = sampleExemplars(),
        onOpenExemplar: (String) -> Unit = {},
    ) {
        var currentExemplars by remember { mutableStateOf(exemplars) }
        var base by remember { mutableStateOf(PriceBase.ESTIMATED) }
        var order by remember { mutableStateOf(PriceSortOrder.DESC) }
        var filter by remember { mutableStateOf(PriceRankingFilter()) }
        var sheetOpen by remember { mutableStateOf(false) }
        var pendingSheetOpen by remember { mutableStateOf(false) }
        var expanded by remember { mutableStateOf(false) }
        var fromText by remember { mutableStateOf("") }
        var toText by remember { mutableStateOf("") }
        var minText by remember { mutableStateOf("") }
        var maxText by remember { mutableStateOf("") }
        val locations = remember { sampleLocations() }
        val report = remember(base, order, filter, currentExemplars) {
            PriceRankingReportCalculator.build(
                exemplars = currentExemplars,
                base = base,
                order = order,
                filter = filter,
                locations = locations,
            )
        }
        val options = remember(currentExemplars) {
            CompositionOptionsBuilder.from(currentExemplars, locations)
        }
        val savePending: (String, String, Boolean) -> Unit = { id, raw, courtesy ->
            val cents = if (courtesy) 0L else MoneyCents.parsePtBrOrNull(raw)?.cents
            if (cents != null) {
                currentExemplars = currentExemplars.map { exemplar ->
                    if (exemplar.exemplarId != id) {
                        exemplar
                    } else if (base == PriceBase.PAID) {
                        exemplar.copy(
                            acquisitionPriceCents = cents,
                            acquisitionDate = exemplar.acquisitionDate ?: "2026-03-15",
                            acquisitionShippingCents = null,
                            acquisitionDiscountCents = null,
                        )
                    } else {
                        exemplar.copy(
                            valuationValueCents = cents,
                            valuationDate = exemplar.valuationDate ?: "2026-03-15",
                            valuationSource = exemplar.valuationSource ?: "Fonte",
                        )
                    }
                }
            }
        }
        PriceRankingContent(
            state = PriceRankingUiState(
                loading = false,
                baseExemplarCount = currentExemplars.size,
                baseIsEmpty = false,
                base = base,
                order = order,
                filter = filter,
                options = options,
                report = report,
                fromDateText = fromText,
                toDateText = toText,
                minValueText = minText,
                maxValueText = maxText,
                activeFilterCount = filter.activeDimensionCount,
                isFilterSheetOpen = sheetOpen,
                expanded = expanded,
                isPendingSheetOpen = pendingSheetOpen,
            ),
            onBack = {},
            onSelectBase = {
                base = it
                expanded = false
            },
            onSelectOrder = {
                order = it
                expanded = false
            },
            onFilterChange = {
                filter = it
                expanded = false
            },
            onClearFilters = {
                filter = PriceRankingFilter()
                fromText = ""
                toText = ""
                minText = ""
                maxText = ""
                expanded = false
            },
            onFromDateChange = { fromText = it },
            onToDateChange = { toText = it },
            onMinValueChange = { minText = it },
            onMaxValueChange = { maxText = it },
            onOpenExemplar = onOpenExemplar,
            onFilterSheetOpenChange = { sheetOpen = it },
            onExpandedChange = { expanded = it },
            onPendingSheetOpenChange = { pendingSheetOpen = it },
            onSavePendingValue = { id, raw -> savePending(id, raw, false) },
            onMarkPendingCourtesy = { id -> savePending(id, "", true) },
        )
    }

    private fun sampleLocations(): List<ReportLocation> = listOf(
        ReportLocation("loc1", "Estante A", null),
        ReportLocation("loc2", "Caixa 12", "loc1"),
    )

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
            locationName = "Caixa 12",
            acquisitionDate = null,
            acquisitionPriceCents = null,
            valuationValueCents = 8000,
            valuationDate = "2026-01-20",
            valuationSource = "Fonte",
        ),
    )
}
