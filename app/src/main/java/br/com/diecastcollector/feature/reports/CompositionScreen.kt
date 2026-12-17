package br.com.diecastcollector.feature.reports

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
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
import br.com.diecastcollector.ui.components.FilterChip
import br.com.diecastcollector.ui.components.FlowChipGroup
import br.com.diecastcollector.ui.components.HelpTopBarAction
import br.com.diecastcollector.ui.components.MetricCard
import br.com.diecastcollector.ui.components.SubscreenTopBar

/** Marcas de teste do RF01 (T013). */
internal object CompositionReportTags {
    const val LIST = "report-composition-list"
    const val DRILLDOWN_BACK = "report-composition-drilldown-back"

    fun grouping(grouping: ReportGrouping): String =
        "report-composition-grouping-${grouping.name}"

    fun group(key: String): String = "report-composition-group-$key"

    fun exemplar(id: String): String = "report-composition-exemplar-$id"

    fun filterOption(dimension: String, value: String): String =
        "report-composition-filter-$dimension-$value"

    fun filterHeader(dimension: String): String =
        "report-composition-filter-header-$dimension"

    fun filterShowMore(dimension: String): String =
        "report-composition-filter-more-$dimension"

    fun metric(key: String): String = "report-composition-metric-$key"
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
    var expandedFilters by rememberSaveable { mutableStateOf(listOf<String>()) }
    Column(
        modifier = modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
        SubscreenTopBar(
            title = stringResource(R.string.report_composition_title),
            onBack = onBack,
            backContentDescription = stringResource(R.string.report_back),
            titleMaxLines = 2,
        ) {
            HelpTopBarAction()
        }
        when {
            state.loading -> Column(modifier = Modifier.padding(16.dp)) {
                ReportStateMessage(state = ReportScreenState.Loading)
            }
            state.error != null -> Column(modifier = Modifier.padding(16.dp)) {
                ReportStateMessage(
                    state = ReportScreenState.Error(state.error),
                    onRetry = onRetry,
                )
            }
            state.baseIsEmpty -> Column(modifier = Modifier.padding(16.dp)) {
                ReportStateMessage(state = ReportScreenState.Empty)
            }
            else -> LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .testTag(CompositionReportTags.LIST),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item(key = "filters") {
                    FilterSection(
                        state = state,
                        expandedSections = expandedFilters,
                        onToggleSection = { key ->
                            expandedFilters = if (key in expandedFilters) {
                                expandedFilters - key
                            } else {
                                expandedFilters + key
                            }
                        },
                        onFilterChange = onFilterChange,
                        onClearFilters = {
                            onClearFilters()
                            expandedFilters = emptyList()
                        },
                    )
                }
                item(key = "indicators") {
                    Indicators(state = state)
                }
                item(key = "grouping") {
                    GroupingSection(state = state, onSelectGrouping = onSelectGrouping)
                }
                if (state.filteredEmpty) {
                    item(key = "empty") {
                        ReportStateMessage(
                            state = ReportScreenState.EmptyByFilter,
                            onClearFilters = onClearFilters,
                        )
                    }
                } else if (state.selectedGroup != null) {
                    item(key = "drilldown") {
                        DrillDownSection(
                            state = state,
                            onCloseGroup = onCloseGroup,
                        )
                    }
                    items(
                        state.selectedMembers,
                        key = { exemplar -> "drill:${exemplar.exemplarId}" },
                    ) { exemplar ->
                        ExemplarRow(
                            exemplar = exemplar,
                            onClick = { onOpenExemplar(exemplar.exemplarId) },
                        )
                    }
                } else if (state.report.groups.isNotEmpty()) {
                    item(key = "chart") {
                        ChartSection(state = state)
                    }
                    item(key = "list-title") {
                        ReportSectionTitle(stringResource(R.string.report_composition_list_title))
                    }
                    items(state.report.groups, key = { group -> "group:${group.key}" }) { group ->
                        GroupRow(group = group, onClick = { onOpenGroup(group.key) })
                    }
                }
                item(key = "origin") {
                    ReportOriginNote(
                        text = compositionOriginBase(state) + " · " + stringResource(
                            R.string.report_origin_filters,
                            filterSummary(state),
                        ),
                    )
                }
                item(key = "export") {
                    ReportExportPanel(
                        controller = export,
                        enabled = !state.filteredEmpty && !state.loading && state.error == null,
                    )
                }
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
        compositionOriginBase(state),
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
    val columns = if (LocalConfiguration.current.fontScale >= 1.5f) 1 else 2
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        ReportGrouping.entries.chunked(columns).forEach { row ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                row.forEach { grouping ->
                    FilterChip(
                        selected = state.grouping == grouping,
                        onClick = { onSelectGrouping(grouping) },
                        label = { Text(stringResource(grouping.labelRes())) },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag(CompositionReportTags.grouping(grouping)),
                    )
                }
                repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
private fun FilterSection(
    state: CompositionUiState,
    expandedSections: List<String>,
    onToggleSection: (String) -> Unit,
    onFilterChange: (br.com.diecastcollector.domain.model.CompositionFilter) -> Unit,
    onClearFilters: () -> Unit,
) {
    ReportFilterBar(
        active = state.filter.isActive,
        onClear = onClearFilters,
        showClearAlways = true,
    ) {
        Text(
            text = stringResource(R.string.report_filter_title),
            style = MaterialTheme.typography.titleSmall,
        )
        CollapsibleFilterGroup(
            title = stringResource(R.string.report_filter_manufacturer),
            options = state.options.manufacturers,
            selectedValue = state.filter.manufacturerId,
            dimension = "manufacturer",
            expanded = "manufacturer" in expandedSections,
            onToggle = { onToggleSection("manufacturer") },
            onSelect = { value ->
                onFilterChange(
                    state.filter.copy(
                        manufacturerId = if (state.filter.manufacturerId == value) null else value,
                    ),
                )
            },
        )
        CollapsibleFilterGroup(
            title = stringResource(R.string.report_filter_series),
            options = state.options.series,
            selectedValue = state.filter.seriesId,
            dimension = "series",
            expanded = "series" in expandedSections,
            onToggle = { onToggleSection("series") },
            onSelect = { value ->
                onFilterChange(
                    state.filter.copy(
                        seriesId = if (state.filter.seriesId == value) null else value,
                    ),
                )
            },
        )
        CollapsibleFilterGroup(
            title = stringResource(R.string.report_filter_scale),
            options = state.options.scales,
            selectedValue = state.filter.scale,
            dimension = "scale",
            expanded = "scale" in expandedSections,
            onToggle = { onToggleSection("scale") },
            onSelect = { value ->
                onFilterChange(
                    state.filter.copy(scale = if (state.filter.scale == value) null else value),
                )
            },
        )
        CollapsibleFilterGroup(
            title = stringResource(R.string.report_filter_variant),
            options = state.options.variants,
            selectedValue = state.filter.variantId,
            dimension = "variant",
            expanded = "variant" in expandedSections,
            onToggle = { onToggleSection("variant") },
            onSelect = { value ->
                onFilterChange(
                    state.filter.copy(
                        variantId = if (state.filter.variantId == value) null else value,
                    ),
                )
            },
        )
        CollapsibleFilterGroup(
            title = stringResource(R.string.report_filter_location),
            options = state.options.locations,
            selectedValue = state.filter.locationId,
            dimension = "location",
            expanded = "location" in expandedSections,
            onToggle = { onToggleSection("location") },
            onSelect = { value ->
                onFilterChange(
                    state.filter.copy(
                        locationId = if (state.filter.locationId == value) null else value,
                    ),
                )
            },
        )
        CollapsibleFilterGroup(
            title = stringResource(R.string.report_filter_condition),
            options = state.options.conditions.map { value ->
                CompositionOption(value, conditionLabel(value))
            },
            selectedValue = state.filter.condition,
            dimension = "condition",
            expanded = "condition" in expandedSections,
            onToggle = { onToggleSection("condition") },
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
private fun CollapsibleFilterGroup(
    title: String,
    options: List<CompositionOption>,
    selectedValue: String?,
    dimension: String,
    expanded: Boolean,
    onToggle: () -> Unit,
    onSelect: (String) -> Unit,
) {
    ReportCollapsibleFilterGroup(
        title = title,
        options = options,
        selectedValue = selectedValue,
        expanded = expanded,
        onToggle = onToggle,
        onSelect = onSelect,
        headerTag = CompositionReportTags.filterHeader(dimension),
        optionTag = { value -> CompositionReportTags.filterOption(dimension, value) },
        showMoreTag = CompositionReportTags.filterShowMore(dimension),
    )
}

@Composable
private fun conditionLabel(value: String): String =
    Condition.entries.firstOrNull { it.name == value }
        ?.let { stringResource(it.labelRes()) }
        ?: value

@Composable
private fun Indicators(state: CompositionUiState) {
    ReportSectionTitle(stringResource(R.string.report_composition_indicators_title))
    val fontScale = LocalConfiguration.current.fontScale
    val columns = if (fontScale >= 1.3f) 1 else 2
    val items = listOf(
        Triple(
            "models",
            stringResource(R.string.report_composition_metric_models),
            state.report.totalModels.toString(),
        ),
        Triple(
            "exemplars",
            stringResource(R.string.report_composition_metric_exemplars),
            state.report.totalExemplars.toString(),
        ),
        Triple(
            "groups",
            stringResource(R.string.report_composition_metric_groups),
            state.report.groupCount.toString(),
        ),
    )
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        items.chunked(columns).forEach { row ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                row.forEach { (key, label, value) ->
                    MetricCard(
                        label = label,
                        value = value,
                        valueFirst = true,
                        tag = CompositionReportTags.metric(key),
                        modifier = Modifier.weight(1f),
                    )
                }
                repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
            }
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
        val exemplars = pluralStringResource(
            R.plurals.report_composition_exemplar_count,
            group.exemplars,
            group.exemplars,
        )
        val models = pluralStringResource(
            R.plurals.report_composition_model_count,
            group.distinctModels,
            group.distinctModels,
        )
        ReportBar(
            label = group.label,
            value = group.exemplars.toLong(),
            valueText = stringResource(
                R.string.report_composition_bar_value,
                exemplars,
                models,
                percent,
            ),
        )
    }
    HorizontalBarChart(bars = bars)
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
                    pluralStringResource(
                        R.plurals.report_composition_model_count,
                        group.distinctModels,
                        group.distinctModels,
                    ),
                    pluralStringResource(
                        R.plurals.report_composition_exemplar_count,
                        group.exemplars,
                        group.exemplars,
                    ),
                ),
                style = MaterialTheme.typography.bodyMedium,
            )
            Text(
                text = stringResource(R.string.report_composition_group_share, percent),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
            )
        }
    }
}

@Composable
private fun DrillDownSection(
    state: CompositionUiState,
    onCloseGroup: () -> Unit,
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
private fun compositionOriginBase(state: CompositionUiState): String =
    pluralStringResource(
        R.plurals.report_composition_origin_considered,
        state.report.totalExemplars,
        state.report.totalExemplars,
    ) + " · " + pluralStringResource(
        R.plurals.report_composition_origin_exits,
        state.report.exitedCount,
        state.report.exitedCount,
    )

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
