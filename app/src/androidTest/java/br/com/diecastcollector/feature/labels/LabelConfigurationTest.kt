package br.com.diecastcollector.feature.labels

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextReplacement
import androidx.test.ext.junit.runners.AndroidJUnit4
import br.com.diecastcollector.domain.label.LabelItem
import br.com.diecastcollector.domain.label.LabelType
import com.google.common.truth.Truth.assertThat
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Controles de configuração da seleção (T056: modelo, tamanho, margem, QR e código). */
@RunWith(AndroidJUnit4::class)
public class LabelConfigurationTest {

    @get:Rule
    public val compose = createComposeRule()

    private val item = LabelItem(
        type = LabelType.EXEMPLAR,
        entityId = "00000000-0000-4000-8000-000000000001",
        code = "HW-000001",
        name = "Porsche 911",
        manufacturer = "Bburago",
    )

    @Test
    public fun templateTamanhoEMargemAlteramAConfiguracaoEValidam() {
        var state by mutableStateOf(
            LabelsUiState(available = listOf(item), selectedIds = listOf(item.entityId)),
        )
        compose.setContent {
            LabelSelectionContent(
                state = state,
                onToggle = {},
                onCopiesChange = { _, _ -> },
                onPreview = {},
                onBack = {},
                onConfigChange = { state = state.copy(config = it) },
            )
        }

        compose.onNodeWithTag("labels_config_summary").assertExists()
        compose.onNodeWithText("Miniatura · 50 × 30 mm · margem 5 mm").assertExists()
        compose.onNodeWithTag("labels_show_qr").assertDoesNotExist()

        compose.onNodeWithTag("labels_config_toggle").performClick()
        compose.onNodeWithTag("labels_show_qr").assertExists()
        compose.onNodeWithTag("labels_template_caixa").performClick()
        compose.waitForIdle()
        assertThat(state.config.templateId).isEqualTo("caixa")
        assertThat(state.config.labelWidthMm).isEqualTo(70f)
        assertThat(state.config.labelHeightMm).isEqualTo(40f)

        compose.onNodeWithTag("labels_width").performTextReplacement("25")
        compose.onNodeWithTag("labels_height").performTextReplacement("15")
        compose.waitForIdle()

        compose.onNodeWithTag("labels_config_error").assertExists()
        compose.onNodeWithText("20 mm", substring = true).assertExists()
        compose.onNodeWithTag("labels_preview").assertIsNotEnabled()

        compose.onNodeWithTag("labels_show_qr").performClick()
        compose.waitForIdle()
        assertThat(state.config.showQr).isFalse()
        compose.onNodeWithTag("labels_preview").assertIsEnabled()

        compose.onNodeWithTag("labels_show_code").performClick()
        compose.waitForIdle()
        compose.onNodeWithTag("labels_config_error").assertExists()
        compose.onNodeWithText("Escolha o QR, o código ou os dois.").assertExists()
        compose.onNodeWithTag("labels_preview").assertIsNotEnabled()
    }

    @Test
    public fun acoesEmLoteMarcamEDesmarcamTodos() {
        val itens = (1..3).map { indice ->
            item.copy(entityId = "00000000-0000-4000-8000-%012d".format(indice), code = "HW-%06d".format(indice))
        }
        var state by mutableStateOf(LabelsUiState(available = itens))
        compose.setContent {
            LabelSelectionContent(
                state = state,
                onToggle = {},
                onCopiesChange = { _, _ -> },
                onPreview = {},
                onBack = {},
                onSelectAll = { state = state.copy(selectedIds = itens.map { it.entityId }) },
                onClearAll = { state = state.copy(selectedIds = emptyList()) },
            )
        }

        compose.onNodeWithTag("labels_selection_count").assertTextEquals("0 de 3 itens")
        compose.onNodeWithText("Desmarcar todos").assertDoesNotExist()
        compose.onNodeWithText("Selecionar todos (3)").performClick()
        compose.waitForIdle()
        compose.onNodeWithTag("labels_selection_count").assertTextEquals("3 de 3 itens")
        compose.onNodeWithText("Selecionar todos (3)").assertDoesNotExist()
        compose.onNodeWithText("Desmarcar todos").performClick()
        compose.waitForIdle()
        compose.onNodeWithTag("labels_selection_count").assertTextEquals("0 de 3 itens")
        compose.onNodeWithText("Desmarcar todos").assertDoesNotExist()
    }
}
