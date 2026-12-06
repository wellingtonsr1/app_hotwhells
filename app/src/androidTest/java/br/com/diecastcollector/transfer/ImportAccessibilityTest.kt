package br.com.diecastcollector.transfer

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import br.com.diecastcollector.ContrastAssert
import br.com.diecastcollector.data.importexport.FileFailure
import br.com.diecastcollector.feature.transfer.ImportContent
import br.com.diecastcollector.feature.transfer.ImportViewModel
import br.com.diecastcollector.testing.WindowSizeFrame
import br.com.diecastcollector.ui.theme.DiecastTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Acessibilidade da mensagem de recusa (T025, NFR-1207, SC-1210).
 *
 * Com fonte do sistema em 200%, a mensagem continua legível, o botão de fechar mantém alvo de
 * toque ≥ 48 dp e o texto tem rótulo semântico. O contraste é calculado sobre as cores do tema
 * (texto sobre superfície), não sobre captura, como o `ContrastAssert` já faz no projeto.
 */
@RunWith(AndroidJUnit4::class)
class ImportAccessibilityTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun mensagemDeRecusaLegivelComFonte200PorCento() {
        render(fontScale = 2f)

        composeRule.onNodeWithText("Não foi possível importar").assertIsDisplayed()
        composeRule.onNodeWithText(FileFailure.DTD.message, substring = true).assertIsDisplayed()
    }

    @Test
    fun botaoFecharMantemAlvoDeToqueDe48Dp() {
        render(fontScale = 2f)

        val bounds = composeRule.onNodeWithText("Fechar").getUnclippedBoundsInRoot()
        val height = bounds.bottom - bounds.top
        assertTrue(
            "Alvo de toque do botão Fechar tem $height",
            height.value >= 48f,
        )
    }

    @Test
    fun textoDaRecusaTemRotuloSemantico() {
        render(fontScale = 1f)

        // O nó expõe o texto como rótulo semântico para leitores de tela.
        composeRule.onNodeWithText(FileFailure.DTD.message, substring = true).assertExists()
    }

    @Test
    fun contrasteDoTextoDeRecusaAtendeWcag() {
        var onSurface: Color = Color.Unspecified
        var surface: Color = Color.Unspecified
        var onSurfaceVariant: Color = Color.Unspecified
        val state = mutableStateOf(ImportViewModel.State(failure = FileFailure.DTD.message))

        composeRule.setContent {
            DiecastTheme {
                onSurface = MaterialTheme.colorScheme.onSurface
                surface = MaterialTheme.colorScheme.surface
                onSurfaceVariant = MaterialTheme.colorScheme.onSurfaceVariant
                WindowSizeFrame(width = 360.dp, fontScale = 1f) {
                    ImportContent(
                        state = state.value,
                        onBack = {},
                        onPick = {},
                        onSaveErrors = {},
                        onImport = {},
                        onDismissMessage = {},
                    )
                }
            }
        }
        composeRule.waitForIdle()

        ContrastAssert.assertContrast("título de recusa", onSurface, surface)
        ContrastAssert.assertContrast("detalhe da recusa", onSurfaceVariant, surface)
    }

    private fun render(fontScale: Float) {
        val state = mutableStateOf(ImportViewModel.State(failure = FileFailure.DTD.message))
        composeRule.setContent {
            DiecastTheme {
                WindowSizeFrame(width = 360.dp, fontScale = fontScale) {
                    ImportContent(
                        state = state.value,
                        onBack = {},
                        onPick = {},
                        onSaveErrors = {},
                        onImport = {},
                        onDismissMessage = {},
                    )
                }
            }
        }
        composeRule.waitForIdle()
    }
}
