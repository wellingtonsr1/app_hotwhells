package br.com.diecastcollector.ui

import androidx.compose.foundation.layout.width
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.test.platform.app.InstrumentationRegistry
import br.com.diecastcollector.R
import br.com.diecastcollector.ui.components.ActionEmphasis
import br.com.diecastcollector.ui.components.AdaptableCardActions
import br.com.diecastcollector.ui.components.CardAction
import br.com.diecastcollector.ui.theme.DiecastTheme
import br.com.diecastcollector.ui.theme.ThemeMode
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

/**
 * Contrato do cartão com peso por categoria (SPEC 022, T013).
 *
 * Ações que cabem viram linha de botões; quando não cabem, vão para o menu de três pontos
 * com os rótulos inteiros (FR-4022), sem mudar o callback.
 */
class CardActionsContractTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val acoes = listOf(
        CardAction("Comprei", {}, ActionEmphasis.CONTEXTUAL),
        CardAction("Abrir link", {}, ActionEmphasis.SECONDARY),
        CardAction("Desistir", {}, ActionEmphasis.DESTRUCTIVE),
    )

    private val maisAcoes: String
        get() = InstrumentationRegistry.getInstrumentation()
            .targetContext
            .getString(R.string.common_more_actions)

    @Test
    fun linhaDeBotoesQuandoCabe() {
        composeRule.setContent {
            DiecastTheme(mode = ThemeMode.LIGHT) {
                AdaptableCardActions(
                    actions = acoes,
                    modifier = Modifier.width(600.dp).testTag("acoes"),
                )
            }
        }

        acoes.forEach { acao ->
            composeRule.onNodeWithText(acao.label).assertIsDisplayed()
        }
        composeRule.onNodeWithContentDescription(maisAcoes).assertDoesNotExist()
    }

    @Test
    fun menuDeTresPontosFicaVisivelQuandoAsAcoesCabemMasOMenuNao() {
        composeRule.setContent {
            DiecastTheme(mode = ThemeMode.LIGHT) {
                AdaptableCardActions(
                    actions = listOf(
                        CardAction("Sublocal", {}, ActionEmphasis.SECONDARY),
                        CardAction("Renomear", {}, ActionEmphasis.SECONDARY),
                        CardAction("Etiquetar itens", {}, ActionEmphasis.CONTEXTUAL),
                    ),
                    overflowActions = listOf(
                        CardAction("Excluir", {}, ActionEmphasis.DESTRUCTIVE),
                    ),
                    modifier = Modifier.width(320.dp).testTag("acoes"),
                )
            }
        }

        // Sem espaço para as ações e o menu na mesma linha, tudo vai para o menu.
        composeRule.onAllNodesWithText("Sublocal").assertCountEquals(0)
        composeRule.onNodeWithContentDescription(maisAcoes).assertIsDisplayed().performClick()
        composeRule.onNodeWithText("Excluir").assertIsDisplayed()
    }

    @Test
    fun menuDeTresPontosQuandoNaoCabe() {
        var tocadas = 0

        composeRule.setContent {
            DiecastTheme(mode = ThemeMode.LIGHT) {
                AdaptableCardActions(
                    actions = listOf(
                        CardAction("Comprei", { tocadas++ }, ActionEmphasis.CONTEXTUAL),
                        CardAction("Abrir link", { tocadas++ }, ActionEmphasis.SECONDARY),
                        CardAction("Desistir", { tocadas++ }, ActionEmphasis.DESTRUCTIVE),
                    ),
                    modifier = Modifier.width(120.dp).testTag("acoes"),
                )
            }
        }

        // Rótulos curtos fora do menu: nenhum botão visível.
        composeRule.onAllNodesWithText("Comprei").assertCountEquals(0)
        composeRule.onNodeWithContentDescription(maisAcoes).assertIsDisplayed().performClick()
        composeRule.onNodeWithText("Desistir").assertIsDisplayed().performClick()
        assertEquals(1, tocadas)
    }
}
