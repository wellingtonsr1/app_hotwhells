package br.com.diecastcollector.appearance

import androidx.compose.material3.Text
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.test.ext.junit.runners.AndroidJUnit4
import br.com.diecastcollector.ui.components.FilterChip
import br.com.diecastcollector.ui.theme.DiecastTheme
import br.com.diecastcollector.ui.theme.ThemeMode
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Regra de cor da opção selecionada: laranja no tema claro, ciano (#4DD0E1) no escuro.
 *
 * A cor é lida do bitmap renderizado do próprio chip, não do token: assim o teste falha se
 * o componente voltar a usar o papel de ação (vermelho) ou o cinza de container.
 */
@RunWith(AndroidJUnit4::class)
class SelectionColorTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun opcaoSelecionadaFicaLaranjaNoTemaClaro() {
        assertEquals(
            "chip selecionado no tema claro",
            0xFFF26B21.toInt(),
            renderedChipColor(ThemeMode.LIGHT),
        )
    }

    @Test
    fun opcaoSelecionadaFicaCianoNoTemaEscuro() {
        assertEquals(
            "chip selecionado no tema escuro",
            0xFF4DD0E1.toInt(),
            renderedChipColor(ThemeMode.DARK),
        )
    }

    private fun renderedChipColor(mode: ThemeMode): Int {
        composeRule.setContent {
            DiecastTheme(mode = mode) {
                FilterChip(
                    selected = true,
                    onClick = {},
                    label = { Text("Selecionado") },
                )
            }
        }
        composeRule.waitForIdle()

        val bitmap = composeRule.onNodeWithText("Selecionado")
            .captureToImage()
            .asAndroidBitmap()
        // Canto esquerdo do chip: longe do texto e dentro da área sólida do container.
        return bitmap.getPixel(bitmap.width / 8, bitmap.height / 2)
    }
}
