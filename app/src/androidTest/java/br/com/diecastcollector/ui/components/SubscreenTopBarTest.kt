package br.com.diecastcollector.ui.components

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.dp
import br.com.diecastcollector.testing.WindowSizeFrame
import br.com.diecastcollector.testing.WindowSizeFrameTags
import br.com.diecastcollector.ui.theme.DiecastTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/**
 * Cabeçalho «← Texto»: as medidas de Coleções valem para qualquer tela e largura — seta a
 * 16 dp da borda, título 4 dp depois do alvo de 48 dp e área de 68 dp (16 + 48 + 4).
 */
class SubscreenTopBarTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun mantemAsMedidasDeColecoesEmCelularETablet() {
        var width by mutableStateOf(360.dp)
        composeRule.setContent {
            DiecastTheme {
                WindowSizeFrame(width = width) {
                    SubscreenTopBar(
                        title = "Título",
                        onBack = {},
                        backContentDescription = "Voltar",
                        modifier = Modifier.testTag("cabecalho"),
                    )
                }
            }
        }

        listOf(360.dp, 1000.dp).forEach { target ->
            composeRule.runOnUiThread { width = target }
            composeRule.waitForIdle()

            val frame = composeRule.onNodeWithTag(WindowSizeFrameTags.FRAME)
                .getUnclippedBoundsInRoot()
            val cabecalho = composeRule.onNodeWithTag("cabecalho").getUnclippedBoundsInRoot()
            val seta = composeRule.onNodeWithContentDescription("Voltar")
                .getUnclippedBoundsInRoot()
            val titulo = composeRule.onNodeWithText("Título")
                .getUnclippedBoundsInRoot()

            assertPerto("largura do cabeçalho em $target", target.value, (cabecalho.right - cabecalho.left).value)
            // Alvo de 48 dp com 4 dp de recuo: centro da seta a 28 dp, texto a 56 dp.
            val centroDaSeta = ((seta.left + seta.right) / 2f - cabecalho.left).value
            assertPerto("seta à esquerda em $target", 28f, centroDaSeta)
            assertPerto("título após a seta em $target", 56f, (titulo.left - cabecalho.left).value)
            assertPerto(
                "altura do cabeçalho em $target",
                68f,
                (cabecalho.bottom - cabecalho.top).value,
            )
            assertTrue(
                "título passou da borda em $target: $titulo",
                (cabecalho.right - titulo.right).value >= 16f - 1f,
            )
            assertTrue("cabeçalho fora da moldura em $target", cabecalho.left >= frame.left)
        }
    }

    private fun assertPerto(rotulo: String, esperado: Float, atual: Float) {
        assertTrue("$rotulo: esperado $esperado, medido $atual", kotlin.math.abs(atual - esperado) <= 1.5f)
    }
}
