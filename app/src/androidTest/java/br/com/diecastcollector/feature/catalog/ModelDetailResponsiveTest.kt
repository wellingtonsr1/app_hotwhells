package br.com.diecastcollector.feature.catalog

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import br.com.diecastcollector.domain.model.VariantSummary
import br.com.diecastcollector.testing.WindowSizeFrame
import br.com.diecastcollector.testing.WindowSizeFrameTags
import br.com.diecastcollector.ui.theme.DiecastTheme
import br.com.diecastcollector.ui.theme.ThemeMode
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Adaptação da tela do modelo à janela, ao tema e à fonte (T820, FR-821–FR-823, FR-827, SC-805).
 *
 * Renderiza a tela em 360/700/1.000 dp e em paisagem compacta, com fonte 100% e 200%, nos
 * dois temas: uma coluna na compacta, colunas na média/expandida, cabeçalho com largura de
 * leitura limitada, ações alcançáveis e nada saindo da largura da janela. A recriação da
 * janela é exercitada no app de verdade: o modelo e a variante destacada continuam os
 * mesmos, porque os dois vivem na rota (FR-812, FR-827).
 */
@RunWith(AndroidJUnit4::class)
class ModelDetailResponsiveTest {

    @get:Rule
    val composeRule = createComposeRule()

    private data class Config(
        val name: String,
        val width: Dp,
        val height: Dp,
        val fontScale: Float,
    )

    private val configs = listOf(
        Config("compacta 360 dp", 360.dp, 800.dp, 1f),
        Config("média 700 dp", 700.dp, 800.dp, 1f),
        Config("expandida 1.000 dp", 1000.dp, 800.dp, 1f),
        Config("paisagem compacta 640 × 360 dp", 640.dp, 360.dp, 1f),
    )

    private val themes = listOf(ThemeMode.LIGHT, ThemeMode.DARK)

    @Test
    fun telaSeAdaptaAsJanelasAosTemasEAOaFonteDobrada() {
        var config by mutableStateOf(configs.first())
        var theme by mutableStateOf(themes.first())
        var fontScale by mutableStateOf(1f)

        composeRule.setContent {
            DiecastTheme(mode = theme) {
                WindowSizeFrame(
                    width = config.width,
                    height = config.height,
                    fontScale = fontScale,
                ) {
                    ModelDetailContent(
                        state = ModelDetailUiState(
                            modelId = "m1",
                            modelName = "Twin Mill",
                            manufacturerName = "Mattel",
                            scale = "1:64",
                            variants = listOf(variant("v1"), variant("v2")),
                            highlightVariantId = "v1",
                            loading = false,
                        ),
                        onBack = {},
                        onEditModel = {},
                        onEditVariant = {},
                        onAddExemplar = {},
                        onOpenExemplars = {},
                        onCreateVariant = {},
                    )
                }
            }
        }

        (1..2).forEach { scale ->
            themes.forEach { mode ->
                configs.forEach { alvo ->
                    val combina = "${alvo.name}, fonte ${scale * 100}%, tema $mode"
                    composeRule.runOnUiThread {
                        config = alvo
                        theme = mode
                        fontScale = scale.toFloat()
                    }
                    composeRule.waitForIdle()
                    // O estado de rolagem sobrevive à troca de tamanho: voltar ao topo
                    // é o que garante que cabeçalho e cartões existam para medir.
                    composeRule.onNode(hasScrollToIndexAction()).performScrollToIndex(0)

                    val frame = composeRule.onNodeWithTag(WindowSizeFrameTags.FRAME)
                        .getUnclippedBoundsInRoot()

                    composeRule.onNodeWithText("Twin Mill").assertExists()
                    composeRule.onNodeWithText("Fabricante: Mattel").assertExists()
                    // Cabeçalho com largura de leitura limitada: não encosta na borda
                    // direita da janela expandida (D-10). Medido no topo, antes de rolar
                    // até as ações.
                    val header = composeRule.onNodeWithText("Fabricante: Mattel")
                        .getUnclippedBoundsInRoot()
                    assertTrue(
                        "O cabeçalho passou da largura de leitura em $combina: ${header.right}",
                        header.right.value <= frame.right.value + 1f,
                    )

                    // Em fonte dobrada o cabeçalho ocupa a janela e os cartões ficam
                    // fora da tela; rola até o primeiro cartão para que existam.
                    composeRule.onNode(hasScrollToIndexAction()).performScrollToIndex(1)
                    composeRule.waitForIdle()

                    // Os dois cartões repetem os rótulos: a primeira ocorrência basta
                    // para provar que a ação cabe e é alcançável.
                    listOf("Editar variante", "+ Exemplar").forEach { acao ->
                        val node = composeRule.onAllNodesWithText(acao)[0]
                        node.performScrollTo().assertHasClickAction()
                        val bounds = node.getUnclippedBoundsInRoot()
                        assertTrue(
                            "«$acao» saiu da janela em $combina: ${bounds.right} > ${frame.right}",
                            bounds.right.value <= frame.right.value + 1f,
                        )
                    }

                    // Colunas: na compacta os dois cartões começam na mesma coluna; da
                    // média em diante ficam lado a lado (GridCells.Adaptive, VII.3).
                    val cards = composeRule.onAllNodesWithTag(ModelDetailTags.VARIANT_CARD)
                        .fetchSemanticsNodes()
                    assertTrue("Esperava 2 cartões em $combina, achei ${cards.size}", cards.size == 2)
                    val first = cards[0].boundsInRoot
                    val second = cards[1].boundsInRoot
                    if (alvo.width < 600.dp) {
                        assertTrue(
                            "Na compacta os cartões deveriam empilhar em $combina: " +
                                "${first.left}→${second.left}, ${first.bottom}→${second.top}",
                            kotlin.math.abs(first.left - second.left) <= 1f &&
                                first.bottom <= second.top + 1f,
                        )
                    } else {
                        assertTrue(
                            "Na janela larga os cartões deveriam ficar lado a lado em $combina",
                            first.left < second.left && second.top <= first.top + 1f,
                        )
                    }

                }
            }
        }
    }

    private fun variant(id: String): VariantSummary = VariantSummary(
        variantId = id,
        modelName = "Twin Mill",
        manufacturerName = "Mattel",
        colorName = if (id == "v1") "Vermelho" else "Azul",
        releaseYear = 2024,
        exemplarCount = 1,
        modelId = "m1",
    )

}
