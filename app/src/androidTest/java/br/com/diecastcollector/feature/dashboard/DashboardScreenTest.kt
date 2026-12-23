package br.com.diecastcollector.feature.dashboard

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import br.com.diecastcollector.ContrastAssert
import br.com.diecastcollector.domain.model.CollectionProgress
import br.com.diecastcollector.domain.model.DashboardEntry
import br.com.diecastcollector.domain.model.DashboardSnapshot
import br.com.diecastcollector.testing.WindowSizeFrame
import br.com.diecastcollector.ui.theme.DiecastTheme
import br.com.diecastcollector.ui.theme.ThemeMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Conteúdo do painel reformulado (spec 035, US1–US4).
 *
 * O que se verifica aqui é a decisão de apresentação: card principal e indicadores rápidos
 * com os valores do snapshot, cartões de aquisição com botão "Ver todas", seção "Resumo da
 * coleção" recolhida por padrão e falha de leitura como falha — não como coleção zerada.
 */
@RunWith(AndroidJUnit4::class)
class DashboardScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun mostraCardPrincipalEIndicadoresRapidos() {
        show(DashboardUiState.Ready(snapshot()))

        composeRule.onNodeWithText("Minha coleção").assertIsDisplayed()
        composeRule.onNodeWithText("7").assertIsDisplayed()
        composeRule.onNodeWithText("Exemplares cadastrados").assertIsDisplayed()
        composeRule.onNodeWithText("5 modelos · 6 variantes").assertIsDisplayed()
        composeRule.onNodeWithText("Lista de desejos").assertIsDisplayed()
        composeRule.onNodeWithText("9").assertIsDisplayed()
        composeRule.onNodeWithText("Variantes repetidas").assertIsDisplayed()
        composeRule.onNodeWithText("Total investido").assertIsDisplayed()
        composeRule.onNodeWithText("R$ 1.234,56").assertIsDisplayed()
        composeRule.onNodeWithText("Fabricantes").assertIsDisplayed()
        composeRule.onNodeWithText("3").assertIsDisplayed()
    }

    @Test
    fun resumoRecolhidoPorPadraoEExpandeComFinanceiroEEstatisticas() {
        show(DashboardUiState.Ready(snapshot()))

        composeRule.onNode(hasScrollAction()).performScrollToNode(hasText("Resumo da coleção"))
        composeRule.onNodeWithText("Resumo da coleção").assertIsDisplayed()
        composeRule.onNodeWithText("Resumo financeiro").assertDoesNotExist()

        composeRule.onNodeWithTag(DashboardTags.SUMMARY_TOGGLE).performClick()

        composeRule.onNode(hasScrollAction()).performScrollToNode(hasText("Resumo financeiro"))
        composeRule.onNodeWithText("Resumo financeiro").assertIsDisplayed()
        composeRule.onNodeWithText("R$ 900,00").assertExists()
        // Estimado menor que investido continua legível: o sinal fica no texto.
        composeRule.onNodeWithText("-R$ 334,56").assertExists()
        composeRule.onNodeWithText("Estimativa").assertExists()
        composeRule.onNodeWithText("Avaliações até 01/06/2026.").assertExists()
        composeRule.onNodeWithText(
            "2 exemplares sem avaliação ficam de fora da estimativa.",
        ).assertExists()

        composeRule.onNode(hasScrollAction()).performScrollToNode(hasText("Estatísticas da coleção"))
        composeRule.onNodeWithText("Estatísticas da coleção").assertIsDisplayed()
        composeRule.onNodeWithText("Modelos").assertExists()
        composeRule.onNodeWithText("Séries").assertExists()
        composeRule.onNodeWithText("Coleções").assertExists()
    }

    @Test
    fun listaAquisicoesRecentesEProgressoDasColecoes() {
        show(DashboardUiState.Ready(snapshot()))

        composeRule.onNodeWithText("Twin Mill").assertExists()
        composeRule.onNodeWithText("Últimas aquisições").assertExists()

        expandSummary()
        composeRule.onNode(hasScrollAction())
            .performScrollToNode(hasText("Progresso das coleções"))
        composeRule.onNodeWithText("Hot Wheels 2024").assertExists()
        composeRule.onNodeWithText("3 de 10 itens").assertExists()
    }

    @Test
    fun aquisicoesMostramCincoItensEExpandemAteCinquenta() {
        val many = (1..51).map { index ->
            DashboardEntry("a$index", "Modelo $index", "Mattel", "2026-11-02", series = "Série X")
        }
        show(DashboardUiState.Ready(snapshot().copy(latestAcquisitions = many)))

        composeRule.onNodeWithText("Modelo 1").assertExists()
        composeRule.onNodeWithText("Modelo 6").assertDoesNotExist()

        composeRule.onNode(hasScrollAction()).performScrollToNode(hasText("Ver todas"))
        composeRule.onNodeWithTag(DashboardTags.SEE_ALL).performClick()

        composeRule.onNodeWithText("Ver menos").assertExists()
        composeRule.onNodeWithText("Modelo 50").assertExists()
        // A expansão para nas 50 aquisições mais recentes (FR-012).
        composeRule.onNodeWithText("Modelo 51").assertDoesNotExist()

        composeRule.onNode(hasScrollAction()).performScrollToNode(hasText("Ver menos"))
        composeRule.onNodeWithTag(DashboardTags.SEE_ALL).performClick()
        composeRule.onNodeWithText("Modelo 6").assertDoesNotExist()
    }

    @Test
    fun aquisicaoExibeFabricanteESerieEAbreDetalhes() {
        var clicked: String? = null
        val entry = DashboardEntry("a1", "Twin Mill", "Mattel", "2026-11-02", series = "Série X")
        show(
            state = DashboardUiState.Ready(snapshot().copy(latestAcquisitions = listOf(entry))),
            onExemplarClick = { clicked = it },
        )

        composeRule.onNodeWithText("Mattel · Série X").assertExists()
        composeRule.onNodeWithText("02/11/2026").assertExists()
        composeRule.onNodeWithTag(DashboardTags.ACQUISITION_ITEM).performClick()
        assertEquals("a1", clicked)
    }

    @Test
    fun aquisicaoSemFotoMostraPlaceholder() {
        show(DashboardUiState.Ready(snapshot()))

        composeRule.onNodeWithContentDescription("Sem foto do carrinho").assertExists()
    }

    @Test
    fun colecaoVaziaDizOQueFazer() {
        show(DashboardUiState.Ready(DashboardSnapshot()))

        composeRule.onNodeWithText("Coleção vazia").assertIsDisplayed()
        composeRule.onNodeWithText("Cadastre a primeira miniatura para ver o resumo do acervo aqui.")
            .assertIsDisplayed()
    }

    @Test
    fun falhaDeLeituraNaoViraZero() {
        show(DashboardUiState.Error("disco cheio"))

        composeRule.onNodeWithText("Não foi possível ler a coleção").assertIsDisplayed()
        composeRule.onNodeWithText("disco cheio").assertIsDisplayed()
    }

    @Test
    fun valoresZeradosNaoQuebramOQuadro() {
        show(
            DashboardUiState.Ready(
                DashboardSnapshot(ownedExemplars = 1, distinctModels = 1, distinctVariants = 1),
            ),
        )

        composeRule.onNodeWithText("Minha coleção").assertIsDisplayed()
        composeRule.onNodeWithText("1 modelos · 1 variantes").assertIsDisplayed()
        composeRule.onNodeWithText("Lista de desejos").assertIsDisplayed()
    }

    @Test
    fun cardEIndicadoresCabemNaPrimeiraTelaEm360x640() {
        composeRule.setContent {
            DiecastTheme {
                WindowSizeFrame(width = 360.dp, height = 640.dp) {
                    DashboardContent(state = DashboardUiState.Ready(snapshot()))
                }
            }
        }

        // SC-001: card principal e os 4 indicadores sem rolagem na janela compacta.
        composeRule.onNodeWithText("Minha coleção").assertIsDisplayed()
        composeRule.onNodeWithText("Exemplares cadastrados").assertIsDisplayed()
        composeRule.onNodeWithText("Lista de desejos").assertIsDisplayed()
        composeRule.onNodeWithText("Total investido").assertIsDisplayed()
        composeRule.onNodeWithText("Variantes repetidas").assertIsDisplayed()
        composeRule.onNodeWithText("Fabricantes").assertIsDisplayed()
    }

    @Test
    fun contrasteDoPainelAtendeNosTemasClaroEEscuro() {
        var mode by mutableStateOf(ThemeMode.LIGHT)
        var light: ColorScheme? = null
        var dark: ColorScheme? = null
        composeRule.setContent {
            DiecastTheme(mode = mode) {
                if (mode == ThemeMode.DARK) dark = MaterialTheme.colorScheme else light = MaterialTheme.colorScheme
            }
        }
        composeRule.waitForIdle()
        composeRule.runOnIdle { mode = ThemeMode.DARK }
        composeRule.waitForIdle()

        listOf("claro" to light, "escuro" to dark).forEach { (label, scheme) ->
            val colors = requireNotNull(scheme) { "Tema $label não expôs o ColorScheme" }
            // Pares usados no Painel: card principal, indicadores, textos e resumo.
            ContrastAssert.assertContrast("$label onPrimary/primary", colors.onPrimary, colors.primary)
            ContrastAssert.assertContrast("$label onSurface/surface", colors.onSurface, colors.surface)
            ContrastAssert.assertContrast(
                "$label onSurfaceVariant/surface",
                colors.onSurfaceVariant,
                colors.surface,
            )
            ContrastAssert.assertContrast("$label primary/surface", colors.primary, colors.surface)
            ContrastAssert.assertContrast(
                "$label onSecondaryContainer/secondaryContainer",
                colors.onSecondaryContainer,
                colors.secondaryContainer,
            )
        }
    }

    @Test
    fun temaEscuroMantemOConteudoVisivel() {
        composeRule.setContent {
            DiecastTheme(mode = ThemeMode.DARK) {
                DashboardContent(state = DashboardUiState.Ready(snapshot()))
            }
        }

        composeRule.onNodeWithText("Minha coleção").assertIsDisplayed()
        composeRule.onNodeWithText("Lista de desejos").assertIsDisplayed()
    }

    /**
     * FR-304/T323: o painel não tem seletor de período — o período vem do snapshot —, então
     * o estado a preservar é a posição da rolagem. Redimensionar 360 → 700 dp e recriar a
     * activity (giro) mantêm o colecionador na seção em que estava.
     */
    @Test
    fun posicaoDoPainelSobreviveAoRedimensionarEAoGirar() {
        var width by mutableStateOf(360.dp)
        val restoration = StateRestorationTester(composeRule)
        restoration.setContent {
            DiecastTheme {
                WindowSizeFrame(width = width) {
                    DashboardContent(
                        state = DashboardUiState.Ready(
                            snapshot().copy(
                                collectionProgress = (1..30).map {
                                    CollectionProgress("c$it", "Coleção $it", owned = 1, known = 3)
                                },
                            ),
                        ),
                    )
                }
            }
        }

        composeRule.onNode(hasScrollAction()).performScrollToNode(hasText("Resumo da coleção"))
        composeRule.onNodeWithText("Resumo da coleção").assertIsDisplayed()
        val offsetBefore = scrollOffset()
        assertTrue("O painel deve ter rolado", offsetBefore > 0f)

        composeRule.runOnIdle { width = 700.dp }
        composeRule.waitForIdle()
        assertEquals("A rolagem sobrevive ao redimensionar", offsetBefore, scrollOffset())

        restoration.emulateSavedInstanceStateRestore()
        composeRule.waitForIdle()
        assertTrue("A rolagem sobrevive à recriação", scrollOffset() > 0f)
    }

    private fun scrollOffset(): Float = composeRule
        .onNode(hasScrollAction())
        .fetchSemanticsNode()
        .config[SemanticsProperties.VerticalScrollAxisRange]
        .value()

    private fun expandSummary() {
        composeRule.onNode(hasScrollAction()).performScrollToNode(hasText("Resumo da coleção"))
        composeRule.onNodeWithTag(DashboardTags.SUMMARY_TOGGLE).performClick()
    }

    private fun show(state: DashboardUiState, onExemplarClick: (String) -> Unit = {}) {
        composeRule.setContent {
            DiecastTheme {
                DashboardContent(state = state, onExemplarClick = onExemplarClick)
            }
        }
    }

    private fun snapshot(): DashboardSnapshot = DashboardSnapshot(
        ownedExemplars = 7,
        distinctModels = 5,
        distinctVariants = 6,
        distinctManufacturers = 3,
        distinctSeries = 2,
        activeCollections = 4,
        variantsWithDuplicates = 1,
        wantedItems = 9,
        investedCents = 123_456L,
        estimatedCents = 90_000L,
        exemplarsWithoutValuation = 2,
        latestValuationDate = "2026-06-01",
        latestAcquisitions = listOf(
            DashboardEntry("a1", "Twin Mill", "Mattel", "2026-11-02"),
        ),
        latestEntries = listOf(
            DashboardEntry("e1", "Bone Shaker", "Mattel", "2026-11-01"),
        ),
        collectionProgress = listOf(
            CollectionProgress("c1", "Hot Wheels 2024", owned = 3, known = 10),
        ),
    )
}
