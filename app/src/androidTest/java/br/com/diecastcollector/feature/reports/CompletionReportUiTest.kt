package br.com.diecastcollector.feature.reports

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
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.unit.dp
import androidx.lifecycle.SavedStateHandle
import androidx.test.ext.junit.runners.AndroidJUnit4
import br.com.diecastcollector.domain.model.CollectionItemStatus
import br.com.diecastcollector.domain.model.CollectionReportStatus
import br.com.diecastcollector.domain.model.CompletionCollectionSource
import br.com.diecastcollector.domain.model.CompletionReportCalculator
import br.com.diecastcollector.domain.model.CompletionSeries
import br.com.diecastcollector.domain.model.CompletionSortOrder
import br.com.diecastcollector.domain.model.CompletionSource
import br.com.diecastcollector.domain.model.ReportPopulation
import br.com.diecastcollector.domain.repository.ReportRepository
import br.com.diecastcollector.testing.WindowSizeFrame
import br.com.diecastcollector.testing.WindowSizeFrameTags
import br.com.diecastcollector.ui.theme.DiecastTheme
import br.com.diecastcollector.ui.theme.ThemeMode
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Spec 031 — tela «Coleção completa versus incompleta»: topo, sheet, resumo, cartões, séries e exportação. */
@RunWith(AndroidJUnit4::class)
public class CompletionReportUiTest {

    @get:Rule
    public val composeRule = createComposeRule()

    @Test
    public fun topoFunilSemBadgeEAjuda() {
        composeRule.setContent {
            DiecastTheme { StatefulCompletions() }
        }

        composeRule.onNodeWithText("Completude").assertIsDisplayed()
        composeRule.onNodeWithText("Completa versus incompleta").assertDoesNotExist()
        composeRule.onNodeWithTag(CompletionTags.FILTERS_BUTTON)
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)
        composeRule.onNodeWithContentDescription("Filtros").assertExists()
        composeRule.onNodeWithTag(CompletionTags.FILTERS_BADGE).assertDoesNotExist()
    }

    @Test
    public fun topoCompactoComFonte200MantemTitulo() {
        composeRule.setContent {
            DiecastTheme {
                WindowSizeFrame(width = 360.dp, height = 800.dp, fontScale = 2f) {
                    StatefulCompletions()
                }
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Completude").assertExists()
        composeRule.onNodeWithText("Completa versus incompleta").assertDoesNotExist()
        composeRule.onNodeWithTag(CompletionTags.FILTERS_BUTTON).assertExists()
    }

    @Test
    public fun resumoIndicadoresCompletudeGeralEGradeAdaptativa() {
        val width = mutableStateOf(360.dp)
        val fontScale = mutableStateOf(1f)
        composeRule.setContent {
            DiecastTheme {
                WindowSizeFrame(width = width.value, height = 1400.dp, fontScale = fontScale.value) {
                    StatefulCompletions()
                }
            }
        }
        composeRule.waitForIdle()

        listOf("total", "complete", "incomplete", "undefined", "insufficient", "expected", "acquired")
            .forEach { key ->
                composeRule.onNodeWithTag(CompletionTags.metric(key)).assertExists()
            }
        composeRule.onNodeWithText("Coleções analisadas").assertExists()
        composeRule.onNodeWithText("Exemplares esperados").assertExists()
        composeRule.onNodeWithText("Exemplares adquiridos").assertExists()
        assertMetricValue("total", "5")
        assertMetricValue("complete", "1")
        assertMetricValue("incomplete", "2")
        assertMetricValue("undefined", "1")
        assertMetricValue("insufficient", "1")
        assertMetricValue("expected", "7")
        assertMetricValue("acquired", "4")

        scrollToTag(CompletionTags.OVERALL)
        composeRule.onNodeWithTag(CompletionTags.OVERALL_PERCENT)
            .assertIsDisplayed()
            .assertTextContains("50%")
        assertTextExists(
            "Base: exemplares adquiridos de exemplares esperados · coleções completas e incompletas",
        )
        composeRule.onNodeWithContentDescription(
            "Completude geral: 50% de exemplares adquiridos de exemplares esperados",
        ).assertExists()

        // Fonte normal: até 3 colunas.
        assertSameTop(CompletionTags.metric("total"), CompletionTags.metric("complete"))
        assertSameTop(CompletionTags.metric("total"), CompletionTags.metric("incomplete"))

        // Compacto com fonte ≥ 1,3: 1 coluna.
        fontScale.value = 1.3f
        composeRule.waitForIdle()
        assertBelow(CompletionTags.metric("complete"), CompletionTags.metric("total"))
        assertBelow(CompletionTags.metric("incomplete"), CompletionTags.metric("complete"))

        // Médio/expandido com fonte ≥ 1,3: 2 colunas.
        width.value = 1000.dp
        composeRule.waitForIdle()
        assertSameTop(CompletionTags.metric("total"), CompletionTags.metric("complete"))
        assertBelow(CompletionTags.metric("incomplete"), CompletionTags.metric("total"))
    }

    @Test
    public fun completudeGeralSemBaseMostraTracoSemBarra() {
        val source = CompletionSource(
            collections = listOf(
                CompletionCollectionSource(
                    id = "c3",
                    name = "Beta",
                    items = listOf(item("i4", "c3", "v4", expected = 0, owned = 0)),
                ),
            ),
        )
        composeRule.setContent {
            DiecastTheme { StatefulCompletions(source = source) }
        }

        scrollToTag(CompletionTags.OVERALL)
        composeRule.onNodeWithTag(CompletionTags.OVERALL_PERCENT).assertTextContains("—")
        composeRule.onAllNodes(hasContentDescription("Completude geral:", substring = true))
            .assertCountEquals(0)
        scrollToTag(CompletionTags.collection("c3"))
        composeRule.onAllNodes(hasContentDescription("Beta, Sem definição", substring = true))
            .assertCountEquals(0)
        assertTextExists("Sem definição")
        assertTextExists("—")
    }

    @Test
    public fun ordenarPorChipsTrocaSelecaoEOrdenacao() {
        val source = CompletionSource(
            collections = listOf(
                CompletionCollectionSource(
                    id = "k1",
                    name = "Alfa",
                    items = listOf(item("a1", "k1", "v1", expected = 1, owned = 0)),
                ),
                CompletionCollectionSource(
                    id = "k2",
                    name = "Zeta",
                    items = listOf(item("a2", "k2", "v2", expected = 1, owned = 1)),
                ),
            ),
        )
        composeRule.setContent {
            DiecastTheme {
                WindowSizeFrame(width = 360.dp, height = 1600.dp) {
                    StatefulCompletions(source = source)
                }
            }
        }
        composeRule.waitForIdle()

        scrollToTag(CompletionTags.order(CompletionSortOrder.ALPHABETICAL))
        composeRule.onNodeWithTag(CompletionTags.order(CompletionSortOrder.ALPHABETICAL))
            .assertIsSelected()
            .assertHeightIsAtLeast(48.dp)
        assertBelow(CompletionTags.collection("k2"), CompletionTags.collection("k1"))

        scrollToTag(CompletionTags.order(CompletionSortOrder.PERCENT))
        composeRule.onNodeWithTag(CompletionTags.order(CompletionSortOrder.PERCENT))
            .performClick()
            .assertIsSelected()
        composeRule.onNodeWithTag(CompletionTags.order(CompletionSortOrder.ALPHABETICAL))
            .assertIsNotSelected()
        assertBelow(CompletionTags.collection("k1"), CompletionTags.collection("k2"))
    }

    @Test
    public fun filtroNoSheetComBadgeLimparConcluirEPreservacao() {
        composeRule.setContent {
            DiecastTheme { StatefulCompletions() }
        }

        composeRule.onNodeWithTag(CompletionTags.FILTERS_BADGE).assertDoesNotExist()
        openFilters()
        composeRule.onNodeWithTag(CompletionTags.FILTER_SHEET).assertIsDisplayed()
        composeRule.onNodeWithTag(CompletionTags.FILTERS_DONE)
            .performScrollTo()
            .assertHeightIsAtLeast(48.dp)
        CollectionReportStatus.entries.forEach { status ->
            composeRule.onNodeWithTag(CompletionTags.filter(status)).assertExists()
        }
        composeRule.onNodeWithTag(CompletionTags.filter(null)).assertIsSelected()

        composeRule.onNodeWithTag(CompletionTags.filter(CollectionReportStatus.INCOMPLETA))
            .performClick()
            .assertIsSelected()

        composeRule.onNodeWithText("Limpar filtros").assertIsEnabled()
        closeFilters()
        composeRule.onNodeWithTag(CompletionTags.FILTER_SHEET).assertDoesNotExist()
        composeRule.onNodeWithTag(CompletionTags.FILTERS_BADGE)
            .assertIsDisplayed()
            .assertTextContains("1")

        scrollToTag(CompletionTags.collection("c2"))
        composeRule.onNodeWithTag(CompletionTags.collection("c2")).assertExists()
        scrollToTag(CompletionTags.collection("c5"))
        composeRule.onNodeWithTag(CompletionTags.collection("c5")).assertExists()
        composeRule.onNodeWithTag(CompletionTags.collection("c1")).assertDoesNotExist()

        // Reabrir preserva a seleção; «Limpar filtros» zera tudo e remove o badge.
        openFilters()
        composeRule.onNodeWithTag(CompletionTags.filter(CollectionReportStatus.INCOMPLETA))
            .assertIsSelected()
        composeRule.onNodeWithText("Limpar filtros").performScrollTo().performClick()
        composeRule.onNodeWithText("Limpar filtros").assertIsNotEnabled()
        closeFilters()
        composeRule.onNodeWithTag(CompletionTags.FILTERS_BADGE).assertDoesNotExist()
        scrollToTag(CompletionTags.collection("c1"))
        composeRule.onNodeWithTag(CompletionTags.collection("c1")).assertExists()
    }

    @Test
    public fun cartaoRecolhidoExpandeRecolheEListasPreservadas() {
        var opened: String? = null
        composeRule.setContent {
            DiecastTheme {
                WindowSizeFrame(width = 360.dp, height = 4000.dp) {
                    StatefulCompletions(onOpenCollection = { opened = it })
                }
            }
        }
        composeRule.waitForIdle()

        scrollToTag(CompletionTags.collection("c2"))
        composeRule.onNodeWithTag(CompletionTags.collection("c2")).assertExists()
        assertTextExists("Zeta")
        assertTextExists("Incompleta")
        assertTextExists("1 de 2 exemplares")
        assertTextExists("1 exemplares faltantes")
        composeRule.onNodeWithText("Modelo i3 — faltam 1 de 2").assertDoesNotExist()
        composeRule.onNodeWithTag(CompletionTags.expand("c2"))
            .assertHeightIsAtLeast(48.dp)
            .performClick()
        assertTextExists("Itens: 1 · Unidades esperadas: 2 · Adquiridas: 1 · Faltantes: 1")
        assertTextExists("Faltantes")
        assertTextExists("Modelo i3 — faltam 1 de 2")
        composeRule.onNodeWithTag(CompletionTags.expand("c2")).performClick()
        composeRule.onNodeWithText("Modelo i3 — faltam 1 de 2").assertDoesNotExist()

        // Cartão completo: lista «Adquiridos» com as linhas atuais.
        scrollToTag(CompletionTags.expand("c1"))
        composeRule.onNodeWithTag(CompletionTags.expand("c1")).performClick()
        assertTextExists("Adquiridos")
        assertTextExists("Modelo i1 — 1 de 1")
        assertTextExists("Modelo i2 — 1 de 1")

        // Tocar no cartão alterna a expansão; «Abrir coleção» navega sem recolher o cartão.
        scrollToTag(CompletionTags.collection("c2"))
        composeRule.onNodeWithTag(CompletionTags.collection("c2")).performClick()
        assertTextExists("Modelo i3 — faltam 1 de 2")
        scrollToTag(CompletionTags.openCollection("c2"))
        composeRule.onNodeWithTag(CompletionTags.openCollection("c2"))
            .assertHeightIsAtLeast(48.dp)
            .performClick()
        assertThat(opened).isEqualTo("c2")
        assertTextExists("Modelo i3 — faltam 1 de 2")
        assertTextExists("Modelo i1 — 1 de 1")
    }

    @Test
    public fun barraAcessivelESemPercentualNaoTemBarra() {
        composeRule.setContent {
            DiecastTheme {
                WindowSizeFrame(width = 360.dp, height = 4000.dp) {
                    StatefulCompletions()
                }
            }
        }
        composeRule.waitForIdle()

        scrollToTag(CompletionTags.collection("c1"))
        composeRule.onNodeWithContentDescription(
            "Alfa, Completa, 100% de completude, 2 de 2 exemplares",
        ).assertExists()
        scrollToTag(CompletionTags.collection("c2"))
        composeRule.onNodeWithContentDescription(
            "Zeta, Incompleta, 50% de completude, 1 de 2 exemplares",
        ).assertExists()
        scrollToTag(CompletionTags.collection("c5"))
        composeRule.onNodeWithContentDescription(
            "Delta, Incompleta, 0% de completude, 0 de 2 exemplares",
        ).assertExists()
        scrollToTag(CompletionTags.collection("c4"))
        composeRule.onNodeWithContentDescription(
            "Gama, Dados insuficientes, 100% de completude, 1 de 1 exemplares",
        ).assertExists()
        scrollToTag(CompletionTags.collection("c3"))
        assertTextExists("Sem definição")
        composeRule.onAllNodes(hasContentDescription("Beta, Sem definição", substring = true))
            .assertCountEquals(0)
    }

    @Test
    public fun seriesSemDefinicaoRecolhidasPorPadrao() {
        composeRule.setContent {
            DiecastTheme {
                WindowSizeFrame(width = 360.dp, height = 4000.dp) {
                    StatefulCompletions()
                }
            }
        }
        composeRule.waitForIdle()

        scrollToTag(CompletionTags.SERIES_TOGGLE)
        composeRule.onNodeWithTag(CompletionTags.SERIES_TOGGLE)
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)
        assertTextExists("Séries sem definição de itens esperados")
        composeRule.onNodeWithText("Matchbox · Premium").assertDoesNotExist()
        composeRule.onNodeWithText("Hot Wheels · Mainline").assertDoesNotExist()

        composeRule.onNodeWithTag(CompletionTags.SERIES_TOGGLE).performClick()
        composeRule.onNodeWithText("Matchbox · Premium").assertExists()
        composeRule.onNodeWithText("Hot Wheels · Mainline").assertExists()

        composeRule.onNodeWithTag(CompletionTags.SERIES_TOGGLE).performClick()
        composeRule.onNodeWithText("Matchbox · Premium").assertDoesNotExist()
    }

    @Test
    public fun barraExportacaoFixaEFormatosPreservamEstado() {
        val width = mutableStateOf(360.dp)
        val fontScale = mutableStateOf(2f)
        composeRule.setContent {
            DiecastTheme {
                WindowSizeFrame(width = width.value, height = 600.dp, fontScale = fontScale.value) {
                    StatefulCompletions()
                }
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag(CompletionTags.EXPORT_BAR).assertIsDisplayed()
        composeRule.onNodeWithTag(CompletionTags.EXPORT)
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)
        scrollToText(
            "Evolução histórica não disponível: o app não registra histórico de completude. " +
                "Lista de desejos não é item previsto de coleção.",
        )
        val noteBottom = composeRule.onNodeWithText(
            "Evolução histórica não disponível: o app não registra histórico de completude. " +
                "Lista de desejos não é item previsto de coleção.",
        ).fetchSemanticsNode().boundsInRoot.bottom
        val barTop = composeRule.onNodeWithTag(CompletionTags.EXPORT_BAR)
            .fetchSemanticsNode().boundsInRoot.top
        assertThat(noteBottom).isAtMost(barTop + 1f)
        composeRule.onNodeWithTag(CompletionTags.EXPORT_BAR).assertIsDisplayed()

        width.value = 1000.dp
        fontScale.value = 1f
        composeRule.waitForIdle()
        composeRule.onNodeWithTag(CompletionTags.EXPORT_BAR).assertIsDisplayed()
        composeRule.onNodeWithTag(CompletionTags.EXPORT).assertIsDisplayed()
        scrollToTag(CompletionTags.collection("c1"))
        val card = composeRule.onNodeWithTag(CompletionTags.collection("c1"))
            .fetchSemanticsNode().boundsInRoot
        val maxWidthPx = composeRule.density.run { 720.dp.toPx() }
        assertThat(card.width).isAtMost(maxWidthPx + 1f)
        val frame = composeRule.onNodeWithTag(WindowSizeFrameTags.FRAME)
            .fetchSemanticsNode().boundsInRoot
        assertThat(card.left + card.width / 2f)
            .isWithin(2f).of(frame.left + frame.width / 2f)

        composeRule.onNodeWithTag(CompletionTags.EXPORT).performClick()
        composeRule.onNodeWithTag("report-export-sheet").assertIsDisplayed()
        composeRule.onNodeWithTag("report-export-format-PDF").assertIsSelected()
        composeRule.onNodeWithTag("report-export-format-CSV").assertIsDisplayed()
        composeRule.onNodeWithTag("report-export-format-XLSX").assertIsDisplayed()
        composeRule.onNodeWithTag("report-export-sheet-close").performClick()
        composeRule.onNodeWithTag("report-export-sheet").assertDoesNotExist()
    }

    @Test
    public fun estadosCarregandoErroVazioEFiltroVazio() {
        var state by mutableStateOf(CompletionUiState(loading = true))
        composeRule.setContent {
            DiecastTheme { CompletionContentHost(state) { state = it } }
        }

        composeRule.onNodeWithText("Carregando…").assertIsDisplayed()
        composeRule.onNodeWithTag(CompletionTags.EXPORT_BAR).assertDoesNotExist()

        state = CompletionUiState(loading = false, error = "Falha ao ler")
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Não foi possível carregar o relatório.").assertIsDisplayed()
        composeRule.onNodeWithText("Tentar novamente").assertIsDisplayed()
        composeRule.onNodeWithTag(CompletionTags.EXPORT_BAR).assertDoesNotExist()

        state = CompletionUiState(loading = false, sourceIsEmpty = true)
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Sem dados para mostrar.").assertIsDisplayed()
        composeRule.onNodeWithTag(CompletionTags.EXPORT_BAR).assertDoesNotExist()

        val source = CompletionSource(
            collections = listOf(
                CompletionCollectionSource(
                    id = "k1",
                    name = "Alfa",
                    items = listOf(item("a1", "k1", "v1", expected = 1, owned = 0)),
                ),
            ),
        )
        val noMatch = CollectionReportStatus.COMPLETA
        state = CompletionUiState(
            loading = false,
            statusFilter = noMatch,
            activeFilterCount = 1,
            report = CompletionReportCalculator.build(source, statusFilter = noMatch),
        )
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Nenhum resultado para os filtros.").assertIsDisplayed()
        composeRule.onNodeWithTag(CompletionTags.EXPORT_BAR).assertIsDisplayed()
        composeRule.onNodeWithTag(CompletionTags.EXPORT).assertIsNotEnabled()

        state = CompletionUiState(
            loading = false,
            report = CompletionReportCalculator.build(source, statusFilter = noMatch),
        )
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Nenhuma coleção ativa cadastrada.").assertIsDisplayed()
        composeRule.onNodeWithTag(CompletionTags.EXPORT).assertIsNotEnabled()
    }

    @Test
    public fun viewModelPersisteFiltroEOrdemNasChavesAtuaisENaoPersisteApresentacao() {
        val saved = SavedStateHandle()
        val viewModel = CompletionViewModel(
            reportRepository = FakeReportRepository(sampleSource()),
            savedStateHandle = saved,
        )
        composeRule.setContent {
            DiecastTheme {
                val state by viewModel.state.collectAsState()
                CompletionContent(
                    state = state,
                    onBack = {},
                    onSelectStatus = viewModel::selectStatusFilter,
                    onClearFilters = viewModel::clearFilters,
                    onSelectOrder = viewModel::selectOrder,
                    onOpenCollection = {},
                    onFilterSheetOpenChange = viewModel::setFilterSheetOpen,
                    onToggleCollectionExpanded = viewModel::toggleCollectionExpanded,
                    onSeriesExpandedChange = viewModel::setSeriesExpanded,
                )
            }
        }
        composeRule.waitForIdle()

        openFilters()
        composeRule.onNodeWithTag(CompletionTags.filter(CollectionReportStatus.INCOMPLETA))
            .performClick()
        closeFilters()
        assertThat(saved.get<String>("report_completion_status")).isEqualTo("INCOMPLETA")

        scrollToTag(CompletionTags.order(CompletionSortOrder.PERCENT))
        composeRule.onNodeWithTag(CompletionTags.order(CompletionSortOrder.PERCENT)).performClick()
        assertThat(saved.get<String>("report_completion_order")).isEqualTo("PERCENT")

        scrollToTag(CompletionTags.expand("c2"))
        composeRule.onNodeWithTag(CompletionTags.expand("c2")).performClick()
        scrollToTag(CompletionTags.SERIES_TOGGLE)
        composeRule.onNodeWithTag(CompletionTags.SERIES_TOGGLE).performClick()
        assertThat(saved.keys())
            .containsExactly("report_completion_status", "report_completion_order")
    }

    @Test
    public fun exportSpecPreservaResumoColunasEItensFiltrados() {
        val filter = CollectionReportStatus.INCOMPLETA
        val report = CompletionReportCalculator.build(
            source = sampleSource(),
            statusFilter = filter,
            order = CompletionSortOrder.ALPHABETICAL,
        )
        val state = CompletionUiState(
            loading = false,
            statusFilter = filter,
            activeFilterCount = 1,
            report = report,
        )
        var captured: ReportExportSpec? = null
        composeRule.setContent {
            DiecastTheme {
                val spec = completionExportSpec(state, "Incompleta")
                SideEffect { captured = spec }
            }
        }
        composeRule.waitForIdle()

        val spec = requireNotNull(captured)
        assertThat(spec.title).isEqualTo("Coleção completa versus incompleta")
        assertThat(spec.slug).isEqualTo("colecao-completude")
        assertThat(spec.summaryLines).hasSize(3)
        assertThat(spec.summaryLines[0]).contains("Filtros: Incompleta")
        assertThat(spec.summaryLines[1])
            .isEqualTo("Completas: 1 · Incompletas: 2 · Sem definição: 1 · Dados insuficientes: 1")
        assertThat(spec.summaryLines[2]).contains("Evolução histórica não disponível")
        val collections = spec.tables.first { it.headers.size == 7 }
        assertThat(collections.rows).hasSize(2)
        assertThat(collections.rows[0]).containsExactly(
            "Delta",
            "1",
            "2",
            "0",
            "2",
            "0",
            "Incompleta",
        )
        assertThat(collections.rows[1][0]).isEqualTo("Zeta")
        val series = spec.tables.first { it.headers.size == 2 }
        assertThat(series.rows).hasSize(2)
        assertThat(series.rows.map { it[1] }).containsExactly("Mainline", "Premium")
    }

    @Test
    public fun temaEscuroMantemTelaEIndicadores() {
        composeRule.setContent {
            DiecastTheme(mode = ThemeMode.DARK) { StatefulCompletions() }
        }
        composeRule.onNodeWithText("Completude").assertIsDisplayed()
        composeRule.onNodeWithTag(CompletionTags.metric("total")).assertExists()
        composeRule.onNodeWithTag(CompletionTags.FILTERS_BUTTON).assertIsDisplayed()
    }

    private fun assertTextExists(text: String) {
        composeRule.onAllNodesWithText(text).onFirst().assertExists()
    }

    private fun assertMetricValue(key: String, value: String) {
        composeRule.onNode(
            hasTestTag(CompletionTags.metric(key)) and hasAnyDescendantText(value),
        ).assertExists()
    }

    private fun hasAnyDescendantText(text: String): androidx.compose.ui.test.SemanticsMatcher =
        androidx.compose.ui.test.hasAnyDescendant(hasText(text))

    private fun assertSameTop(first: String, second: String) {
        val a = composeRule.onNodeWithTag(first).fetchSemanticsNode().boundsInRoot.top
        val b = composeRule.onNodeWithTag(second).fetchSemanticsNode().boundsInRoot.top
        assertThat(kotlin.math.abs(a - b)).isLessThan(2f)
    }

    private fun assertBelow(lower: String, upper: String) {
        val a = composeRule.onNodeWithTag(upper).fetchSemanticsNode().boundsInRoot.top
        val b = composeRule.onNodeWithTag(lower).fetchSemanticsNode().boundsInRoot.top
        assertThat(b).isGreaterThan(a + 10f)
    }

    private fun scrollToTag(tag: String) {
        composeRule.onNodeWithTag(CompletionTags.LIST).performScrollToNode(hasTestTag(tag))
    }

    private fun scrollToText(text: String) {
        composeRule.onNodeWithTag(CompletionTags.LIST).performScrollToNode(hasText(text))
    }

    private fun openFilters() {
        composeRule.onNodeWithTag(CompletionTags.FILTERS_BUTTON).performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag(CompletionTags.FILTER_SHEET).assertIsDisplayed()
    }

    private fun closeFilters() {
        composeRule.onNodeWithTag(CompletionTags.FILTERS_DONE)
            .performScrollTo()
            .performClick()
        composeRule.waitForIdle()
    }

    @Composable
    private fun CompletionContentHost(
        state: CompletionUiState,
        onStateChange: (CompletionUiState) -> Unit,
    ) {
        CompletionContent(
            state = state,
            onBack = {},
            onSelectStatus = {},
            onClearFilters = { onStateChange(state.copy(statusFilter = null)) },
            onSelectOrder = {},
            onOpenCollection = {},
        )
    }

    @Composable
    private fun StatefulCompletions(
        source: CompletionSource = sampleSource(),
        onOpenCollection: (String) -> Unit = {},
    ) {
        var status by remember { mutableStateOf<CollectionReportStatus?>(null) }
        var order by remember { mutableStateOf(CompletionSortOrder.ALPHABETICAL) }
        var sheetOpen by remember { mutableStateOf(false) }
        var expanded by remember { mutableStateOf(emptySet<String>()) }
        var seriesExpanded by remember { mutableStateOf(false) }
        val report = remember(source, status, order) {
            CompletionReportCalculator.build(
                source = source,
                statusFilter = status,
                order = order,
            )
        }
        val unfiltered = remember(source, status, order, report) {
            if (status == null) {
                report
            } else {
                CompletionReportCalculator.build(
                    source = source,
                    statusFilter = null,
                    order = order,
                )
            }
        }
        CompletionContent(
            state = CompletionUiState(
                loading = false,
                sourceIsEmpty = source.collections.isEmpty() && source.series.isEmpty(),
                statusFilter = status,
                order = order,
                report = report,
                activeFilterCount = if (status != null) 1 else 0,
                isFilterSheetOpen = sheetOpen,
                expandedCollections = expanded,
                seriesExpanded = seriesExpanded,
                totalKnown = unfiltered.collections.sumOf { it.known },
                totalOwned = unfiltered.collections.sumOf { it.owned },
                overallPercent = completionOverallPercent(unfiltered.collections),
            ),
            onBack = {},
            onSelectStatus = {
                status = it
                expanded = emptySet()
            },
            onClearFilters = {
                status = null
                expanded = emptySet()
            },
            onSelectOrder = {
                order = it
                expanded = emptySet()
            },
            onOpenCollection = onOpenCollection,
            onFilterSheetOpenChange = { sheetOpen = it },
            onToggleCollectionExpanded = { id ->
                expanded = if (id in expanded) expanded - id else expanded + id
            },
            onSeriesExpandedChange = { seriesExpanded = it },
        )
    }

    private fun sampleSource(): CompletionSource = CompletionSource(
        collections = listOf(
            CompletionCollectionSource(
                id = "c1",
                name = "Alfa",
                items = listOf(
                    item("i1", "c1", "v1", expected = 1, owned = 1),
                    item("i2", "c1", "v2", expected = 1, owned = 1),
                ),
                seriesIds = setOf("s1"),
            ),
            CompletionCollectionSource(
                id = "c2",
                name = "Zeta",
                items = listOf(item("i3", "c2", "v3", expected = 2, owned = 1)),
            ),
            CompletionCollectionSource(
                id = "c3",
                name = "Beta",
                items = listOf(item("i4", "c3", "v4", expected = 0, owned = 0)),
            ),
            CompletionCollectionSource(
                id = "c4",
                name = "Gama",
                items = listOf(item("i6", "c4", "v6", expected = 1, owned = 1)),
                targetMissingItemIds = setOf("i6"),
            ),
            CompletionCollectionSource(
                id = "c5",
                name = "Delta",
                items = listOf(item("i5", "c5", "v5", expected = 2, owned = 0)),
            ),
        ),
        series = listOf(
            CompletionSeries("s1", "Mainline", "Hot Wheels"),
            CompletionSeries("s2", "Premium", "Matchbox"),
            CompletionSeries("s3", "Mainline", "Hot Wheels"),
        ),
    )

    private fun item(
        id: String,
        collectionId: String,
        variantId: String,
        expected: Int,
        owned: Int,
    ): CollectionItemStatus = CollectionItemStatus(
        itemId = id,
        collectionId = collectionId,
        variantId = variantId,
        label = "Modelo $id",
        expected = expected,
        ownedExemplars = owned,
    )

    private class FakeReportRepository(
        private val source: CompletionSource,
    ) : ReportRepository {
        override fun observePopulation(): Flow<ReportPopulation> =
            flowOf(ReportPopulation())

        override fun observeCompletionSource(): Flow<CompletionSource> =
            flowOf(source)
    }
}
