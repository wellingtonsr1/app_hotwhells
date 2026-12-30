package br.com.diecastcollector.help

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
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
 * Ajuda rápida, FAQ e histórico no app (T1040, FR-1008, FR-1009, FR-1012).
 *
 * O texto exibido é sempre o do pacote gerado — os trechos conferidos aqui existem em
 * `docs/manual/MANUAL_USUARIO_COMPLETO.md` e chegam ao app só pela geração.
 */
@RunWith(AndroidJUnit4::class)
class HelpQuickHelpTest {

    private val composeRule = createAndroidComposeRule<MainActivity>()

    private val freshInstall = freshInstallRule()

    @get:Rule
    val rules: TestRule = RuleChain.outerRule(freshInstall).around(composeRule)

    @Test
    fun ajudaRapidaDoFabricanteMostraRegraEPreservaOValor() {
        composeRule.onNodeWithText("Catálogo").performClick()
        waitForText("Nenhuma miniatura ainda")
        composeRule.onNodeWithText("+ Mini").performClick()
        waitForText("Nova miniatura")

        composeRule.onAllNodes(hasSetTextAction())[0].performTextInput("Hot Wheels")

        composeRule.onNodeWithContentDescription("Ajuda sobre Fabricante").performClick()
        // Regra publicada no capítulo 8 para `create-manufacturer`.
        waitForText("limitados a 120 caracteres")

        composeRule.onNodeWithText("Fechar").performClick()
        waitForText("Fabricante")
        check(composeRule.onAllNodesWithText("Hot Wheels").fetchSemanticsNodes().isNotEmpty()) {
            "o valor digitado se perdeu ao abrir e fechar a ajuda do campo"
        }
    }

    @Test
    fun faqAgrupaPeloIndiceEAbreOCapitulo() {
        openHelpHub()
        composeRule.onNodeWithText("Perguntas frequentes").performClick()

        // Agrupado pelo índice: o primeiro grupo do manual com problemas aparece antes
        // de qualquer item de outro grupo (FR-1009).
        waitForText("A barra desapareceu")
        composeRule.onNodeWithText("Introdução e primeiros passos").assertIsDisplayed()
        composeRule.onNodeWithText("A barra desapareceu", substring = true).performClick()

        waitForText("Navegação principal")
    }

    @Test
    fun historicoGuardaOUltimoCapituloAberto() {
        openHelpHub()
        // O índice cresce com o histórico de execuções anteriores: rola a lista até o
        // capítulo, em vez de supor que ele já está composto na tela.
        composeRule.onNode(hasScrollToIndexAction())
            .performScrollToNode(hasText("8. Cadastro inicial"))
        composeRule.onNodeWithText("8. Cadastro inicial").performClick()
        waitForText("Cadastro inicial")

        composeRule.onNodeWithContentDescription("Voltar").performClick()
        // A central volta na posição em que estava; o histórico fica no topo do índice.
        composeRule.onNode(hasScrollToIndexAction()).performScrollToIndex(0)
        waitForText("Continuar de onde parei")

        composeRule.onNodeWithTag(HelpTestTags.CONTINUE_READING)
            .performScrollTo()
            .performClick()
        // Capítulo 8 retomado pela posição salva (a legenda só existe no capítulo).
        waitForText("Figura 8.1")
    }

    @Test
    fun historicoMostraDoisTopicosNaOrdemELimpa() {
        openHelpHub()
        // O histórico vive no app, não no teste: classes anteriores da suíte podem ter
        // deixado leituras. A ordem só é verificável partindo de uma lista vazia.
        clearHistoryIfPresent()

        openIndexTopic("8. Cadastro inicial", "Cadastro inicial")
        composeRule.onNodeWithContentDescription("Voltar").performClick()
        composeRule.onNode(hasScrollToIndexAction()).performScrollToIndex(0)

        openIndexTopic(
            "9. Formulário de variante e primeiro exemplar",
            "Formulário de variante e primeiro exemplar",
        )
        composeRule.onNodeWithContentDescription("Voltar").performClick()
        composeRule.onNode(hasScrollToIndexAction()).performScrollToIndex(0)
        waitForText("Continuar de onde parei")
        // A central relê o histórico ao voltar: espera a leitura anterior aparecer.
        waitForText("Cadastro inicial")

        // Mais recente primeiro: a retomada do capítulo 9 ficou acima do capítulo 8.
        val recent = composeRule
            .onNodeWithTag(HelpTestTags.CONTINUE_READING)
            .fetchSemanticsNode().boundsInRoot.top
        val older = composeRule
            .onNodeWithText("Cadastro inicial")
            .fetchSemanticsNode().boundsInRoot.top
        check(recent < older) { "histórico fora de ordem: recente=$recent, antigo=$older" }

        // Limpar pede confirmação e esvazia a seção.
        composeRule.onNodeWithText("Limpar histórico").performClick()
        waitForText("Limpar o histórico de leitura?")
        composeRule.onAllNodesWithText("Limpar histórico").onLast().performClick()
        composeRule.waitUntil(timeoutMillis = TIMEOUT_MS) {
            composeRule.onAllNodesWithText("Continuar de onde parei").fetchSemanticsNodes().isEmpty()
        }
    }

    private fun clearHistoryIfPresent() {
        composeRule.waitForIdle()
        if (composeRule.onAllNodesWithText("Continuar de onde parei").fetchSemanticsNodes().isEmpty()) {
            return
        }
        composeRule.onNode(hasScrollToIndexAction()).performScrollToIndex(0)
        composeRule.onNodeWithText("Limpar histórico").performClick()
        waitForText("Limpar o histórico de leitura?")
        composeRule.onAllNodesWithText("Limpar histórico").onLast().performClick()
        composeRule.waitUntil(timeoutMillis = TIMEOUT_MS) {
            composeRule.onAllNodesWithText("Continuar de onde parei").fetchSemanticsNodes().isEmpty()
        }
    }

    private fun openIndexTopic(label: String, title: String) {
        composeRule.onNode(hasScrollToIndexAction()).performScrollToNode(hasText(label))
        composeRule.onNodeWithText(label).performClick()
        waitForText(title)
    }

    private fun openHelpHub() {
        composeRule.onNodeWithText("Ajustes").performClick()
        waitForText("Ajuda e Manual")
        composeRule.onNodeWithText("Ajuda e Manual").performScrollTo().performClick()
        waitForText("Manual completo")
    }

    private fun waitForText(text: String) {
        try {
            composeRule.waitUntil(timeoutMillis = TIMEOUT_MS) {
                composeRule.onAllNodesWithText(text, substring = true).fetchSemanticsNodes().isNotEmpty()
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
