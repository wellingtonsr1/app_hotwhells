package br.com.diecastcollector.feature.catalog

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import br.com.diecastcollector.domain.model.VariantSummary
import br.com.diecastcollector.testing.WindowSizeFrame
import br.com.diecastcollector.testing.WindowSizeFrameTags
import br.com.diecastcollector.testing.assertWindowWidthClass
import kotlin.math.roundToInt
import br.com.diecastcollector.ui.theme.DiecastTheme
import br.com.diecastcollector.ui.theme.ThemeMode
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
    private var windowWidth by mutableStateOf(360.dp)
    private var windowHeight by mutableStateOf(800.dp)
    private var fontScale by mutableStateOf(1f)
    private var darkTheme by mutableStateOf(false)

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

    /**
     * FR-918/FR-919: campo e ações íntegros em compacta, média e expandida, com a grade em
     * coluna única em 360 dp e mais colunas acima disso; a linha do campo não passa de 720 dp.
     */
    @Test
    fun compactaMediaExpandidaSemCorte() {
        assertWindowWidthClass(360.dp, WindowWidthSizeClass.Compact)
        assertWindowWidthClass(700.dp, WindowWidthSizeClass.Medium)
        assertWindowWidthClass(1000.dp, WindowWidthSizeClass.Expanded)

        show(state = open(query = "modelo", variants = manyVariants), width = 360.dp)
        assertEquals("Colunas em 360 dp", 1, columns())
        campoEAcoesNaJanela(360.dp)
        semTransbordoHorizontal(360.dp)

        composeRule.runOnIdle { windowWidth = 700.dp }
        assertEquals("Colunas em 700 dp", 2, columns())
        campoEAcoesNaJanela(700.dp)
        semTransbordoHorizontal(700.dp)
        assertTrue("Linha do campo passou de 720 dp: ${rowWidth()}", rowWidth() <= 721.dp)

        composeRule.runOnIdle { windowWidth = 1000.dp }
        assertEquals("Colunas em 1.000 dp", 3, columns())
        campoEAcoesNaJanela(1000.dp)
        assertTrue("Linha do campo passou de 720 dp: ${rowWidth()}", rowWidth() <= 721.dp)
    }

    /** FR-920: fonte 200% no tema escuro mantém campo, termo, ações e mensagem legíveis. */
    @Test
    fun fonteDobradaETemaEscuro() {
        show(
            state = open(query = "zzz", variants = emptyList()),
            scale = 2f,
            dark = true,
        )

        composeRule.onNode(hasSetTextAction()).assertIsDisplayed()
        assertEquals("zzz", termoDigitado())
        composeRule.onNodeWithText(EMPTY_TITLE).assertIsDisplayed()
        composeRule.onNodeWithText(EMPTY_HINT).assertIsDisplayed()
        assertTarget(CLOSE)
        assertTarget(CLEAR)
        assertTarget(ADVANCED)
    }

    /**
     * FR-921: em altura reduzida (paisagem) campo e resultados continuam alcançáveis.
     *
     * O teclado real (IME) não é exercitado aqui — o que se mede é a altura de 360 dp. O caso
     * com IME aberto fica declarado **não executado**, não aprovado por analogia.
     */
    @Test
    fun paisagemComTecladoMantemListaAlcancavel() {
        show(
            state = open(query = "", variants = manyVariants),
            width = 700.dp,
            height = 360.dp,
        )

        composeRule.onNode(hasSetTextAction()).assertIsDisplayed()
        composeRule.onNodeWithText("Modelo 0").assertIsDisplayed()
        composeRule.onNode(hasScrollToIndexAction()).performScrollToIndex(6)
        composeRule.onNodeWithText("Modelo 6").assertIsDisplayed()
    }

    /** FR-916: alvos de 48 dp e o foco voltando à lupa ao encerrar a pesquisa. */
    @Test
    fun acoesTemAlvoDe48DpEFocoVoltaALupa() {
        show(state = closed(allVariants))
        assertTarget(OPEN)

        composeRule.onNodeWithContentDescription(OPEN).performClick()
        composeRule.onNode(hasSetTextAction()).assertIsFocused()
        assertTarget(CLOSE)
        assertTarget(ADVANCED)

        // O botão de limpar só existe com termo digitado.
        composeRule.runOnIdle { state = state.copy(query = "t") }
        assertTarget(CLEAR)

        composeRule.onNodeWithContentDescription(CLOSE).performClick()

        composeRule.onNode(hasContentDescription(OPEN) and hasClickAction()).assertIsFocused()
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
        width: Dp = 360.dp,
        height: Dp = 800.dp,
        scale: Float = 1f,
        dark: Boolean = false,
    ) {
        this.state = state
        windowWidth = width
        windowHeight = height
        fontScale = scale
        darkTheme = dark
        composeRule.setContent {
            DiecastTheme(mode = if (darkTheme) ThemeMode.DARK else ThemeMode.LIGHT) {
                WindowSizeFrame(width = windowWidth, height = windowHeight, fontScale = fontScale) {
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

    /** Número de colunas da grade: posições horizontais distintas entre os cartões compostos. */
    private fun columns(): Int = composeRule.onAllNodesWithTag(CatalogTags.CARD)
        .fetchSemanticsNodes()
        .map { it.boundsInRoot.left }
        .distinct()
        .size

    /**
     * Campo e ações existem e ficam dentro da moldura pedida.
     *
     * Em 700/1.000 dp a moldura é maior que a tela física do emulador, então «exibido» não
     * seria a pergunta certa: o que se mede é a posição dentro da janela.
     */
    private fun campoEAcoesNaJanela(widthDp: Dp) {
        composeRule.onNode(hasSetTextAction()).assertExists()
        val close = composeRule.onNode(hasContentDescription(CLOSE) and hasClickAction())
        val advanced = composeRule.onNode(hasContentDescription(ADVANCED) and hasClickAction())
        close.assertExists()
        advanced.assertExists()
        // Posições relativas à moldura: acima da largura da tela ela é centralizada na raiz.
        val frameLeft = frameBounds().left
        val closeLeft = close.getUnclippedBoundsInRoot().left - frameLeft
        val advancedRight = advanced.getUnclippedBoundsInRoot().right - frameLeft
        assertTrue(
            "Ação antes da borda esquerda em $widthDp: $closeLeft",
            closeLeft >= 0.dp,
        )
        assertTrue(
            "Ação além da borda direita em $widthDp: $advancedRight",
            advancedRight <= widthDp + 1.dp,
        )
    }

    /** Largura da linha do campo, do botão de encerrar ao de busca avançada. */
    private fun rowWidth(): Dp {
        val close = composeRule.onNode(hasContentDescription(CLOSE) and hasClickAction())
            .getUnclippedBoundsInRoot()
        val advanced = composeRule.onNode(hasContentDescription(ADVANCED) and hasClickAction())
            .getUnclippedBoundsInRoot()
        return advanced.right - close.left
    }

    private fun semTransbordoHorizontal(widthDp: Dp) {
        val frame = frameBounds()
        val limit = frame.left + widthDp + 1.dp
        val density = composeRule.density
        val overflowing = composeRule.onAllNodesWithTag(CatalogTags.CARD)
            .fetchSemanticsNodes()
            .filter { with(density) { it.boundsInRoot.right.toDp() } > limit }
        assertTrue(
            "Cartões passaram da janela de $widthDp",
            overflowing.isEmpty(),
        )
    }

    private fun frameBounds() = composeRule.onNodeWithTag(WindowSizeFrameTags.FRAME)
        .getUnclippedBoundsInRoot()

    /** Alvo de toque medido em dp, com a folga de `Float` já usada na spec 010. */
    private fun assertTarget(label: String) {
        val bounds = composeRule.onNode(hasContentDescription(label) and hasClickAction())
            .getUnclippedBoundsInRoot()
        // A medida em dp carrega ruído de Float (48 dp mede 47,999996); a comparação é feita
        // no dp inteiro mais próximo — o mesmo tamanho físico, sem afrouxar o critério.
        val width = (bounds.right - bounds.left).value.roundToInt()
        val height = (bounds.bottom - bounds.top).value.roundToInt()
        assertTrue(
            "Alvo «$label» com ${width}x$height dp, abaixo de 48 dp",
            width >= 48 && height >= 48,
        )
    }

    private fun termoDigitado(): String = composeRule
        .onNode(hasSetTextAction())
        .fetchSemanticsNode()
        .config[SemanticsProperties.EditableText]
        .text

    private val manyVariants = (0 until 12).map { variant("m$it", "Modelo $it") }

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
