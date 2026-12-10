package br.com.diecastcollector.feature.locations

import com.google.common.truth.Truth.assertThat
import org.junit.Test

/**
 * Correspondência da busca de Localizações (spec 019): prefixo por palavra, sem exigir
 * ordem, caixa ou acento; termo sem sequência alfanumérica não filtra nada.
 */
public class LocationsNameMatchesTest {

    @Test
    public fun `termo vazio ou so simbolos nao filtra`() {
        assertThat(locationSearchMatches("Caixa Preta - 01", "")).isTrue()
        assertThat(locationSearchMatches("Caixa Preta - 01", "   ")).isTrue()
        assertThat(locationSearchMatches("Caixa Preta - 01", "---")).isTrue()
    }

    @Test
    public fun `prefixo de qualquer palavra do nome`() {
        assertThat(locationSearchMatches("Caixa Preta - 01", "cai")).isTrue()
        assertThat(locationSearchMatches("Caixa Preta - 01", "preta 01")).isTrue()
        assertThat(locationSearchMatches("Caixa Preta - 01", "branca")).isFalse()
    }

    @Test
    public fun `caixa e acento nao importam`() {
        assertThat(locationSearchMatches("Prateleira Grande", "PRATELEIRA")).isTrue()
        assertThat(locationSearchMatches("Prateleira Grande", "gram")).isFalse()
        assertThat(locationSearchMatches("Ambiente", "am")).isTrue()
    }
}
