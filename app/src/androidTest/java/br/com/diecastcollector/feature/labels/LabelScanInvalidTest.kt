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
import com.google.common.truth.Truth.assertThat
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Etiqueta inválida não trava a tela (T041, T13, T14).
 *
 * Cada erro tem mensagem própria e o campo continua editável logo depois: quem tem a
 * etiqueta danificada digita o código impresso (FR-4007, FR-4044).
 */
@RunWith(AndroidJUnit4::class)
public class LabelScanInvalidTest {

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
    public fun qrDeOutroAplicativoTemMensagemPropria() {
        mostra(LabelResolution.UnknownLabel)

        compose.onNodeWithTag("scan_message")
            .assertTextEquals("Esta etiqueta não é do Diecast Collector.")
    }

    @Test
    public fun versaoMaisNovaTemMensagemPropria() {
        mostra(LabelResolution.UnsupportedVersion)

        compose.onNodeWithTag("scan_message")
            .assertTextEquals("Esta etiqueta foi criada por uma versão mais nova do aplicativo.")
    }

    @Test
    public fun payloadIlegivelPedeCodigoDigitado() {
        mostra(LabelResolution.MalformedPayload)

        compose.onNodeWithTag("scan_message")
            .assertTextEquals("Etiqueta ilegível. Digite o código impresso.")
    }

    @Test
    public fun codigoCurtoNaoENumerado() {
        mostra(LabelResolution.InvalidCode)

        compose.onNodeWithTag("scan_message")
            .assertTextEquals("Código não reconhecido. Confira os caracteres.")
    }

    @Test
    public fun uuidInexistenteNaoAbreRegistro() {
        mostra(LabelResolution.NotFound)

        compose.onNodeWithTag("scan_message")
            .assertTextEquals("Nenhum registro corresponde a esta etiqueta.")
    }

    @Test
    public fun registroArquivadoInformaASituacao() {
        mostra(LabelResolution.LocationArchived("0b5d9e10-42c7-4f3a-8e61-7a2c4d8f0b19"))

        compose.onNodeWithTag("scan_message").assertTextEquals("Este registro está arquivado.")
        compose.onNodeWithTag("scan_open_location").assertExists()
    }

    @Test
    public fun campoContinuaEditavelDepoisDoErro() {
        mostra(LabelResolution.MalformedPayload)

        compose.onNodeWithTag("scan_field").performTextInput("HW-000123")

        compose.onNodeWithTag("scan_field").assertTextEquals("Código ou conteúdo do QR", "HW-000123")
        assertThat(true).isTrue()
    }
}
