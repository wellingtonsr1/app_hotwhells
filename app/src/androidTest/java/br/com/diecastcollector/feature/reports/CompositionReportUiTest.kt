package br.com.diecastcollector.feature.reports

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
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
import br.com.diecastcollector.domain.model.CompositionFilter
import br.com.diecastcollector.domain.model.CompositionOptionsBuilder
import br.com.diecastcollector.domain.model.CompositionReportCalculator
import br.com.diecastcollector.domain.model.ReportExemplar
import br.com.diecastcollector.domain.model.ReportGrouping
import br.com.diecastcollector.ui.theme.DiecastTheme
import br.com.diecastcollector.ui.theme.ThemeMode
import com.google.common.truth.Truth.assertThat
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** RF01 Composição: agrupamento, drill-down e retorno com estado preservado (T013, US1). */
@RunWith(AndroidJUnit4::class)
public class CompositionReportUiTest {

    @get:Rule
    public val composeRule = createComposeRule()

    @Test
    public fun agrupamentoExibeBarraListaEAlternaAgrupamento() {
        composeRule.setContent {
            DiecastTheme { StatefulComposition() }
        }

        scrollToTag(CompositionReportTags.grouping(ReportGrouping.MANUFACTURER))
        composeRule.onNodeWithTag(CompositionReportTags.grouping(ReportGrouping.MANUFACTURER))
            .assertIsSelected()
        scrollToTag(CompositionReportTags.group("manufacturer:mf1"))
        composeRule.onNodeWithTag(CompositionReportTags.group("manufacturer:mf1"))
            .assertIsDisplayed()
        scrollToTag(CompositionReportTags.group("manufacturer:mf2"))
        composeRule.onNodeWithTag(CompositionReportTags.group("manufacturer:mf2"))
            .assertIsDisplayed()

        scrollToTag(CompositionReportTags.grouping(ReportGrouping.SERIES))
        composeRule.onNodeWithTag(CompositionReportTags.grouping(ReportGrouping.SERIES))
            .performClick()

        composeRule.onNodeWithTag(CompositionReportTags.grouping(ReportGrouping.SERIES))
            .assertIsSelected()
        scrollToTag(CompositionReportTags.group("series:s1"))
        composeRule.onNodeWithTag(CompositionReportTags.group("series:s1"))
            .assertIsDisplayed()
        scrollToTag(CompositionReportTags.group("series:${CompositionFilter.NO_SERIES}"))
        composeRule.onNodeWithTag(CompositionReportTags.group("series:${CompositionFilter.NO_SERIES}"))
            .assertIsDisplayed()
    }

    @Test
    public fun grupoAbreDrillDownEExemplarAbreFicha() {
        var opened: String? = null
        composeRule.setContent {
            DiecastTheme { StatefulComposition(onOpenExemplar = { opened = it }) }
        }

        scrollToTag(CompositionReportTags.group("manufacturer:mf1"))
        composeRule.onNodeWithTag(CompositionReportTags.group("manufacturer:mf1"))
            .performClick()

        scrollToTag(CompositionReportTags.DRILLDOWN_BACK)
        composeRule.onNodeWithTag(CompositionReportTags.DRILLDOWN_BACK)
            .assertIsDisplayed()
        scrollToTag(CompositionReportTags.exemplar("e1"))
        composeRule.onNodeWithTag(CompositionReportTags.exemplar("e1"))
            .assertIsDisplayed()
        scrollToTag(CompositionReportTags.exemplar("e2"))
        composeRule.onNodeWithTag(CompositionReportTags.exemplar("e2"))
            .assertIsDisplayed()
        composeRule.onNodeWithTag(CompositionReportTags.exemplar("e4"))
            .assertDoesNotExist()

        scrollToTag(CompositionReportTags.exemplar("e1"))
        composeRule.onNodeWithTag(CompositionReportTags.exemplar("e1"))
            .performClick()
        assertThat(opened).isEqualTo("e1")

        scrollToTag(CompositionReportTags.DRILLDOWN_BACK)
        composeRule.onNodeWithTag(CompositionReportTags.DRILLDOWN_BACK)
            .performClick()
        scrollToTag(CompositionReportTags.group("manufacturer:mf1"))
        composeRule.onNodeWithTag(CompositionReportTags.group("manufacturer:mf1"))
            .assertIsDisplayed()
    }

    @Test
    public fun retornoDaFichaPreservaAgrupamentoFiltroEDrillDown() {
        composeRule.setContent {
            DiecastTheme { CompositionHost() }
        }

        scrollToTag(CompositionReportTags.grouping(ReportGrouping.SERIES))
        composeRule.onNodeWithTag(CompositionReportTags.grouping(ReportGrouping.SERIES))
            .performClick()
        expandFilter("condition")
        scrollToTag(CompositionReportTags.filterOption("condition", "SEALED"))
        composeRule.onNodeWithTag(CompositionReportTags.filterOption("condition", "SEALED"))
            .performClick()
        composeRule.onNodeWithTag(CompositionReportTags.filterOption("condition", "SEALED"))
            .assertIsSelected()
        scrollToTag(CompositionReportTags.group("series:s1"))
        composeRule.onNodeWithTag(CompositionReportTags.group("series:s1"))
            .performClick()
        scrollToTag(CompositionReportTags.exemplar("e1"))
        composeRule.onNodeWithTag(CompositionReportTags.exemplar("e1"))
            .performClick()

        composeRule.onNodeWithText("Ficha do exemplar e1").assertIsDisplayed()
        composeRule.onNodeWithText("Voltar").performClick()

        scrollToTag(CompositionReportTags.grouping(ReportGrouping.SERIES))
        composeRule.onNodeWithTag(CompositionReportTags.grouping(ReportGrouping.SERIES))
            .assertIsSelected()
        // A seção de filtros também permanece expandida no retorno da ficha.
        scrollToTag(CompositionReportTags.filterOption("condition", "SEALED"))
        composeRule.onNodeWithTag(CompositionReportTags.filterOption("condition", "SEALED"))
            .assertIsSelected()
        scrollToTag(CompositionReportTags.DRILLDOWN_BACK)
        composeRule.onNodeWithTag(CompositionReportTags.DRILLDOWN_BACK)
            .assertIsDisplayed()
        scrollToTag(CompositionReportTags.exemplar("e1"))
        composeRule.onNodeWithTag(CompositionReportTags.exemplar("e1"))
            .assertIsDisplayed()
    }

    @Test
    public fun exportacaoVisivelCompactaComFonte200EExpandida() {
        val width = mutableStateOf(360.dp)
        val fontScale = mutableStateOf(2f)
        val mode = mutableStateOf(ThemeMode.DARK)
        composeRule.setContent {
            DiecastTheme(mode = mode.value) {
                WindowSizeFrame(width = width.value, height = 600.dp, fontScale = fontScale.value) {
                    StatefulComposition()
                }
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithText("Coleção por fabricante, série e escala").assertIsDisplayed()
        scrollToTag("report-export")
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("report-export")
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)

        mode.value = ThemeMode.LIGHT
        width.value = 1000.dp
        fontScale.value = 1f
        composeRule.waitForIdle()
        scrollToTag("report-export")
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("report-export").assertIsDisplayed()
    }

    @Test
    public fun todosOsSeisAgrupamentosFicamSelecionados() {
        composeRule.setContent {
            DiecastTheme { StatefulComposition() }
        }

        ReportGrouping.entries.forEach { grouping ->
            scrollToTag(CompositionReportTags.grouping(grouping))
            composeRule.onNodeWithTag(CompositionReportTags.grouping(grouping))
                .performClick()
            composeRule.onNodeWithTag(CompositionReportTags.grouping(grouping))
                .assertIsSelected()
        }
    }

    @Test
    public fun filtrosRecolhemPreservamSelecaoEAtualizamResultados() {
        composeRule.setContent {
            DiecastTheme { StatefulComposition() }
        }

        scrollToText("Limpar filtros")
        composeRule.onNodeWithText("Limpar filtros")
            .assertIsNotEnabled()
        composeRule.onNodeWithTag(CompositionReportTags.filterOption("condition", "LOOSE"))
            .assertDoesNotExist()

        scrollToTag(CompositionReportTags.filterHeader("condition"))
        composeRule.onNodeWithTag(CompositionReportTags.filterHeader("condition"))
            .assertHeightIsAtLeast(48.dp)
            .performClick()
        scrollToTag(CompositionReportTags.filterOption("condition", "LOOSE"))
        composeRule.onNodeWithTag(CompositionReportTags.filterOption("condition", "LOOSE"))
            .performClick()
            .assertIsSelected()
        composeRule.onNodeWithTag(CompositionReportTags.group("manufacturer:mf2"))
            .assertDoesNotExist()

        // Recolhe: a seleção continua visível no cabeçalho e o chip some da composição.
        scrollToTag(CompositionReportTags.filterHeader("condition"))
        composeRule.onNodeWithTag(CompositionReportTags.filterHeader("condition"))
            .performClick()
        composeRule.onNodeWithTag(CompositionReportTags.filterOption("condition", "LOOSE"))
            .assertDoesNotExist()
        composeRule.onNodeWithText("Solto").assertExists()
        composeRule.onNodeWithText("1 selecionado").assertExists()

        // Expande de novo: a seleção foi preservada.
        scrollToTag(CompositionReportTags.filterHeader("condition"))
        composeRule.onNodeWithTag(CompositionReportTags.filterHeader("condition"))
            .performClick()
        scrollToTag(CompositionReportTags.filterOption("condition", "LOOSE"))
        composeRule.onNodeWithTag(CompositionReportTags.filterOption("condition", "LOOSE"))
            .assertIsSelected()

        scrollToText("Limpar filtros")
        composeRule.onNodeWithText("Limpar filtros")
            .assertIsEnabled()
            .performClick()
        scrollToTag(CompositionReportTags.group("manufacturer:mf2"))
        composeRule.onNodeWithTag(CompositionReportTags.group("manufacturer:mf2"))
            .assertIsDisplayed()
        scrollToText("Limpar filtros")
        composeRule.onNodeWithText("Limpar filtros")
            .assertIsNotEnabled()
    }

    @Test
    public fun combinaFiltrosRemoveSelecaoEAtualizaResultados() {
        composeRule.setContent {
            DiecastTheme { StatefulComposition() }
        }

        expandFilter("manufacturer")
        scrollToTag(CompositionReportTags.filterOption("manufacturer", "mf1"))
        composeRule.onNodeWithTag(CompositionReportTags.filterOption("manufacturer", "mf1"))
            .performClick()
            .assertIsSelected()
        expandFilter("condition")
        scrollToTag(CompositionReportTags.filterOption("condition", "LOOSE"))
        composeRule.onNodeWithTag(CompositionReportTags.filterOption("condition", "LOOSE"))
            .performClick()
            .assertIsSelected()
        scrollToTag(CompositionReportTags.metric("exemplars"))
        composeRule.onNodeWithTag(CompositionReportTags.metric("exemplars")).assertExists()
        composeRule.onNodeWithTag(CompositionReportTags.group("manufacturer:mf2"))
            .assertDoesNotExist()
        scrollToTag(CompositionReportTags.filterHeader("condition"))
        composeRule.onNodeWithTag(CompositionReportTags.filterHeader("condition"))
            .assertTextContains("1 selecionado", substring = true)
        scrollToTag(CompositionReportTags.filterHeader("manufacturer"))
        composeRule.onNodeWithTag(CompositionReportTags.filterHeader("manufacturer"))
            .assertTextContains("Hot Wheels", substring = true)

        // Remove a condição clicando no chip selecionado; o fabricante continua ativo.
        scrollToTag(CompositionReportTags.filterOption("condition", "LOOSE"))
        composeRule.onNodeWithTag(CompositionReportTags.filterOption("condition", "LOOSE"))
            .performClick()
            .assertIsNotSelected()
        scrollToTag(CompositionReportTags.filterOption("manufacturer", "mf1"))
        composeRule.onNodeWithTag(CompositionReportTags.filterOption("manufacturer", "mf1"))
            .assertIsSelected()

        // Remove o fabricante: o outro fabricante volta ao resumo.
        scrollToTag(CompositionReportTags.filterOption("manufacturer", "mf1"))
        composeRule.onNodeWithTag(CompositionReportTags.filterOption("manufacturer", "mf1"))
            .performClick()
            .assertIsNotSelected()
        scrollToTag(CompositionReportTags.group("manufacturer:mf2"))
        composeRule.onNodeWithTag(CompositionReportTags.group("manufacturer:mf2"))
            .assertIsDisplayed()
    }

    @Test
    public fun fabricantesComCapitalizacaoDiferenteNaoSeMisturam() {
        val base = sampleExemplars()
        val exemplars = listOf(
            base[0].copy(
                exemplarId = "a1",
                manufacturerId = "mf-up",
                manufacturerName = "Hot Wheels",
                variantId = "v-up",
            ),
            base[0].copy(
                exemplarId = "a2",
                manufacturerId = "mf-low",
                manufacturerName = "hotweels",
                variantId = "v-low",
            ),
        )
        composeRule.setContent {
            DiecastTheme { StatefulComposition(exemplars = exemplars) }
        }

        expandFilter("manufacturer")
        scrollToTag(CompositionReportTags.filterOption("manufacturer", "mf-up"))
        composeRule.onNodeWithTag(CompositionReportTags.filterOption("manufacturer", "mf-up"))
            .assertExists()
        scrollToTag(CompositionReportTags.filterOption("manufacturer", "mf-low"))
        composeRule.onNodeWithTag(CompositionReportTags.filterOption("manufacturer", "mf-low"))
            .assertExists()
        scrollToTag(CompositionReportTags.group("manufacturer:mf-up"))
        composeRule.onNodeWithTag(CompositionReportTags.group("manufacturer:mf-up"))
            .assertIsDisplayed()
        scrollToTag(CompositionReportTags.group("manufacturer:mf-low"))
        composeRule.onNodeWithTag(CompositionReportTags.group("manufacturer:mf-low"))
            .assertIsDisplayed()
    }

    @Test
    public fun indicadoresAntesDoAgrupamentoEOrigemEExportacaoNoFim() {
        composeRule.setContent {
            DiecastTheme { StatefulComposition() }
        }

        scrollToTag(CompositionReportTags.metric("exemplars"))
        composeRule.onNodeWithTag(CompositionReportTags.metric("exemplars")).assertIsDisplayed()
        composeRule.onNodeWithTag(CompositionReportTags.metric("models")).assertExists()
        composeRule.onNodeWithTag(CompositionReportTags.metric("groups")).assertExists()
        scrollToTag(CompositionReportTags.grouping(ReportGrouping.MANUFACTURER))
        composeRule.onNodeWithTag(CompositionReportTags.grouping(ReportGrouping.MANUFACTURER))
            .assertIsDisplayed()
        scrollToText(
            "Base: 4 exemplares considerados · 3 saídas (vendidos, trocados ou arquivados) · Filtros: nenhum filtro",
        )
        composeRule.onNodeWithText(
            "Base: 4 exemplares considerados · 3 saídas (vendidos, trocados ou arquivados) · Filtros: nenhum filtro",
        ).assertIsDisplayed()
        scrollToTag("report-export")
        composeRule.onNodeWithTag("report-export")
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)
    }

    @Test
    public fun pluraisEsingularNaOrigemNosGraficosECartoes() {
        composeRule.setContent {
            DiecastTheme { StatefulComposition() }
        }

        scrollToText("1 exemplar · 1 modelo · 25,0%")
        composeRule.onNodeWithText("1 exemplar · 1 modelo · 25,0%").assertIsDisplayed()
        scrollToText("1 modelo · 1 exemplar")
        composeRule.onNodeWithText("1 modelo · 1 exemplar").assertIsDisplayed()
        composeRule.onNodeWithText("Participação: 25,0%").assertIsDisplayed()
        scrollToText(
            "Base: 4 exemplares considerados · 3 saídas (vendidos, trocados ou arquivados) · Filtros: nenhum filtro",
        )
        composeRule.onNodeWithText(
            "Base: 4 exemplares considerados · 3 saídas (vendidos, trocados ou arquivados) · Filtros: nenhum filtro",
        ).assertIsDisplayed()
        scrollToTag(CompositionReportTags.metric("models"))
        composeRule.onNodeWithTag(CompositionReportTags.metric("models")).assertExists()
        composeRule.onNodeWithTag(CompositionReportTags.metric("exemplars")).assertExists()
        composeRule.onNodeWithTag(CompositionReportTags.metric("groups")).assertExists()
    }

    @Test
    public fun origemNoSingular() {
        val exemplar = sampleExemplars()[1].copy(exemplarId = "s1")
        composeRule.setContent {
            DiecastTheme { StatefulComposition(exemplars = listOf(exemplar)) }
        }

        scrollToText(
            "Base: 1 exemplar considerado · 1 saída (vendidos, trocados ou arquivados) · Filtros: nenhum filtro",
        )
        composeRule.onNodeWithText(
            "Base: 1 exemplar considerado · 1 saída (vendidos, trocados ou arquivados) · Filtros: nenhum filtro",
        ).assertIsDisplayed()
        scrollToText("1 exemplar · 1 modelo · 100,0%")
        composeRule.onNodeWithText("1 exemplar · 1 modelo · 100,0%").assertIsDisplayed()
    }

    @Test
    public fun variantesExtensasMostramMaisEPreservamSelecao() {
        val many = List(30) { index ->
            sampleExemplars()[0].copy(
                exemplarId = "x$index",
                modelId = "cm$index",
                modelName = "Modelo $index",
                variantId = "var$index",
                colorName = "Cor muito longa da variante $index",
            )
        }
        composeRule.setContent {
            DiecastTheme { StatefulComposition(exemplars = many) }
        }

        scrollToTag(CompositionReportTags.filterHeader("variant"))
        composeRule.onNodeWithTag(CompositionReportTags.filterHeader("variant"))
            .performClick()
        composeRule.onNodeWithTag(CompositionReportTags.filterOption("variant", "var29"))
            .assertDoesNotExist()
        scrollToTag(CompositionReportTags.filterShowMore("variant"))
        composeRule.onNodeWithTag(CompositionReportTags.filterShowMore("variant"))
            .assertHeightIsAtLeast(48.dp)
            .performClick()
        scrollToTag(CompositionReportTags.filterOption("variant", "var29"))
        composeRule.onNodeWithTag(CompositionReportTags.filterOption("variant", "var29"))
            .performClick()
            .assertIsSelected()
        composeRule.onNodeWithTag(CompositionReportTags.filterOption("variant", "var29"))
            .assertTextContains("Cor muito longa da variante 29", substring = true)

        scrollToTag(CompositionReportTags.filterHeader("variant"))
        composeRule.onNodeWithTag(CompositionReportTags.filterHeader("variant"))
            .performClick()
        composeRule.onNodeWithTag(CompositionReportTags.filterOption("variant", "var29"))
            .assertDoesNotExist()
        scrollToTag(CompositionReportTags.filterHeader("variant"))
        composeRule.onNodeWithTag(CompositionReportTags.filterHeader("variant"))
            .performClick()
        scrollToTag(CompositionReportTags.filterOption("variant", "var29"))
        composeRule.onNodeWithTag(CompositionReportTags.filterOption("variant", "var29"))
            .assertIsSelected()
    }

    private fun scrollToTag(tag: String) {
        composeRule.onNodeWithTag(CompositionReportTags.LIST).performScrollToNode(hasTestTag(tag))
    }

    private fun scrollToText(text: String) {
        composeRule.onNodeWithTag(CompositionReportTags.LIST).performScrollToNode(hasText(text))
    }

    private fun expandFilter(dimension: String) {
        scrollToTag(CompositionReportTags.filterHeader(dimension))
        composeRule.onNodeWithTag(CompositionReportTags.filterHeader(dimension))
            .performClick()
    }

    @Composable
    private fun StatefulComposition(
        onOpenExemplar: (String) -> Unit = {},
        exemplars: List<ReportExemplar> = sampleExemplars(),
    ) {
        var groupingName by rememberSaveable { mutableStateOf(ReportGrouping.MANUFACTURER.name) }
        val filterSaver = listSaver<CompositionFilter, String?>(
            save = {
                listOf(
                    it.manufacturerId,
                    it.seriesId,
                    it.scale,
                    it.variantId,
                    it.locationId,
                    it.condition,
                )
            },
            restore = {
                CompositionFilter(
                    manufacturerId = it[0],
                    seriesId = it[1],
                    scale = it[2],
                    variantId = it[3],
                    locationId = it[4],
                    condition = it[5],
                )
            },
        )
        var filter by rememberSaveable(stateSaver = filterSaver) { mutableStateOf(CompositionFilter()) }
        var selectedGroup by rememberSaveable { mutableStateOf<String?>(null) }
        val grouping = ReportGrouping.valueOf(groupingName)
        val report = remember(grouping, filter, exemplars) {
            CompositionReportCalculator.build(
                exemplars = exemplars,
                grouping = grouping,
                filter = filter,
                locations = emptyList(),
            )
        }
        val options = remember(exemplars) { CompositionOptionsBuilder.from(exemplars, emptyList()) }
        CompositionContent(
            state = CompositionUiState(
                loading = false,
                baseExemplarCount = exemplars.size,
                baseIsEmpty = false,
                grouping = grouping,
                filter = filter,
                options = options,
                report = report,
                selectedGroupKey = selectedGroup,
            ),
            onBack = {},
            onSelectGrouping = { groupingName = it.name },
            onFilterChange = {
                filter = it
                selectedGroup = null
            },
            onClearFilters = {
                filter = CompositionFilter()
                selectedGroup = null
            },
            onOpenGroup = { selectedGroup = it },
            onCloseGroup = { selectedGroup = null },
            onOpenExemplar = onOpenExemplar,
        )
    }

    @Composable
    private fun CompositionHost() {
        var openedExemplar by rememberSaveable { mutableStateOf<String?>(null) }
        val stateHolder = rememberSaveableStateHolder()
        val opened = openedExemplar
        if (opened != null) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("Ficha do exemplar $opened")
                Button(onClick = { openedExemplar = null }) {
                    Text("Voltar")
                }
            }
        } else {
            // Reproduz a pilha de navegação: o relatório permanece guardado enquanto a
            // ficha está aberta e volta com o mesmo estado (FR-6008/FR-6011).
            stateHolder.SaveableStateProvider("composition-report") {
                StatefulComposition(onOpenExemplar = { openedExemplar = it })
            }
        }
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
        ),
        ReportExemplar(
            exemplarId = "e2",
            internalCode = "HW-2",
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
            condition = "LOOSE",
            status = "SOLD",
            locationId = null,
            locationName = null,
        ),
        ReportExemplar(
            exemplarId = "e3",
            internalCode = "HW-3",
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
            condition = "DAMAGED",
            status = "TRADED",
            locationId = null,
            locationName = null,
        ),
        ReportExemplar(
            exemplarId = "e4",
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
            status = "ARCHIVED",
            locationId = "loc2",
            locationName = "Caixa",
        ),
    )
}
