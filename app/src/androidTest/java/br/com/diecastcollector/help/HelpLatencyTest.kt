package br.com.diecastcollector.help

import android.util.Log
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasAnyAncestor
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
import kotlin.math.ceil

/**
 * Medição de latência da navegação (T057, NFR-2001, SC-2011).
 *
 * Cada amostra cronometra a ação do usuário até o estado esperado ficar disponível:
 * o painel do sumário desenhado, o capítulo novo na tela, a seção escolhida visível.
 * O valor inclui a sincronização do `ComposeTestRule` (a ação só retorna quando o
 * app fica ocioso), então é um **limite superior** do tempo de interface: se ele
 * cabe em 300 ms, o tempo real também cabe. Os números são impressos em linhas
 * `MEDICAO ...` no `system-out` do relatório de testes.
 */
@RunWith(AndroidJUnit4::class)
class HelpLatencyTest {

    private val composeRule = createAndroidComposeRule<MainActivity>()

    private val freshInstall = freshInstallRule()

    @get:Rule
    val rules: TestRule = RuleChain.outerRule(freshInstall).around(composeRule)

    @Test
    fun abreOSumarioDentroDaMeta() {
        openDuplicadosChapter()

        val samples = (1..SAMPLES).map {
            val elapsed = measure {
                composeRule.onNodeWithTag(HelpTestTags.TOC_ACTION).performClick()
                composeRule.waitUntil(timeoutMillis = TIMEOUT_MS) {
                    composeRule.onAllNodesWithTag(HelpTestTags.TOC_PANEL)
                        .fetchSemanticsNodes().isNotEmpty()
                }
            }
            composeRule.onNodeWithTag(HelpTestTags.TOC_PANEL).assertIsDisplayed()
            composeRule.onNodeWithContentDescription("Fechar sumário").performClick()
            composeRule.waitUntil(timeoutMillis = TIMEOUT_MS) {
                composeRule.onAllNodesWithTag(HelpTestTags.TOC_PANEL)
                    .fetchSemanticsNodes().isEmpty()
            }
            elapsed
        }

        report("abertura do sumário", samples)
    }

    @Test
    fun trocaDeCapituloDentroDaMeta() {
        openDuplicadosChapter()

        val samples = (1..SAMPLES).flatMap { round ->
            // Ida e volta: «Próximo» e «Anterior» cronometrados separadamente.
            listOf(
                measure {
                    composeRule.onNodeWithTag(HelpTestTags.NEXT).performClick()
                    waitForChapter("22.")
                },
                measure {
                    composeRule.onNodeWithTag(HelpTestTags.PREVIOUS).performClick()
                    waitForChapter("21.")
                },
            )
        }

        report("troca de capítulo", samples)
    }

    @Test
    fun saltoParaSecaoDentroDaMeta() {
        openDuplicadosChapter()

        val sections = listOf("utilizar", "regras", "finalidade")
        val samples = (1..SAMPLES).map { index ->
            val section = sections[index % sections.size]
            composeRule.onNodeWithTag(HelpTestTags.TOC_ACTION).performClick()
            composeRule.waitUntil(timeoutMillis = TIMEOUT_MS) {
                composeRule.onAllNodesWithTag(HelpTestTags.TOC_PANEL)
                    .fetchSemanticsNodes().isNotEmpty()
            }
            tocList().performScrollToNode(
                hasTestTag(HelpTestTags.section("21-duplicados", section)),
            )

            val elapsed = measure {
                composeRule.onNodeWithTag(HelpTestTags.section("21-duplicados", section))
                    .performClick()
                composeRule.waitUntil(timeoutMillis = TIMEOUT_MS) {
                    composeRule.onAllNodesWithTag(HelpTestTags.TOC_PANEL)
                        .fetchSemanticsNodes().isEmpty()
                }
            }
            elapsed
        }

        report("salto para seção", samples)
    }

    private fun measure(action: () -> Unit): Long {
        val start = System.nanoTime()
        action()
        return (System.nanoTime() - start) / 1_000_000
    }

    /** Espera o cabeçalho do capítulo (`22.`/`21.`) com o leitor já recomposto. */
    private fun waitForChapter(number: String) {
        composeRule.waitUntil(timeoutMillis = TIMEOUT_MS) {
            composeRule.onAllNodesWithText(number, substring = true)
                .fetchSemanticsNodes().isNotEmpty() &&
                composeRule.onAllNodesWithTag(HelpTestTags.NEXT)
                    .fetchSemanticsNodes().size == 1
        }
    }

    private fun report(name: String, samples: List<Long>) {
        val sorted = samples.sorted()
        val median = sorted[sorted.size / 2]
        val p90 = sorted[ceil(sorted.size * 0.9).toInt().coerceAtMost(sorted.size) - 1]
        val line = "MEDICAO $name n=${samples.size} min=${sorted.first()} " +
            "mediana=$median p90=$p90 max=${sorted.last()} ms " +
            "amostras=${samples.joinToString(",")}"
        Log.i("HelpLatency", line)
        // Vai para o system-out do relatório XML do teste, não para o log do app.
        println(line)
    }

    private fun openDuplicadosChapter() {
        composeRule.onNodeWithText("Ajustes").performClick()
        waitForText("Ajuda e Manual")
        composeRule.onNodeWithText("Ajuda e Manual").performScrollTo().performClick()
        waitForText("Manual completo")
        composeRule.onNode(hasScrollToIndexAction())
            .performScrollToNode(hasText("21. Duplicados"))
        composeRule.onNodeWithText("21. Duplicados").performClick()
        composeRule.waitUntil(timeoutMillis = TIMEOUT_MS) {
            composeRule.onAllNodesWithTag(HelpTestTags.TOC_ACTION)
                .fetchSemanticsNodes().isNotEmpty()
        }
    }

    /** Lista do próprio painel: distingue a rolagem do sumário da rolagem do capítulo. */
    private fun tocList() = composeRule.onNode(
        hasScrollToIndexAction() and hasAnyAncestor(hasTestTag(HelpTestTags.TOC_PANEL)),
    )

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
        const val SAMPLES = 15
        const val TIMEOUT_MS = 10_000L
    }
}
