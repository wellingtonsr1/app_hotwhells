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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.outlined.FilterList
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import br.com.diecastcollector.R
import br.com.diecastcollector.domain.model.CompositionFilter
import br.com.diecastcollector.domain.model.CompositionOption
import br.com.diecastcollector.domain.model.Condition
import br.com.diecastcollector.domain.model.ReportMath
import br.com.diecastcollector.domain.model.ValuationExclusion
import br.com.diecastcollector.domain.model.ValuationFilter
import br.com.diecastcollector.domain.model.ValuationItem
import br.com.diecastcollector.domain.model.ValuationReport
import br.com.diecastcollector.domain.model.ValuationSortOrder
import br.com.diecastcollector.feature.catalog.labelRes
import br.com.diecastcollector.ui.components.FilterChip
import br.com.diecastcollector.ui.components.HelpTopBarAction
import br.com.diecastcollector.ui.components.ItemThumbnail
import br.com.diecastcollector.ui.components.LocalWindowSizeClass
import br.com.diecastcollector.ui.components.MetricCard
import br.com.diecastcollector.ui.components.ProgressBar
import br.com.diecastcollector.ui.components.SubscreenTopBar
import br.com.diecastcollector.ui.components.isMediumOrWider
import br.com.diecastcollector.ui.format.formatMoneyPtBr

private const val EXCLUSION_GROUP_PREVIEW = 10

/** Marcas de teste do RF05 (T030), preservadas e ampliadas na 030. */
internal object ValuationTags {
    const val LIST = "report-valuations-list"
    const val EXPORT = "report-valuations-export"
    const val EXPORT_BAR = "report-valuations-export-bar"
    const val FILTERS_BUTTON = "report-valuations-filters-button"
    const val FILTERS_BADGE = "report-valuations-filters-badge"
    const val FILTER_SHEET = "report-valuations-filters-sheet"
    const val FILTERS_DONE = "report-valuations-filters-done"
    const val SEE_ALL = "report-valuations-see-all"
    const val BAR_LEGEND = "report-valuations-bar-legend"
    const val FROM_DATE = "report-valuations-filter-from-date"
    const val TO_DATE = "report-valuations-filter-to-date"
    const val MIN_VALUE = "report-valuations-filter-min-value"
    const val MAX_VALUE = "report-valuations-filter-max-value"
    const val EXCLUSIONS_TOGGLE = "report-valuations-exclusions-toggle"

    fun order(order: ValuationSortOrder): String = "report-valuations-order-${order.name}"

    fun item(id: String): String = "report-valuations-item-$id"

    fun expand(id: String): String = "report-valuations-expand-$id"

    fun exclusion(id: String): String = "report-valuations-exclusion-$id"

    fun exclusionGroupToggle(group: ValuationExclusion): String =
        "report-valuations-exclusion-group-${group.name}"

    fun filterOption(dimension: String, value: String): String =
        "report-valuations-filter-$dimension-$value"

    fun filterHeader(dimension: String): String =
        "report-valuations-filter-header-$dimension"

    fun filterShowMore(dimension: String): String =
        "report-valuations-filter-more-$dimension"

    fun metric(key: String): String = "report-valuations-metric-$key"
}

/** Fração da barra: percentual ÷ maior percentual positivo do ranking (0 para ≤ 0/nulo). */
internal fun valuationBarFraction(percentTenths: Long?, maxPositivePercentTenths: Long): Float {
    if (maxPositivePercentTenths <= 0L) return 0f
    val percent = percentTenths ?: return 0f
    if (percent <= 0L) return 0f
    return (percent.toFloat() / maxPositivePercentTenths.toFloat()).coerceIn(0f, 1f)
}

/** Legenda textual da barra do ranking (com o maior percentual positivo ou aviso). */
internal fun valuationBarLegend(maxPositivePercentTenths: Long): String =
    if (maxPositivePercentTenths > 0L) {
        "Barra: variação percentual em relação à maior valorização do ranking (${
            ReportMath.formatPercent(maxPositivePercentTenths)
        })"
    } else {
        "Sem valorização positiva no ranking"
    }

@Composable
public fun ValuationScreen(
    onBack: () -> Unit,
    onOpenExemplar: (String) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ValuationViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsState()
    ValuationContent(
        state = state,
        onBack = onBack,
        onSelectOrder = viewModel::selectOrder,
        onFilterChange = viewModel::applyFilter,
        onClearFilters = viewModel::clearFilters,
        onFromDateChange = viewModel::updateFromDate,
        onToDateChange = viewModel::updateToDate,
        onMinValueChange = viewModel::updateMinValue,
        onMaxValueChange = viewModel::updateMaxValue,
        onOpenExemplar = onOpenExemplar,
        onRetry = viewModel::retry,
        onFilterSheetOpenChange = viewModel::setFilterSheetOpen,
        onExpandedChange = viewModel::setExpanded,
        onToggleItemExpanded = viewModel::toggleItemExpanded,
        onExclusionsExpandedChange = viewModel::setExclusionsExpanded,
        onToggleExclusionGroup = viewModel::toggleExclusionGroup,
        modifier = modifier,
    )
}

@Composable
internal fun ValuationContent(
    state: ValuationUiState,
    onBack: () -> Unit,
    onSelectOrder: (ValuationSortOrder) -> Unit,
    onFilterChange: (ValuationFilter) -> Unit,
    onClearFilters: () -> Unit,
    onFromDateChange: (String) -> Unit,
    onToDateChange: (String) -> Unit,
    onMinValueChange: (String) -> Unit,
    onMaxValueChange: (String) -> Unit,
    onOpenExemplar: (String) -> Unit,
    modifier: Modifier = Modifier,
    onRetry: () -> Unit = {},
    onFilterSheetOpenChange: (Boolean) -> Unit = {},
    onExpandedChange: (Boolean) -> Unit = {},
    onToggleItemExpanded: (String) -> Unit = {},
    onExclusionsExpandedChange: (Boolean) -> Unit = {},
    onToggleExclusionGroup: (ValuationExclusion) -> Unit = {},
    onOpenFilters: () -> Unit = {},
    onCloseFilters: () -> Unit = {},
) {
    val exportSpec = valuationExportSpec(state, filterSummary(state))
    val export = rememberReportExportController { exportSpec }
    var expandedFilters by rememberSaveable { mutableStateOf(listOf<String>()) }
    val clearAll: () -> Unit = {
        expandedFilters = emptyList()
        onClearFilters()
    }
    val fontScale = LocalConfiguration.current.fontScale
    val titleMaxLines = if (fontScale >= 1.3f) 2 else 1
    val maxPositivePercentTenths = remember(state.report.items) {
        state.report.items.maxOfOrNull { item ->
            item.percentTenths?.takeIf { percent -> percent > 0L } ?: 0L
        } ?: 0L
    }
    val visibleLimit = reportVisibleLimit(
        state.report.items.size,
        state.visibleCount,
        state.expanded,
    )
    val hasMoreItems = reportHasMore(state.report.items.size, state.visibleCount, state.expanded)
    val canCollapseItems = reportCanCollapse(state.visibleCount, state.expanded)
    val visibleItems = remember(state.report.items, visibleLimit) {
        state.report.items.take(visibleLimit)
    }
    Column(
        modifier = modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
        SubscreenTopBar(
            title = stringResource(R.string.report_valuations_title),
            subtitle = stringResource(R.string.report_valuations_subtitle),
            onBack = onBack,
            backContentDescription = stringResource(R.string.report_back),
            titleMaxLines = titleMaxLines,
            fitTitle = true,
        ) {
            FilterTopBarAction(
                activeFilterCount = state.activeFilterCount,
                onClick = {
                    onOpenFilters()
                    onFilterSheetOpenChange(true)
                },
            )
            HelpTopBarAction()
        }
        when {
            state.loading -> Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(16.dp),
            ) {
                ReportStateMessage(state = ReportScreenState.Loading)
            }
            state.error != null -> Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(16.dp),
            ) {
                ReportStateMessage(
                    state = ReportScreenState.Error(state.error),
                    onRetry = onRetry,
                )
            }
            state.baseIsEmpty -> Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(16.dp),
            ) {
                ReportStateMessage(state = ReportScreenState.Empty)
            }
            else -> Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.TopCenter,
                ) {
                    LazyColumn(
                        modifier = Modifier
                            .widthIn(max = 720.dp)
                            .fillMaxWidth()
                            .testTag(ValuationTags.LIST),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        if (state.filteredEmpty) {
                            item(key = "empty") {
                                ReportStateMessage(
                                    state = if (state.filter.isActive) {
                                        ReportScreenState.EmptyByFilter
                                    } else {
                                        ReportScreenState.Empty
                                    },
                                    onClearFilters = onClearFilters,
                                )
                            }
                        } else {
                            item(key = "indicators") {
                                ValuationIndicators(report = state.report)
                            }
                            item(key = "order") {
                                ValuationOrderSection(state = state, onSelectOrder = onSelectOrder)
                            }
                            if (state.report.items.isNotEmpty()) {
                                item(key = "ranking-title") {
                                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        ReportSectionTitle(
                                            stringResource(R.string.report_valuations_result_title),
                                        )
                                        Text(
                                            text = valuationBarLegend(maxPositivePercentTenths),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.testTag(ValuationTags.BAR_LEGEND),
                                        )
                                    }
                                }
                                itemsIndexed(
                                    visibleItems,
                                    key = { _, item -> item.exemplarId },
                                ) { index, item ->
                                    ValuationRow(
                                        item = item,
                                        position = index + 1,
                                        maxPositivePercentTenths = maxPositivePercentTenths,
                                        expanded = item.exemplarId in state.expandedItems,
                                        onToggleExpand = {
                                            onToggleItemExpanded(item.exemplarId)
                                        },
                                        onClick = { onOpenExemplar(item.exemplarId) },
                                    )
                                }
                                if (hasMoreItems || canCollapseItems) {
                                    item(key = "see-all") {
                                        TextButton(
                                            onClick = { onExpandedChange(hasMoreItems) },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(min = 48.dp)
                                                .testTag(ValuationTags.SEE_ALL),
                                        ) {
                                            Text(
                                                when {
                                                    hasMoreItems &&
                                                        state.visibleCount > REPORT_PAGE_SIZE ->
                                                        stringResource(
                                                            R.string.report_load_more_remaining,
                                                            state.report.items.size - visibleLimit,
                                                        )
                                                    hasMoreItems -> stringResource(
                                                        R.string.report_valuations_see_all,
                                                        state.report.items.size,
                                                    )
                                                    else -> stringResource(
                                                        R.string.report_valuations_see_less,
                                                    )
                                                },
                                            )
                                        }
                                    }
                                }
                            } else if (state.report.exclusions.isNotEmpty()) {
                                item(key = "no-financial-data") {
                                    Text(
                                        text = stringResource(
                                            R.string.report_valuations_no_financial_data,
                                        ),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                            if (state.report.exclusions.isNotEmpty()) {
                                item(key = "exclusions") {
                                    ValuationExclusionsSection(
                                        exclusions = state.report.exclusions,
                                        expanded = state.exclusionsExpanded,
                                        expandedGroups = state.expandedExclusionGroups,
                                        onToggleExpanded = {
                                            onExclusionsExpandedChange(!state.exclusionsExpanded)
                                        },
                                        onToggleGroup = onToggleExclusionGroup,
                                        onOpenExemplar = onOpenExemplar,
                                    )
                                }
                            }
                        }
                        item(key = "origin") {
                            OriginSection(state = state)
                        }
                        item(key = "bottom-space") {
                            Spacer(Modifier.height(8.dp))
                        }
                    }
                }
                ValuationExportBar(
                    controller = export,
                    enabled = !state.filteredEmpty && state.error == null,
                )
            }
        }
    }
    if (state.isFilterSheetOpen) {
        ValuationFiltersSheet(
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
            onClearFilters = clearAll,
            onFromDateChange = onFromDateChange,
            onToDateChange = onToDateChange,
            onMinValueChange = onMinValueChange,
            onMaxValueChange = onMaxValueChange,
            onDismiss = {
                onCloseFilters()
                onFilterSheetOpenChange(false)
            },
        )
    }
}

@Composable
private fun FilterTopBarAction(
    activeFilterCount: Int,
    onClick: () -> Unit,
) {
    Box {
        IconButton(
            onClick = onClick,
            modifier = Modifier
                .size(48.dp)
                .testTag(ValuationTags.FILTERS_BUTTON),
        ) {
            Icon(
                imageVector = Icons.Outlined.FilterList,
                contentDescription = stringResource(R.string.report_valuations_filter_icon),
            )
        }
        if (activeFilterCount > 0) {
            val badgeDescription = stringResource(
                R.string.report_valuations_filter_active_count,
                activeFilterCount,
            )
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .size(16.dp)
                    .clip(CircleShape)
                    .testTag(ValuationTags.FILTERS_BADGE)
                    .semantics(mergeDescendants = true) {
                        contentDescription = badgeDescription
                    },
                contentAlignment = Alignment.Center,
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.primary,
                    shape = CircleShape,
                    modifier = Modifier.fillMaxSize(),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = activeFilterCount.toString(),
                            color = MaterialTheme.colorScheme.onPrimary,
                            style = MaterialTheme.typography.labelSmall,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ValuationExportBar(
    controller: ReportExportController,
    enabled: Boolean,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag(ValuationTags.EXPORT_BAR),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 3.dp,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            contentAlignment = Alignment.Center,
        ) {
            Box(modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth()) {
                ReportExportBottomBar(
                    controller = controller,
                    enabled = enabled,
                    testTag = ValuationTags.EXPORT,
                )
            }
        }
    }
}

@Composable
internal fun valuationExportSpec(
    state: ValuationUiState,
    filters: String,
): ReportExportSpec = ReportExportSpec(
    title = stringResource(R.string.report_valuations_title),
    slug = "modelos-mais-valorizados",
    summaryLines = listOf(
        pluralStringResource(
            R.plurals.report_valuations_origin,
            state.report.consideredCount,
            state.report.consideredCount,
            state.report.items.size,
            state.report.exitedCount,
            filters,
        ),
        stringResource(R.string.report_valuations_complete, state.report.completeBaseCount),
        stringResource(R.string.report_valuations_appreciated, state.report.appreciatedCount),
        stringResource(R.string.report_valuations_depreciated, state.report.depreciatedCount),
        stringResource(R.string.report_valuations_stable, state.report.stableCount),
        stringResource(R.string.report_valuations_insufficient, state.report.insufficientDataCount),
        stringResource(R.string.report_valuations_inconsistent, state.report.inconsistentDatesCount),
        stringResource(R.string.report_valuations_note),
    ),
    tables = listOfNotNull(
        ExportTable(
            name = stringResource(R.string.report_export_table_valuations),
            headers = listOf(
                stringResource(R.string.report_export_col_code),
                stringResource(R.string.report_export_col_model),
                stringResource(R.string.report_export_col_manufacturer),
                stringResource(R.string.report_export_col_series),
                stringResource(R.string.report_export_col_variant),
                stringResource(R.string.report_export_col_acquisition_value),
                stringResource(R.string.report_export_col_current_value),
                stringResource(R.string.report_export_col_absolute),
                stringResource(R.string.report_export_col_percent),
                stringResource(R.string.report_export_col_acquisition_date),
                stringResource(R.string.report_export_col_valuation_date),
                stringResource(R.string.report_export_col_source),
            ),
            rows = state.report.items.map { item ->
                val tenths = item.percentTenths
                val percent = when {
                    tenths != null -> ReportMath.formatSignedPercent(tenths)
                    item.percentNotCalculableZeroCost ->
                        stringResource(R.string.report_not_calculable_zero_cost)
                    else -> stringResource(R.string.report_no_data)
                }
                listOf(
                    item.internalCode,
                    item.modelName,
                    item.manufacturerName,
                    item.seriesName ?: stringResource(R.string.report_no_series),
                    item.variantLabel ?: stringResource(R.string.report_no_data),
                    item.paidCents?.let { formatMoneyPtBr(it) }
                        ?: stringResource(R.string.report_no_purchase_value),
                    item.currentCents?.let { formatMoneyPtBr(it) }
                        ?: stringResource(R.string.report_no_valuation),
                    item.absoluteDiffCents?.let { diff ->
                        if (diff > 0) "+${formatMoneyPtBr(diff)}" else formatMoneyPtBr(diff)
                    } ?: stringResource(R.string.report_no_data),
                    percent,
                    item.acquisitionDate?.formatPtBr() ?: stringResource(R.string.report_no_data),
                    item.valuationDate?.formatPtBr() ?: stringResource(R.string.report_no_data),
                    item.valuationSource.orEmpty(),
                )
            },
            footer = stringResource(R.string.valuation_hint),
        ),
        state.report.exclusions.takeIf { it.isNotEmpty() }?.let { excluded ->
            ExportTable(
                name = stringResource(R.string.report_export_table_valuations_excluded),
                headers = listOf(
                    stringResource(R.string.report_export_col_code),
                    stringResource(R.string.report_export_col_model),
                    stringResource(R.string.report_export_col_manufacturer),
                    stringResource(R.string.report_export_col_reason),
                    stringResource(R.string.report_export_col_acquisition_date),
                    stringResource(R.string.report_export_col_valuation_date),
                ),
                rows = excluded.map { item ->
                    val reason = when (item.exclusion) {
                        ValuationExclusion.SEM_AVALIACAO ->
                            stringResource(R.string.report_valuations_exclusion_no_valuation)
                        ValuationExclusion.SEM_AQUISICAO ->
                            stringResource(R.string.report_valuations_exclusion_no_acquisition)
                        ValuationExclusion.DATAS_INCONSISTENTES ->
                            stringResource(R.string.report_completion_status_dados_insuficientes)
                        null -> stringResource(R.string.report_no_data)
                    }
                    listOf(
                        item.internalCode,
                        item.modelName,
                        item.manufacturerName,
                        reason,
                        item.acquisitionDate?.formatPtBr() ?: stringResource(R.string.report_no_data),
                        item.valuationDate?.formatPtBr() ?: stringResource(R.string.report_no_data),
                    )
                },
            )
        },
    ),
)

@Composable
private fun OriginSection(state: ValuationUiState) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        ReportOriginNote(
            text = pluralStringResource(
                R.plurals.report_valuations_origin,
                state.report.consideredCount,
                state.report.consideredCount,
                state.report.items.size,
                state.report.exitedCount,
                filterSummary(state),
            ),
        )
        ReportOriginNote(text = stringResource(R.string.report_valuations_note))
    }
}

@Composable
private fun ValuationIndicators(report: ValuationReport) {
    val fontScale = LocalConfiguration.current.fontScale
    val mediumOrWider = LocalWindowSizeClass.current.isMediumOrWider
    val columns = when {
        fontScale >= 1.3f && mediumOrWider -> 2
        fontScale >= 1.3f -> 1
        else -> 3
    }
    val items = listOf(
        Triple(
            "complete",
            stringResource(R.string.report_valuations_metric_complete),
            report.completeBaseCount.toString(),
        ),
        Triple(
            "appreciated",
            stringResource(R.string.report_valuations_metric_appreciated),
            report.appreciatedCount.toString(),
        ),
        Triple(
            "depreciated",
            stringResource(R.string.report_valuations_metric_depreciated),
            report.depreciatedCount.toString(),
        ),
        Triple(
            "stable",
            stringResource(R.string.report_valuations_metric_stable),
            report.stableCount.toString(),
        ),
        Triple(
            "insufficient",
            stringResource(R.string.report_valuations_metric_insufficient),
            report.insufficientDataCount.toString(),
        ),
        Triple(
            "inconsistent",
            stringResource(R.string.report_valuations_metric_inconsistent),
            report.inconsistentDatesCount.toString(),
        ),
    )
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        ReportSectionTitle(stringResource(R.string.report_valuations_indicators_title))
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items.chunked(columns).forEach { row ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Min),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    row.forEach { (key, label, value) ->
                        MetricCard(
                            label = label,
                            value = value,
                            valueFirst = true,
                            tag = ValuationTags.metric(key),
                            fillHeight = true,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .heightIn(min = 112.dp),
                        )
                    }
                    repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
}

@Composable
private fun ValuationOrderSection(
    state: ValuationUiState,
    onSelectOrder: (ValuationSortOrder) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        ReportSectionTitle(stringResource(R.string.report_valuations_order_label))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            ValuationSortOrder.entries.forEach { order ->
                FilterChip(
                    selected = state.order == order,
                    onClick = { onSelectOrder(order) },
                    label = {
                        Text(
                            text = stringResource(
                                when (order) {
                                    ValuationSortOrder.PERCENT ->
                                        R.string.report_valuations_order_percent
                                    ValuationSortOrder.ABSOLUTE ->
                                        R.string.report_valuations_order_absolute
                                },
                            ),
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    },
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag(ValuationTags.order(order)),
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ValuationFiltersSheet(
    state: ValuationUiState,
    expandedSections: List<String>,
    onToggleSection: (String) -> Unit,
    onFilterChange: (ValuationFilter) -> Unit,
    onClearFilters: () -> Unit,
    onFromDateChange: (String) -> Unit,
    onToDateChange: (String) -> Unit,
    onMinValueChange: (String) -> Unit,
    onMaxValueChange: (String) -> Unit,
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
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp)
                .testTag(ValuationTags.FILTER_SHEET),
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
                            R.string.report_valuations_filter_active_count,
                            state.activeFilterCount,
                        ),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            ValuationFilterFields(
                state = state,
                expandedSections = expandedSections,
                onToggleSection = onToggleSection,
                onFilterChange = onFilterChange,
                onFromDateChange = onFromDateChange,
                onToDateChange = onToDateChange,
                onMinValueChange = onMinValueChange,
                onMaxValueChange = onMaxValueChange,
            )
            state.filterErrorRes?.let { errorRes ->
                Text(
                    text = stringResource(errorRes),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextButton(
                    onClick = onClearFilters,
                    enabled = state.filter.isActive,
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Text(stringResource(R.string.report_clear_filters))
                }
                Spacer(Modifier.weight(1f))
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag(ValuationTags.FILTERS_DONE),
                ) {
                    Text(stringResource(R.string.report_valuations_filters_done))
                }
            }
        }
    }
}

@Composable
private fun ValuationFilterFields(
    state: ValuationUiState,
    expandedSections: List<String>,
    onToggleSection: (String) -> Unit,
    onFilterChange: (ValuationFilter) -> Unit,
    onFromDateChange: (String) -> Unit,
    onToDateChange: (String) -> Unit,
    onMinValueChange: (String) -> Unit,
    onMaxValueChange: (String) -> Unit,
) {
    DimensionChips(
        title = stringResource(R.string.report_filter_manufacturer),
        options = state.options.manufacturers,
        selected = state.filter.manufacturerId,
        dimension = "manufacturer",
        expandedSections = expandedSections,
        onToggleSection = onToggleSection,
        onSelect = { value ->
            onFilterChange(
                state.filter.copy(
                    manufacturerId = if (state.filter.manufacturerId == value) null else value,
                ),
            )
        },
    )
    DimensionChips(
        title = stringResource(R.string.report_filter_series),
        options = state.options.series,
        selected = state.filter.seriesId,
        dimension = "series",
        expandedSections = expandedSections,
        onToggleSection = onToggleSection,
        onSelect = { value ->
            onFilterChange(
                state.filter.copy(seriesId = if (state.filter.seriesId == value) null else value),
            )
        },
    )
    DimensionChips(
        title = stringResource(R.string.report_filter_scale),
        options = state.options.scales,
        selected = state.filter.scale,
        dimension = "scale",
        expandedSections = expandedSections,
        onToggleSection = onToggleSection,
        onSelect = { value ->
            onFilterChange(
                state.filter.copy(scale = if (state.filter.scale == value) null else value),
            )
        },
    )
    DimensionChips(
        title = stringResource(R.string.report_filter_variant),
        options = state.options.variants,
        selected = state.filter.variantId,
        dimension = "variant",
        expandedSections = expandedSections,
        onToggleSection = onToggleSection,
        onSelect = { value ->
            onFilterChange(
                state.filter.copy(
                    variantId = if (state.filter.variantId == value) null else value,
                ),
            )
        },
    )
    DimensionChips(
        title = stringResource(R.string.report_filter_location),
        options = state.options.locations,
        selected = state.filter.locationId,
        dimension = "location",
        expandedSections = expandedSections,
        onToggleSection = onToggleSection,
        onSelect = { value ->
            onFilterChange(
                state.filter.copy(
                    locationId = if (state.filter.locationId == value) null else value,
                ),
            )
        },
    )
    DimensionChips(
        title = stringResource(R.string.report_filter_condition),
        options = state.options.conditions.map { value ->
            val label = Condition.entries.firstOrNull { it.name == value }
                ?.let { stringResource(it.labelRes()) }
                ?: value
            CompositionOption(value, label)
        },
        selected = state.filter.condition,
        dimension = "condition",
        expandedSections = expandedSections,
        onToggleSection = onToggleSection,
        onSelect = { value ->
            onFilterChange(
                state.filter.copy(
                    condition = if (state.filter.condition == value) null else value,
                ),
            )
        },
    )
    val periodActive = state.filter.fromDate != null || state.filter.toDate != null
    val periodLabel = if (periodActive) {
        val from = state.filter.fromDate?.formatPtBr()
            ?: stringResource(R.string.report_filter_min_unbounded)
        val to = state.filter.toDate?.formatPtBr()
            ?: stringResource(R.string.report_filter_max_unbounded)
        "$from a $to"
    } else {
        null
    }
    ReportCollapsibleFilterHeader(
        title = stringResource(R.string.report_valuations_period_title),
        selectedLabel = periodLabel,
        selectedCount = if (periodActive) 1 else 0,
        expanded = "period" in expandedSections,
        onToggle = { onToggleSection("period") },
        modifier = Modifier.testTag(ValuationTags.filterHeader("period")),
    )
    if ("period" in expandedSections) {
        OutlinedTextField(
            value = state.fromDateText,
            onValueChange = onFromDateChange,
            label = { Text(stringResource(R.string.report_priciest_from_date)) },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .testTag(ValuationTags.FROM_DATE),
        )
        OutlinedTextField(
            value = state.toDateText,
            onValueChange = onToDateChange,
            label = { Text(stringResource(R.string.report_priciest_to_date)) },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .testTag(ValuationTags.TO_DATE),
        )
    }
    val valueActive = state.filter.minValueCents != null || state.filter.maxValueCents != null
    val valueLabel = if (valueActive) {
        val min = state.filter.minValueCents?.let { formatMoneyPtBr(it) }
            ?: stringResource(R.string.report_filter_min_unbounded)
        val max = state.filter.maxValueCents?.let { formatMoneyPtBr(it) }
            ?: stringResource(R.string.report_filter_max_unbounded)
        stringResource(R.string.report_filter_value_range_summary, min, max)
    } else {
        null
    }
    ReportCollapsibleFilterHeader(
        title = stringResource(R.string.report_valuations_value_range_title),
        selectedLabel = valueLabel,
        selectedCount = if (valueActive) 1 else 0,
        expanded = "value" in expandedSections,
        onToggle = { onToggleSection("value") },
        modifier = Modifier.testTag(ValuationTags.filterHeader("value")),
    )
    if ("value" in expandedSections) {
        OutlinedTextField(
            value = state.minValueText,
            onValueChange = onMinValueChange,
            label = { Text(stringResource(R.string.report_priciest_min_value)) },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .testTag(ValuationTags.MIN_VALUE),
        )
        OutlinedTextField(
            value = state.maxValueText,
            onValueChange = onMaxValueChange,
            label = { Text(stringResource(R.string.report_priciest_max_value)) },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .testTag(ValuationTags.MAX_VALUE),
        )
    }
}

@Composable
private fun DimensionChips(
    title: String,
    options: List<CompositionOption>,
    selected: String?,
    dimension: String,
    expandedSections: List<String>,
    onToggleSection: (String) -> Unit,
    onSelect: (String) -> Unit,
) {
    ReportCollapsibleFilterGroup(
        title = title,
        options = options,
        selectedValue = selected,
        expanded = dimension in expandedSections,
        onToggle = { onToggleSection(dimension) },
        onSelect = onSelect,
        headerTag = ValuationTags.filterHeader(dimension),
        optionTag = { value -> ValuationTags.filterOption(dimension, value) },
        showMoreTag = ValuationTags.filterShowMore(dimension),
    )
}

@Composable
private fun ValuationRow(
    item: ValuationItem,
    position: Int,
    maxPositivePercentTenths: Long,
    expanded: Boolean,
    onToggleExpand: () -> Unit,
    onClick: () -> Unit,
) {
    val series = item.seriesName?.takeIf { it.isNotBlank() }
        ?: stringResource(R.string.report_no_series)
    val acquisitionDate = item.acquisitionDate?.formatPtBr()
        ?: stringResource(R.string.report_no_data)
    val valuationDate = item.valuationDate?.formatPtBr()
        ?: stringResource(R.string.report_no_data)
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag(ValuationTags.item(item.exemplarId)),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.Top,
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = stringResource(R.string.report_valuations_position, position),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary,
                )
                ItemThumbnail(
                    photoPath = item.primaryPhotoPath,
                    contentDescription = stringResource(
                        R.string.report_valuations_photo_desc,
                        item.internalCode,
                    ),
                )
            }
            Column(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .clickable(onClick = onClick),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = item.modelName,
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.semantics { heading() },
                )
                Text(
                    text = "${item.manufacturerName} · $series",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                item.scale?.takeIf { it.isNotBlank() }?.let { scale ->
                    Text(
                        text = stringResource(R.string.report_valuations_scale, scale),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Text(
                    text = stringResource(
                        R.string.report_valuations_paid,
                        item.paidCents?.let { formatMoneyPtBr(it) }
                            ?: stringResource(R.string.report_no_purchase_value),
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                )
                Text(
                    text = stringResource(
                        R.string.report_valuations_current,
                        item.currentCents?.let { formatMoneyPtBr(it) }
                            ?: stringResource(R.string.report_no_valuation),
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                )
                item.absoluteDiffCents?.let { diff ->
                    val signedMoney = if (diff > 0) "+${formatMoneyPtBr(diff)}" else formatMoneyPtBr(diff)
                    Text(
                        text = stringResource(R.string.report_valuations_absolute, signedMoney),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    val percentText = when {
                        item.percentTenths != null -> {
                            val direction = when {
                                diff > 0 -> stringResource(R.string.report_valuations_appreciation)
                                diff < 0 -> stringResource(R.string.report_valuations_depreciation)
                                else -> stringResource(R.string.report_valuations_stable_text)
                            }
                            stringResource(
                                R.string.report_valuations_percent_line,
                                ReportMath.formatSignedPercent(item.percentTenths!!),
                                direction,
                            )
                        }
                        item.percentNotCalculableZeroCost ->
                            stringResource(R.string.report_not_calculable_zero_cost)
                        else -> stringResource(R.string.report_no_data)
                    }
                    Text(
                        text = stringResource(R.string.report_valuations_percent, percentText),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
                ValuationBar(
                    item = item,
                    maxPositivePercentTenths = maxPositivePercentTenths,
                )
                if (item.isExit) {
                    Text(
                        text = stringResource(R.string.report_exemplar_exit),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
                if (expanded) {
                    Text(
                        text = stringResource(
                            R.string.report_duplicates_variant,
                            item.variantLabel ?: stringResource(R.string.report_no_data),
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = stringResource(R.string.report_valuations_code, item.internalCode),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = stringResource(
                            R.string.report_valuations_dates,
                            acquisitionDate,
                            valuationDate,
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    item.valuationSource?.takeIf { it.isNotBlank() }?.let { source ->
                        Text(
                            text = stringResource(R.string.report_priciest_source, source),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Text(
                        text = stringResource(R.string.report_valuations_card_basis),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            IconButton(
                onClick = onToggleExpand,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag(ValuationTags.expand(item.exemplarId)),
            ) {
                Icon(
                    imageVector = if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                    contentDescription = stringResource(
                        if (expanded) {
                            R.string.report_valuations_collapse
                        } else {
                            R.string.report_valuations_expand
                        },
                    ),
                )
            }
        }
    }
}

@Composable
private fun ValuationBar(
    item: ValuationItem,
    maxPositivePercentTenths: Long,
) {
    val fraction = valuationBarFraction(item.percentTenths, maxPositivePercentTenths)
    val description = if (fraction > 0f) {
        stringResource(
            R.string.report_valuations_bar_desc,
            ReportMath.formatSignedPercent(item.percentTenths!!),
        )
    } else {
        stringResource(R.string.report_valuations_bar_desc_none)
    }
    ProgressBar(
        fraction = fraction,
        barHeight = 8.dp,
        modifier = Modifier
            .fillMaxWidth()
            .clearAndSetSemantics { contentDescription = description },
    )
}

@Composable
private fun ValuationExclusionsSection(
    exclusions: List<ValuationItem>,
    expanded: Boolean,
    expandedGroups: Set<ValuationExclusion>,
    onToggleExpanded: () -> Unit,
    onToggleGroup: (ValuationExclusion) -> Unit,
    onOpenExemplar: (String) -> Unit,
) {
    val groups = remember(exclusions) {
        val order = ValuationExclusion.entries
        exclusions.groupBy { it.exclusion }
            .toList()
            .sortedBy { (group, _) ->
                group?.let { order.indexOf(it).takeIf { index -> index >= 0 } ?: Int.MAX_VALUE }
                    ?: Int.MAX_VALUE
            }
    }
    Card(modifier = Modifier.fillMaxWidth()) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clickable(onClick = onToggleExpanded)
                    .testTag(ValuationTags.EXCLUSIONS_TOGGLE)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(
                        R.string.report_valuations_exclusions_header,
                        exclusions.size,
                    ),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f),
                )
                Icon(
                    imageVector = if (expanded) {
                        Icons.Filled.ExpandLess
                    } else {
                        Icons.Filled.ExpandMore
                    },
                    contentDescription = stringResource(
                        if (expanded) {
                            R.string.report_valuations_exclusions_collapse
                        } else {
                            R.string.report_valuations_exclusions_expand
                        },
                    ),
                )
            }
            if (expanded) {
                groups.forEach { (group, items) ->
                    HorizontalDivider()
                    Text(
                        text = stringResource(
                            R.string.report_valuations_exclusion_group,
                            exclusionGroupLabel(group),
                            items.size,
                        ),
                        style = MaterialTheme.typography.titleSmall,
                        modifier = Modifier.padding(
                            start = 12.dp,
                            end = 12.dp,
                            top = 10.dp,
                            bottom = 4.dp,
                        ),
                    )
                    val groupKey = group
                    val groupExpanded = groupKey != null && groupKey in expandedGroups
                    val visible = if (groupExpanded || items.size <= EXCLUSION_GROUP_PREVIEW) {
                        items
                    } else {
                        items.take(EXCLUSION_GROUP_PREVIEW)
                    }
                    visible.forEachIndexed { index, item ->
                        if (index > 0) {
                            HorizontalDivider(modifier = Modifier.padding(start = 12.dp))
                        }
                        ValuationExclusionRow(
                            item = item,
                            onClick = { onOpenExemplar(item.exemplarId) },
                        )
                    }
                    if (groupKey != null && items.size > EXCLUSION_GROUP_PREVIEW) {
                        TextButton(
                            onClick = { onToggleGroup(groupKey) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag(ValuationTags.exclusionGroupToggle(groupKey)),
                        ) {
                            Text(
                                if (groupExpanded) {
                                    stringResource(R.string.report_valuations_see_less)
                                } else {
                                    stringResource(R.string.report_valuations_see_all, items.size)
                                },
                            )
                        }
                    }
                }
                Spacer(Modifier.height(4.dp))
            }
        }
    }
}

@Composable
private fun exclusionGroupLabel(group: ValuationExclusion?): String = when (group) {
    ValuationExclusion.SEM_AVALIACAO ->
        stringResource(R.string.report_valuations_exclusion_no_valuation)
    ValuationExclusion.SEM_AQUISICAO ->
        stringResource(R.string.report_valuations_exclusion_no_acquisition)
    ValuationExclusion.DATAS_INCONSISTENTES ->
        stringResource(R.string.report_valuations_exclusion_dates_group)
    null -> stringResource(R.string.report_no_data)
}

@Composable
private fun ValuationExclusionRow(item: ValuationItem, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .heightIn(min = 48.dp)
            .testTag(ValuationTags.exclusion(item.exemplarId))
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "${item.modelName} · ${item.internalCode}",
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (item.exclusion == ValuationExclusion.DATAS_INCONSISTENTES) {
                Text(
                    text = stringResource(
                        R.string.report_valuations_exclusion_dates,
                        item.acquisitionDate?.formatPtBr() ?: stringResource(R.string.report_no_data),
                        item.valuationDate?.formatPtBr() ?: stringResource(R.string.report_no_data),
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        if (item.isExit) {
            Text(
                text = stringResource(R.string.report_exemplar_exit),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.error,
            )
        }
        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = stringResource(R.string.report_valuations_exclusion_open),
        )
    }
}

@Composable
private fun filterSummary(state: ValuationUiState): String {
    val parts = mutableListOf<String>()
    state.filter.manufacturerId?.let { id ->
        val label = state.options.manufacturers.firstOrNull { it.value == id }?.label ?: id
        parts += "${stringResource(R.string.report_filter_manufacturer)}: $label"
    }
    state.filter.seriesId?.let { id ->
        val label = if (id == CompositionFilter.NO_SERIES) {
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
    if (state.filter.fromDate != null || state.filter.toDate != null) {
        val from = state.filter.fromDate?.formatPtBr()
            ?: stringResource(R.string.report_filter_min_unbounded)
        val to = state.filter.toDate?.formatPtBr()
            ?: stringResource(R.string.report_filter_max_unbounded)
        parts += stringResource(R.string.report_origin_period, "$from a $to")
    }
    if (state.filter.minValueCents != null || state.filter.maxValueCents != null) {
        val min = state.filter.minValueCents?.let { formatMoneyPtBr(it) }
            ?: stringResource(R.string.report_filter_min_unbounded)
        val max = state.filter.maxValueCents?.let { formatMoneyPtBr(it) }
            ?: stringResource(R.string.report_filter_max_unbounded)
        parts += stringResource(R.string.report_filter_value_range_summary, min, max)
    }
    return if (parts.isEmpty()) {
        stringResource(R.string.report_origin_no_filters)
    } else {
        parts.joinToString(" · ")
    }
}
