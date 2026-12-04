package br.com.diecastcollector.help

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.printToString
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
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
 * Central de ajuda no app de verdade (T1025, US1).
 *
 * Percorre o caminho do usuário: Ajustes → «Ajuda e Manual» → índice por grupos → capítulo
 * 29 → volta ao índice → leitura sequencial → rodapé com as três versões. Confere também
 * que o capítulo histórico da Busca não aparece. Sem `Thread.sleep` e sem rede: tudo o que
 * a tela mostra vem do pacote instalado.
 */
@RunWith(AndroidJUnit4::class)
class HelpHubTest {

    private val composeRule = createAndroidComposeRule<MainActivity>()

    private val freshInstall = freshInstallRule()

    @get:Rule
    val rules: TestRule = RuleChain.outerRule(freshInstall).around(composeRule)

    @Test
    fun abrePorAjustesLeCapituloEVoltaAoIndice() {
        // 1. Ajustes → «Ajuda e Manual» (FR-1001). Nenhuma aba nova é usada.
        composeRule.onNodeWithText("Ajustes").performClick()
        waitForText("Sobre o app")
        composeRule.onNodeWithText("Ajuda e Manual").performScrollTo().performClick()

        // 2. O índice abre por grupos, sem a Busca histórica (FR-1005, FR-1013).
        // O grupo pode ficar abaixo da dobra quando há «Continuar leitura» de outra
        // execução: a lista é preguiçosa, então rolar até ele antes de conferir.
        composeRule.onNode(hasScrollAction()).performScrollToNode(hasText("Acervo"))
        waitForText("Acervo")
        composeRule.onAllNodesWithText("7. Busca").assertCountEquals(0)

        // 3. Capítulo 29, aberto pelo índice.
        composeRule.onNode(hasScrollAction()).performScrollToNode(
            hasText("29. Backup e restauração"),
        )
        composeRule.onNodeWithText("29. Backup e restauração").performClick()
        waitForText("29. Backup e restauração")
        // As figuras do início do capítulo ocupam a altura visível: a primeira seção só
        // entra na composição depois de rolar — o conteúdo continua na ordem do manual.
        composeRule.onNode(hasScrollAction()).performScrollToNode(hasText("Finalidade"))
        composeRule.onNodeWithText("Finalidade").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Voltar").performClick()

        // 4. De volta ao índice, sem ciclo de voltar (FR-1002) e com a posição preservada:
        // a lista volta onde estava, com o capítulo 29 ainda visível e fora dele.
        waitForText("29. Backup e restauração")
        composeRule.onAllNodesWithText("Finalidade").assertCountEquals(0)

        // 5. Leitura sequencial: «Manual completo» começa no capítulo 1 e avança (FR-1004).
        composeRule.onNode(hasScrollAction()).performScrollToNode(hasText("Manual completo"))
        composeRule.onNodeWithText("Manual completo").performClick()
        waitForText("1. Navegação principal")
        composeRule.onNodeWithTag(HelpTestTags.NEXT).performClick()
        waitForText("2. Antes de começar")
    }

    @Test
    fun rodapeMostraAsTresVersoes() {
        composeRule.onNodeWithText("Ajustes").performClick()
        waitForText("Sobre o app")
        composeRule.onNodeWithText("Ajuda e Manual").performScrollTo().performClick()
        composeRule.onNode(hasScrollAction()).performScrollToNode(hasText("Acervo"))
        waitForText("Acervo")

        // FR-1010: versão declarada do manual, carimbo único de geração e versão do app.
        // O rodapé é o único nó que menciona a versão do app: rolar até ele (e não até o
        // botão «Manual completo», que também começa com «Manual»).
        composeRule.onNode(hasScrollAction()).performScrollToNode(hasText("app 0.1.0", substring = true))
        composeRule.onAllNodesWithText("Manual 0.1.0 (versionCode 1)", substring = true)
            .fetchSemanticsNodes()
            .let { nodes -> check(nodes.isNotEmpty()) { "rodapé sem a versão declarada" } }
        composeRule.onAllNodesWithText("app 0.1.0", substring = true)
            .fetchSemanticsNodes()
            .let { nodes -> check(nodes.isNotEmpty()) { "rodapé sem a versão do app" } }
    }

    private fun waitForText(text: String) {
        try {
            composeRule.waitUntil(timeoutMillis = TIMEOUT_MS) {
                composeRule.onAllNodesWithText(text)
                    .fetchSemanticsNodes()
                    .isNotEmpty()
            }
        } catch (timeout: androidx.compose.ui.test.ComposeTimeoutException) {
            // A árvore no momento da falha identifica a tela em que o fluxo parou.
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
