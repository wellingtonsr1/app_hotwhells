package br.com.diecastcollector.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.junit4.createComposeRule
import br.com.diecastcollector.ContrastAssert
import br.com.diecastcollector.ui.components.ActionColorRole
import br.com.diecastcollector.ui.components.ActionEmphasis
import br.com.diecastcollector.ui.components.resolveActionColor
import br.com.diecastcollector.ui.components.resolveActionStyle
import br.com.diecastcollector.ui.theme.DiecastTheme
import br.com.diecastcollector.ui.theme.ThemeMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/**
 * Contraste do rótulo contra o fundo da ação (SPEC 022, T09 — T049).
 *
 * Calculado direto das cores do tema, nos temas claro e escuro (FR-4022, NFR-402).
 */
class ActionContrastTest {

    @get:Rule
    val composeRule = createComposeRule()

    /** Um único `setContent` captura os dois esquemas, sem recompensar a regra. */
    private fun schemes(): Map<ThemeMode, ColorScheme> {
        val captured = mutableMapOf<ThemeMode, ColorScheme>()
        composeRule.setContent {
            Column {
                DiecastTheme(mode = ThemeMode.LIGHT) {
                    val scheme = MaterialTheme.colorScheme
                    SideEffect { captured[ThemeMode.LIGHT] = scheme }
                }
                DiecastTheme(mode = ThemeMode.DARK) {
                    val scheme = MaterialTheme.colorScheme
                    SideEffect { captured[ThemeMode.DARK] = scheme }
                }
            }
        }
        composeRule.waitForIdle()
        return captured
    }

    @Test
    fun rotuloDeCadaCategoriaPassaNoTemaClaroEEscuro() {
        val captured = schemes()
        listOf(ThemeMode.LIGHT, ThemeMode.DARK).forEach { mode ->
            val scheme = captured.getValue(mode)
            // Fundo real por trás do botão de contorno: a superfície da tela.
            val fundoDaTela = scheme.surface
            ActionEmphasis.entries.forEach { emphasis ->
                val style = resolveActionStyle(emphasis)
                val rotulo = resolveActionColor(style.labelRole, scheme)
                val fundo = if (style.containerRole == ActionColorRole.TRANSPARENT) {
                    fundoDaTela
                } else {
                    resolveActionColor(style.containerRole, scheme)
                }
                ContrastAssert.assertContrast(
                    label = "$mode ${emphasis.name}",
                    foreground = rotulo,
                    background = fundo,
                    minimum = ContrastAssert.NORMAL_TEXT,
                )
            }
        }
    }

    @Test
    fun papelDeCorExisteParaTodaCategoria() {
        val scheme = schemes().getValue(ThemeMode.LIGHT)
        ActionEmphasis.entries.forEach { emphasis ->
            val style = resolveActionStyle(emphasis)
            // Nenhuma cor fixa: o papel resolve em uma cor do tema.
            assertTrue(
                "${emphasis.name} sem cor de tema",
                resolveActionColor(style.labelRole, scheme) != Color.Unspecified,
            )
        }
        assertEquals(ActionColorRole.ERROR, resolveActionStyle(ActionEmphasis.DESTRUCTIVE).labelRole)
    }
}
