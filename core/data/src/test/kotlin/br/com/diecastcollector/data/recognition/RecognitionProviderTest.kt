package br.com.diecastcollector.data.recognition

import br.com.diecastcollector.domain.model.RecognitionSource
import br.com.diecastcollector.domain.recognition.RecognitionField
import br.com.diecastcollector.domain.recognition.RecognitionInput
import br.com.diecastcollector.domain.recognition.RecognitionProposal
import br.com.diecastcollector.domain.recognition.RecognitionSuggestion
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.runBlocking
import org.junit.Test

/**
 * T122 — leitura inconclusiva vira "não identificado", sem inferência (FR-105).
 *
 * A decodificação de imagem pelo ML Kit é nativa e fica para o teste instrumentado. O
 * caminho de código já lido não depende do modelo. O OCR de embalagem foi removido na spec
 * 019 (FR-1909–FR-1912), então aqui restam o código de barras e a regra de confiança.
 */
class RecognitionProviderTest {

    @Test
    fun `sugestao abaixo do limiar nao entra na proposta`() {
        val proposal = RecognitionProposal.of(
            source = RecognitionSource.OCR,
            provider = "teste",
            suggestions = listOf(
                RecognitionSuggestion(RecognitionField.MODEL, "talvez", 0.4),
            ),
        )

        assertThat(proposal.identified).isFalse()
        assertThat(proposal.suggestions).isEmpty()
    }

    @Test
    fun `codigo ja lido dispensa a camera`() = runBlocking {
        val proposal = MlKitBarcodeProvider().recognize(RecognitionInput.Barcode("HKC25"))

        assertThat(proposal.identified).isTrue()
        assertThat(proposal.source).isEqualTo(RecognitionSource.BARCODE)
        assertThat(proposal.suggestions.single().field).isEqualTo(RecognitionField.CODE)
        assertThat(proposal.suggestions.single().value).isEqualTo("HKC25")
        assertThat(proposal.suggestions.single().confidence).isEqualTo(1.0)
    }

    @Test
    fun `codigo vazio nao vira sugestao`() = runBlocking {
        val proposal = MlKitBarcodeProvider().recognize(RecognitionInput.Barcode("  "))

        assertThat(proposal.identified).isFalse()
    }
}
