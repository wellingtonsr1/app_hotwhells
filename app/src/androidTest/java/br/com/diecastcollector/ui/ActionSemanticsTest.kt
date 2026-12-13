package br.com.diecastcollector.ui

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.test.platform.app.InstrumentationRegistry
import br.com.diecastcollector.R
import br.com.diecastcollector.ui.components.ActionEmphasis
import br.com.diecastcollector.ui.components.AppActionButton
import br.com.diecastcollector.ui.theme.DiecastTheme
import br.com.diecastcollector.ui.theme.ThemeMode
import org.junit.Rule
import org.junit.Test

/**
 * Descrição semântica das ações de ícone (SPEC 022, T08 — T050, FR-4011).
 */
class ActionSemanticsTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val strings: android.content.res.Resources
        get() = InstrumentationRegistry.getInstrumentation().targetContext.resources

    @Test
    fun acaoSoDeIconeExigeEExpoeDescricao() {
        val descricao = strings.getString(R.string.photo_remove)
        composeRule.setContent {
            DiecastTheme(mode = ThemeMode.LIGHT) {
                AppActionButton(
                    label = "",
                    emphasis = ActionEmphasis.DESTRUCTIVE,
                    onClick = {},
                    icon = Icons.Filled.Delete,
                    contentDescription = descricao,
                )
            }
        }

        composeRule.onNodeWithContentDescription(descricao)
            .assertIsDisplayed()
            .assertHasClickAction()
    }

    @Test
    fun acaoComRotuloExpoeORotuloNaArvore() {
        val rotulo = strings.getString(R.string.common_cancel)
        composeRule.setContent {
            DiecastTheme(mode = ThemeMode.LIGHT) {
                AppActionButton(
                    label = rotulo,
                    emphasis = ActionEmphasis.SECONDARY,
                    onClick = {},
                )
            }
        }

        composeRule.onNodeWithText(rotulo).assertIsDisplayed().assertHasClickAction()
    }
}
