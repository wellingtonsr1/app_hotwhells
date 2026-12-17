package br.com.diecastcollector.domain.model

import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.ChronoUnit
import java.util.Locale

/** Períodos do RF03 (FR-6060, PD-09: «Últimos 30 dias» é o padrão). */
public enum class SpendingPeriodPreset {
    LAST_7_DAYS,
    LAST_30_DAYS,
    LAST_90_DAYS,
    LAST_12_MONTHS,
    CURRENT_YEAR,
    PREVIOUS_YEAR,
    CUSTOM,
}

/** Período escolhido; as pontas só valem para [SpendingPeriodPreset.CUSTOM]. */
public data class SpendingPeriod(
    val preset: SpendingPeriodPreset = SpendingPeriodPreset.LAST_30_DAYS,
    val from: IsoDate? = null,
    val to: IsoDate? = null,
) {
    public val isValid: Boolean
        get() = preset != SpendingPeriodPreset.CUSTOM ||
            from == null || to == null || !from.isAfter(to)
}

/** Janela resolvida (inclusiva) e janela anterior de comparação (FR-6061, FR-6067). */
public data class SpendingWindow(
    val from: IsoDate?,
    val to: IsoDate?,
    val previousFrom: IsoDate?,
    val previousTo: IsoDate?,
    val comparable: Boolean,
)

/** Resolve os presets e o personalizado (RC-07). */
public object SpendingPeriodCalculator {

    public fun isValid(period: SpendingPeriod): Boolean = period.isValid

    public fun resolve(period: SpendingPeriod, today: IsoDate): SpendingWindow {
        val todayDate = today.value
        return when (period.preset) {
            SpendingPeriodPreset.LAST_7_DAYS -> fixedDays(todayDate, 7)
            SpendingPeriodPreset.LAST_30_DAYS -> fixedDays(todayDate, 30)
            SpendingPeriodPreset.LAST_90_DAYS -> fixedDays(todayDate, 90)
            SpendingPeriodPreset.LAST_12_MONTHS -> {
                val from = YearMonth.from(todayDate).minusMonths(11).atDay(1)
                durationComparison(from, todayDate, openTo = todayDate)
            }
            SpendingPeriodPreset.CURRENT_YEAR -> {
                val from = LocalDate.of(todayDate.year, 1, 1)
                val previousFrom = LocalDate.of(todayDate.year - 1, 1, 1)
                val previousTo = todayDate.minusYears(1)
                SpendingWindow(
                    from = IsoDate(from),
                    to = IsoDate(todayDate),
                    previousFrom = IsoDate(previousFrom),
                    previousTo = IsoDate(previousTo),
                    comparable = true,
                )
            }
            SpendingPeriodPreset.PREVIOUS_YEAR -> {
                val year = todayDate.year - 1
                SpendingWindow(
                    from = IsoDate(LocalDate.of(year, 1, 1)),
                    to = IsoDate(LocalDate.of(year, 12, 31)),
                    previousFrom = IsoDate(LocalDate.of(year - 1, 1, 1)),
                    previousTo = IsoDate(LocalDate.of(year - 1, 12, 31)),
                    comparable = true,
                )
            }
            SpendingPeriodPreset.CUSTOM -> resolveCustom(period, todayDate)
        }
    }

    private fun fixedDays(today: LocalDate, days: Long): SpendingWindow {
        val from = today.minusDays(days - 1)
        val previousTo = from.minusDays(1)
        val previousFrom = previousTo.minusDays(days - 1)
        return SpendingWindow(
            from = IsoDate(from),
            to = IsoDate(today),
            previousFrom = IsoDate(previousFrom),
            previousTo = IsoDate(previousTo),
            comparable = true,
        )
    }

    private fun durationComparison(
        from: LocalDate,
        effectiveEnd: LocalDate,
        openTo: LocalDate?,
    ): SpendingWindow {
        val duration = if (effectiveEnd.isBefore(from)) {
            1L
        } else {
            ChronoUnit.DAYS.between(from, effectiveEnd) + 1L
        }
        val previousTo = from.minusDays(1)
        val previousFrom = previousTo.minusDays(duration - 1)
        return SpendingWindow(
            from = IsoDate(from),
            to = openTo?.let { IsoDate(it) },
            previousFrom = IsoDate(previousFrom),
            previousTo = IsoDate(previousTo),
            comparable = true,
        )
    }

    private fun resolveCustom(period: SpendingPeriod, today: LocalDate): SpendingWindow {
        val from = period.from?.value
        val to = period.to?.value
        if (from == null) {
            return SpendingWindow(
                from = null,
                to = to?.let { IsoDate(it) },
                previousFrom = null,
                previousTo = null,
                comparable = false,
            )
        }
        return durationComparison(from, to ?: today, openTo = to)
    }
}

/** Filtros do RF03 (FR-6073, §8): dimensões do exemplar e faixa sobre o custo total. */
public data class SpendingFilter(
    val manufacturerId: String? = null,
    val seriesId: String? = null,
    val scale: String? = null,
    val variantId: String? = null,
    val locationId: String? = null,
    val condition: String? = null,
    val minValueCents: Long? = null,
    val maxValueCents: Long? = null,
) {
    public val isActive: Boolean
        get() = manufacturerId != null || seriesId != null || scale != null ||
            variantId != null || locationId != null || condition != null ||
            minValueCents != null || maxValueCents != null

    public val rangeValid: Boolean
        get() = minValueCents == null || maxValueCents == null || minValueCents <= maxValueCents
}

/** Grupos de drill-down do RF03 (FR-6070). */
public enum class SpendingDrillDownKind { MONTH, MANUFACTURER, SERIES }

/** Aquisição de um exemplar (1:1) com valores separados para o drill-down (FR-6070). */
public data class SpendingAcquisitionItem(
    val exemplarId: String,
    val internalCode: String,
    val modelName: String,
    val manufacturerId: String,
    val manufacturerName: String,
    val seriesId: String? = null,
    val seriesName: String? = null,
    val status: String = "OWNED",
    val acquisitionDate: IsoDate? = null,
    val priceCents: Long? = null,
    val shippingCents: Long? = null,
    val discountCents: Long? = null,
    val totalCents: Long? = null,
) {
    public val isExit: Boolean get() = status != "OWNED"
}

public data class SpendingGroup(
    val key: String,
    val label: String,
    val totalCents: Long,
    val purchases: Int,
    val members: List<SpendingAcquisitionItem> = emptyList(),
    /** `true` quando o grupo uniu nomes equivalentes (caixa, espaços ou prefixo «HW»). */
    val normalized: Boolean = false,
) {
    /** Ticket médio em centavos, arredondado para o centavo (sem `Double` para dinheiro). */
    public val averageTicketCents: Long
        get() = if (purchases > 0) (totalCents + purchases / 2L) / purchases else 0L
}

public data class SpendingMonth(
    val yearMonth: String,
    val totalCents: Long,
    val purchases: Int,
    val members: List<SpendingAcquisitionItem> = emptyList(),
) {
    /** Ticket médio em centavos, arredondado para o centavo (sem `Double` para dinheiro). */
    public val averageTicketCents: Long
        get() = if (purchases > 0) (totalCents + purchases / 2L) / purchases else 0L
}

/**
 * Normalização de nomes para agrupar fabricantes e séries equivalentes.
 *
 * Fabricante: remove acentos, caixa, espaços e pontuação («Hot Wheels» = «hotwheels»).
 * Série: além disso, remove o prefixo «HW » («HW Race Day» = «Race Day»).
 */
public object SpendingNameNormalizer {

    private val HW_PREFIX = Regex("^\\s*hw\\s+", RegexOption.IGNORE_CASE)
    private val MARKS = Regex("\\p{M}+")
    private val NON_ALNUM = Regex("[^a-z0-9]")

    public fun stripSeriesPrefix(raw: String): String = raw.replace(HW_PREFIX, "").trim()

    public fun manufacturerKey(raw: String): String = normalizeText(raw)

    public fun seriesKey(raw: String): String = normalizeText(stripSeriesPrefix(raw))

    private fun normalizeText(raw: String): String {
        val decomposed = java.text.Normalizer.normalize(raw, java.text.Normalizer.Form.NFD)
        return decomposed.replace(MARKS, "").lowercase(Locale.ROOT).replace(NON_ALNUM, "")
    }
}

public data class SpendingComparison(
    val previousTotalCents: Long,
    val differenceCents: Long,
    /** Percentual em décimos de ponto; `null` quando o total anterior é zero (RC-09). */
    val percentTenths: Long?,
    val comparable: Boolean,
)

public data class SpendingReport(
    val period: SpendingPeriod = SpendingPeriod(),
    val from: IsoDate? = null,
    val to: IsoDate? = null,
    val totalCents: Long = 0L,
    val purchases: Int = 0,
    val withoutValue: List<SpendingAcquisitionItem> = emptyList(),
    val byMonth: List<SpendingMonth> = emptyList(),
    val byManufacturer: List<SpendingGroup> = emptyList(),
    val bySeries: List<SpendingGroup> = emptyList(),
    val comparison: SpendingComparison? = null,
    val consideredCount: Int = 0,
    val exitedCount: Int = 0,
) {
    public val isEmpty: Boolean get() = purchases == 0 && withoutValue.isEmpty()

    public fun membersFor(kind: SpendingDrillDownKind, key: String): List<SpendingAcquisitionItem> =
        when (kind) {
            SpendingDrillDownKind.MONTH -> byMonth.firstOrNull { it.yearMonth == key }?.members
            SpendingDrillDownKind.MANUFACTURER -> byManufacturer.firstOrNull { it.key == key }?.members
            SpendingDrillDownKind.SERIES -> bySeries.firstOrNull { it.key == key }?.members
        }.orEmpty()

    public fun labelFor(kind: SpendingDrillDownKind, key: String): String? = when (kind) {
        SpendingDrillDownKind.MONTH -> key
        SpendingDrillDownKind.MANUFACTURER -> byManufacturer.firstOrNull { it.key == key }?.label
        SpendingDrillDownKind.SERIES -> bySeries.firstOrNull { it.key == key }?.label
    }

    public companion object {
        public fun empty(period: SpendingPeriod = SpendingPeriod()): SpendingReport =
            SpendingReport(period = period)
    }
}

/**
 * Agregação do RF03 (FR-6062–FR-6068, RC-08/RC-09).
 *
 * A base é a aquisição 1:1 com o exemplar, de todos os status (PD-01); vendas e trocas não
 * entram porque não são aquisição. Sem preço não soma nem é contado como compra: fica em
 * «Sem valor informado». Grupos por mês, fabricante e série somam exatamente o total.
 */
public object SpendingReportCalculator {

    public fun build(
        exemplars: List<ReportExemplar>,
        period: SpendingPeriod = SpendingPeriod(),
        filter: SpendingFilter = SpendingFilter(),
        locations: List<ReportLocation> = emptyList(),
        today: IsoDate = IsoDate.today(),
        noSeriesLabel: String = "Sem série",
    ): SpendingReport {
        val window = SpendingPeriodCalculator.resolve(period, today)
        if (!period.isValid) {
            return SpendingReport(
                period = period,
                from = window.from,
                to = window.to,
            )
        }

        val dimensionFiltered = filterDimensions(exemplars, filter, locations)
        val allItems = dimensionFiltered.mapNotNull { it.toAcquisitionItem() }
        val inWindow = allItems.filter { inWindow(it.acquisitionDate, window) }

        val withoutValue = inWindow.filter { it.totalCents == null }
        val costed = inWindow.mapNotNull { item -> item.totalCents?.let { item } }
        val purchased = costed.filter { matchesRange(it.totalCents, filter) }
        val totalCents = purchased.sumOf { it.totalCents ?: 0L }

        val byMonth = buildMonths(purchased, window)
        val byManufacturer = buildGroups(
            items = purchased,
            rawNameOf = { it.manufacturerName },
            transform = { raw -> raw },
            fallbackKey = null,
            fallbackLabel = null,
        )
        val bySeries = buildGroups(
            items = purchased,
            rawNameOf = { it.seriesName?.takeIf { name -> name.isNotBlank() } },
            transform = SpendingNameNormalizer::stripSeriesPrefix,
            fallbackKey = CompositionFilter.NO_SERIES,
            fallbackLabel = noSeriesLabel,
        )

        val comparison = if (window.comparable && window.previousFrom != null && window.previousTo != null) {
            val previousTotal = allItems
                .filter { item ->
                    inRange(item.acquisitionDate, window.previousFrom, window.previousTo) &&
                        item.totalCents != null &&
                        matchesRange(item.totalCents, filter)
                }
                .sumOf { it.totalCents ?: 0L }
            val difference = totalCents - previousTotal
            SpendingComparison(
                previousTotalCents = previousTotal,
                differenceCents = difference,
                percentTenths = if (previousTotal > 0L) {
                    ReportMath.percentTenths(difference, previousTotal)
                } else {
                    null
                },
                comparable = true,
            )
        } else {
            null
        }

        return SpendingReport(
            period = period,
            from = window.from,
            to = window.to,
            totalCents = totalCents,
            purchases = purchased.size,
            withoutValue = withoutValue.sortedWith(
                compareBy<SpendingAcquisitionItem> { it.acquisitionDate?.value?.toString().orEmpty() }
                    .thenBy { it.internalCode.lowercase(Locale.ROOT) },
            ),
            byMonth = byMonth,
            byManufacturer = byManufacturer,
            bySeries = bySeries,
            comparison = comparison,
            consideredCount = inWindow.size,
            exitedCount = inWindow.count { it.isExit },
        )
    }

    private fun ReportExemplar.toAcquisitionItem(): SpendingAcquisitionItem? {
        val date = acquisitionDate?.let { IsoDate.parseIsoOrNull(it) } ?: return null
        val total = PriceRankingReportCalculator.acquisitionTotalCents(this)
        return SpendingAcquisitionItem(
            exemplarId = exemplarId,
            internalCode = internalCode,
            modelName = modelName,
            manufacturerId = manufacturerId,
            manufacturerName = manufacturerName,
            seriesId = seriesId,
            seriesName = seriesName,
            status = status,
            acquisitionDate = date,
            priceCents = acquisitionPriceCents,
            shippingCents = acquisitionShippingCents,
            discountCents = acquisitionDiscountCents,
            totalCents = total,
        )
    }

    private fun buildMonths(
        purchased: List<SpendingAcquisitionItem>,
        window: SpendingWindow,
    ): List<SpendingMonth> {
        if (purchased.isEmpty()) return emptyList()
        val byMonth = purchased.groupBy { YearMonth.from(it.acquisitionDate!!.value) }
        val closedFrom = window.from
        val closedTo = window.to
        return if (closedFrom != null && closedTo != null && !closedFrom.isAfter(closedTo)) {
            val start = YearMonth.from(closedFrom.value)
            val end = YearMonth.from(closedTo.value)
            buildList {
                var cursor = start
                while (!cursor.isAfter(end)) {
                    val key = String.format(Locale.ROOT, "%04d-%02d", cursor.year, cursor.monthValue)
                    val items = byMonth[cursor].orEmpty().sortedBy { it.internalCode.lowercase(Locale.ROOT) }
                    add(
                        SpendingMonth(
                            yearMonth = key,
                            totalCents = items.sumOf { it.totalCents ?: 0L },
                            purchases = items.size,
                            members = items,
                        ),
                    )
                    cursor = cursor.plusMonths(1)
                }
            }
        } else {
            byMonth.toSortedMap().map { (yearMonth, items) ->
                val key = String.format(Locale.ROOT, "%04d-%02d", yearMonth.year, yearMonth.monthValue)
                val sorted = items.sortedBy { it.internalCode.lowercase(Locale.ROOT) }
                SpendingMonth(
                    yearMonth = key,
                    totalCents = sorted.sumOf { it.totalCents ?: 0L },
                    purchases = sorted.size,
                    members = sorted,
                )
            }
        }
    }

    private fun buildGroups(
        items: List<SpendingAcquisitionItem>,
        rawNameOf: (SpendingAcquisitionItem) -> String?,
        transform: (String) -> String,
        fallbackKey: String?,
        fallbackLabel: String?,
    ): List<SpendingGroup> {
        if (items.isEmpty()) return emptyList()
        val buckets = items.groupBy { item ->
            val raw = rawNameOf(item)?.takeIf { it.isNotBlank() }
            when {
                raw == null -> fallbackKey ?: SpendingNameNormalizer.manufacturerKey(item.manufacturerId)
                fallbackKey != null -> SpendingNameNormalizer.seriesKey(raw)
                else -> SpendingNameNormalizer.manufacturerKey(raw)
            }
        }
        return buckets.map { (key, members) ->
            val labels = members.mapNotNull { item ->
                rawNameOf(item)?.takeIf { it.isNotBlank() }?.let(transform)
            }
            val label = if (labels.isEmpty()) {
                fallbackLabel.orEmpty()
            } else {
                canonicalLabel(labels)
            }
            val normalized = labels
                .map { it.trim().lowercase(Locale.ROOT) }
                .distinct()
                .size > 1
            val sorted = members.sortedWith(
                compareBy<SpendingAcquisitionItem> { it.acquisitionDate?.value?.toString().orEmpty() }
                    .thenBy { it.internalCode.lowercase(Locale.ROOT) },
            )
            SpendingGroup(
                key = key,
                label = label,
                totalCents = sorted.sumOf { it.totalCents ?: 0L },
                purchases = sorted.size,
                members = sorted,
                normalized = normalized,
            )
        }.sortedWith(
            compareByDescending<SpendingGroup> { it.totalCents }
                .thenBy { it.label.lowercase(Locale.ROOT) },
        )
    }

    /** Rótulo canônico: o mais frequente; empate prefere maiúsculas e espaços. */
    private fun canonicalLabel(labels: List<String>): String {
        val counts = labels.groupingBy { it.trim() }.eachCount()
        return counts.entries
            .sortedWith(
                compareByDescending<Map.Entry<String, Int>> { it.value }
                    .thenByDescending { entry -> entry.key.count { it.isUpperCase() } }
                    .thenByDescending { entry -> if (' ' in entry.key) 1 else 0 }
                    .thenBy { it.key.lowercase(Locale.ROOT) },
            )
            .first()
            .key
    }

    private fun filterDimensions(
        exemplars: List<ReportExemplar>,
        filter: SpendingFilter,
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

    private fun inWindow(date: IsoDate?, window: SpendingWindow): Boolean =
        inRange(date, window.from, window.to)

    private fun inRange(date: IsoDate?, from: IsoDate?, to: IsoDate?): Boolean {
        if (date == null) return false
        if (from != null && date < from) return false
        if (to != null && date > to) return false
        return true
    }

    private fun matchesRange(totalCents: Long?, filter: SpendingFilter): Boolean {
        if (filter.minValueCents == null && filter.maxValueCents == null) return true
        val value = totalCents ?: return false
        if (filter.minValueCents != null && value < filter.minValueCents) return false
        if (filter.maxValueCents != null && value > filter.maxValueCents) return false
        return true
    }
}
