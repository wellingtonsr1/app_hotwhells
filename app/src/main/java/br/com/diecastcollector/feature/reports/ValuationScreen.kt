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
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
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
import androidx.compose.ui.res.stringResource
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
import br.com.diecastcollector.domain.model.ValuationSortOrder
import br.com.diecastcollector.feature.catalog.labelRes
import br.com.diecastcollector.ui.components.FlowChipGroup
import br.com.diecastcollector.ui.components.HelpTopBarAction
import br.com.diecastcollector.ui.components.ItemThumbnail
import br.com.diecastcollector.ui.components.MetricCard
import br.com.diecastcollector.ui.components.SubscreenTopBar
import br.com.diecastcollector.ui.format.formatMoneyPtBr

/** Marcas de teste do RF05 (T030). */
internal object ValuationTags {
    const val LIST = "report-valuations-list"
    const val EXPORT = "report-valuations-export"

    fun order(order: ValuationSortOrder): String = "report-valuations-order-${order.name}"

    fun item(id: String): String = "report-valuations-item-$id"

    fun filterOption(dimension: String, value: String): String =
        "report-valuations-filter-$dimension-$value"

    fun filterHeader(dimension: String): String =
        "report-valuations-filter-header-$dimension"

    fun filterShowMore(dimension: String): String =
        "report-valuations-filter-more-$dimension"

    fun metric(key: String): String = "report-valuations-metric-$key"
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
) {
    val exportSpec = valuationExportSpec(state, filterSummary(state))
    val export = rememberReportExportController { exportSpec }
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
            title = stringResource(R.string.report_valuations_title),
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
                    .testTag(ValuationTags.LIST),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item(key = "filters") {
                    ValuationFilterSection(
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
                    )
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
                item(key = "indicators") {
                    ValuationIndicators(report = state.report)
                }
                item(key = "order") {
                    ValuationOrderSection(state = state, onSelectOrder = onSelectOrder)
                }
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
                    if (state.report.items.isNotEmpty()) {
                        item(key = "ranking-title") {
                            ReportSectionTitle(stringResource(R.string.report_valuations_result_title))
                        }
                        items(state.report.items, key = { it.exemplarId }) { item ->
                            ValuationRow(item = item, onClick = { onOpenExemplar(item.exemplarId) })
                        }
                    }
                    if (state.report.exclusions.isNotEmpty()) {
                        item(key = "exclusions-title") {
                            ReportSectionTitle(stringResource(R.string.report_valuations_exclusions_title))
                        }
                        items(state.report.exclusions, key = { "ex-${it.exemplarId}" }) { item ->
                            ValuationExclusionRow(item = item)
                        }
                    }
                }
                item(key = "origin") {
                    OriginSection(state = state)
                }
                item(key = "export") {
                    ReportExportBottomBar(
                        controller = export,
                        enabled = !state.filteredEmpty && state.error == null,
                        testTag = ValuationTags.EXPORT,
                    )
                }
            }
        }
    }
}

@Composable
private fun valuationExportSpec(
    state: ValuationUiState,
    filters: String,
): ReportExportSpec = ReportExportSpec(
    title = stringResource(R.string.report_valuations_title),
    slug = "modelos-mais-valorizados",
    summaryLines = listOf(
        stringResource(
            R.string.report_valuations_origin,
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
            text = stringResource(
                R.string.report_valuations_origin,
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
private fun ValuationIndicators(report: br.com.diecastcollector.domain.model.ValuationReport) {
    ReportSectionTitle(stringResource(R.string.report_valuations_indicators_title))
    val fontScale = LocalConfiguration.current.fontScale
    val columns = if (fontScale >= 1.3f) 1 else 2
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
                        tag = ValuationTags.metric(key),
                        modifier = Modifier.weight(1f),
                    )
                }
                repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
private fun ValuationOrderSection(
    state: ValuationUiState,
    onSelectOrder: (ValuationSortOrder) -> Unit,
) {
    Text(
        text = stringResource(R.string.report_valuations_order_label),
        style = MaterialTheme.typography.labelLarge,
    )
    FlowChipGroup {
        ValuationSortOrder.entries.forEach { order ->
            FilterChip(
                selected = state.order == order,
                onClick = { onSelectOrder(order) },
                label = {
                    Text(
                        stringResource(
                            when (order) {
                                ValuationSortOrder.PERCENT -> R.string.report_valuations_order_percent
                                ValuationSortOrder.ABSOLUTE -> R.string.report_valuations_order_absolute
                            },
                        ),
                    )
                },
                modifier = Modifier.testTag(ValuationTags.order(order)),
            )
        }
    }
}

@Composable
private fun ValuationFilterSection(
    state: ValuationUiState,
    expandedSections: List<String>,
    onToggleSection: (String) -> Unit,
    onFilterChange: (ValuationFilter) -> Unit,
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
private fun ValuationRow(item: ValuationItem, onClick: () -> Unit) {
    val series = item.seriesName?.takeIf { it.isNotBlank() }
        ?: stringResource(R.string.report_no_series)
    val acquisitionDate = item.acquisitionDate?.formatPtBr()
        ?: stringResource(R.string.report_no_data)
    val valuationDate = item.valuationDate?.formatPtBr()
        ?: stringResource(R.string.report_no_data)
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clickable(onClick = onClick)
            .testTag(ValuationTags.item(item.exemplarId)),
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
                    R.string.report_valuations_photo_desc,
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
                    text = listOfNotNull(item.variantLabel, item.internalCode).joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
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
                Text(
                    text = stringResource(R.string.report_valuations_dates, acquisitionDate, valuationDate),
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
private fun ValuationExclusionRow(item: ValuationItem) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = "${item.modelName} · ${item.internalCode}",
                style = MaterialTheme.typography.titleSmall,
            )
            val reason = when (item.exclusion) {
                ValuationExclusion.SEM_AVALIACAO ->
                    stringResource(R.string.report_valuations_exclusion_no_valuation)
                ValuationExclusion.SEM_AQUISICAO ->
                    stringResource(R.string.report_valuations_exclusion_no_acquisition)
                ValuationExclusion.DATAS_INCONSISTENTES -> stringResource(
                    R.string.report_valuations_exclusion_dates,
                    item.acquisitionDate?.formatPtBr() ?: stringResource(R.string.report_no_data),
                    item.valuationDate?.formatPtBr() ?: stringResource(R.string.report_no_data),
                )
                null -> stringResource(R.string.report_no_data)
            }
            Text(
                text = reason,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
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
