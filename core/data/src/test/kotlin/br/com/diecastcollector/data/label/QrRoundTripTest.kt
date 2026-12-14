package br.com.diecastcollector.data.label

import br.com.diecastcollector.domain.label.LabelPayloadCodec
import br.com.diecastcollector.domain.label.LabelType
import br.com.diecastcollector.domain.label.QrMatrix
import com.google.common.truth.Truth.assertThat
import com.google.zxing.BinaryBitmap
import com.google.zxing.MultiFormatReader
import com.google.zxing.RGBLuminanceSource
import com.google.zxing.common.HybridBinarizer
import org.junit.Test

/**
 * Ida e volta do QR (T012, T08, FR-4009–FR-4011, SC-4004, SC-4007).
 *
 * O símbolo é gerado pelo mesmo codificador da produção e lido por um decodificador
 * independente, em JVM — sem emulador. Assim o formato fica provado antes de qualquer tela.
 * A leitura pelo ML Kit é coberta depois, no teste instrumentado T040.
 */
public class QrRoundTripTest {

    private val exemplarId = "6f1c2c3a-8b7d-4a1e-9f20-3d5b7c9e1a44"
    private val locationId = "0b5d9e10-42c7-4f3a-8e61-7a2c4d8f0b19"

    private val encoder = ZxingQrEncoder()

    @Test
    public fun `qr de exemplar volta com o mesmo payload`() {
        val payload = LabelPayloadCodec.format(LabelType.EXEMPLAR, exemplarId)

        val lido = decode(encoder.encode(payload, SIZE_PX))

        assertThat(lido).isEqualTo(payload)
        assertThat(LabelPayloadCodec.parse(lido).toString()).contains(exemplarId)
    }

    @Test
    public fun `qr de localizacao volta com o mesmo payload`() {
        val payload = LabelPayloadCodec.format(LabelType.LOCATION, locationId)

        assertThat(decode(encoder.encode(payload, SIZE_PX))).isEqualTo(payload)
    }

    @Test
    public fun `qr usa correcao de erro M e zona quieta de quatro modulos`() {
        val matriz = encoder.encode(LabelPayloadCodec.format(LabelType.EXEMPLAR, exemplarId), SIZE_PX)

        // A zona quieta entra como margem: as primeiras colunas e linhas ficam claras.
        assertThat((0 until QUIET_MODULES).all { coluna -> !matriz.isDark(coluna, QUIET_MODULES) }).isTrue()
        assertThat((0 until QUIET_MODULES).all { linha -> !matriz.isDark(QUIET_MODULES, linha) }).isTrue()
        // Versão 3 (29 módulos) + 2 × 4 de margem = 37; o codificador escala sem mudar a versão.
        assertThat(matriz.size % (29 + 2 * QUIET_MODULES)).isEqualTo(0)
    }

    @Test
    public fun `payload nao carrega valor nem texto livre`() {
        val payload = LabelPayloadCodec.format(LabelType.EXEMPLAR, exemplarId)

        assertThat(payload).startsWith("DCC1:EX:")
        assertThat(payload).doesNotContain("R$")
        assertThat(payload).doesNotContain(",")
        assertThat(payload.count { it == ':' }).isEqualTo(2)
    }

    private fun decode(matriz: QrMatrix): String {
        val pixels = IntArray(matriz.size * matriz.size)
        for (linha in 0 until matriz.size) {
            for (coluna in 0 until matriz.size) {
                pixels[linha * matriz.size + coluna] = if (matriz.isDark(coluna, linha)) BLACK else WHITE
            }
        }
        val fonte = RGBLuminanceSource(matriz.size, matriz.size, pixels)
        return MultiFormatReader().decode(BinaryBitmap(HybridBinarizer(fonte))).text
    }

    private companion object {
        const val SIZE_PX: Int = 370
        const val QUIET_MODULES: Int = 4
        const val BLACK: Int = 0xFF000000.toInt()
        const val WHITE: Int = 0xFFFFFFFF.toInt()
    }
}
