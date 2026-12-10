package br.com.diecastcollector.help

import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.printToString
import androidx.compose.ui.unit.dp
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
 * Acessibilidade da ajuda (T1043, VII.10, FR-1040).
 *
 * Alvos de 48 dp, rótulos semânticos nas figuras, contagem de resultados anunciada como
 * região viva e ordem de leitura igual à visual.
 */
@RunWith(AndroidJUnit4::class)
class HelpAccessibilityTest {

    private val composeRule = createAndroidComposeRule<MainActivity>()

    private val freshInstall = freshInstallRule()

    @get:Rule
    val rules: TestRule = RuleChain.outerRule(freshInstall).around(composeRule)

    @Test
    fun alvosDeToqueDaCentralTem48Dp() {
        openHelpHub()

        composeRule.onNode(hasScrollToIndexAction())
            .performScrollToNode(hasText("8. Cadastro inicial"))
        composeRule.onNodeWithText("8. Cadastro inicial")
            .assertHeightIsAtLeast(48.dp)

        // O botão de voltar da barra superior também respeita o alvo mínimo.
        composeRule.onNodeWithContentDescription("Voltar")
            .assertWidthIsAtLeast(48.dp)
            .assertHeightIsAtLeast(48.dp)
    }

    @Test
    fun contagemDeResultadosEAnunciada() {
        openHelpHub()
        composeRule.onAllNodes(hasSetTextAction())[0].performTextInput("backup")

        composeRule.waitUntil(timeoutMillis = TIMEOUT_MS) {
            composeRule.onAllNodesWithText("resultado", substring = true)
                .fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("resultado", substring = true)
            .assert(
                SemanticsMatcher.expectValue(
                    SemanticsProperties.LiveRegion,
                    LiveRegionMode.Polite,
                ),
            )
    }

    @Test
    fun figuraTemDescricaoEOrdemDoCapituloEVisual() {
        openHelpHub()
        composeRule.onNode(hasScrollToIndexAction())
            .performScrollToNode(hasText("8. Cadastro inicial"))
        composeRule.onNodeWithText("8. Cadastro inicial").performClick()
        waitForText("Figura 8.1")

        // `alt` do manual vira contentDescription (FR-1019).
        composeRule.onNodeWithContentDescription("Cadastro inicial").assertExists()

        val titleTop = composeRule.onNodeWithText("8. Cadastro inicial")
            .fetchSemanticsNode().boundsInRoot.top
        val figureTop = composeRule.onNodeWithContentDescription("Cadastro inicial")
            .fetchSemanticsNode().boundsInRoot.top
        check(titleTop < figureTop) { "título depois da figura na ordem de leitura" }
    }

    @Test
    fun leitorAnunciaExpansaoSecaoAtualEProgresso() {
        openHelpHub()
        composeRule.onNode(hasScrollToIndexAction())
            .performScrollToNode(hasText("Manual completo"))
        composeRule.onNodeWithText("Manual completo").performClick()
        waitForText("Capítulo 1 de", substring = true)

        // A faixa de posição se anuncia como progresso de 0 a 100 (FR-2035).
        composeRule.onNodeWithTag(HelpTestTags.POSITION).assert(
            SemanticsMatcher("progresso de 0 a 100") { node ->
                val info = node.config.getOrNull(SemanticsProperties.ProgressBarRangeInfo)
                info != null && info.range.start == 0f && info.range.endInclusive == 100f
            },
        )

        // Controles fixos: «Anterior» desabilitado no primeiro, «Início» e «Próximo» ativos.
        composeRule.onNodeWithTag(HelpTestTags.PREVIOUS).assertIsNotEnabled()
        composeRule.onNodeWithTag(HelpTestTags.HOME).assertIsEnabled()
        composeRule.onNodeWithTag(HelpTestTags.NEXT).assertIsEnabled()

        // Sumário: grupo anuncia expandido/recolhido e o capítulo atual fica selecionado.
        composeRule.onNodeWithTag(HelpTestTags.TOC_ACTION).performClick()
        composeRule.onNodeWithTag(HelpTestTags.group("introducao")).assert(
            SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "Expandido"),
        )
        composeRule.onNodeWithTag(HelpTestTags.topic("01-navegacao-principal")).assert(
            SemanticsMatcher.expectValue(SemanticsProperties.Selected, true),
        )
        composeRule.onNodeWithTag(HelpTestTags.group("introducao")).performClick()
        composeRule.onNodeWithTag(HelpTestTags.group("introducao")).assert(
            SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "Recolhido"),
        )
        composeRule.onNodeWithContentDescription("Fechar sumário").performClick()
    }

    private fun openHelpHub() {
        composeRule.onNodeWithText("Ajustes").performClick()
        waitForText("Ajuda e Manual")
        // Em fonte 200% o cartão fica abaixo da dobra; sem rolar até ele o toque cai fora da
        // janela e a central não abre.
        composeRule.onNodeWithText("Ajuda e Manual").performScrollTo().performClick()
        waitForText("Manual completo")
    }

    private fun waitForText(text: String, substring: Boolean = true) {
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
