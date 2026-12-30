package br.com.diecastcollector.help

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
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
 * Retomada da leitura (T048, US4, SC-2008).
 *
 * A posição gravada ao abrir o capítulo por uma seção vira «Continuar leitura» na central,
 * com capítulo e seção; sobrevive à recriação da activity, abre na seção (e não no bloco),
 * não duplica a entrada e desaparece quando o histórico é limpo.
 *
 * A central é uma lista com reciclagem: o item «Continuar leitura» fica no topo e só entra
 * na semântica quando a lista rola até ele — por isso a busca é feita rolando, não apenas
 * esperando o texto aparecer.
 */
@RunWith(AndroidJUnit4::class)
class HelpLastPositionTest {

    private val composeRule = createAndroidComposeRule<MainActivity>()

    private val freshInstall = freshInstallRule()

    @get:Rule
    val rules: TestRule = RuleChain.outerRule(freshInstall).around(composeRule)

    @Test
    fun continuarLeituraAbreNaSecaoGravada() {
        openHelpHubWithCleanHistory()
        openSectionComoUtilizar()
        composeRule.onNodeWithContentDescription("Voltar").performClick()

        scrollToContinueReading()
        composeRule.onNodeWithText("21. Duplicados · Como utilizar").assertExists()

        composeRule.onNodeWithTag(HelpTestTags.CONTINUE_READING).performClick()
        // A faixa de posição é o sinal único da seção: o título «Como utilizar» também
        // aparece no sumário fechado, que continua composto fora da tela.
        waitForText("Seção atual: Como utilizar")
    }

    @Test
    fun continuarLeituraSobreviveARecriacaoDaActivity() {
        openHelpHubWithCleanHistory()
        openSectionComoUtilizar()
        composeRule.onNodeWithContentDescription("Voltar").performClick()
        scrollToContinueReading()

        composeRule.activityRule.scenario.recreate()
        ensureHelpHub()

        scrollToContinueReading()
        composeRule.onNodeWithText("21. Duplicados · Como utilizar").assertExists()
    }

    @Test
    fun reabrirOCapituloNaoDuplicaAContinuacao() {
        openHelpHubWithCleanHistory()
        openSectionComoUtilizar()
        composeRule.onNodeWithContentDescription("Voltar").performClick()
        scrollToContinueReading()

        // Abrir o mesmo capítulo de novo (pelo item «Continuar leitura») e voltar.
        // Espera o cartão mostrar a seção salva antes de tocar: a central relê o histórico.
        waitForText("21. Duplicados · Como utilizar")
        composeRule.onNodeWithTag(HelpTestTags.CONTINUE_READING).performClick()
        waitForText("Seção atual: Como utilizar")
        composeRule.onNodeWithContentDescription("Voltar").performClick()
        scrollToContinueReading()

        composeRule.onAllNodesWithText("21. Duplicados · Como utilizar").assertCountEquals(1)
        composeRule.onAllNodesWithTag(HelpTestTags.CONTINUE_READING).assertCountEquals(1)
    }

    @Test
    fun ultimasLeiturasSoAparecemComLeiturasAnteriores() {
        openHelpHubWithCleanHistory()
        composeRule.onAllNodesWithText("Últimas leituras").assertCountEquals(0)

        // Só o capítulo atual: a central mostra «Continuar leitura», sem leituras anteriores.
        openChapter("1. Navegação principal")
        composeRule.onNodeWithContentDescription("Voltar").performClick()
        scrollToContinueReading()
        composeRule.onAllNodesWithText("Últimas leituras").assertCountEquals(0)

        // Um segundo capítulo deixa o primeiro como leitura anterior e liga o rótulo.
        openChapter("2. Antes de começar")
        composeRule.onNodeWithContentDescription("Voltar").performClick()
        composeRule.onNode(hasScrollToIndexAction())
            .performScrollToNode(hasText("Últimas leituras"))
        composeRule.onNodeWithText("Últimas leituras").assertExists()
    }

    @Test
    fun limparHistoricoRemoveAContinuacao() {
        openHelpHubWithCleanHistory()
        openSectionComoUtilizar()
        composeRule.onNodeWithContentDescription("Voltar").performClick()
        scrollToContinueReading()

        scrollToText("Limpar histórico")
        composeRule.onNode(hasText("Limpar histórico") and hasClickAction()).performClick()
        waitForText("Limpar o histórico de leitura?")
        confirmClearHistory()

        composeRule.waitUntil(timeoutMillis = TIMEOUT_MS) {
            composeRule.onAllNodesWithTag(HelpTestTags.CONTINUE_READING)
                .fetchSemanticsNodes().isEmpty()
        }
        composeRule.onAllNodesWithText("21. Duplicados · Como utilizar").assertCountEquals(0)
        composeRule.onAllNodesWithText("Últimas leituras").assertCountEquals(0)
    }

    /** Abre o capítulo 21 pelo índice e salta para a seção pelo sumário do leitor. */
    private fun openSectionComoUtilizar() {
        scrollToText("21. Duplicados")
        composeRule.onNodeWithText("21. Duplicados").performClick()
        // A tag do sumário só existe no leitor: confirma que o capítulo abriu.
        composeRule.waitUntil(timeoutMillis = TIMEOUT_MS) {
            composeRule.onAllNodesWithTag(HelpTestTags.TOC_ACTION)
                .fetchSemanticsNodes().isNotEmpty()
        }

        composeRule.onNodeWithTag(HelpTestTags.TOC_ACTION).performClick()
        composeRule.onAllNodesWithTag(HelpTestTags.TOC_PANEL).fetchSemanticsNodes().let { panels ->
            check(panels.isNotEmpty()) { "o sumário não abriu" }
        }
        // O capítulo atual já começa expandido no sumário: a seção está na lista.
        composeRule.onNode(
            hasScrollToIndexAction() and hasAnyAncestor(hasTestTag(HelpTestTags.TOC_PANEL)),
        ).performScrollToNode(hasTestTag(HelpTestTags.section("21-duplicados", "utilizar")))
        composeRule.onNodeWithTag(HelpTestTags.section("21-duplicados", "utilizar"))
            .performClick()
        waitForText("Seção atual: Como utilizar")
    }

    /** Abre pelo índice uma entrada numerada da central e confirma que o leitor abriu. */
    private fun openChapter(indexEntry: String) {
        scrollToText(indexEntry)
        composeRule.onNodeWithText(indexEntry).performClick()
        composeRule.waitUntil(timeoutMillis = TIMEOUT_MS) {
            composeRule.onAllNodesWithTag(HelpTestTags.TOC_ACTION)
                .fetchSemanticsNodes().isNotEmpty()
        }
    }

    private fun scrollToContinueReading() {
        composeRule.onNode(hasScrollToIndexAction())
            .performScrollToNode(hasText("Continuar leitura"))
        composeRule.onNodeWithTag(HelpTestTags.CONTINUE_READING).assertExists()
    }

    private fun scrollToText(text: String) {
        composeRule.onNode(hasScrollToIndexAction())
            .performScrollToNode(hasText(text))
    }

    private fun openHelpHubWithCleanHistory() {
        openHelpHub()
        clearHistoryIfPresent()
    }

    private fun clearHistoryIfPresent() {
        val clear = composeRule.onAllNodes(hasText("Limpar histórico") and hasClickAction())
            .fetchSemanticsNodes()
        if (clear.isNotEmpty()) {
            composeRule.onNode(hasText("Limpar histórico") and hasClickAction()).performClick()
            waitForText("Limpar o histórico de leitura?")
            confirmClearHistory()
            composeRule.waitUntil(timeoutMillis = TIMEOUT_MS) {
                composeRule.onAllNodesWithTag(HelpTestTags.CONTINUE_READING)
                    .fetchSemanticsNodes().isEmpty()
            }
        }
    }

    /** O diálogo repete o rótulo do botão de limpar; o último da árvore é o de confirmar. */
    private fun confirmClearHistory() {
        val buttons = composeRule.onAllNodes(hasText("Limpar histórico") and hasClickAction())
        val count = buttons.fetchSemanticsNodes().size
        check(count >= 2) { "o diálogo de confirmação não apareceu" }
        buttons[count - 1].performClick()
    }

    private fun openHelpHub() {
        composeRule.onNodeWithText("Ajustes").performClick()
        waitForText("Ajuda e Manual")
        composeRule.onNodeWithText("Ajuda e Manual").performScrollTo().performClick()
        waitForText("Manual completo")
    }

    /** Depois de recriar a activity, a central pode voltar ou o app pode abrir nos Ajustes. */
    private fun ensureHelpHub() {
        val restored = runCatching {
            composeRule.waitUntil(timeoutMillis = SHORT_TIMEOUT_MS) {
                composeRule.onAllNodesWithText("Manual completo").fetchSemanticsNodes().isNotEmpty()
            }
        }.isSuccess
        if (!restored) {
            openHelpHub()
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
        const val SHORT_TIMEOUT_MS = 3_000L
    }
}
