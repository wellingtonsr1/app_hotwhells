package br.com.diecastcollector.data.recognition

import android.graphics.Bitmap
import android.graphics.BitmapFactory

/**
 * Decodificação de imagem para reconhecimento, com limite de memória (T627/T633).
 *
 * Uma foto de 12 MP decodificada ocupa ~36 MB (ARGB_8888) e basta uma para o processo ser
 * encerrado. O ML Kit não precisa da resolução original: o maior lado fica em até 1.280 px,
 * sempre por fator potência de 2, que é o que o decodificador do Android aproveita de fato.
 */
internal object BitmapSampling {

    const val MAX_DIMENSION: Int = 1_280

    /**
     * Menor potência de 2 que faz `maiorLado / fator <= maxDimension`.
     *
     * Dimensões inválidas (zero/negativas) devolvem 1: quem chamou decide recusar.
     */
    fun calculateInSampleSize(
        outWidth: Int,
        outHeight: Int,
        maxDimension: Int = MAX_DIMENSION,
    ): Int {
        if (outWidth <= 0 || outHeight <= 0 || maxDimension <= 0) return 1
        val largest = maxOf(outWidth, outHeight)
        var sample = 1
        while (largest / sample > maxDimension) {
            sample *= 2
        }
        return sample
    }

    /** Decodifica com `inSampleSize`; devolve `null` para bytes que não são imagem válida. */
    fun decode(bytes: ByteArray, maxDimension: Int = MAX_DIMENSION): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

        val options = BitmapFactory.Options().apply {
            inSampleSize = calculateInSampleSize(bounds.outWidth, bounds.outHeight, maxDimension)
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        return BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options)
    }
}
