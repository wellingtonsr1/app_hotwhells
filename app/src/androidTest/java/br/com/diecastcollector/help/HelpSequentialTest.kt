package br.com.diecastcollector.help

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasScrollToIndexAction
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
 * Navegação sequencial fixa (T033, US3, SC-2003/SC-2004).
 *
 * «Anterior» desabilitado no primeiro capítulo, «Próximo» desabilitado no último,
 * «Início» em um toque e troca repetida de capítulo sem empilhar rotas: depois de dois
 * toques em «Próximo», uma única volta chega à central.
 */
@RunWith(AndroidJUnit4::class)
class HelpSequentialTest {

    private val composeRule = createAndroidComposeRule<MainActivity>()

    private val freshInstall = freshInstallRule()

    @get:Rule
    val rules: TestRule = RuleChain.outerRule(freshInstall).around(composeRule)

    @Test
    fun primeiroCapituloNaoTemAnteriorEInicioVoltaACentral() {
        openFullManual()

        composeRule.onNodeWithTag(HelpTestTags.PREVIOUS).assertIsNotEnabled()
        composeRule.onNodeWithTag(HelpTestTags.HOME).assertIsEnabled()
        composeRule.onNodeWithTag(HelpTestTags.NEXT).assertIsEnabled()
        composeRule.onAllNodesWithText("Capítulo 1 de", substring = true).fetchSemanticsNodes()
            .let { nodes ->
                check(nodes.isNotEmpty()) { "a faixa de posição não identificou o primeiro capítulo" }
            }

        composeRule.onNodeWithTag(HelpTestTags.HOME).performClick()
        waitForText("Manual completo")
        composeRule.onAllNodesWithTag(HelpTestTags.HOME).assertCountEquals(0)
    }

    @Test
    fun ultimoCapituloNaoTemProximo() {
        openHelpHub()
        composeRule.onNode(hasScrollToIndexAction())
            .performScrollToNode(hasText("36. Tela do modelo"))
        composeRule.onNodeWithText("36. Tela do modelo").performClick()
        waitForText("Capítulo 35 de 35", substring = true)

        composeRule.onNodeWithTag(HelpTestTags.NEXT).assertIsNotEnabled()
        composeRule.onNodeWithTag(HelpTestTags.PREVIOUS).assertIsEnabled()
        composeRule.onNodeWithTag(HelpTestTags.HOME).assertIsEnabled()
    }

    @Test
    fun avancaRetrocedeEToqueDuploNaoEmpilhaCapitulos() {
        openFullManual()

        tapChapter(HelpTestTags.NEXT, "2. Antes de começar")
        tapChapter(HelpTestTags.PREVIOUS, "1. Navegação principal")

        // Dois toques seguidos em «Próximo» trocam o capítulo no lugar (FR-2012).
        tapChapter(HelpTestTags.NEXT, "2. Antes de começar")
        tapChapter(HelpTestTags.NEXT, "3. Primeiros passos")

        composeRule.onNodeWithContentDescription("Voltar").performClick()
        waitForText("Manual completo")
        composeRule.onAllNodesWithTag(HelpTestTags.PREVIOUS).assertCountEquals(0)
        composeRule.onAllNodesWithTag(HelpTestTags.NEXT).assertCountEquals(0)
    }

    /**
     * Toca o controle e espera o capítulo novo entrar e a transição terminar.
     *
     * A posição na faixa não serve de identificador aqui: ela conta a ordem de leitura
     * (o manual não tem capítulo 7), então o capítulo 22 é o 21º.
     */
    private fun tapChapter(tag: String, title: String) {
        composeRule.onNodeWithTag(tag).performClick()
        waitForText(title)
        composeRule.waitUntil(timeoutMillis = TIMEOUT_MS) {
            composeRule.onAllNodesWithTag(HelpTestTags.NEXT).fetchSemanticsNodes().size == 1
        }
        composeRule.onAllNodesWithText(title).fetchSemanticsNodes().let { nodes ->
            check(nodes.isNotEmpty()) { "o capítulo «$title» não abriu" }
        }
    }

    private fun openFullManual() {
        openHelpHub()
        composeRule.onNode(hasScrollToIndexAction())
            .performScrollToNode(hasText("Manual completo"))
        composeRule.onNodeWithText("Manual completo").performScrollTo().performClick()
        waitForText("Capítulo 1 de", substring = true)
    }

    private fun openHelpHub() {
        composeRule.onNodeWithText("Ajustes").performClick()
        waitForText("Ajuda e Manual")
        composeRule.onNodeWithText("Ajuda e Manual").performScrollTo().performClick()
        waitForText("Manual completo")
    }

    private fun waitForText(text: String, substring: Boolean = false) {
        try {
            composeRule.waitUntil(timeoutMillis = TIMEOUT_MS) {
                composeRule.onAllNodesWithText(text, substring = substring)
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
