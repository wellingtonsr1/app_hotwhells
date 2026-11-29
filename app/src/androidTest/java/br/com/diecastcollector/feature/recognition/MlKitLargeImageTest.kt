package br.com.diecastcollector.feature.recognition

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.os.Debug
import br.com.diecastcollector.data.recognition.MlKitBarcodeProvider
import br.com.diecastcollector.domain.recognition.RecognitionInput
import java.io.ByteArrayOutputStream
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * T634/SC-608 — uma imagem de 12 MP passa pelo provedor sem `OutOfMemoryError`, é
 * decodificada com no máximo 1.280 px no maior lado e continua lendo o mesmo código de uma
 * imagem pequena. Cem reconhecimentos consecutivos não elevam a memória de forma crescente.
 *
 * O código de barras é desenhado pelo próprio teste (EAN-13 sintético), então o valor lido
 * é previsível e não depende de rede nem de imagem embarcada.
 */
class MlKitLargeImageTest {

    private val provider = MlKitBarcodeProvider()

    @Test(timeout = 300_000)
    fun imagemDe12MPLeOCodigoSemEstourarMemoria() = runBlocking {
        val large = ean13Jpeg(width = 4_000, height = 3_000)

        val proposal = provider.recognize(RecognitionInput.Image(large))

        assertTrue("a leitura de 12 MP não foi identificada", proposal.identified)
        assertEquals(EAN13, proposal.rawValue)

        // A mesma política usada pelo provedor: maior lado decodificado ≤ 1.280 px.
        val decoded = decodeSampled(large)
        assertNotNull("a política de amostragem não decodificou", decoded)
        val largestSide = maxOf(decoded!!.width, decoded.height)
        assertTrue("bitmap decodificado com $largestSide px", largestSide <= 1_280)
        decoded.recycle()

        // Imagem pequena: mesmo código, para provar que a leitura não muda com o tamanho.
        val small = ean13Jpeg(width = 800, height = 600)
        val smallProposal = provider.recognize(RecognitionInput.Image(small))
        assertEquals(EAN13, smallProposal.rawValue)
    }

    @Test(timeout = 300_000)
    fun cemReconhecimentosDe12MPNaoCrescemMemoria() = runBlocking {
        val large = ean13Jpeg(width = 4_000, height = 3_000)

        // Primeira leitura aquece ML Kit/cache; a linha de base vem depois dela.
        provider.recognize(RecognitionInput.Image(large))
        val baseline = Debug.getNativeHeapAllocatedSize()
        val samples = mutableListOf<Long>()

        repeat(100) { index ->
            val proposal = provider.recognize(RecognitionInput.Image(large))
            assertEquals(EAN13, proposal.rawValue)
            if ((index + 1) % 25 == 0) samples += Debug.getNativeHeapAllocatedSize()
        }

        val growth = samples.last() - baseline
        assertTrue(
            "memória nativa cresceu ${growth / (1024 * 1024)} MB em 100 leituras " +
                "(amostras: ${samples.map { it / (1024 * 1024) }} MB)",
            growth < MAX_GROWTH_BYTES,
        )
    }

    /** `BitmapSampling.decode(bytes)` — objeto interno de `:core:data`, sem API pública. */
    private fun decodeSampled(bytes: ByteArray): Bitmap? {
        val type = Class.forName("br.com.diecastcollector.data.recognition.BitmapSampling")
        val instance = type.getField("INSTANCE").get(null)
        val decode = type.getMethod("decode", ByteArray::class.java, Int::class.javaPrimitiveType)
        return decode.invoke(instance, bytes, 1_280) as Bitmap?
    }

    private fun ean13Jpeg(width: Int, height: Int): ByteArray {
        val modules = ean13Modules(EAN13)
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(Color.WHITE)
        val moduleWidth = width.toFloat() / modules.size
        val barTop = height * 0.30f
        val barBottom = height * 0.70f
        val paint = Paint().apply {
            color = Color.BLACK
            isAntiAlias = false
            style = Paint.Style.FILL
        }
        modules.forEachIndexed { index, dark ->
            if (dark) {
                canvas.drawRect(
                    index * moduleWidth,
                    barTop,
                    (index + 1) * moduleWidth,
                    barBottom,
                    paint,
                )
            }
        }
        val out = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.JPEG, 100, out)
        bitmap.recycle()
        return out.toByteArray()
    }

    /**
     * Módulos do EAN-13: 10 de margem de cada lado, início, seis dígitos da esquerda
     * (L/G conforme a paridade do primeiro dígito), centro e seis da direita (R).
     */
    private fun ean13Modules(code: String): BooleanArray {
        require(code.length == 13 && code.all { it.isDigit() })
        val left = arrayOf(
            "0001101", "0011001", "0010011", "0111101", "0100011",
            "0110001", "0101111", "0111011", "0110111", "0001011",
        )
        val right = left.map { pattern -> pattern.map { if (it == '1') '0' else '1' }.joinToString("") }
        val g = right.map { it.reversed() }
        val parity = arrayOf(
            "LLLLLL", "LLGLGG", "LLGGLG", "LLGGGL", "LGLLGG",
            "LGGLLG", "LGGGLL", "LGLGLG", "LGLGGL", "LGGLGL",
        )

        val bits = StringBuilder()
        fun append(value: String) = bits.append(value)
        fun appendPattern(value: String) = value.forEach { append(if (it == '1') "1" else "0") }

        appendPattern("0".repeat(10))
        appendPattern("101")
        val first = code[0].digitToInt()
        for (position in 1..6) {
            val digit = code[position].digitToInt()
            appendPattern(if (parity[first][position - 1] == 'L') left[digit] else g[digit])
        }
        appendPattern("01010")
        for (position in 7..12) {
            appendPattern(right[code[position].digitToInt()])
        }
        appendPattern("101")
        appendPattern("0".repeat(10))

        return BooleanArray(bits.length) { bits[it] == '1' }
    }

    private companion object {
        /** "5901234123457" tem dígito verificador válido e é lido como EAN-13. */
        const val EAN13 = "5901234123457"
        const val MAX_GROWTH_BYTES = 64L * 1024 * 1024
    }
}
