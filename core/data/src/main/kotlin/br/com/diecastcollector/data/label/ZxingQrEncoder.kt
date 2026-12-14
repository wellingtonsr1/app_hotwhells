package br.com.diecastcollector.data.label

import br.com.diecastcollector.domain.label.QrEncoder
import br.com.diecastcollector.domain.label.QrMatrix
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import javax.inject.Inject

/**
 * Codificador de QR com `com.google.zxing:core` (spec 023, P-03-A, NFR-4011, ADR-023).
 *
 * Único ponto do projeto que usa a biblioteca, e só para codificar: a leitura continua no ML
 * Kit (`MlKitBarcodeProvider`). Correção de erro M, que tolera sujeira leve de impressão sem
 * inflar o símbolo como Q ou H; a zona quieta de 4 módulos fica reservada na matriz.
 *
 * Nada de rede: o símbolo é gerado no aparelho, a partir do texto do payload.
 */
public class ZxingQrEncoder @Inject constructor() : QrEncoder {

    override fun encode(payload: String, sizePx: Int): QrMatrix {
        require(payload.isNotEmpty()) { "Payload vazio não gera QR." }
        require(sizePx > 0) { "O lado do QR precisa ser positivo." }

        val dicas = mapOf(
            EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.M,
            EncodeHintType.MARGIN to QUIET_ZONE_MODULES,
            EncodeHintType.CHARACTER_SET to "UTF-8",
        )
        val matriz = QRCodeWriter().encode(payload, BarcodeFormat.QR_CODE, sizePx, sizePx, dicas)

        val modulos = BooleanArray(matriz.width * matriz.height)
        for (linha in 0 until matriz.height) {
            for (coluna in 0 until matriz.width) {
                modulos[linha * matriz.width + coluna] = matriz.get(coluna, linha)
            }
        }
        return QrMatrix(size = matriz.width, modules = modulos)
    }

    private companion object {
        /** Zona quieta exigida pelo contrato da etiqueta (RN-04). */
        const val QUIET_ZONE_MODULES: Int = 4
    }
}
