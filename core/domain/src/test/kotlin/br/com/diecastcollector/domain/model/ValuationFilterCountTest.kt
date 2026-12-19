package br.com.diecastcollector.domain.model

import com.google.common.truth.Truth.assertThat
import org.junit.Test

/** RF05 — contagem de dimensões ativas do filtro para o badge (FR-6110, spec 030). */
public class ValuationFilterCountTest {

    @Test
    public fun `filtro vazio tem zero dimensoes ativas`() {
        assertThat(ValuationFilter().activeDimensionCount).isEqualTo(0)
        assertThat(ValuationFilter().isActive).isFalse()
    }

    @Test
    public fun `seis dimensoes simples contam uma cada`() {
        val filter = ValuationFilter(
            manufacturerId = "mf1",
            seriesId = "s1",
            scale = "1:64",
            variantId = "v1",
            locationId = "loc1",
            condition = "SEALED",
        )
        assertThat(filter.activeDimensionCount).isEqualTo(6)
    }

    @Test
    public fun `periodo conta um com qualquer ponta preenchida`() {
        assertThat(
            ValuationFilter(fromDate = IsoDate.parseIsoOrNull("2026-01-01")).activeDimensionCount,
        ).isEqualTo(1)
        assertThat(
            ValuationFilter(toDate = IsoDate.parseIsoOrNull("2026-01-31")).activeDimensionCount,
        ).isEqualTo(1)
        assertThat(
            ValuationFilter(
                fromDate = IsoDate.parseIsoOrNull("2026-01-01"),
                toDate = IsoDate.parseIsoOrNull("2026-01-31"),
            ).activeDimensionCount,
        ).isEqualTo(1)
    }

    @Test
    public fun `faixa de valor conta um com qualquer limite preenchido`() {
        assertThat(ValuationFilter(minValueCents = 1000L).activeDimensionCount).isEqualTo(1)
        assertThat(ValuationFilter(maxValueCents = 5000L).activeDimensionCount).isEqualTo(1)
        assertThat(
            ValuationFilter(minValueCents = 1000L, maxValueCents = 5000L).activeDimensionCount,
        ).isEqualTo(1)
    }

    @Test
    public fun `todas as dimensoes juntas somam oito`() {
        val filter = ValuationFilter(
            manufacturerId = "mf1",
            seriesId = "s1",
            scale = "1:64",
            variantId = "v1",
            locationId = "loc1",
            condition = "SEALED",
            fromDate = IsoDate.parseIsoOrNull("2026-01-01"),
            toDate = IsoDate.parseIsoOrNull("2026-01-31"),
            minValueCents = 1000L,
            maxValueCents = 5000L,
        )
        assertThat(filter.activeDimensionCount).isEqualTo(8)
        assertThat(filter.isActive).isTrue()
    }
}
