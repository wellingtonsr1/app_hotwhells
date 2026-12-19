package br.com.diecastcollector.feature.reports

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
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
import br.com.diecastcollector.R
import br.com.diecastcollector.domain.model.CompletionSource
import br.com.diecastcollector.domain.model.CompositionOptionsBuilder
import br.com.diecastcollector.domain.model.IsoDate
import br.com.diecastcollector.domain.model.ReportExemplar
import br.com.diecastcollector.domain.model.ReportLocation
import br.com.diecastcollector.domain.model.ReportPopulation
import br.com.diecastcollector.domain.model.ValuationExclusion
import br.com.diecastcollector.domain.model.ValuationFilter
import br.com.diecastcollector.domain.model.ValuationReportCalculator
import br.com.diecastcollector.domain.model.ValuationSortOrder
import br.com.diecastcollector.domain.repository.ReportRepository
import br.com.diecastcollector.testing.WindowSizeFrame
import br.com.diecastcollector.ui.theme.DiecastTheme
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Spec 030 — tela «Modelos mais valorizados»: topo, sheet, resumo, cartões, Top 5 e exportação. */
@RunWith(AndroidJUnit4::class)
public class ValuationReportUiTest {

    @get:Rule
    public val composeRule = createComposeRule()

    @Test
    public fun topoSubtituloFunilSemBadgeEAjuda() {
        composeRule.setContent {
            DiecastTheme { StatefulValuations() }
        }

        composeRule.onNodeWithText("Modelos mais valorizados").assertIsDisplayed()
        composeRule.onNodeWithText("Valorização da coleção").assertIsDisplayed()
        composeRule.onNodeWithTag(ValuationTags.FILTERS_BUTTON)
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)
        composeRule.onNodeWithContentDescription("Filtros").assertExists()
        composeRule.onNodeWithTag(ValuationTags.FILTERS_BADGE).assertDoesNotExist()
    }

    @Test
    public fun indicadoresGradeAdaptativaPorFonteEJanela() {
        val width = mutableStateOf(360.dp)
        val fontScale = mutableStateOf(1f)
        composeRule.setContent {
            DiecastTheme {
                WindowSizeFrame(width = width.value, height = 900.dp, fontScale = fontScale.value) {
                    StatefulValuations()
                }
            }
        }
        composeRule.waitForIdle()

        listOf("complete", "appreciated", "depreciated", "stable", "insufficient", "inconsistent")
            .forEach { key ->
                composeRule.onNodeWithTag(ValuationTags.metric(key)).assertExists()
            }
        composeRule.onNodeWithText("Com base completa").assertExists()
        composeRule.onNodeWithText("Sem dados suficientes").assertExists()

        // Fonte normal: até 3 colunas (primeiros três cartões na mesma linha).
        assertSameTop("complete", "appreciated")
        assertSameTop("complete", "depreciated")

        // Compacto com fonte ≥ 1,3: 1 coluna.
        fontScale.value = 1.3f
        composeRule.waitForIdle()
        assertBelow("appreciated", "complete")
        assertBelow("depreciated", "appreciated")

        // Médio/expandido com fonte ≥ 1,3: 2 colunas.
        width.value = 1000.dp
        composeRule.waitForIdle()
        assertSameTop("complete", "appreciated")
        assertBelow("depreciated", "complete")
    }

    @Test
    public fun ordenarPorChipsTrocaSelecaoEReordenacao() {
        composeRule.setContent {
            DiecastTheme { StatefulValuations() }
        }

        scrollToTag(ValuationTags.order(ValuationSortOrder.PERCENT))
        composeRule.onNodeWithTag(ValuationTags.order(ValuationSortOrder.PERCENT))
            .assertIsSelected()
            .assertHeightIsAtLeast(48.dp)
        scrollToTag(ValuationTags.item("e8"))
        composeRule.onNodeWithText("Modelo e8").assertExists()

        scrollToTag(ValuationTags.order(ValuationSortOrder.ABSOLUTE))
        composeRule.onNodeWithTag(ValuationTags.order(ValuationSortOrder.ABSOLUTE))
            .performClick()
            .assertIsSelected()
        composeRule.onNodeWithTag(ValuationTags.order(ValuationSortOrder.PERCENT))
            .assertIsNotSelected()
        scrollToTag(ValuationTags.item("e1"))
        composeRule.onNodeWithText("Modelo e1").assertExists()
    }

    @Test
    public fun cartaoExpandeCamposEFichaAbrePeloCorpoNaoPeloChevron() {
        var opened: String? = null
        composeRule.setContent {
            DiecastTheme { StatefulValuations(onOpenExemplar = { opened = it }) }
        }

        scrollToTag(ValuationTags.item("e8"))
        composeRule.onNodeWithText("1º").assertExists()
        composeRule.onNodeWithText("Modelo e8").assertExists()
        assertTextExists("Hot Wheels · Mainline")
        assertTextExists("Escala: 1:64")
        assertTextExists("Valor de aquisição: R$ 100,00")
        assertTextExists("Valor atual estimado: R$ 150,00")
        assertTextExists("Variação absoluta: +R$ 50,00")
        assertTextExists("Variação percentual: +50,0% · valorização")
        composeRule.onAllNodesWithContentDescription("Sem foto do carrinho")
            .onFirst()
            .assertExists()
        composeRule.onNodeWithContentDescription(
            "Variação percentual +50,0% da maior valorização do ranking",
        ).assertExists()
        composeRule.onNodeWithText("Código: HW-8").assertDoesNotExist()
        composeRule.onNodeWithText("Base: valor atual estimado − custo de aquisição")
            .assertDoesNotExist()

        composeRule.onNodeWithTag(ValuationTags.expand("e8"))
            .assertHeightIsAtLeast(48.dp)
            .performClick()
        assertThat(opened).isNull()
        composeRule.onNodeWithText("Variante: Vermelho · 2024").assertExists()
        composeRule.onNodeWithText("Código: HW-8").assertExists()
        composeRule.onNodeWithText("Período: 10/01/2026 → 15/01/2026").assertExists()
        composeRule.onNodeWithText("Fonte: Fonte").assertExists()
        composeRule.onNodeWithText("Base: valor atual estimado − custo de aquisição").assertExists()

        composeRule.onNodeWithText("Modelo e8").performClick()
        assertThat(opened).isEqualTo("e8")

        composeRule.onNodeWithTag(ValuationTags.expand("e8")).performClick()
        composeRule.onNodeWithText("Código: HW-8").assertDoesNotExist()
    }

    @Test
    public fun desvalorizacaoCustoZeroSaidaEExclusoesSemClique() {
        composeRule.setContent {
            DiecastTheme { StatefulValuations() }
        }

        scrollToTag(ValuationTags.SEE_ALL)
        composeRule.onNodeWithTag(ValuationTags.SEE_ALL).assertTextContains("Ver todos (9)")
        composeRule.onNodeWithTag(ValuationTags.SEE_ALL).performClick()

        scrollToTag(ValuationTags.item("e2"))
        assertTextExists("Variação percentual: -20,0% · desvalorização")
        scrollToTag(ValuationTags.item("e4"))
        assertTextExists("Variação percentual: não calculável (aquisição igual a zero)")
        composeRule.onAllNodesWithContentDescription("Sem valorização positiva")
            .onFirst()
            .assertExists()
        scrollToTag(ValuationTags.item("e11"))
        assertTextExists("Saída")

        scrollToTag(ValuationTags.EXCLUSIONS_TOGGLE)
        composeRule.onNodeWithTag(ValuationTags.EXCLUSIONS_TOGGLE)
            .assertIsDisplayed()
            .assertTextContains("Fora do ranking (3)")
        composeRule.onNodeWithTag(ValuationTags.exclusion("e5")).assertDoesNotExist()
        composeRule.onNodeWithTag(ValuationTags.EXCLUSIONS_TOGGLE).performClick()
        scrollToTag(ValuationTags.exclusion("e5"))
        composeRule.onNodeWithTag(ValuationTags.exclusion("e5")).assertIsDisplayed()
        assertTextExists("Sem valor de aquisição (1)")
        scrollToTag(ValuationTags.exclusion("e6"))
        assertTextExists("Sem avaliação (1)")
        scrollToTag(ValuationTags.exclusion("e7"))
        assertTextExists("Datas inconsistentes (1)")
        assertTextExists(
            "Datas inconsistentes: aquisição 01/03/2026 · avaliação 01/02/2026",
        )
    }

    @Test
    public fun exclusoesSaoCompactasLimitadasEMostramAcaoDeAbrirExemplar() {
        var opened: String? = null
        val exemplars = buildList {
            for (index in 0 until 12) {
                val code = index.toString().padStart(2, '0')
                add(exemplar("x$code", "HW-X$code", price = 10000, valuation = null))
            }
        }
        composeRule.setContent {
            DiecastTheme {
                StatefulValuations(
                    exemplars = exemplars,
                    onOpenExemplar = { opened = it },
                )
            }
        }

        scrollToTag(ValuationTags.EXCLUSIONS_TOGGLE)
        composeRule.onNodeWithTag(ValuationTags.EXCLUSIONS_TOGGLE)
            .assertTextContains("Fora do ranking (12)")
            .performClick()
        scrollToTag(ValuationTags.exclusion("x00"))
        assertTextExists("Sem avaliação (12)")
        composeRule.onNodeWithTag(ValuationTags.exclusionGroupToggle(ValuationExclusion.SEM_AVALIACAO))
            .assertExists()
            .assertTextContains("Ver todos (12)")
        composeRule.onNodeWithTag(ValuationTags.exclusion("x10")).assertDoesNotExist()
        composeRule.onNodeWithTag(ValuationTags.exclusion("x00"))
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)
            .performClick()
        assertThat(opened).isEqualTo("x00")

        scrollToTag(ValuationTags.exclusionGroupToggle(ValuationExclusion.SEM_AVALIACAO))
        composeRule.onNodeWithTag(ValuationTags.exclusionGroupToggle(ValuationExclusion.SEM_AVALIACAO))
            .assertTextContains("Ver todos (12)")
            .performClick()
        scrollToTag(ValuationTags.exclusion("x11"))
        composeRule.onNodeWithTag(ValuationTags.exclusion("x11")).assertIsDisplayed()
    }

    @Test
    public fun top5VerTodosRecolherERecolherAoMudarOrdemEFiltro() {
        composeRule.setContent {
            DiecastTheme { StatefulValuations() }
        }

        scrollToTag(ValuationTags.item("e11"))
        composeRule.onNodeWithTag(ValuationTags.item("e11")).assertIsDisplayed()
        composeRule.onNodeWithTag(ValuationTags.item("e2")).assertDoesNotExist()

        scrollToTag(ValuationTags.SEE_ALL)
        composeRule.onNodeWithTag(ValuationTags.SEE_ALL)
            .assertHeightIsAtLeast(48.dp)
            .performClick()
        scrollToTag(ValuationTags.item("e2"))
        composeRule.onNodeWithTag(ValuationTags.item("e2")).assertIsDisplayed()
        composeRule.onNodeWithText("8º").assertExists()
        scrollToTag(ValuationTags.SEE_ALL)
        composeRule.onNodeWithTag(ValuationTags.SEE_ALL).assertTextContains("Recolher")

        // Expandir o cartão e mudar a ordem recolhe Top 5 e cartões.
        scrollToTag(ValuationTags.item("e8"))
        composeRule.onNodeWithTag(ValuationTags.expand("e8")).performClick()
        composeRule.onNodeWithText("Código: HW-8").assertExists()
        scrollToTag(ValuationTags.order(ValuationSortOrder.ABSOLUTE))
        composeRule.onNodeWithTag(ValuationTags.order(ValuationSortOrder.ABSOLUTE)).performClick()
        composeRule.onNodeWithText("Código: HW-8").assertDoesNotExist()
        scrollToTag(ValuationTags.SEE_ALL)
        composeRule.onNodeWithTag(ValuationTags.SEE_ALL).assertTextContains("Ver todos (9)")
        composeRule.onNodeWithTag(ValuationTags.item("e3")).assertDoesNotExist()
    }

    @Test
    public fun filtrosNoSheetComBadgeLimparConcluirEPreservacao() {
        composeRule.setContent {
            DiecastTheme { StatefulValuations() }
        }

        composeRule.onNodeWithTag(ValuationTags.FILTERS_BADGE).assertDoesNotExist()
        openFilters()
        composeRule.onNodeWithTag(ValuationTags.FILTER_SHEET).assertIsDisplayed()
        composeRule.onNodeWithTag(ValuationTags.FILTERS_DONE)
            .performScrollTo()
            .assertHeightIsAtLeast(48.dp)

        listOf(
            "manufacturer", "series", "scale", "variant", "location", "condition", "period", "value",
        ).forEach { dim ->
            sheetScrollToTag(ValuationTags.filterHeader(dim))
            composeRule.onNodeWithTag(ValuationTags.filterHeader(dim)).assertIsDisplayed()
        }

        // Seleção única aplica imediatamente; tocar de novo desmarca.
        sheetScrollToTag(ValuationTags.filterHeader("manufacturer"))
        composeRule.onNodeWithTag(ValuationTags.filterHeader("manufacturer")).performClick()
        sheetScrollToTag(ValuationTags.filterOption("manufacturer", "mf1"))
        composeRule.onNodeWithTag(ValuationTags.filterOption("manufacturer", "mf1"))
            .performClick()
            .assertIsSelected()
        composeRule.onNodeWithText("Filtros ativos: 1").assertExists()

        sheetScrollToTag(ValuationTags.filterHeader("condition"))
        composeRule.onNodeWithTag(ValuationTags.filterHeader("condition")).performClick()
        sheetScrollToTag(ValuationTags.filterOption("condition", "SEALED"))
        composeRule.onNodeWithTag(ValuationTags.filterOption("condition", "SEALED"))
            .performClick()
            .assertIsSelected()
        composeRule.onNodeWithTag(ValuationTags.filterOption("condition", "SEALED"))
            .performClick()
            .assertIsNotSelected()
        composeRule.onNodeWithTag(ValuationTags.filterOption("condition", "SEALED"))
            .performClick()
            .assertIsSelected()
        composeRule.onNodeWithText("Filtros ativos: 2").assertExists()

        sheetScrollToTag(ValuationTags.filterHeader("condition"))
        composeRule.onNodeWithTag(ValuationTags.filterHeader("condition")).performClick()
        composeRule.onNodeWithTag(ValuationTags.filterOption("condition", "SEALED"))
            .assertDoesNotExist()

        closeFilters()
        composeRule.onNodeWithTag(ValuationTags.FILTER_SHEET).assertDoesNotExist()
        composeRule.onNodeWithTag(ValuationTags.FILTERS_BADGE)
            .assertIsDisplayed()
            .assertTextContains("2")

        // Reabrir preserva seleção; limpar zera tudo e remove o badge.
        openFilters()
        sheetScrollToTag(ValuationTags.filterHeader("manufacturer"))
        composeRule.onNodeWithTag(ValuationTags.filterHeader("manufacturer"))
            .assertTextContains("1 selecionado", substring = true)
        composeRule.onNodeWithText("Limpar filtros").performScrollTo().assertIsEnabled().performClick()
        composeRule.onNodeWithText("Limpar filtros").assertIsNotEnabled()
        closeFilters()
        composeRule.onNodeWithTag(ValuationTags.FILTERS_BADGE).assertDoesNotExist()
    }

    @Test
    public fun erroDePeriodoFicaNoSheetEConcluirMantemUltimoFiltroValido() {
        composeRule.setContent {
            DiecastTheme { StatefulValuations() }
        }

        openFilters()
        sheetScrollToTag(ValuationTags.filterHeader("condition"))
        composeRule.onNodeWithTag(ValuationTags.filterHeader("condition")).performClick()
        sheetScrollToTag(ValuationTags.filterOption("condition", "SEALED"))
        composeRule.onNodeWithTag(ValuationTags.filterOption("condition", "SEALED")).performClick()

        sheetScrollToTag(ValuationTags.filterHeader("period"))
        composeRule.onNodeWithTag(ValuationTags.filterHeader("period")).performClick()
        sheetScrollToTag(ValuationTags.FROM_DATE)
        composeRule.onNodeWithTag(ValuationTags.FROM_DATE).performTextReplacement("32/13/2026")

        composeRule.onNodeWithTag(ValuationTags.FILTERS_DONE).performScrollTo().performClick()
        composeRule.onNodeWithTag(ValuationTags.FILTER_SHEET).assertDoesNotExist()
        composeRule.onNodeWithTag(ValuationTags.FILTERS_BADGE).assertIsDisplayed()

        openFilters()
        composeRule.onNodeWithText("Data inválida. Use dd/mm/aaaa.")
            .performScrollTo()
            .assertIsDisplayed()
        sheetScrollToTag(ValuationTags.FROM_DATE)
        composeRule.onNodeWithTag(ValuationTags.FROM_DATE).assertTextContains("32/13/2026")
        composeRule.onNodeWithText("Filtros ativos: 1").assertExists()
    }

    @Test
    public fun filtrosComMuitasOpcoesMostramMaisEMantemSelecao() {
        val exemplars = buildList {
            for (index in 0 until 25) {
                add(
                    exemplar(
                        "e$index",
                        "HW-$index",
                        price = 10000,
                        valuation = 10000L + index * 100L,
                        colorName = "Cor $index",
                    ),
                )
            }
        }
        composeRule.setContent {
            DiecastTheme { StatefulValuations(exemplars = exemplars) }
        }

        openFilters()
        sheetScrollToTag(ValuationTags.filterHeader("variant"))
        composeRule.onNodeWithTag(ValuationTags.filterHeader("variant")).performClick()
        composeRule.onNodeWithTag(ValuationTags.filterOption("variant", "v-e9"))
            .assertDoesNotExist()
        sheetScrollToTag(ValuationTags.filterShowMore("variant"))
        composeRule.onNodeWithTag(ValuationTags.filterShowMore("variant"))
            .assertHeightIsAtLeast(48.dp)
            .performClick()
        sheetScrollToTag(ValuationTags.filterOption("variant", "v-e9"))
        composeRule.onNodeWithTag(ValuationTags.filterOption("variant", "v-e9"))
            .performClick()
            .assertIsSelected()
        closeFilters()
        composeRule.onNodeWithTag(ValuationTags.FILTERS_BADGE).assertIsDisplayed()
        openFilters()
        composeRule.onNodeWithTag(ValuationTags.filterHeader("variant"))
            .assertTextContains("Cor 9", substring = true)
    }

    @Test
    public fun barraExportacaoFixaEFormatosPreservamEstado() {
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

        composeRule.onNodeWithTag(ValuationTags.EXPORT_BAR).assertIsDisplayed()
        composeRule.onNodeWithTag(ValuationTags.EXPORT)
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)
        scrollToTag(ValuationTags.EXCLUSIONS_TOGGLE)
        composeRule.onNodeWithTag(ValuationTags.EXCLUSIONS_TOGGLE).performClick()
        composeRule.onNodeWithTag(ValuationTags.exclusion("e7")).assertExists()
        composeRule.onNodeWithTag(ValuationTags.EXPORT_BAR).assertIsDisplayed()

        width.value = 1000.dp
        fontScale.value = 1f
        composeRule.waitForIdle()
        composeRule.onNodeWithTag(ValuationTags.EXPORT_BAR).assertIsDisplayed()
        composeRule.onNodeWithTag(ValuationTags.EXPORT).assertIsDisplayed()

        composeRule.onNodeWithTag(ValuationTags.EXPORT).performClick()
        composeRule.onNodeWithTag("report-export-sheet").assertIsDisplayed()
        composeRule.onNodeWithTag("report-export-format-PDF").assertIsSelected()
        composeRule.onNodeWithTag("report-export-format-CSV").assertIsDisplayed()
        composeRule.onNodeWithTag("report-export-format-XLSX").assertIsDisplayed()
        composeRule.onNodeWithTag("report-export-sheet-close").performClick()
        composeRule.onNodeWithTag("report-export-sheet").assertDoesNotExist()
    }

    @Test
    public fun estadosCarregandoErroVazioEFiltroVazio() {
        var state by mutableStateOf(ValuationUiState(loading = true))
        composeRule.setContent {
            DiecastTheme { ValuationContentHost(state) { state = it } }
        }

        composeRule.onNodeWithText("Carregando…").assertIsDisplayed()
        composeRule.onNodeWithTag(ValuationTags.EXPORT_BAR).assertDoesNotExist()

        state = ValuationUiState(loading = false, error = "Falha ao ler")
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Não foi possível carregar o relatório.").assertIsDisplayed()
        composeRule.onNodeWithText("Tentar novamente").assertIsDisplayed()
        composeRule.onNodeWithTag(ValuationTags.EXPORT_BAR).assertDoesNotExist()

        state = ValuationUiState(loading = false, baseIsEmpty = true)
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Sem dados para mostrar.").assertIsDisplayed()
        composeRule.onNodeWithTag(ValuationTags.EXPORT_BAR).assertDoesNotExist()

        val exemplars = sampleExemplars()
        val report = ValuationReportCalculator.build(exemplars)
        val options = CompositionOptionsBuilder.from(
            exemplars,
            listOf(ReportLocation("loc1", "Estante A", null)),
        )
        val activeFilter = ValuationFilter(manufacturerId = "inexistente")
        state = ValuationUiState(
            loading = false,
            baseIsEmpty = false,
            filter = activeFilter,
            options = options,
            report = ValuationReportCalculator.build(exemplars, filter = activeFilter),
            activeFilterCount = activeFilter.activeDimensionCount,
        )
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Nenhum resultado para os filtros.").assertIsDisplayed()
        composeRule.onNodeWithTag(ValuationTags.EXPORT_BAR).assertIsDisplayed()
        composeRule.onNodeWithTag(ValuationTags.EXPORT).assertIsNotEnabled()
        // Confirma que o relatório base tinha itens (evita falso positivo do estado).
        assertThat(report.items).isNotEmpty()
    }

    @Test
    public fun todosForaDoRankingMostraAvisoSemMensagemDeColecaoVazia() {
        val exemplars = listOf(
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
        composeRule.setContent {
            DiecastTheme { StatefulValuations(exemplars = exemplars) }
        }

        composeRule.onNodeWithText(
            "Não há valor de aquisição e avaliação atual suficientes para calcular valorização. " +
                "Veja os exemplares fora do ranking.",
        ).assertExists()
        composeRule.onNodeWithText("Fora do ranking (3)").assertExists()
        composeRule.onNodeWithText("Sem dados para mostrar.").assertDoesNotExist()
        composeRule.onAllNodesWithText("R$ 0,00").assertCountEquals(0)
        composeRule.onNodeWithTag(ValuationTags.EXCLUSIONS_TOGGLE).performClick()
        composeRule.onNodeWithTag(ValuationTags.exclusion("e5")).assertExists()
    }

    @Test
    public fun viewModelPersisteFiltrosNasChavesAtuaisENaoPersisteApresentacao() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val saved = SavedStateHandle()
        val viewModel = ValuationViewModel(
            reportRepository = FakeReportRepository(sampleExemplars()),
            savedStateHandle = saved,
            context = context,
        )
        composeRule.setContent {
            DiecastTheme {
                val state by viewModel.state.collectAsState()
                ValuationContent(
                    state = state,
                    onBack = {},
                    onSelectOrder = viewModel::selectOrder,
                    onFilterChange = viewModel::applyFilter,
                    onClearFilters = viewModel::clearFilters,
                    onFromDateChange = viewModel::updateFromDate,
                    onToDateChange = viewModel::updateToDate,
                    onMinValueChange = viewModel::updateMinValue,
                    onMaxValueChange = viewModel::updateMaxValue,
                    onOpenExemplar = {},
                    onRetry = viewModel::retry,
                    onFilterSheetOpenChange = viewModel::setFilterSheetOpen,
                    onExpandedChange = viewModel::setExpanded,
                    onToggleItemExpanded = viewModel::toggleItemExpanded,
                )
            }
        }
        composeRule.waitForIdle()

        scrollToTag(ValuationTags.SEE_ALL)
        composeRule.onNodeWithTag(ValuationTags.SEE_ALL).assertTextContains("Ver todos (9)")
            .performClick()
        scrollToTag(ValuationTags.item("e2"))
        composeRule.onNodeWithTag(ValuationTags.item("e2")).assertIsDisplayed()

        openFilters()
        sheetScrollToTag(ValuationTags.filterHeader("condition"))
        composeRule.onNodeWithTag(ValuationTags.filterHeader("condition")).performClick()
        sheetScrollToTag(ValuationTags.filterOption("condition", "SEALED"))
        composeRule.onNodeWithTag(ValuationTags.filterOption("condition", "SEALED")).performClick()
        closeFilters()

        assertThat(saved.get<String>("report_valuations_condition")).isEqualTo("SEALED")
        assertThat(saved.keys().none { it.contains("sheet") || it.contains("expanded") }).isTrue()
        composeRule.onNodeWithTag(ValuationTags.FILTERS_BADGE).assertIsDisplayed()
        // Aplicar filtro recolheu o Top 5.
        scrollToTag(ValuationTags.SEE_ALL)
        composeRule.onNodeWithTag(ValuationTags.SEE_ALL).assertTextContains("Ver todos (9)")
        composeRule.onNodeWithTag(ValuationTags.item("e2")).assertDoesNotExist()

        composeRule.onNodeWithTag(ValuationTags.SEE_ALL).performClick()
        scrollToTag(ValuationTags.order(ValuationSortOrder.ABSOLUTE))
        composeRule.onNodeWithTag(ValuationTags.order(ValuationSortOrder.ABSOLUTE)).performClick()
        scrollToTag(ValuationTags.SEE_ALL)
        composeRule.onNodeWithTag(ValuationTags.SEE_ALL).assertTextContains("Ver todos (9)")
    }

    @Test
    public fun exportSpecPreservaResumoDozeEColunasEItensFiltrados() {
        val exemplars = buildList {
            for (index in 0 until 7) {
                add(exemplar("e$index", "HW-$index", price = 10000, valuation = 12000L + index * 100L))
            }
            add(exemplar("x1", "HW-X1", price = null, valuation = 5000))
            add(exemplar("x2", "HW-X2", price = 10000, valuation = null))
        }
        val filter = ValuationFilter(manufacturerId = "mf1")
        val report = ValuationReportCalculator.build(exemplars, filter = filter)
        val options = CompositionOptionsBuilder.from(exemplars, emptyList())
        val state = ValuationUiState(
            loading = false,
            filter = filter,
            activeFilterCount = filter.activeDimensionCount,
            options = options,
            report = report,
        )
        var captured: ReportExportSpec? = null
        composeRule.setContent {
            DiecastTheme {
                val spec = valuationExportSpec(state, "Fabricante: Hot Wheels")
                SideEffect { captured = spec }
            }
        }
        composeRule.waitForIdle()

        val spec = requireNotNull(captured)
        assertThat(spec.title).isEqualTo("Modelos mais valorizados")
        assertThat(spec.slug).isEqualTo("modelos-mais-valorizados")
        assertThat(spec.summaryLines).hasSize(8)
        assertThat(spec.summaryLines[0]).contains("Fabricante: Hot Wheels")
        assertThat(spec.summaryLines).contains("Sem dados suficientes: 2")
        val ranking = spec.tables.first { it.headers.size == 12 }
        assertThat(ranking.rows).hasSize(7)
        assertThat(ranking.rows.map { row -> row[0] }).contains("HW-0")
        val excluded = spec.tables.first { it.headers.size == 6 }
        assertThat(excluded.rows).hasSize(2)
    }

    private fun assertTextExists(text: String) {
        composeRule.onAllNodesWithText(text).onFirst().assertExists()
    }

    private fun assertSameTop(first: String, second: String) {
        val a = composeRule.onNodeWithTag(ValuationTags.metric(first))
            .fetchSemanticsNode().boundsInRoot.top
        val b = composeRule.onNodeWithTag(ValuationTags.metric(second))
            .fetchSemanticsNode().boundsInRoot.top
        assertThat(kotlin.math.abs(a - b)).isLessThan(2f)
    }

    private fun assertBelow(lower: String, upper: String) {
        val a = composeRule.onNodeWithTag(ValuationTags.metric(upper))
            .fetchSemanticsNode().boundsInRoot.top
        val b = composeRule.onNodeWithTag(ValuationTags.metric(lower))
            .fetchSemanticsNode().boundsInRoot.top
        assertThat(b).isGreaterThan(a + 10f)
    }

    private fun scrollToTag(tag: String) {
        composeRule.onNodeWithTag(ValuationTags.LIST).performScrollToNode(hasTestTag(tag))
    }

    private fun scrollToText(text: String) {
        composeRule.onNodeWithTag(ValuationTags.LIST).performScrollToNode(hasText(text))
    }

    private fun openFilters() {
        composeRule.onNodeWithTag(ValuationTags.FILTERS_BUTTON).performClick()
        composeRule.waitForIdle()
    }

    private fun closeFilters() {
        sheetScrollToTag(ValuationTags.FILTERS_DONE)
        composeRule.onNodeWithTag(ValuationTags.FILTERS_DONE).performClick()
        composeRule.waitForIdle()
    }

    private fun sheetScrollToTag(tag: String) {
        composeRule.onNodeWithTag(ValuationTags.FILTER_SHEET)
            .performScrollToNode(hasTestTag(tag))
    }

    @Composable
    private fun ValuationContentHost(
        state: ValuationUiState,
        onStateChange: (ValuationUiState) -> Unit,
    ) {
        ValuationContent(
            state = state,
            onBack = {},
            onSelectOrder = {},
            onFilterChange = {},
            onClearFilters = { onStateChange(state.copy(filter = ValuationFilter())) },
            onFromDateChange = {},
            onToDateChange = {},
            onMinValueChange = {},
            onMaxValueChange = {},
            onOpenExemplar = {},
        )
    }

    @Composable
    private fun StatefulValuations(
        exemplars: List<ReportExemplar> = sampleExemplars(),
        locations: List<ReportLocation> = listOf(ReportLocation("loc1", "Estante A", null)),
        onOpenExemplar: (String) -> Unit = {},
    ) {
        var order by remember { mutableStateOf(ValuationSortOrder.PERCENT) }
        var filter by remember { mutableStateOf(ValuationFilter()) }
        var fromText by remember { mutableStateOf("") }
        var toText by remember { mutableStateOf("") }
        var minText by remember { mutableStateOf("") }
        var maxText by remember { mutableStateOf("") }
        var errorRes by remember { mutableStateOf<Int?>(null) }
        var sheetOpen by remember { mutableStateOf(false) }
        var expanded by remember { mutableStateOf(false) }
        var expandedItems by remember { mutableStateOf(emptySet<String>()) }
        var exclusionsExpanded by remember { mutableStateOf(false) }
        var expandedExclusionGroups by remember {
            mutableStateOf(emptySet<ValuationExclusion>())
        }
        val report = remember(exemplars, order, filter) {
            ValuationReportCalculator.build(exemplars, order, filter, locations)
        }
        val options = remember(exemplars, locations) {
            CompositionOptionsBuilder.from(exemplars, locations)
        }
        val collapse: () -> Unit = {
            expanded = false
            expandedItems = emptySet()
            exclusionsExpanded = false
            expandedExclusionGroups = emptySet()
        }
        ValuationContent(
            state = ValuationUiState(
                loading = false,
                baseIsEmpty = false,
                order = order,
                filter = filter,
                options = options,
                report = report,
                fromDateText = fromText,
                toDateText = toText,
                minValueText = minText,
                maxValueText = maxText,
                filterErrorRes = errorRes,
                activeFilterCount = filter.activeDimensionCount,
                isFilterSheetOpen = sheetOpen,
                expanded = expanded,
                expandedItems = expandedItems,
                exclusionsExpanded = exclusionsExpanded,
                expandedExclusionGroups = expandedExclusionGroups,
            ),
            onBack = {},
            onSelectOrder = {
                order = it
                collapse()
            },
            onFilterChange = {
                filter = it
                errorRes = null
                collapse()
            },
            onClearFilters = {
                filter = ValuationFilter()
                fromText = ""
                toText = ""
                minText = ""
                maxText = ""
                errorRes = null
                collapse()
            },
            onFromDateChange = { raw ->
                fromText = raw
                val from = raw.takeIf { it.isNotBlank() }?.let { IsoDate.parsePtBrOrNull(it) }
                val to = toText.takeIf { it.isNotBlank() }?.let { IsoDate.parsePtBrOrNull(it) }
                errorRes = when {
                    raw.isNotBlank() && from == null -> R.string.report_filter_invalid_date
                    from != null && to != null && from.isAfter(to) ->
                        R.string.report_filter_inverted_period
                    else -> null
                }
                if (errorRes == null) {
                    filter = filter.copy(fromDate = from)
                    collapse()
                }
            },
            onToDateChange = { raw ->
                toText = raw
                val from = fromText.takeIf { it.isNotBlank() }?.let { IsoDate.parsePtBrOrNull(it) }
                val to = raw.takeIf { it.isNotBlank() }?.let { IsoDate.parsePtBrOrNull(it) }
                errorRes = when {
                    raw.isNotBlank() && to == null -> R.string.report_filter_invalid_date
                    from != null && to != null && from.isAfter(to) ->
                        R.string.report_filter_inverted_period
                    else -> null
                }
                if (errorRes == null) {
                    filter = filter.copy(toDate = to)
                    collapse()
                }
            },
            onMinValueChange = { minText = it },
            onMaxValueChange = { maxText = it },
            onOpenExemplar = onOpenExemplar,
            onFilterSheetOpenChange = { sheetOpen = it },
            onExpandedChange = { expanded = it },
            onToggleItemExpanded = { id ->
                expandedItems = if (id in expandedItems) {
                    expandedItems - id
                } else {
                    expandedItems + id
                }
            },
            onExclusionsExpandedChange = {
                exclusionsExpanded = it
                expandedExclusionGroups = emptySet()
            },
            onToggleExclusionGroup = { group ->
                expandedExclusionGroups = if (group in expandedExclusionGroups) {
                    expandedExclusionGroups - group
                } else {
                    expandedExclusionGroups + group
                }
            },
        )
    }

    private fun sampleExemplars(): List<ReportExemplar> = listOf(
        exemplar("e1", "HW-1", price = 100000, valuation = 110000),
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
        exemplar("e8", "HW-8", price = 10000, valuation = 15000),
        exemplar("e9", "HW-9", price = 10000, valuation = 12000),
        exemplar("e10", "HW-10", price = 10000, valuation = 9000),
        exemplar("e11", "HW-11", price = 10000, valuation = 11000, status = "SOLD"),
        exemplar("e12", "HW-12", price = 10000, valuation = 14000),
    )

    private fun exemplar(
        id: String,
        code: String,
        price: Long?,
        valuation: Long?,
        acquisitionDate: String = "2026-01-10",
        valuationDate: String = "2026-01-15",
        manufacturerId: String = "mf1",
        colorName: String = "Vermelho",
        status: String = "OWNED",
    ): ReportExemplar = ReportExemplar(
        exemplarId = id,
        internalCode = code,
        modelId = "cm-$id",
        modelName = "Modelo $id",
        manufacturerId = manufacturerId,
        manufacturerName = if (manufacturerId == "mf2") "Matchbox" else "Hot Wheels",
        seriesId = "s1",
        seriesName = "Mainline",
        scale = "1:64",
        variantId = "v-$id",
        colorName = colorName,
        releaseYear = 2024,
        condition = "SEALED",
        status = status,
        locationId = "loc1",
        acquisitionDate = if (price != null) acquisitionDate else null,
        acquisitionPriceCents = price,
        valuationValueCents = valuation,
        valuationDate = if (valuation != null) valuationDate else null,
        valuationSource = if (valuation != null) "Fonte" else null,
    )

    private class FakeReportRepository(
        private val exemplars: List<ReportExemplar>,
    ) : ReportRepository {
        override fun observePopulation(): Flow<ReportPopulation> =
            flowOf(ReportPopulation(exemplars = exemplars))

        override fun observeCompletionSource(): Flow<CompletionSource> =
            flowOf(CompletionSource())
    }
}
