package br.com.diecastcollector.feature.reports

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.FilterList
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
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
import br.com.diecastcollector.ui.components.HelpTopBarAction
import br.com.diecastcollector.ui.components.HorizontalScrollHintBox
import br.com.diecastcollector.ui.components.MetricCard
import br.com.diecastcollector.ui.components.ProgressBar
import br.com.diecastcollector.ui.components.SubscreenTopBar

/** Rótulo do modo de escala das barras (enum `BarScaleMode` compartilhado com a 026). */
private fun BarScaleMode.labelRes(): Int = when (this) {
    BarScaleMode.PROPORTIONAL -> R.string.report_composition_scale_proportional
    BarScaleMode.READABLE -> R.string.report_composition_scale_legible
}

/** Marcas de teste do RF01 (T013), preservadas e ampliadas na 027. */
internal object CompositionReportTags {
    const val LIST = "report-composition-list"
    const val DRILLDOWN_BACK = "report-composition-drilldown-back"
    const val DETAIL = "report-composition-detail"
    const val EXPORT = "report-composition-export"
    const val EXPORT_BAR = "report-composition-export-bar"
    const val FILTERS_BUTTON = "report-composition-filters-button"
    const val FILTERS_BADGE = "report-composition-filters-badge"
    const val FILTER_SHEET = "report-composition-filters-sheet"
    const val FILTERS_DONE = "report-composition-filters-done"
    const val GROUPING_ROW = "report-composition-grouping-row"
    const val GROUPING_HINT_END = "report-composition-grouping-hint-end"
    const val GROUPING_HINT_START = "report-composition-grouping-hint-start"
    const val SEE_ALL = "report-composition-see-all"
    const val SCALE_PROPORTIONAL = "report-composition-scale-proportional"
    const val SCALE_LEGIBLE = "report-composition-scale-legible"

    fun grouping(grouping: ReportGrouping): String =
        "report-composition-grouping-${grouping.name}"

    fun group(key: String): String = "report-composition-group-$key"

    fun detail(key: String): String = "report-composition-detail-$key"

    fun detailOpen(key: String): String = "report-composition-detail-open-$key"

    fun exemplar(id: String): String = "report-composition-exemplar-$id"

    fun filterOption(dimension: String, value: String): String =
        "report-composition-filter-$dimension-$value"

    fun filterHeader(dimension: String): String =
        "report-composition-filter-header-$dimension"

    fun filterShowMore(dimension: String): String =
        "report-composition-filter-more-$dimension"

    fun metric(key: String): String = "report-composition-metric-$key"

    fun scale(mode: BarScaleMode): String = when (mode) {
        BarScaleMode.PROPORTIONAL -> SCALE_PROPORTIONAL
        BarScaleMode.READABLE -> SCALE_LEGIBLE
    }

    fun seeAll(): String = SEE_ALL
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
        onToggleDetail = viewModel::toggleDetail,
        onOpenExemplar = onOpenExemplar,
        onRetry = viewModel::retry,
        onSelectScale = viewModel::selectBarScale,
        onExpandedChange = viewModel::setExpanded,
        onFilterSheetOpenChange = viewModel::setFilterSheetOpen,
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
    onToggleDetail: (String) -> Unit = {},
    onRetry: () -> Unit = {},
    onSelectScale: (BarScaleMode) -> Unit = {},
    onExpandedChange: (Boolean) -> Unit = {},
    onFilterSheetOpenChange: (Boolean) -> Unit = {},
) {
    val exportSpec = compositionExportSpec(state, filterSummary(state))
    val export = rememberReportExportController { exportSpec }
    val visibleLimit = reportVisibleLimit(
        state.report.groups.size,
        state.visibleCount,
        state.expanded,
    )
    val hasMoreItems = reportHasMore(state.report.groups.size, state.visibleCount, state.expanded)
    val canCollapseItems = reportCanCollapse(state.visibleCount, state.expanded)
    var expandedFilters by rememberSaveable { mutableStateOf(listOf<String>()) }
    val clearAll: () -> Unit = {
        expandedFilters = emptyList()
        onClearFilters()
    }
    Column(
        modifier = modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
                    SubscreenTopBar(
                title = stringResource(R.string.report_composition_screen_title),
                subtitle = stringResource(R.string.report_composition_screen_subtitle),
                onBack = onBack,
                backContentDescription = stringResource(R.string.report_back),
                titleMaxLines = 1,
            ) {
            Box {
                IconButton(
                    onClick = { onFilterSheetOpenChange(true) },
                    modifier = Modifier.testTag(CompositionReportTags.FILTERS_BUTTON),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.FilterList,
                        contentDescription = stringResource(
                            R.string.report_composition_filter_icon,
                        ),
                    )
                }
                if (state.activeFilterCount > 0) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .size(16.dp)
                            .clip(CircleShape)
                            .testTag(CompositionReportTags.FILTERS_BADGE)
                            .semantics(mergeDescendants = true) {},
                        contentAlignment = Alignment.Center,
                    ) {
                        Surface(
                            color = MaterialTheme.colorScheme.primary,
                            shape = CircleShape,
                            modifier = Modifier.fillMaxSize(),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = state.activeFilterCount.toString(),
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    style = MaterialTheme.typography.labelSmall,
                                )
                            }
                        }
                    }
                }
            }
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
            else -> Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            ) {
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .testTag(CompositionReportTags.LIST),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    item(key = "indicators") {
                        Indicators(state = state)
                    }
                    item(key = "grouping") {
                        GroupingSection(
                            state = state,
                            onSelectGrouping = onSelectGrouping,
                        )
                    }
                    if (state.filteredEmpty) {
                        item(key = "empty") {
                            ReportStateMessage(
                                state = ReportScreenState.EmptyByFilter,
                                onClearFilters = clearAll,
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
                        item(key = "list-header") {
                            GroupListHeader(
                                scaleMode = state.barScaleMode,
                                onSelectScale = onSelectScale,
                            )
                        }
                        val groups = state.report.groups.take(visibleLimit)
                        items(groups, key = { group -> "group:${group.key}" }) { group ->
                            GroupRow(
                                group = group,
                                maxExemplars = state.report.groups.maxOfOrNull {
                                    it.exemplars
                                } ?: 0,
                                scaleMode = state.barScaleMode,
                                expanded = state.selectedDetailKey == group.key,
                                onToggleDetail = { onToggleDetail(group.key) },
                                onOpenGroup = { onOpenGroup(group.key) },
                            )
                        }
                        if (hasMoreItems || canCollapseItems) {
                            item(key = "see-all") {
                                TextButton(
                                    onClick = { onExpandedChange(hasMoreItems) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .testTag(CompositionReportTags.seeAll()),
                                ) {
                                    Text(
                                        when {
                                            hasMoreItems && state.visibleCount > REPORT_PAGE_SIZE ->
                                                stringResource(
                                                    R.string.report_load_more_remaining,
                                                    state.report.groups.size - visibleLimit,
                                                )
                                            hasMoreItems -> stringResource(
                                                R.string.report_composition_see_all,
                                                state.report.groups.size,
                                            )
                                            else -> stringResource(
                                                R.string.report_composition_see_less,
                                            )
                                        },
                                    )
                                }
                            }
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
                }
                CompositionExportBar(
                    controller = export,
                    enabled = !state.filteredEmpty && !state.loading && state.error == null,
                )
            }
        }
    }
    if (state.isFilterSheetOpen) {
        CompositionFiltersSheet(
            state = state,
            active = state.filter.isActive,
            expandedSections = expandedFilters,
            onToggleSection = { key ->
                expandedFilters = if (key in expandedFilters) {
                    expandedFilters - key
                } else {
                    expandedFilters + key
                }
            },
            onFilterChange = onFilterChange,
            onClearFilters = clearAll,
            onDismiss = { onFilterSheetOpenChange(false) },
        )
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
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        ReportSectionTitle(stringResource(R.string.report_composition_grouping_title))
        val listState = rememberLazyListState()
        HorizontalScrollHintBox(
            state = listState,
            moreStartContentDescription = stringResource(
                R.string.report_composition_grouping_more_start,
            ),
            moreEndContentDescription = stringResource(
                R.string.report_composition_grouping_more_end,
            ),
            modifier = Modifier.fillMaxWidth(),
            startTag = CompositionReportTags.GROUPING_HINT_START,
            endTag = CompositionReportTags.GROUPING_HINT_END,
        ) {
            LazyRow(
                state = listState,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag(CompositionReportTags.GROUPING_ROW),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(ReportGrouping.entries, key = { it.name }) { grouping ->
                    FilterChip(
                        selected = state.grouping == grouping,
                        onClick = { onSelectGrouping(grouping) },
                        label = { Text(stringResource(grouping.labelRes())) },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag(CompositionReportTags.grouping(grouping)),
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CompositionFiltersSheet(
    state: CompositionUiState,
    active: Boolean,
    expandedSections: List<String>,
    onToggleSection: (String) -> Unit,
    onFilterChange: (br.com.diecastcollector.domain.model.CompositionFilter) -> Unit,
    onClearFilters: () -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp)
                .testTag(CompositionReportTags.FILTER_SHEET),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = stringResource(R.string.report_filter_title),
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.weight(1f),
                )
                if (state.activeFilterCount > 0) {
                    Text(
                        text = stringResource(
                            R.string.report_composition_filter_active_count,
                            state.activeFilterCount,
                        ),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            FilterGroupsContent(
                state = state,
                expandedSections = expandedSections,
                onToggleSection = onToggleSection,
                onFilterChange = onFilterChange,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextButton(
                    onClick = onClearFilters,
                    enabled = active,
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Text(stringResource(R.string.report_clear_filters))
                }
                Spacer(Modifier.weight(1f))
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag(CompositionReportTags.FILTERS_DONE),
                ) {
                    Text(stringResource(R.string.report_composition_filters_close))
                }
            }
        }
    }
}

@Composable
private fun FilterGroupsContent(
    state: CompositionUiState,
    expandedSections: List<String>,
    onToggleSection: (String) -> Unit,
    onFilterChange: (br.com.diecastcollector.domain.model.CompositionFilter) -> Unit,
) {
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
    val singleColumn = LocalConfiguration.current.fontScale >= 1.3f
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
        ReportSectionTitle(stringResource(R.string.report_composition_indicators_title))
        if (singleColumn) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items.forEach { (key, label, value) ->
                    MetricCard(
                        label = label,
                        value = value,
                        valueFirst = true,
                        tag = CompositionReportTags.metric(key),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items.forEach { (key, label, value) ->
                    MetricCard(
                        label = label,
                        value = value,
                        valueFirst = true,
                        tag = CompositionReportTags.metric(key),
                        fillHeight = true,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .heightIn(min = 112.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun GroupListHeader(
    scaleMode: BarScaleMode,
    onSelectScale: (BarScaleMode) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        ReportSectionTitle(stringResource(R.string.report_composition_list_title))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = stringResource(R.string.report_composition_chart_unit),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f),
            )
            BarScaleMode.entries.forEach { mode ->
                FilterChip(
                    selected = mode == scaleMode,
                    onClick = { onSelectScale(mode) },
                    label = { Text(stringResource(mode.labelRes())) },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag(CompositionReportTags.scale(mode)),
                )
            }
        }
    }
}

@Composable
private fun GroupRow(
    group: CompositionGroup,
    maxExemplars: Int,
    scaleMode: BarScaleMode,
    expanded: Boolean,
    onToggleDetail: () -> Unit,
    onOpenGroup: () -> Unit,
) {
    val percent = group.percentTenths?.let { ReportMath.formatPercent(it) }
        ?: stringResource(R.string.report_no_data)
    val fraction = reportBarFraction(
        value = group.exemplars.toLong(),
        max = maxExemplars.toLong(),
        legible = scaleMode == BarScaleMode.READABLE,
    )
    Card(modifier = Modifier.fillMaxWidth()) {
        Column {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag(CompositionReportTags.group(group.key))
                    .clickable(onClick = onToggleDetail)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = group.label,
                            style = MaterialTheme.typography.titleSmall,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        if (group.normalized) {
                            CompositionUnifiedBadge()
                        }
                    }
                    Text(
                        text = percent,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Icon(
                        imageVector = if (expanded) {
                            Icons.Outlined.ExpandLess
                        } else {
                            Icons.Outlined.ExpandMore
                        },
                        contentDescription = stringResource(R.string.report_composition_details),
                    )
                }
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
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                ProgressBar(fraction = fraction, barHeight = 8.dp)
            }
            if (expanded) {
                HorizontalDivider()
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                        .testTag(CompositionReportTags.detail(group.key)),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = stringResource(
                            R.string.report_composition_total_models,
                            group.distinctModels,
                        ),
                        style = MaterialTheme.typography.bodySmall,
                    )
                    Text(
                        text = stringResource(
                            R.string.report_composition_total_exemplars,
                            group.exemplars,
                        ),
                        style = MaterialTheme.typography.bodySmall,
                    )
                    Text(
                        text = stringResource(
                            R.string.report_composition_group_share,
                            percent,
                        ),
                        style = MaterialTheme.typography.bodySmall,
                    )
                    TextButton(
                        onClick = onOpenGroup,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag(CompositionReportTags.detailOpen(group.key)),
                    ) {
                        Text(stringResource(R.string.report_composition_view_exemplars))
                    }
                }
            }
        }
    }
}

@Composable
private fun CompositionUnifiedBadge() {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant,
        shape = RoundedCornerShape(4.dp),
    ) {
        Text(
            text = stringResource(R.string.report_composition_normalized_badge),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp),
        )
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
private fun CompositionExportBar(
    controller: ReportExportController,
    enabled: Boolean,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag(CompositionReportTags.EXPORT_BAR),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 3.dp,
    ) {
        Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
            ReportExportBottomBar(
                controller = controller,
                enabled = enabled,
                testTag = CompositionReportTags.EXPORT,
            )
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
