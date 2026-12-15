package br.com.diecastcollector.feature.labels

import android.graphics.Bitmap
import android.graphics.Color
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.test.ext.junit.runners.AndroidJUnit4
import br.com.diecastcollector.data.label.ZxingQrEncoder
import br.com.diecastcollector.data.recognition.MlKitBarcodeProvider
import br.com.diecastcollector.domain.label.LabelCode
import br.com.diecastcollector.domain.label.LabelLocationState
import br.com.diecastcollector.domain.label.LabelLookup
import br.com.diecastcollector.domain.label.LabelResolution
import br.com.diecastcollector.domain.label.LabelResolver
import br.com.diecastcollector.domain.recognition.RecognitionInput
import br.com.diecastcollector.ui.theme.DiecastTheme
import com.google.common.truth.Truth.assertThat
import java.io.ByteArrayOutputStream
import kotlinx.coroutines.runBlocking
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Leitura de etiqueta (T040, T09, T10, SC-4002).
 *
 * O QR gerado pelo app é decodificado pelo ML Kit a partir de uma imagem da etiqueta e leva
 * ao exemplar; o código digitado leva ao mesmo exemplar. A câmara do emulador não foca um
 * QR real, por isso a imagem é gerada pelo próprio codificador do app (mesmo payload que a
 * câmera entrega ao ML Kit).
 */
@RunWith(AndroidJUnit4::class)
public class LabelScanTest {

    @get:Rule
    public val compose = createComposeRule()

    private val exemplarId = "b2a1c3d4-5e6f-4a7b-8c9d-0e1f2a3b4c5d"
    private val payload = "DCC1:EX:$exemplarId"

    private val lookup = object : LabelLookup {
        override suspend fun exemplarByCode(code: String): String? =
            if (code == "HW-000123") exemplarId else null

        override suspend fun exemplarExists(id: String): Boolean = id == exemplarId

        override suspend fun locationById(id: String): LabelLocationState? = null

        override suspend fun locationByCode(code: String): LabelLocationState? = null
    }

    private fun qrPngBytes(): ByteArray {
        val matrix = ZxingQrEncoder().encode(payload, sizePx = 300)
        val quiet = 4
        val escala = 8
        val lado = (matrix.size + 2 * quiet) * escala
        val pixels = IntArray(lado * lado) { Color.WHITE }
        for (linha in 0 until matrix.size) {
            for (coluna in 0 until matrix.size) {
                if (!matrix.isDark(coluna, linha)) continue
                for (dy in 0 until escala) {
                    for (dx in 0 until escala) {
                        val x = (coluna + quiet) * escala + dx
                        val y = (linha + quiet) * escala + dy
                        pixels[y * lado + x] = Color.BLACK
                    }
                }
            }
        }
        val bitmap = Bitmap.createBitmap(pixels, lado, lado, Bitmap.Config.ARGB_8888)
        val saida = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.PNG, 100, saida)
        bitmap.recycle()
        return saida.toByteArray()
    }

    @Test
    public fun qrGeradoPeloAppELidoPeloMlKitEAbreOExemplar(): Unit = runBlocking {
        val proposta = MlKitBarcodeProvider().recognize(RecognitionInput.Image(qrPngBytes()))

        assertThat(proposta.rawValue).isEqualTo(payload)
        val resolucao = LabelResolver(lookup).resolve(proposta.rawValue!!)
        assertThat(resolucao).isEqualTo(LabelResolution.Exemplar(exemplarId))
    }

    @Test
    public fun qrLidoPeloMlKitAbreOExemplarNaTela(): Unit = runBlocking {
        val proposta = MlKitBarcodeProvider().recognize(RecognitionInput.Image(qrPngBytes()))
        val resolucao = LabelResolver(lookup).resolve(proposta.rawValue!!)

        compose.setContent {
            DiecastTheme {
                LabelScanContent(
                    state = LabelScanUiState(text = proposta.rawValue!!, resolution = resolucao),
                    onTextChange = {},
                    onRead = {},
                    onOpenExemplar = {},
                    onOpenLocation = {},
                    onBack = {},
                )
            }
        }

        compose.onNodeWithTag("scan_open_exemplar").assertExists()
    }

    @Test
    public fun codigoDigitadoAbreOMesmoExemplar(): Unit = runBlocking {
        val resolucao = LabelResolver(lookup).resolve("HW-000123")

        assertThat(resolucao).isEqualTo(LabelResolution.Exemplar(exemplarId))

        compose.setContent {
            DiecastTheme {
                LabelScanContent(
                    state = LabelScanUiState(text = "HW-000123", resolution = resolucao),
                    onTextChange = {},
                    onRead = {},
                    onOpenExemplar = {},
                    onOpenLocation = {},
                    onBack = {},
                )
            }
        }

        compose.onNodeWithTag("scan_open_exemplar").assertExists()
    }

    @Test
    public fun codigoDaLocalizacaoDoQrAbreOLocal(): Unit = runBlocking {
        val localId = "0b5d9e10-42c7-4f3a-8e61-7a2c4d8f0b19"
        val codigo = LabelCode.encode(localId)
        val lookupLocal = object : LabelLookup {
            override suspend fun exemplarByCode(code: String): String? = null
            override suspend fun exemplarExists(id: String): Boolean = false
            override suspend fun locationById(id: String): LabelLocationState? =
                if (id == localId) LabelLocationState(localId, archived = false) else null

            override suspend fun locationByCode(code: String): LabelLocationState? =
                if (code == codigo) LabelLocationState(localId, archived = false) else null
        }

        assertThat(LabelResolver(lookupLocal).resolve(codigo))
            .isEqualTo(LabelResolution.Location(localId))
        assertThat(LabelResolver(lookupLocal).resolve("DCC1:LC:$localId"))
            .isEqualTo(LabelResolution.Location(localId))
    }

    @Test
    public fun falhaDeLeituraDeImagemMantemCampoDisponivel() {
        compose.setContent {
            DiecastTheme {
                LabelScanContent(
                    state = LabelScanUiState(text = "", readFailed = true),
                    onTextChange = {},
                    onRead = {},
                    onOpenExemplar = {},
                    onOpenLocation = {},
                    onBack = {},
                )
            }
        }

        compose.onNodeWithTag("scan_message")
            .assertTextEquals("Não foi possível ler a imagem. Digite o código impresso.")
        compose.onNodeWithTag("scan_field").assertExists()
    }
}
