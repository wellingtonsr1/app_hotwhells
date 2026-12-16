package br.com.diecastcollector.domain.model

import java.util.Locale

/**
 * Filtros do RF01 (FR-6026, §8): seleção única por dimensão, combinação por E.
 *
 * `seriesId` aceita o id da série ou [NO_SERIES] para «Sem série». `locationId` inclui as
 * sublocalizações da árvore quando as localizações são informadas.
 */
public data class CompositionFilter(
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

    public companion object {
        /** Valor do filtro e chave de grupo para variante sem série (FR-6023). */
        public const val NO_SERIES: String = "__no_series__"
    }
}

/** Resultado do RF01: totais, grupos ordenados e exemplares de cada grupo. */
public data class CompositionReport(
    val grouping: ReportGrouping,
    val totalModels: Int,
    val totalExemplars: Int,
    val groups: List<CompositionGroup>,
    val membersByKey: Map<String, List<ReportExemplar>> = emptyMap(),
    val consideredExemplars: List<ReportExemplar> = emptyList(),
) {
    public val groupCount: Int get() = groups.size

    public val exitedCount: Int get() = consideredExemplars.count { it.isExit }

    public val isEmpty: Boolean get() = totalExemplars == 0

    public companion object {
        public fun empty(grouping: ReportGrouping): CompositionReport =
            CompositionReport(grouping, 0, 0, emptyList())
    }
}

/** Opção de filtro com valor estável e rótulo de apresentação. */
public data class CompositionOption(
    val value: String,
    val label: String,
)

/** Opções disponíveis nos filtros do RF01, derivadas da população. */
public data class CompositionOptions(
    val manufacturers: List<CompositionOption> = emptyList(),
    val series: List<CompositionOption> = emptyList(),
    val scales: List<CompositionOption> = emptyList(),
    val variants: List<CompositionOption> = emptyList(),
    val locations: List<CompositionOption> = emptyList(),
    val conditions: List<String> = emptyList(),
)

/**
 * Agregação do RF01 sobre todos os status (PD-01).
 *
 * Modelo distinto é contado por `car_model.id` (RC-02, FR-6022); exemplar por exemplar.
 * Participação = exemplares do grupo ÷ total considerado, 1 casa, meio para cima; total
 * zero não produz grupo nem 0% (RC-03).
 */
public object CompositionReportCalculator {

    public fun build(
        exemplars: List<ReportExemplar>,
        grouping: ReportGrouping,
        filter: CompositionFilter = CompositionFilter(),
        locations: List<ReportLocation> = emptyList(),
        noSeriesLabel: String = "Sem série",
    ): CompositionReport {
        val considered = filter(exemplars, filter, locations)
        val total = considered.size
        val totalModels = considered.map { it.modelId }.distinct().size
        if (total == 0) {
            return CompositionReport(grouping, 0, 0, emptyList(), emptyMap(), emptyList())
        }

        class Bucket(val key: String, val label: String) {
            val modelIds: MutableSet<String> = linkedSetOf()
            val members: MutableList<ReportExemplar> = mutableListOf()
        }

        val buckets = linkedMapOf<String, Bucket>()
        considered.forEach { exemplar ->
            val key = groupKey(exemplar, grouping)
            val label = groupLabel(exemplar, grouping, noSeriesLabel)
            val bucket = buckets.getOrPut(key) { Bucket(key, label) }
            bucket.modelIds += exemplar.modelId
            bucket.members += exemplar
        }

        val sorted = buckets.values
            .map { bucket ->
                Triple(
                    bucket,
                    CompositionGroup(
                        key = bucket.key,
                        label = bucket.label,
                        distinctModels = bucket.modelIds.size,
                        exemplars = bucket.members.size,
                        percentTenths = ReportMath.percentTenths(bucket.members.size.toLong(), total.toLong()),
                    ),
                    bucket.members.sortedWith(
                        compareBy<ReportExemplar> { it.modelName.lowercase(Locale.ROOT) }
                            .thenBy { it.variantId }
                            .thenBy { it.internalCode.lowercase(Locale.ROOT) },
                    ),
                )
            }
            .sortedWith(
                compareByDescending<Triple<Bucket, CompositionGroup, List<ReportExemplar>>> { it.second.exemplars }
                    .thenByDescending { it.second.distinctModels }
                    .thenBy { it.second.label.lowercase(Locale.ROOT) },
            )

        return CompositionReport(
            grouping = grouping,
            totalModels = totalModels,
            totalExemplars = total,
            groups = sorted.map { it.second },
            membersByKey = sorted.associate { it.second.key to it.third },
            consideredExemplars = considered,
        )
    }

    /** Aplica filtros por interseção antes das agregações (FR-6161, FR-6164). */
    public fun filter(
        exemplars: List<ReportExemplar>,
        filter: CompositionFilter,
        locations: List<ReportLocation> = emptyList(),
    ): List<ReportExemplar> {
        val locationScope = filter.locationId?.let { locationScope(locations, it) }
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

    /** Localização escolhida mais todas as descendentes (FR-6160). */
    public fun locationScope(
        locations: List<ReportLocation>,
        locationId: String,
    ): Set<String> {
        if (locations.isEmpty()) return setOf(locationId)
        val scope = linkedSetOf(locationId)
        var changed = true
        while (changed) {
            changed = false
            locations.forEach { location ->
                val parent = location.parentId
                if (parent != null && parent in scope && scope.add(location.id)) {
                    changed = true
                }
            }
        }
        return scope
    }

    private fun seriesValue(exemplar: ReportExemplar): String =
        exemplar.seriesId?.takeIf { it.isNotBlank() } ?: CompositionFilter.NO_SERIES

    private fun seriesLabel(exemplar: ReportExemplar, noSeriesLabel: String): String =
        if (exemplar.seriesId.isNullOrBlank()) {
            noSeriesLabel
        } else {
            exemplar.seriesName?.takeIf { it.isNotBlank() } ?: noSeriesLabel
        }

    private fun groupKey(exemplar: ReportExemplar, grouping: ReportGrouping): String = when (grouping) {
        ReportGrouping.MANUFACTURER -> "manufacturer:${exemplar.manufacturerId}"
        ReportGrouping.SERIES -> "series:${seriesValue(exemplar)}"
        ReportGrouping.SCALE -> "scale:${exemplar.scale}"
        ReportGrouping.MANUFACTURER_SERIES ->
            "manufacturer:${exemplar.manufacturerId}|series:${seriesValue(exemplar)}"
        ReportGrouping.MANUFACTURER_SCALE ->
            "manufacturer:${exemplar.manufacturerId}|scale:${exemplar.scale}"
        ReportGrouping.SERIES_SCALE ->
            "series:${seriesValue(exemplar)}|scale:${exemplar.scale}"
    }

    private fun groupLabel(
        exemplar: ReportExemplar,
        grouping: ReportGrouping,
        noSeriesLabel: String,
    ): String {
        val series = seriesLabel(exemplar, noSeriesLabel)
        return when (grouping) {
            ReportGrouping.MANUFACTURER -> exemplar.manufacturerName
            ReportGrouping.SERIES -> series
            ReportGrouping.SCALE -> exemplar.scale
            ReportGrouping.MANUFACTURER_SERIES -> "${exemplar.manufacturerName} · $series"
            ReportGrouping.MANUFACTURER_SCALE -> "${exemplar.manufacturerName} · ${exemplar.scale}"
            ReportGrouping.SERIES_SCALE -> "$series · ${exemplar.scale}"
        }
    }
}

/** Monta as opções dos filtros a partir da população e das localizações ativas. */
public object CompositionOptionsBuilder {

    public fun from(
        exemplars: List<ReportExemplar>,
        locations: List<ReportLocation>,
        noSeriesLabel: String = "Sem série",
    ): CompositionOptions {
        val manufacturers = exemplars
            .distinctBy { it.manufacturerId }
            .map { CompositionOption(it.manufacturerId, it.manufacturerName) }
            .sortedBy { it.label.lowercase(Locale.ROOT) }

        val series = buildList {
            exemplars
                .filter { !it.seriesId.isNullOrBlank() }
                .distinctBy { it.seriesId }
                .forEach { exemplar ->
                    add(
                        CompositionOption(
                            value = exemplar.seriesId.orEmpty(),
                            label = exemplar.seriesName?.takeIf { it.isNotBlank() }
                                ?: exemplar.seriesId.orEmpty(),
                        ),
                    )
                }
            if (exemplars.any { it.seriesId.isNullOrBlank() }) {
                add(CompositionOption(CompositionFilter.NO_SERIES, noSeriesLabel))
            }
        }.sortedBy { it.label.lowercase(Locale.ROOT) }

        val scales = exemplars
            .map { it.scale }
            .distinct()
            .sortedBy { it.lowercase(Locale.ROOT) }
            .map { CompositionOption(it, it) }

        val variants = exemplars
            .distinctBy { it.variantId }
            .map { exemplar ->
                val variant = exemplar.variantLabel
                val label = if (variant.isBlank()) {
                    exemplar.modelName
                } else {
                    "${exemplar.modelName} · $variant"
                }
                CompositionOption(exemplar.variantId, label)
            }
            .sortedBy { it.label.lowercase(Locale.ROOT) }

        val locationOptions = locations
            .map { CompositionOption(it.id, it.name) }
            .sortedBy { it.label.lowercase(Locale.ROOT) }

        val presentConditions = exemplars.map { it.condition }.toSet()
        val known = Condition.entries.map { it.name }.filter { it in presentConditions }
        val unknown = presentConditions.filterNot { it in known }.sorted()
        val conditions = known + unknown

        return CompositionOptions(
            manufacturers = manufacturers,
            series = series,
            scales = scales,
            variants = variants,
            locations = locationOptions,
            conditions = conditions,
        )
    }
}
