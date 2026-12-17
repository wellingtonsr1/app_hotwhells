package br.com.diecastcollector.feature.reports

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import br.com.diecastcollector.R
import br.com.diecastcollector.domain.model.CompositionGroup
import br.com.diecastcollector.domain.model.CompositionOption
import br.com.diecastcollector.domain.model.Condition
import br.com.diecastcollector.domain.model.ReportExemplar
import br.com.diecastcollector.domain.model.ReportGrouping
import br.com.diecastcollector.domain.model.ReportMath
import br.com.diecastcollector.feature.catalog.labelRes
import br.com.diecastcollector.ui.components.FlowChipGroup

/** Marcas de teste do RF01 (T013). */
internal object CompositionReportTags {
    const val DRILLDOWN_BACK = "report-composition-drilldown-back"

    fun grouping(grouping: ReportGrouping): String =
        "report-composition-grouping-${grouping.name}"

    fun group(key: String): String = "report-composition-group-$key"

    fun exemplar(id: String): String = "report-composition-exemplar-$id"

    fun filterOption(dimension: String, value: String): String =
        "report-composition-filter-$dimension-$value"
}

@Composable
public fun CompositionScreen(
    onBack: () -> Unit,
    onOpenExemplar: (String) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: CompositionViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsState()
    CompositionContent(
        state = state,
        onBack = onBack,
        onSelectGrouping = viewModel::selectGrouping,
        onFilterChange = viewModel::applyFilter,
        onClearFilters = viewModel::clearFilters,
        onOpenGroup = viewModel::openGroup,
        onCloseGroup = viewModel::closeGroup,
        onOpenExemplar = onOpenExemplar,
        onRetry = viewModel::retry,
        modifier = modifier,
    )
}

@Composable
internal fun CompositionContent(
    state: CompositionUiState,
    onBack: () -> Unit,
    onSelectGrouping: (ReportGrouping) -> Unit,
    onFilterChange: (br.com.diecastcollector.domain.model.CompositionFilter) -> Unit,
    onClearFilters: () -> Unit,
    onOpenGroup: (String) -> Unit,
    onCloseGroup: () -> Unit,
    onOpenExemplar: (String) -> Unit,
    modifier: Modifier = Modifier,
    onRetry: () -> Unit = {},
) {
    val exportSpec = compositionExportSpec(state, filterSummary(state))
    val export = rememberReportExportController { exportSpec }
    ReportScreenScaffold(
        title = stringResource(R.string.report_composition_title),
        onBack = onBack,
        modifier = modifier,
    ) {
        when {
            state.loading -> ReportStateMessage(state = ReportScreenState.Loading)
            state.error != null -> ReportStateMessage(
                state = ReportScreenState.Error(state.error),
                onRetry = onRetry,
            )
            state.baseIsEmpty -> ReportStateMessage(state = ReportScreenState.Empty)
            else -> {
                ReportOriginNote(
                    text = stringResource(
                        R.string.report_composition_origin,
                        state.report.totalExemplars,
                        state.report.exitedCount,
                    ) + " · " + stringResource(
                        R.string.report_origin_filters,
                        filterSummary(state),
                    ),
                )

                GroupingSection(state = state, onSelectGrouping = onSelectGrouping)
                FilterSection(
                    state = state,
                    onFilterChange = onFilterChange,
                    onClearFilters = onClearFilters,
                )

                if (state.filteredEmpty) {
                    ReportStateMessage(
                        state = ReportScreenState.EmptyByFilter,
                        onClearFilters = onClearFilters,
                    )
                } else if (state.selectedGroup != null) {
                    DrillDownSection(
                        state = state,
                        onCloseGroup = onCloseGroup,
                        onOpenExemplar = onOpenExemplar,
                    )
                } else {
                    Indicators(state = state)
                    ChartSection(state = state)
                    GroupList(
                        state = state,
                        onOpenGroup = onOpenGroup,
                    )
                }
                ReportExportPanel(
                    controller = export,
                    enabled = !state.filteredEmpty && !state.loading && state.error == null,
                )
            }
        }
    }
}

@Composable
private fun compositionExportSpec(
    state: CompositionUiState,
    filters: String,
): ReportExportSpec = ReportExportSpec(
    title = stringResource(R.string.report_composition_title),
    slug = "colecao-composicao",
    summaryLines = listOf(
        stringResource(
            R.string.report_composition_origin,
            state.report.totalExemplars,
            state.report.exitedCount,
        ),
        stringResource(R.string.report_export_meta_filters, filters),
        stringResource(R.string.report_composition_grouping_title) + ": " +
            stringResource(state.grouping.labelRes()),
        stringResource(R.string.report_composition_total_models, state.report.totalModels),
        stringResource(R.string.report_composition_total_exemplars, state.report.totalExemplars),
        stringResource(R.string.report_composition_total_groups, state.report.groupCount),
    ),
    tables = listOf(
        ExportTable(
            name = stringResource(R.string.report_export_table_composition),
            headers = listOf(
                stringResource(R.string.report_export_col_group),
                stringResource(R.string.report_export_col_models),
                stringResource(R.string.report_export_col_exemplars),
                stringResource(R.string.report_export_col_share),
            ),
            rows = state.report.groups.map { group ->
                listOf(
                    group.label,
                    group.distinctModels.toString(),
                    group.exemplars.toString(),
                    group.percentTenths?.let { ReportMath.formatPercent(it) }
                        ?: stringResource(R.string.report_no_data),
                )
            },
        ),
    ),
)

@Composable
private fun GroupingSection(
    state: CompositionUiState,
    onSelectGrouping: (ReportGrouping) -> Unit,
) {
    ReportSectionTitle(stringResource(R.string.report_composition_grouping_title))
    FlowChipGroup {
        ReportGrouping.entries.forEach { grouping ->
            FilterChip(
                selected = state.grouping == grouping,
                onClick = { onSelectGrouping(grouping) },
                label = { Text(stringResource(grouping.labelRes())) },
                modifier = Modifier.testTag(CompositionReportTags.grouping(grouping)),
            )
        }
    }
}

@Composable
private fun FilterSection(
    state: CompositionUiState,
    onFilterChange: (br.com.diecastcollector.domain.model.CompositionFilter) -> Unit,
    onClearFilters: () -> Unit,
) {
    ReportFilterBar(
        active = state.filter.isActive,
        onClear = onClearFilters,
    ) {
        Text(
            text = stringResource(R.string.report_filter_title),
            style = MaterialTheme.typography.titleSmall,
        )
        FilterChipGroup(
            title = stringResource(R.string.report_filter_manufacturer),
            options = state.options.manufacturers,
            selectedValue = state.filter.manufacturerId,
            dimension = "manufacturer",
            onSelect = { value ->
                onFilterChange(
                    state.filter.copy(
                        manufacturerId = if (state.filter.manufacturerId == value) null else value,
                    ),
                )
            },
        )
        FilterChipGroup(
            title = stringResource(R.string.report_filter_series),
            options = state.options.series,
            selectedValue = state.filter.seriesId,
            dimension = "series",
            onSelect = { value ->
                onFilterChange(
                    state.filter.copy(
                        seriesId = if (state.filter.seriesId == value) null else value,
                    ),
                )
            },
        )
        FilterChipGroup(
            title = stringResource(R.string.report_filter_scale),
            options = state.options.scales,
            selectedValue = state.filter.scale,
            dimension = "scale",
            onSelect = { value ->
                onFilterChange(
                    state.filter.copy(scale = if (state.filter.scale == value) null else value),
                )
            },
        )
        FilterChipGroup(
            title = stringResource(R.string.report_filter_variant),
            options = state.options.variants,
            selectedValue = state.filter.variantId,
            dimension = "variant",
            onSelect = { value ->
                onFilterChange(
                    state.filter.copy(
                        variantId = if (state.filter.variantId == value) null else value,
                    ),
                )
            },
        )
        FilterChipGroup(
            title = stringResource(R.string.report_filter_location),
            options = state.options.locations,
            selectedValue = state.filter.locationId,
            dimension = "location",
            onSelect = { value ->
                onFilterChange(
                    state.filter.copy(
                        locationId = if (state.filter.locationId == value) null else value,
                    ),
                )
            },
        )
        ConditionFilterGroup(
            conditions = state.options.conditions,
            selected = state.filter.condition,
            onSelect = { value ->
                onFilterChange(
                    state.filter.copy(
                        condition = if (state.filter.condition == value) null else value,
                    ),
                )
            },
        )
    }
}

@Composable
private fun FilterChipGroup(
    title: String,
    options: List<CompositionOption>,
    selectedValue: String?,
    dimension: String,
    onSelect: (String) -> Unit,
) {
    if (options.isEmpty()) return
    Text(
        text = title,
        style = MaterialTheme.typography.labelLarge,
    )
    FlowChipGroup {
        options.forEach { option ->
            FilterChip(
                selected = selectedValue == option.value,
                onClick = { onSelect(option.value) },
                label = { Text(option.label) },
                modifier = Modifier.testTag(
                    CompositionReportTags.filterOption(dimension, option.value),
                ),
            )
        }
    }
}

@Composable
private fun ConditionFilterGroup(
    conditions: List<String>,
    selected: String?,
    onSelect: (String) -> Unit,
) {
    if (conditions.isEmpty()) return
    Text(
        text = stringResource(R.string.report_filter_condition),
        style = MaterialTheme.typography.labelLarge,
    )
    FlowChipGroup {
        conditions.forEach { value ->
            val label = Condition.entries.firstOrNull { it.name == value }
                ?.let { stringResource(it.labelRes()) }
                ?: value
            FilterChip(
                selected = selected == value,
                onClick = { onSelect(value) },
                label = { Text(label) },
                modifier = Modifier.testTag(
                    CompositionReportTags.filterOption("condition", value),
                ),
            )
        }
    }
}

@Composable
private fun Indicators(state: CompositionUiState) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            ReportSectionTitle(stringResource(R.string.report_composition_indicators_title))
            Text(stringResource(R.string.report_composition_total_models, state.report.totalModels))
            Text(stringResource(R.string.report_composition_total_exemplars, state.report.totalExemplars))
            Text(stringResource(R.string.report_composition_total_groups, state.report.groupCount))
        }
    }
}

@Composable
private fun ChartSection(state: CompositionUiState) {
    if (state.report.groups.isEmpty()) return
    ReportSectionTitle(stringResource(R.string.report_composition_chart_title))
    Text(
        text = stringResource(R.string.report_composition_chart_unit),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    val bars = state.report.groups.map { group ->
        val percent = group.percentTenths?.let { ReportMath.formatPercent(it) }
            ?: stringResource(R.string.report_no_data)
        ReportBar(
            label = group.label,
            value = group.exemplars.toLong(),
            valueText = stringResource(
                R.string.report_composition_bar_value,
                group.exemplars,
                group.distinctModels,
                percent,
            ),
        )
    }
    HorizontalBarChart(bars = bars)
}

@Composable
private fun GroupList(
    state: CompositionUiState,
    onOpenGroup: (String) -> Unit,
) {
    if (state.report.groups.isEmpty()) return
    ReportSectionTitle(stringResource(R.string.report_composition_list_title))
    state.report.groups.forEach { group ->
        GroupRow(group = group, onClick = { onOpenGroup(group.key) })
    }
}

@Composable
private fun GroupRow(
    group: CompositionGroup,
    onClick: () -> Unit,
) {
    val percent = group.percentTenths?.let { ReportMath.formatPercent(it) }
        ?: stringResource(R.string.report_no_data)
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clickable(onClick = onClick)
            .testTag(CompositionReportTags.group(group.key)),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = group.label,
                style = MaterialTheme.typography.titleMedium,
            )
            Text(
                text = stringResource(
                    R.string.report_composition_group_metrics,
                    group.distinctModels,
                    group.exemplars,
                    percent,
                ),
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
}

@Composable
private fun DrillDownSection(
    state: CompositionUiState,
    onCloseGroup: () -> Unit,
    onOpenExemplar: (String) -> Unit,
) {
    val group = state.selectedGroup ?: return
    ReportSectionTitle(stringResource(R.string.report_composition_drilldown_title))
    Text(
        text = group.label,
        style = MaterialTheme.typography.titleMedium,
    )
    TextButton(
        onClick = onCloseGroup,
        modifier = Modifier
            .heightIn(min = 48.dp)
            .testTag(CompositionReportTags.DRILLDOWN_BACK),
    ) {
        Text(stringResource(R.string.report_composition_drilldown_back))
    }
    state.selectedMembers.forEach { exemplar ->
        ExemplarRow(exemplar = exemplar, onClick = { onOpenExemplar(exemplar.exemplarId) })
    }
}

@Composable
private fun ExemplarRow(
    exemplar: ReportExemplar,
    onClick: () -> Unit,
) {
    val variant = exemplar.variantLabel.ifBlank {
        stringResource(R.string.report_exemplar_variant_none)
    }
    val condition = Condition.entries.firstOrNull { it.name == exemplar.condition }
        ?.let { stringResource(it.labelRes()) }
        ?: exemplar.condition
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clickable(onClick = onClick)
            .testTag(CompositionReportTags.exemplar(exemplar.exemplarId)),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = "${exemplar.internalCode} · ${exemplar.modelName}",
                style = MaterialTheme.typography.titleSmall,
            )
            Text(stringResource(R.string.report_exemplar_variant, variant))
            Text(stringResource(R.string.report_exemplar_condition, condition))
            Text(
                stringResource(
                    R.string.report_exemplar_location,
                    exemplar.locationName ?: stringResource(R.string.report_exemplar_no_location),
                ),
            )
            if (exemplar.isExit) {
                Text(
                    text = stringResource(R.string.report_exemplar_exit),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.error,
                )
            }
        }
    }
}

@Composable
private fun filterSummary(state: CompositionUiState): String {
    val parts = mutableListOf<String>()
    state.filter.manufacturerId?.let { id ->
        val label = state.options.manufacturers.firstOrNull { it.value == id }?.label ?: id
        parts += "${stringResource(R.string.report_filter_manufacturer)}: $label"
    }
    state.filter.seriesId?.let { id ->
        val label = if (id == br.com.diecastcollector.domain.model.CompositionFilter.NO_SERIES) {
            stringResource(R.string.report_no_series)
        } else {
            state.options.series.firstOrNull { it.value == id }?.label ?: id
        }
        parts += "${stringResource(R.string.report_filter_series)}: $label"
    }
    state.filter.scale?.let { scale ->
        parts += "${stringResource(R.string.report_filter_scale)}: $scale"
    }
    state.filter.variantId?.let { id ->
        val label = state.options.variants.firstOrNull { it.value == id }?.label ?: id
        parts += "${stringResource(R.string.report_filter_variant)}: $label"
    }
    state.filter.locationId?.let { id ->
        val label = state.options.locations.firstOrNull { it.value == id }?.label ?: id
        parts += "${stringResource(R.string.report_filter_location)}: $label"
    }
    state.filter.condition?.let { value ->
        val label = Condition.entries.firstOrNull { it.name == value }
            ?.let { stringResource(it.labelRes()) }
            ?: value
        parts += "${stringResource(R.string.report_filter_condition)}: $label"
    }
    return if (parts.isEmpty()) {
        stringResource(R.string.report_origin_no_filters)
    } else {
        parts.joinToString(" · ")
    }
}

@Composable
private fun ReportGrouping.labelRes(): Int = when (this) {
    ReportGrouping.MANUFACTURER -> R.string.report_grouping_manufacturer
    ReportGrouping.SERIES -> R.string.report_grouping_series
    ReportGrouping.SCALE -> R.string.report_grouping_scale
    ReportGrouping.MANUFACTURER_SERIES -> R.string.report_grouping_manufacturer_series
    ReportGrouping.MANUFACTURER_SCALE -> R.string.report_grouping_manufacturer_scale
    ReportGrouping.SERIES_SCALE -> R.string.report_grouping_series_scale
}
