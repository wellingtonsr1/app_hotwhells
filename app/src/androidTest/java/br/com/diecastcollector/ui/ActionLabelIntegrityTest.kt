package br.com.diecastcollector.ui

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.dp
import androidx.test.platform.app.InstrumentationRegistry
import br.com.diecastcollector.R
import br.com.diecastcollector.testing.WindowSizeFrame
import br.com.diecastcollector.ui.components.ActionEmphasis
import br.com.diecastcollector.ui.components.AppActionButton
import br.com.diecastcollector.ui.theme.DiecastTheme
import br.com.diecastcollector.ui.theme.ThemeMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/**
 * Integridade do rótulo do botão (SPEC 022, seção 15 — T13/T14).
 *
 * O texto do rótulo tem de caber inteiro dentro do botão: nada de corte, elipse ou saída
 * da borda, em 360 dp, com fonte 100% e com fonte 200%.
 */
class ActionLabelIntegrityTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val strings: android.content.res.Resources
        get() = InstrumentationRegistry.getInstrumentation().targetContext.resources

    /** Rótulo longo real do app: quinze letras e um acento. */
    private val rotuloLongo: String
        get() = strings.getString(R.string.duplicates_negotiate_action)

    private fun renderizaBotao(rotulo: String, fonte: Float) {
        composeRule.setContent {
            DiecastTheme(mode = ThemeMode.LIGHT) {
                WindowSizeFrame(width = 360.dp, fontScale = fonte) {
                    AppActionButton(
                        label = rotulo,
                        emphasis = ActionEmphasis.PRIMARY,
                        onClick = {},
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
        composeRule.waitForIdle()
    }

    private fun confereRotuloDentroDoBotao(rotulo: String) {
        val botao = composeRule
            .onNode(hasText(rotulo) and hasClickAction())
            .getUnclippedBoundsInRoot()
        val texto = composeRule
            .onNodeWithText(rotulo, useUnmergedTree = true)
            .getUnclippedBoundsInRoot()

        assertTrue(
            "Rótulo saiu à esquerda: texto=${texto.left} botão=${botao.left}",
            texto.left >= botao.left,
        )
        assertTrue(
            "Rótulo saiu à direita: texto=${texto.right} botão=${botao.right}",
            texto.right <= botao.right,
        )
        assertTrue(
            "Rótulo saiu em cima: texto=${texto.top} botão=${botao.top}",
            texto.top >= botao.top,
        )
        assertTrue(
            "Rótulo saiu embaixo: texto=${texto.bottom} botão=${botao.bottom}",
            texto.bottom <= botao.bottom,
        )
        assertTrue(
            "Botão abaixo de 48 dp: ${botao.bottom - botao.top}",
            (botao.bottom - botao.top).value >= 48f,
        )
    }

    @Test
    fun rotuloLongoFicaInteiroNoBotaoEm360Dp() {
        renderizaBotao(rotuloLongo, 1f)

        composeRule.onNodeWithText(rotuloLongo).assertIsDisplayed()
        confereRotuloDentroDoBotao(rotuloLongo)
        // Sem elipse: o nó do rótulo continua com o texto completo.
        assertEquals(
            rotuloLongo,
            composeRule.onNodeWithText(rotuloLongo, useUnmergedTree = true)
                .fetchSemanticsNode()
                .config[androidx.compose.ui.semantics.SemanticsProperties.Text]
                .first()
                .text,
        )
    }

    @Test
    fun rotuloLongoFicaInteiroComFonteDobrada() {
        renderizaBotao(rotuloLongo, 2f)

        composeRule.onNodeWithText(rotuloLongo).assertIsDisplayed()
        confereRotuloDentroDoBotao(rotuloLongo)
    }

    @Test
    fun rotuloCurtoNaoDeixaDeCaberComFonteDobrada() {
        val curto = strings.getString(R.string.locations_save)
        renderizaBotao(curto, 2f)

        confereRotuloDentroDoBotao(curto)
    }

    @Test
    fun fabEstendidoComportaORotuloInteiroEm360Dp() {
        confereFab(360)
    }

    @Test
    fun fabEstendidoComportaORotuloInteiroNoTablet() {
        confereFab(1000)
    }

    /** FAB estendido: o rótulo fica dentro do componente e a altura respeita o mínimo. */
    private fun confereFab(largura: Int) {
        val rotulo = strings.getString(R.string.exemplars_add)
        composeRule.setContent {
            DiecastTheme(mode = ThemeMode.LIGHT) {
                WindowSizeFrame(width = largura.dp) {
                    ExtendedFloatingActionButton(onClick = {}) {
                        Text(rotulo)
                    }
                }
            }
        }
        composeRule.waitForIdle()

        val fab = composeRule.onNode(hasClickAction()).getUnclippedBoundsInRoot()
        val texto = composeRule
            .onNodeWithText(rotulo, useUnmergedTree = true)
            .getUnclippedBoundsInRoot()
        assertTrue(
            "Rótulo saiu do FAB à direita em $largura dp",
            texto.right <= fab.right,
        )
        assertTrue(
            "Rótulo saiu do FAB à esquerda em $largura dp",
            texto.left >= fab.left,
        )
        assertTrue(
            "FAB abaixo de 56 dp em $largura dp: ${fab.bottom - fab.top}",
            (fab.bottom - fab.top).value >= 56f,
        )
    }
}
