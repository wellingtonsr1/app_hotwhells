package br.com.diecastcollector.help

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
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
 * Ajuda contextual e retorno à origem (T025, US2, SC-2006/SC-2007).
 *
 * O «?» da tela abre o capítulo do baseline, o leitor ganha sumário e controles, e depois
 * de percorrer outros capítulos pelo «Próximo» a seta «Voltar» ainda leva à tela de
 * origem — o capítulo trocado substitui a rota, sem empilhar capítulos.
 *
 * A troca de capítulo é conferida pelo título do capítulo no leitor, não pela faixa de
 * posição: a faixa conta a **ordem de leitura** (o manual não tem capítulo 7), então o
 * capítulo 22 aparece como «Capítulo 21 de 35» — comportamento documentado em FR-2013.
 */
@RunWith(AndroidJUnit4::class)
class HelpContextualReturnTest {

    private val composeRule = createAndroidComposeRule<MainActivity>()

    private val freshInstall = freshInstallRule()

    @get:Rule
    val rules: TestRule = RuleChain.outerRule(freshInstall).around(composeRule)

    @Test
    fun duplicadosAbreOCapitulo21EVoltaATelaDeOrigem() {
        openDuplicadosScreen()

        composeRule.onNodeWithContentDescription("Ajuda desta tela").performClick()
        waitForText("21. Duplicados")

        // Mesmo capítulo do baseline e com sumário e controles disponíveis (FR-2019).
        composeRule.onNodeWithTag(HelpTestTags.TOC_ACTION).assertExists()
        composeRule.onNodeWithTag(HelpTestTags.PREVIOUS).assertExists()
        composeRule.onNodeWithTag(HelpTestTags.HOME).assertExists()
        composeRule.onNodeWithTag(HelpTestTags.NEXT).assertExists()

        nextChapter("22. Negociação")
        nextChapter("23. Lista de desejos")
        composeRule.onAllNodesWithText("21. Duplicados").assertCountEquals(0)

        // «Voltar» retorna à tela de origem, não ao capítulo anterior nem à central.
        composeRule.onNodeWithContentDescription("Voltar").performClick()
        // «Duplicados» também é o título do capítulo: espera o leitor sair de cena.
        waitForReaderGone()
        waitForText("Duplicados")
        composeRule.onNodeWithContentDescription("Ajuda desta tela").assertExists()
        // Nenhum capítulo extra ficou empilhado: a tela de origem é a mesma rota.
        composeRule.onNodeWithText("Duplicados").assertExists()
    }

    @Test
    fun capituloDaAjudaContextualNaoEMateriaEVoltaComAjudaAindaDisponivel() {
        composeRule.onNodeWithText("Desejos").performClick()
        waitForText("Lista de desejos")

        composeRule.onNodeWithContentDescription("Ajuda desta tela").performClick()
        waitForText("23. Lista de desejos")
        composeRule.onAllNodesWithText("7. Busca").assertCountEquals(0)

        // Trocar de capítulo mantém o «from»: a volta continua sendo a tela de desejo.
        composeRule.onNodeWithTag(HelpTestTags.PREVIOUS).performClick()
        waitForChapter("22. Negociação")
        composeRule.onNodeWithContentDescription("Voltar").performClick()
        waitForReaderGone()
        waitForText("Lista de desejos")
        composeRule.onNodeWithContentDescription("Ajuda desta tela").assertExists()
    }

    /** Troca de capítulo e espera o leitor novo entrar antes do próximo toque. */
    private fun nextChapter(title: String) {
        composeRule.onNodeWithTag(HelpTestTags.NEXT).performClick()
        waitForChapter(title)
    }

    /** O leitor terminou de sair: nem faixa de posição nem barra de capítulos na árvore. */
    private fun waitForReaderGone() {
        composeRule.waitUntil(timeoutMillis = TIMEOUT_MS) {
            composeRule.onAllNodesWithTag(HelpTestTags.POSITION).fetchSemanticsNodes().isEmpty() &&
                composeRule.onAllNodesWithTag(HelpTestTags.HOME).fetchSemanticsNodes().isEmpty()
        }
    }

    private fun waitForChapter(title: String) {
        waitForText(title)
        composeRule.waitUntil(timeoutMillis = TIMEOUT_MS) {
            composeRule.onAllNodesWithTag(HelpTestTags.NEXT).fetchSemanticsNodes().size == 1
        }
        composeRule.onAllNodesWithText(title).fetchSemanticsNodes().let { nodes ->
            check(nodes.isNotEmpty()) { "o capítulo «$title» não abriu" }
        }
    }

    private fun openDuplicadosScreen() {
        composeRule.onNodeWithText("Catálogo").performClick()
        waitForText("Coleção")
        composeRule.onNodeWithText("Duplicados").performScrollTo().performClick()
        waitForText("Duplicados")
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
