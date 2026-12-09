package br.com.diecastcollector.feature.organization

import com.google.common.truth.Truth.assertThat
import org.junit.Test

/**
 * Correspondência da busca de séries (spec 019, FR-1901–FR-1906): prefixo por palavra,
 * sem exigir ordem, caixa ou acento; termo sem sequência alfanumérica não filtra nada.
 */
public class SeriesNameMatchesTest {

    @Test
    public fun `termo vazio ou so simbolos nao filtra`() {
        assertThat(seriesNameMatches("HW Dream Garage", "")).isTrue()
        assertThat(seriesNameMatches("HW Dream Garage", "   ")).isTrue()
        assertThat(seriesNameMatches("HW Dream Garage", "-")).isTrue()
    }

    @Test
    public fun `prefixo de qualquer palavra do nome`() {
        assertThat(seriesNameMatches("Baja Blazers", "blaz")).isTrue()
        assertThat(seriesNameMatches("Baja Blazers", "ba")).isTrue()
        assertThat(seriesNameMatches("Baja Blazers", "bble")).isFalse()
    }

    @Test
    public fun `ordem das palavras nao importa`() {
        assertThat(seriesNameMatches("HW Dream Garage", "garage hw")).isTrue()
        assertThat(seriesNameMatches("HW Race Day", "day race")).isTrue()
    }

    @Test
    public fun `caixa e acento nao importam`() {
        assertThat(seriesNameMatches("Celebration Racers", "CELEBR")).isTrue()
        assertThat(seriesNameMatches("Coleção Especial", "colecao")).isTrue()
        assertThat(seriesNameMatches("Coleção Especial", "especi")).isTrue()
    }

    @Test
    public fun `todas as sequencias precisam existir`() {
        assertThat(seriesNameMatches("Batman", "bat robin")).isFalse()
        // O nome também é quebrado em sequências: "Batman" é uma palavra só.
        assertThat(seriesNameMatches("Batman", "bat man")).isFalse()
    }

    @Test
    public fun `codigo com separador tambem casa`() {
        // "F-150" são duas sequências no nome, então "f150" não é prefixo de nenhuma.
        assertThat(seriesNameMatches("F-150 Truck", "f150")).isFalse()
        assertThat(seriesNameMatches("F-150 Truck", "150 truck")).isTrue()
        assertThat(seriesNameMatches("F-150 Truck", "truck f")).isTrue()
    }
}
