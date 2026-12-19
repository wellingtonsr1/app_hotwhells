package br.com.diecastcollector.feature.reports

import br.com.diecastcollector.domain.model.IsoDate
import br.com.diecastcollector.domain.model.PriceRankingFilter
import com.google.common.truth.Truth.assertThat
import java.time.LocalDate
import org.junit.Test

/** Contagem de dimensões ativas do filtro do RF02 (badge do funil: 0..8). */
public class PriceRankingFilterCountTest {

    @Test
    public fun `filtro vazio tem zero dimensoes ativas`() {
        assertThat(PriceRankingFilter().activeDimensionCount).isEqualTo(0)
    }

    @Test
    public fun `cada dimensao de exemplar conta um`() {
        assertThat(
            PriceRankingFilter(
                manufacturerId = "m1",
                seriesId = "s1",
                scale = "1:64",
                variantId = "v1",
                locationId = "l1",
                condition = "LOOSE",
            ).activeDimensionCount,
        ).isEqualTo(6)
    }

    @Test
    public fun `periodo conta um se qualquer ponta estiver preenchida`() {
        assertThat(
            PriceRankingFilter(fromDate = IsoDate(LocalDate.of(2026, 1, 1))).activeDimensionCount,
        ).isEqualTo(1)
        assertThat(
            PriceRankingFilter(toDate = IsoDate(LocalDate.of(2026, 12, 31))).activeDimensionCount,
        ).isEqualTo(1)
    }

    @Test
    public fun `faixa de valor conta um se qualquer limite estiver preenchido`() {
        assertThat(PriceRankingFilter(minValueCents = 1000L).activeDimensionCount).isEqualTo(1)
        assertThat(PriceRankingFilter(maxValueCents = 5000L).activeDimensionCount).isEqualTo(1)
    }

    @Test
    public fun `todas as dimensoes somam oito`() {
        val filter = PriceRankingFilter(
            manufacturerId = "m1",
            seriesId = "s1",
            scale = "1:64",
            variantId = "v1",
            locationId = "l1",
            condition = "LOOSE",
            fromDate = IsoDate(LocalDate.of(2026, 1, 1)),
            toDate = IsoDate(LocalDate.of(2026, 12, 31)),
            minValueCents = 1000L,
            maxValueCents = 5000L,
        )
        assertThat(filter.activeDimensionCount).isEqualTo(8)
    }
}
