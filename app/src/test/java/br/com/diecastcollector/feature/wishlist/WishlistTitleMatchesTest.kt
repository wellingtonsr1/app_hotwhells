package br.com.diecastcollector.feature.wishlist

import com.google.common.truth.Truth.assertThat
import org.junit.Test

/**
 * Correspondência da busca da lista de desejos (spec 019): prefixo por palavra, sem exigir
 * ordem, caixa ou acento; termo sem sequência alfanumérica não filtra nada.
 */
public class WishlistTitleMatchesTest {

    @Test
    public fun `termo vazio ou so simbolos nao filtra`() {
        assertThat(wishlistTitleMatches("Pack Let's Race", "")).isTrue()
        assertThat(wishlistTitleMatches("Pack Let's Race", "   ")).isTrue()
        assertThat(wishlistTitleMatches("Pack Let's Race", "---")).isTrue()
    }

    @Test
    public fun `prefixo de qualquer palavra do titulo`() {
        assertThat(wishlistTitleMatches("Pack Velozes & Furiosos", "velo")).isTrue()
        assertThat(wishlistTitleMatches("Pack Velozes & Furiosos", "furio velo")).isTrue()
        assertThat(wishlistTitleMatches("Pack Velozes & Furiosos", "kart")).isFalse()
    }

    @Test
    public fun `caixa e acento nao importam`() {
        assertThat(wishlistTitleMatches("Coleção Especial", "COLECAO")).isTrue()
        assertThat(wishlistTitleMatches("Coleção Especial", "especi")).isTrue()
    }

    @Test
    public fun `codigo com separador tambem casa`() {
        // "F-150" são duas sequências no título, então "f150" não é prefixo de nenhuma.
        assertThat(wishlistTitleMatches("F-150 Truck", "f150")).isFalse()
        assertThat(wishlistTitleMatches("F-150 Truck", "150 truck")).isTrue()
    }
}
