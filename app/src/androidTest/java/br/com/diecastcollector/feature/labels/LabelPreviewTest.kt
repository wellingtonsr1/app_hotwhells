package br.com.diecastcollector.feature.labels

import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import br.com.diecastcollector.data.label.ZxingQrEncoder
import br.com.diecastcollector.domain.label.LabelItem
import br.com.diecastcollector.domain.label.LabelLayoutEngine
import br.com.diecastcollector.domain.label.LabelLayoutOutcome
import br.com.diecastcollector.domain.label.LabelPage
import br.com.diecastcollector.domain.label.LabelTemplates
import br.com.diecastcollector.domain.label.LabelType
import com.google.common.truth.Truth.assertThat
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Prévia do lote (T032, T16, SC-4006).
 *
 * A prévia mostra a mesma composição que o PDF exporta: a contagem de etiquetas e de páginas
 * tem de coincidir com o resultado do motor de layout.
 */
@RunWith(AndroidJUnit4::class)
public class LabelPreviewTest {

    @get:Rule
    public val compose = createComposeRule()

    private val engine = LabelLayoutEngine(ZxingQrEncoder())

    private fun itens(quantidade: Int): List<LabelItem> = (1..quantidade).map { indice ->
        LabelItem(
            type = LabelType.EXEMPLAR,
            entityId = "00000000-0000-4000-8000-%012d".format(indice),
            code = "HW-%06d".format(indice),
            name = "Porsche 911 $indice",
        )
    }

    private fun paginas(itens: List<LabelItem>): List<LabelPage> {
        val config = LabelTemplates.configFor(LabelTemplates.MINIATURA)
        return (engine.layout(config, LabelTemplates.MINIATURA, itens) as LabelLayoutOutcome.Ready).pages
    }

    @Test
    public fun previaMostraAContagemIgualADoPdf() {
        val itens = itens(30)
        val paginas = paginas(itens)

        compose.setContent {
            LabelPreviewContent(
                pages = paginas,
                state = LabelsUiState(available = itens, selectedIds = itens.map { it.entityId }),
                onExport = {},
                onAdjust = {},
                onPageChange = {},
            )
        }

        assertThat(paginas).hasSize(2)
        compose.onNodeWithTag("labels_preview_summary").assertTextEquals("30 etiquetas · 2 páginas")
        compose.onNodeWithTag("labels_preview_page_1").assertExists()
    }

    @Test
    public fun trocaDePaginaMostraAProximaFolha() {
        val itens = itens(30)
        val paginas = paginas(itens)
        var pedida = 0

        compose.setContent {
            LabelPreviewContent(
                pages = paginas,
                state = LabelsUiState(
                    available = itens,
                    selectedIds = itens.map { it.entityId },
                    pageIndex = 0,
                ),
                onExport = {},
                onAdjust = {},
                onPageChange = { pedida = it },
            )
        }

        compose.onNodeWithTag("labels_next_page").performClick()

        assertThat(pedida).isEqualTo(1)
        compose.onNodeWithText("Página 1 de 2").assertExists()
    }

    @Test
    public fun ajustarVoltaSemPerderAConfiguracao() {
        val itens = itens(2)
        var voltou = false
        val config = LabelTemplates.configFor(LabelTemplates.MINIATURA).copy(marginMm = 8f)

        compose.setContent {
            LabelPreviewContent(
                pages = paginas(itens),
                state = LabelsUiState(
                    available = itens,
                    selectedIds = itens.map { it.entityId },
                    config = config,
                ),
                onExport = {},
                onAdjust = { voltou = true },
                onPageChange = {},
            )
        }

        compose.onNodeWithTag("labels_adjust").performClick()

        assertThat(voltou).isTrue()
        assertThat(config.marginMm).isWithin(0.01f).of(8f)
    }

    @Test
    public fun avisoDeTruncamentoApareceNaPrevia() {
        val itens = listOf(
            itens(1).single().copy(name = "Ferrari 250 GTO Berlinetta vermelha edição limitada 1962"),
        )
        val paginas = paginas(itens)

        assertThat(paginas.single().labels.single().truncations).isNotEmpty()

        compose.setContent {
            LabelPreviewContent(
                pages = paginas,
                state = LabelsUiState(available = itens, selectedIds = itens.map { it.entityId }),
                onExport = {},
                onAdjust = {},
                onPageChange = {},
            )
        }

        compose.onNodeWithTag("labels_truncation_warning").assertExists()
    }
}
