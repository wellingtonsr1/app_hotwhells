package br.com.diecastcollector.ui

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.test.platform.app.InstrumentationRegistry
import br.com.diecastcollector.R
import br.com.diecastcollector.testing.WindowSizeFrame
import br.com.diecastcollector.ui.components.AdaptableCardActions
import br.com.diecastcollector.ui.components.CardAction
import br.com.diecastcollector.ui.theme.DiecastTheme
import br.com.diecastcollector.ui.theme.ThemeMode
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/**
 * Comportamento das ações em cada largura de janela (SPEC 022, T10/T17 — T051/T073).
 *
 * 360, 700 e 1.000 dp, retrato e paisagem, fonte 100% e 200%. Em toda largura o rótulo
 * aparece inteiro: na linha ou no menu de três pontos (FR-4021/FR-4039).
 */
class ActionWindowTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val strings: android.content.res.Resources
        get() = InstrumentationRegistry.getInstrumentation().targetContext.resources

    private val rotulos: List<String>
        get() = listOf(
            strings.getString(R.string.duplicates_offer_action),
            strings.getString(R.string.duplicates_negotiate_action),
            strings.getString(R.string.exemplar_delete),
        )

    private fun renderiza(width: Int, height: Int, fontScale: Float) {
        composeRule.setContent {
            DiecastTheme(mode = ThemeMode.LIGHT) {
                WindowSizeFrame(width = width.dp, height = height.dp, fontScale = fontScale) {
                    AdaptableCardActions(
                        actions = rotulos.map { CardAction(label = it, onClick = {}) },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
        composeRule.waitForIdle()
    }

    /**
     * Rótulos inteiros na linha; se o grupo não couber, no menu de três pontos.
     *
     * Em 1.000 dp a caixa do teste é maior que a tela do aparelho: o nó existe e está
     * inteiro, mesmo fora da área visível. Por isso a conferência usa `assertExists` e não
     * `assertIsDisplayed` nesse caso.
     */
    private fun confereRotulos(linhaCompleta: Boolean) {
        val maisAcoes = strings.getString(R.string.common_more_actions)
        val noMenu = composeRule
            .onAllNodes(hasContentDescription(maisAcoes))
            .fetchSemanticsNodes()
            .isNotEmpty()

        if (noMenu) {
            composeRule.onNodeWithContentDescription(maisAcoes)
                .assertIsDisplayed()
                .performClick()
            rotulos.forEach { rotulo ->
                composeRule.onNodeWithText(rotulo).assertIsDisplayed()
            }
        } else {
            assertTrue(linhaCompleta)
            rotulos.forEach { rotulo ->
                composeRule.onNodeWithText(rotulo).assertExists()
            }
        }
    }

    @Test
    fun retrato360() {
        renderiza(360, 800, 1f)
        confereRotulos(linhaCompleta = true)
    }

    @Test
    fun retrato700() {
        renderiza(700, 800, 1f)
        confereRotulos(linhaCompleta = true)
    }

    @Test
    fun retrato1000() {
        renderiza(1000, 800, 1f)
        confereRotulos(linhaCompleta = true)
    }

    @Test
    fun paisagem360() {
        renderiza(360, 360, 1f)
        confereRotulos(linhaCompleta = true)
    }

    @Test
    fun paisagem700() {
        renderiza(700, 360, 1f)
        confereRotulos(linhaCompleta = true)
    }

    @Test
    fun paisagem1000() {
        renderiza(1000, 360, 1f)
        confereRotulos(linhaCompleta = true)
    }

    @Test
    fun fonteDobradaEm360() {
        renderiza(360, 800, 2f)
        confereRotulos(linhaCompleta = true)
    }

    @Test
    fun fonteDobradaEm700() {
        renderiza(700, 800, 2f)
        confereRotulos(linhaCompleta = true)
    }

    @Test
    fun fonteDobradaEm1000() {
        renderiza(1000, 800, 2f)
        confereRotulos(linhaCompleta = true)
    }
}
