package br.com.diecastcollector.feature.showcase

import br.com.diecastcollector.domain.model.ShowcasePager
import com.google.common.truth.Truth.assertThat
import org.junit.Test

/** Regra de avançar e voltar com ciclo da vitrine (spec 036, FR-008). */
public class ShowcasePagerTest {

    @Test
    public fun `avancar percorre a lista e volta ao inicio`() {
        assertThat(ShowcasePager.next(0, 3)).isEqualTo(1)
        assertThat(ShowcasePager.next(1, 3)).isEqualTo(2)
        assertThat(ShowcasePager.next(2, 3)).isEqualTo(0)
    }

    @Test
    public fun `voltar percorre a lista e do primeiro vai ao ultimo`() {
        assertThat(ShowcasePager.previous(2, 3)).isEqualTo(1)
        assertThat(ShowcasePager.previous(1, 3)).isEqualTo(0)
        assertThat(ShowcasePager.previous(0, 3)).isEqualTo(2)
    }

    @Test
    public fun `um item fica parado em zero`() {
        assertThat(ShowcasePager.next(0, 1)).isEqualTo(0)
        assertThat(ShowcasePager.previous(0, 1)).isEqualTo(0)
    }

    @Test
    public fun `lista vazia devolve menos um`() {
        assertThat(ShowcasePager.next(0, 0)).isEqualTo(-1)
        assertThat(ShowcasePager.previous(0, 0)).isEqualTo(-1)
    }

    @Test
    public fun `indice invalido reinicia do inicio`() {
        assertThat(ShowcasePager.next(-1, 3)).isEqualTo(0)
        assertThat(ShowcasePager.previous(-1, 3)).isEqualTo(2)
    }
}
