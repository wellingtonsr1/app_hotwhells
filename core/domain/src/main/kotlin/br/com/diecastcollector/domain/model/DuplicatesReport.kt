package br.com.diecastcollector.domain.model

import java.util.Locale

/** Disponibilidade efetiva do exemplar no RF04 (FR-6082). */
public enum class ReportAvailability {
    TRADE,
    SALE,
    BOTH,
    UNAVAILABLE,
    NONE,
}

/** Exemplar dentro de um grupo de duplicatas (FR-6084). */
public data class DuplicateReportExemplar(
    val exemplarId: String,
    val internalCode: String,
    val condition: String,
    val status: String,
    val primaryPhotoPath: String? = null,
    val offerStatus: ReportAvailability = ReportAvailability.NONE,
    val askingPriceCents: Long? = null,
    val negotiationType: String? = null,
    val negotiationStatus: String? = null,
) {
    public val isAvailable: Boolean
        get() = offerStatus == ReportAvailability.TRADE ||
            offerStatus == ReportAvailability.SALE ||
            offerStatus == ReportAvailability.BOTH

    public val hasActiveNegotiation: Boolean
        get() = !negotiationType.isNullOrBlank()

    public val isExit: Boolean get() = status != "OWNED"
}

/** Grupo de duplicatas por `variant_id` (RC-10): só variantes com mais de um exemplar. */
public data class DuplicatesReportGroup(
    val variantId: String,
    val manufacturerName: String,
    val modelName: String,
    val seriesName: String? = null,
    val variantLabel: String? = null,
    val primaryPhotoPath: String? = null,
    val exemplars: List<DuplicateReportExemplar> = emptyList(),
) {
    public val total: Int get() = exemplars.size

    public val available: Int get() = exemplars.count { it.isAvailable }

    public val activeNegotiationCount: Int get() = exemplars.count { it.hasActiveNegotiation }

    public val isAvailable: Boolean get() = available > 0

    public val additionalExemplars: Int get() = (total - 1).coerceAtLeast(0)
}

/** Filtros do RF04 (§8): somente dimensões; período, valor e faixa não se aplicam (FR-6085). */
public data class DuplicatesFilter(
    val manufacturerId: String? = null,
    val seriesId: String? = null,
    val scale: String? = null,
    val variantId: String? = null,
    val locationId: String? = null,
    val condition: String? = null,
) {
    public val isActive: Boolean
        get() = manufacturerId != null || seriesId != null || scale != null ||
            variantId != null || locationId != null || condition != null

    public val activeDimensionCount: Int
        get() = listOf(manufacturerId, seriesId, scale, variantId, locationId, condition)
            .count { it != null }
}

/** Contagem de exemplares em grupos duplicados por modalidade de oferta (spec 029). */
public data class DuplicatesAvailabilityCounts(
    val trade: Int = 0,
    val sale: Int = 0,
    val both: Int = 0,
    val unavailable: Int = 0,
    val none: Int = 0,
) {
    public val total: Int get() = trade + sale + both + unavailable + none
}

/** Resultado do RF04: grupos ordenados e contagens de base. */
public data class DuplicatesReport(
    val groups: List<DuplicatesReportGroup> = emptyList(),
    val consideredCount: Int = 0,
    val exitedCount: Int = 0,
) {
    public val isEmpty: Boolean get() = groups.isEmpty()

    public val availableGroupCount: Int get() = groups.count { it.isAvailable }

    public val duplicateExemplars: Int get() = groups.sumOf { it.total }

    public val additionalExemplarCount: Int get() = groups.sumOf { it.additionalExemplars }

    public val availableExemplarCount: Int get() = groups.sumOf { it.available }

    public val availabilityCounts: DuplicatesAvailabilityCounts
        get() {
            val statuses = groups.flatMap { group -> group.exemplars.map { it.offerStatus } }
            return DuplicatesAvailabilityCounts(
                trade = statuses.count { it == ReportAvailability.TRADE },
                sale = statuses.count { it == ReportAvailability.SALE },
                both = statuses.count { it == ReportAvailability.BOTH },
                unavailable = statuses.count { it == ReportAvailability.UNAVAILABLE },
                none = statuses.count { it == ReportAvailability.NONE },
            )
        }

    public companion object {
        public fun empty(): DuplicatesReport = DuplicatesReport()
    }
}

/**
 * Duplicatas disponíveis (FR-6080–FR-6088, RC-10).
 *
 * Agrupa a população filtrada (todos os status, PD-01) por `variant_id` e mantém só grupos
 * com mais de um exemplar. «Disponível» é oferta `TRADE`/`SALE`/`BOTH`; `UNAVAILABLE` e
 * ausência de oferta não são disponíveis. A negociação ativa fica separada, sem remover o
 * exemplar de qualquer contagem. Ordenação: total ↓, disponível ↓, fabricante/modelo/variante.
 */
public object DuplicatesReportCalculator {

    public fun build(
        exemplars: List<ReportExemplar>,
        filter: DuplicatesFilter = DuplicatesFilter(),
        locations: List<ReportLocation> = emptyList(),
    ): DuplicatesReport {
        val filtered = filterDimensions(exemplars, filter, locations)
        val groups = filtered
            .groupBy { it.variantId }
            .mapNotNull { (variantId, members) ->
                if (members.size <= 1) return@mapNotNull null
                toGroup(variantId, members)
            }
            .sortedWith(
                compareByDescending<DuplicatesReportGroup> { it.total }
                    .thenByDescending { it.available }
                    .thenBy { it.manufacturerName.lowercase(Locale.ROOT) }
                    .thenBy { it.modelName.lowercase(Locale.ROOT) }
                    .thenBy { (it.variantLabel ?: "").lowercase(Locale.ROOT) }
                    .thenBy { it.variantId.lowercase(Locale.ROOT) },
            )
        return DuplicatesReport(
            groups = groups,
            consideredCount = filtered.size,
            exitedCount = filtered.count { it.isExit },
        )
    }

    private fun toGroup(variantId: String, members: List<ReportExemplar>): DuplicatesReportGroup {
        val first = members.first()
        val label = first.variantLabel.takeIf { it.isNotBlank() }
        return DuplicatesReportGroup(
            variantId = variantId,
            manufacturerName = first.manufacturerName,
            modelName = first.modelName,
            seriesName = first.seriesName?.takeIf { it.isNotBlank() },
            variantLabel = label,
            primaryPhotoPath = members.firstNotNullOfOrNull { exemplar ->
                exemplar.primaryPhotoPath?.takeIf { it.isNotBlank() }
            },
            exemplars = members
                .map { exemplar ->
                    DuplicateReportExemplar(
                        exemplarId = exemplar.exemplarId,
                        internalCode = exemplar.internalCode,
                        condition = exemplar.condition,
                        status = exemplar.status,
                        primaryPhotoPath = exemplar.primaryPhotoPath,
                        offerStatus = availabilityOf(exemplar.offerAvailability),
                        askingPriceCents = exemplar.offerAskingPriceCents,
                        negotiationType = exemplar.activeNegotiationType?.takeIf { it.isNotBlank() },
                        negotiationStatus = exemplar.activeNegotiationStatus?.takeIf { it.isNotBlank() },
                    )
                }
                .sortedBy { it.internalCode.lowercase(Locale.ROOT) },
        )
    }

    private fun availabilityOf(raw: String?): ReportAvailability = when (raw?.uppercase(Locale.ROOT)) {
        "TRADE" -> ReportAvailability.TRADE
        "SALE" -> ReportAvailability.SALE
        "BOTH" -> ReportAvailability.BOTH
        "UNAVAILABLE" -> ReportAvailability.UNAVAILABLE
        else -> ReportAvailability.NONE
    }

    private fun filterDimensions(
        exemplars: List<ReportExemplar>,
        filter: DuplicatesFilter,
        locations: List<ReportLocation>,
    ): List<ReportExemplar> {
        val locationScope = filter.locationId?.let {
            CompositionReportCalculator.locationScope(locations, it)
        }
        return exemplars.filter { exemplar ->
            (filter.manufacturerId == null || exemplar.manufacturerId == filter.manufacturerId) &&
                when (filter.seriesId) {
                    null -> true
                    CompositionFilter.NO_SERIES -> exemplar.seriesId.isNullOrBlank()
                    else -> exemplar.seriesId == filter.seriesId
                } &&
                (filter.scale == null || exemplar.scale == filter.scale) &&
                (filter.variantId == null || exemplar.variantId == filter.variantId) &&
                (locationScope == null || exemplar.locationId in locationScope) &&
                (filter.condition == null || exemplar.condition == filter.condition)
        }
    }
}
