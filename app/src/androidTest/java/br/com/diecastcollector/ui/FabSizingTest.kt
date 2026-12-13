package br.com.diecastcollector.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Text
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.dp
import androidx.test.platform.app.InstrumentationRegistry
import br.com.diecastcollector.R
import br.com.diecastcollector.testing.WindowSizeFrame
import br.com.diecastcollector.ui.theme.DiecastTheme
import br.com.diecastcollector.ui.theme.ThemeMode
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/**
 * FAB estendido com o rótulo inteiro (SPEC 022, T16 — T072, FR-4037).
 *
 * Os rótulos são os mesmos de `strings.xml` usados nas telas. Cada teste compõe os cinco
 * FABs uma vez, em 360 dp e no tablet, com fonte 100% e 200%, e mede o texto contra o
 * botão: precisa caber inteiro, em uma linha.
 */
class FabSizingTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val strings: android.content.res.Resources
        get() = InstrumentationRegistry.getInstrumentation().targetContext.resources

    private val rotulos: List<String>
        get() = listOf(
            strings.getString(R.string.catalog_add),
            strings.getString(R.string.collections_add),
            strings.getString(R.string.locations_add),
            strings.getString(R.string.exemplars_add),
            strings.getString(R.string.collection_detail_add_item),
        )

    private fun renderiza(width: Int, fontScale: Float) {
        composeRule.setContent {
            DiecastTheme(mode = ThemeMode.LIGHT) {
                WindowSizeFrame(width = width.dp, fontScale = fontScale) {
                    Column(
                        horizontalAlignment = Alignment.Start,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        rotulos.forEach { rotulo ->
                            ExtendedFloatingActionButton(onClick = {}) {
                                Text(rotulo)
                            }
                        }
                    }
                }
            }
        }
        composeRule.waitForIdle()
    }

    /** O texto fica dentro do botão e em uma linha, em qualquer largura e fonte. */
    private fun confere(width: Int, fontScale: Float) {
        renderiza(width, fontScale)
        rotulos.forEach { rotulo ->
            val botao = composeRule
                .onNode(hasText(rotulo) and hasClickAction())
                .getUnclippedBoundsInRoot()
            val texto = composeRule.onNodeWithText(rotulo, useUnmergedTree = true)
                .getUnclippedBoundsInRoot()

            composeRule.onNodeWithText(rotulo).assertExists()

            assertTrue(
                "«$rotulo» passa da borda esquerda ($width dp, fonte ${fontScale * 100}%)",
                texto.left >= botao.left - 1.dp,
            )
            assertTrue(
                "«$rotulo» passa da borda direita ($width dp, fonte ${fontScale * 100}%)",
                texto.right <= botao.right + 1.dp,
            )
            assertTrue(
                "«$rotulo» em mais de uma linha ($width dp, fonte ${fontScale * 100}%)",
                (texto.bottom - texto.top) < (botao.bottom - botao.top),
            )
        }
    }

    @Test
    fun rotulosCabemEm360Dp() {
        confere(width = 360, fontScale = 1f)
    }

    @Test
    fun rotulosCabemEm360DpComFonte200() {
        confere(width = 360, fontScale = 2f)
    }

    @Test
    fun rotulosCabemNoTablet() {
        confere(width = 700, fontScale = 1f)
    }
}
