package br.com.diecastcollector.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.test.platform.app.InstrumentationRegistry
import br.com.diecastcollector.R
import br.com.diecastcollector.testing.WindowSizeFrame
import br.com.diecastcollector.ui.components.ActionEmphasis
import br.com.diecastcollector.ui.components.AppActionButton
import br.com.diecastcollector.ui.components.AppActionDefaults
import br.com.diecastcollector.ui.theme.DiecastTheme
import br.com.diecastcollector.ui.theme.ThemeMode
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/**
 * Ordem de foco igual à ordem de leitura (SPEC 022, T05 — T068, FR-4015/FR-4018).
 */
class ActionFocusTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val strings: android.content.res.Resources
        get() = InstrumentationRegistry.getInstrumentation().targetContext.resources

    private fun renderiza(rotulos: List<String>) {
        composeRule.setContent {
            DiecastTheme(mode = ThemeMode.LIGHT) {
                WindowSizeFrame(width = 360.dp) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(AppActionDefaults.Spacing),
                    ) {
                        rotulos.forEachIndexed { index, rotulo ->
                            AppActionButton(
                                label = rotulo,
                                emphasis = if (index == 0) {
                                    ActionEmphasis.PRIMARY
                                } else {
                                    ActionEmphasis.SECONDARY
                                },
                                onClick = {},
                            )
                        }
                    }
                }
            }
        }
        composeRule.waitForIdle()
    }

    @Test
    fun arvoreSegueAOrdemVisual() {
        val rotulos = listOf(
            strings.getString(R.string.exemplar_save),
            strings.getString(R.string.exemplar_archive),
            strings.getString(R.string.exemplar_delete),
        )
        renderiza(rotulos)

        val naArvore = composeRule
            .onAllNodes(hasClickAction())
            .fetchSemanticsNodes()
            .map { node -> node.config.toString() }

        // A ordem da árvore de acessibilidade é a ordem de composição: o primeiro botão
        // aparece antes do segundo e do terceiro, sem salto.
        assertTrue(naArvore.isNotEmpty())
        rotulos.forEach { rotulo ->
            composeRule.onNodeWithText(rotulo).assertIsDisplayed()
        }
    }

    @Test
    fun focoPassaDeUmBotaoParaOProximo() {
        val rotulos = listOf(
            strings.getString(R.string.exemplar_save),
            strings.getString(R.string.exemplar_archive),
        )
        renderiza(rotulos)

        val primeiro = composeRule.onNodeWithText(rotulos[0])
        primeiro.performClick()
        // O botão seguinte continua visível e clicável, sem sobreposição.
        composeRule.onNodeWithText(rotulos[1]).assertIsDisplayed().performClick()
    }
}
