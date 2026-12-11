package br.com.diecastcollector.help

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotDisplayed
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.printToString
import androidx.test.ext.junit.runners.AndroidJUnit4
import br.com.diecastcollector.MainActivity
import br.com.diecastcollector.feature.help.HelpTestTags
import br.com.diecastcollector.testing.freshInstallRule
import org.junit.Rule
import org.junit.Test
import org.junit.rules.RuleChain
import org.junit.rules.TestRule
import org.junit.runner.RunWith

/**
 * Sumário hierárquico do leitor (T014, US1, SC-2001/SC-2002).
 *
 * Percorre o app de verdade: abre o capítulo 21 pelo índice da central, abre o sumário
 * pelo botão do topo, expande e recolhe grupo e capítulo, salta para uma seção do
 * capítulo atual e para outro capítulo. Em cada destino o painel fecha e o item atual
 * fica marcado como selecionado.
 */
@RunWith(AndroidJUnit4::class)
class HelpTocTest {

    private val composeRule = createAndroidComposeRule<MainActivity>()

    private val freshInstall = freshInstallRule()

    @get:Rule
    val rules: TestRule = RuleChain.outerRule(freshInstall).around(composeRule)

    @Test
    fun abreEFechaOSumarioComOCapituloAtualDestacado() {
        openDuplicadosChapter()

        composeRule.onNodeWithTag(HelpTestTags.TOC_ACTION).performClick()
        assertTocOpen()
        composeRule.onNodeWithText("Sumário").assertIsDisplayed()

        // O capítulo aberto é o item selecionado; o grupo dele está expandido.
        tocList().performScrollToNode(hasTestTag(HelpTestTags.group("consulta")))
        composeRule.onNodeWithTag(HelpTestTags.group("consulta")).assert(
            SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "Expandido"),
        )
        tocList().performScrollToNode(hasTestTag(HelpTestTags.topic("21-duplicados")))
        composeRule.onNodeWithTag(HelpTestTags.topic("21-duplicados")).assert(
            SemanticsMatcher.expectValue(SemanticsProperties.Selected, true),
        )

        composeRule.onNodeWithContentDescription("Fechar sumário").performClick()
        assertTocClosed()
        // Fechado o painel, o capítulo escolhido continua na tela. (A faixa mostra a
        // posição na ordem de leitura: sem o capítulo 7, o 21 é o vigésimo.)
        composeRule.onAllNodesWithText("21. Duplicados").fetchSemanticsNodes().let { nodes ->
            check(nodes.isNotEmpty()) { "o leitor não voltou a mostrar o capítulo" }
        }
    }

    @Test
    fun recolheEReabreGrupoECapitulo() {
        openDuplicadosChapter()
        composeRule.onNodeWithTag(HelpTestTags.TOC_ACTION).performClick()
        assertTocOpen()

        tocList().performScrollToNode(hasTestTag(HelpTestTags.group("consulta")))
        composeRule.onNodeWithTag(HelpTestTags.group("consulta")).performClick()
        composeRule.onNodeWithTag(HelpTestTags.group("consulta")).assert(
            SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "Recolhido"),
        )
        composeRule.onAllNodesWithTag(HelpTestTags.topic("21-duplicados")).assertCountEquals(0)

        composeRule.onNodeWithTag(HelpTestTags.group("consulta")).performClick()
        tocList().performScrollToNode(hasTestTag(HelpTestTags.topic("21-duplicados")))

        // As seções só existem no sumário com o capítulo expandido — o atual começa aberto.
        tocList().performScrollToNode(hasTestTag(HelpTestTags.section("21-duplicados", "finalidade")))
        composeRule.onNodeWithTag(HelpTestTags.section("21-duplicados", "finalidade")).assertExists()

        // O botão de expandir do próprio capítulo, não o dos grupos (que também recolhem).
        chapterToggle("Recolher").performClick()
        composeRule.onAllNodesWithTag(HelpTestTags.section("21-duplicados", "finalidade"))
            .assertCountEquals(0)
        composeRule.onAllNodesWithTag(HelpTestTags.topic("21-duplicados")).assertCountEquals(1)

        chapterToggle("Expandir").performClick()
        tocList().performScrollToNode(hasTestTag(HelpTestTags.section("21-duplicados", "finalidade")))
        composeRule.onNodeWithTag(HelpTestTags.section("21-duplicados", "finalidade")).assertExists()
    }

    @Test
    fun selecionarSecaoDoCapituloAtualFechaOPainelERolaAteEla() {
        openDuplicadosChapter()
        composeRule.onNodeWithTag(HelpTestTags.TOC_ACTION).performClick()
        assertTocOpen()

        tocList().performScrollToNode(hasTestTag(HelpTestTags.section("21-duplicados", "utilizar")))
        composeRule.onNodeWithTag(HelpTestTags.section("21-duplicados", "utilizar")).performClick()

        assertTocClosed()
        waitForText("Como utilizar")
        composeRule.onNodeWithText("Como utilizar").assertIsDisplayed()
        composeRule.onAllNodesWithText("Seção atual: Como utilizar").fetchSemanticsNodes().let { nodes ->
            check(nodes.isNotEmpty()) { "a faixa de posição não aponta a seção escolhida" }
        }

        // Reabrir o sumário mostra a seção escolhida como a atual.
        composeRule.onNodeWithTag(HelpTestTags.TOC_ACTION).performClick()
        assertTocOpen()
        tocList().performScrollToNode(hasTestTag(HelpTestTags.section("21-duplicados", "utilizar")))
        composeRule.onNodeWithTag(HelpTestTags.section("21-duplicados", "utilizar")).assert(
            SemanticsMatcher.expectValue(SemanticsProperties.Selected, true),
        )
    }

    @Test
    fun selecionarOutroCapituloAbreOCapituloEFechaOPainel() {
        openDuplicadosChapter()
        composeRule.onNodeWithTag(HelpTestTags.TOC_ACTION).performClick()
        assertTocOpen()

        tocList().performScrollToNode(hasTestTag(HelpTestTags.topic("01-navegacao-principal")))
        composeRule.onNodeWithTag(HelpTestTags.topic("01-navegacao-principal")).performClick()

        assertTocClosed()
        waitForText("Navegação principal")
        composeRule.onAllNodesWithText("Navegação principal").fetchSemanticsNodes().let { nodes ->
            check(nodes.isNotEmpty()) { "o capítulo escolhido no sumário não abriu" }
        }
        composeRule.onAllNodesWithText("Capítulo 1 de", substring = true).fetchSemanticsNodes()
            .let { nodes ->
                check(nodes.isNotEmpty()) { "a faixa de posição não voltou ao primeiro capítulo" }
            }
    }

    /** Abre a central, o capítulo 21 e garante que a seta «Voltar» não foi tocada. */
    private fun openDuplicadosChapter() {
        composeRule.onNodeWithText("Ajustes").performClick()
        waitForText("Ajuda e Manual")
        composeRule.onNodeWithText("Ajuda e Manual").performScrollTo().performClick()
        waitForText("Manual completo")
        composeRule.onNode(hasScrollToIndexAction())
            .performScrollToNode(hasText("21. Duplicados"))
        composeRule.onNodeWithText("21. Duplicados").performClick()
        // A tag do sumário só existe no leitor: confirma que o capítulo abriu.
        composeRule.waitUntil(timeoutMillis = TIMEOUT_MS) {
            composeRule.onAllNodesWithTag(HelpTestTags.TOC_ACTION)
                .fetchSemanticsNodes().isNotEmpty()
        }
    }

    /** Alterna o capítulo 21 pelas seções, sem acertar o botão de um grupo do sumário. */
    private fun chapterToggle(label: String) = composeRule.onNode(
        hasContentDescription(label) and hasClickAction() and
            hasAnyAncestor(hasTestTag(HelpTestTags.topic("21-duplicados"))),
    )

    /** Lista do próprio painel: distingue a rolagem do sumário da rolagem do capítulo. */
    private fun tocList() = composeRule.onNode(
        hasScrollToIndexAction() and hasAnyAncestor(hasTestTag(HelpTestTags.TOC_PANEL)),
    )

    private fun assertTocOpen() {
        composeRule.onNodeWithTag(HelpTestTags.TOC_PANEL).assertIsDisplayed()
    }

    /**
     * A gaveta compacta continua composta por baixo do leitor; fechada, não pode estar
     * visível. O painel lateral da classe média só existe quando é aberto.
     */
    private fun assertTocClosed() {
        val panels = composeRule.onAllNodesWithTag(HelpTestTags.TOC_PANEL).fetchSemanticsNodes()
        if (panels.isNotEmpty()) {
            composeRule.onNodeWithTag(HelpTestTags.TOC_PANEL).assertIsNotDisplayed()
        }
    }

    private fun waitForText(text: String) {
        try {
            composeRule.waitUntil(timeoutMillis = TIMEOUT_MS) {
                composeRule.onAllNodesWithText(text, substring = true)
                    .fetchSemanticsNodes().isNotEmpty()
            }
        } catch (timeout: androidx.compose.ui.test.ComposeTimeoutException) {
            throw AssertionError(
                "texto «$text» não apareceu. Árvore:\n" +
                    composeRule.onRoot().printToString(maxDepth = 12),
                timeout,
            )
        }
    }

    private companion object {
        const val TIMEOUT_MS = 10_000L
    }
}
