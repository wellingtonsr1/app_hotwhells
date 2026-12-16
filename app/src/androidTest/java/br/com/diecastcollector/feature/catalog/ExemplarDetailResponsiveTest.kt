package br.com.diecastcollector.feature.catalog

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import br.com.diecastcollector.domain.model.Condition
import br.com.diecastcollector.domain.model.ExemplarStatus
import br.com.diecastcollector.domain.model.PackagingCondition
import br.com.diecastcollector.testing.WindowSizeFrame
import br.com.diecastcollector.testing.WindowSizeFrameTags
import br.com.diecastcollector.ui.theme.DiecastTheme
import br.com.diecastcollector.ui.theme.ThemeMode
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Ficha e tela «Editar exemplar» em classes de janela, tema e fonte (T024, FR-5022–FR-5024,
 * SC-006).
 *
 * Renderiza as duas telas em 360/700/1.000 dp, paisagem compacta e fonte 200%, nos temas
 * claro e escuro: título e ações continuam legíveis e alcançáveis, os botões têm alvo de
 * toque ≥ 48 dp e nada passa da largura da janela.
 */
@RunWith(AndroidJUnit4::class)
class ExemplarDetailResponsiveTest {

    @get:Rule
    val compose = createComposeRule()

    private data class Config(
        val nome: String,
        val width: Dp,
        val height: Dp,
        val fontScale: Float,
    )

    private val configs = listOf(
        Config("compacta 360 dp", 360.dp, 800.dp, 1f),
        Config("média 700 dp", 700.dp, 800.dp, 1f),
        Config("expandida 1.000 dp", 1000.dp, 800.dp, 1f),
        Config("paisagem compacta 640 × 360 dp", 640.dp, 360.dp, 1f),
        Config("compacta 360 dp com fonte 200%", 360.dp, 800.dp, 2f),
    )

    private val themes = listOf(ThemeMode.LIGHT, ThemeMode.DARK)

    @Test
    fun fichaMantemTituloEAcoesEmTodasAsJanelasTemasEFontes() {
        var config by mutableStateOf(configs.first())
        var theme by mutableStateOf(themes.first())

        compose.setContent {
            DiecastTheme(mode = theme) {
                WindowSizeFrame(
                    width = config.width,
                    height = config.height,
                    fontScale = config.fontScale,
                ) {
                    ExemplarDetailContent(
                        state = detailState(),
                        contentPadding = PaddingValues(0.dp),
                    )
                }
            }
        }

        themes.forEach { mode ->
            configs.forEach { alvo ->
                val cenario = "${alvo.nome}, tema $mode"
                compose.runOnUiThread {
                    config = alvo
                    theme = mode
                }
                compose.waitForIdle()

                val frame = compose.onNodeWithTag(WindowSizeFrameTags.FRAME)
                    .getUnclippedBoundsInRoot()

                compose.onNodeWithText("HW-000001").assertExists()
                compose.onNodeWithText("Etiqueta").assertHasClickAction()
                val lapis = compose.onNodeWithTag("exemplar_edit").assertHasClickAction()
                val lapisBounds = lapis.getUnclippedBoundsInRoot()
                assertTrue(
                    "Lápis saiu da janela em $cenario: ${lapisBounds.right} > ${frame.right}",
                    lapisBounds.right.value <= frame.right.value + 1f,
                )
                alvoDeToque("exemplar_edit", cenario)

                // Ações do fim do conteúdo continuam alcançáveis e dentro da largura.
                listOf("Arquivar exemplar", "Excluir definitivamente").forEach { acao ->
                    val node = compose.onNodeWithText(acao).performScrollTo()
                    node.assertExists()
                    alvoDeToque(node, cenario, texto = acao)
                    val bounds = node.getUnclippedBoundsInRoot()
                    assertTrue(
                        "«$acao» saiu da janela em $cenario: ${bounds.right} > ${frame.right}",
                        bounds.right.value <= frame.right.value + 1f,
                    )
                }
            }
        }
    }

    @Test
    fun edicaoMantemCamposEBotoesEmTodasAsJanelasTemasEFontes() {
        var config by mutableStateOf(configs.first())
        var theme by mutableStateOf(themes.first())

        compose.setContent {
            DiecastTheme(mode = theme) {
                WindowSizeFrame(
                    width = config.width,
                    height = config.height,
                    fontScale = config.fontScale,
                ) {
                    ExemplarEditContent(
                        state = detailState().copy(
                            condition = Condition.LOOSE,
                            originalCondition = Condition.SEALED,
                        ),
                        snackbarHostState = remember { SnackbarHostState() },
                    )
                }
            }
        }

        themes.forEach { mode ->
            configs.forEach { alvo ->
                val cenario = "${alvo.nome}, tema $mode"
                compose.runOnUiThread {
                    config = alvo
                    theme = mode
                }
                compose.waitForIdle()

                val frame = compose.onNodeWithTag(WindowSizeFrameTags.FRAME)
                    .getUnclippedBoundsInRoot()

                compose.onNodeWithText("Editar exemplar HW-000001").assertExists()
                compose.onNodeWithTag("exemplar_edit_save").assertIsEnabled()
                compose.onNodeWithTag("exemplar_edit_cancel").assertIsEnabled()

                listOf("exemplar_edit_save" to "Salvar alterações", "exemplar_edit_cancel" to "Cancelar")
                    .forEach { (tag, rotulo) ->
                        alvoDeToque(tag, cenario, texto = rotulo)
                        val bounds = compose.onNodeWithTag(tag).getUnclippedBoundsInRoot()
                        assertTrue(
                            "«$rotulo» saiu da janela em $cenario: ${bounds.right} > ${frame.right}",
                            bounds.right.value <= frame.right.value + 1f,
                        )
                    }
            }
        }
    }

    @Test
    fun edicaoSemPendenciaMantemSalvarDesabilitado() {
        compose.setContent {
            DiecastTheme(mode = ThemeMode.DARK) {
                WindowSizeFrame(width = 360.dp, height = 800.dp, fontScale = 2f) {
                    ExemplarEditContent(
                        state = detailState(),
                        snackbarHostState = remember { SnackbarHostState() },
                    )
                }
            }
        }
        compose.waitForIdle()

        compose.onNodeWithText("Editar exemplar HW-000001").assertExists()
        compose.onNodeWithTag("exemplar_edit_save").assertIsNotEnabled()
        compose.onNodeWithTag("exemplar_edit_cancel").assertIsEnabled()
    }

    private fun detailState(): ExemplarDetailUiState = ExemplarDetailUiState(
        exemplarId = "e1",
        internalCode = "HW-000001",
        status = ExemplarStatus.OWNED,
        condition = Condition.SEALED,
        originalCondition = Condition.SEALED,
        packagingCondition = PackagingCondition.OPENED,
        originalPackaging = PackagingCondition.OPENED,
        notes = "Na caixa",
        originalNotes = "Na caixa",
        loading = false,
    )

    private fun alvoDeToque(
        tag: String,
        cenario: String,
        texto: String = tag,
    ) {
        val alvo = compose.onNodeWithTag(tag).fetchSemanticsNode().touchBoundsInRoot
        val minimo = 48f * compose.density.density
        assertTrue(
            "Alvo de «$texto» em $cenario tem ${alvo.height} px, esperado ao menos $minimo px",
            alvo.height >= minimo - 1f,
        )
    }

    private fun alvoDeToque(
        node: androidx.compose.ui.test.SemanticsNodeInteraction,
        cenario: String,
        texto: String,
    ) {
        val alvo = node.fetchSemanticsNode().touchBoundsInRoot
        val minimo = 48f * compose.density.density
        assertTrue(
            "Alvo de «$texto» em $cenario tem ${alvo.height} px, esperado ao menos $minimo px",
            alvo.height >= minimo - 1f,
        )
    }
}
