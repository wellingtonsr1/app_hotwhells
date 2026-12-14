package br.com.diecastcollector.feature.labels

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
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
 * Tema da prévia (T033, NFR-4006, T24).
 *
 * A folha é papel: fica clara nos dois temas. A interface ao redor continua a seguir o tema,
 * e o aviso de papel simulado fica visível.
 */
@RunWith(AndroidJUnit4::class)
public class LabelPreviewThemeTest {

    @get:Rule
    public val compose = createComposeRule()

    private val itens = (1..3).map { indice ->
        LabelItem(
            type = LabelType.EXEMPLAR,
            entityId = "00000000-0000-4000-8000-%012d".format(indice),
            code = "HW-%06d".format(indice),
            name = "Porsche 911 $indice",
        )
    }

    private fun paginas(): List<LabelPage> = (LabelLayoutEngine(ZxingQrEncoder()).layout(
        LabelTemplates.configFor(LabelTemplates.MINIATURA),
        LabelTemplates.MINIATURA,
        itens,
    ) as LabelLayoutOutcome.Ready).pages

    private fun mostra(escuro: Boolean) {
        compose.setContent {
            MaterialTheme(colorScheme = if (escuro) darkColorScheme() else lightColorScheme()) {
                LabelPreviewContent(
                    pages = paginas(),
                    state = LabelsUiState(available = itens, selectedIds = itens.map { it.entityId }),
                    onExport = {},
                    onAdjust = {},
                    onPageChange = {},
                )
            }
        }
    }

    @Test
    public fun papelClaroNoTemaEscuro() {
        mostra(escuro = true)

        val papel = compose.onNodeWithTag("labels_paper").captureToImage().toPixelMap()
        val luminancia = papel[2, 2].luminance()

        assertThat(luminancia).isGreaterThan(0.7f)
    }

    @Test
    public fun interfaceAoRedorSegueOTema() {
        mostra(escuro = true)
        val fundoEscuro = compose.onNodeWithTag("labels_preview_screen").captureToImage()
            .toPixelMap()[2, 2].luminance()
        val papelEscuro = compose.onNodeWithTag("labels_paper").captureToImage()
            .toPixelMap()[2, 2].luminance()

        assertThat(fundoEscuro).isLessThan(0.5f)
        assertThat(papelEscuro).isGreaterThan(0.7f)
    }

    @Test
    public fun avisoDePapelSimuladoFicaVisivel() {
        mostra(escuro = false)

        compose.onNodeWithTag("labels_light_note").assertExists()
    }
}
