package br.com.diecastcollector.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Surface
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import br.com.diecastcollector.ui.components.ActionColorRole
import br.com.diecastcollector.ui.components.ActionComponent
import br.com.diecastcollector.ui.components.ActionEmphasis
import br.com.diecastcollector.ui.components.AppActionButton
import br.com.diecastcollector.ui.components.resolveActionStyle
import br.com.diecastcollector.ui.theme.DiecastTheme
import br.com.diecastcollector.ui.theme.ThemeMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/**
 * Contrato do componente único de ação (SPEC 022, T010).
 *
 * Cobre uma verificação por categoria, o repasse do callback, `enabled = false` e
 * `loading = true`. O estilo é conferido pela função pura [resolveActionStyle], que é a
 * mesma que o componente usa para escolher o desenho.
 */
class AppActionContractTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun cadaCategoriaResolveNoComponenteDoContrato() {
        assertEquals(ActionComponent.FILLED, resolveActionStyle(ActionEmphasis.PRIMARY).component)
        assertEquals(ActionComponent.OUTLINED, resolveActionStyle(ActionEmphasis.DESTRUCTIVE).component)
        assertEquals(ActionComponent.OUTLINED, resolveActionStyle(ActionEmphasis.SECONDARY).component)
        assertEquals(ActionComponent.TONAL, resolveActionStyle(ActionEmphasis.CONTEXTUAL).component)
        assertEquals(ActionComponent.TEXT, resolveActionStyle(ActionEmphasis.TERTIARY).component)
    }

    @Test
    fun destrutivaUsaRotuloEmErroESecundariaUsaOnSurface() {
        // FR-4006: contorno com rótulo em erro; nenhuma delas preenchida (FR-4007).
        val destrutiva = resolveActionStyle(ActionEmphasis.DESTRUCTIVE)
        assertEquals(ActionColorRole.ERROR, destrutiva.labelRole)
        assertEquals(ActionColorRole.TRANSPARENT, destrutiva.containerRole)

        val secundaria = resolveActionStyle(ActionEmphasis.SECONDARY)
        assertEquals(ActionColorRole.ON_SURFACE, secundaria.labelRole)
        assertEquals(ActionColorRole.TRANSPARENT, secundaria.containerRole)
    }

    @Test
    fun cadaCategoriaEhExibidaEExecutaOProprioCallback() {
        val tocadas = mutableListOf<ActionEmphasis>()

        composeRule.setContent {
            DiecastTheme(mode = ThemeMode.LIGHT) {
                Surface {
                    Column {
                        ActionEmphasis.entries.forEach { emphasis ->
                            AppActionButton(
                                label = rotulo(emphasis),
                                emphasis = emphasis,
                                onClick = { tocadas += emphasis },
                            )
                        }
                    }
                }
            }
        }

        ActionEmphasis.entries.forEach { emphasis ->
            composeRule.onNodeWithText(rotulo(emphasis)).assertIsDisplayed().performClick()
        }

        assertEquals(ActionEmphasis.entries.toList(), tocadas)
    }

    @Test
    fun desabilitadaNaoExecutaEDeixaDeEstarAtiva() {
        var tocada = 0

        composeRule.setContent {
            DiecastTheme(mode = ThemeMode.LIGHT) {
                AppActionButton(
                    label = "Salvar",
                    emphasis = ActionEmphasis.PRIMARY,
                    onClick = { tocada++ },
                    enabled = false,
                )
            }
        }

        composeRule.onNodeWithText("Salvar").assertIsDisplayed().assertIsNotEnabled()
        composeRule.onNodeWithText("Salvar").performClick()
        assertEquals(0, tocada)
    }

    @Test
    fun carregandoBloqueiaOToqueRepetido() {
        var tocada = 0

        composeRule.setContent {
            DiecastTheme(mode = ThemeMode.LIGHT) {
                AppActionButton(
                    label = "Salvar",
                    emphasis = ActionEmphasis.PRIMARY,
                    onClick = { tocada++ },
                    loading = true,
                )
            }
        }

        composeRule.onNodeWithText("Salvar").assertIsNotEnabled()
        composeRule.onNodeWithText("Salvar").performClick()
        assertEquals(0, tocada)
    }

    @Test
    fun acaoAtivaComCallbackEhTocavel() {
        var tocada = 0

        composeRule.setContent {
            DiecastTheme(mode = ThemeMode.LIGHT) {
                AppActionButton(
                    label = "Comprar",
                    emphasis = ActionEmphasis.CONTEXTUAL,
                    onClick = { tocada++ },
                )
            }
        }

        composeRule.onNodeWithText("Comprar").assertIsEnabled().performClick()
        assertTrue(tocada == 1)
    }

    private fun rotulo(emphasis: ActionEmphasis): String = "acao ${emphasis.name}"
}
