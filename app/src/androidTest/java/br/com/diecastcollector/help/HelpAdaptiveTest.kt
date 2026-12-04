package br.com.diecastcollector.help

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.DarkMode
import androidx.compose.ui.test.DeviceConfigurationOverride
import androidx.compose.ui.test.FontScale
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.ForcedSize
import androidx.compose.ui.test.then
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import br.com.diecastcollector.feature.help.HelpBlock
import br.com.diecastcollector.feature.help.HelpSection
import br.com.diecastcollector.feature.help.HelpTestTags
import br.com.diecastcollector.feature.help.HelpTopic
import br.com.diecastcollector.feature.help.HelpTopicContent
import br.com.diecastcollector.feature.help.HelpTopicUiState
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Capítulo em janelas, temas e fontes diferentes (T1042, V.10, SC-1010).
 *
 * O capítulo é renderizado isolado (sem Hilt) com `DeviceConfigurationOverride`: 360 dp
 * com fonte 200% no tema escuro e 900 dp no claro. Em nenhum caso um texto pode sair da
 * janela, e a tabela de quatro colunas vira pares rótulo/valor — sem rolagem horizontal.
 */
@RunWith(AndroidJUnit4::class)
class HelpAdaptiveTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun compactaComFonte200NaoCortaNemRolaNaHorizontal() {
        render(width = 360.dp, height = 640.dp, fontScale = 2f, dark = true)

        composeRule.onNodeWithText("21. Duplicados").assertExists()
        // A tabela fica adiante na rolagem: leva até ela e confere os pares rótulo/valor.
        composeRule.onNode(hasScrollToIndexAction())
            .performScrollToNode(hasText("1:64", substring = true))
        composeRule.onAllNodesWithText("Escala:", substring = true).fetchSemanticsNodes().let {
            assertTrue("tabela larga deveria virar pares rótulo/valor", it.isNotEmpty())
        }
        assertNothingOutsideWindow()
    }

    @Test
    fun expandidaMantemLarguraDeLeitura() {
        render(width = 900.dp, height = 800.dp, fontScale = 1f, dark = false)

        composeRule.onNodeWithText("21. Duplicados").assertExists()
        val root = composeRule.onRoot().fetchSemanticsNode().boundsInRoot
        val density = composeRule.density
        val paragraph = composeRule
            .onNodeWithText("Texto de apoio " + "para leitura confortável ".repeat(12).trim())
            .fetchSemanticsNode().boundsInRoot
        val width = with(density) { (paragraph.right - paragraph.left).toDp() }
        assertTrue("coluna de leitura passou de 720 dp: $width", width <= 720.dp)
        assertTrue(
            "conteúdo saiu da janela: ${paragraph.right} > ${root.right}",
            paragraph.right <= root.right + 0.5f,
        )
    }

    private fun render(width: androidx.compose.ui.unit.Dp, height: androidx.compose.ui.unit.Dp, fontScale: Float, dark: Boolean) {
        val overrides = DeviceConfigurationOverride.DarkMode(dark) then
            DeviceConfigurationOverride.FontScale(fontScale) then
            DeviceConfigurationOverride.ForcedSize(DpSize(width, height))

        composeRule.setContent {
            DeviceConfigurationOverride(overrides) {
                Box(Modifier.fillMaxSize()) {
                    HelpTopicContent(
                        state = state(),
                        onBack = {},
                        onOpenTopic = {},
                        onHome = {},
                        onSearch = {},
                        onRetry = {},
                    )
                }
            }
        }
        composeRule.waitForIdle()
    }

    @Test
    fun faixaEBarraEmFonte200NoTemaEscuroNaoSaemDaJanela() {
        render(width = 360.dp, height = 640.dp, fontScale = 2f, dark = true)

        composeRule.onNodeWithTag(HelpTestTags.POSITION).assertExists()
        composeRule.onNodeWithTag(HelpTestTags.PROGRESS).assertExists()
        composeRule.onNodeWithTag(HelpTestTags.PREVIOUS).assertExists()
        composeRule.onNodeWithTag(HelpTestTags.HOME).assertExists()
        composeRule.onNodeWithTag(HelpTestTags.NEXT).assertExists()

        val root = composeRule.onRoot().fetchSemanticsNode().boundsInRoot
        listOf(
            HelpTestTags.POSITION,
            HelpTestTags.PREVIOUS,
            HelpTestTags.HOME,
            HelpTestTags.NEXT,
        ).forEach { tag ->
            val bounds = composeRule.onNodeWithTag(tag).fetchSemanticsNode().boundsInRoot
            assertTrue(
                "«$tag» saiu da janela: $bounds (janela $root)",
                bounds.left >= root.left - 0.5f &&
                    bounds.right <= root.right + 0.5f &&
                    bounds.bottom <= root.bottom + 0.5f,
            )
        }
        assertNoHorizontalScroll()
        assertNothingOutsideWindow()
    }

    /** Com fonte 200%, nenhum trecho do capítulo pode virar uma faixa com rolagem lateral. */
    private fun assertNoHorizontalScroll() {
        val scrolling = composeRule.onAllNodes(
            SemanticsMatcher("tem rolagem horizontal") { node ->
                val range = node.config.getOrNull(SemanticsProperties.HorizontalScrollAxisRange)
                range != null && range.maxValue() > 0f
            },
        ).fetchSemanticsNodes()
        assertTrue("${scrolling.size} nó(s) com rolagem horizontal", scrolling.isEmpty())
    }

    private fun assertNothingOutsideWindow() {
        val root = composeRule.onRoot().fetchSemanticsNode().boundsInRoot
        val texts = composeRule
            .onAllNodes(
                SemanticsMatcher("tem texto") { node ->
                    node.config.contains(SemanticsProperties.Text)
                },
            )
            .fetchSemanticsNodes()
        texts.forEach { node ->
            val bounds = node.boundsInRoot
            val visible = bounds.bottom > root.top && bounds.top < root.bottom
            assertTrue(
                "texto fora da janela em ${bounds}: ${node.config}",
                bounds.left >= root.left - 0.5f &&
                    bounds.right <= root.right + 0.5f &&
                    (!visible || (bounds.top >= root.top - 0.5f && bounds.bottom <= root.bottom + 0.5f)),
            )
        }
    }

    private fun state(): HelpTopicUiState.Ready = HelpTopicUiState.Ready(
        topic = HelpTopic(
            id = "21-duplicados",
            number = 21,
            title = "Duplicados",
            anchor = "21-duplicados",
            groupId = "consulta",
            intro = listOf(
                HelpBlock.Paragraph(
                    id = "21#intro#0",
                    text = "Texto de apoio " + "para leitura confortável ".repeat(12).trim(),
                ),
            ),
            sections = listOf(
                HelpSection(
                    id = "tabela",
                    title = "Tabela",
                    anchor = "tabela",
                    blocks = listOf(
                        HelpBlock.Table(
                            id = "21#tabela#0",
                            header = listOf("Escala", "Ano", "Cor", "Série"),
                            rows = listOf(
                                listOf("1:64", "1998", "Prata", "Mainline com nome longo"),
                            ),
                        ),
                    ),
                ),
            ),
            figures = emptyList(),
            faq = emptyList(),
            elements = emptyList(),
        ),
        blockId = null,
        openAtStart = false,
        nextTopicId = null,
    )
}
