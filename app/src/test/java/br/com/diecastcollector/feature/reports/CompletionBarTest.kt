package br.com.diecastcollector.feature.reports

import br.com.diecastcollector.domain.model.CollectionReportStatus
import br.com.diecastcollector.domain.model.CompletionCollection
import com.google.common.truth.Truth.assertThat
import org.junit.Test

/** Helpers de apresentação de Coleção completa versus incompleta (spec 031, T004). */
public class CompletionBarTest {

    private fun collection(
        id: String,
        status: CollectionReportStatus,
        known: Int,
        owned: Int,
    ): CompletionCollection = CompletionCollection(
        collectionId = id,
        name = id,
        known = known,
        owned = owned,
        itemCount = 1,
        status = status,
    )

    @Test
    public fun `completude geral soma exemplares das colecoes completas e incompletas`() {
        val collections = listOf(
            collection("c1", CollectionReportStatus.COMPLETA, known = 2, owned = 2),
            collection("c2", CollectionReportStatus.INCOMPLETA, known = 2, owned = 1),
            collection("c3", CollectionReportStatus.SEM_DEFINICAO, known = 0, owned = 0),
            collection("c4", CollectionReportStatus.DADOS_INSUFICIENTES, known = 10, owned = 10),
        )
        assertThat(completionOverallPercent(collections)).isEqualTo(75)
    }

    @Test
    public fun `completude geral e nula sem colecoes completas ou incompletas`() {
        val collections = listOf(
            collection("c3", CollectionReportStatus.SEM_DEFINICAO, known = 0, owned = 0),
            collection("c4", CollectionReportStatus.DADOS_INSUFICIENTES, known = 5, owned = 5),
        )
        assertThat(completionOverallPercent(collections)).isNull()
        assertThat(completionOverallPercent(emptyList())).isNull()
    }

    @Test
    public fun `completude geral preserva zero e cem por cento reais`() {
        assertThat(
            completionOverallPercent(
                listOf(collection("c5", CollectionReportStatus.INCOMPLETA, known = 10, owned = 0)),
            ),
        ).isEqualTo(0)
        assertThat(
            completionOverallPercent(
                listOf(collection("c1", CollectionReportStatus.COMPLETA, known = 3, owned = 3)),
            ),
        ).isEqualTo(100)
    }

    @Test
    public fun `fracao da barra e percentual dividido por cem e nulo nao desenha`() {
        assertThat(completionBarFraction(null)).isEqualTo(0f)
        assertThat(completionBarFraction(0)).isEqualTo(0f)
        assertThat(completionBarFraction(25)).isEqualTo(0.25f)
        assertThat(completionBarFraction(50)).isEqualTo(0.5f)
        assertThat(completionBarFraction(75)).isEqualTo(0.75f)
        assertThat(completionBarFraction(100)).isEqualTo(1f)
    }

    @Test
    public fun `descricao acessivel informa nome situacao percentual e exemplares`() {
        assertThat(
            completionBarDescription("Alfa", "Completa", 100, 2, 2),
        ).isEqualTo("Alfa, Completa, 100% de completude, 2 de 2 exemplares")
        assertThat(
            completionBarDescription("Zeta", "Incompleta", 50, 1, 2),
        ).isEqualTo("Zeta, Incompleta, 50% de completude, 1 de 2 exemplares")
    }

    @Test
    public fun `descricao acessivel avisa quando a completude nao e calculavel`() {
        assertThat(
            completionBarDescription("Beta", "Sem definição", null, 0, 0),
        ).isEqualTo("Beta, Sem definição, completude não calculável")
    }
}
