package br.com.diecastcollector.feature.reports

import androidx.compose.foundation.clickable
import br.com.diecastcollector.ui.components.ActionEmphasis
import br.com.diecastcollector.ui.components.AppActionButton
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.outlined.FilterList
import androidx.compose.material3.Card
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
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import br.com.diecastcollector.R
import br.com.diecastcollector.domain.model.CollectionItemStatus
import br.com.diecastcollector.domain.model.CollectionReportStatus
import br.com.diecastcollector.domain.model.CompletionCollection
import br.com.diecastcollector.domain.model.CompletionSeries
import br.com.diecastcollector.domain.model.CompletionSortOrder
import br.com.diecastcollector.ui.components.FilterChip
import br.com.diecastcollector.ui.components.FlowChipGroup
import br.com.diecastcollector.ui.components.HelpTopBarAction
import br.com.diecastcollector.ui.components.HorizontalScrollHintBox
import br.com.diecastcollector.ui.components.LocalWindowSizeClass
import br.com.diecastcollector.ui.components.MetricCard
import br.com.diecastcollector.ui.components.ProgressBar
import br.com.diecastcollector.ui.components.SubscreenTopBar
import br.com.diecastcollector.ui.components.isMediumOrWider

/** Marcas de teste do RF06, preservadas e ampliadas na 031. */
internal object CompletionTags {
    const val LIST = "report-completion-list"
    const val EXPORT = "report-completion-export"
    const val EXPORT_BAR = "report-completion-export-bar"
    const val FILTERS_BUTTON = "report-completion-filters-button"
    const val FILTERS_BADGE = "report-completion-filters-badge"
    const val FILTER_SHEET = "report-completion-filters-sheet"
    const val FILTERS_DONE = "report-completion-filters-done"
    const val OVERALL = "report-completion-overall"
    const val OVERALL_PERCENT = "report-completion-overall-percent"
    const val SERIES_TOGGLE = "report-completion-series-toggle"

    fun filter(status: CollectionReportStatus?): String =
        "report-completion-filter-${status?.name ?: "ALL"}"

    fun order(order: CompletionSortOrder): String = "report-completion-order-${order.name}"

    fun collection(id: String): String = "report-completion-collection-$id"

    fun openCollection(id: String): String = "report-completion-open-$id"

    fun expand(id: String): String = "report-completion-expand-$id"

    fun metric(key: String): String = "report-completion-metric-$key"
}

/**
 * Completude geral (spec 031): soma de exemplares adquiridos ÷ soma de exemplares
 * esperados das coleções com situação «Completa» ou «Incompleta» (exclui «Sem definição»
 * e «Dados insuficientes»), inteiro para baixo. `null` quando não há base (`known ≤ 0`).
 * Nunca é média simples de percentuais; o domínio não muda.
 */
internal fun completionOverallPercent(collections: List<CompletionCollection>): Int? {
    val counted = collections.filter {
        it.status == CollectionReportStatus.COMPLETA ||
            it.status == CollectionReportStatus.INCOMPLETA
    }
    val known = counted.sumOf { it.known.toLong() }
    if (known <= 0L) return null
    val owned = counted.sumOf { it.owned.toLong() }
    return ((owned * 100L) / known).toInt().coerceIn(0, 100)
}

/** Fração da barra: percentual real ÷ 100; `null` (não calculável) não desenha barra. */
internal fun completionBarFraction(percent: Int?): Float =
    percent?.let { (it / 100f).coerceIn(0f, 1f) } ?: 0f

/** Descrição acessível da barra de completude do cartão. */
internal fun completionBarDescription(
    name: String,
    statusLabel: String,
    percent: Int?,
    owned: Int,
    known: Int,
): String = if (percent == null) {
    "$name, $statusLabel, completude não calculável"
} else {
    "$name, $statusLabel, $percent% de completude, $owned de $known exemplares"
}

@Composable
public fun CompletionScreen(
    onBack: () -> Unit,
    onOpenCollection: (String) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: CompletionViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsState()
    CompletionContent(
        state = state,
        onBack = onBack,
        onSelectStatus = viewModel::selectStatusFilter,
        onClearFilters = viewModel::clearFilters,
        onSelectOrder = viewModel::selectOrder,
        onOpenCollection = onOpenCollection,
        modifier = modifier,
        onRetry = viewModel::retry,
        onFilterSheetOpenChange = viewModel::setFilterSheetOpen,
        onToggleCollectionExpanded = viewModel::toggleCollectionExpanded,
        onSeriesExpandedChange = viewModel::setSeriesExpanded,
    )
}

@Composable
internal fun CompletionContent(
    state: CompletionUiState,
    onBack: () -> Unit,
    onSelectStatus: (CollectionReportStatus?) -> Unit,
    onClearFilters: () -> Unit,
    onSelectOrder: (CompletionSortOrder) -> Unit,
    onOpenCollection: (String) -> Unit,
    modifier: Modifier = Modifier,
    onRetry: () -> Unit = {},
    onFilterSheetOpenChange: (Boolean) -> Unit = {},
    onToggleCollectionExpanded: (String) -> Unit = {},
    onSeriesExpandedChange: (Boolean) -> Unit = {},
) {
    val exportSpec = completionExportSpec(state, filterSummary(state))
    val export = rememberReportExportController { exportSpec }
    // Título curto no cabeçalho; o nome completo fica na lista de relatórios e na exportação.
    val titleMaxLines = 1
    Column(
        modifier = modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
        SubscreenTopBar(
            title = stringResource(R.string.report_completion_header_title),
            onBack = onBack,
            backContentDescription = stringResource(R.string.report_back),
            titleMaxLines = titleMaxLines,
            fitTitle = true,
        ) {
            CompletionFilterTopBarAction(
                activeFilterCount = state.activeFilterCount,
                onClick = { onFilterSheetOpenChange(true) },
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
            state.sourceIsEmpty -> Column(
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
                            .testTag(CompletionTags.LIST),
                        state = rememberLazyListState(),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        if (state.filteredEmpty) {
                            item(key = "empty") {
                                if (state.filterActive) {
                                    ReportStateMessage(
                                        state = ReportScreenState.EmptyByFilter,
                                        onClearFilters = onClearFilters,
                                    )
                                } else {
                                    Text(
                                        text = stringResource(R.string.report_completion_empty),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        } else {
                            item(key = "indicators") {
                                CompletionIndicators(state = state)
                            }
                            item(key = "order") {
                                CompletionOrderSection(state = state, onSelectOrder = onSelectOrder)
                            }
                            items(
                                state.report.collections,
                                key = { it.collectionId },
                            ) { collection ->
                                CompletionCollectionCard(
                                    collection = collection,
                                    expanded = collection.collectionId in state.expandedCollections,
                                    onToggleExpanded = {
                                        onToggleCollectionExpanded(collection.collectionId)
                                    },
                                    onOpenCollection = onOpenCollection,
                                )
                            }
                            if (state.report.seriesWithoutDefinition.isNotEmpty()) {
                                item(key = "series") {
                                    CompletionSeriesSection(
                                        series = state.report.seriesWithoutDefinition,
                                        expanded = state.seriesExpanded,
                                        onToggle = { onSeriesExpandedChange(!state.seriesExpanded) },
                                    )
                                }
                            }
                        }
                        item(key = "origin") {
                            OriginSection(state = state)
                        }
                    }
                }
                CompletionExportBar(
                    controller = export,
                    enabled = !state.filteredEmpty && state.error == null,
                )
            }
        }
    }
    if (state.isFilterSheetOpen) {
        CompletionFiltersSheet(
            state = state,
            onSelectStatus = onSelectStatus,
            onClearFilters = onClearFilters,
            onDismiss = { onFilterSheetOpenChange(false) },
        )
    }
}

@Composable
private fun CompletionFilterTopBarAction(
    activeFilterCount: Int,
    onClick: () -> Unit,
) {
    Box {
        IconButton(
            onClick = onClick,
            modifier = Modifier
                .size(48.dp)
                .testTag(CompletionTags.FILTERS_BUTTON),
        ) {
            Icon(
                imageVector = Icons.Outlined.FilterList,
                contentDescription = stringResource(R.string.report_completion_filter_icon),
            )
        }
        if (activeFilterCount > 0) {
            val badgeDescription = stringResource(
                R.string.report_completion_filter_active_count,
                activeFilterCount,
            )
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .size(16.dp)
                    .clip(CircleShape)
                    .testTag(CompletionTags.FILTERS_BADGE)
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
private fun CompletionExportBar(
    controller: ReportExportController,
    enabled: Boolean,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag(CompletionTags.EXPORT_BAR),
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
                    testTag = CompletionTags.EXPORT,
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CompletionFiltersSheet(
    state: CompletionUiState,
    onSelectStatus: (CollectionReportStatus?) -> Unit,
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
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp)
                .testTag(CompletionTags.FILTER_SHEET),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = stringResource(R.string.report_filter_title),
                style = MaterialTheme.typography.titleLarge,
            )
            Text(
                text = stringResource(R.string.report_completion_filter_title),
                style = MaterialTheme.typography.titleSmall,
            )
            FlowChipGroup {
                FilterChip(
                    selected = state.statusFilter == null,
                    onClick = { onSelectStatus(null) },
                    label = { Text(stringResource(R.string.report_completion_filter_all)) },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag(CompletionTags.filter(null)),
                )
                CollectionReportStatus.entries.forEach { status ->
                    FilterChip(
                        selected = state.statusFilter == status,
                        onClick = { onSelectStatus(status) },
                        label = { Text(filterStatusLabel(status)) },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag(CompletionTags.filter(status)),
                    )
                }
            }
            TextButton(
                onClick = onClearFilters,
                enabled = state.filterActive,
                modifier = Modifier.heightIn(min = 48.dp),
            ) {
                Text(stringResource(R.string.report_clear_filters))
            }
            AppActionButton(
                label = stringResource(R.string.report_completion_filters_done),
                emphasis = ActionEmphasis.TERTIARY,
                onClick = onDismiss,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag(CompletionTags.FILTERS_DONE),
            )
        }
    }
}

@Composable
private fun OriginSection(state: CompletionUiState) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        ReportOriginNote(
            text = completionOriginSummary(
                totalCount = state.report.totalCount,
                seriesCount = state.report.seriesWithoutDefinition.size,
                filters = filterSummary(state),
            ),
        )
        ReportOriginNote(text = stringResource(R.string.report_completion_history_note))
    }
}

@Composable
internal fun completionExportSpec(
    state: CompletionUiState,
    filters: String,
): ReportExportSpec = ReportExportSpec(
    title = stringResource(R.string.report_completion_title),
    slug = "colecao-completude",
    summaryLines = listOf(
        completionOriginSummary(
            totalCount = state.report.totalCount,
            seriesCount = state.report.seriesWithoutDefinition.size,
            filters = filters,
        ),
        stringResource(
            R.string.report_completion_indicators_line,
            state.report.completeCount,
            state.report.incompleteCount,
            state.report.undefinedCount,
            state.report.insufficientCount,
        ),
        stringResource(R.string.report_completion_history_note),
    ),
    tables = listOfNotNull(
        ExportTable(
            name = stringResource(R.string.report_export_table_completion),
            headers = listOf(
                stringResource(R.string.report_export_col_group),
                stringResource(R.string.report_export_col_items),
                stringResource(R.string.report_export_col_known),
                stringResource(R.string.report_export_col_owned),
                stringResource(R.string.report_export_col_missing),
                stringResource(R.string.report_export_col_percent),
                stringResource(R.string.report_export_col_status),
            ),
            rows = state.report.collections.map { col ->
                listOf(
                    col.name,
                    col.itemCount.toString(),
                    col.known.toString(),
                    col.owned.toString(),
                    col.missingUnits.toString(),
                    col.percent?.let { "$it" } ?: "—",
                    statusLabel(col.status),
                )
            },
        ),
        state.report.seriesWithoutDefinition.takeIf { it.isNotEmpty() }?.let { series ->
            ExportTable(
                name = stringResource(R.string.report_export_table_completion_series),
                headers = listOf(
                    stringResource(R.string.report_export_col_manufacturer),
                    stringResource(R.string.report_export_col_series),
                ),
                rows = series.map { item ->
                    listOf(item.manufacturerName, item.name)
                },
            )
        },
    ),
)

@Composable
private fun CompletionIndicators(state: CompletionUiState) {
    val fontScale = LocalConfiguration.current.fontScale
    val mediumOrWider = LocalWindowSizeClass.current.isMediumOrWider
    val columns = when {
        fontScale >= 1.3f && mediumOrWider -> 2
        fontScale >= 1.3f -> 1
        else -> 3
    }
    val items = listOf(
        Triple(
            "total",
            stringResource(R.string.report_completion_metric_total),
            state.report.totalCount.toString(),
        ),
        Triple(
            "complete",
            stringResource(R.string.report_completion_metric_complete),
            state.report.completeCount.toString(),
        ),
        Triple(
            "incomplete",
            stringResource(R.string.report_completion_metric_incomplete),
            state.report.incompleteCount.toString(),
        ),
        Triple(
            "undefined",
            stringResource(R.string.report_completion_metric_undefined),
            state.report.undefinedCount.toString(),
        ),
        Triple(
            "insufficient",
            stringResource(R.string.report_completion_metric_insufficient),
            state.report.insufficientCount.toString(),
        ),
        Triple(
            "expected",
            stringResource(R.string.report_completion_metric_expected),
            state.totalKnown.toString(),
        ),
        Triple(
            "acquired",
            stringResource(R.string.report_completion_metric_acquired),
            state.totalOwned.toString(),
        ),
    )
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        ReportSectionTitle(stringResource(R.string.report_completion_indicators_title))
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
                            tag = CompletionTags.metric(key),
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
        CompletionOverall(state = state)
    }
}

@Composable
private fun CompletionOverall(state: CompletionUiState) {
    val percent = state.overallPercent
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag(CompletionTags.OVERALL),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(
            text = stringResource(R.string.report_completion_overall_title),
            style = MaterialTheme.typography.titleSmall,
            modifier = Modifier.semantics { heading() },
        )
        Text(
            text = percent?.let { "$it%" }
                ?: stringResource(R.string.report_completion_overall_unavailable),
            style = MaterialTheme.typography.headlineMedium,
            modifier = Modifier.testTag(CompletionTags.OVERALL_PERCENT),
        )
        if (percent != null) {
            val description = stringResource(R.string.report_completion_overall_desc, percent)
            ProgressBar(
                fraction = completionBarFraction(percent),
                barHeight = 8.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .clearAndSetSemantics { contentDescription = description },
            )
        }
        Text(
            text = stringResource(R.string.report_completion_overall_base),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun CompletionOrderSection(
    state: CompletionUiState,
    onSelectOrder: (CompletionSortOrder) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        ReportSectionTitle(stringResource(R.string.report_completion_order_label))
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
        ) {
            LazyRow(
                state = listState,
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(CompletionSortOrder.entries, key = { it.name }) { order ->
                    FilterChip(
                        selected = state.order == order,
                        onClick = { onSelectOrder(order) },
                        label = {
                            Text(
                                stringResource(
                                    when (order) {
                                        CompletionSortOrder.ALPHABETICAL ->
                                            R.string.report_completion_order_alpha
                                        CompletionSortOrder.PERCENT ->
                                            R.string.report_completion_order_percent
                                    },
                                ),
                            )
                        },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag(CompletionTags.order(order)),
                    )
                }
            }
        }
    }
}

@Composable
private fun CompletionCollectionCard(
    collection: CompletionCollection,
    expanded: Boolean,
    onToggleExpanded: () -> Unit,
    onOpenCollection: (String) -> Unit,
) {
    val percent = collection.percent
    val status = shortStatusLabel(collection.status)
    val barDescription = completionBarDescription(
        name = collection.name,
        statusLabel = status,
        percent = percent,
        owned = collection.owned,
        known = collection.known,
    )
    Card(
        onClick = onToggleExpanded,
        modifier = Modifier
            .fillMaxWidth()
            .testTag(CompletionTags.collection(collection.collectionId)),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = collection.name,
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Text(
                        text = status,
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
                Text(
                    text = percent?.let { "$it%" }
                        ?: stringResource(R.string.report_completion_overall_unavailable),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
                IconButton(
                    onClick = onToggleExpanded,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag(CompletionTags.expand(collection.collectionId)),
                ) {
                    Icon(
                        imageVector = if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                        contentDescription = stringResource(
                            if (expanded) R.string.report_completion_collapse
                            else R.string.report_completion_expand,
                        ),
                    )
                }
            }
            if (collection.known > 0) {
                Text(
                    text = pluralStringResource(
                        R.plurals.report_completion_card_units,
                        collection.known,
                        collection.owned,
                        collection.known,
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            if (percent != null) {
                ProgressBar(
                    fraction = completionBarFraction(percent),
                    barHeight = 8.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clearAndSetSemantics { contentDescription = barDescription },
                )
            }
            if (collection.missingUnits > 0) {
                Text(
                    text = pluralStringResource(
                        R.plurals.report_completion_card_missing,
                        collection.missingUnits,
                        collection.missingUnits,
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (expanded) {
                Text(
                    text = stringResource(
                        R.string.report_completion_collection_metrics,
                        collection.itemCount,
                        collection.known,
                        collection.owned,
                        collection.missingUnits,
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                )
                if (collection.missing.isNotEmpty()) {
                    Text(
                        text = stringResource(R.string.report_completion_missing_title),
                        style = MaterialTheme.typography.titleSmall,
                    )
                    collection.missing.forEach { item -> CompletionItemLine(item = item, missing = true) }
                }
                if (collection.acquired.isNotEmpty()) {
                    Text(
                        text = stringResource(R.string.report_completion_acquired_title),
                        style = MaterialTheme.typography.titleSmall,
                    )
                    collection.acquired.forEach { item -> CompletionItemLine(item = item, missing = false) }
                }
            }
            TextButton(
                onClick = { onOpenCollection(collection.collectionId) },
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag(CompletionTags.openCollection(collection.collectionId)),
            ) {
                Text(stringResource(R.string.report_completion_open_collection))
            }
        }
    }
}

@Composable
private fun CompletionSeriesSection(
    series: List<CompletionSeries>,
    expanded: Boolean,
    onToggle: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .testTag(CompletionTags.SERIES_TOGGLE)
                .clickable(onClick = onToggle),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = stringResource(R.string.report_completion_series_title),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier
                    .weight(1f)
                    .semantics { heading() },
            )
            Text(
                text = series.size.toString(),
                style = MaterialTheme.typography.labelLarge,
            )
            Icon(
                imageVector = if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                contentDescription = stringResource(
                    if (expanded) R.string.report_completion_collapse
                    else R.string.report_completion_expand,
                ),
            )
        }
        if (expanded) {
            series.forEach { item ->
                Text(
                    text = stringResource(
                        R.string.report_completion_series_line,
                        item.manufacturerName,
                        item.name,
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }
    }
}

@Composable
private fun CompletionItemLine(item: CollectionItemStatus, missing: Boolean) {
    val text = if (missing) {
        stringResource(
            R.string.report_completion_item_missing,
            item.label.ifBlank { stringResource(R.string.report_no_data) },
            item.missingUnits,
            item.expected,
        )
    } else {
        stringResource(
            R.string.report_completion_item_acquired,
            item.label.ifBlank { stringResource(R.string.report_no_data) },
            item.ownedUnits,
            item.expected,
        )
    }
    Text(
        text = text,
        style = MaterialTheme.typography.bodySmall,
    )
}

@Composable
private fun statusLabel(status: CollectionReportStatus): String = stringResource(
    when (status) {
        CollectionReportStatus.COMPLETA -> R.string.report_completion_status_completa
        CollectionReportStatus.INCOMPLETA -> R.string.report_completion_status_incompleta
        CollectionReportStatus.SEM_DEFINICAO -> R.string.report_completion_status_sem_definicao
        CollectionReportStatus.DADOS_INSUFICIENTES ->
            R.string.report_completion_status_dados_insuficientes
    },
)

@Composable
private fun shortStatusLabel(status: CollectionReportStatus): String = stringResource(
    when (status) {
        CollectionReportStatus.COMPLETA -> R.string.report_completion_status_completa
        CollectionReportStatus.INCOMPLETA -> R.string.report_completion_status_incompleta
        CollectionReportStatus.SEM_DEFINICAO ->
            R.string.report_completion_status_sem_definicao_curta
        CollectionReportStatus.DADOS_INSUFICIENTES ->
            R.string.report_completion_status_dados_insuficientes
    },
)

@Composable
private fun filterStatusLabel(status: CollectionReportStatus): String = stringResource(
    when (status) {
        CollectionReportStatus.COMPLETA -> R.string.report_completion_filter_complete
        CollectionReportStatus.INCOMPLETA -> R.string.report_completion_filter_incomplete
        CollectionReportStatus.SEM_DEFINICAO -> R.string.report_completion_filter_undefined
        CollectionReportStatus.DADOS_INSUFICIENTES ->
            R.string.report_completion_filter_insufficient
    },
)

@Composable
private fun completionOriginSummary(
    totalCount: Int,
    seriesCount: Int,
    filters: String,
): String = stringResource(
    R.string.report_completion_origin,
    pluralStringResource(R.plurals.report_completion_origin_collections, totalCount, totalCount),
    pluralStringResource(R.plurals.report_completion_origin_series, seriesCount, seriesCount),
    filters,
)

@Composable
private fun filterSummary(state: CompletionUiState): String = state.statusFilter
    ?.let { statusLabel(it) }
    ?: stringResource(R.string.report_origin_no_filters)
