package br.com.diecastcollector.feature.reports

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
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
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.unit.dp
import androidx.lifecycle.SavedStateHandle
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import br.com.diecastcollector.data.importexport.ReportFormat
import br.com.diecastcollector.domain.model.CompositionFilter
import br.com.diecastcollector.domain.model.CompositionOptionsBuilder
import br.com.diecastcollector.domain.model.CompletionSource
import br.com.diecastcollector.domain.model.DuplicatesFilter
import br.com.diecastcollector.domain.model.DuplicatesReportCalculator
import br.com.diecastcollector.domain.model.ReportExemplar
import br.com.diecastcollector.domain.model.ReportLocation
import br.com.diecastcollector.domain.model.ReportPopulation
import br.com.diecastcollector.domain.repository.ReportRepository
import br.com.diecastcollector.feature.help.HelpTarget
import br.com.diecastcollector.navigation.LocalHelpContext
import br.com.diecastcollector.navigation.LocalHelpNavigation
import br.com.diecastcollector.navigation.LocalHelpTarget
import br.com.diecastcollector.testing.WindowSizeFrame
import br.com.diecastcollector.ui.theme.DiecastTheme
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Spec 029 — tela «Duplicatas disponíveis»: topo, sheet, resumo, distribuição, Top 5, cartões e exportação. */
@RunWith(AndroidJUnit4::class)
public class DuplicatesReportUiTest {

    @get:Rule
    public val composeRule = createComposeRule()

    @Test
    public fun estadoVazioSemDuplicatas() {
        val exemplars = listOf(
            exemplar("e1", "HW-1", "v1", offerAvailability = "SALE"),
            exemplar("e2", "HW-2", "v2", offerAvailability = null),
        )
        composeRule.setContent {
            DiecastTheme { StatefulDuplicates(exemplars = exemplars) }
        }

        onNodeWithText("Duplicatas disponíveis").assertIsDisplayed()
        scrollToText("Nenhum duplicado")
        composeRule.onNodeWithText("Nenhum duplicado").assertIsDisplayed()
        scrollToText("Quando você tiver mais de um exemplar da mesma variante, os repetidos aparecem aqui.")
        composeRule.onNodeWithText(
            "Quando você tiver mais de um exemplar da mesma variante, os repetidos aparecem aqui.",
        ).assertIsDisplayed()
        composeRule.onNodeWithTag(DuplicatesTags.metric("groups")).assertDoesNotExist()
        composeRule.onNodeWithTag(DuplicatesTags.AVAILABILITY).assertDoesNotExist()
        composeRule.onNodeWithTag(DuplicatesTags.group("v1")).assertDoesNotExist()
        composeRule.onNodeWithTag(DuplicatesTags.EXPORT).assertIsNotEnabled()
    }

    @Test
    public fun estadosCarregandoErroVazioEFiltroVazio() {
        var retried = 0
        var cleared = 0
        val state = mutableStateOf(DuplicatesUiState(loading = true))
        composeRule.setContent {
            DiecastTheme {
                DuplicatesContent(
                    state = state.value,
                    onBack = {},
                    onFilterChange = {},
                    onClearFilters = { cleared++ },
                    onOpenExemplar = {},
                    onRetry = { retried++ },
                )
            }
        }

        composeRule.onNodeWithText("Carregando…").assertIsDisplayed()
        composeRule.onNodeWithTag(DuplicatesTags.EXPORT).assertIsNotEnabled()
        composeRule.onNodeWithTag(DuplicatesTags.metric("groups")).assertDoesNotExist()

        state.value = DuplicatesUiState(loading = false, error = "Falha de leitura")
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Não foi possível carregar o relatório.").assertIsDisplayed()
        composeRule.onNodeWithText("Falha de leitura").assertIsDisplayed()
        composeRule.onNodeWithText("Tentar novamente").performClick()
        assertThat(retried).isEqualTo(1)
        composeRule.onNodeWithTag(DuplicatesTags.EXPORT).assertIsNotEnabled()

        state.value = DuplicatesUiState(loading = false, baseIsEmpty = true)
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Sem dados para mostrar.").assertIsDisplayed()
        composeRule.onNodeWithTag(DuplicatesTags.AVAILABILITY).assertDoesNotExist()
        composeRule.onNodeWithTag(DuplicatesTags.EXPORT).assertIsNotEnabled()

        state.value = DuplicatesUiState(
            loading = false,
            filter = DuplicatesFilter(condition = "DAMAGED"),
            activeFilterCount = 1,
        )
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Nenhum resultado para os filtros.").assertIsDisplayed()
        composeRule.onNodeWithText("Limpar filtros").performClick()
        assertThat(cleared).isEqualTo(1)
        composeRule.onNodeWithTag(DuplicatesTags.metric("groups")).assertDoesNotExist()
        composeRule.onNodeWithTag(DuplicatesTags.AVAILABILITY).assertDoesNotExist()
        composeRule.onNodeWithTag(DuplicatesTags.EXPORT).assertIsNotEnabled()
    }

    @Test
    public fun grupoComZeroDisponiveisMostraAvisoEExemplares() {
        val exemplars = listOf(
            exemplar("e1", "HW-1", "v1", offerAvailability = "UNAVAILABLE"),
            exemplar("e2", "HW-2", "v1", offerAvailability = null, status = "SOLD"),
        )
        composeRule.setContent {
            DiecastTheme { StatefulDuplicates(exemplars = exemplars) }
        }

        composeRule.onNodeWithText("Duplicatas disponíveis").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Voltar").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Filtros").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Ajuda desta tela").assertIsDisplayed()
        composeRule.onNodeWithTag(DuplicatesTags.FILTERS_BADGE).assertDoesNotExist()

        scrollToTag(DuplicatesTags.group("v1"))
        composeRule.onNodeWithTag(DuplicatesTags.group("v1")).assertIsDisplayed()
        scrollToTag(DuplicatesTags.metric("groups"))
        composeRule.onNodeWithTag(DuplicatesTags.metric("groups")).assertIsDisplayed()
        composeRule.onNodeWithText("Variantes duplicadas").assertExists()
        composeRule.onNodeWithText("Exemplares adicionais").assertExists()
        composeRule.onNodeWithText("Exemplares disponíveis").assertExists()
        composeRule.onNodeWithText("1 grupos · 0 com exemplar disponível").assertExists()
        composeRule.onNodeWithTag(DuplicatesTags.metric("available")).assertIsDisplayed()
        composeRule.onNodeWithText("Com exemplar disponível").assertDoesNotExist()
        composeRule.onNodeWithText("Nenhum exemplar disponível").assertIsDisplayed()
        scrollToTag(DuplicatesTags.exemplar("e1"))
        composeRule.onNodeWithText("Troca/Venda: Não disponível").assertExists()
        composeRule.onNodeWithText("Troca/Venda: Sem oferta").assertExists()
        composeRule.onNodeWithText("HW-1 · Lacrado").assertExists()
        composeRule.onNodeWithText("Saída").assertExists()
    }

    @Test
    public fun resumoEDistribuicaoUsamDerivadosETodosOsGrupos() {
        val exemplars = listOf(
            exemplar("a1", "HW-1", "v1", offerAvailability = "TRADE"),
            exemplar("a2", "HW-2", "v1", offerAvailability = "SALE"),
            exemplar("a3", "HW-3", "v1", offerAvailability = "SALE"),
            exemplar("a4", "HW-4", "v1", offerAvailability = "BOTH"),
            exemplar("b1", "HW-5", "v2", offerAvailability = "UNAVAILABLE"),
            exemplar("b2", "HW-6", "v2", offerAvailability = null),
            exemplar("b3", "HW-7", "v2", offerAvailability = null),
        )
        composeRule.setContent {
            DiecastTheme { StatefulDuplicates(exemplars = exemplars) }
        }

        scrollToTag(DuplicatesTags.metric("groups"))
        composeRule.onNodeWithTag(DuplicatesTags.metric("groups")).assertIsDisplayed()
        composeRule.onNodeWithTag(DuplicatesTags.metric("additional")).assertIsDisplayed()
        composeRule.onNodeWithTag(DuplicatesTags.metric("available")).assertIsDisplayed()
        composeRule.onNodeWithText("Variantes duplicadas").assertExists()
        composeRule.onNodeWithText("Exemplares adicionais").assertExists()
        composeRule.onNodeWithText("Exemplares disponíveis").assertExists()
        // 2 grupos, 7 exemplares, 5 adicionais, 4 disponíveis.
        composeRule.onNodeWithText("2 grupos · 1 com exemplar disponível").assertExists()
        composeRule.onNodeWithText("5").assertExists()
        composeRule.onNodeWithText("4").assertExists()
        composeRule.onNodeWithText("7 exemplares em grupos duplicados").assertExists()

        scrollToTag(DuplicatesTags.AVAILABILITY)
        composeRule.onNodeWithTag(DuplicatesTags.AVAILABILITY).assertIsDisplayed()
        composeRule.onNodeWithText("Disponibilidade dos exemplares").assertIsDisplayed()
        listOf("TRADE", "SALE", "BOTH", "UNAVAILABLE", "NONE").forEach { status ->
            scrollToTag(DuplicatesTags.availability(status))
            composeRule.onNodeWithTag(DuplicatesTags.availability(status)).assertIsDisplayed()
        }
        listOf("Troca", "Venda", "Ambos", "Não disponível", "Sem oferta").forEach { label ->
            composeRule.onNodeWithText(label).assertExists()
        }
    }

    @Test
    public fun indicadoresEmLinhaComFonteNormalEUmaColunaComFonteGrande() {
        val fontScale = mutableStateOf(1f)
        val exemplars = listOf(
            exemplar("e1", "HW-1", "v1", offerAvailability = "SALE"),
            exemplar("e2", "HW-2", "v1", offerAvailability = null),
        )
        composeRule.setContent {
            DiecastTheme {
                WindowSizeFrame(width = 360.dp, height = 700.dp, fontScale = fontScale.value) {
                    StatefulDuplicates(exemplars = exemplars)
                }
            }
        }
        composeRule.waitForIdle()
        val groupsTop = composeRule.onNodeWithTag(DuplicatesTags.metric("groups"))
            .fetchSemanticsNode().boundsInRoot.top
        val additionalTop = composeRule.onNodeWithTag(DuplicatesTags.metric("additional"))
            .fetchSemanticsNode().boundsInRoot.top
        val availableTop = composeRule.onNodeWithTag(DuplicatesTags.metric("available"))
            .fetchSemanticsNode().boundsInRoot.top
        assertThat(groupsTop).isEqualTo(additionalTop)
        assertThat(additionalTop).isEqualTo(availableTop)

        fontScale.value = 2f
        composeRule.waitForIdle()
        val groupsLarge = composeRule.onNodeWithTag(DuplicatesTags.metric("groups"))
            .fetchSemanticsNode().boundsInRoot.top
        val additionalLarge = composeRule.onNodeWithTag(DuplicatesTags.metric("additional"))
            .fetchSemanticsNode().boundsInRoot.top
        val availableLarge = composeRule.onNodeWithTag(DuplicatesTags.metric("available"))
            .fetchSemanticsNode().boundsInRoot.top
        assertThat(additionalLarge).isGreaterThan(groupsLarge)
        assertThat(availableLarge).isGreaterThan(additionalLarge)
    }

    @Test
    public fun exportacaoFixavaVisivelCompactaComFonte200EExpandida() {
        val width = mutableStateOf(360.dp)
        val fontScale = mutableStateOf(2f)
        val exemplars = listOf(
            exemplar("e1", "HW-1", "v1", offerAvailability = "SALE"),
            exemplar("e2", "HW-2", "v1", offerAvailability = null),
        )
        composeRule.setContent {
            DiecastTheme {
                WindowSizeFrame(width = width.value, height = 600.dp, fontScale = fontScale.value) {
                    StatefulDuplicates(exemplars = exemplars)
                }
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag(DuplicatesTags.EXPORT_BAR).assertIsDisplayed()
        composeRule.onNodeWithTag(DuplicatesTags.EXPORT)
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)
        scrollToTag(DuplicatesTags.ORIGIN)
        composeRule.onNodeWithTag(DuplicatesTags.ORIGIN).assertIsDisplayed()
        scrollToTag(DuplicatesTags.NOTE)
        composeRule.onNodeWithTag(DuplicatesTags.NOTE).assertIsDisplayed()
        composeRule.onNodeWithTag(DuplicatesTags.EXPORT)
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)

        width.value = 1000.dp
        fontScale.value = 1f
        composeRule.waitForIdle()
        composeRule.onNodeWithTag(DuplicatesTags.EXPORT_BAR).assertIsDisplayed()
        composeRule.onNodeWithTag(DuplicatesTags.EXPORT).assertIsDisplayed()
    }

    @Test
    public fun filtrosNoSheetComBadgeLimparConcluirEPreservacao() {
        val exemplars = listOf(
            exemplar("a1", "HW-1", "v1", condition = "SEALED"),
            exemplar("a2", "HW-2", "v1", condition = "SEALED"),
            exemplar("a3", "HW-3", "v1", condition = "LOOSE"),
            exemplar("b1", "HW-4", "v2", condition = "LOOSE", seriesId = null, seriesName = null),
            exemplar("b2", "HW-5", "v2", condition = "LOOSE", seriesId = null, seriesName = null),
        )
        composeRule.setContent {
            DiecastTheme {
                StatefulDuplicates(
                    exemplars = exemplars,
                    locations = listOf(ReportLocation("loc1", "Estante A")),
                )
            }
        }

        composeRule.onNodeWithTag(DuplicatesTags.FILTERS_BADGE).assertDoesNotExist()
        openFilters()
        composeRule.onNodeWithTag(DuplicatesTags.FILTER_SHEET).assertIsDisplayed()
        composeRule.onNodeWithText("Limpar filtros").performScrollTo().assertIsNotEnabled()

        listOf("manufacturer", "series", "scale", "variant", "location", "condition").forEach { dim ->
            sheetScrollToTag(DuplicatesTags.filterHeader(dim))
            composeRule.onNodeWithTag(DuplicatesTags.filterHeader(dim)).assertIsDisplayed()
        }
        sheetScrollToTag(DuplicatesTags.filterHeader("series"))
        composeRule.onNodeWithTag(DuplicatesTags.filterHeader("series")).performClick()
        sheetScrollToTag(DuplicatesTags.filterOption("series", CompositionFilter.NO_SERIES))
        composeRule.onNodeWithTag(
            DuplicatesTags.filterOption("series", CompositionFilter.NO_SERIES),
        ).assertIsDisplayed()
        composeRule.onNodeWithTag(DuplicatesTags.filterHeader("series")).performClick()

        sheetScrollToTag(DuplicatesTags.filterHeader("condition"))
        composeRule.onNodeWithTag(DuplicatesTags.filterHeader("condition")).performClick()
        sheetScrollToTag(DuplicatesTags.filterOption("condition", "LOOSE"))
        composeRule.onNodeWithTag(DuplicatesTags.filterOption("condition", "LOOSE"))
            .performClick()
            .assertIsSelected()
        composeRule.onNodeWithText("Filtros ativos: 1").assertExists()

        // Tocar de novo desmarca e recolher/reabrir preserva a seleção.
        composeRule.onNodeWithTag(DuplicatesTags.filterOption("condition", "LOOSE"))
            .performClick()
            .assertIsNotSelected()
        composeRule.onNodeWithTag(DuplicatesTags.filterOption("condition", "LOOSE"))
            .performClick()
            .assertIsSelected()
        composeRule.onNodeWithTag(DuplicatesTags.filterHeader("condition")).performClick()
        composeRule.onNodeWithTag(DuplicatesTags.filterOption("condition", "LOOSE"))
            .assertDoesNotExist()
        composeRule.onNodeWithText("Solto").assertExists()
        composeRule.onNodeWithText("1 selecionado").assertExists()
        composeRule.onNodeWithTag(DuplicatesTags.filterHeader("condition")).performClick()
        sheetScrollToTag(DuplicatesTags.filterOption("condition", "LOOSE"))
        composeRule.onNodeWithTag(DuplicatesTags.filterOption("condition", "LOOSE"))
            .assertIsSelected()
        composeRule.onNodeWithTag(DuplicatesTags.filterHeader("availability")).assertDoesNotExist()
        composeRule.onNodeWithTag(DuplicatesTags.filterHeader("quantity")).assertDoesNotExist()
        composeRule.onNodeWithTag(DuplicatesTags.filterHeader("period")).assertDoesNotExist()
        composeRule.onNodeWithTag(DuplicatesTags.filterHeader("value")).assertDoesNotExist()

        closeFilters()
        composeRule.onNodeWithTag(DuplicatesTags.FILTER_SHEET).assertDoesNotExist()
        composeRule.onNodeWithTag(DuplicatesTags.FILTERS_BADGE)
            .assertIsDisplayed()
            .assertTextContains("1")
        composeRule.onNodeWithTag(DuplicatesTags.group("v1")).assertDoesNotExist()
        scrollToTag(DuplicatesTags.group("v2"))
        composeRule.onNodeWithTag(DuplicatesTags.group("v2")).assertIsDisplayed()
        scrollToTag(DuplicatesTags.metric("groups"))
        composeRule.onNodeWithText("1 grupos · 0 com exemplar disponível").assertExists()
        composeRule.onNodeWithTag(DuplicatesTags.EXPORT).assertIsEnabled()

        // Reabre: seleção preservada; limpar zera tudo e remove o badge.
        openFilters()
        sheetScrollToTag(DuplicatesTags.filterHeader("condition"))
        sheetScrollToTag(DuplicatesTags.filterOption("condition", "LOOSE"))
        composeRule.onNodeWithTag(DuplicatesTags.filterOption("condition", "LOOSE"))
            .assertIsSelected()
        composeRule.onNodeWithText("Limpar filtros").performScrollTo().assertIsEnabled().performClick()
        closeFilters()
        composeRule.onNodeWithTag(DuplicatesTags.FILTERS_BADGE).assertDoesNotExist()
        scrollToTag(DuplicatesTags.group("v1"))
        composeRule.onNodeWithTag(DuplicatesTags.group("v1")).assertIsDisplayed()
        openFilters()
        composeRule.onNodeWithText("Limpar filtros").performScrollTo().assertIsNotEnabled()
    }

    @Test
    public fun filtrosComMuitasOpcoesMostramMaisEMantemSelecao() {
        val exemplars = buildList {
            for (index in 0 until 30) {
                add(exemplar("a$index", "HW-A$index", "var$index", colorName = "Cor $index"))
                add(exemplar("b$index", "HW-B$index", "var$index", colorName = "Cor $index"))
            }
        }
        composeRule.setContent {
            DiecastTheme { StatefulDuplicates(exemplars = exemplars) }
        }

        openFilters()
        sheetScrollToTag(DuplicatesTags.filterHeader("variant"))
        composeRule.onNodeWithTag(DuplicatesTags.filterHeader("variant")).performClick()
        composeRule.onNodeWithTag(DuplicatesTags.filterOption("variant", "var29"))
            .assertDoesNotExist()
        sheetScrollToTag(DuplicatesTags.filterShowMore("variant"))
        composeRule.onNodeWithTag(DuplicatesTags.filterShowMore("variant"))
            .assertHeightIsAtLeast(48.dp)
            .performClick()
        sheetScrollToTag(DuplicatesTags.filterOption("variant", "var29"))
        composeRule.onNodeWithTag(DuplicatesTags.filterOption("variant", "var29"))
            .performClick()
            .assertIsSelected()
        closeFilters()
        composeRule.onNodeWithTag(DuplicatesTags.FILTERS_BADGE).assertIsDisplayed()
        openFilters()
        composeRule.onNodeWithTag(DuplicatesTags.filterHeader("variant"))
            .assertTextContains("Cor 29", substring = true)
        sheetScrollToTag(DuplicatesTags.filterOption("variant", "var29"))
        composeRule.onNodeWithTag(DuplicatesTags.filterOption("variant", "var29"))
            .assertIsSelected()
    }

    @Test
    public fun top5VerTodosRecolherEUsaTodosOsGrupos() {
        val exemplars = buildList {
            for (index in 0 until 7) {
                add(
                    exemplar(
                        "a$index",
                        "HW-A$index",
                        "v$index",
                        modelName = "Modelo $index",
                        offerAvailability = "SALE",
                    ),
                )
                add(
                    exemplar(
                        "b$index",
                        "HW-B$index",
                        "v$index",
                        modelName = "Modelo $index",
                        offerAvailability = null,
                    ),
                )
            }
        }
        composeRule.setContent {
            DiecastTheme { StatefulDuplicates(exemplars = exemplars) }
        }

        scrollToTag(DuplicatesTags.metric("groups"))
        composeRule.onNodeWithText("7 grupos · 7 com exemplar disponível").assertExists()
        scrollToTag(DuplicatesTags.availability("NONE"))
        composeRule.onNodeWithText("14 exemplares em grupos duplicados").assertExists()
        composeRule.onNodeWithTag(DuplicatesTags.availability("TRADE")).assertIsDisplayed()
        composeRule.onNodeWithTag(DuplicatesTags.group("v5")).assertDoesNotExist()
        composeRule.onNodeWithTag(DuplicatesTags.group("v6")).assertDoesNotExist()

        scrollToTag(DuplicatesTags.SEE_ALL)
        composeRule.onNodeWithTag(DuplicatesTags.SEE_ALL)
            .assertHeightIsAtLeast(48.dp)
            .assertTextContains("Ver todos (7)")
            .performClick()
        scrollToTag(DuplicatesTags.group("v6"))
        composeRule.onNodeWithTag(DuplicatesTags.group("v6")).assertIsDisplayed()
        scrollToTag(DuplicatesTags.SEE_ALL)
        composeRule.onNodeWithTag(DuplicatesTags.SEE_ALL)
            .assertTextContains("Recolher")
            .performClick()
        composeRule.onNodeWithTag(DuplicatesTags.group("v6")).assertDoesNotExist()

        // Expande e aplica filtro: o ViewModel/tela recolhe para o Top 5.
        scrollToTag(DuplicatesTags.SEE_ALL)
        composeRule.onNodeWithText("Ver todos (7)").performClick()
        openFilters()
        composeRule.onNodeWithTag(DuplicatesTags.filterHeader("condition")).performClick()
        sheetScrollToTag(DuplicatesTags.filterOption("condition", "SEALED"))
        composeRule.onNodeWithTag(DuplicatesTags.filterOption("condition", "SEALED")).performClick()
        closeFilters()
        scrollToTag(DuplicatesTags.SEE_ALL)
        composeRule.onNodeWithTag(DuplicatesTags.SEE_ALL).assertTextContains("Ver todos (7)")
        composeRule.onNodeWithTag(DuplicatesTags.group("v6")).assertDoesNotExist()

        // Expande e limpa filtros: também volta ao Top 5.
        composeRule.onNodeWithTag(DuplicatesTags.SEE_ALL).performClick()
        openFilters()
        composeRule.onNodeWithText("Limpar filtros").performScrollTo().performClick()
        closeFilters()
        scrollToTag(DuplicatesTags.SEE_ALL)
        composeRule.onNodeWithTag(DuplicatesTags.SEE_ALL).assertTextContains("Ver todos (7)")
        composeRule.onNodeWithTag(DuplicatesTags.group("v6")).assertDoesNotExist()
        composeRule.onNodeWithTag(DuplicatesTags.EXPORT).assertIsEnabled()
    }

    @Test
    public fun grupoPreservaCamposAbreFichaESemAcaoDeNegociacao() {
        var opened: String? = null
        val exemplars = listOf(
            exemplar(
                "e1",
                "HW-1",
                "v1",
                offerAvailability = "SALE",
                askingPriceCents = 7000,
                negotiationType = "SALE",
                negotiationStatus = "OPEN",
            ),
            exemplar(
                "e2",
                "HW-2",
                "v1",
                offerAvailability = "TRADE",
                negotiationType = "TRADE",
                negotiationStatus = "RESERVED",
                status = "SOLD",
            ),
        )
        composeRule.setContent {
            DiecastTheme {
                StatefulDuplicates(exemplars = exemplars, onOpenExemplar = { opened = it })
            }
        }

        scrollToTag(DuplicatesTags.group("v1"))
        composeRule.onNodeWithTag(DuplicatesTags.group("v1")).assertIsDisplayed()
        composeRule.onNodeWithText("Hot Wheels · Twin Mill").assertExists()
        composeRule.onNodeWithText("Mainline").assertExists()
        composeRule.onNodeWithText("Variante: Vermelho · 2024").assertExists()
        composeRule.onNodeWithText("2 exemplares · 2 disponíveis").assertExists()
        composeRule.onNodeWithText("Com negociação ativa: 2").assertExists()
        composeRule.onNodeWithContentDescription("Sem foto do carrinho").assertExists()
        scrollToTag(DuplicatesTags.exemplar("e1"))
        composeRule.onNodeWithText("Preço pedido na oferta: R$ 70,00").assertExists()
        composeRule.onNodeWithText("Negociação ativa: Venda").assertExists()
        scrollToTag(DuplicatesTags.exemplar("e2"))
        composeRule.onNodeWithText("Negociação ativa: Troca").assertExists()
        composeRule.onNodeWithText("Troca/Venda: Troca").assertExists()
        composeRule.onNodeWithText("Saída").assertExists()
        composeRule.onNodeWithText("Negociar").assertDoesNotExist()
        composeRule.onNodeWithText("Editar oferta").assertDoesNotExist()

        composeRule.onNodeWithTag(DuplicatesTags.exemplar("e1")).performClick()
        assertThat(opened).isEqualTo("e1")
    }

    @Test
    public fun grupoSemSerieSemVarianteSemDisponiveis() {
        val exemplars = listOf(
            exemplar("e1", "HW-1", "v1", seriesId = null, seriesName = null, colorName = null, releaseYear = null),
            exemplar("e2", "HW-2", "v1", seriesId = null, seriesName = null, colorName = null, releaseYear = null),
        )
        composeRule.setContent {
            DiecastTheme { StatefulDuplicates(exemplars = exemplars) }
        }

        scrollToTag(DuplicatesTags.group("v1"))
        composeRule.onNodeWithText("Sem série").assertIsDisplayed()
        composeRule.onNodeWithText("Variante: Sem dados").assertIsDisplayed()
        composeRule.onNodeWithText("2 exemplares · 0 disponíveis").assertIsDisplayed()
        composeRule.onNodeWithText("Nenhum exemplar disponível").assertIsDisplayed()
        scrollToTag(DuplicatesTags.metric("groups"))
        composeRule.onNodeWithText("1 grupos · 0 com exemplar disponível").assertExists()
    }

    @Test
    public fun barraExportacaoAbreSheetDeFormatosEConservaEstado() {
        val exemplars = listOf(
            exemplar("e1", "HW-1", "v1", offerAvailability = "SALE"),
            exemplar("e2", "HW-2", "v1", offerAvailability = null),
        )
        composeRule.setContent {
            DiecastTheme { StatefulDuplicates(exemplars = exemplars) }
        }

        composeRule.onNodeWithTag(DuplicatesTags.EXPORT).assertIsEnabled().performClick()
        composeRule.onNodeWithTag("report-export-sheet").assertIsDisplayed()
        composeRule.onNodeWithText("Escolha o formato do arquivo:").assertIsDisplayed()
        composeRule.onNodeWithTag("report-export-format-PDF").assertIsSelected()
        composeRule.onNodeWithTag("report-export-format-CSV").assertIsDisplayed()
        composeRule.onNodeWithTag("report-export-format-XLSX").assertIsDisplayed()
        composeRule.onNodeWithTag("report-export-confirm").assertIsDisplayed()

        composeRule.onNodeWithTag("report-export-format-XLSX").performClick().assertIsSelected()
        composeRule.onNodeWithTag("report-export-sheet-close").performClick()
        composeRule.onNodeWithTag("report-export-sheet").assertDoesNotExist()
        composeRule.onNodeWithTag(DuplicatesTags.EXPORT).assertIsDisplayed()

        composeRule.onNodeWithTag(DuplicatesTags.EXPORT).performClick()
        composeRule.onNodeWithTag("report-export-format-XLSX").assertIsSelected()
        composeRule.onNodeWithTag("report-export-sheet-close").performClick()
    }

    @Test
    public fun exportSpecPreservaResumoNoveColunasETodosOsExemplaresFiltrados() {
        val exemplars = buildList {
            for (index in 0 until 6) {
                add(
                    exemplar(
                        "a$index",
                        "HW-A$index",
                        "v$index",
                        modelName = "Modelo $index",
                        offerAvailability = "SALE",
                    ),
                )
                add(
                    exemplar(
                        "b$index",
                        "HW-B$index",
                        "v$index",
                        modelName = "Modelo $index",
                        offerAvailability = null,
                    ),
                )
            }
            add(exemplar("m1", "MB-1", "vm", manufacturerId = "mf2", manufacturerName = "Matchbox"))
            add(exemplar("m2", "MB-2", "vm", manufacturerId = "mf2", manufacturerName = "Matchbox"))
        }
        val filter = DuplicatesFilter(manufacturerId = "mf1")
        val report = DuplicatesReportCalculator.build(exemplars, filter)
        val options = CompositionOptionsBuilder.from(exemplars, emptyList())
        val state = DuplicatesUiState(
            loading = false,
            filter = filter,
            activeFilterCount = filter.activeDimensionCount,
            options = options,
            report = report,
        )
        var captured: ReportExportSpec? = null
        composeRule.setContent {
            DiecastTheme {
                val spec = duplicatesExportSpec(state, "Fabricante: Hot Wheels")
                SideEffect { captured = spec }
            }
        }
        composeRule.waitForIdle()

        val spec = requireNotNull(captured)
        assertThat(spec.title).isEqualTo("Duplicatas disponíveis")
        assertThat(spec.slug).isEqualTo("duplicatas-disponiveis")
        assertThat(spec.summaryLines).hasSize(3)
        assertThat(spec.summaryLines[0]).contains("Fabricante: Hot Wheels")
        assertThat(spec.summaryLines[1]).isEqualTo("6 grupos · 6 com exemplar disponível")
        assertThat(spec.summaryLines[2]).contains("Disponível = oferta para troca ou venda")
        val table = spec.tables.single()
        assertThat(table.headers).hasSize(9)
        assertThat(table.rows).hasSize(12)
        assertThat(table.rows.map { row -> row[4] }).contains("HW-A5")
        assertThat(table.rows.map { row -> row[4] }).doesNotContain("MB-1")
    }

    @Test
    public fun viewModelPersisteFiltrosNasChavesAtuaisENaoPersisteApresentacao() {
        val exemplars = buildList {
            for (index in 0 until 7) {
                add(exemplar("a$index", "HW-A$index", "v$index", modelName = "Modelo $index"))
                add(exemplar("b$index", "HW-B$index", "v$index", modelName = "Modelo $index"))
            }
        }
        val context = ApplicationProvider.getApplicationContext<Context>()
        val saved = SavedStateHandle()
        val viewModel = DuplicatesViewModel(
            reportRepository = FakeReportRepository(exemplars),
            savedStateHandle = saved,
            context = context,
        )
        composeRule.setContent {
            DiecastTheme {
                val state by viewModel.state.collectAsState()
                DuplicatesContent(
                    state = state,
                    onBack = {},
                    onFilterChange = viewModel::applyFilter,
                    onClearFilters = viewModel::clearFilters,
                    onOpenExemplar = {},
                    onRetry = viewModel::retry,
                    onExpandedChange = viewModel::setExpanded,
                    onFilterSheetOpenChange = viewModel::setFilterSheetOpen,
                )
            }
        }
        composeRule.waitForIdle()

        scrollToTag(DuplicatesTags.SEE_ALL)
        composeRule.onNodeWithTag(DuplicatesTags.SEE_ALL).assertTextContains("Ver todos (7)").performClick()
        scrollToTag(DuplicatesTags.group("v6"))
        composeRule.onNodeWithTag(DuplicatesTags.group("v6")).assertIsDisplayed()

        openFilters()
        composeRule.onNodeWithTag(DuplicatesTags.FILTER_SHEET).assertIsDisplayed()
        composeRule.onNodeWithTag(DuplicatesTags.filterHeader("condition")).performClick()
        sheetScrollToTag(DuplicatesTags.filterOption("condition", "SEALED"))
        composeRule.onNodeWithTag(DuplicatesTags.filterOption("condition", "SEALED")).performClick()
        closeFilters()

        assertThat(saved.get<String>("report_duplicates_condition")).isEqualTo("SEALED")
        assertThat(saved.keys().none { it.contains("sheet") || it.contains("expanded") }).isTrue()
        composeRule.onNodeWithTag(DuplicatesTags.FILTERS_BADGE).assertIsDisplayed()
        scrollToTag(DuplicatesTags.SEE_ALL)
        composeRule.onNodeWithTag(DuplicatesTags.SEE_ALL).assertTextContains("Ver todos (7)")
        composeRule.onNodeWithTag(DuplicatesTags.group("v6")).assertDoesNotExist()
    }

    private fun onNodeWithText(text: String) = composeRule.onNodeWithText(text)

    private fun scrollToTag(tag: String) {
        composeRule.onNodeWithTag(DuplicatesTags.LIST).performScrollToNode(hasTestTag(tag))
    }

    private fun scrollToText(text: String) {
        composeRule.onNodeWithTag(DuplicatesTags.LIST).performScrollToNode(hasText(text))
    }

    private fun openFilters() {
        composeRule.onNodeWithTag(DuplicatesTags.FILTERS_BUTTON).performClick()
        composeRule.waitForIdle()
    }

    private fun closeFilters() {
        sheetScrollToTag(DuplicatesTags.FILTERS_DONE)
        composeRule.onNodeWithTag(DuplicatesTags.FILTERS_DONE).performClick()
        composeRule.waitForIdle()
    }

    private fun sheetScrollToTag(tag: String) {
        composeRule.onNodeWithTag(DuplicatesTags.FILTER_SHEET)
            .performScrollToNode(hasTestTag(tag))
    }

    @Composable
    private fun StatefulDuplicates(
        exemplars: List<ReportExemplar>,
        onOpenExemplar: (String) -> Unit = {},
        locations: List<ReportLocation> = emptyList(),
    ) {
        var filter by remember { mutableStateOf(DuplicatesFilter()) }
        var sheetOpen by remember { mutableStateOf(false) }
        var expanded by remember { mutableStateOf(false) }
        val report = remember(exemplars, filter, locations) {
            DuplicatesReportCalculator.build(exemplars, filter, locations)
        }
        val options = remember(exemplars, locations) {
            CompositionOptionsBuilder.from(exemplars, locations)
        }
        CompositionLocalProvider(
            LocalHelpContext provides "settings/reports/duplicates",
            LocalHelpTarget provides { HelpTarget("test-topic", false) },
            LocalHelpNavigation provides {},
        ) {
            DuplicatesContent(
                state = DuplicatesUiState(
                    loading = false,
                    baseIsEmpty = false,
                    filter = filter,
                    options = options,
                    report = report,
                    activeFilterCount = filter.activeDimensionCount,
                    isFilterSheetOpen = sheetOpen,
                    expanded = expanded,
                ),
                onBack = {},
                onFilterChange = {
                    filter = it
                    expanded = false
                },
                onClearFilters = {
                    filter = DuplicatesFilter()
                    expanded = false
                },
                onOpenExemplar = onOpenExemplar,
                onExpandedChange = { expanded = it },
                onFilterSheetOpenChange = { sheetOpen = it },
            )
        }
    }

    private fun exemplar(
        id: String,
        code: String,
        variantId: String,
        modelName: String = "Twin Mill",
        manufacturerId: String = "mf1",
        manufacturerName: String = "Hot Wheels",
        seriesId: String? = "s1",
        seriesName: String? = "Mainline",
        colorName: String? = "Vermelho",
        releaseYear: Int? = 2024,
        condition: String = "SEALED",
        status: String = "OWNED",
        offerAvailability: String? = null,
        askingPriceCents: Long? = null,
        negotiationType: String? = null,
        negotiationStatus: String? = null,
    ): ReportExemplar = ReportExemplar(
        exemplarId = id,
        internalCode = code,
        modelId = "cm1",
        modelName = modelName,
        manufacturerId = manufacturerId,
        manufacturerName = manufacturerName,
        seriesId = seriesId,
        seriesName = seriesName,
        scale = "1:64",
        variantId = variantId,
        colorName = colorName,
        releaseYear = releaseYear,
        condition = condition,
        status = status,
        locationId = "loc1",
        locationName = "Estante A",
        offerAvailability = offerAvailability,
        offerAskingPriceCents = askingPriceCents,
        activeNegotiationType = negotiationType,
        activeNegotiationStatus = negotiationStatus,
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
