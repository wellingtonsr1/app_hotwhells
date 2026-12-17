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
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.unit.dp
import androidx.lifecycle.SavedStateHandle
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import br.com.diecastcollector.domain.model.ReportExemplar
import br.com.diecastcollector.domain.model.ReportPopulation
import br.com.diecastcollector.domain.model.SpendingDrillDownKind
import br.com.diecastcollector.domain.model.SpendingPeriodPreset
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

/** RF03 Gastos por período: período inválido, drill-down e exportação (T022). */
@RunWith(AndroidJUnit4::class)
public class SpendingReportUiTest {

    @get:Rule
    public val composeRule = createComposeRule()

    @Test
    public fun periodoInvalidoMantemOAnteriorEMostraMensagem() {
        composeRule.setContent {
            DiecastTheme { SpendingHost() }
        }

        scrollToTag(SpendingTags.period(SpendingPeriodPreset.CUSTOM))
        composeRule.onNodeWithTag(SpendingTags.period(SpendingPeriodPreset.CUSTOM))
            .performClick()
        scrollToTag(SpendingTags.CUSTOM_FROM)
        composeRule.onNodeWithTag(SpendingTags.CUSTOM_FROM)
            .performTextReplacement("10/03/2026")
        scrollToText("R$ 100,00")

        scrollToTag(SpendingTags.CUSTOM_TO)
        composeRule.onNodeWithTag(SpendingTags.CUSTOM_TO)
            .performTextReplacement("01/02/2026")

        scrollToText("A data inicial não pode ser posterior à data final.")
        composeRule.onNodeWithText("A data inicial não pode ser posterior à data final.")
            .assertIsDisplayed()
        scrollToText("R$ 100,00")
        composeRule.onAllNodesWithText("R$ 100,00").onFirst().assertIsDisplayed()
        composeRule.onNodeWithTag(SpendingTags.period(SpendingPeriodPreset.CUSTOM))
            .assertIsSelected()
    }

    @Test
    public fun drillDownDeFabricanteListaAquisicoesEAbreFicha() {
        var opened: String? = null
        composeRule.setContent {
            DiecastTheme { SpendingHost(onOpenExemplar = { opened = it }) }
        }

        val groupKey = "mf1"
        scrollToTag(SpendingTags.group(SpendingDrillDownKind.MANUFACTURER, groupKey))
        composeRule.onAllNodesWithText("Hot Wheels").assertCountEquals(1)
        composeRule.onNodeWithTag(
            SpendingTags.group(SpendingDrillDownKind.MANUFACTURER, groupKey),
        ).assertHasClickAction().performClick()

        scrollToTag(SpendingTags.acquisition("e1"))
        composeRule.onNodeWithTag(SpendingTags.acquisition("e1"))
            .assertIsDisplayed()
            .performClick()
        assertThat(opened).isEqualTo("e1")

        scrollToTag(SpendingTags.DRILLDOWN_BACK)
        composeRule.onNodeWithTag(SpendingTags.DRILLDOWN_BACK).performClick()
        scrollToTag(SpendingTags.group(SpendingDrillDownKind.MANUFACTURER, groupKey))
        composeRule.onNodeWithTag(
            SpendingTags.group(SpendingDrillDownKind.MANUFACTURER, groupKey),
        ).assertIsDisplayed()
    }

    @Test
    public fun barraDoMesAbreDrillDownDasAquisicoes() {
        composeRule.setContent {
            DiecastTheme { SpendingHost() }
        }

        val monthKey = "2026-03"
        scrollToTag(SpendingTags.group(SpendingDrillDownKind.MONTH, monthKey))
        composeRule.onNodeWithTag(
            SpendingTags.group(SpendingDrillDownKind.MONTH, monthKey),
        ).assertHasClickAction().performClick()

        scrollToTag(SpendingTags.acquisition("e1"))
        composeRule.onNodeWithTag(SpendingTags.acquisition("e1")).assertIsDisplayed()
        composeRule.onNodeWithTag(SpendingTags.acquisition("e2")).assertDoesNotExist()

        scrollToTag(SpendingTags.DRILLDOWN_BACK)
        composeRule.onNodeWithTag(SpendingTags.DRILLDOWN_BACK).performClick()
        scrollToTag(SpendingTags.group(SpendingDrillDownKind.MONTH, monthKey))
        composeRule.onNodeWithTag(
            SpendingTags.group(SpendingDrillDownKind.MONTH, monthKey),
        ).assertIsDisplayed()
    }

    @Test
    public fun filtroSemResultadoDesabilitaExportacao() {
        composeRule.setContent {
            DiecastTheme { SpendingHost() }
        }

        scrollToTag(SpendingTags.EXPORT)
        composeRule.onNodeWithTag(SpendingTags.EXPORT).assertIsEnabled()

        scrollToTag(SpendingTags.filterHeader("condition"))
        composeRule.onNodeWithTag(SpendingTags.filterHeader("condition"))
            .performClick()
        scrollToTag(SpendingTags.filterOption("condition", "DAMAGED"))
        composeRule.onNodeWithTag(SpendingTags.filterOption("condition", "DAMAGED"))
            .performClick()

        scrollToText("Nenhum resultado para os filtros.")
        composeRule.onNodeWithText("Nenhum resultado para os filtros.")
            .assertIsDisplayed()
        scrollToTag(SpendingTags.EXPORT)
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
        composeRule.onNodeWithTag(SpendingTags.LIST)
            .performScrollToNode(hasTestTag(SpendingTags.EXPORT))
        composeRule.onNodeWithTag(SpendingTags.EXPORT)
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)

        width.value = 1000.dp
        fontScale.value = 1f
        composeRule.waitForIdle()
        composeRule.onNodeWithTag(SpendingTags.LIST)
            .performScrollToNode(hasTestTag(SpendingTags.EXPORT))
        composeRule.onNodeWithTag(SpendingTags.EXPORT).assertIsDisplayed()
    }

    private fun scrollToTag(tag: String) {
        composeRule.onNodeWithTag(SpendingTags.LIST).performScrollToNode(hasTestTag(tag))
    }

    private fun scrollToText(text: String) {
        composeRule.onNodeWithTag(SpendingTags.LIST).performScrollToNode(hasText(text))
    }

    @Composable
    private fun SpendingHost(onOpenExemplar: (String) -> Unit = {}) {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val viewModel = remember {
            SpendingViewModel(
                reportRepository = FakeReportRepository(sampleExemplars()),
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
        )
    }

    private fun fixedClock(): Clock =
        Clock.fixed(Instant.parse("2026-03-15T12:00:00Z"), ZoneOffset.UTC)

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
