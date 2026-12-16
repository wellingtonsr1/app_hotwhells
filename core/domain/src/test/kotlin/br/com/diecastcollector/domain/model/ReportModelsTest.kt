package br.com.diecastcollector.domain.model

import com.google.common.truth.Truth.assertThat
import java.time.Instant
import org.junit.Test

/** Cálculos e modelos derivados dos relatórios (T004, RC-02 a RC-13). */
public class ReportModelsTest {

    @Test
    public fun `percentual usa uma casa e arredonda meio para cima`() {
        assertThat(ReportMath.percentTenths(1, 3)).isEqualTo(333)
        assertThat(ReportMath.percentTenths(2, 3)).isEqualTo(667)
        assertThat(ReportMath.percentTenths(1, 8)).isEqualTo(125)
        assertThat(ReportMath.percentTenths(0, 10)).isEqualTo(0)
        assertThat(ReportMath.formatPercent(333)).isEqualTo("33,3%")
        assertThat(ReportMath.formatPercent(-125)).isEqualTo("-12,5%")
        assertThat(ReportMath.formatSignedPercent(300)).isEqualTo("+30,0%")
        assertThat(ReportMath.formatSignedPercent(-125)).isEqualTo("-12,5%")
    }

    @Test
    public fun `total zero nao vira percentual`() {
        assertThat(ReportMath.percentTenths(3, 0)).isNull()
        assertThat(CompositionGroup("k", "Hot Wheels", 0, 0, null).percentTenths).isNull()
    }

    @Test
    public fun `diferenca do ranking so existe com os dois valores`() {
        val both = PriceRankingItem(
            exemplarId = "e1",
            internalCode = "HW-1",
            modelName = "Twin Mill",
            manufacturerName = "Hot Wheels",
            baseValueCents = 13000,
            paidCents = 10000,
            estimatedCents = 13000,
        )
        val onlyPaid = both.copy(estimatedCents = null)
        val onlyEstimated = both.copy(paidCents = null)

        assertThat(both.differenceCents).isEqualTo(3000L)
        assertThat(onlyPaid.differenceCents).isNull()
        assertThat(onlyEstimated.differenceCents).isNull()
    }

    @Test
    public fun `valorizacao calcula absoluta e percentual inclusive negativa`() {
        val up = ValuationItem(
            exemplarId = "e1",
            internalCode = "HW-1",
            modelName = "Twin Mill",
            manufacturerName = "Hot Wheels",
            paidCents = 10000,
            currentCents = 13000,
        )
        assertThat(up.absoluteDiffCents).isEqualTo(3000L)
        assertThat(up.percentTenths).isEqualTo(300L)
        assertThat(up.isCalculable).isTrue()

        val down = up.copy(currentCents = 8000)
        assertThat(down.absoluteDiffCents).isEqualTo(-2000L)
        assertThat(down.percentTenths).isEqualTo(-200L)
        assertThat(ReportMath.formatSignedPercent(down.percentTenths!!))
            .isEqualTo("-20,0%")
    }

    @Test
    public fun `custo zero calcula absoluta e deixa percentual nao calculavel`() {
        val zeroCost = ValuationItem(
            exemplarId = "e1",
            internalCode = "HW-1",
            modelName = "Twin Mill",
            manufacturerName = "Hot Wheels",
            paidCents = 0,
            currentCents = 5000,
        )

        assertThat(zeroCost.absoluteDiffCents).isEqualTo(5000L)
        assertThat(zeroCost.percentTenths).isNull()
        assertThat(zeroCost.percentNotCalculableZeroCost).isTrue()
        assertThat(zeroCost.isCalculable).isTrue()
    }

    @Test
    public fun `exclusoes nao inventam valorizacao`() {
        listOf(
            ValuationExclusion.SEM_AVALIACAO,
            ValuationExclusion.SEM_AQUISICAO,
            ValuationExclusion.DATAS_INCONSISTENTES,
        ).forEach { reason ->
            val item = ValuationItem(
                exemplarId = "e1",
                internalCode = "HW-1",
                modelName = "Twin Mill",
                manufacturerName = "Hot Wheels",
                paidCents = 10000,
                currentCents = 13000,
                exclusion = reason,
            )
            assertThat(item.absoluteDiffCents).isNull()
            assertThat(item.percentTenths).isNull()
            assertThat(item.isCalculable).isFalse()
        }
    }

    @Test
    public fun `completude reutiliza progresso e classifica os quatro status`() {
        fun progress(owned: Int, known: Int, items: Int = 2) = CollectionProgress(
            id = "c1",
            name = "Coleção",
            owned = owned,
            known = known,
            itemCount = items,
        )

        val complete = CollectionReportItem.from(progress(3, 3))
        val incomplete = CollectionReportItem.from(progress(1, 4))
        val undefined = CollectionReportItem.from(progress(0, 0))
        val insufficient = CollectionReportItem.from(progress(3, 3), insufficientData = true)

        assertThat(complete.status).isEqualTo(CollectionReportStatus.COMPLETA)
        assertThat(complete.percent).isEqualTo(100)
        assertThat(incomplete.status).isEqualTo(CollectionReportStatus.INCOMPLETA)
        assertThat(incomplete.percent).isEqualTo(25)
        assertThat(incomplete.missingUnits).isEqualTo(3)
        assertThat(undefined.status).isEqualTo(CollectionReportStatus.SEM_DEFINICAO)
        assertThat(undefined.percent).isNull()
        assertThat(insufficient.status).isEqualTo(CollectionReportStatus.DADOS_INSUFICIENTES)
        assertThat(insufficient.percent).isEqualTo(100)
    }

    @Test
    public fun `grupo de duplicatas separa total e disponiveis`() {
        val group = DuplicateGroupItem(
            variantId = "v1",
            manufacturerName = "Hot Wheels",
            modelName = "Twin Mill",
            total = 2,
            available = 1,
        )

        assertThat(group.total).isEqualTo(2)
        assertThat(group.available).isEqualTo(1)
    }

    @Test
    public fun `periodo e modelos basicos preservam campos ausentes`() {
        val item = ValuationItem(
            exemplarId = "e1",
            internalCode = "HW-1",
            modelName = "Twin Mill",
            manufacturerName = "Hot Wheels",
        )
        assertThat(item.acquisitionDate).isNull()
        assertThat(item.valuationDate).isNull()
        assertThat(item.isCalculable).isFalse()
        assertThat(IsoDate.parseIsoOrNull("2026-01-15")).isNotNull()
    }
}
