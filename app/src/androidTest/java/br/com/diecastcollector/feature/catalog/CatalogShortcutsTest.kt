package br.com.diecastcollector.feature.catalog

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import br.com.diecastcollector.testing.WindowSizeFrame
import br.com.diecastcollector.ui.theme.DiecastTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/**
 * Barra de atalhos do Catálogo (spec 022, FR-4033/FR-4038/FR-4048/FR-4054).
 *
 * Na tela compacta os atalhos quebram em linhas — nunca rolam na horizontal nem cortam
 * o rótulo. «Ler etiqueta» e «Etiquetar resultados» ficam no menu de três pontos do topo.
 */
class CatalogShortcutsTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun atalhosQuebramEmLinhasSemRolagemHorizontal() {
        show(incompleteCount = 2)

        val rolagemHorizontal = composeRule.onAllNodes(
            SemanticsMatcher("rolagem horizontal") { node ->
                node.config.getOrNull(SemanticsProperties.HorizontalScrollAxisRange) != null
            },
        ).fetchSemanticsNodes()
        assertEquals(0, rolagemHorizontal.size)

        composeRule.onNodeWithText("Incompletos (2)").assertIsDisplayed()
        composeRule.onNodeWithText("Coleções").assertIsDisplayed()
        composeRule.onNodeWithText("Duplicados").assertIsDisplayed()
        composeRule.onNodeWithText("Anúncios").assertIsDisplayed()
        // «Código de barras» fica no menu do topo para a linha de atalhos caber no telefone.
        composeRule.onNodeWithText("Código de barras").assertDoesNotExist()
        composeRule.onNodeWithContentDescription("Mais ações").performClick()
        composeRule.onNodeWithText("Código de barras").assertIsDisplayed()
    }

    @Test
    fun atalhosDeEtiquetaFicamNoMenuDoTopo() {
        show(incompleteCount = 0)

        composeRule.onNodeWithText("Ler etiqueta").assertDoesNotExist()
        composeRule.onNodeWithText("Etiquetar resultados").assertDoesNotExist()

        composeRule.onNodeWithContentDescription("Mais ações").performClick()

        composeRule.onNodeWithText("Ler etiqueta").assertIsDisplayed()
        composeRule.onNodeWithText("Etiquetar resultados").assertIsDisplayed()
    }

    @Test
    fun etiquetarResultadosNoMenuChamaAAcao() {
        var etiquetou = false
        show(incompleteCount = 0, onLabel = { etiquetou = true })

        composeRule.onNodeWithContentDescription("Mais ações").performClick()
        composeRule.onNodeWithText("Etiquetar resultados").performClick()

        composeRule.runOnIdle { assertTrue(etiquetou) }
        composeRule.onNodeWithText("Etiquetar resultados").assertDoesNotExist()
    }

    @Test
    fun lerEtiquetaNoMenuAbreALeitura() {
        var leu = false
        show(incompleteCount = 0, onOpenLabelScan = { leu = true })

        composeRule.onNodeWithContentDescription("Mais ações").performClick()
        composeRule.onNodeWithText("Ler etiqueta").performClick()

        composeRule.runOnIdle { assertTrue(leu) }
        composeRule.onNodeWithText("Ler etiqueta").assertDoesNotExist()
    }

    private fun show(
        incompleteCount: Int,
        onLabel: () -> Unit = {},
        onOpenLabelScan: () -> Unit = {},
    ) {
        composeRule.setContent {
            DiecastTheme {
                WindowSizeFrame(width = 360.dp) {
                    CatalogContent(
                        state = CatalogUiState(
                            variants = emptyList(),
                            loading = false,
                            incompleteCount = incompleteCount,
                        ),
                        onLabel = onLabel,
                        onOpenLabelScan = onOpenLabelScan,
                        onVariantClick = {},
                        onOpenExemplars = {},
                        onCreateEntry = {},
                    )
                }
            }
        }
    }
}
