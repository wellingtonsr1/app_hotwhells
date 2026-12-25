package br.com.diecastcollector.feature.reports

import androidx.compose.foundation.BorderStroke
import br.com.diecastcollector.ui.components.AppActionButton
import br.com.diecastcollector.ui.components.ActionEmphasis
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.DateRange
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.FilterList
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import br.com.diecastcollector.R
import br.com.diecastcollector.data.importexport.ReportFormat
import br.com.diecastcollector.domain.model.CompositionFilter
import br.com.diecastcollector.domain.model.CompositionOption
import br.com.diecastcollector.domain.model.Condition
import br.com.diecastcollector.domain.model.IsoDate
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
import br.com.diecastcollector.ui.components.ProgressBar
import br.com.diecastcollector.ui.components.SubscreenTopBar
import br.com.diecastcollector.ui.format.formatMoneyPtBr
import br.com.diecastcollector.ui.format.formatYearMonthPtBr

/** Abas dos rankings (RF-06). */
public enum class SpendingTab {
    MONTH,
    MANUFACTURER,
    SERIES,
}

/** Escala visual das barras (RF-06): só apresentação, os valores reais não mudam. */
public enum class BarScaleMode {
    PROPORTIONAL,
    READABLE,
}

/** Marcas de teste do RF03 (T022) e da spec 026. */
internal object SpendingTags {
    const val LIST = "report-spending-list"
    const val EXPORT = "report-spending-export"
    const val EXPORT_BAR = "report-spending-export-bar"
    const val EXPORT_SHEET = "report-spending-export-sheet"
    const val EXPORT_CLOSE = "report-spending-export-close"
    const val EXPORT_CONFIRM = "report-spending-export-confirm"

    fun exportFormat(format: ReportFormat): String =
        "report-spending-export-format-${format.name}"
    const val PERIOD_BUTTON = "report-spending-period-button"
    const val PERIOD_SHEET = "report-spending-period-sheet"
    const val PERIOD_CLOSE = "report-spending-period-close"
    const val PERIOD_APPLY = "report-spending-period-apply"
    const val CUSTOM_FROM = "report-spending-custom-from"
    const val CUSTOM_TO = "report-spending-custom-to"
    const val DRILLDOWN_BACK = "report-spending-drilldown-back"
    const val WITHOUT_VALUE_TOGGLE = "report-spending-without-toggle"
    const val FILTERS_BUTTON = "report-spending-filters-button"
    const val FILTERS_BADGE = "report-spending-filters-badge"
    const val FILTER_SHEET = "report-spending-filters-sheet"
    const val FILTERS_DONE = "report-spending-filters-done"
    const val COMPARISON = "report-spending-comparison-card"
    const val ORIGIN = "report-spending-origin"

    fun group(kind: SpendingDrillDownKind, key: String): String =
        "report-spending-group-${kind.name}-$key"

    fun card(kind: SpendingDrillDownKind, key: String): String =
        "report-spending-card-${kind.name}-$key"

    fun detail(kind: SpendingDrillDownKind, key: String): String =
        "report-spending-detail-${kind.name}-$key"

    fun acquisition(id: String): String = "report-spending-acquisition-$id"

    fun withoutValueItem(id: String): String = "report-spending-without-$id"

    fun filterOption(dimension: String, value: String): String =
        "report-spending-filter-$dimension-$value"

    fun filterHeader(dimension: String): String =
        "report-spending-filter-header-$dimension"

    fun filterShowMore(dimension: String): String =
        "report-spending-filter-more-$dimension"

    fun metric(key: String): String = "report-spending-metric-$key"

    fun tab(tab: SpendingTab): String = "report-spending-tab-${tab.name}"

    fun scale(mode: BarScaleMode): String = "report-spending-scale-${mode.name}"

    fun seeAll(tab: SpendingTab): String = "report-spending-see-all-${tab.name}"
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
        onSelectTab = viewModel::selectTab,
        onSelectScale = viewModel::selectBarScale,
        onToggleExpanded = viewModel::toggleExpanded,
        onSelectDetail = viewModel::toggleDetail,
        onFilterSheetOpenChange = viewModel::setFilterSheetOpen,
        onOpenPeriodSheet = viewModel::openPeriodSheet,
        onApplyPeriod = viewModel::applyCustomPeriod,
        onPeriodSheetOpenChange = viewModel::setPeriodSheetOpen,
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
    onSelectTab: (SpendingTab) -> Unit = {},
    onSelectScale: (BarScaleMode) -> Unit = {},
    onToggleExpanded: (SpendingTab) -> Unit = {},
    onSelectDetail: (SpendingDrillDownKind, String) -> Unit = { _, _ -> },
    onFilterSheetOpenChange: (Boolean) -> Unit = {},
    onOpenPeriodSheet: () -> Unit = {},
    onApplyPeriod: () -> Unit = {},
    onPeriodSheetOpenChange: (Boolean) -> Unit = {},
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
            Box {
                IconButton(
                    onClick = { onFilterSheetOpenChange(true) },
                    modifier = Modifier.testTag(SpendingTags.FILTERS_BUTTON),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.FilterList,
                        contentDescription = stringResource(R.string.report_spending_filter_icon),
                    )
                }
                if (state.activeFilterCount > 0) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .size(16.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary)
                            .testTag(SpendingTags.FILTERS_BADGE),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = state.activeFilterCount.toString(),
                            color = MaterialTheme.colorScheme.onPrimary,
                            style = MaterialTheme.typography.labelSmall,
                        )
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
                        .testTag(SpendingTags.LIST),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    item(key = "period") {
                        PeriodButton(state = state, onClick = onOpenPeriodSheet)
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
                        item(key = "comparison") {
                            ComparisonSection(comparison = state.report.comparison)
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
                            item(key = "tabs") {
                                RankingTabs(
                                    activeTab = state.activeTab,
                                    onSelectTab = onSelectTab,
                                )
                            }
                            item(key = "ranking-scope") {
                                RankingScopeRow(
                                    showNormalizedNote = state.activeTab != SpendingTab.MONTH,
                                    scaleMode = state.barScaleMode,
                                    onSelectScale = onSelectScale,
                                )
                            }
                            val entries = rankingEntries(state, state.activeTab)
                            if (entries.isNotEmpty()) {
                                val visibleLimit = reportVisibleLimit(
                                    entries.size,
                                    state.visibleCount,
                                    legacyExpanded = false,
                                )
                                val visible = entries.take(visibleLimit)
                                val hasMoreEntries = visibleLimit < entries.size
                                val canCollapseEntries = state.visibleCount > REPORT_PAGE_SIZE
                                val maxTotal = entries.maxOfOrNull { it.totalCents } ?: 0L
                                itemsIndexed(
                                    visible,
                                    key = { _, entry -> "rank:${entry.kind.name}:${entry.key}" },
                                ) { _, entry ->
                                    RankingCard(
                                        entry = entry,
                                        maxTotal = maxTotal,
                                        reportTotal = state.report.totalCents,
                                        legible = state.barScaleMode == BarScaleMode.READABLE,
                                        expanded = state.selectedDetailKey ==
                                            detailKey(entry.kind, entry.key),
                                        onToggleDetail = {
                                            onSelectDetail(entry.kind, entry.key)
                                        },
                                        onOpenGroup = { onOpenGroup(entry.kind, entry.key) },
                                    )
                                }
                                if (hasMoreEntries || canCollapseEntries) {
                                    item(key = "see-all") {
                                        TextButton(
                                            onClick = { onToggleExpanded(state.activeTab) },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(min = 48.dp)
                                                .testTag(SpendingTags.seeAll(state.activeTab)),
                                        ) {
                                            Text(
                                                when {
                                                    hasMoreEntries &&
                                                        state.visibleCount > REPORT_PAGE_SIZE ->
                                                        stringResource(
                                                            R.string.report_load_more_remaining,
                                                            entries.size - visibleLimit,
                                                        )
                                                    hasMoreEntries -> stringResource(
                                                        R.string.report_spending_see_all,
                                                        entries.size,
                                                    )
                                                    else -> stringResource(
                                                        R.string.report_spending_see_less,
                                                    )
                                                },
                                            )
                                        }
                                    }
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
                }
                ExportBottomBar(
                    controller = export,
                    enabled = state.canExport,
                )
            }
        }
    }
    if (state.isPeriodSheetOpen) {
        PeriodBottomSheet(
            state = state,
            onCustomFromChange = onCustomFromChange,
            onCustomToChange = onCustomToChange,
            onApply = onApplyPeriod,
            onDismiss = { onPeriodSheetOpenChange(false) },
        )
    }
    if (state.isFilterSheetOpen) {
        FilterBottomSheet(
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
            onDismiss = { onFilterSheetOpenChange(false) },
        )
    }
}

private data class RankingEntry(
    val kind: SpendingDrillDownKind,
    val key: String,
    val label: String,
    val totalCents: Long,
    val purchases: Int,
    val normalized: Boolean,
    val averageTicketCents: Long,
    val originalNames: List<String>,
)

private fun detailKey(kind: SpendingDrillDownKind, key: String): String = "${kind.name}:$key"

private fun rankingEntries(state: SpendingUiState, tab: SpendingTab): List<RankingEntry> {
    val report = state.report
    return when (tab) {
        SpendingTab.MONTH -> report.byMonth.map { month ->
            RankingEntry(
                kind = SpendingDrillDownKind.MONTH,
                key = month.yearMonth,
                label = formatYearMonthPtBr(month.yearMonth),
                totalCents = month.totalCents,
                purchases = month.purchases,
                normalized = false,
                averageTicketCents = month.averageTicketCents,
                originalNames = emptyList(),
            )
        }
        SpendingTab.MANUFACTURER -> report.byManufacturer.map { group ->
            RankingEntry(
                kind = SpendingDrillDownKind.MANUFACTURER,
                key = group.key,
                label = group.label,
                totalCents = group.totalCents,
                purchases = group.purchases,
                normalized = group.normalized,
                averageTicketCents = group.averageTicketCents,
                originalNames = group.members.map { it.manufacturerName }.distinct().sorted(),
            )
        }
        SpendingTab.SERIES -> report.bySeries.map { group ->
            RankingEntry(
                kind = SpendingDrillDownKind.SERIES,
                key = group.key,
                label = group.label,
                totalCents = group.totalCents,
                purchases = group.purchases,
                normalized = group.normalized,
                averageTicketCents = group.averageTicketCents,
                originalNames = group.members.mapNotNull { it.seriesName }.distinct().sorted(),
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FilterBottomSheet(
    state: SpendingUiState,
    active: Boolean,
    expandedSections: List<String>,
    onToggleSection: (String) -> Unit,
    onFilterChange: (SpendingFilter) -> Unit,
    onClearFilters: () -> Unit,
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
                .testTag(SpendingTags.FILTER_SHEET),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            FilterSection(
                state = state,
                active = active,
                expandedSections = expandedSections,
                onToggleSection = onToggleSection,
                onFilterChange = onFilterChange,
                onClearFilters = onClearFilters,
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
            AppActionButton(
                label = stringResource(R.string.report_spending_filters_close),
                emphasis = ActionEmphasis.TERTIARY,
                onClick = onDismiss,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag(SpendingTags.FILTERS_DONE),
            )
        }
    }
}

@Composable
private fun ExportBottomBar(
    controller: ReportExportController,
    enabled: Boolean,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag(SpendingTags.EXPORT_BAR),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 3.dp,
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
        ) {
            ReportExportBottomBar(
                controller = controller,
                enabled = enabled,
                testTag = SpendingTags.EXPORT,
                sheetTestTag = SpendingTags.EXPORT_SHEET,
                closeTag = SpendingTags.EXPORT_CLOSE,
                optionTag = { format -> SpendingTags.exportFormat(format) },
                confirmTag = SpendingTags.EXPORT_CONFIRM,
            )
        }
    }
}

@Composable
private fun RankingTabs(
    activeTab: SpendingTab,
    onSelectTab: (SpendingTab) -> Unit,
) {
    val singleColumn = LocalConfiguration.current.fontScale >= 1.3f
    if (singleColumn) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            SpendingTab.entries.forEach { tab ->
                RankingTabChip(tab, activeTab, onSelectTab, Modifier.fillMaxWidth())
            }
        }
    } else {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            SpendingTab.entries.forEach { tab ->
                RankingTabChip(tab, activeTab, onSelectTab, Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun RankingTabChip(
    tab: SpendingTab,
    activeTab: SpendingTab,
    onSelectTab: (SpendingTab) -> Unit,
    modifier: Modifier,
) {
    FilterChip(
        selected = activeTab == tab,
        onClick = { onSelectTab(tab) },
        label = {
            Text(
                text = stringResource(tab.labelRes()),
                style = MaterialTheme.typography.labelMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        },
        modifier = modifier
            .heightIn(min = 48.dp)
            .testTag(SpendingTags.tab(tab)),
    )
}

@Composable
private fun RankingScopeRow(
    showNormalizedNote: Boolean,
    scaleMode: BarScaleMode,
    onSelectScale: (BarScaleMode) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (showNormalizedNote) {
            Text(
                text = stringResource(R.string.report_spending_normalized_note),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f),
            )
        } else {
            Spacer(modifier = Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            BarScaleMode.entries.forEach { mode ->
                FilterChip(
                    selected = scaleMode == mode,
                    onClick = { onSelectScale(mode) },
                    label = {
                        Text(
                            text = stringResource(mode.labelRes()),
                            maxLines = 1,
                        )
                    },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag(SpendingTags.scale(mode)),
                )
            }
        }
    }
}

@Composable
private fun RankingCard(
    entry: RankingEntry,
    maxTotal: Long,
    reportTotal: Long,
    legible: Boolean,
    expanded: Boolean,
    onToggleDetail: () -> Unit,
    onOpenGroup: () -> Unit,
) {
    val shareText = ReportMath.percentTenths(entry.totalCents, reportTotal)
        ?.let { ReportMath.formatPercent(it) }
        ?: ReportMath.formatPercent(0L)
    Card(modifier = Modifier.fillMaxWidth()) {
        Column {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag(SpendingTags.card(entry.kind, entry.key))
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
                            text = entry.label,
                            style = MaterialTheme.typography.titleSmall,
                            modifier = Modifier.weight(1f, fill = false),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (entry.normalized) {
                            UnifiedBadge()
                        }
                    }
                    Text(
                        text = formatMoneyPtBr(entry.totalCents),
                        style = MaterialTheme.typography.titleSmall,
                    )
                    Icon(
                        imageVector = if (expanded) {
                            Icons.Outlined.ExpandLess
                        } else {
                            Icons.Outlined.ExpandMore
                        },
                        contentDescription = stringResource(R.string.report_spending_details),
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = pluralStringResource(
                            R.plurals.report_spending_purchases_short,
                            entry.purchases,
                            entry.purchases,
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        text = shareText,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                ProgressBar(
                    fraction = reportBarFraction(entry.totalCents, maxTotal, legible),
                    modifier = Modifier.fillMaxWidth(),
                    barHeight = 8.dp,
                )
            }
            if (expanded) {
                HorizontalDivider()
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                        .testTag(SpendingTags.detail(entry.kind, entry.key)),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = stringResource(
                            R.string.report_spending_ticket_average,
                            formatMoneyPtBr(entry.averageTicketCents),
                        ),
                        style = MaterialTheme.typography.bodySmall,
                    )
                    Text(
                        text = stringResource(R.string.report_spending_share, shareText),
                        style = MaterialTheme.typography.bodySmall,
                    )
                    if (entry.normalized && entry.originalNames.size > 1) {
                        Text(
                            text = stringResource(
                                R.string.report_spending_original_names,
                                entry.originalNames.joinToString(" · "),
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    TextButton(
                        onClick = onOpenGroup,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag(SpendingTags.group(entry.kind, entry.key)),
                    ) {
                        Text(stringResource(R.string.report_spending_view_acquisitions))
                    }
                }
            }
        }
    }
}

@Composable
private fun UnifiedBadge() {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant,
        shape = RoundedCornerShape(4.dp),
    ) {
        Text(
            text = stringResource(R.string.report_spending_unified_badge),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp),
        )
    }
}

private fun SpendingTab.labelRes(): Int = when (this) {
    SpendingTab.MONTH -> R.string.report_spending_tab_month
    SpendingTab.MANUFACTURER -> R.string.report_spending_tab_manufacturer
    SpendingTab.SERIES -> R.string.report_spending_tab_series
}

private fun BarScaleMode.labelRes(): Int = when (this) {
    BarScaleMode.PROPORTIONAL -> R.string.report_spending_scale_proportional
    BarScaleMode.READABLE -> R.string.report_spending_scale_legible
}

@Composable
private fun OriginSection(state: SpendingUiState) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(12.dp),
        tonalElevation = 1.dp,
        modifier = Modifier.testTag(SpendingTags.ORIGIN),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            ReportOriginNote(
                text = stringResource(R.string.report_spending_period_active, periodLabel(state)),
            )
            ReportOriginNote(
                text = pluralStringResource(
                    R.plurals.report_spending_origin,
                    state.report.consideredCount,
                    state.report.consideredCount,
                    state.report.exitedCount,
                    filterSummary(state),
                ),
            )
            ReportOriginNote(text = stringResource(R.string.report_spending_no_other_expenses))
        }
    }
}

/** RF-02 (alterado em 2026-12-18): botão «Período» que abre o sheet de «De»/«Até». */
@Composable
private fun PeriodButton(
    state: SpendingUiState,
    onClick: () -> Unit,
) {
    // Mesma cor de secundária do padrão (tinta no rótulo e na borda). O rótulo aqui é
    // composto (título, valor e seta), então não usa o AppActionButton, que aceita um texto.
    OutlinedButton(
        onClick = onClick,
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.onSurface),
        colors = ButtonDefaults.outlinedButtonColors(
            contentColor = MaterialTheme.colorScheme.onSurface,
        ),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .testTag(SpendingTags.PERIOD_BUTTON),
    ) {
        Icon(
            imageVector = Icons.Outlined.DateRange,
            contentDescription = null,
            modifier = Modifier.size(20.dp),
        )
        Spacer(Modifier.size(10.dp))
        Column(
            modifier = Modifier.weight(1f),
            horizontalAlignment = Alignment.Start,
        ) {
            Text(
                text = stringResource(R.string.report_spending_period_selector),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = windowText(state.report.from, state.report.to),
                style = MaterialTheme.typography.bodyLarge,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Icon(
            imageVector = Icons.Outlined.ExpandMore,
            contentDescription = null,
            modifier = Modifier.size(20.dp),
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PeriodBottomSheet(
    state: SpendingUiState,
    onCustomFromChange: (String) -> Unit,
    onCustomToChange: (String) -> Unit,
    onApply: () -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var datePickerField by remember { mutableStateOf<String?>(null) }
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
                .testTag(SpendingTags.PERIOD_SHEET),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.report_spending_period_selector),
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.weight(1f),
                )
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag(SpendingTags.PERIOD_CLOSE),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = stringResource(R.string.report_back),
                    )
                }
            }
            Text(
                text = stringResource(R.string.report_spending_period_hint),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            OutlinedTextField(
                value = state.customFromText,
                onValueChange = { onCustomFromChange(formatDateMask(it)) },
                label = { Text(stringResource(R.string.report_spending_custom_from)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                trailingIcon = {
                    IconButton(onClick = { datePickerField = "from" }) {
                        Icon(Icons.Outlined.DateRange, contentDescription = null)
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag(SpendingTags.CUSTOM_FROM),
            )
            OutlinedTextField(
                value = state.customToText,
                onValueChange = { onCustomToChange(formatDateMask(it)) },
                label = { Text(stringResource(R.string.report_spending_custom_to)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                trailingIcon = {
                    IconButton(onClick = { datePickerField = "to" }) {
                        Icon(Icons.Outlined.DateRange, contentDescription = null)
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag(SpendingTags.CUSTOM_TO),
            )
            state.filterErrorRes?.let { errorRes ->
                Text(
                    text = stringResource(errorRes),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }
            AppActionButton(
                label = stringResource(R.string.report_spending_period_apply),
                emphasis = ActionEmphasis.PRIMARY,
                onClick = onApply,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag(SpendingTags.PERIOD_APPLY),
            )
        }
    }

    datePickerField?.let { field ->
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = parseDateMillis(
                if (field == "from") state.customFromText else state.customToText,
            ),
        )
        DatePickerDialog(
            onDismissRequest = { datePickerField = null },
            confirmButton = {
                TextButton(onClick = {
                    pickerState.selectedDateMillis?.let { millis ->
                        val text = millisToPtBr(millis)
                        if (field == "from") {
                            onCustomFromChange(text)
                        } else {
                            onCustomToChange(text)
                        }
                    }
                    datePickerField = null
                }) {
                    Text(stringResource(R.string.common_ok))
                }
            },
            dismissButton = {
                TextButton(onClick = { datePickerField = null }) {
                    Text(stringResource(R.string.common_cancel))
                }
            },
        ) {
            DatePicker(
                state = pickerState,
                title = null,
                headline = null,
                showModeToggle = false,
            )
        }
    }
}

private fun parseDateMillis(value: String): Long? {
    val date = IsoDate.parsePtBrOrNull(value)?.value ?: return null
    return date.atStartOfDay(java.time.ZoneOffset.UTC).toInstant().toEpochMilli()
}

private fun millisToPtBr(millis: Long): String {
    val date = java.time.Instant.ofEpochMilli(millis)
        .atZone(java.time.ZoneOffset.UTC)
        .toLocalDate()
    return "%02d/%02d/%04d".format(date.dayOfMonth, date.monthValue, date.year)
}

private fun formatDateMask(value: String): String {
    val digits = value.filter { it.isDigit() }.take(8)
    return buildString {
        digits.forEachIndexed { index, char ->
            if (index == 2 || index == 4) append('/')
            append(char)
        }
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
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = stringResource(R.string.report_spending_indicators_title),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f),
            )
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant,
                shape = RoundedCornerShape(50),
                modifier = Modifier.testTag(SpendingTags.metric("without")),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary),
                    )
                    Text(
                        text = stringResource(
                            R.string.report_spending_without_value_count,
                            state.report.withoutValue.size,
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        val fontScale = LocalConfiguration.current.fontScale
        val singleColumn = fontScale >= 1.3f
        if (singleColumn) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SummaryTotalCard(state, Modifier.fillMaxWidth())
                SummaryPurchasesCard(state, Modifier.fillMaxWidth())
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                SummaryTotalCard(state, Modifier.weight(1f))
                SummaryPurchasesCard(state, Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun SummaryTotalCard(state: SpendingUiState, modifier: Modifier) {
    MetricCard(
        label = stringResource(R.string.report_spending_total),
        value = formatMoneyPtBr(state.report.totalCents),
        valueFirst = true,
        tag = SpendingTags.metric("total"),
        modifier = modifier,
    )
}

@Composable
private fun SummaryPurchasesCard(state: SpendingUiState, modifier: Modifier) {
    MetricCard(
        label = stringResource(R.string.report_spending_metric_purchases),
        value = state.report.purchases.toString(),
        valueFirst = true,
        tag = SpendingTags.metric("purchases"),
        modifier = modifier,
    )
}

@Composable
private fun ComparisonSection(comparison: SpendingComparison?) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag(SpendingTags.COMPARISON),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = stringResource(R.string.report_spending_comparison_title),
                style = MaterialTheme.typography.titleSmall,
            )
            if (comparison != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.report_spending_comparison_previous),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = formatMoneyPtBr(comparison.previousTotalCents),
                            style = MaterialTheme.typography.titleMedium,
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.report_spending_comparison_difference),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = formatMoneyPtBr(comparison.differenceCents),
                            style = MaterialTheme.typography.titleMedium,
                        )
                    }
                }
                val variation = comparison.percentTenths?.let { ReportMath.formatSignedPercent(it) }
                if (variation != null) {
                    Text(
                        text = stringResource(R.string.report_spending_variation, variation),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                    )
                } else {
                    NoBaseComparisonPill()
                }
            } else {
                NoBaseComparisonPill()
            }
        }
    }
}

@Composable
private fun NoBaseComparisonPill() {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant,
        shape = RoundedCornerShape(50),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(
                imageVector = Icons.Outlined.Info,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = stringResource(R.string.report_spending_no_base_note),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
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
private fun periodLabel(state: SpendingUiState): String =
    windowText(state.report.from, state.report.to)

@Composable
private fun windowText(fromDate: IsoDate?, toDate: IsoDate?): String {
    val from = fromDate?.formatPtBr()
    val to = toDate?.formatPtBr()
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
        pluralStringResource(
            R.plurals.report_spending_origin,
            state.report.consideredCount,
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

