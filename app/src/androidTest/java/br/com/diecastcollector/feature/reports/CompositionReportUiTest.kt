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
import androidx.compose.ui.test.assertCountEquals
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
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import br.com.diecastcollector.domain.model.CompositionFilter
import br.com.diecastcollector.domain.model.CompositionOptionsBuilder
import br.com.diecastcollector.domain.model.CompositionReportCalculator
import br.com.diecastcollector.domain.model.ReportExemplar
import br.com.diecastcollector.domain.model.ReportGrouping
import br.com.diecastcollector.testing.WindowSizeFrame
import br.com.diecastcollector.ui.theme.DiecastTheme
import br.com.diecastcollector.ui.theme.ThemeMode
import com.google.common.truth.Truth.assertThat
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** RF01 Composição: agrupamento, filtros, Top 5, drill-down e retorno com estado preservado. */
@RunWith(AndroidJUnit4::class)
public class CompositionReportUiTest {

    @get:Rule
    public val composeRule = createComposeRule()

    @Test
    public fun agrupamentoExibeBarraListaEAlternaAgrupamento() {
        composeRule.setContent {
            DiecastTheme { StatefulComposition() }
        }

        scrollToGrouping(ReportGrouping.MANUFACTURER)
        composeRule.onNodeWithTag(CompositionReportTags.grouping(ReportGrouping.MANUFACTURER))
            .assertIsSelected()
        scrollToTag(CompositionReportTags.group("manufacturer:hotwheels"))
        composeRule.onNodeWithTag(CompositionReportTags.group("manufacturer:hotwheels"))
            .assertIsDisplayed()
        scrollToTag(CompositionReportTags.group("manufacturer:matchbox"))
        composeRule.onNodeWithTag(CompositionReportTags.group("manufacturer:matchbox"))
            .assertIsDisplayed()

        scrollToGrouping(ReportGrouping.SERIES)
        composeRule.onNodeWithTag(CompositionReportTags.grouping(ReportGrouping.SERIES))
            .performClick()

        composeRule.onNodeWithTag(CompositionReportTags.grouping(ReportGrouping.SERIES))
            .assertIsSelected()
        scrollToTag(CompositionReportTags.group("series:mainline"))
        composeRule.onNodeWithTag(CompositionReportTags.group("series:mainline"))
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

        scrollToTag(CompositionReportTags.group("manufacturer:hotwheels"))
        composeRule.onNodeWithTag(CompositionReportTags.group("manufacturer:hotwheels"))
            .performClick()
        scrollToTag(CompositionReportTags.detail("manufacturer:hotwheels"))
        composeRule.onNodeWithTag(CompositionReportTags.detail("manufacturer:hotwheels"))
            .assertIsDisplayed()
        scrollToTag(CompositionReportTags.detailOpen("manufacturer:hotwheels"))
        composeRule.onNodeWithTag(CompositionReportTags.detailOpen("manufacturer:hotwheels"))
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
        scrollToTag(CompositionReportTags.group("manufacturer:hotwheels"))
        composeRule.onNodeWithTag(CompositionReportTags.group("manufacturer:hotwheels"))
            .assertIsDisplayed()
    }

    @Test
    public fun cartaoExpandeERecolheDetalhesNoProprioCartao() {
        composeRule.setContent {
            DiecastTheme { StatefulComposition() }
        }

        scrollToTag(CompositionReportTags.group("manufacturer:hotwheels"))
        composeRule.onNodeWithTag(CompositionReportTags.group("manufacturer:hotwheels"))
            .performClick()
        scrollToTag(CompositionReportTags.detail("manufacturer:hotwheels"))
        composeRule.onNodeWithTag(CompositionReportTags.detail("manufacturer:hotwheels"))
            .assertIsDisplayed()
        scrollToTag(CompositionReportTags.detailOpen("manufacturer:hotwheels"))
        composeRule.onNodeWithTag(CompositionReportTags.detailOpen("manufacturer:hotwheels"))
            .assertIsDisplayed()
        composeRule.onNodeWithTag(CompositionReportTags.DRILLDOWN_BACK).assertDoesNotExist()

        scrollToTag(CompositionReportTags.group("manufacturer:hotwheels"))
        composeRule.onNodeWithTag(CompositionReportTags.group("manufacturer:hotwheels"))
            .performClick()
        composeRule.onNodeWithTag(CompositionReportTags.detail("manufacturer:hotwheels"))
            .assertDoesNotExist()
        composeRule.onNodeWithTag(CompositionReportTags.detailOpen("manufacturer:hotwheels"))
            .assertDoesNotExist()
    }

    @Test
    public fun retornoDaFichaPreservaAgrupamentoFiltroEDrillDown() {
        composeRule.setContent {
            DiecastTheme { CompositionHost() }
        }

        scrollToGrouping(ReportGrouping.SERIES)
        composeRule.onNodeWithTag(CompositionReportTags.grouping(ReportGrouping.SERIES))
            .performClick()
        openFilters()
        sheetScrollToTag(CompositionReportTags.filterHeader("condition"))
        composeRule.onNodeWithTag(CompositionReportTags.filterHeader("condition"))
            .performClick()
        sheetScrollToTag(CompositionReportTags.filterOption("condition", "SEALED"))
        composeRule.onNodeWithTag(CompositionReportTags.filterOption("condition", "SEALED"))
            .performClick()
            .assertIsSelected()
        closeFilters()

        scrollToTag(CompositionReportTags.group("series:mainline"))
        composeRule.onNodeWithTag(CompositionReportTags.group("series:mainline"))
            .performClick()
        scrollToTag(CompositionReportTags.detailOpen("series:mainline"))
        composeRule.onNodeWithTag(CompositionReportTags.detailOpen("series:mainline"))
            .performClick()
        scrollToTag(CompositionReportTags.exemplar("e1"))
        composeRule.onNodeWithTag(CompositionReportTags.exemplar("e1"))
            .performClick()

        composeRule.onNodeWithText("Ficha do exemplar e1").assertIsDisplayed()
        composeRule.onNodeWithText("Voltar").performClick()

        scrollToGrouping(ReportGrouping.SERIES)
        composeRule.onNodeWithTag(CompositionReportTags.grouping(ReportGrouping.SERIES))
            .assertIsSelected()
        composeRule.onNodeWithTag(CompositionReportTags.FILTERS_BADGE).assertIsDisplayed()
        scrollToTag(CompositionReportTags.DRILLDOWN_BACK)
        composeRule.onNodeWithTag(CompositionReportTags.DRILLDOWN_BACK)
            .assertIsDisplayed()
        scrollToTag(CompositionReportTags.exemplar("e1"))
        composeRule.onNodeWithTag(CompositionReportTags.exemplar("e1"))
            .assertIsDisplayed()
        // O filtro continua aplicado depois do retorno da ficha.
        openFilters()
        sheetScrollToTag(CompositionReportTags.filterOption("condition", "SEALED"))
        composeRule.onNodeWithTag(CompositionReportTags.filterOption("condition", "SEALED"))
            .assertIsSelected()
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
        composeRule.onNodeWithText("Composição da coleção").assertIsDisplayed()
        composeRule.onNodeWithText("Por fabricante, série e escala").assertIsDisplayed()
        composeRule.onNodeWithTag(CompositionReportTags.metric("models")).assertIsDisplayed()
        composeRule.onNodeWithTag(CompositionReportTags.EXPORT_BAR).assertIsDisplayed()
        composeRule.onNodeWithTag(CompositionReportTags.EXPORT)
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)

        mode.value = ThemeMode.LIGHT
        width.value = 1000.dp
        fontScale.value = 1f
        composeRule.waitForIdle()
        composeRule.onNodeWithTag(CompositionReportTags.EXPORT_BAR).assertIsDisplayed()
        composeRule.onNodeWithTag(CompositionReportTags.EXPORT).assertIsDisplayed()
        composeRule.onNodeWithTag(CompositionReportTags.metric("groups")).assertIsDisplayed()
    }

    @Test
    public fun todosOsSeisAgrupamentosFicamSelecionados() {
        composeRule.setContent {
            DiecastTheme { StatefulComposition() }
        }

        ReportGrouping.entries.forEach { grouping ->
            scrollToGrouping(grouping)
            composeRule.onNodeWithTag(CompositionReportTags.grouping(grouping))
                .performClick()
            composeRule.onNodeWithTag(CompositionReportTags.grouping(grouping))
                .assertIsSelected()
        }
    }

    @Test
    public fun filtrosNoSheetComBadgeLimparEConcluir() {
        composeRule.setContent {
            DiecastTheme { StatefulComposition() }
        }

        composeRule.onNodeWithTag(CompositionReportTags.FILTERS_BADGE).assertDoesNotExist()
        openFilters()
        composeRule.onNodeWithTag(CompositionReportTags.FILTER_SHEET).assertIsDisplayed()
        composeRule.onNodeWithText("Limpar filtros").assertIsNotEnabled()
        composeRule.onNodeWithTag(CompositionReportTags.filterOption("condition", "LOOSE"))
            .assertDoesNotExist()

        composeRule.onNodeWithTag(CompositionReportTags.filterHeader("condition"))
            .assertHeightIsAtLeast(48.dp)
            .performClick()
        sheetScrollToTag(CompositionReportTags.filterOption("condition", "LOOSE"))
        composeRule.onNodeWithTag(CompositionReportTags.filterOption("condition", "LOOSE"))
            .performClick()
            .assertIsSelected()
        composeRule.onNodeWithText("Filtros ativos: 1").assertExists()

        // Recolhe: a seleção continua visível no cabeçalho e o chip some.
        composeRule.onNodeWithTag(CompositionReportTags.filterHeader("condition"))
            .performClick()
        composeRule.onNodeWithTag(CompositionReportTags.filterOption("condition", "LOOSE"))
            .assertDoesNotExist()
        composeRule.onNodeWithText("Solto").assertExists()
        composeRule.onNodeWithText("1 selecionado").assertExists()

        closeFilters()
        composeRule.onNodeWithTag(CompositionReportTags.FILTERS_BADGE)
            .assertIsDisplayed()
            .assertTextContains("1")
        scrollToTag(CompositionReportTags.group("manufacturer:hotwheels"))
        composeRule.onNodeWithTag(CompositionReportTags.group("manufacturer:matchbox"))
            .assertDoesNotExist()

        // Reabre: a seleção foi preservada; limpar zera tudo e remove o badge.
        openFilters()
        composeRule.onNodeWithTag(CompositionReportTags.filterHeader("condition"))
            .performClick()
        sheetScrollToTag(CompositionReportTags.filterOption("condition", "LOOSE"))
        composeRule.onNodeWithTag(CompositionReportTags.filterOption("condition", "LOOSE"))
            .assertIsSelected()
        sheetScrollToTag(CompositionReportTags.FILTERS_DONE)
        composeRule.onNodeWithText("Limpar filtros").assertIsEnabled().performClick()
        closeFilters()

        composeRule.onNodeWithTag(CompositionReportTags.FILTERS_BADGE).assertDoesNotExist()
        scrollToTag(CompositionReportTags.group("manufacturer:matchbox"))
        composeRule.onNodeWithTag(CompositionReportTags.group("manufacturer:matchbox"))
            .assertIsDisplayed()
        openFilters()
        composeRule.onNodeWithText("Limpar filtros").assertIsNotEnabled()
    }

    @Test
    public fun combinaFiltrosRemoveSelecaoEAtualizaResultados() {
        composeRule.setContent {
            DiecastTheme { StatefulComposition() }
        }

        openFilters()
        composeRule.onNodeWithTag(CompositionReportTags.filterHeader("manufacturer"))
            .performClick()
        sheetScrollToTag(CompositionReportTags.filterOption("manufacturer", "mf1"))
        composeRule.onNodeWithTag(CompositionReportTags.filterOption("manufacturer", "mf1"))
            .performClick()
            .assertIsSelected()
        composeRule.onNodeWithTag(CompositionReportTags.filterHeader("condition"))
            .performClick()
        sheetScrollToTag(CompositionReportTags.filterOption("condition", "LOOSE"))
        composeRule.onNodeWithTag(CompositionReportTags.filterOption("condition", "LOOSE"))
            .performClick()
            .assertIsSelected()
        closeFilters()

        composeRule.onNodeWithTag(CompositionReportTags.FILTERS_BADGE).assertIsDisplayed()
        composeRule.onNodeWithTag(CompositionReportTags.group("manufacturer:matchbox"))
            .assertDoesNotExist()
        scrollToTag(CompositionReportTags.metric("exemplars"))
        composeRule.onNodeWithTag(CompositionReportTags.metric("exemplars")).assertExists()

        openFilters()
        composeRule.onNodeWithTag(CompositionReportTags.filterHeader("condition"))
            .assertTextContains("1 selecionado", substring = true)
        composeRule.onNodeWithTag(CompositionReportTags.filterHeader("manufacturer"))
            .assertTextContains("Hot Wheels", substring = true)

        // Remove a condição clicando no chip selecionado; o fabricante continua ativo.
        sheetScrollToTag(CompositionReportTags.filterOption("condition", "LOOSE"))
        composeRule.onNodeWithTag(CompositionReportTags.filterOption("condition", "LOOSE"))
            .performClick()
            .assertIsNotSelected()
        sheetScrollToTag(CompositionReportTags.filterOption("manufacturer", "mf1"))
        composeRule.onNodeWithTag(CompositionReportTags.filterOption("manufacturer", "mf1"))
            .assertIsSelected()

        // Remove o fabricante: o outro fabricante volta ao resumo.
        composeRule.onNodeWithTag(CompositionReportTags.filterOption("manufacturer", "mf1"))
            .performClick()
            .assertIsNotSelected()
        closeFilters()
        scrollToTag(CompositionReportTags.group("manufacturer:matchbox"))
        composeRule.onNodeWithTag(CompositionReportTags.group("manufacturer:matchbox"))
            .assertIsDisplayed()
    }

    @Test
    public fun fabricantesComCapitalizacaoDiferenteUnificamSoNaExibicao() {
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
                manufacturerName = "hotwheels",
                variantId = "v-low",
            ),
            base[0].copy(
                exemplarId = "a3",
                manufacturerId = "mf-other",
                manufacturerName = "hotweels",
                variantId = "v-other",
            ),
        )
        composeRule.setContent {
            DiecastTheme { StatefulComposition(exemplars = exemplars) }
        }

        // Opções de filtro continuam uma por entidade, com o rótulo original.
        openFilters()
        composeRule.onNodeWithTag(CompositionReportTags.filterHeader("manufacturer"))
            .performClick()
        sheetScrollToTag(CompositionReportTags.filterOption("manufacturer", "mf-up"))
        composeRule.onNodeWithTag(CompositionReportTags.filterOption("manufacturer", "mf-up"))
            .assertExists()
        composeRule.onNodeWithTag(CompositionReportTags.filterOption("manufacturer", "mf-low"))
            .assertExists()
        sheetScrollToTag(CompositionReportTags.filterOption("manufacturer", "mf-other"))
        composeRule.onNodeWithTag(CompositionReportTags.filterOption("manufacturer", "mf-other"))
            .assertExists()
        closeFilters()

        // Um grupo unificado com selo «unificado» e um grupo separado para o nome diferente.
        scrollToTag(CompositionReportTags.group("manufacturer:hotwheels"))
        composeRule.onNodeWithTag(CompositionReportTags.group("manufacturer:hotwheels"))
            .assertIsDisplayed()
            .assertTextContains("unificado", substring = true)
        scrollToTag(CompositionReportTags.group("manufacturer:hotweels"))
        composeRule.onNodeWithTag(CompositionReportTags.group("manufacturer:hotweels"))
            .assertIsDisplayed()
    }

    @Test
    public fun indicadoresAntesDoAgrupamentoEOrigemEExportacaoNoFim() {
        composeRule.setContent {
            DiecastTheme { StatefulComposition() }
        }

        composeRule.onNodeWithTag(CompositionReportTags.metric("models")).assertIsDisplayed()
        composeRule.onNodeWithTag(CompositionReportTags.metric("exemplars")).assertIsDisplayed()
        composeRule.onNodeWithTag(CompositionReportTags.metric("groups")).assertIsDisplayed()
        scrollToTag(CompositionReportTags.GROUPING_ROW)
        composeRule.onNodeWithTag(CompositionReportTags.grouping(ReportGrouping.MANUFACTURER))
            .assertIsDisplayed()
        scrollToText(
            "Base: 4 exemplares considerados · 3 saídas (vendidos, trocados ou arquivados) · Filtros: nenhum filtro",
        )
        composeRule.onNodeWithText(
            "Base: 4 exemplares considerados · 3 saídas (vendidos, trocados ou arquivados) · Filtros: nenhum filtro",
        ).assertIsDisplayed()
        composeRule.onNodeWithTag(CompositionReportTags.EXPORT_BAR).assertIsDisplayed()
        composeRule.onNodeWithTag(CompositionReportTags.EXPORT)
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)
    }

    @Test
    public fun indicadoresEmLinhaComFonteNormalEUmPorLinhaComFonteGrande() {
        val fontScale = mutableStateOf(1f)
        composeRule.setContent {
            DiecastTheme {
                WindowSizeFrame(width = 360.dp, height = 700.dp, fontScale = fontScale.value) {
                    StatefulComposition()
                }
            }
        }
        composeRule.waitForIdle()
        val modelsTop = composeRule.onNodeWithTag(CompositionReportTags.metric("models"))
            .fetchSemanticsNode().boundsInRoot.top
        val exemplarsTop = composeRule.onNodeWithTag(CompositionReportTags.metric("exemplars"))
            .fetchSemanticsNode().boundsInRoot.top
        val groupsTop = composeRule.onNodeWithTag(CompositionReportTags.metric("groups"))
            .fetchSemanticsNode().boundsInRoot.top
        assertThat(modelsTop).isEqualTo(exemplarsTop)
        assertThat(exemplarsTop).isEqualTo(groupsTop)

        fontScale.value = 2f
        composeRule.waitForIdle()
        val modelsLarge = composeRule.onNodeWithTag(CompositionReportTags.metric("models"))
            .fetchSemanticsNode().boundsInRoot.top
        val exemplarsLarge = composeRule.onNodeWithTag(CompositionReportTags.metric("exemplars"))
            .fetchSemanticsNode().boundsInRoot.top
        assertThat(exemplarsLarge).isGreaterThan(modelsLarge)
    }

    @Test
    public fun top5VerTodosRecolherExportacaoEConfereEscala() {
        val many = List(7) { index ->
            sampleExemplars()[0].copy(
                exemplarId = "m$index",
                internalCode = "HW-$index",
                modelId = "cm$index",
                modelName = "Modelo $index",
                manufacturerId = "mf$index",
                manufacturerName = "Fabricante $index",
                variantId = "v$index",
            )
        }
        composeRule.setContent {
            DiecastTheme { StatefulComposition(exemplars = many) }
        }

        // Escala: Proporcional é o padrão; trocar para Legível não muda os textos do bloco único.
        scrollToTag(CompositionReportTags.SCALE_PROPORTIONAL)
        composeRule.onNodeWithTag(CompositionReportTags.SCALE_PROPORTIONAL).assertIsSelected()
        scrollToTag(CompositionReportTags.scale(BarScaleMode.READABLE))
        scrollToTag(CompositionReportTags.group("manufacturer:fabricante0"))
        composeRule.onAllNodesWithText("1 modelo · 1 exemplar").onFirst().assertIsDisplayed()
        composeRule.onAllNodesWithText("14,3%").onFirst().assertIsDisplayed()
        scrollToTag(CompositionReportTags.scale(BarScaleMode.READABLE))
        composeRule.onNodeWithTag(CompositionReportTags.scale(BarScaleMode.READABLE))
            .performClick()
            .assertIsSelected()
        scrollToTag(CompositionReportTags.group("manufacturer:fabricante0"))
        composeRule.onAllNodesWithText("1 modelo · 1 exemplar").onFirst().assertIsDisplayed()
        composeRule.onAllNodesWithText("14,3%").onFirst().assertIsDisplayed()

        // Top 5: o 6.º grupo fica oculto até «Ver todos (7)».
        scrollToTag(CompositionReportTags.group("manufacturer:fabricante4"))
        composeRule.onNodeWithTag(CompositionReportTags.group("manufacturer:fabricante4"))
            .assertIsDisplayed()
        composeRule.onNodeWithTag(CompositionReportTags.group("manufacturer:fabricante5"))
            .assertDoesNotExist()
        scrollToTag(CompositionReportTags.seeAll())
        composeRule.onNodeWithText("Ver todos (7)").assertIsDisplayed().performClick()
        scrollToTag(CompositionReportTags.group("manufacturer:fabricante6"))
        composeRule.onNodeWithTag(CompositionReportTags.group("manufacturer:fabricante6"))
            .assertIsDisplayed()
        scrollToTag(CompositionReportTags.seeAll())
        composeRule.onNodeWithText("Recolher").performClick()
        composeRule.onNodeWithTag(CompositionReportTags.group("manufacturer:fabricante5"))
            .assertDoesNotExist()

        // Trocar o agrupamento recolhe de novo para o Top 5.
        scrollToTag(CompositionReportTags.seeAll())
        composeRule.onNodeWithText("Ver todos (7)").performClick()
        scrollToGrouping(ReportGrouping.SCALE)
        composeRule.onNodeWithTag(CompositionReportTags.grouping(ReportGrouping.SCALE))
            .performClick()
        composeRule.onNodeWithTag(CompositionReportTags.seeAll()).assertDoesNotExist()
    }

    @Test
    public fun grupoAbertoForaDoTop5ContinuaAcessivelNoRetornoDaFicha() {
        val many = List(7) { index ->
            sampleExemplars()[0].copy(
                exemplarId = "m$index",
                internalCode = "HW-$index",
                modelId = "cm$index",
                modelName = "Modelo $index",
                manufacturerId = "mf$index",
                manufacturerName = "Fabricante $index",
                variantId = "v$index",
            )
        }
        composeRule.setContent {
            DiecastTheme { CompositionHost(exemplars = many) }
        }

        scrollToTag(CompositionReportTags.seeAll())
        composeRule.onNodeWithText("Ver todos (7)").performClick()
        scrollToTag(CompositionReportTags.group("manufacturer:fabricante6"))
        composeRule.onNodeWithTag(CompositionReportTags.group("manufacturer:fabricante6"))
            .performClick()
        scrollToTag(CompositionReportTags.detailOpen("manufacturer:fabricante6"))
        composeRule.onNodeWithTag(CompositionReportTags.detailOpen("manufacturer:fabricante6"))
            .performClick()

        // Recolhe a lista não está disponível no drill-down; o grupo aberto continua visível.
        scrollToTag(CompositionReportTags.exemplar("m6"))
        composeRule.onNodeWithTag(CompositionReportTags.exemplar("m6"))
            .performClick()
        composeRule.onNodeWithText("Ficha do exemplar m6").assertIsDisplayed()
        composeRule.onNodeWithText("Voltar").performClick()

        scrollToTag(CompositionReportTags.DRILLDOWN_BACK)
        composeRule.onNodeWithTag(CompositionReportTags.DRILLDOWN_BACK).assertIsDisplayed()
        scrollToTag(CompositionReportTags.exemplar("m6"))
        composeRule.onNodeWithTag(CompositionReportTags.exemplar("m6")).assertIsDisplayed()
    }

    @Test
    public fun pluraisEsingularNaOrigemNosGraficosECartoes() {
        composeRule.setContent {
            DiecastTheme { StatefulComposition() }
        }

        scrollToText("1 modelo · 1 exemplar")
        composeRule.onNodeWithText("1 modelo · 1 exemplar").assertIsDisplayed()
        scrollToText("25,0%")
        composeRule.onNodeWithText("25,0%").assertIsDisplayed()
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
        scrollToTag(CompositionReportTags.group("manufacturer:hotwheels"))
        composeRule.onNodeWithTag(CompositionReportTags.group("manufacturer:hotwheels"))
            .assertIsDisplayed()
        composeRule.onNodeWithText("1 modelo · 1 exemplar").assertIsDisplayed()
        composeRule.onNodeWithText("100,0%").assertIsDisplayed()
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

        openFilters()
        composeRule.onNodeWithTag(CompositionReportTags.filterHeader("variant"))
            .performClick()
        composeRule.onNodeWithTag(CompositionReportTags.filterOption("variant", "var29"))
            .assertDoesNotExist()
        sheetScrollToTag(CompositionReportTags.filterShowMore("variant"))
        composeRule.onNodeWithTag(CompositionReportTags.filterShowMore("variant"))
            .assertHeightIsAtLeast(48.dp)
            .performClick()
        sheetScrollToTag(CompositionReportTags.filterOption("variant", "var29"))
        composeRule.onNodeWithTag(CompositionReportTags.filterOption("variant", "var29"))
            .performClick()
            .assertIsSelected()
        composeRule.onNodeWithTag(CompositionReportTags.filterOption("variant", "var29"))
            .assertTextContains("Cor muito longa da variante 29", substring = true)

        sheetScrollToTag(CompositionReportTags.filterHeader("variant"))
        composeRule.onNodeWithTag(CompositionReportTags.filterHeader("variant"))
            .performClick()
        composeRule.onNodeWithTag(CompositionReportTags.filterOption("variant", "var29"))
            .assertDoesNotExist()
        composeRule.onNodeWithTag(CompositionReportTags.filterHeader("variant"))
            .performClick()
        sheetScrollToTag(CompositionReportTags.filterOption("variant", "var29"))
        composeRule.onNodeWithTag(CompositionReportTags.filterOption("variant", "var29"))
            .assertIsSelected()
    }

    private fun scrollToTag(tag: String) {
        composeRule.onNodeWithTag(CompositionReportTags.LIST).performScrollToNode(hasTestTag(tag))
    }

    private fun scrollToText(text: String) {
        composeRule.onNodeWithTag(CompositionReportTags.LIST).performScrollToNode(hasText(text))
    }

    private fun scrollToGrouping(grouping: ReportGrouping) {
        composeRule.onNodeWithTag(CompositionReportTags.LIST)
            .performScrollToNode(hasTestTag(CompositionReportTags.GROUPING_ROW))
        composeRule.onNodeWithTag(CompositionReportTags.GROUPING_ROW)
            .performScrollToNode(hasTestTag(CompositionReportTags.grouping(grouping)))
    }

    private fun openFilters() {
        composeRule.onNodeWithTag(CompositionReportTags.FILTERS_BUTTON).performClick()
        composeRule.waitForIdle()
    }

    private fun closeFilters() {
        sheetScrollToTag(CompositionReportTags.FILTERS_DONE)
        composeRule.onNodeWithTag(CompositionReportTags.FILTERS_DONE).performClick()
        composeRule.waitForIdle()
    }

    private fun sheetScrollToTag(tag: String) {
        composeRule.onNodeWithTag(CompositionReportTags.FILTER_SHEET)
            .performScrollToNode(hasTestTag(tag))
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
        var selectedDetail by rememberSaveable { mutableStateOf<String?>(null) }
        var sheetOpen by rememberSaveable { mutableStateOf(false) }
        var expanded by rememberSaveable { mutableStateOf(false) }
        var visibleCount by rememberSaveable { mutableStateOf(REPORT_PAGE_SIZE) }
        var scaleName by rememberSaveable { mutableStateOf(BarScaleMode.PROPORTIONAL.name) }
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
                selectedDetailKey = selectedDetail,
                isFilterSheetOpen = sheetOpen,
                barScaleMode = BarScaleMode.valueOf(scaleName),
                expanded = expanded,
                visibleCount = visibleCount,
            ),
            onBack = {},
            onSelectGrouping = {
                groupingName = it.name
                selectedGroup = null
                selectedDetail = null
                expanded = false
                visibleCount = REPORT_PAGE_SIZE
            },
            onFilterChange = {
                filter = it
                selectedGroup = null
                selectedDetail = null
                expanded = false
                visibleCount = REPORT_PAGE_SIZE
            },
            onClearFilters = {
                filter = CompositionFilter()
                selectedGroup = null
                selectedDetail = null
                expanded = false
                visibleCount = REPORT_PAGE_SIZE
            },
            onOpenGroup = { key ->
                selectedGroup = key
                // O grupo aberto (inclusive fora do Top 5) continua visível ao voltar.
                expanded = true
                val idx = report.groups.indexOfFirst { it.key == key }
                if (idx >= 0) {
                    val needed = ((idx + 1 + REPORT_PAGE_SIZE - 1) / REPORT_PAGE_SIZE) * REPORT_PAGE_SIZE
                    if (needed > visibleCount) visibleCount = needed
                }
            },
            onCloseGroup = { selectedGroup = null },
            onToggleDetail = { key ->
                selectedDetail = if (selectedDetail == key) null else key
            },
            onOpenExemplar = onOpenExemplar,
            onSelectScale = { scaleName = it.name },
            onExpandedChange = { hasMore ->
                expanded = hasMore
                visibleCount = if (hasMore) reportNextVisibleCount(visibleCount) else REPORT_PAGE_SIZE
            },
            onFilterSheetOpenChange = { sheetOpen = it },
        )
    }

    @Composable
    private fun CompositionHost(
        exemplars: List<ReportExemplar> = sampleExemplars(),
    ) {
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
                StatefulComposition(
                    onOpenExemplar = { openedExemplar = it },
                    exemplars = exemplars,
                )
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
