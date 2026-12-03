package br.com.diecastcollector.help

import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.printToString
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import br.com.diecastcollector.MainActivity
import br.com.diecastcollector.testing.freshInstallRule
import org.junit.Rule
import org.junit.Test
import org.junit.rules.RuleChain
import org.junit.rules.TestRule
import org.junit.runner.RunWith

/**
 * Pesquisa no manual em execução real (T1029, US2).
 *
 * Prova o caminho completo: digitar sem confirmar, refinar a cada tecla, abrir o resultado
 * no capítulo, ver a mensagem própria de nenhum resultado e alcançar a pesquisa de dentro
 * de um capítulo, com o campo já focado (FR-1006, FR-1021–FR-1025).
 */
@RunWith(AndroidJUnit4::class)
class HelpSearchTest {

    private val composeRule = createAndroidComposeRule<MainActivity>()

    private val freshInstall = freshInstallRule()

    @get:Rule
    val rules: TestRule = RuleChain.outerRule(freshInstall).around(composeRule)

    @Test
    fun pesquisaAbreOCapituloDoTrecho() {
        openHelp()

        // 1. O primeiro caractere já mostra resultados, sem Enter nem botão (FR-1021).
        composeRule.onNode(hasSetTextAction()).performTextInput("f")
        waitForResults()
        // TalkBack: a contagem é uma região dinâmica e é anunciada quando muda (FR-1040).
        composeRule.onNode(hasText("resultado(s)", substring = true))
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Polite))

        // 2. Refina a cada caractere: «frete» leva ao capítulo 15 (FR-1022).
        composeRule.onNode(hasSetTextAction()).performTextInput("rete")
        waitForResult("15. Detalhe do exemplar")

        // 3. Tocar no resultado abre o capítulo (FR-1024, SC-1008).
        composeRule.onAllNodesWithText("15. Detalhe do exemplar")[0].performClick()
        waitForText("Detalhe do exemplar")
        composeRule.onNodeWithContentDescription("Voltar ao índice").performClick()

        // 4. Termo sem correspondência tem mensagem própria e o termo continua visível
        // (FR-1025); limpar volta ao índice.
        composeRule.onNode(hasSetTextAction()).performTextClearance()
        composeRule.onNode(hasSetTextAction()).performTextInput("zzzzzzzz")
        waitForText("Nenhum resultado")
        composeRule.onNodeWithText("Limpar").performClick()
        waitForText("Manual completo")
    }

    @Test
    fun caixaAltaEncontraOMesmoCapitulo() {
        openHelp()

        // FR-1022/SC-1006: caixa e acento não mudam o conjunto de resultados.
        composeRule.onNode(hasSetTextAction()).performTextInput("FRETE")
        waitForResult("15. Detalhe do exemplar")
    }

    @Test
    fun pesquisaDoCapituloAbreOCampoFocado() {
        openHelp()

        // Abre um capítulo pelo índice.
        composeRule.onNode(hasScrollAction()).performScrollToNode(
            hasText("29. Backup e restauração"),
        )
        composeRule.onNodeWithText("29. Backup e restauração").performClick()
        waitForText("29. Backup e restauração")

        // FR-1006: a ação de pesquisa da barra superior abre a central com o campo focado,
        // mantendo o capítulo na pilha para a volta.
        composeRule.onNodeWithContentDescription("Pesquisar no manual").performClick()
        waitForText("Manual completo")
        composeRule.waitUntil(timeoutMillis = TIMEOUT_MS) {
            composeRule.onAllNodesWithText("Pesquisar no manual").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNode(hasSetTextAction()).assertIsFocused()
    }

    private fun waitForResults() {
        waitForText("resultado(s)", substring = true)
    }

    /**
     * Espera o resultado desta consulta — não a contagem, que permanece a anterior durante
     * o debounce de 150 ms (FR-1028) — e rola até ele.
     */
    private fun waitForResult(title: String) {
        composeRule.waitUntil(timeoutMillis = TIMEOUT_MS) {
            composeRule.onAllNodesWithText(title).fetchSemanticsNodes().isNotEmpty()
        }
        // Um tópico pode aparecer em mais de um trecho: basta o primeiro estar visível.
        composeRule.onAllNodesWithText(title)[0].performScrollTo().assertIsDisplayed()
    }

    private fun openHelp() {
        composeRule.onNodeWithText("Ajustes").performClick()
        waitForText("Sobre o app")
        composeRule.onNodeWithText("Ajuda e Manual").performScrollTo().performClick()
        waitForText("Manual completo")
    }

    private fun waitForText(text: String, substring: Boolean = false) {
        try {
            composeRule.waitUntil(timeoutMillis = TIMEOUT_MS) {
                composeRule.onAllNodesWithText(text, substring = substring)
                    .fetchSemanticsNodes()
                    .isNotEmpty()
            }
        } catch (timeout: androidx.compose.ui.test.ComposeTimeoutException) {
            throw AssertionError(
                "texto «$text» não apareceu. Árvore:\n" +
                    composeRule.onRoot().printToString(maxDepth = 14),
                timeout,
            )
        }
    }

    private companion object {
        const val TIMEOUT_MS = 10_000L
    }
}
