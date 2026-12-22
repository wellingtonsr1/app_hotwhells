package br.com.diecastcollector.feature.reports

import com.google.common.truth.Truth.assertThat
import org.junit.Test

/** Regras de paginação das listas dos relatórios analíticos (A-01). */
public class ReportPagingTest {

    @Test
    public fun `primeira pagina mostra cinco itens e sinaliza que ha mais`() {
        assertThat(reportVisibleLimit(total = 12, visibleCount = 5, legacyExpanded = false))
            .isEqualTo(5)
        assertThat(reportHasMore(total = 12, visibleCount = 5, legacyExpanded = false)).isTrue()
        assertThat(reportCanCollapse(visibleCount = 5, legacyExpanded = false)).isFalse()
    }

    @Test
    public fun `proximas paginas avancam de cinco em cinco ate o total`() {
        assertThat(reportNextVisibleCount(5)).isEqualTo(10)
        assertThat(reportVisibleLimit(12, 10, false)).isEqualTo(10)
        assertThat(reportHasMore(12, 10, false)).isTrue()
        assertThat(reportNextVisibleCount(10)).isEqualTo(15)
        assertThat(reportVisibleLimit(12, 15, false)).isEqualTo(12)
        assertThat(reportHasMore(12, 15, false)).isFalse()
        assertThat(reportCanCollapse(15, false)).isTrue()
    }

    @Test
    public fun `lista menor que uma pagina nao sinaliza mais itens`() {
        assertThat(reportVisibleLimit(3, 5, false)).isEqualTo(3)
        assertThat(reportHasMore(3, 5, false)).isFalse()
        assertThat(reportCanCollapse(5, false)).isFalse()
    }

    @Test
    public fun `estado legado expandido mostra o total e permite recolher`() {
        assertThat(reportVisibleLimit(9, 5, legacyExpanded = true)).isEqualTo(9)
        assertThat(reportHasMore(9, 5, legacyExpanded = true)).isFalse()
        assertThat(reportCanCollapse(5, legacyExpanded = true)).isTrue()
    }

    @Test
    public fun `populacao vazia continua vazia`() {
        assertThat(reportVisibleLimit(0, 10, false)).isEqualTo(0)
        assertThat(reportHasMore(0, 10, false)).isFalse()
    }
}
