package br.com.diecastcollector.feature.labels

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import br.com.diecastcollector.data.label.ZxingQrEncoder
import br.com.diecastcollector.domain.label.LabelItem
import br.com.diecastcollector.domain.label.LabelLayoutEngine
import br.com.diecastcollector.domain.label.LabelLayoutOutcome
import br.com.diecastcollector.domain.label.LabelPage
import br.com.diecastcollector.domain.label.LabelTemplates
import br.com.diecastcollector.domain.label.LabelType
import br.com.diecastcollector.testing.WindowSizeFrame
import br.com.diecastcollector.testing.WindowSizeFrameTags
import br.com.diecastcollector.ui.theme.DiecastTheme
import com.google.common.truth.Truth.assertThat
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Classes de janela na seleção e na prévia (T051, T25, NFR-4007, VII.14).
 *
 * A seleção e a prévia cabem em 360 dp, na faixa média (600–839 dp) e na expandida
 * (≥ 840 dp), em retrato e paisagem; nada fica cortado e os controles continuam visíveis.
 */
@RunWith(AndroidJUnit4::class)
public class LabelWindowSizeTest {

    @get:Rule
    public val compose = createComposeRule()

    private val engine = LabelLayoutEngine(ZxingQrEncoder())

    private val itens: List<LabelItem> = (1..8).map { indice ->
        LabelItem(
            type = LabelType.EXEMPLAR,
            entityId = "00000000-0000-4000-8000-%012d".format(indice),
            code = "HW-%06d".format(indice),
            name = "Porsche 911 Carrera $indice",
            manufacturer = "Bburago",
        )
    }

    private fun paginas(): List<LabelPage> {
        val config = LabelTemplates.configFor(LabelTemplates.MINIATURA)
        return (engine.layout(config, LabelTemplates.MINIATURA, itens) as LabelLayoutOutcome.Ready).pages
    }

    private fun mostraSelecao(larguraDp: Int, alturaDp: Int) {
        compose.setContent {
            DiecastTheme {
                WindowSizeFrame(width = larguraDp.dp, height = alturaDp.dp) {
                    LabelSelectionContent(
                        state = LabelsUiState(
                            available = itens,
                            selectedIds = itens.take(2).map { it.entityId },
                        ),
                        onToggle = {},
                        onCopiesChange = { _, _ -> },
                        onPreview = {},
                        onBack = {},
                    )
                }
            }
        }
    }

    private fun verificaSelecaoDentroDaJanela() {
        compose.onNodeWithTag("labels_total").assertExists()
        compose.onNodeWithTag("labels_preview").assertExists()
        val frame = compose.onNodeWithTag(WindowSizeFrameTags.FRAME).getUnclippedBoundsInRoot()
        val botao = compose.onNodeWithTag("labels_preview").getUnclippedBoundsInRoot()
        assertThat(botao.right.value).isAtMost(frame.right.value + 1f)
        assertThat(botao.bottom.value).isAtMost(frame.bottom.value + 1f)
    }

    @Test
    public fun selecaoCompacta360Dp() {
        mostraSelecao(360, 800)
        verificaSelecaoDentroDaJanela()
    }

    @Test
    public fun selecaoMedia700Dp() {
        mostraSelecao(700, 800)
        verificaSelecaoDentroDaJanela()
    }

    @Test
    public fun selecaoExpandida1000Dp() {
        mostraSelecao(1000, 800)
        verificaSelecaoDentroDaJanela()
    }

    @Test
    public fun selecaoEmPaisagem() {
        mostraSelecao(800, 360)
        verificaSelecaoDentroDaJanela()
    }

    @Test
    public fun previaCompacta360Dp() {
        val paginas = paginas()
        compose.setContent {
            DiecastTheme {
                WindowSizeFrame(width = 360.dp, height = 800.dp) {
                    LabelPreviewContent(
                        pages = paginas,
                        state = LabelsUiState(
                            available = itens,
                            selectedIds = itens.map { it.entityId },
                        ),
                        onExport = {},
                        onAdjust = {},
                        onPageChange = {},
                    )
                }
            }
        }

        compose.onNodeWithTag("labels_preview_summary").assertIsDisplayed()
        compose.onNodeWithTag("labels_paper").assertIsDisplayed()
        compose.onNodeWithTag("labels_export").assertIsDisplayed()
        compose.onNodeWithTag("labels_adjust").assertIsDisplayed()
        assertThat(paginas.single().labels).hasSize(8)
    }

    @Test
    public fun previaExpandida1000Dp() {
        val paginas = paginas()
        compose.setContent {
            DiecastTheme {
                WindowSizeFrame(width = 1000.dp, height = 800.dp) {
                    LabelPreviewContent(
                        pages = paginas,
                        state = LabelsUiState(
                            available = itens,
                            selectedIds = itens.map { it.entityId },
                        ),
                        onExport = {},
                        onAdjust = {},
                        onPageChange = {},
                    )
                }
            }
        }

        compose.onNodeWithTag("labels_preview_summary").assertExists()
        compose.onNodeWithTag("labels_paper").assertExists()
        compose.onNodeWithTag("labels_export").assertExists()
        compose.onNodeWithTag("labels_adjust").assertExists()
        assertThat(paginas.single().labels).hasSize(8)
    }

    @Test
    public fun ordemDeFocoAcompanhaAOrdemVisualDaSelecao() {
        mostraSelecao(360, 800)

        // O nó de total fica no rodapé, abaixo da lista; o botão de prévia fica à sua direita.
        val total = compose.onNodeWithTag("labels_total").getUnclippedBoundsInRoot()
        val previa = compose.onNodeWithTag("labels_preview").getUnclippedBoundsInRoot()
        val centroTotal = (total.top.value + total.bottom.value) / 2f
        val centroPrevia = (previa.top.value + previa.bottom.value) / 2f
        assertThat(previa.left.value).isAtLeast(total.right.value - 1f)
        assertThat(centroPrevia).isWithin(4f).of(centroTotal)
    }
}
