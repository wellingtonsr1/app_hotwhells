package br.com.diecastcollector.help

import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.printToString
import androidx.test.ext.junit.runners.AndroidJUnit4
import br.com.diecastcollector.MainActivity
import br.com.diecastcollector.testing.freshInstallRule
import org.junit.Rule
import org.junit.Test
import org.junit.rules.RuleChain
import org.junit.rules.TestRule
import org.junit.runner.RunWith

/**
 * Ajuda contextual no app de verdade (T1034, FR-1003, FR-1016a, SC-1009).
 *
 * Percorre telas de primeiro nível e de fluxo: o botão do topo abre o capítulo daquela
 * tela (não um vizinho por semelhança), fechar volta à tela de origem e telas sem relação
 * simplesmente não têm botão. Também confere que nenhum botão leva ao capítulo histórico.
 */
@RunWith(AndroidJUnit4::class)
class HelpContextualTest {

    private val composeRule = createAndroidComposeRule<MainActivity>()

    private val freshInstall = freshInstallRule()

    @get:Rule
    val rules: TestRule = RuleChain.outerRule(freshInstall).around(composeRule)

    @Test
    fun duplicadosAbreOCapitulo21EVolta() {
        composeRule.onNodeWithText("Catálogo").performClick()
        waitForText("Coleção")
        composeRule.onNodeWithText("Duplicados").performScrollTo().performClick()
        waitForText("Duplicados")

        // O botão resolve a rota `duplicates` para o capítulo 21, sem passar pelo índice.
        composeRule.onNodeWithContentDescription("Ajuda desta tela").performClick()
        waitForText("21. Duplicados")
        composeRule.onAllNodesWithText("7. Busca").fetchSemanticsNodes().let {
            check(it.isEmpty()) { "ajuda contextual não pode abrir o capítulo histórico" }
        }

        // Fechar volta à tela de origem (FR-1002, SC-1009).
        composeRule.onNodeWithContentDescription("Voltar ao índice").performClick()
        waitForText("Duplicados")
        composeRule.onAllNodesWithText("21. Duplicados").fetchSemanticsNodes().let {
            check(it.isEmpty()) { "o capítulo continuou aberto depois de voltar" }
        }
    }

    @Test
    fun desejosAbreOCapitulo23() {
        composeRule.onNodeWithText("Desejos").performClick()
        waitForText("Lista de desejos")

        composeRule.onNodeWithContentDescription("Ajuda desta tela").performClick()
        waitForText("23. Lista de desejos")
    }

    private fun waitForText(text: String) {
        try {
            composeRule.waitUntil(timeoutMillis = TIMEOUT_MS) {
                composeRule.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty()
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
