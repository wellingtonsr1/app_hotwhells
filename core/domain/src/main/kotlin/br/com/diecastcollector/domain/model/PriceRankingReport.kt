package br.com.diecastcollector.domain.model

import java.time.Instant
import java.time.LocalDate
import java.util.Locale

/** Ordem do ranking RF02 (FR-6042). */
public enum class PriceSortOrder { DESC, ASC }

/**
 * Filtros do RF02 (FR-6047, §8): dimensões do exemplar, período pela data da base e faixa
 * de valores da base, ambos inclusivos.
 */
public data class PriceRankingFilter(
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

    public val periodValid: Boolean
        get() = fromDate == null || toDate == null || !fromDate.isAfter(toDate)

    public val rangeValid: Boolean
        get() = minValueCents == null || maxValueCents == null || minValueCents <= maxValueCents

    /** Número de dimensões ativas (0..8): 6 de exemplar + período + faixa de valor. */
    public val activeDimensionCount: Int
        get() = listOf(manufacturerId, seriesId, scale, variantId, locationId, condition)
            .count { it != null } +
            (if (fromDate != null || toDate != null) 1 else 0) +
            (if (minValueCents != null || maxValueCents != null) 1 else 0)
}

/** Exemplar sem valor na base ativa, listado no sheet de pendências (fora do ranking). */
public data class PriceRankingPendingItem(
    val exemplarId: String,
    val internalCode: String,
    val modelName: String,
    val manufacturerName: String,
    val primaryPhotoPath: String? = null,
    /** Caminho da localização (caixa/prateleira), quando houver. */
    val locationName: String? = null,
)

/** Resultado do RF02: itens ordenados e contagens de base/exclusões (FR-6045). */
public data class PriceRankingReport(
    val base: PriceBase,
    val order: PriceSortOrder,
    val items: List<PriceRankingItem> = emptyList(),
    val consideredCount: Int = 0,
    val withoutBaseValueCount: Int = 0,
    val exitedCount: Int = 0,
    /** Exemplares sem valor na base ativa, fora da ordenação principal. */
    val pendingItems: List<PriceRankingPendingItem> = emptyList(),
) {
    public val isEmpty: Boolean get() = items.isEmpty()

    public companion object {
        public fun empty(
            base: PriceBase = PriceBase.ESTIMATED,
            order: PriceSortOrder = PriceSortOrder.DESC,
        ): PriceRankingReport = PriceRankingReport(base, order)
    }
}

/**
 * Ranking do RF02 (FR-6040–FR-6046, RC-04, RC-05, PD-09).
 *
 * «Valor estimado» usa a última avaliação já resolvida pelo `ReportDao`
 * (`date DESC, created_at DESC`). «Valor pago» usa `Acquisition.totalCost()`. Exemplar sem
 * valor na base fica fora do ranking e é contado em [PriceRankingReport.withoutBaseValueCount];
 * nunca vira R$ 0,00. A diferença é estimado − pago e só existe com os dois valores.
 */
public object PriceRankingReportCalculator {

    public fun build(
        exemplars: List<ReportExemplar>,
        base: PriceBase = PriceBase.ESTIMATED,
        order: PriceSortOrder = PriceSortOrder.DESC,
        filter: PriceRankingFilter = PriceRankingFilter(),
        locations: List<ReportLocation> = emptyList(),
    ): PriceRankingReport {
        val filtered = filterDimensions(exemplars, filter, locations)
        val missing = filtered.filter { baseValueCents(it, base) == null }
        val missingBase = missing.size
        val pendingItems = missing
            .map { toPendingItem(it, locations) }
            .sortedWith(
                compareBy<PriceRankingPendingItem> { it.modelName.lowercase(Locale.ROOT) }
                    .thenBy { it.internalCode.lowercase(Locale.ROOT) },
            )

        val items = filtered.mapNotNull { exemplar ->
            val value = baseValueCents(exemplar, base) ?: return@mapNotNull null
            val reference = referenceDate(exemplar, base)
            if (!matchesPeriod(reference, filter)) return@mapNotNull null
            if (filter.minValueCents?.let { value < it } == true) return@mapNotNull null
            if (filter.maxValueCents?.let { value > it } == true) return@mapNotNull null
            toItem(exemplar, base, value, reference)
        }.sortedWith(
            (if (order == PriceSortOrder.DESC) {
                compareByDescending<PriceRankingItem> { it.baseValueCents }
            } else {
                compareBy<PriceRankingItem> { it.baseValueCents }
            })
                .thenBy { it.modelName.lowercase(Locale.ROOT) }
                .thenBy { it.internalCode.lowercase(Locale.ROOT) },
        )

        return PriceRankingReport(
            base = base,
            order = order,
            items = items,
            consideredCount = filtered.size,
            withoutBaseValueCount = missingBase,
            exitedCount = filtered.count { it.isExit },
            pendingItems = pendingItems,
        )
    }

    /** Valor da base escolhida; nulo quando o dado não existe (nunca zero inventado). */
    public fun baseValueCents(exemplar: ReportExemplar, base: PriceBase): Long? = when (base) {
        PriceBase.ESTIMATED -> exemplar.valuationValueCents
        PriceBase.PAID -> acquisitionTotalCents(exemplar)
    }

    /** Custo total pela regra única de `Acquisition.totalCost()` (RC-04). */
    public fun acquisitionTotalCents(exemplar: ReportExemplar): Long? {
        if (exemplar.acquisitionPriceCents == null) return null
        val price = moneyOrNull(exemplar.acquisitionPriceCents) ?: return null
        val acquisition = Acquisition(
            id = "",
            exemplarId = exemplar.exemplarId,
            date = parseDate(exemplar.acquisitionDate) ?: IsoDate(LocalDate.of(1970, 1, 1)),
            price = price,
            shipping = moneyOrNull(exemplar.acquisitionShippingCents),
            discount = moneyOrNull(exemplar.acquisitionDiscountCents),
            createdAt = Instant.EPOCH,
            updatedAt = Instant.EPOCH,
        )
        return acquisition.totalCost()?.cents
    }

    public fun referenceDate(exemplar: ReportExemplar, base: PriceBase): IsoDate? = when (base) {
        PriceBase.ESTIMATED -> parseDate(exemplar.valuationDate)
        PriceBase.PAID -> parseDate(exemplar.acquisitionDate)
    }

    private fun toPendingItem(
        exemplar: ReportExemplar,
        locations: List<ReportLocation>,
    ): PriceRankingPendingItem = PriceRankingPendingItem(
        exemplarId = exemplar.exemplarId,
        internalCode = exemplar.internalCode,
        modelName = exemplar.modelName,
        manufacturerName = exemplar.manufacturerName,
        primaryPhotoPath = exemplar.primaryPhotoPath,
        locationName = locationPath(exemplar, locations),
    )

    private fun locationPath(
        exemplar: ReportExemplar,
        locations: List<ReportLocation>,
    ): String? {
        val byId = locations.associateBy { it.id }
        val names = mutableListOf<String>()
        val seen = mutableSetOf<String>()
        var current = exemplar.locationId?.let { byId[it] }
        while (current != null && seen.add(current.id)) {
            names += current.name
            current = current.parentId?.let { byId[it] }
        }
        return names.takeIf { it.isNotEmpty() }?.reversed()?.joinToString(" / ")
            ?: exemplar.locationName?.takeIf { it.isNotBlank() }
    }

    private fun toItem(
        exemplar: ReportExemplar,
        base: PriceBase,
        value: Long,
        reference: IsoDate?,
    ): PriceRankingItem = PriceRankingItem(
        exemplarId = exemplar.exemplarId,
        internalCode = exemplar.internalCode,
        modelName = exemplar.modelName,
        manufacturerName = exemplar.manufacturerName,
        seriesName = exemplar.seriesName,
        variantLabel = exemplar.variantLabel.takeIf { it.isNotBlank() },
        primaryPhotoPath = exemplar.primaryPhotoPath,
        baseValueCents = value,
        referenceDate = reference,
        paidCents = acquisitionTotalCents(exemplar),
        estimatedCents = exemplar.valuationValueCents,
        valuationSource = exemplar.valuationSource,
        acquisitionDate = parseDate(exemplar.acquisitionDate),
        valuationDate = parseDate(exemplar.valuationDate),
        status = exemplar.status,
    )

    private fun filterDimensions(
        exemplars: List<ReportExemplar>,
        filter: PriceRankingFilter,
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

    private fun matchesPeriod(reference: IsoDate?, filter: PriceRankingFilter): Boolean {
        if (filter.fromDate == null && filter.toDate == null) return true
        if (reference == null) return false
        if (!filter.periodValid) return false
        if (filter.fromDate != null && reference < filter.fromDate) return false
        if (filter.toDate != null && reference > filter.toDate) return false
        return true
    }

    private fun parseDate(raw: String?): IsoDate? =
        raw?.takeIf { it.isNotBlank() }?.let { IsoDate.parseIsoOrNull(it) }

    private fun moneyOrNull(cents: Long?): MoneyCents? =
        cents?.let { runCatching { MoneyCents(it) }.getOrNull() }
}
