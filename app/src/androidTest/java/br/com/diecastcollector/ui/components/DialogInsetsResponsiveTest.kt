package br.com.diecastcollector.ui.components

import androidx.compose.material3.Text
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.unit.dp
import br.com.diecastcollector.testing.WindowSizeFrame
import br.com.diecastcollector.ui.theme.DiecastTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/**
 * T645 — o diálogo de mídia continua alcançável nas classes compacta e expandida, com
 * fonte 200%: o botão fechar não fica sob recorte/barra (SC-611).
 *
 * O teste não mede altura fixa nem depende do listener da Activity: o `Dialog` abre uma
 * janela própria (dois roots de semântica), então o critério é o fechar estar **exibido**
 * na janela do diálogo — `assertIsDisplayed` reprova nó recortado ou fora da área visível —
 * e com tamanho tocável.
 */
class DialogInsetsResponsiveTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun fecharFicaDentroDaJanelaCompactaComFonteDobrada() {
        show(width = 360.dp, height = 640.dp, fontScale = 2f)

        val close = composeRule.onNodeWithContentDescription("Fechar")
        close.assertIsDisplayed()
        val bounds = close.getUnclippedBoundsInRoot()
        assertTrue(
            "Fechar ficou sem área tocável: $bounds",
            bounds.right.value - bounds.left.value >= 40f &&
                bounds.bottom.value - bounds.top.value >= 40f,
        )
    }

    @Test
    fun fecharFicaDentroDaJanelaExpandidaEmPaisagem() {
        show(width = 1_000.dp, height = 600.dp, fontScale = 1f)

        val close = composeRule.onNodeWithContentDescription("Fechar")
        close.assertIsDisplayed()
        val bounds = close.getUnclippedBoundsInRoot()
        assertTrue(
            "Fechar ficou sem área tocável: $bounds",
            bounds.right.value - bounds.left.value >= 40f &&
                bounds.bottom.value - bounds.top.value >= 40f,
        )
    }

    private fun show(width: androidx.compose.ui.unit.Dp, height: androidx.compose.ui.unit.Dp, fontScale: Float) {
        composeRule.setContent {
            DiecastTheme {
                WindowSizeFrame(width = width, height = height, fontScale = fontScale) {
                    MediaDialogScaffold(onDismiss = {}) {
                        Text(CONTENT)
                    }
                }
            }
        }
    }

    private companion object {
        const val CONTENT = "Conteúdo do diálogo"
    }
}
