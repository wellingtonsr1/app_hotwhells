package br.com.diecastcollector.domain.model

import java.util.Locale

/** Ordenação do RF05 (FR-6108): percentual decrescente ou variação absoluta decrescente. */
public enum class ValuationSortOrder { PERCENT, ABSOLUTE }

/**
 * Filtros do RF05 (§8): dimensões do exemplar, período pela data da avaliação atual e faixa
 * de valores sobre o valor atual estimado, ambos inclusivos (FR-6110).
 */
public data class ValuationFilter(
    val manufacturerId: String? = null,
    val seriesId: String? = null,
    val scale: String? = null,
    val variantId: String? = null,
    val locationId: String? = null,
    val condition: String? = null,
    val fromDate: IsoDate? = null,
    val toDate: IsoDate? = null,
    val minValueCents: Long? = null,
    val maxValueCents: Long? = null,
) {
    public val isActive: Boolean
        get() = manufacturerId != null || seriesId != null || scale != null ||
            variantId != null || locationId != null || condition != null ||
            fromDate != null || toDate != null || minValueCents != null || maxValueCents != null

    /** Quantidade de dimensões ativas (0..8), só para o badge da tela (FR-6110). */
    public val activeDimensionCount: Int
        get() = listOf(
            manufacturerId, seriesId, scale, variantId, locationId, condition,
        ).count { it != null } +
            (if (fromDate != null || toDate != null) 1 else 0) +
            (if (minValueCents != null || maxValueCents != null) 1 else 0)

    public val periodValid: Boolean
        get() = fromDate == null || toDate == null || !fromDate.isAfter(toDate)

    public val rangeValid: Boolean
        get() = minValueCents == null || maxValueCents == null || minValueCents <= maxValueCents
}

/**
 * Resultado do RF05: ranking (base completa) e exclusões por motivo (FR-6104, FR-6105).
 *
 * Os indicadores somam [consideredCount]: ranking + sem dados suficientes + datas
 * inconsistentes (FR-6109). Percentual não calculável (custo zero) fica fora da ordenação
 * por percentual, nunca tratado como 0% (FR-6108).
 */
public data class ValuationReport(
    val order: ValuationSortOrder = ValuationSortOrder.PERCENT,
    val items: List<ValuationItem> = emptyList(),
    val exclusions: List<ValuationItem> = emptyList(),
    val consideredCount: Int = 0,
    val exitedCount: Int = 0,
) {
    public val completeBaseCount: Int get() = items.size

    public val appreciatedCount: Int
        get() = items.count { (it.absoluteDiffCents ?: 0L) > 0L }

    public val depreciatedCount: Int
        get() = items.count { (it.absoluteDiffCents ?: 0L) < 0L }

    public val stableCount: Int
        get() = items.count { it.isCalculable && (it.absoluteDiffCents ?: 0L) == 0L }

    public val insufficientDataCount: Int
        get() = exclusions.count { it.exclusion != ValuationExclusion.DATAS_INCONSISTENTES }

    public val inconsistentDatesCount: Int
        get() = exclusions.count { it.exclusion == ValuationExclusion.DATAS_INCONSISTENTES }

    public val isEmpty: Boolean get() = items.isEmpty() && exclusions.isEmpty()

    public companion object {
        public fun empty(order: ValuationSortOrder = ValuationSortOrder.PERCENT): ValuationReport =
            ValuationReport(order = order)
    }
}

/**
 * Modelos mais valorizados (FR-6100–FR-6114, RC-06, PD-02).
 *
 * Reutiliza `Acquisition.totalCost()` e a última avaliação resolvida pelo `ReportDao`
 * (`date DESC, created_at DESC`). Linha = exemplar; o modelo e a variante são identificação.
 */
public object ValuationReportCalculator {

    public fun build(
        exemplars: List<ReportExemplar>,
        order: ValuationSortOrder = ValuationSortOrder.PERCENT,
        filter: ValuationFilter = ValuationFilter(),
        locations: List<ReportLocation> = emptyList(),
    ): ValuationReport {
        val filtered = filterDimensions(exemplars, filter, locations)

        val items = filtered.map { exemplar ->
            ValuationItem.from(
                exemplarId = exemplar.exemplarId,
                internalCode = exemplar.internalCode,
                modelName = exemplar.modelName,
                manufacturerName = exemplar.manufacturerName,
                seriesName = exemplar.seriesName?.takeIf { it.isNotBlank() },
                variantLabel = exemplar.variantLabel.takeIf { it.isNotBlank() },
                primaryPhotoPath = exemplar.primaryPhotoPath,
                acquisition = toAcquisition(exemplar),
                valuation = toValuation(exemplar),
                status = exemplar.status,
                scale = exemplar.scale,
            )
        }.filter { item -> matchesFilter(item, filter) }

        val (ranked, excluded) = items.partition { it.exclusion == null }

        val sortedRanked = when (order) {
            ValuationSortOrder.PERCENT -> ranked.sortedWith(
                compareBy<ValuationItem> { if (it.percentTenths == null) 1 else 0 }
                    .thenByDescending { it.percentTenths ?: Long.MIN_VALUE }
                    .thenByDescending { it.absoluteDiffCents ?: Long.MIN_VALUE }
                    .thenBy { it.modelName.lowercase(Locale.ROOT) }
                    .thenBy { it.internalCode.lowercase(Locale.ROOT) },
            )
            ValuationSortOrder.ABSOLUTE -> ranked.sortedWith(
                compareByDescending<ValuationItem> { it.absoluteDiffCents ?: Long.MIN_VALUE }
                    .thenByDescending { it.percentTenths ?: Long.MIN_VALUE }
                    .thenBy { it.modelName.lowercase(Locale.ROOT) }
                    .thenBy { it.internalCode.lowercase(Locale.ROOT) },
            )
        }

        val sortedExcluded = excluded.sortedWith(
            compareBy<ValuationItem> { it.modelName.lowercase(Locale.ROOT) }
                .thenBy { it.internalCode.lowercase(Locale.ROOT) },
        )

        return ValuationReport(
            order = order,
            items = sortedRanked,
            exclusions = sortedExcluded,
            consideredCount = items.size,
            exitedCount = filtered.count { it.isExit },
        )
    }

    private fun matchesFilter(item: ValuationItem, filter: ValuationFilter): Boolean {
        val hasPeriod = filter.fromDate != null || filter.toDate != null
        if (hasPeriod) {
            if (!filter.periodValid) return false
            val date = item.valuationDate ?: return false
            if (filter.fromDate != null && date < filter.fromDate) return false
            if (filter.toDate != null && date > filter.toDate) return false
        }
        val hasRange = filter.minValueCents != null || filter.maxValueCents != null
        if (hasRange) {
            if (!filter.rangeValid) return false
            val value = item.currentCents ?: return false
            if (filter.minValueCents?.let { value < it } == true) return false
            if (filter.maxValueCents?.let { value > it } == true) return false
        }
        return true
    }

    private fun filterDimensions(
        exemplars: List<ReportExemplar>,
        filter: ValuationFilter,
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

    private fun toAcquisition(exemplar: ReportExemplar): Acquisition? {
        val price = exemplar.acquisitionPriceCents
            ?.let { runCatching { MoneyCents(it) }.getOrNull() }
            ?: return null
        val date = exemplar.acquisitionDate
            ?.takeIf { it.isNotBlank() }
            ?.let { IsoDate.parseIsoOrNull(it) }
            ?: return null
        return Acquisition(
            id = "",
            exemplarId = exemplar.exemplarId,
            date = date,
            price = price,
            shipping = exemplar.acquisitionShippingCents
                ?.let { runCatching { MoneyCents(it) }.getOrNull() },
            discount = exemplar.acquisitionDiscountCents
                ?.let { runCatching { MoneyCents(it) }.getOrNull() },
            createdAt = java.time.Instant.EPOCH,
            updatedAt = java.time.Instant.EPOCH,
        )
    }

    private fun toValuation(exemplar: ReportExemplar): Valuation? {
        val value = exemplar.valuationValueCents
            ?.let { runCatching { MoneyCents(it) }.getOrNull() }
            ?: return null
        val date = exemplar.valuationDate
            ?.takeIf { it.isNotBlank() }
            ?.let { IsoDate.parseIsoOrNull(it) }
            ?: return null
        return Valuation(
            id = "",
            exemplarId = exemplar.exemplarId,
            value = value,
            date = date,
            source = exemplar.valuationSource,
            createdAt = java.time.Instant.EPOCH,
        )
    }
}
