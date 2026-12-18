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

        class Bucket(val key: String) {
            val modelIds: MutableSet<String> = linkedSetOf()
            val members: MutableList<ReportExemplar> = mutableListOf()
            val displayByDimension: MutableMap<String, MutableList<String>> = linkedMapOf()
        }

        val buckets = linkedMapOf<String, Bucket>()
        considered.forEach { exemplar ->
            val parts = groupParts(exemplar, grouping, noSeriesLabel)
            val key = parts.joinToString("|") { part -> "${part.dimension}:${part.key}" }
            val bucket = buckets.getOrPut(key) { Bucket(key) }
            bucket.modelIds += exemplar.modelId
            bucket.members += exemplar
            parts.forEach { part ->
                bucket.displayByDimension.getOrPut(part.dimension) { mutableListOf() } += part.display
            }
        }

        val sorted = buckets.values
            .map { bucket ->
                val label = bucket.displayByDimension.values.joinToString(" · ") { names ->
                    canonicalLabel(names)
                }
                val normalized = bucket.displayByDimension.values.any { names ->
                    names.map { it.trim().lowercase(Locale.ROOT) }.distinct().size > 1
                }
                Triple(
                    bucket,
                    CompositionGroup(
                        key = bucket.key,
                        label = label,
                        distinctModels = bucket.modelIds.size,
                        exemplars = bucket.members.size,
                        percentTenths = ReportMath.percentTenths(bucket.members.size.toLong(), total.toLong()),
                        normalized = normalized,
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

    /** Parte de exibição de um grupo: chave normalizada e texto exibido (nunca gravado). */
    private data class GroupPart(
        val dimension: String,
        val key: String,
        val display: String,
    )

    private fun manufacturerPart(exemplar: ReportExemplar): GroupPart {
        val raw = exemplar.manufacturerName.takeIf { it.isNotBlank() } ?: exemplar.manufacturerId
        return GroupPart("manufacturer", SpendingNameNormalizer.manufacturerKey(raw), raw)
    }

    private fun seriesPart(exemplar: ReportExemplar, noSeriesLabel: String): GroupPart {
        if (exemplar.seriesId.isNullOrBlank()) {
            return GroupPart("series", CompositionFilter.NO_SERIES, noSeriesLabel)
        }
        val raw = exemplar.seriesName?.takeIf { it.isNotBlank() } ?: exemplar.seriesId
        val display = SpendingNameNormalizer.stripSeriesPrefix(raw).ifBlank { raw }
        return GroupPart("series", SpendingNameNormalizer.seriesKey(raw), display)
    }

    private fun scalePart(exemplar: ReportExemplar): GroupPart =
        GroupPart("scale", exemplar.scale, exemplar.scale)

    private fun groupParts(
        exemplar: ReportExemplar,
        grouping: ReportGrouping,
        noSeriesLabel: String,
    ): List<GroupPart> {
        val manufacturer = manufacturerPart(exemplar)
        val series = seriesPart(exemplar, noSeriesLabel)
        val scale = scalePart(exemplar)
        return when (grouping) {
            ReportGrouping.MANUFACTURER -> listOf(manufacturer)
            ReportGrouping.SERIES -> listOf(series)
            ReportGrouping.SCALE -> listOf(scale)
            ReportGrouping.MANUFACTURER_SERIES -> listOf(manufacturer, series)
            ReportGrouping.MANUFACTURER_SCALE -> listOf(manufacturer, scale)
            ReportGrouping.SERIES_SCALE -> listOf(series, scale)
        }
    }

    /** Rótulo canônico: o mais frequente; empate prefere maiúsculas e espaços (igual à 026). */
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
