package br.com.diecastcollector.feature.reports

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FilterList
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import java.text.Normalizer
import androidx.hilt.navigation.compose.hiltViewModel
import br.com.diecastcollector.R
import br.com.diecastcollector.domain.model.CompositionFilter
import br.com.diecastcollector.domain.model.CompositionOption
import br.com.diecastcollector.domain.model.Condition
import br.com.diecastcollector.domain.model.PriceBase
import br.com.diecastcollector.domain.model.PriceRankingFilter
import br.com.diecastcollector.domain.model.PriceRankingItem
import br.com.diecastcollector.domain.model.PriceRankingPendingItem
import br.com.diecastcollector.domain.model.PriceSortOrder
import br.com.diecastcollector.feature.catalog.labelRes
import br.com.diecastcollector.ui.components.ActionEmphasis
import br.com.diecastcollector.ui.components.AppActionButton
import br.com.diecastcollector.ui.components.FilterChip
import br.com.diecastcollector.ui.components.HelpTopBarAction
import br.com.diecastcollector.ui.components.ItemThumbnail
import br.com.diecastcollector.ui.components.MetricCard
import br.com.diecastcollector.ui.components.SubscreenTopBar
import br.com.diecastcollector.ui.format.formatMoneyPtBr

/** Marcas de teste do RF02 (T017) e da spec 028. */
internal object PriceRankingTags {
    const val LIST = "report-priciest-list"
    const val ORDER = "report-priciest-order"
    const val ORIGIN = "report-priciest-origin"
    const val FILTERS_BUTTON = "report-priciest-filters-button"
    const val FILTERS_BADGE = "report-priciest-filters-badge"
    const val FILTER_SHEET = "report-priciest-filters-sheet"
    const val FILTERS_DONE = "report-priciest-filters-done"
    const val SEE_ALL = "report-priciest-see-all"
    const val EXPORT_BAR = "report-priciest-export-bar"
    const val PENDING_SHEET = "report-priciest-pending-sheet"

    fun base(base: PriceBase): String = "report-priciest-base-${base.name}"

    fun order(order: PriceSortOrder): String = "report-priciest-order-${order.name}"

    fun item(id: String): String = "report-priciest-item-$id"

    fun filterOption(dimension: String, value: String): String =
        "report-priciest-filter-$dimension-$value"

    fun filterHeader(dimension: String): String =
        "report-priciest-filter-header-$dimension"

    fun filterShowMore(dimension: String): String =
        "report-priciest-filter-show-more-$dimension"

    fun metric(key: String): String = "report-priciest-metric-$key"

    fun pendingItem(id: String): String = "report-priciest-pending-item-$id"

    fun pendingInput(id: String): String = "report-priciest-pending-input-$id"

    fun pendingSave(id: String): String = "report-priciest-pending-save-$id"

    fun pendingCourtesy(id: String): String = "report-priciest-pending-courtesy-$id"

    fun seeAll(): String = SEE_ALL
}

@Composable
public fun PriceRankingScreen(
    onBack: () -> Unit,
    onOpenExemplar: (String) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: PriceRankingViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsState()
    PriceRankingContent(
        state = state,
        onBack = onBack,
        onSelectBase = viewModel::selectBase,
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
        onPendingSheetOpenChange = viewModel::setPendingSheetOpen,
        onSavePendingValue = viewModel::savePendingValue,
        onMarkPendingCourtesy = viewModel::markPendingCourtesy,
        modifier = modifier,
    )
}

@Composable
internal fun PriceRankingContent(
    state: PriceRankingUiState,
    onBack: () -> Unit,
    onSelectBase: (PriceBase) -> Unit,
    onSelectOrder: (PriceSortOrder) -> Unit,
    onFilterChange: (PriceRankingFilter) -> Unit,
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
    onPendingSheetOpenChange: (Boolean) -> Unit = {},
    onSavePendingValue: (String, String) -> Unit = { _, _ -> },
    onMarkPendingCourtesy: (String) -> Unit = {},
) {
    val exportSpec = priceRankingExportSpec(state, filterSummary(state))
    val export = rememberReportExportController { exportSpec }
    val visibleLimit = reportVisibleLimit(
        state.report.items.size,
        state.visibleCount,
        state.expanded,
    )
    val hasMoreItems = reportHasMore(state.report.items.size, state.visibleCount, state.expanded)
    val canCollapseItems = reportCanCollapse(state.visibleCount, state.expanded)
    var expandedSections by rememberSaveable { mutableStateOf(listOf<String>()) }
    val clearFilters: () -> Unit = {
        expandedSections = emptyList()
        onClearFilters()
    }
    val singleLineTitle = LocalConfiguration.current.fontScale < 1.3f
    Column(
        modifier = modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
        SubscreenTopBar(
            title = stringResource(R.string.report_priciest_title),
            onBack = onBack,
            backContentDescription = stringResource(R.string.report_back),
            titleMaxLines = if (singleLineTitle) 1 else 2,
            fitTitle = true,
        ) {
            Box {
                IconButton(
                    onClick = { onFilterSheetOpenChange(true) },
                    modifier = Modifier.testTag(PriceRankingTags.FILTERS_BUTTON),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.FilterList,
                        contentDescription = stringResource(R.string.report_priciest_filter_icon),
                    )
                }
                if (state.activeFilterCount > 0) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .size(16.dp)
                            .clip(CircleShape)
                            .testTag(PriceRankingTags.FILTERS_BADGE)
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
                        .testTag(PriceRankingTags.LIST),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(20.dp),
                ) {
                    item(key = "indicators") {
                        Indicators(
                            state = state,
                            onOpenPending = { onPendingSheetOpenChange(true) },
                        )
                    }
                    item(key = "base") {
                        BaseSection(state = state, onSelectBase = onSelectBase)
                    }
                    item(key = "order") {
                        OrderSection(state = state, onSelectOrder = onSelectOrder)
                    }
                    state.filterErrorRes?.let { errorRes ->
                        item(key = "filter-error") {
                            Text(
                                text = stringResource(errorRes),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error,
                            )
                        }
                    }
                    if (state.filteredEmpty) {
                        item(key = "empty") {
                            ReportStateMessage(
                                state = if (state.filter.isActive) {
                                    ReportScreenState.EmptyByFilter
                                } else {
                                    ReportScreenState.Empty
                                },
                                onClearFilters = clearFilters,
                            )
                        }
                    } else {
                        if (state.base == PriceBase.ESTIMATED) {
                            item(key = "estimate-note") {
                                Text(
                                    text = stringResource(R.string.valuation_hint),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        item(key = "list-title") {
                            ReportSectionTitle(stringResource(R.string.report_priciest_result_title))
                        }
                        val items = state.report.items.take(visibleLimit)
                        itemsIndexed(items, key = { _, item -> item.exemplarId }) { index, item ->
                            PriceRankingRow(
                                item = item,
                                position = index + 1,
                                base = state.base,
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
                                        .testTag(PriceRankingTags.seeAll()),
                                ) {
                                    Text(
                                        when {
                                            hasMoreItems && state.visibleCount > REPORT_PAGE_SIZE ->
                                                stringResource(
                                                    R.string.report_load_more_remaining,
                                                    state.report.items.size - visibleLimit,
                                                )
                                            hasMoreItems -> stringResource(
                                                R.string.report_priciest_see_all,
                                                state.report.items.size,
                                            )
                                            else -> stringResource(R.string.report_priciest_see_less)
                                        },
                                    )
                                }
                            }
                        }
                    }
                    item(key = "origin") {
                        OriginSection(state = state)
                    }
                }
                PriceRankingExportBar(
                    controller = export,
                    enabled = !state.filteredEmpty && state.error == null,
                )
            }
        }
    }
    if (state.isFilterSheetOpen) {
        PriceRankingFiltersSheet(
            state = state,
            expandedSections = expandedSections,
            onToggleSection = { dimension ->
                expandedSections = if (dimension in expandedSections) {
                    expandedSections - dimension
                } else {
                    expandedSections + dimension
                }
            },
            onFilterChange = onFilterChange,
            onClearFilters = clearFilters,
            onFromDateChange = onFromDateChange,
            onToDateChange = onToDateChange,
            onMinValueChange = onMinValueChange,
            onMaxValueChange = onMaxValueChange,
            onDismiss = { onFilterSheetOpenChange(false) },
        )
    }
    if (state.isPendingSheetOpen) {
        PendenciesModalBottomSheet(
            state = state,
            onDismiss = { onPendingSheetOpenChange(false) },
            onSave = onSavePendingValue,
            onCourtesy = onMarkPendingCourtesy,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PriceRankingFiltersSheet(
    state: PriceRankingUiState,
    expandedSections: List<String>,
    onToggleSection: (String) -> Unit,
    onFilterChange: (PriceRankingFilter) -> Unit,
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
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp)
                .testTag(PriceRankingTags.FILTER_SHEET),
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
                            R.string.report_priciest_filters_count,
                            state.activeFilterCount,
                        ),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            state.filterErrorRes?.let { errorRes ->
                Text(
                    text = stringResource(errorRes),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }
            FilterGroupsContent(
                state = state,
                expandedSections = expandedSections,
                onToggleSection = onToggleSection,
                onFilterChange = onFilterChange,
                onFromDateChange = onFromDateChange,
                onToDateChange = onToDateChange,
                onMinValueChange = onMinValueChange,
                onMaxValueChange = onMaxValueChange,
            )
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
                        .testTag(PriceRankingTags.FILTERS_DONE),
                ) {
                    Text(stringResource(R.string.report_priciest_filters_close))
                }
            }
        }
    }
}

@Composable
private fun FilterGroupsContent(
    state: PriceRankingUiState,
    expandedSections: List<String>,
    onToggleSection: (String) -> Unit,
    onFilterChange: (PriceRankingFilter) -> Unit,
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
    DimensionChips(
        title = stringResource(R.string.report_filter_series),
        options = state.options.series,
        selected = state.filter.seriesId,
        dimension = "series",
        expanded = "series" in expandedSections,
        onToggle = { onToggleSection("series") },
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
        expanded = "scale" in expandedSections,
        onToggle = { onToggleSection("scale") },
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
    DimensionChips(
        title = stringResource(R.string.report_filter_location),
        options = state.options.locations,
        selected = state.filter.locationId,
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
        title = stringResource(R.string.report_priciest_period_title),
        selectedLabel = periodLabel,
        selectedCount = if (periodActive) 1 else 0,
        expanded = "period" in expandedSections,
        onToggle = { onToggleSection("period") },
        modifier = Modifier.testTag(PriceRankingTags.filterHeader("period")),
    )
    if ("period" in expandedSections) {
        OutlinedTextField(
            value = state.fromDateText,
            onValueChange = onFromDateChange,
            label = { Text(stringResource(R.string.report_priciest_from_date)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
            value = state.toDateText,
            onValueChange = onToDateChange,
            label = { Text(stringResource(R.string.report_priciest_to_date)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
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
        title = stringResource(R.string.report_priciest_value_range_title),
        selectedLabel = valueLabel,
        selectedCount = if (valueActive) 1 else 0,
        expanded = "value" in expandedSections,
        onToggle = { onToggleSection("value") },
        modifier = Modifier.testTag(PriceRankingTags.filterHeader("value")),
    )
    if ("value" in expandedSections) {
        OutlinedTextField(
            value = state.minValueText,
            onValueChange = onMinValueChange,
            label = { Text(stringResource(R.string.report_priciest_min_value)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
            value = state.maxValueText,
            onValueChange = onMaxValueChange,
            label = { Text(stringResource(R.string.report_priciest_max_value)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun priceRankingExportSpec(
    state: PriceRankingUiState,
    filters: String,
): ReportExportSpec = ReportExportSpec(
    title = stringResource(R.string.report_priciest_title),
    slug = "colecao-mais-caras",
    summaryLines = listOf(
        priceRankingOriginSummary(state, filters),
        stringResource(R.string.report_priciest_active_base, baseLabelForExport(state.base)),
        if (state.report.withoutBaseValueCount > 0) {
            pluralStringResource(
                if (state.base == PriceBase.ESTIMATED) {
                    R.plurals.report_without_valuation_count
                } else {
                    R.plurals.report_without_purchase_value
                },
                state.report.withoutBaseValueCount,
                state.report.withoutBaseValueCount,
            )
        } else {
            ""
        },
        if (state.base == PriceBase.ESTIMATED) {
            stringResource(R.string.valuation_hint)
        } else {
            ""
        },
    ).filter { it.isNotBlank() },
    tables = listOf(
        ExportTable(
            name = stringResource(R.string.report_export_table_priciest),
            headers = listOf(
                stringResource(R.string.report_export_col_code),
                stringResource(R.string.report_export_col_model),
                stringResource(R.string.report_export_col_manufacturer),
                stringResource(R.string.report_export_col_series),
                stringResource(R.string.report_export_col_variant),
                stringResource(R.string.report_export_col_paid),
                stringResource(R.string.report_export_col_estimated),
                stringResource(R.string.report_export_col_difference),
                stringResource(R.string.report_export_col_reference_date),
                stringResource(R.string.report_export_col_source),
            ),
            rows = state.report.items.map { item ->
                listOf(
                    item.internalCode,
                    item.modelName,
                    item.manufacturerName,
                    item.seriesName ?: stringResource(R.string.report_no_series),
                    item.variantLabel ?: stringResource(R.string.report_no_data),
                    item.paidCents?.let { formatMoneyPtBr(it) }
                        ?: stringResource(R.string.report_no_purchase_value),
                    item.estimatedCents?.let { formatMoneyPtBr(it) }
                        ?: stringResource(R.string.report_no_valuation),
                    item.differenceCents?.let { formatMoneyPtBr(it) }
                        ?: stringResource(R.string.report_no_data),
                    item.referenceDate?.formatPtBr() ?: stringResource(R.string.report_no_data),
                    item.valuationSource.orEmpty(),
                )
            },
        ),
    ),
)

@Composable
private fun baseLabelForExport(base: PriceBase): String = stringResource(
    when (base) {
        PriceBase.ESTIMATED -> R.string.report_priciest_base_estimated
        PriceBase.PAID -> R.string.report_priciest_base_paid
    },
)

@Composable
private fun priceRankingOriginSummary(
    state: PriceRankingUiState,
    filters: String,
): String {
    val considered = pluralStringResource(
        R.plurals.report_priciest_origin_considered,
        state.report.consideredCount,
        state.report.consideredCount,
    )
    val ranking = stringResource(R.string.report_priciest_origin_ranking, state.report.items.size)
    val exits = pluralStringResource(
        R.plurals.report_priciest_origin_exits,
        state.report.exitedCount,
        state.report.exitedCount,
    )
    val filterText = stringResource(R.string.report_origin_filters, filters)
    return "$considered · $ranking · $exits · $filterText"
}

@Composable
private fun OriginSection(state: PriceRankingUiState) {
    Column(
        modifier = Modifier.testTag(PriceRankingTags.ORIGIN),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        ReportOriginNote(text = priceRankingOriginSummary(state, filterSummary(state)))
        ReportOriginNote(text = stringResource(R.string.report_priciest_active_base, baseLabel(state.base)))
    }
}

private data class IndicatorItem(
    val key: String,
    val label: String,
    val value: String,
    val onClick: (() -> Unit)? = null,
    val highlighted: Boolean = false,
    val actionLabel: String? = null,
)

@Composable
private fun Indicators(
    state: PriceRankingUiState,
    onOpenPending: () -> Unit,
) {
    val missingCount = state.report.withoutBaseValueCount
    val missingLabel = stringResource(
        if (state.base == PriceBase.ESTIMATED) {
            R.string.report_no_estimated_value
        } else {
            R.string.report_no_purchase_value
        },
    )
    val items = listOf(
        IndicatorItem(
            key = "considered",
            label = stringResource(R.string.report_priciest_metric_considered),
            value = state.report.consideredCount.toString(),
        ),
        IndicatorItem(
            key = "ranked",
            label = stringResource(R.string.report_priciest_metric_ranked),
            value = state.report.items.size.toString(),
        ),
        IndicatorItem(
            key = "missing",
            label = missingLabel,
            value = missingCount.toString(),
            onClick = if (missingCount > 0) onOpenPending else null,
            highlighted = missingCount > 0,
            actionLabel = if (missingCount > 0) {
                stringResource(R.string.report_priciest_missing_action)
            } else {
                null
            },
        ),
    )
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        ReportSectionTitle(stringResource(R.string.report_priciest_indicators_title))
        if (LocalConfiguration.current.fontScale >= 1.3f) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items.forEach { item ->
                    MetricCard(
                        label = item.label,
                        value = item.value,
                        valueFirst = true,
                        tag = PriceRankingTags.metric(item.key),
                        valueColor = if (item.highlighted) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            Color.Unspecified
                        },
                        onClick = item.onClick,
                        highlighted = item.highlighted,
                        actionLabel = item.actionLabel,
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
                items.forEach { item ->
                    MetricCard(
                        label = item.label,
                        value = item.value,
                        valueFirst = true,
                        tag = PriceRankingTags.metric(item.key),
                        valueColor = if (item.highlighted) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            Color.Unspecified
                        },
                        onClick = item.onClick,
                        highlighted = item.highlighted,
                        actionLabel = item.actionLabel,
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PendenciesModalBottomSheet(
    state: PriceRankingUiState,
    onDismiss: () -> Unit,
    onSave: (String, String) -> Unit,
    onCourtesy: (String) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val title = stringResource(
        if (state.base == PriceBase.ESTIMATED) {
            R.string.report_no_estimated_value
        } else {
            R.string.report_no_purchase_value
        },
    )
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp)
                .testTag(PriceRankingTags.PENDING_SHEET),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.semantics { heading() },
            )
            state.pendingError?.let { error ->
                Text(
                    text = normalizeUtf8(error) ?: error,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }
            val pending = state.report.pendingItems
            if (pending.isEmpty()) {
                Text(
                    text = stringResource(R.string.report_priciest_pending_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 480.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(pending, key = { it.exemplarId }) { item ->
                        PendingExemplarRow(
                            item = item,
                            isSaving = item.exemplarId in state.pendingSavingIds,
                            showCourtesy = state.base == PriceBase.PAID,
                            onSave = onSave,
                            onCourtesy = onCourtesy,
                        )
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
            ) {
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Text(stringResource(R.string.report_priciest_filters_close))
                }
            }
        }
    }
}

@Composable
private fun PendingExemplarRow(
    item: PriceRankingPendingItem,
    isSaving: Boolean,
    showCourtesy: Boolean,
    onSave: (String, String) -> Unit,
    onCourtesy: (String) -> Unit,
) {
    var valueText by rememberSaveable(item.exemplarId) { mutableStateOf("") }
    val model = normalizeUtf8(item.modelName) ?: item.modelName
    val manufacturer = normalizeUtf8(item.manufacturerName) ?: item.manufacturerName
    val code = normalizeUtf8(item.internalCode) ?: item.internalCode
    val location = normalizeUtf8(item.locationName)
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag(PriceRankingTags.pendingItem(item.exemplarId)),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ItemThumbnail(
                    photoPath = item.primaryPhotoPath,
                    contentDescription = stringResource(
                        R.string.report_priciest_photo_desc,
                        code,
                    ),
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = model,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = manufacturer,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = code,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = stringResource(
                            R.string.report_priciest_pending_location,
                            location ?: stringResource(R.string.report_priciest_pending_no_location),
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            OutlinedTextField(
                value = valueText,
                onValueChange = { valueText = it },
                label = { Text(stringResource(R.string.report_priciest_pending_value_label)) },
                singleLine = true,
                enabled = !isSaving,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Decimal,
                    imeAction = ImeAction.Done,
                ),
                keyboardActions = KeyboardActions(
                    onDone = {
                        if (valueText.isNotBlank() && !isSaving) {
                            onSave(item.exemplarId, valueText)
                        }
                    },
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag(PriceRankingTags.pendingInput(item.exemplarId)),
            )
            AppActionButton(
                label = stringResource(R.string.report_priciest_pending_save),
                emphasis = ActionEmphasis.PRIMARY,
                onClick = { onSave(item.exemplarId, valueText) },
                enabled = valueText.isNotBlank() && !isSaving,
                loading = isSaving,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag(PriceRankingTags.pendingSave(item.exemplarId)),
            )
            if (showCourtesy) {
                AppActionButton(
                    label = stringResource(R.string.report_priciest_pending_courtesy),
                    emphasis = ActionEmphasis.SECONDARY,
                    onClick = { onCourtesy(item.exemplarId) },
                    enabled = !isSaving,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag(PriceRankingTags.pendingCourtesy(item.exemplarId)),
                )
            }
        }
    }
}

private fun normalizeUtf8(raw: String?): String? =
    raw?.let { Normalizer.normalize(it, Normalizer.Form.NFC).trim() }?.takeIf { it.isNotEmpty() }

@Composable
private fun BaseSection(
    state: PriceRankingUiState,
    onSelectBase: (PriceBase) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        ReportSectionTitle(stringResource(R.string.report_priciest_base_selector))
        val stacked = LocalConfiguration.current.fontScale >= 1.3f
        if (stacked) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                PriceBase.entries.forEach { base ->
                    FilterChip(
                        selected = state.base == base,
                        onClick = { onSelectBase(base) },
                        label = {
                            Text(
                                text = baseLabel(base),
                                modifier = Modifier.fillMaxWidth(),
                                textAlign = TextAlign.Center,
                            )
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag(PriceRankingTags.base(base)),
                    )
                }
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                PriceBase.entries.forEach { base ->
                    FilterChip(
                        selected = state.base == base,
                        onClick = { onSelectBase(base) },
                        label = {
                            Text(
                                text = baseLabel(base),
                                modifier = Modifier.fillMaxWidth(),
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag(PriceRankingTags.base(base)),
                    )
                }
            }
        }
    }
}

@Composable
private fun OrderSection(
    state: PriceRankingUiState,
    onSelectOrder: (PriceSortOrder) -> Unit,
) {
    Column(
        modifier = Modifier.testTag(PriceRankingTags.ORDER),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        ReportSectionTitle(stringResource(R.string.report_priciest_order_label))
        val stacked = LocalConfiguration.current.fontScale >= 1.3f
        if (stacked) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                PriceSortOrder.entries.forEach { order ->
                    FilterChip(
                        selected = state.order == order,
                        onClick = { onSelectOrder(order) },
                        label = {
                            Text(
                                text = orderLabel(order),
                                modifier = Modifier.fillMaxWidth(),
                                textAlign = TextAlign.Center,
                            )
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag(PriceRankingTags.order(order)),
                    )
                }
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                PriceSortOrder.entries.forEach { order ->
                    FilterChip(
                        selected = state.order == order,
                        onClick = { onSelectOrder(order) },
                        label = {
                            Text(
                                text = orderLabel(order),
                                modifier = Modifier.fillMaxWidth(),
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag(PriceRankingTags.order(order)),
                    )
                }
            }
        }
    }
}

@Composable
private fun orderLabel(order: PriceSortOrder): String = stringResource(
    if (order == PriceSortOrder.DESC) {
        R.string.report_priciest_order_desc
    } else {
        R.string.report_priciest_order_asc
    },
)

@Composable
private fun DimensionChips(
    title: String,
    options: List<CompositionOption>,
    selected: String?,
    dimension: String,
    expanded: Boolean,
    onToggle: () -> Unit,
    onSelect: (String) -> Unit,
) {
    ReportCollapsibleFilterGroup(
        title = title,
        options = options,
        selectedValue = selected,
        expanded = expanded,
        onToggle = onToggle,
        onSelect = onSelect,
        headerTag = PriceRankingTags.filterHeader(dimension),
        optionTag = { value -> PriceRankingTags.filterOption(dimension, value) },
        showMoreTag = PriceRankingTags.filterShowMore(dimension),
    )
}

@Composable
private fun PriceRankingRow(
    item: PriceRankingItem,
    position: Int,
    base: PriceBase,
    onClick: () -> Unit,
) {
    val modelName = normalizeUtf8(item.modelName) ?: item.modelName
    val manufacturerName = normalizeUtf8(item.manufacturerName) ?: item.manufacturerName
    val series = normalizeUtf8(item.seriesName)
        ?: stringResource(R.string.report_no_series)
    val referenceDate = item.referenceDate?.formatPtBr()
        ?: stringResource(R.string.report_no_data)
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clickable(onClick = onClick)
            .testTag(PriceRankingTags.item(item.exemplarId)),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.Top,
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = stringResource(R.string.report_priciest_position, position),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary,
                )
                ItemThumbnail(
                    photoPath = item.primaryPhotoPath,
                    contentDescription = stringResource(
                        R.string.report_priciest_photo_desc,
                        item.internalCode,
                    ),
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = modelName,
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.semantics { heading() },
                )
                Text(
                    text = "$manufacturerName · $series",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = listOfNotNull(
                        item.variantLabel,
                        item.internalCode,
                    ).joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = stringResource(
                        R.string.report_priciest_base_value,
                        baseLabel(base),
                        formatMoneyPtBr(item.baseValueCents),
                    ),
                    style = MaterialTheme.typography.titleSmall,
                )
                Text(
                    text = stringResource(R.string.report_priciest_reference_date, referenceDate),
                    style = MaterialTheme.typography.bodySmall,
                )
                if (base == PriceBase.ESTIMATED) {
                    item.valuationSource?.takeIf { it.isNotBlank() }?.let { source ->
                        Text(
                            text = stringResource(R.string.report_priciest_source, source),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Text(
                    text = stringResource(
                        R.string.report_priciest_paid,
                        item.paidCents?.let { formatMoneyPtBr(it) }
                            ?: stringResource(R.string.report_no_purchase_value),
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                )
                Text(
                    text = stringResource(
                        R.string.report_priciest_estimated,
                        item.estimatedCents?.let { formatMoneyPtBr(it) }
                            ?: stringResource(R.string.report_no_valuation),
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                )
                item.differenceCents?.let { difference ->
                    Text(
                        text = stringResource(
                            R.string.report_priciest_difference,
                            formatMoneyPtBr(difference),
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
                if (item.isExit) {
                    Text(
                        text = stringResource(R.string.report_exemplar_exit),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
        }
    }
}

@Composable
private fun PriceRankingExportBar(
    controller: ReportExportController,
    enabled: Boolean,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag(PriceRankingTags.EXPORT_BAR),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 3.dp,
    ) {
        Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
            ReportExportBottomBar(
                controller = controller,
                enabled = enabled,
            )
        }
    }
}

@Composable
private fun filterSummary(state: PriceRankingUiState): String {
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

@Composable
private fun baseLabel(base: PriceBase): String = stringResource(
    when (base) {
        PriceBase.ESTIMATED -> R.string.report_priciest_base_estimated
        PriceBase.PAID -> R.string.report_priciest_base_paid
    },
)
