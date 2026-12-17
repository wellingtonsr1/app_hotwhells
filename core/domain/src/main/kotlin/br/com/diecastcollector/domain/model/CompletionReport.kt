package br.com.diecastcollector.domain.model

import java.time.Instant
import java.util.Locale

/** Ordenação do RF06 (FR-6138): alfabética ou por percentual decrescente. */
public enum class CompletionSortOrder { ALPHABETICAL, PERCENT }

/** Série do catálogo, para a lista «Sem definição de itens esperados» (FR-6136). */
public data class CompletionSeries(
    val id: String,
    val name: String,
    val manufacturerName: String,
)

/**
 * Coleção ativa com itens já resolvidos, fornecida pelo repositório (RC-11).
 *
 * `targetMissingItemIds` identifica itens colecionáveis que apontam para variante/modelo
 * arquivado ou ausente (FR-6133); `seriesIds` são as séries cobertas por itens da coleção.
 */
public data class CompletionCollectionSource(
    val id: String,
    val name: String,
    val parentId: String? = null,
    val items: List<CollectionItemStatus> = emptyList(),
    val targetMissingItemIds: Set<String> = emptySet(),
    val seriesIds: Set<String> = emptySet(),
)

/** Fonte do RF06: coleções ativas e séries ativas do catálogo. */
public data class CompletionSource(
    val collections: List<CompletionCollectionSource> = emptyList(),
    val series: List<CompletionSeries> = emptyList(),
)

/** Linha do RF06 por coleção, com as listas de faltantes e adquiridos (FR-6131–FR-6134). */
public data class CompletionCollection(
    val collectionId: String,
    val name: String,
    val known: Int,
    val owned: Int,
    val itemCount: Int,
    val status: CollectionReportStatus,
    val missing: List<CollectionItemStatus> = emptyList(),
    val acquired: List<CollectionItemStatus> = emptyList(),
) {
    /** Percentual inteiro igual ao do Painel/Coleções; nulo quando não há itens conhecidos. */
    public val percent: Int?
        get() = if (known <= 0) {
            null
        } else {
            ((owned.toLong() * 100L) / known.toLong()).toInt().coerceIn(0, 100)
        }

    public val missingUnits: Int get() = (known - owned).coerceAtLeast(0)

    public val missingItemLines: Int get() = missing.size

    public val acquiredItemLines: Int get() = acquired.size
}

/**
 * Resultado do RF06: coleções ativas (filtradas por status) e séries sem definição.
 *
 * `totalCount`/contagens de status consideram todas as coleções ativas, mesmo com filtro
 * local aplicado — o filtro muda a lista, não o resumo (FR-6138).
 */
public data class CompletionReport(
    val collections: List<CompletionCollection> = emptyList(),
    val seriesWithoutDefinition: List<CompletionSeries> = emptyList(),
    val statusFilter: CollectionReportStatus? = null,
    val order: CompletionSortOrder = CompletionSortOrder.ALPHABETICAL,
    val totalCount: Int = 0,
    val completeCount: Int = 0,
    val incompleteCount: Int = 0,
    val undefinedCount: Int = 0,
    val insufficientCount: Int = 0,
) {
    public val isEmpty: Boolean get() = collections.isEmpty()

    public companion object {
        public fun empty(): CompletionReport = CompletionReport()
    }
}

/**
 * Coleção completa versus incompleta (FR-6130–FR-6142, RC-11, PD-06).
 *
 * Reutiliza `CollectionProgressCalculator`: as mesmas unidades esperadas/adquiridas e o
 * mesmo percentual do Painel e da tela Coleções. Série sem coleção, coleção vazia e itens
 * inconsistentes nunca são apresentados como completos.
 */
public object CompletionReportCalculator {

    public fun build(
        source: CompletionSource,
        statusFilter: CollectionReportStatus? = null,
        order: CompletionSortOrder = CompletionSortOrder.ALPHABETICAL,
    ): CompletionReport {
        val all = source.collections.map { col -> toCollection(col) }

        val filtered = if (statusFilter == null) {
            all
        } else {
            all.filter { it.status == statusFilter }
        }

        val sorted = when (order) {
            CompletionSortOrder.ALPHABETICAL -> filtered.sortedBy { it.name.lowercase(Locale.ROOT) }
            CompletionSortOrder.PERCENT -> filtered.sortedWith(
                compareBy<CompletionCollection> { if (it.percent == null) 1 else 0 }
                    .thenByDescending { it.percent ?: -1 }
                    .thenBy { it.name.lowercase(Locale.ROOT) },
            )
        }

        val coveredSeries = source.collections.flatMap { it.seriesIds }.toSet()
        val seriesWithoutDefinition = source.series
            .filter { it.id !in coveredSeries }
            .sortedWith(
                compareBy<CompletionSeries> { it.manufacturerName.lowercase(Locale.ROOT) }
                    .thenBy { it.name.lowercase(Locale.ROOT) },
            )

        return CompletionReport(
            collections = sorted,
            seriesWithoutDefinition = seriesWithoutDefinition,
            statusFilter = statusFilter,
            order = order,
            totalCount = all.size,
            completeCount = all.count { it.status == CollectionReportStatus.COMPLETA },
            incompleteCount = all.count { it.status == CollectionReportStatus.INCOMPLETA },
            undefinedCount = all.count { it.status == CollectionReportStatus.SEM_DEFINICAO },
            insufficientCount = all.count { it.status == CollectionReportStatus.DADOS_INSUFICIENTES },
        )
    }

    private fun toCollection(source: CompletionCollectionSource): CompletionCollection {
        val progress = CollectionProgressCalculator.calculate(
            collection = Collection(
                id = source.id,
                name = source.name,
                parentId = source.parentId,
                createdAt = Instant.EPOCH,
                updatedAt = Instant.EPOCH,
            ),
            items = source.items,
        )
        val insufficient = isInsufficient(source)
        val status = when {
            insufficient -> CollectionReportStatus.DADOS_INSUFICIENTES
            progress.known <= 0 -> CollectionReportStatus.SEM_DEFINICAO
            progress.owned >= progress.known -> CollectionReportStatus.COMPLETA
            else -> CollectionReportStatus.INCOMPLETA
        }
        val collectible = source.items.filterNot { it.nonCollectible }
        return CompletionCollection(
            collectionId = source.id,
            name = source.name,
            known = progress.known,
            owned = progress.owned,
            itemCount = progress.itemCount,
            status = status,
            missing = collectible.filter { it.isMissing }.sortedBy { it.label.lowercase(Locale.ROOT) },
            acquired = collectible.filter { it.isOwned }.sortedBy { it.label.lowercase(Locale.ROOT) },
        )
    }

    /**
     * Dados insuficientes (FR-6133): item colecionável com alvo arquivado/ausente, ou
     * item colecionável com `expected = 0` quando há outro item com esperado positivo.
     */
    private fun isInsufficient(source: CompletionCollectionSource): Boolean {
        val collectible = source.items.filterNot { it.nonCollectible }
        val missingTarget = collectible.any { it.itemId in source.targetMissingItemIds }
        val hasPositive = collectible.any { it.expected > 0 }
        val zeroExpected = collectible.any { it.expected == 0 }
        return missingTarget || (hasPositive && zeroExpected)
    }
}
