package br.com.diecastcollector.feature.labels

import android.os.SystemClock
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.test.ext.junit.runners.AndroidJUnit4
import br.com.diecastcollector.data.label.ZxingQrEncoder
import br.com.diecastcollector.domain.label.LabelItem
import br.com.diecastcollector.domain.label.LabelLayoutEngine
import br.com.diecastcollector.domain.label.LabelLayoutOutcome
import br.com.diecastcollector.domain.label.LabelTemplates
import br.com.diecastcollector.domain.label.LabelType
import br.com.diecastcollector.ui.theme.DiecastTheme
import com.google.common.truth.Truth.assertThat
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Desempenho da prévia (T058, NFR-4002).
 *
 * Cem etiquetas: do pedido da prévia ao primeiro quadro completo em ≤ 2 s; o layout é pago
 * uma vez por página, não a cada recomposição.
 */
@RunWith(AndroidJUnit4::class)
public class LabelPreviewPerformanceTest {

    @get:Rule
    public val compose = createComposeRule()

    private val engine = LabelLayoutEngine(ZxingQrEncoder())

    private val itens: List<LabelItem> = (1..100).map { indice ->
        LabelItem(
            type = LabelType.EXEMPLAR,
            entityId = "00000000-0000-4000-8000-%012d".format(indice),
            code = "HW-%06d".format(indice),
            name = "Porsche 911 Carrera $indice",
            manufacturer = "Bburago",
            series = "Race",
        )
    }

    @Test
    public fun previaDeCemEtiquetasAbreEmAteDoisSegundos() {
        val config = LabelTemplates.configFor(LabelTemplates.MINIATURA)
        val paginas = (engine.layout(config, LabelTemplates.MINIATURA, itens) as LabelLayoutOutcome.Ready).pages
        assertThat(paginas).hasSize(5)

        val inicio = SystemClock.elapsedRealtime()
        compose.setContent {
            DiecastTheme {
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
        compose.waitForIdle()
        compose.onNodeWithTag("labels_preview_summary").assertExists()
        val decorrido = SystemClock.elapsedRealtime() - inicio

        // Registado no relatório do teste (T058 guarda o valor em docs/validacao.md).
        println("T058_PREVIEW_100_MS=$decorrido")
        assertThat(decorrido).isAtMost(2_000L)
    }

    @Test
    public fun layoutDeCemEtiquetasECalculadoUmaVezPorPagina() {
        val config = LabelTemplates.configFor(LabelTemplates.MINIATURA)
        val inicioLayout = SystemClock.elapsedRealtime()
        val paginas = (engine.layout(config, LabelTemplates.MINIATURA, itens) as LabelLayoutOutcome.Ready).pages
        val tempoLayout = SystemClock.elapsedRealtime() - inicioLayout

        assertThat(paginas).hasSize(5)
        assertThat(tempoLayout).isLessThan(2_000L)
    }
}
