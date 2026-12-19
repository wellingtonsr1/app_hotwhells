package br.com.diecastcollector.feature.reports

import com.google.common.truth.Truth.assertThat
import org.junit.Test

/** Helpers de barra do ranking de Modelos mais valorizados (spec 030, T015). */
public class ValuationBarTest {

    @Test
    public fun `fracao e percentual dividido pelo maior positivo limitada a um`() {
        assertThat(valuationBarFraction(300L, 600L)).isEqualTo(0.5f)
        assertThat(valuationBarFraction(600L, 600L)).isEqualTo(1f)
        assertThat(valuationBarFraction(900L, 600L)).isEqualTo(1f)
        assertThat(valuationBarFraction(100L, 900L)).isWithin(0.0001f).of(0.1111f)
    }

    @Test
    public fun `fracao e zero para negativo estavel custo zero nulo e sem positivo`() {
        assertThat(valuationBarFraction(-300L, 600L)).isEqualTo(0f)
        assertThat(valuationBarFraction(0L, 600L)).isEqualTo(0f)
        assertThat(valuationBarFraction(null, 600L)).isEqualTo(0f)
        assertThat(valuationBarFraction(300L, 0L)).isEqualTo(0f)
    }

    @Test
    public fun `legenda mostra o maior percentual formatado quando ha positivo`() {
        assertThat(valuationBarLegend(300L))
            .isEqualTo("Barra: variação percentual em relação à maior valorização do ranking (30,0%)")
        assertThat(valuationBarLegend(455L)).contains("(45,5%)")
    }

    @Test
    public fun `legenda avisa quando nao ha valorizacao positiva`() {
        assertThat(valuationBarLegend(0L)).isEqualTo("Sem valorização positiva no ranking")
        assertThat(valuationBarLegend(-100L)).isEqualTo("Sem valorização positiva no ranking")
    }
}
