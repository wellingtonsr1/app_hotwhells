package br.com.diecastcollector.domain.model

import com.google.common.truth.Truth.assertThat
import org.junit.Test

/** RF06 — coleção completa versus incompleta (T032, FR-6130–FR-6142, itens 15–16 do §12). */
public class CompletionReportTest {

    @Test
    public fun `completa e incompleta usam unidades e percentual da regra unica`() {
        val source = CompletionSource(
            collections = listOf(
                collection(
                    "c1",
                    "Completa",
                    item("i1", expected = 2, owned = 2),
                    item("i2", expected = 1, owned = 1),
                ),
                collection(
                    "c2",
                    "Incompleta",
                    item("i3", expected = 2, owned = 1),
                    item("i4", expected = 2, owned = 0),
                ),
            ),
        )

        val report = CompletionReportCalculator.build(source)

        val complete = report.collections.first { it.collectionId == "c1" }
        assertThat(complete.status).isEqualTo(CollectionReportStatus.COMPLETA)
        assertThat(complete.known).isEqualTo(3)
        assertThat(complete.owned).isEqualTo(3)
        assertThat(complete.percent).isEqualTo(100)
        assertThat(complete.missingUnits).isEqualTo(0)
        assertThat(complete.acquired).hasSize(2)
        assertThat(complete.missing).isEmpty()

        val incomplete = report.collections.first { it.collectionId == "c2" }
        assertThat(incomplete.status).isEqualTo(CollectionReportStatus.INCOMPLETA)
        assertThat(incomplete.known).isEqualTo(4)
        assertThat(incomplete.owned).isEqualTo(1)
        assertThat(incomplete.percent).isEqualTo(25)
        assertThat(incomplete.missingUnits).isEqualTo(3)
        assertThat(incomplete.missing).hasSize(2)
        assertThat(incomplete.missing.first { it.itemId == "i3" }.missingUnits).isEqualTo(1)

        assertThat(report.completeCount).isEqualTo(1)
        assertThat(report.incompleteCount).isEqualTo(1)
    }

    @Test
    public fun `sem definicao nunca vira completa nem zero por cento`() {
        val source = CompletionSource(
            collections = listOf(
                collection("c1", "Vazia"),
                collection("c2", "Só não colecionável", item("i1", nonCollectible = true)),
                collection("c3", "Só zero", item("i2", expected = 0, owned = 1)),
            ),
        )

        val report = CompletionReportCalculator.build(source)

        report.collections.forEach { col ->
            assertThat(col.status).isEqualTo(CollectionReportStatus.SEM_DEFINICAO)
            assertThat(col.percent).isNull()
            assertThat(col.known).isEqualTo(0)
        }
        assertThat(report.undefinedCount).isEqualTo(3)
        assertThat(report.completeCount).isEqualTo(0)
    }

    @Test
    public fun `dados insuficientes com zero esperado ou alvo arquivado`() {
        val source = CompletionSource(
            collections = listOf(
                collection(
                    "c1",
                    "Item zero no meio",
                    item("i1", expected = 2, owned = 2),
                    item("i2", expected = 0, owned = 0),
                ),
                collection(
                    "c2",
                    "Alvo ausente",
                    item("i3", expected = 1, owned = 1),
                ).copy(targetMissingItemIds = setOf("i3")),
            ),
        )

        val report = CompletionReportCalculator.build(source)

        report.collections.forEach { col ->
            assertThat(col.status).isEqualTo(CollectionReportStatus.DADOS_INSUFICIENTES)
        }
        assertThat(report.insufficientCount).isEqualTo(2)
        assertThat(report.completeCount).isEqualTo(0)
    }

    @Test
    public fun `serie sem colecao fica sem definicao e nao ganha selo`() {
        val source = CompletionSource(
            collections = listOf(
                collection("c1", "Com Mainline", item("i1", expected = 1, owned = 1))
                    .copy(seriesIds = setOf("s1")),
            ),
            series = listOf(
                CompletionSeries("s2", "Zebra", "Matchbox"),
                CompletionSeries("s1", "Mainline", "Hot Wheels"),
                CompletionSeries("s3", "Avenida", "Hot Wheels"),
            ),
        )

        val report = CompletionReportCalculator.build(source)

        assertThat(report.seriesWithoutDefinition.map { it.id }).containsExactly("s3", "s2").inOrder()
        assertThat(report.completeCount).isEqualTo(1)
    }

    @Test
    public fun `filtro local por status nao altera os indicadores e ordena`() {
        val source = CompletionSource(
            collections = listOf(
                collection("c1", "Zeta", item("i1", expected = 4, owned = 1)),
                collection("c2", "Alfa", item("i2", expected = 2, owned = 2)),
                collection("c3", "Meio", item("i3", expected = 2, owned = 1)),
            ),
        )

        val onlyIncomplete = CompletionReportCalculator.build(
            source,
            statusFilter = CollectionReportStatus.INCOMPLETA,
        )
        assertThat(onlyIncomplete.collections.map { it.name }).containsExactly("Meio", "Zeta").inOrder()
        assertThat(onlyIncomplete.totalCount).isEqualTo(3)
        assertThat(onlyIncomplete.completeCount).isEqualTo(1)
        assertThat(onlyIncomplete.incompleteCount).isEqualTo(2)

        val byPercent = CompletionReportCalculator.build(
            source,
            order = CompletionSortOrder.PERCENT,
        )
        assertThat(byPercent.collections.map { it.name })
            .containsExactly("Alfa", "Meio", "Zeta").inOrder()
    }

    @Test
    public fun `item de modelo e expected maior que um respeitam a mesma regra`() {
        val source = CompletionSource(
            collections = listOf(
                completionSource("c1", "Modelos")
                    .copy(
                        items = listOf(
                            modelItem("i1", expected = 2, owned = 3),
                        ),
                    ),
            ),
        )

        val report = CompletionReportCalculator.build(source)
        val col = report.collections.single()

        assertThat(col.known).isEqualTo(2)
        assertThat(col.owned).isEqualTo(2)
        assertThat(col.status).isEqualTo(CollectionReportStatus.COMPLETA)
        assertThat(col.percent).isEqualTo(100)
    }

    private fun collection(
        id: String,
        name: String,
        vararg items: CollectionItemStatus,
    ): CompletionCollectionSource = completionSource(id, name).copy(
        items = items.map { it.copy(collectionId = id) },
    )

    private fun completionSource(id: String, name: String): CompletionCollectionSource =
        CompletionCollectionSource(id = id, name = name)

    private fun item(
        id: String,
        expected: Int = 1,
        owned: Int = 0,
        nonCollectible: Boolean = false,
        collectionId: String = "c1",
    ): CollectionItemStatus = CollectionItemStatus(
        itemId = id,
        collectionId = collectionId,
        variantId = "v-$id",
        label = "Modelo $id",
        expected = expected,
        nonCollectible = nonCollectible,
        ownedExemplars = owned,
    )

    private fun modelItem(
        id: String,
        expected: Int = 1,
        owned: Int = 0,
    ): CollectionItemStatus = CollectionItemStatus(
        itemId = id,
        collectionId = "c1",
        modelId = "m-$id",
        label = "Modelo $id",
        expected = expected,
        ownedExemplars = owned,
    )
}
