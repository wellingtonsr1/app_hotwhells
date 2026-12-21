package br.com.diecastcollector.feature.reports

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.unit.dp
import androidx.lifecycle.SavedStateHandle
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import br.com.diecastcollector.data.importexport.ReportFormat
import br.com.diecastcollector.domain.model.ReportExemplar
import br.com.diecastcollector.domain.model.ReportPopulation
import br.com.diecastcollector.domain.model.SpendingDrillDownKind
import br.com.diecastcollector.domain.repository.ReportRepository
import br.com.diecastcollector.testing.WindowSizeFrame
import br.com.diecastcollector.ui.theme.DiecastTheme
import com.google.common.truth.Truth.assertThat
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Spec 026 — tela «Gastos por período»: cabeçalho, chips, resumo, comparação, abas, sheet, barra fixa. */
@RunWith(AndroidJUnit4::class)
public class SpendingReportUiTest {

    @get:Rule
    public val composeRule = createComposeRule()

    @Test
    public fun periodoInvalidoMantemOAnteriorEMostraMensagem() {
        composeRule.setContent {
            DiecastTheme { SpendingHost() }
        }

        composeRule.onNodeWithTag(SpendingTags.PERIOD_BUTTON).performClick()
        composeRule.onNodeWithTag(SpendingTags.PERIOD_SHEET).assertIsDisplayed()
        composeRule.onNodeWithTag(SpendingTags.CUSTOM_FROM)
            .performTextReplacement("10/03/2026")
        composeRule.onNodeWithTag(SpendingTags.CUSTOM_TO)
            .performTextReplacement("01/02/2026")

        composeRule.onNodeWithTag(SpendingTags.PERIOD_APPLY).performScrollTo().performClick()
        composeRule.onAllNodesWithText("A data inicial não pode ser posterior à data final.")
            .onFirst()
            .assertIsDisplayed()
        composeRule.onNodeWithTag(SpendingTags.PERIOD_SHEET).assertIsDisplayed()

        composeRule.onNodeWithTag(SpendingTags.PERIOD_CLOSE).performClick()
        composeRule.onNodeWithTag(SpendingTags.PERIOD_SHEET).assertDoesNotExist()
        scrollToText("R$ 150,00")
        composeRule.onAllNodesWithText("R$ 150,00").onFirst().assertIsDisplayed()
        scrollToTag(SpendingTags.PERIOD_BUTTON)
        composeRule.onNodeWithTag(SpendingTags.PERIOD_BUTTON).assertIsDisplayed()
    }

    @Test
    public fun periodoAbreSheetPreenchidoEAplicaNovoIntervalo() {
        composeRule.setContent {
            DiecastTheme { SpendingHost() }
        }

        composeRule.onNodeWithText("14/02/2026 a 15/03/2026").assertIsDisplayed()
        composeRule.onNodeWithTag(SpendingTags.PERIOD_BUTTON).performClick()
        composeRule.onNodeWithTag(SpendingTags.PERIOD_SHEET).assertIsDisplayed()
        composeRule.onNodeWithTag(SpendingTags.CUSTOM_FROM).assertTextContains("14/02/2026")
        composeRule.onNodeWithTag(SpendingTags.CUSTOM_TO).assertTextContains("15/03/2026")
        composeRule.onNodeWithTag(SpendingTags.CUSTOM_FROM)
            .performTextReplacement("01/03/2026")

        composeRule.onNodeWithTag(SpendingTags.PERIOD_APPLY).performScrollTo().performClick()
        composeRule.onNodeWithTag(SpendingTags.PERIOD_SHEET).assertDoesNotExist()
        composeRule.onNodeWithText("01/03/2026 a 15/03/2026").assertIsDisplayed()
        scrollToText("R$ 100,00")
        composeRule.onAllNodesWithText("R$ 100,00").onFirst().assertIsDisplayed()
    }

    @Test
    public fun drillDownDeFabricanteListaAquisicoesEAbreFicha() {
        var opened: String? = null
        composeRule.setContent {
            DiecastTheme { SpendingHost(onOpenExemplar = { opened = it }) }
        }

        val groupKey = "hotwheels"
        scrollToTag(SpendingTags.tab(SpendingTab.MANUFACTURER))
        composeRule.onNodeWithTag(SpendingTags.tab(SpendingTab.MANUFACTURER)).performClick()
        composeRule.onAllNodesWithText("Hot Wheels").assertCountEquals(1)

        val cardTag = SpendingTags.card(SpendingDrillDownKind.MANUFACTURER, groupKey)
        scrollToTag(cardTag)
        composeRule.onNodeWithTag(cardTag).assertHasClickAction().performClick()

        val groupTag = SpendingTags.group(SpendingDrillDownKind.MANUFACTURER, groupKey)
        scrollToTag(groupTag)
        composeRule.onNodeWithTag(groupTag).assertHasClickAction().performClick()

        scrollToTag(SpendingTags.acquisition("e1"))
        composeRule.onNodeWithTag(SpendingTags.acquisition("e1"))
            .assertIsDisplayed()
            .performClick()
        assertThat(opened).isEqualTo("e1")

        scrollToTag(SpendingTags.DRILLDOWN_BACK)
        composeRule.onNodeWithTag(SpendingTags.DRILLDOWN_BACK).performClick()
        scrollToTag(cardTag)
        composeRule.onNodeWithTag(cardTag).assertIsDisplayed()
    }

    @Test
    public fun barraDoMesAbreDrillDownDasAquisicoes() {
        composeRule.setContent {
            DiecastTheme { SpendingHost() }
        }

        val monthKey = "2026-03"
        val cardTag = SpendingTags.card(SpendingDrillDownKind.MONTH, monthKey)
        scrollToTag(cardTag)
        composeRule.onNodeWithTag(cardTag).performClick()

        val groupTag = SpendingTags.group(SpendingDrillDownKind.MONTH, monthKey)
        scrollToTag(groupTag)
        composeRule.onNodeWithTag(groupTag).performClick()

        scrollToTag(SpendingTags.acquisition("e1"))
        composeRule.onNodeWithTag(SpendingTags.acquisition("e1")).assertIsDisplayed()
        composeRule.onNodeWithTag(SpendingTags.acquisition("e2")).assertDoesNotExist()

        scrollToTag(SpendingTags.DRILLDOWN_BACK)
        composeRule.onNodeWithTag(SpendingTags.DRILLDOWN_BACK).performClick()
        scrollToTag(cardTag)
        composeRule.onNodeWithTag(cardTag).assertIsDisplayed()
    }

    @Test
    public fun filtroSemResultadoDesabilitaExportacao() {
        composeRule.setContent {
            DiecastTheme { SpendingHost() }
        }

        composeRule.onNodeWithTag(SpendingTags.EXPORT).assertIsEnabled()

        composeRule.onNodeWithTag(SpendingTags.FILTERS_BUTTON).performClick()
        composeRule.onNodeWithTag(SpendingTags.filterHeader("condition"))
            .performScrollTo()
            .performClick()
        composeRule.onNodeWithTag(SpendingTags.filterOption("condition", "DAMAGED"))
            .performScrollTo()
            .performClick()
        composeRule.onNodeWithTag(SpendingTags.FILTERS_DONE)
            .performScrollTo()
            .performClick()

        scrollToText("Nenhum resultado para os filtros.")
        composeRule.onNodeWithText("Nenhum resultado para os filtros.")
            .assertIsDisplayed()
        composeRule.onNodeWithTag(SpendingTags.EXPORT).assertIsNotEnabled()
    }

    @Test
    public fun exportacaoVisivelCompactaComFonte200EExpandida() {
        val width = androidx.compose.runtime.mutableStateOf(360.dp)
        val fontScale = androidx.compose.runtime.mutableStateOf(2f)
        composeRule.setContent {
            DiecastTheme {
                WindowSizeFrame(width = width.value, height = 600.dp, fontScale = fontScale.value) {
                    SpendingHost()
                }
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag(SpendingTags.EXPORT)
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)
        scrollToTag(SpendingTags.ORIGIN)
        composeRule.onNodeWithTag(SpendingTags.ORIGIN).assertIsDisplayed()
        composeRule.onNodeWithTag(SpendingTags.EXPORT).assertIsDisplayed()

        width.value = 1000.dp
        fontScale.value = 1f
        composeRule.waitForIdle()
        composeRule.onNodeWithTag(SpendingTags.EXPORT).assertIsDisplayed()
    }

    @Test
    public fun exportacaoAbreSheetComFormatosEConservaSelecao() {
        composeRule.setContent {
            DiecastTheme { SpendingHost() }
        }

        composeRule.onNodeWithTag(SpendingTags.EXPORT).performClick()
        composeRule.onNodeWithTag(SpendingTags.EXPORT_SHEET).assertIsDisplayed()
        composeRule.onNodeWithText("Escolha o formato do arquivo:").assertIsDisplayed()
        composeRule.onNodeWithTag(SpendingTags.exportFormat(ReportFormat.PDF)).assertIsSelected()
        composeRule.onNodeWithTag(SpendingTags.exportFormat(ReportFormat.CSV)).assertIsDisplayed()
        composeRule.onNodeWithTag(SpendingTags.exportFormat(ReportFormat.XLSX)).assertIsDisplayed()

        composeRule.onNodeWithTag(SpendingTags.exportFormat(ReportFormat.XLSX)).performClick()
        composeRule.onNodeWithTag(SpendingTags.exportFormat(ReportFormat.XLSX)).assertIsSelected()
        composeRule.onNodeWithTag(SpendingTags.EXPORT_CONFIRM).assertIsDisplayed()

        composeRule.onNodeWithTag(SpendingTags.EXPORT_CLOSE).performClick()
        composeRule.onNodeWithTag(SpendingTags.EXPORT_SHEET).assertDoesNotExist()
        composeRule.onNodeWithTag(SpendingTags.EXPORT).assertIsDisplayed()

        composeRule.onNodeWithTag(SpendingTags.EXPORT).performClick()
        composeRule.onNodeWithTag(SpendingTags.exportFormat(ReportFormat.XLSX)).assertIsSelected()
    }

    @Test
    public fun chipsResumoEComparacaoSemBase() {
        composeRule.setContent {
            DiecastTheme { SpendingHost() }
        }

        composeRule.onNodeWithTag(SpendingTags.PERIOD_BUTTON).assertIsDisplayed()
        composeRule.onNodeWithText("14/02/2026 a 15/03/2026").assertIsDisplayed()
        scrollToTag(SpendingTags.metric("total"))
        composeRule.onNodeWithTag(SpendingTags.metric("total")).assertIsDisplayed()
        composeRule.onAllNodesWithText("R$ 150,00").onFirst().assertIsDisplayed()
        composeRule.onNodeWithTag(SpendingTags.metric("purchases")).assertIsDisplayed()
        composeRule.onNodeWithText("Sem valor informado: 0").assertIsDisplayed()

        scrollToTag(SpendingTags.COMPARISON)
        composeRule.onNodeWithText("Sem base de comparação (primeiro período registrado)")
            .assertIsDisplayed()
        composeRule.onAllNodesWithText("0,0%", substring = true).assertCountEquals(0)
    }

    @Test
    public fun filtrosEmSheetMostramBadgeEClearLimpa() {
        composeRule.setContent {
            DiecastTheme { SpendingHost() }
        }

        composeRule.onNodeWithTag(SpendingTags.FILTERS_BUTTON).performClick()
        composeRule.onNodeWithTag(SpendingTags.FILTER_SHEET).assertIsDisplayed()
        composeRule.onNodeWithTag(SpendingTags.filterHeader("manufacturer"))
            .performScrollTo()
            .performClick()
        composeRule.onNodeWithTag(SpendingTags.filterOption("manufacturer", "mf1"))
            .performScrollTo()
            .performClick()
        composeRule.onNodeWithTag(SpendingTags.FILTERS_DONE)
            .performScrollTo()
            .performClick()

        composeRule.onNodeWithTag(SpendingTags.FILTERS_BADGE).assertIsDisplayed()
        composeRule.onNodeWithTag(SpendingTags.FILTERS_BUTTON).performClick()
        composeRule.onNodeWithText("Limpar filtros")
            .performScrollTo()
            .performClick()
        composeRule.onNodeWithTag(SpendingTags.FILTERS_DONE)
            .performScrollTo()
            .performClick()
        composeRule.onNodeWithTag(SpendingTags.FILTERS_BADGE).assertDoesNotExist()
    }

    @Test
    public fun abasTop5EscalaELegivelDetalhes() {
        composeRule.setContent {
            DiecastTheme { SpendingHost(exemplars = sevenManufacturers()) }
        }

        scrollToTag(SpendingTags.tab(SpendingTab.MANUFACTURER))
        composeRule.onNodeWithTag(SpendingTags.tab(SpendingTab.MANUFACTURER)).performClick()
        composeRule.onNodeWithTag(SpendingTags.scale(BarScaleMode.PROPORTIONAL)).assertIsSelected()

        val seeAllTag = SpendingTags.seeAll(SpendingTab.MANUFACTURER)
        scrollToTag(seeAllTag)
        composeRule.onNodeWithText("Ver todos (7)").assertIsDisplayed().performClick()

        val firstCard = SpendingTags.card(SpendingDrillDownKind.MANUFACTURER, "marca7")
        scrollToTag(firstCard)
        composeRule.onNodeWithTag(firstCard).performClick()
        val detailTag = SpendingTags.detail(SpendingDrillDownKind.MANUFACTURER, "marca7")
        scrollToTag(detailTag)
        composeRule.onNodeWithTag(detailTag).assertIsDisplayed()
        composeRule.onAllNodesWithText("Ticket médio", substring = true).onFirst()
            .assertIsDisplayed()

        val lastCard = SpendingTags.card(SpendingDrillDownKind.MANUFACTURER, "marca1")
        scrollToTag(lastCard)
        composeRule.onNodeWithTag(lastCard).assertIsDisplayed()

        scrollToTag(SpendingTags.scale(BarScaleMode.READABLE))
        composeRule.onNodeWithTag(SpendingTags.scale(BarScaleMode.READABLE)).performClick()
        composeRule.onNodeWithTag(SpendingTags.scale(BarScaleMode.READABLE)).assertIsSelected()
    }

    @Test
    public fun concordanciaComUmaCompra() {
        composeRule.setContent {
            DiecastTheme { SpendingHost() }
        }

        composeRule.onNodeWithTag(SpendingTags.PERIOD_BUTTON).performClick()
        composeRule.onNodeWithTag(SpendingTags.CUSTOM_FROM)
            .performTextReplacement("10/03/2026")
        composeRule.onNodeWithTag(SpendingTags.PERIOD_APPLY).performScrollTo().performClick()

        scrollToText("1 compra")
        composeRule.onAllNodesWithText("1 compra").onFirst().assertIsDisplayed()
        composeRule.onAllNodesWithText("1 compras").assertCountEquals(0)
    }

    private fun scrollToTag(tag: String) {
        composeRule.onNodeWithTag(SpendingTags.LIST).performScrollToNode(hasTestTag(tag))
    }

    private fun scrollToText(text: String) {
        composeRule.onNodeWithTag(SpendingTags.LIST).performScrollToNode(hasText(text))
    }

    @Composable
    private fun SpendingHost(
        onOpenExemplar: (String) -> Unit = {},
        exemplars: List<ReportExemplar> = sampleExemplars(),
    ) {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val viewModel = remember {
            SpendingViewModel(
                reportRepository = FakeReportRepository(exemplars),
                savedStateHandle = SavedStateHandle(),
                context = context,
                clock = fixedClock(),
            )
        }
        val state by viewModel.state.collectAsState()
        SpendingContent(
            state = state,
            onBack = {},
            onSelectPreset = viewModel::selectPreset,
            onCustomFromChange = viewModel::updateCustomFrom,
            onCustomToChange = viewModel::updateCustomTo,
            onFilterChange = viewModel::applyFilter,
            onClearFilters = viewModel::clearFilters,
            onMinValueChange = viewModel::updateMinValue,
            onMaxValueChange = viewModel::updateMaxValue,
            onOpenGroup = viewModel::openGroup,
            onCloseGroup = viewModel::closeGroup,
            onToggleWithoutValue = viewModel::toggleWithoutValue,
            onOpenExemplar = onOpenExemplar,
            onRetry = viewModel::retry,
            onSelectTab = viewModel::selectTab,
            onSelectScale = viewModel::selectBarScale,
            onToggleExpanded = viewModel::toggleExpanded,
            onSelectDetail = viewModel::toggleDetail,
            onFilterSheetOpenChange = viewModel::setFilterSheetOpen,
            onOpenPeriodSheet = viewModel::openPeriodSheet,
            onApplyPeriod = viewModel::applyCustomPeriod,
            onPeriodSheetOpenChange = viewModel::setPeriodSheetOpen,
        )
    }

    private fun fixedClock(): Clock =
        Clock.fixed(Instant.parse("2026-03-15T12:00:00Z"), ZoneOffset.UTC)

    private fun sevenManufacturers(): List<ReportExemplar> =
        (1..7).map { index ->
            ReportExemplar(
                exemplarId = "m$index",
                internalCode = "MK-$index",
                modelId = "cmk$index",
                modelName = "Modelo $index",
                manufacturerId = "marca$index",
                manufacturerName = "Marca $index",
                seriesId = null,
                seriesName = null,
                scale = "1:64",
                variantId = "vk$index",
                colorName = "Cor $index",
                releaseYear = 2024,
                condition = "SEALED",
                status = "OWNED",
                locationId = null,
                locationName = null,
                acquisitionDate = "2026-03-${index.toString().padStart(2, '0')}",
                acquisitionPriceCents = index * 1000L,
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
            acquisitionDate = "2026-03-10",
            acquisitionPriceCents = 10000,
        ),
        ReportExemplar(
            exemplarId = "e2",
            internalCode = "HW-2",
            modelId = "cm2",
            modelName = "Bone Shaker",
            manufacturerId = "mf1",
            manufacturerName = "Hot Wheels",
            seriesId = "s1",
            seriesName = "Mainline",
            scale = "1:64",
            variantId = "v2",
            colorName = "Preto",
            releaseYear = 2022,
            condition = "SEALED",
            status = "SOLD",
            locationId = null,
            locationName = null,
            acquisitionDate = "2026-02-20",
            acquisitionPriceCents = 5000,
        ),
        ReportExemplar(
            exemplarId = "e3",
            internalCode = "MB-1",
            modelId = "cm3",
            modelName = "MBX",
            manufacturerId = "mf2",
            manufacturerName = "Matchbox",
            seriesId = null,
            seriesName = null,
            scale = "1:18",
            variantId = "v3",
            colorName = "Azul",
            releaseYear = 2023,
            condition = "DAMAGED",
            status = "OWNED",
            locationId = null,
            locationName = null,
            acquisitionDate = "2025-01-10",
            acquisitionPriceCents = 3000,
        ),
    )

    private class FakeReportRepository(
        private val exemplars: List<ReportExemplar>,
    ) : ReportRepository {
        override fun observePopulation(): Flow<ReportPopulation> =
            flowOf(ReportPopulation(exemplars = exemplars))

        override fun observeCompletionSource(): Flow<br.com.diecastcollector.domain.model.CompletionSource> =
            flowOf(br.com.diecastcollector.domain.model.CompletionSource())
    }
}
