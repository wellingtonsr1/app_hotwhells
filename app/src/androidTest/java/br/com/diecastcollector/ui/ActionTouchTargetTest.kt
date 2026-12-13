package br.com.diecastcollector.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.dp
import androidx.test.platform.app.InstrumentationRegistry
import br.com.diecastcollector.R
import br.com.diecastcollector.testing.WindowSizeFrame
import br.com.diecastcollector.ui.components.ActionEmphasis
import br.com.diecastcollector.ui.components.ActionPresentation
import br.com.diecastcollector.ui.components.AppActionButton
import br.com.diecastcollector.ui.components.AppActionDefaults
import br.com.diecastcollector.ui.theme.DiecastTheme
import br.com.diecastcollector.ui.theme.ThemeMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/**
 * Área de toque dos elementos interativos do inventário (SPEC 022, T07 — T048).
 *
 * Alvo de 48 × 48 dp em ambos os padrões e 8 dp entre áreas vizinhas (FR-4019/FR-4020).
 */
class ActionTouchTargetTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val strings: android.content.res.Resources
        get() = InstrumentationRegistry.getInstrumentation().targetContext.resources

    private fun renderiza(actions: List<Pair<String, ActionPresentation>>) {
        composeRule.setContent {
            DiecastTheme(mode = ThemeMode.LIGHT) {
                WindowSizeFrame(width = 360.dp) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(AppActionDefaults.Spacing),
                    ) {
                        actions.forEach { (rotulo, presentation) ->
                            AppActionButton(
                                label = rotulo,
                                emphasis = ActionEmphasis.SECONDARY,
                                onClick = {},
                                presentation = presentation,
                            )
                        }
                    }
                }
            }
        }
        composeRule.waitForIdle()
    }

    @Test
    fun compactoEConvencionalTemAlvoDe48Dp() {
        val compacto = strings.getString(R.string.common_cancel)
        val convencional = strings.getString(R.string.common_more_actions)
        renderiza(
            listOf(
                compacto to ActionPresentation.COMPACT,
                convencional to ActionPresentation.CONVENTIONAL,
            ),
        )

        listOf(compacto, convencional).forEach { rotulo ->
            val bounds = composeRule
                .onNode(hasText(rotulo) and hasClickAction())
                .getUnclippedBoundsInRoot()
            assertTrue(
                "Alvo menor que 48 dp: ${bounds.bottom - bounds.top}",
                (bounds.bottom - bounds.top).value >= 48f,
            )
            assertTrue(
                "Largura de alvo menor que 48 dp: ${bounds.right - bounds.left}",
                (bounds.right - bounds.left).value >= 48f,
            )
        }
    }

    @Test
    fun vizinhosFicamSeparadosPor8Dp() {
        val primeiro = strings.getString(R.string.common_cancel)
        val segundo = strings.getString(R.string.common_more_actions)
        renderiza(
            listOf(
                primeiro to ActionPresentation.COMPACT,
                segundo to ActionPresentation.COMPACT,
            ),
        )

        val a = composeRule.onNode(hasText(primeiro) and hasClickAction()).getUnclippedBoundsInRoot()
        val b = composeRule.onNode(hasText(segundo) and hasClickAction()).getUnclippedBoundsInRoot()
        assertEquals("Espaçamento diferente de 8 dp", 8f, (b.top - a.bottom).value, 1f)
    }
}
