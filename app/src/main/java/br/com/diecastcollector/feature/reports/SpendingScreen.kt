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
import br.com.diecastcollector.domain.model.SpendingAcquisitionItem
import br.com.diecastcollector.domain.model.SpendingComparison
import br.com.diecastcollector.domain.model.SpendingDrillDownKind
import br.com.diecastcollector.domain.model.SpendingFilter
import br.com.diecastcollector.domain.model.SpendingPeriod
import br.com.diecastcollector.domain.model.SpendingPeriodPreset
import br.com.diecastcollector.feature.catalog.labelRes
import br.com.diecastcollector.ui.components.FilterChip
import br.com.diecastcollector.ui.components.HelpTopBarAction
import br.com.diecastcollector.ui.components.MetricCard
import br.com.diecastcollector.ui.components.SubscreenTopBar
import br.com.diecastcollector.ui.format.formatMoneyPtBr
import br.com.diecastcollector.ui.format.formatYearMonthPtBr

/** Marcas de teste do RF03 (T022). */
internal object SpendingTags {
    const val LIST = "report-spending-list"
    const val EXPORT = "report-spending-export"
    const val CUSTOM_FROM = "report-spending-custom-from"
    const val CUSTOM_TO = "report-spending-custom-to"
    const val DRILLDOWN_BACK = "report-spending-drilldown-back"
    const val WITHOUT_VALUE_TOGGLE = "report-spending-without-toggle"

    fun period(preset: SpendingPeriodPreset): String =
        "report-spending-period-${preset.name}"

    fun group(kind: SpendingDrillDownKind, key: String): String =
        "report-spending-group-${kind.name}-$key"

    fun acquisition(id: String): String = "report-spending-acquisition-$id"

    fun withoutValueItem(id: String): String = "report-spending-without-$id"

    fun filterOption(dimension: String, value: String): String =
        "report-spending-filter-$dimension-$value"

    fun filterHeader(dimension: String): String =
        "report-spending-filter-header-$dimension"

    fun filterShowMore(dimension: String): String =
        "report-spending-filter-more-$dimension"

    fun metric(key: String): String = "report-spending-metric-$key"
}

@Composable
public fun SpendingScreen(
    onBack: () -> Unit,
    onOpenExemplar: (String) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SpendingViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsState()
    SpendingContent(
        state = state,
        onBack = onBack,
        onSelectPreset = viewModel::selectPreset,
        onCustomFromChange = viewModel::updateCustomFrom,
        onCustomToChange = viewModel::updateCustomTo,
        onFilterChange = viewModel::applyFilter,
        onClearFilters = viewModel::clearFilters,
        onMinValueChange = viewModel::updateMinValue,
        onMaxValueChange = viewModel::updateMaxValue,
        onOpenGroup = viewModel::openGroup,
        onCloseGroup = viewModel::closeGroup,
        onToggleWithoutValue = viewModel::toggleWithoutValue,
        onOpenExemplar = onOpenExemplar,
        onRetry = viewModel::retry,
        modifier = modifier,
    )
}

@Composable
internal fun SpendingContent(
    state: SpendingUiState,
    onBack: () -> Unit,
    onSelectPreset: (SpendingPeriodPreset) -> Unit,
    onCustomFromChange: (String) -> Unit,
    onCustomToChange: (String) -> Unit,
    onFilterChange: (SpendingFilter) -> Unit,
    onClearFilters: () -> Unit,
    onMinValueChange: (String) -> Unit,
    onMaxValueChange: (String) -> Unit,
    onOpenGroup: (SpendingDrillDownKind, String) -> Unit,
    onCloseGroup: () -> Unit,
    onToggleWithoutValue: () -> Unit,
    onOpenExemplar: (String) -> Unit,
    modifier: Modifier = Modifier,
    onRetry: () -> Unit = {},
) {
    val exportSpec = spendingExportSpec(state, filterSummary(state), periodLabel(state))
    val export = rememberReportExportController { exportSpec }
    var expandedFilters by rememberSaveable { mutableStateOf(listOf<String>()) }
    val filtersActive = state.filter.isActive ||
        state.period.preset != SpendingPeriodPreset.LAST_30_DAYS ||
        state.period.from != null ||
        state.period.to != null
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
            title = stringResource(R.string.report_spending_title),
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
                    .testTag(SpendingTags.LIST),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item(key = "filters") {
                    FilterSection(
                        state = state,
                        active = filtersActive,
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
                        onMinValueChange = onMinValueChange,
                        onMaxValueChange = onMaxValueChange,
                    )
                }
                item(key = "period") {
                    PeriodSection(
                        state = state,
                        onSelectPreset = onSelectPreset,
                        onCustomFromChange = onCustomFromChange,
                        onCustomToChange = onCustomToChange,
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
                if (state.filteredEmpty) {
                    item(key = "empty") {
                        ReportStateMessage(
                            state = if (state.filter.isActive) {
                                ReportScreenState.EmptyByFilter
                            } else {
                                ReportScreenState.Empty
                            },
                            onClearFilters = clearAll,
                        )
                    }
                } else {
                    item(key = "indicators") {
                        Indicators(state = state)
                    }
                    state.report.comparison?.let { comparison ->
                        item(key = "comparison") {
                            ComparisonSection(comparison = comparison)
                        }
                    }
                    val drillKind = state.drillDownKind
                    val drillKey = state.drillDownKey
                    if (drillKind != null && drillKey != null) {
                        item(key = "drill-header") {
                            DrillDownHeader(state = state, onCloseGroup = onCloseGroup)
                        }
                        items(state.drillDownItems, key = { "drill:${it.exemplarId}" }) { item ->
                            AcquisitionRow(
                                item = item,
                                tag = SpendingTags.acquisition(item.exemplarId),
                                onClick = { onOpenExemplar(item.exemplarId) },
                            )
                        }
                    } else {
                        if (state.report.byMonth.isNotEmpty()) {
                            item(key = "month-title") {
                                ReportSectionTitle(stringResource(R.string.report_spending_month_title))
                            }
                            item(key = "month-chart") {
                                HorizontalBarChart(
                                    bars = state.report.byMonth.map { month ->
                                        ReportBar(
                                            label = formatYearMonthPtBr(month.yearMonth),
                                            value = month.totalCents,
                                            valueText = formatMoneyPtBr(month.totalCents),
                                        )
                                    },
                                )
                            }
                            items(state.report.byMonth, key = { "month:${it.yearMonth}" }) { month ->
                                GroupCard(
                                    tag = SpendingTags.group(
                                        SpendingDrillDownKind.MONTH,
                                        month.yearMonth,
                                    ),
                                    label = formatYearMonthPtBr(month.yearMonth),
                                    valueText = stringResource(
                                        R.string.report_spending_group_value,
                                        formatMoneyPtBr(month.totalCents),
                                        month.purchases,
                                    ),
                                    onClick = {
                                        onOpenGroup(SpendingDrillDownKind.MONTH, month.yearMonth)
                                    },
                                )
                            }
                        }
                        if (state.report.byManufacturer.isNotEmpty()) {
                            item(key = "manufacturer-title") {
                                ReportSectionTitle(
                                    stringResource(R.string.report_spending_manufacturer_title),
                                )
                            }
                            item(key = "manufacturer-chart") {
                                HorizontalBarChart(
                                    bars = state.report.byManufacturer.map { group ->
                                        ReportBar(
                                            label = group.label,
                                            value = group.totalCents,
                                            valueText = formatMoneyPtBr(group.totalCents),
                                        )
                                    },
                                )
                            }
                            items(
                                state.report.byManufacturer,
                                key = { "manufacturer:${it.key}" },
                            ) { group ->
                                GroupCard(
                                    tag = SpendingTags.group(
                                        SpendingDrillDownKind.MANUFACTURER,
                                        group.key,
                                    ),
                                    label = group.label,
                                    valueText = stringResource(
                                        R.string.report_spending_group_value,
                                        formatMoneyPtBr(group.totalCents),
                                        group.purchases,
                                    ),
                                    onClick = {
                                        onOpenGroup(
                                            SpendingDrillDownKind.MANUFACTURER,
                                            group.key,
                                        )
                                    },
                                )
                            }
                        }
                        if (state.report.bySeries.isNotEmpty()) {
                            item(key = "series-title") {
                                ReportSectionTitle(
                                    stringResource(R.string.report_spending_series_title),
                                )
                            }
                            item(key = "series-chart") {
                                HorizontalBarChart(
                                    bars = state.report.bySeries.map { group ->
                                        ReportBar(
                                            label = group.label,
                                            value = group.totalCents,
                                            valueText = formatMoneyPtBr(group.totalCents),
                                        )
                                    },
                                )
                            }
                            items(state.report.bySeries, key = { "series:${it.key}" }) { group ->
                                GroupCard(
                                    tag = SpendingTags.group(
                                        SpendingDrillDownKind.SERIES,
                                        group.key,
                                    ),
                                    label = group.label,
                                    valueText = stringResource(
                                        R.string.report_spending_group_value,
                                        formatMoneyPtBr(group.totalCents),
                                        group.purchases,
                                    ),
                                    onClick = {
                                        onOpenGroup(SpendingDrillDownKind.SERIES, group.key)
                                    },
                                )
                            }
                        }
                    }
                    if (state.report.withoutValue.isNotEmpty()) {
                        item(key = "without-header") {
                            WithoutValueHeader(
                                state = state,
                                onToggleWithoutValue = onToggleWithoutValue,
                            )
                        }
                        if (state.showWithoutValue) {
                            items(
                                state.report.withoutValue,
                                key = { "without:${it.exemplarId}" },
                            ) { item ->
                                WithoutValueRow(
                                    item = item,
                                    tag = SpendingTags.withoutValueItem(item.exemplarId),
                                    onClick = { onOpenExemplar(item.exemplarId) },
                                )
                            }
                        }
                    }
                }
                item(key = "origin") {
                    OriginSection(state = state)
                }
                item(key = "export") {
                    ReportExportPanel(
                        controller = export,
                        enabled = state.canExport,
                        testTag = SpendingTags.EXPORT,
                    )
                }
            }
        }
    }
}

@Composable
private fun OriginSection(state: SpendingUiState) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        ReportOriginNote(
            text = stringResource(R.string.report_spending_period_active, periodLabel(state)),
        )
        ReportOriginNote(
            text = stringResource(
                R.string.report_spending_origin,
                state.report.consideredCount,
                state.report.exitedCount,
                filterSummary(state),
            ),
        )
        ReportOriginNote(text = stringResource(R.string.report_spending_no_other_expenses))
    }
}

@Composable
private fun PeriodSection(
    state: SpendingUiState,
    onSelectPreset: (SpendingPeriodPreset) -> Unit,
    onCustomFromChange: (String) -> Unit,
    onCustomToChange: (String) -> Unit,
) {
    ReportSectionTitle(stringResource(R.string.report_spending_period_selector))
    val columns = if (LocalConfiguration.current.fontScale >= 1.5f) 1 else 2
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SpendingPeriodPreset.entries.chunked(columns).forEach { rowItems ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                rowItems.forEach { preset ->
                    FilterChip(
                        selected = state.period.preset == preset,
                        onClick = { onSelectPreset(preset) },
                        label = { Text(stringResource(preset.labelRes())) },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag(SpendingTags.period(preset)),
                    )
                }
                repeat(columns - rowItems.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
    if (state.period.preset == SpendingPeriodPreset.CUSTOM) {
        OutlinedTextField(
            value = state.customFromText,
            onValueChange = onCustomFromChange,
            label = { Text(stringResource(R.string.report_spending_custom_from)) },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .testTag(SpendingTags.CUSTOM_FROM),
        )
        OutlinedTextField(
            value = state.customToText,
            onValueChange = onCustomToChange,
            label = { Text(stringResource(R.string.report_spending_custom_to)) },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .testTag(SpendingTags.CUSTOM_TO),
        )
    }
}

@Composable
private fun FilterSection(
    state: SpendingUiState,
    active: Boolean,
    expandedSections: List<String>,
    onToggleSection: (String) -> Unit,
    onFilterChange: (SpendingFilter) -> Unit,
    onClearFilters: () -> Unit,
    onMinValueChange: (String) -> Unit,
    onMaxValueChange: (String) -> Unit,
) {
    ReportFilterBar(active = active, onClear = onClearFilters, showClearAlways = true) {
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
                CompositionOption(value, conditionLabel(value))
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
            modifier = Modifier.testTag(SpendingTags.filterHeader("value")),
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
private fun conditionLabel(value: String): String =
    Condition.entries.firstOrNull { it.name == value }
        ?.let { stringResource(it.labelRes()) }
        ?: value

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
        headerTag = SpendingTags.filterHeader(dimension),
        optionTag = { value -> SpendingTags.filterOption(dimension, value) },
        showMoreTag = SpendingTags.filterShowMore(dimension),
    )
}

@Composable
private fun Indicators(state: SpendingUiState) {
    ReportSectionTitle(stringResource(R.string.report_spending_indicators_title))
    val fontScale = LocalConfiguration.current.fontScale
    val columns = if (fontScale >= 1.3f) 1 else 2
    val items = listOf(
        Triple(
            "total",
            stringResource(R.string.report_spending_total),
            formatMoneyPtBr(state.report.totalCents),
        ),
        Triple(
            "purchases",
            stringResource(R.string.report_spending_metric_purchases),
            state.report.purchases.toString(),
        ),
        Triple(
            "without",
            stringResource(R.string.report_spending_without_value_title),
            state.report.withoutValue.size.toString(),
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
                        tag = SpendingTags.metric(key),
                        modifier = Modifier.weight(1f),
                    )
                }
                repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
private fun ComparisonSection(comparison: SpendingComparison) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = stringResource(R.string.report_spending_comparison_title),
                style = MaterialTheme.typography.titleSmall,
            )
            Text(
                stringResource(
                    R.string.report_spending_previous_total,
                    formatMoneyPtBr(comparison.previousTotalCents),
                ),
                style = MaterialTheme.typography.bodyMedium,
            )
            Text(
                stringResource(
                    R.string.report_spending_difference,
                    formatMoneyPtBr(comparison.differenceCents),
                ),
                style = MaterialTheme.typography.bodyMedium,
            )
            val variation = comparison.percentTenths?.let { ReportMath.formatSignedPercent(it) }
                ?: stringResource(R.string.report_comparison_no_base)
            Text(
                stringResource(R.string.report_spending_variation, variation),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
            )
        }
    }
}

@Composable
private fun GroupCard(
    tag: String,
    label: String,
    valueText: String,
    onClick: () -> Unit,
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clickable(onClick = onClick)
            .testTag(tag),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(text = label, style = MaterialTheme.typography.titleMedium)
            Text(text = valueText, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
private fun DrillDownHeader(
    state: SpendingUiState,
    onCloseGroup: () -> Unit,
) {
    ReportSectionTitle(stringResource(R.string.report_spending_drilldown_title))
    state.drillDownLabel?.let { label ->
        Text(text = label, style = MaterialTheme.typography.titleMedium)
    }
    TextButton(
        onClick = onCloseGroup,
        modifier = Modifier
            .heightIn(min = 48.dp)
            .testTag(SpendingTags.DRILLDOWN_BACK),
    ) {
        Text(stringResource(R.string.report_spending_drilldown_back))
    }
}

@Composable
private fun AcquisitionRow(
    item: SpendingAcquisitionItem,
    tag: String,
    onClick: () -> Unit,
) {
    val series = item.seriesName?.takeIf { it.isNotBlank() }
        ?: stringResource(R.string.report_no_series)
    val date = item.acquisitionDate?.formatPtBr() ?: stringResource(R.string.report_no_data)
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clickable(onClick = onClick)
            .testTag(tag),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = "${item.internalCode} · ${item.modelName}",
                style = MaterialTheme.typography.titleSmall,
            )
            Text("${item.manufacturerName} · $series")
            Text(stringResource(R.string.report_spending_acquisition_date, date))
            Text(
                stringResource(
                    R.string.report_spending_acquisition_price,
                    item.priceCents?.let { formatMoneyPtBr(it) }
                        ?: stringResource(R.string.report_no_value),
                ),
            )
            Text(
                stringResource(
                    R.string.report_spending_acquisition_shipping,
                    item.shippingCents?.let { formatMoneyPtBr(it) }
                        ?: stringResource(R.string.report_not_informed),
                ),
            )
            Text(
                stringResource(
                    R.string.report_spending_acquisition_discount,
                    item.discountCents?.let { formatMoneyPtBr(it) }
                        ?: stringResource(R.string.report_not_informed),
                ),
            )
            Text(
                stringResource(
                    R.string.report_spending_acquisition_total,
                    item.totalCents?.let { formatMoneyPtBr(it) }
                        ?: stringResource(R.string.report_no_value),
                ),
                style = MaterialTheme.typography.titleSmall,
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
private fun WithoutValueHeader(
    state: SpendingUiState,
    onToggleWithoutValue: () -> Unit,
) {
    ReportSectionTitle(stringResource(R.string.report_spending_without_value_title))
    Text(
        stringResource(
            R.string.report_spending_without_value_count,
            state.report.withoutValue.size,
        ),
    )
    TextButton(
        onClick = onToggleWithoutValue,
        modifier = Modifier
            .heightIn(min = 48.dp)
            .testTag(SpendingTags.WITHOUT_VALUE_TOGGLE),
    ) {
        Text(
            stringResource(
                if (state.showWithoutValue) {
                    R.string.report_spending_without_value_hide
                } else {
                    R.string.report_spending_without_value_show
                },
            ),
        )
    }
}

@Composable
private fun WithoutValueRow(
    item: SpendingAcquisitionItem,
    tag: String,
    onClick: () -> Unit,
) {
    val date = item.acquisitionDate?.formatPtBr() ?: stringResource(R.string.report_no_data)
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clickable(onClick = onClick)
            .testTag(tag),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = "${item.internalCode} · ${item.modelName}",
                style = MaterialTheme.typography.titleSmall,
            )
            Text(stringResource(R.string.report_spending_acquisition_date, date))
            Text(stringResource(R.string.report_no_value))
        }
    }
}

@Composable
private fun periodLabel(state: SpendingUiState): String {
    val presetLabel = stringResource(state.period.preset.labelRes())
    if (state.period.preset != SpendingPeriodPreset.CUSTOM) return presetLabel
    return "$presetLabel: ${windowText(state.period)}"
}

@Composable
private fun windowText(period: SpendingPeriod): String {
    val from = period.from?.formatPtBr()
    val to = period.to?.formatPtBr()
    return when {
        from == null && to == null -> stringResource(R.string.report_spending_window_all)
        from == null -> stringResource(R.string.report_spending_window_to, to.orEmpty())
        to == null -> stringResource(R.string.report_spending_window_from, from)
        else -> stringResource(R.string.report_spending_window_range, from, to)
    }
}

@Composable
private fun filterSummary(state: SpendingUiState): String {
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
        parts += "${stringResource(R.string.report_filter_condition)}: ${conditionLabel(value)}"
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
private fun spendingExportSpec(
    state: SpendingUiState,
    filters: String,
    period: String,
): ReportExportSpec = ReportExportSpec(
    title = stringResource(R.string.report_spending_title),
    slug = "gastos-por-periodo",
    summaryLines = listOfNotNull(
        stringResource(R.string.report_spending_period_active, period),
        stringResource(
            R.string.report_spending_origin,
            state.report.consideredCount,
            state.report.exitedCount,
            filters,
        ),
        stringResource(R.string.report_spending_total) + ": " +
            formatMoneyPtBr(state.report.totalCents),
        stringResource(R.string.report_spending_purchases, state.report.purchases),
        stringResource(
            R.string.report_spending_without_value_count,
            state.report.withoutValue.size,
        ),
        state.report.comparison?.let { comparison ->
            stringResource(
                R.string.report_spending_previous_total,
                formatMoneyPtBr(comparison.previousTotalCents),
            ) + " · " + stringResource(
                R.string.report_spending_difference,
                formatMoneyPtBr(comparison.differenceCents),
            ) + " · " + stringResource(
                R.string.report_spending_variation,
                comparison.percentTenths?.let { ReportMath.formatSignedPercent(it) }
                    ?: stringResource(R.string.report_comparison_no_base),
            )
        },
        stringResource(R.string.report_spending_no_other_expenses),
    ),
    tables = listOfNotNull(
        state.report.byMonth.takeIf { it.isNotEmpty() }?.let { months ->
            ExportTable(
                name = stringResource(R.string.report_export_table_spending_month),
                headers = listOf(
                    stringResource(R.string.report_export_col_month),
                    stringResource(R.string.report_export_col_total),
                    stringResource(R.string.report_export_col_purchases),
                ),
                rows = months.map { month ->
                    listOf(
                        formatYearMonthPtBr(month.yearMonth),
                        formatMoneyPtBr(month.totalCents),
                        month.purchases.toString(),
                    )
                },
            )
        },
        state.report.byManufacturer.takeIf { it.isNotEmpty() }?.let { groups ->
            ExportTable(
                name = stringResource(R.string.report_export_table_spending_manufacturer),
                headers = listOf(
                    stringResource(R.string.report_export_col_manufacturer),
                    stringResource(R.string.report_export_col_total),
                    stringResource(R.string.report_export_col_purchases),
                ),
                rows = groups.map { group ->
                    listOf(
                        group.label,
                        formatMoneyPtBr(group.totalCents),
                        group.purchases.toString(),
                    )
                },
            )
        },
        state.report.bySeries.takeIf { it.isNotEmpty() }?.let { groups ->
            ExportTable(
                name = stringResource(R.string.report_export_table_spending_series),
                headers = listOf(
                    stringResource(R.string.report_export_col_series),
                    stringResource(R.string.report_export_col_total),
                    stringResource(R.string.report_export_col_purchases),
                ),
                rows = groups.map { group ->
                    listOf(
                        group.label,
                        formatMoneyPtBr(group.totalCents),
                        group.purchases.toString(),
                    )
                },
            )
        },
        state.report.withoutValue.takeIf { it.isNotEmpty() }?.let { items ->
            ExportTable(
                name = stringResource(R.string.report_export_table_spending_without),
                headers = listOf(
                    stringResource(R.string.report_export_col_code),
                    stringResource(R.string.report_export_col_model),
                    stringResource(R.string.report_export_col_acquisition_date),
                ),
                rows = items.map { item ->
                    listOf(
                        item.internalCode,
                        item.modelName,
                        item.acquisitionDate?.formatPtBr()
                            ?: stringResource(R.string.report_no_data),
                    )
                },
            )
        },
    ),
)

@Composable
private fun SpendingPeriodPreset.labelRes(): Int = when (this) {
    SpendingPeriodPreset.LAST_7_DAYS -> R.string.report_spending_period_last_7
    SpendingPeriodPreset.LAST_30_DAYS -> R.string.report_spending_period_last_30
    SpendingPeriodPreset.LAST_90_DAYS -> R.string.report_spending_period_last_90
    SpendingPeriodPreset.LAST_12_MONTHS -> R.string.report_spending_period_last_12
    SpendingPeriodPreset.CURRENT_YEAR -> R.string.report_spending_period_current_year
    SpendingPeriodPreset.PREVIOUS_YEAR -> R.string.report_spending_period_previous_year
    SpendingPeriodPreset.CUSTOM -> R.string.report_spending_period_custom
}
