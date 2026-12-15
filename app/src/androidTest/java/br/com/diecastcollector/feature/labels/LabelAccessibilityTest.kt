package br.com.diecastcollector.feature.labels

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import br.com.diecastcollector.data.label.ZxingQrEncoder
import br.com.diecastcollector.domain.label.LabelItem
import br.com.diecastcollector.domain.label.LabelLayoutEngine
import br.com.diecastcollector.domain.label.LabelLayoutOutcome
import br.com.diecastcollector.domain.label.LabelTemplates
import br.com.diecastcollector.domain.label.LabelType
import br.com.diecastcollector.testing.WindowSizeFrame
import br.com.diecastcollector.ui.TestMeasures
import br.com.diecastcollector.ui.theme.DiecastTheme
import com.google.common.truth.Truth.assertThat
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Acessibilidade da seleção e da prévia (T052, T26, NFR-4005).
 *
 * A prévia expõe QR, código e contagem aos leitores de tela; os alvos de toque têm pelo
 * menos 48 dp; a fonte a 200 % não esconde controles.
 */
@RunWith(AndroidJUnit4::class)
public class LabelAccessibilityTest {

    @get:Rule
    public val compose = createComposeRule()

    private val engine = LabelLayoutEngine(ZxingQrEncoder())

    private val itemComContagem = LabelItem(
        type = LabelType.LOCATION,
        entityId = "0b5d9e10-42c7-4f3a-8e61-7a2c4d8f0b19",
        code = "L-0000-0000",
        name = "Caixa 3",
        path = "Estante A / Caixa 3",
        itemCount = 12,
        countedAt = "14/12/2026",
        locationTypeName = "CAIXA",
    )

    private val itemExemplar = LabelItem(
        type = LabelType.EXEMPLAR,
        entityId = "00000000-0000-4000-8000-000000000001",
        code = "HW-000001",
        name = "Porsche 911",
    )

    @Test
    public fun previaExpoeRotulosDeQrCodigoEContagem() {
        val template = LabelTemplates.CAIXA
        val config = LabelTemplates.configFor(template).copy(labelWidthMm = 200f, labelHeightMm = 60f)
        val paginas = (engine.layout(config, template, listOf(itemComContagem)) as LabelLayoutOutcome.Ready).pages

        compose.setContent {
            DiecastTheme {
                LabelPreviewContent(
                    pages = paginas,
                    state = LabelsUiState(
                        available = listOf(itemComContagem),
                        selectedIds = listOf(itemComContagem.entityId),
                        config = config,
                    ),
                    onExport = {},
                    onAdjust = {},
                    onPageChange = {},
                )
            }
        }

        val descricao = compose.onNodeWithTag("labels_paper")
            .fetchSemanticsNode()
            .config[SemanticsProperties.ContentDescription]
            .joinToString(" ")
        assertThat(descricao).contains("QR")
        assertThat(descricao).contains("Código L-0000-0000")
        assertThat(descricao).contains("12 itens")
        assertThat(descricao).contains("Caixa 3")
    }

    @Test
    public fun alvosDeToqueDaSelecaoTemPeloMenos48Dp() {
        val itens = listOf(itemExemplar)
        compose.setContent {
            DiecastTheme {
                LabelSelectionContent(
                    state = LabelsUiState(available = itens, selectedIds = itens.map { it.entityId }),
                    onToggle = {},
                    onCopiesChange = { _, _ -> },
                    onPreview = {},
                    onBack = {},
                )
            }
        }

        TestMeasures.assertTouchTarget("Prévia", compose.onNodeWithTag("labels_preview"))
        TestMeasures.assertTouchTarget("Mais cópia", compose.onNodeWithTag("labels_plus_HW-000001"))
        TestMeasures.assertTouchTarget("Menos cópia", compose.onNodeWithTag("labels_minus_HW-000001"))
    }

    @Test
    public fun fonteEm200PorCentoNaoEscondeOsControles() {
        val paginas = (engine.layout(
            LabelTemplates.configFor(LabelTemplates.MINIATURA),
            LabelTemplates.MINIATURA,
            listOf(itemExemplar),
        ) as LabelLayoutOutcome.Ready).pages

        compose.setContent {
            DiecastTheme {
                WindowSizeFrame(width = 360.dp, height = 800.dp, fontScale = 2f) {
                    LabelPreviewContent(
                        pages = paginas,
                        state = LabelsUiState(
                            available = listOf(itemExemplar),
                            selectedIds = listOf(itemExemplar.entityId),
                        ),
                        onExport = {},
                        onAdjust = {},
                        onPageChange = {},
                    )
                }
            }
        }

        compose.onNodeWithTag("labels_preview_summary").assertExists()
        compose.onNodeWithTag("labels_adjust").assertExists()
        compose.onNodeWithTag("labels_export").assertExists()
    }
}
