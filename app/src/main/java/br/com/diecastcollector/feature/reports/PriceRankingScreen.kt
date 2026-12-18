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
import androidx.compose.material3.OutlinedTextField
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
import br.com.diecastcollector.domain.model.CompositionFilter
import br.com.diecastcollector.domain.model.CompositionOption
import br.com.diecastcollector.domain.model.Condition
import br.com.diecastcollector.domain.model.PriceBase
import br.com.diecastcollector.domain.model.PriceRankingFilter
import br.com.diecastcollector.domain.model.PriceRankingItem
import br.com.diecastcollector.domain.model.PriceSortOrder
import br.com.diecastcollector.feature.catalog.labelRes
import br.com.diecastcollector.ui.components.FilterChip
import br.com.diecastcollector.ui.components.FlowChipGroup
import br.com.diecastcollector.ui.components.HelpTopBarAction
import br.com.diecastcollector.ui.components.ItemThumbnail
import br.com.diecastcollector.ui.components.MetricCard
import br.com.diecastcollector.ui.components.SubscreenTopBar
import br.com.diecastcollector.ui.format.formatMoneyPtBr

/** Marcas de teste do RF02 (T017). */
internal object PriceRankingTags {
    const val LIST = "report-priciest-list"
    const val ORDER = "report-priciest-order"
    const val ORIGIN = "report-priciest-origin"

    fun base(base: PriceBase): String = "report-priciest-base-${base.name}"

    fun item(id: String): String = "report-priciest-item-$id"

    fun filterOption(dimension: String, value: String): String =
        "report-priciest-filter-$dimension-$value"

    fun filterHeader(dimension: String): String =
        "report-priciest-filter-header-$dimension"

    fun filterShowMore(dimension: String): String =
        "report-priciest-filter-show-more-$dimension"

    fun metric(key: String): String = "report-priciest-metric-$key"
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
        onToggleOrder = viewModel::toggleOrder,
        onFilterChange = viewModel::applyFilter,
        onClearFilters = viewModel::clearFilters,
        onFromDateChange = viewModel::updateFromDate,
        onToDateChange = viewModel::updateToDate,
        onMinValueChange = viewModel::updateMinValue,
        onMaxValueChange = viewModel::updateMaxValue,
        onOpenExemplar = onOpenExemplar,
        onRetry = viewModel::retry,
        modifier = modifier,
    )
}

@Composable
internal fun PriceRankingContent(
    state: PriceRankingUiState,
    onBack: () -> Unit,
    onSelectBase: (PriceBase) -> Unit,
    onToggleOrder: () -> Unit,
    onFilterChange: (PriceRankingFilter) -> Unit,
    onClearFilters: () -> Unit,
    onFromDateChange: (String) -> Unit,
    onToDateChange: (String) -> Unit,
    onMinValueChange: (String) -> Unit,
    onMaxValueChange: (String) -> Unit,
    onOpenExemplar: (String) -> Unit,
    modifier: Modifier = Modifier,
    onRetry: () -> Unit = {},
) {
    val exportSpec = priceRankingExportSpec(state, filterSummary(state))
    val export = rememberReportExportController { exportSpec }
    var expandedSections by rememberSaveable { mutableStateOf(listOf<String>()) }
    val clearFilters: () -> Unit = {
        expandedSections = emptyList()
        onClearFilters()
    }
    Column(
        modifier = modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
        SubscreenTopBar(
            title = stringResource(R.string.report_priciest_title),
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
                    .testTag(PriceRankingTags.LIST),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item(key = "filters") {
                    FilterSection(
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
                    )
                }
                item(key = "indicators") {
                    Indicators(state = state)
                }
                item(key = "base") {
                    BaseSection(state = state, onSelectBase = onSelectBase)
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
                item(key = "order") {
                    OrderSection(state = state, onToggleOrder = onToggleOrder)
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
                    if (state.report.withoutBaseValueCount > 0) {
                        item(key = "missing-note") {
                            val noteRes = if (state.base == PriceBase.ESTIMATED) {
                                R.plurals.report_without_valuation_count
                            } else {
                                R.plurals.report_without_purchase_value
                            }
                            Text(
                                text = pluralStringResource(
                                    noteRes,
                                    state.report.withoutBaseValueCount,
                                    state.report.withoutBaseValueCount,
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    item(key = "list-title") {
                        ReportSectionTitle(stringResource(R.string.report_priciest_result_title))
                    }
                    items(state.report.items, key = { it.exemplarId }) { item ->
                        PriceRankingRow(
                            item = item,
                            base = state.base,
                            onClick = { onOpenExemplar(item.exemplarId) },
                        )
                    }
                }
                item(key = "origin") {
                    OriginSection(state = state)
                }
                item(key = "export") {
                    ReportExportBottomBar(
                        controller = export,
                        enabled = !state.filteredEmpty && state.error == null,
                    )
                }
            }
        }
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

@Composable
private fun Indicators(state: PriceRankingUiState) {
    ReportSectionTitle(stringResource(R.string.report_priciest_indicators_title))
    val fontScale = LocalConfiguration.current.fontScale
    val columns = if (fontScale >= 1.3f) 1 else 2
    val missingLabel = stringResource(
        if (state.base == PriceBase.ESTIMATED) {
            R.string.report_no_valuation
        } else {
            R.string.report_no_purchase_value
        },
    )
    val items = listOf(
        Triple(
            "considered",
            stringResource(R.string.report_priciest_metric_considered),
            state.report.consideredCount.toString(),
        ),
        Triple(
            "ranked",
            stringResource(R.string.report_priciest_metric_ranked),
            state.report.items.size.toString(),
        ),
        Triple(
            "missing",
            missingLabel,
            state.report.withoutBaseValueCount.toString(),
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
                        tag = PriceRankingTags.metric(key),
                        modifier = Modifier.weight(1f),
                    )
                }
                repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
private fun BaseSection(
    state: PriceRankingUiState,
    onSelectBase: (PriceBase) -> Unit,
) {
    ReportSectionTitle(stringResource(R.string.report_priciest_base_selector))
    val columns = if (LocalConfiguration.current.fontScale >= 1.5f) 1 else 2
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        PriceBase.entries.chunked(columns).forEach { rowItems ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                rowItems.forEach { base ->
                    FilterChip(
                        selected = state.base == base,
                        onClick = { onSelectBase(base) },
                        label = { Text(baseLabel(base)) },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag(PriceRankingTags.base(base)),
                    )
                }
                repeat(columns - rowItems.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
private fun OrderSection(
    state: PriceRankingUiState,
    onToggleOrder: () -> Unit,
) {
    Text(
        text = stringResource(R.string.report_priciest_order_label),
        style = MaterialTheme.typography.labelLarge,
    )
    TextButton(
        onClick = onToggleOrder,
        modifier = Modifier
            .heightIn(min = 48.dp)
            .testTag(PriceRankingTags.ORDER),
    ) {
        Text(
            stringResource(
                if (state.order == PriceSortOrder.DESC) {
                    R.string.report_priciest_order_desc
                } else {
                    R.string.report_priciest_order_asc
                },
            ),
        )
    }
}

@Composable
private fun FilterSection(
    state: PriceRankingUiState,
    expandedSections: List<String>,
    onToggleSection: (String) -> Unit,
    onFilterChange: (PriceRankingFilter) -> Unit,
    onClearFilters: () -> Unit,
    onFromDateChange: (String) -> Unit,
    onToDateChange: (String) -> Unit,
    onMinValueChange: (String) -> Unit,
    onMaxValueChange: (String) -> Unit,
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
}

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
    base: PriceBase,
    onClick: () -> Unit,
) {
    val series = item.seriesName?.takeIf { it.isNotBlank() }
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
            ItemThumbnail(
                photoPath = item.primaryPhotoPath,
                contentDescription = stringResource(
                    R.string.report_priciest_photo_desc,
                    item.internalCode,
                ),
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = item.modelName,
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(
                    text = "${item.manufacturerName} · $series",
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
