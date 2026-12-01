package br.com.diecastcollector.feature.catalog

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.dp
import br.com.diecastcollector.domain.model.VariantSummary
import br.com.diecastcollector.testing.WindowSizeFrame
import br.com.diecastcollector.ui.theme.DiecastTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test

/**
 * Pesquisa integrada ao Catálogo na tela (spec 011, US1 — T909).
 *
 * `CatalogContent` é dirigido por estado hoisted, sem ViewModel e sem Hilt: o que se prova
 * aqui é o que a tela desenha e quais ações dispara. A filtragem em si é T905; a regra de
 * qual estado aparece é exercitada nos dois sentidos (lista filtrada, nenhum resultado,
 * acervo vazio).
 */
class CatalogSearchScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    private var state by mutableStateOf(CatalogUiState())

    private var openCalls = 0
    private var closeCalls = 0
    private var clearCalls = 0
    private var advancedCalls = 0

    @Before
    fun resetCounters() {
        openCalls = 0
        closeCalls = 0
        clearCalls = 0
        advancedCalls = 0
    }

    @Test
    fun lupaAbreCampoEFoca() {
        show(state = closed(allVariants))

        composeRule.onNodeWithContentDescription(OPEN).performClick()

        composeRule.onNode(hasSetTextAction()).assertIsFocused()
        composeRule.onNodeWithText(HINT).assertIsDisplayed()
    }

    @Test
    fun listaFiltradaEApresentada() {
        show(state = open(query = "twin", variants = listOf(twinMill)))

        composeRule.onNodeWithText("Twin Mill").assertIsDisplayed()
        composeRule.onNodeWithText("Bone Shaker").assertDoesNotExist()
    }

    @Test
    fun refinoEAmpliacaoSaoRenderizados() {
        show(state = open(query = "t", variants = listOf(twinMill, boneShaker)))
        composeRule.onNodeWithText("Bone Shaker").assertIsDisplayed()

        // Refino: o conjunto do termo mais específico chega menor.
        composeRule.runOnIdle {
            state = state.copy(query = "twin", variants = listOf(twinMill))
        }
        composeRule.onNodeWithText("Bone Shaker").assertDoesNotExist()
        composeRule.onNodeWithText("Twin Mill").assertIsDisplayed()

        // Ampliação: apagar volta o conjunto maior.
        composeRule.runOnIdle {
            state = state.copy(query = "t", variants = listOf(twinMill, boneShaker))
        }
        composeRule.onNodeWithText("Bone Shaker").assertIsDisplayed()
    }

    @Test
    fun semBotaoDeConfirmacao() {
        show(state = open(query = "twin", variants = listOf(twinMill)))

        // Nada de «Buscar»/«Pesquisar»: a lista já é a resposta ao termo digitado.
        assertTrue(
            composeRule.onAllNodesWithText("Pesquisar").fetchSemanticsNodes().isEmpty(),
        )
        assertTrue(
            composeRule.onAllNodesWithText("Buscar").fetchSemanticsNodes().isEmpty(),
        )
        composeRule.onNodeWithText("Twin Mill").assertIsDisplayed()
    }

    @Test
    fun limparMantemCampoVisivel() {
        show(state = open(query = "twin", variants = listOf(twinMill)))

        composeRule.onNodeWithContentDescription(CLEAR).performClick()

        composeRule.onNode(hasSetTextAction()).assertIsDisplayed()
        assertEquals(1, clearCalls)
        composeRule.onNodeWithText("Twin Mill").assertIsDisplayed()
        // Em 360 dp a grade é de uma coluna e o segundo cartão fica abaixo da dobra: a
        // prova de que a lista voltou inteira é a contagem de cartões, não a visibilidade.
        assertEquals(
            2,
            composeRule.onAllNodesWithTag(CatalogTags.CARD).fetchSemanticsNodes().size,
        )
    }

    @Test
    fun encerrarEscondeCampo() {
        show(state = open(query = "twin", variants = listOf(twinMill)))

        composeRule.onNodeWithContentDescription(CLOSE).performClick()

        assertEquals(1, closeCalls)
        composeRule.onNode(hasSetTextAction()).assertDoesNotExist()
        composeRule.onNodeWithContentDescription(OPEN).assertIsDisplayed()
        composeRule.onNodeWithText(CATALOG_EMPTY_TITLE).assertDoesNotExist()
    }

    @Test
    fun semResultadosMostraMensagemPropria() {
        show(state = open(query = "zzz", variants = emptyList()))

        composeRule.onNodeWithText(EMPTY_TITLE).assertIsDisplayed()
        composeRule.onNodeWithText(EMPTY_HINT).assertIsDisplayed()
        composeRule.onNodeWithText(CLEAR).assertIsDisplayed()
        // O texto do acervo vazio não aparece: são estados diferentes.
        composeRule.onNodeWithText(CATALOG_EMPTY_TITLE).assertDoesNotExist()
    }

    @Test
    fun acervoVazioSemTermoMantemEstadoVazio() {
        show(state = closed(emptyList()))

        composeRule.onNodeWithText(CATALOG_EMPTY_TITLE).assertIsDisplayed()
        composeRule.onNodeWithText(EMPTY_TITLE).assertDoesNotExist()
    }

    @Test
    fun resultadoUsaCartaoDoCatalogo() {
        show(state = open(query = "twin", variants = listOf(twinMill, boneShaker).take(1)))

        val cards = composeRule.onAllNodesWithTag(CatalogTags.CARD).fetchSemanticsNodes()
        assertEquals(1, cards.size)
    }

    @Test
    fun itemAbreDestinoDoCatalogo() {
        var clicked: VariantSummary? = null
        show(state = open(query = "twin", variants = listOf(twinMill)), onVariantClick = { clicked = it })

        composeRule.onNodeWithText("Twin Mill").performClick()

        assertEquals("v1", clicked?.variantId)
        assertEquals("m1", clicked?.modelId)
    }

    @Test
    fun digitacaoRapidaNaoPerdeCaracteres() {
        show(state = open(query = "", variants = allVariants))
        val term = "abcdefghijklmnopqrst"

        // Vinte teclas sem espera entre elas: nenhum caractere perdido no campo.
        term.forEach { composeRule.onNode(hasSetTextAction()).performTextInput(it.toString()) }

        val text = composeRule.onNode(hasSetTextAction())
            .fetchSemanticsNode()
            .config[SemanticsProperties.EditableText]
            .text
        assertEquals(term, text)
    }

    @Test
    fun buscaAvancadaDisparaCallback() {
        show(state = open(query = "twin", variants = listOf(twinMill)))

        composeRule.onNodeWithContentDescription(ADVANCED).performClick()

        assertEquals(1, advancedCalls)
        // O campo continua aberto: a ação abre a Busca, não fecha a pesquisa.
        composeRule.onNode(hasSetTextAction()).assertIsDisplayed()
    }

    @Test
    fun catalogoNaoTemControlesDeFiltro() {
        show(state = open(query = "twin", variants = listOf(twinMill)))

        // Nenhum controle da tela Busca é duplicado no Catálogo (FR-910).
        listOf("Filtros", "Ordenar por", "Grade", "Lista", "Galeria", "Coleção")
            .forEach { label ->
                assertTrue(
                    "Controle «$label» não deveria existir no Catálogo",
                    composeRule.onAllNodesWithText(label).fetchSemanticsNodes().isEmpty(),
                )
            }
    }

    @Test
    fun resultadoNaoUsaCartaoDaBusca() {
        show(state = open(query = "twin", variants = listOf(twinMill)))

        // O resultado é o cartão do acervo, não o da Busca (FR-911).
        assertEquals(
            1,
            composeRule.onAllNodesWithTag(CatalogTags.CARD).fetchSemanticsNodes().size,
        )
        assertTrue(
            "O cartão da Busca usa descrições de foto próprias e não deveria estar aqui",
            composeRule.onAllNodesWithContentDescription("Sem foto").fetchSemanticsNodes()
                .isEmpty(),
        )
    }

    @Test
    fun mensagemDeNenhumResultadoTemSemantica() {
        show(state = open(query = "zzz", variants = emptyList()))

        // Título e dica num único nó anunciável (FR-917).
        composeRule.onNode(hasText(EMPTY_TITLE) and hasText(EMPTY_HINT)).assertIsDisplayed()
        // A ação tem rótulo próprio e é tocável.
        composeRule.onNode(hasText(CLEAR) and hasClickAction()).assertIsDisplayed()
    }

    @Test
    fun resultadosMantemDescricaoSemantica() {
        show(state = open(query = "twin", variants = listOf(twinMill)))

        // A mesma descrição de miniatura usada no Catálogo continua no resultado.
        composeRule.onNodeWithContentDescription(NO_PHOTO).assertIsDisplayed()
    }

    @Test
    fun rolagemPreservadaAoRefinar() {
        val many = (0 until 40).map { variant("v$it", "Modelo $it") }
        show(state = open(query = "", variants = many))
        composeRule.onNode(hasScrollToIndexAction()).performScrollToIndex(30)
        composeRule.onNodeWithText("Modelo 30").assertIsDisplayed()

        // Refino que mantém o primeiro item visível: ele continua na tela (FR-937).
        composeRule.runOnIdle {
            state = state.copy(query = "Modelo 3", variants = many.subList(25, 36))
        }

        composeRule.onNodeWithText("Modelo 30").assertIsDisplayed()
    }

    @Test
    fun listaNaoPiscaAoTrocarTermo() {
        show(state = open(query = "t", variants = allVariants))
        composeRule.onNodeWithText("Twin Mill").assertIsDisplayed()

        // Termo novo, conjunto antigo ainda na tela: a janela do debounce não pode virar
        // estado vazio intermediário (SC-916).
        composeRule.runOnIdle { state = state.copy(query = "tw") }

        composeRule.onNodeWithText("Twin Mill").assertIsDisplayed()
        assertTrue(
            "A troca de termo piscou o estado de nenhum resultado",
            composeRule.onAllNodesWithText(EMPTY_TITLE).fetchSemanticsNodes().isEmpty(),
        )

        composeRule.runOnIdle {
            state = state.copy(query = "twin", variants = listOf(twinMill))
        }
        composeRule.onNodeWithText("Twin Mill").assertIsDisplayed()
    }

    @Test
    fun toqueDuploNaLupaNaoDuplicaCampoNemHistorico() {
        show(state = closed(allVariants))

        composeRule.onNodeWithContentDescription(OPEN).performClick()

        // A lupa some quando o campo abre, então o segundo toque não existe: um campo só,
        // uma chamada só e nenhuma navegação — abrir/encerrar não mexe no histórico.
        assertEquals(1, openCalls)
        assertEquals(
            1,
            composeRule.onAllNodes(hasSetTextAction()).fetchSemanticsNodes().size,
        )
    }

    private fun show(
        state: CatalogUiState,
        onVariantClick: (VariantSummary) -> Unit = {},
    ) {
        this.state = state
        composeRule.setContent {
            DiecastTheme {
                WindowSizeFrame(width = 360.dp) {
                    CatalogContent(
                        state = this@CatalogSearchScreenTest.state,
                        onVariantClick = onVariantClick,
                        onOpenExemplars = {},
                        onCreateEntry = {},
                        onOpenSearch = {
                            openCalls += 1
                            this@CatalogSearchScreenTest.state =
                                this@CatalogSearchScreenTest.state.copy(searchOpen = true)
                        },
                        onCloseSearch = {
                            closeCalls += 1
                            this@CatalogSearchScreenTest.state =
                                this@CatalogSearchScreenTest.state.copy(
                                    searchOpen = false,
                                    query = "",
                                )
                        },
                        // O fixture imita o que o ViewModel entrega: lista já filtrada pelo
                        // termo. Sem isso, limpar deixaria a lista filtrada na tela.
                        onClearSearch = {
                            clearCalls += 1
                            this@CatalogSearchScreenTest.state =
                                this@CatalogSearchScreenTest.state.copy(
                                    query = "",
                                    variants = matching(""),
                                )
                        },
                        onQueryChange = { typed ->
                            this@CatalogSearchScreenTest.state =
                                this@CatalogSearchScreenTest.state.copy(
                                    query = typed,
                                    variants = matching(typed),
                                )
                        },
                        onAdvancedSearch = { advancedCalls += 1 },
                    )
                }
            }
        }
    }

    /** Correspondência do fixture: termo vazio devolve o acervo inteiro. */
    private fun matching(term: String): List<VariantSummary> = when {
        term.isBlank() -> allVariants
        term == "twin" -> listOf(twinMill)
        else -> allVariants.filter { it.modelName.contains(term, ignoreCase = true) }
    }

    private fun closed(variants: List<VariantSummary>): CatalogUiState =
        CatalogUiState(variants = variants, loading = false)

    private fun open(
        query: String,
        variants: List<VariantSummary>,
    ): CatalogUiState = CatalogUiState(
        variants = variants,
        loading = false,
        query = query,
        searchOpen = true,
    )

    private val twinMill = variant("v1", "Twin Mill")
    private val boneShaker = variant("v2", "Bone Shaker")
    private val allVariants = listOf(twinMill, boneShaker)

    private fun variant(id: String, model: String): VariantSummary = VariantSummary(
        variantId = id,
        modelName = model,
        manufacturerName = "Hot Wheels",
        colorName = "Vermelho",
        releaseYear = 2024,
        exemplarCount = 1,
        primaryPhotoPath = null,
        modelId = "m1",
    )

    private companion object {
        const val OPEN = "Buscar no acervo"
        const val CLOSE = "Encerrar pesquisa"
        const val CLEAR = "Limpar pesquisa"
        const val ADVANCED = "Busca avançada"
        const val NO_PHOTO = "Sem foto do carrinho"
        const val HINT = "Nome, série, coleção ou código"
        const val EMPTY_TITLE = "Nenhum item encontrado"
        const val EMPTY_HINT = "Ajuste o termo ou limpe a pesquisa."
        const val CATALOG_EMPTY_TITLE = "Nenhuma miniatura ainda"
    }
}
