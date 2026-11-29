package br.com.diecastcollector.data.recognition

import com.google.common.truth.Truth.assertThat
import org.junit.Test

/** T628 — política de amostragem pura, sem Android. */
class BitmapSamplingTest {

    @Test
    fun `12 MP reduz por 4`() {
        val sample = BitmapSampling.calculateInSampleSize(4_000, 3_000)
        assertThat(sample).isEqualTo(4)
        assertThat(4_000 / sample).isAtMost(1_280)
        assertThat(3_000 / sample).isAtMost(1_280)
    }

    @Test
    fun `8 MP e 2 MP usam potencia de 2 suficiente`() {
        listOf(3264 to 2448, 1600 to 1200).forEach { (width, height) ->
            val sample = BitmapSampling.calculateInSampleSize(width, height)
            assertThat(sample).isAtLeast(1)
            assertThat(sample and (sample - 1)).isEqualTo(0) // potência de 2
            assertThat(maxOf(width, height) / sample).isAtMost(1_280)
            assertThat(maxOf(width, height) / (sample / 2)).isGreaterThan(1_280)
        }
    }

    @Test
    fun `800 px fica em fator 1`() {
        assertThat(BitmapSampling.calculateInSampleSize(800, 600)).isEqualTo(1)
    }

    @Test
    fun `quadrada e retangular respeitam o maior lado`() {
        assertThat(BitmapSampling.calculateInSampleSize(2_000, 2_000)).isEqualTo(2)
        assertThat(BitmapSampling.calculateInSampleSize(1_280, 1_280)).isEqualTo(1)
        assertThat(BitmapSampling.calculateInSampleSize(3_840, 1_080)).isEqualTo(4)
    }

    @Test
    fun `dimensoes invalidas voltam fator 1`() {
        assertThat(BitmapSampling.calculateInSampleSize(0, 3_000)).isEqualTo(1)
        assertThat(BitmapSampling.calculateInSampleSize(-1, 100)).isEqualTo(1)
    }
}
