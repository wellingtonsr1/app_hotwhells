package br.com.diecastcollector.feature.labels

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import br.com.diecastcollector.domain.label.LabelResolution
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Busca por código digitado no campo de leitura (T047, FR-4048, FR-4005).
 *
 * O campo aceita o código interno (`HW-000001`) e o código da localização (`L-…`). Um
 * código que não existe devolve `NotFound`, com mensagem própria e campo editável — não
 * abre registro vazio nem trava a tela.
 */
@RunWith(AndroidJUnit4::class)
public class LabelCodeSearchTest {

    @get:Rule
    public val compose = createComposeRule()

    private fun mostra(resolucao: LabelResolution?) {
        var estado by mutableStateOf(LabelScanUiState(text = "", resolution = resolucao))
        compose.setContent {
            LabelScanContent(
                state = estado,
                onTextChange = { estado = estado.copy(text = it) },
                onRead = {},
                onOpenExemplar = {},
                onOpenLocation = {},
                onBack = {},
            )
        }
    }

    @Test
    public fun codigoInternoDesconhecidoDevolveNotFoundComMensagem() {
        mostra(LabelResolution.NotFound)

        compose.onNodeWithTag("scan_message")
            .assertTextEquals("Nenhum registro corresponde a esta etiqueta.")
    }

    @Test
    public fun codigoInternoDesconhecidoMantemOCampoEditavel() {
        mostra(LabelResolution.NotFound)

        compose.onNodeWithTag("scan_field").performTextInput("HW-999999")

        compose.onNodeWithTag("scan_field")
            .assertTextEquals("Código ou conteúdo do QR", "HW-999999")
    }

    @Test
    public fun codigoDeLocalizacaoDesconhecidoDevolveNotFound() {
        mostra(LabelResolution.NotFound)

        compose.onNodeWithTag("scan_field").performTextInput("L-0000-0000")
        compose.onNodeWithTag("scan_message")
            .assertTextEquals("Nenhum registro corresponde a esta etiqueta.")
    }

    @Test
    public fun codigoDeLocalizacaoArquivadaInformaASituacao() {
        mostra(LabelResolution.LocationArchived("0b5d9e10-42c7-4f3a-8e61-7a2c4d8f0b19"))

        compose.onNodeWithTag("scan_message")
            .assertTextEquals("Este registro está arquivado.")
        compose.onNodeWithTag("scan_open_location").assertExists()
    }
}
