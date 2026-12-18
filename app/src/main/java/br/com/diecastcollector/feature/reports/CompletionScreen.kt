package br.com.diecastcollector.feature.reports

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import br.com.diecastcollector.R
import br.com.diecastcollector.domain.model.CollectionItemStatus
import br.com.diecastcollector.domain.model.CollectionReportStatus
import br.com.diecastcollector.domain.model.CompletionCollection
import br.com.diecastcollector.domain.model.CompletionSortOrder
import br.com.diecastcollector.ui.components.FlowChipGroup
import br.com.diecastcollector.ui.components.HelpTopBarAction
import br.com.diecastcollector.ui.components.MetricCard
import br.com.diecastcollector.ui.components.SubscreenTopBar

/** Marcas de teste do RF06 (T034). */
internal object CompletionTags {
    const val LIST = "report-completion-list"
    const val EXPORT = "report-completion-export"

    fun filter(status: CollectionReportStatus?): String =
        "report-completion-filter-${status?.name ?: "ALL"}"

    fun filterHeader(dimension: String): String =
        "report-completion-filter-header-$dimension"

    fun order(order: CompletionSortOrder): String = "report-completion-order-${order.name}"

    fun collection(id: String): String = "report-completion-collection-$id"

    fun openCollection(id: String): String = "report-completion-open-$id"

    fun metric(key: String): String = "report-completion-metric-$key"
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
        onRetry = viewModel::retry,
        modifier = modifier,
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
) {
    val exportSpec = completionExportSpec(state, filterSummary(state))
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
            title = stringResource(R.string.report_completion_title),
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
            state.sourceIsEmpty -> Column(modifier = Modifier.padding(16.dp)) {
                ReportStateMessage(state = ReportScreenState.Empty)
            }
            else -> LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .testTag(CompletionTags.LIST),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item(key = "filters") {
                    CompletionFilterSection(
                        state = state,
                        expanded = "status" in expandedFilters,
                        onToggle = {
                            expandedFilters = if ("status" in expandedFilters) {
                                expandedFilters - "status"
                            } else {
                                expandedFilters + "status"
                            }
                        },
                        onSelectStatus = onSelectStatus,
                        onClearFilters = clearAll,
                    )
                }
                item(key = "indicators") {
                    CompletionIndicators(state = state)
                }
                item(key = "order") {
                    CompletionOrderSection(state = state, onSelectOrder = onSelectOrder)
                }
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
                    items(state.report.collections, key = { it.collectionId }) { collection ->
                        CompletionCollectionCard(
                            collection = collection,
                            onOpenCollection = onOpenCollection,
                        )
                    }
                }
                if (state.report.seriesWithoutDefinition.isNotEmpty()) {
                    item(key = "series-title") {
                        ReportSectionTitle(stringResource(R.string.report_completion_series_title))
                    }
                    items(
                        state.report.seriesWithoutDefinition,
                        key = { "${it.manufacturerName}-${it.id}" },
                    ) { series ->
                        Text(
                            text = stringResource(
                                R.string.report_completion_series_line,
                                series.manufacturerName,
                                series.name,
                            ),
                            style = MaterialTheme.typography.bodyMedium,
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
                        testTag = CompletionTags.EXPORT,
                    )
                }
            }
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
private fun completionExportSpec(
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
private fun CompletionFilterSection(
    state: CompletionUiState,
    expanded: Boolean,
    onToggle: () -> Unit,
    onSelectStatus: (CollectionReportStatus?) -> Unit,
    onClearFilters: () -> Unit,
) {
    ReportFilterBar(
        active = state.filterActive,
        onClear = onClearFilters,
        showClearAlways = true,
    ) {
        Text(
            text = stringResource(R.string.report_filter_title),
            style = MaterialTheme.typography.titleSmall,
        )
        ReportCollapsibleFilterHeader(
            title = stringResource(R.string.report_completion_filter_title),
            selectedLabel = state.statusFilter?.let { statusLabel(it) },
            selectedCount = if (state.statusFilter != null) 1 else 0,
            expanded = expanded,
            onToggle = onToggle,
            modifier = Modifier.testTag(CompletionTags.filterHeader("status")),
        )
        if (expanded) {
            FlowChipGroup {
                FilterChip(
                    selected = state.statusFilter == null,
                    onClick = { onSelectStatus(null) },
                    label = { Text(stringResource(R.string.report_completion_filter_all)) },
                    modifier = Modifier.testTag(CompletionTags.filter(null)),
                )
                CollectionReportStatus.entries.forEach { status ->
                    FilterChip(
                        selected = state.statusFilter == status,
                        onClick = { onSelectStatus(status) },
                        label = { Text(statusLabel(status)) },
                        modifier = Modifier.testTag(CompletionTags.filter(status)),
                    )
                }
            }
        }
    }
}

@Composable
private fun CompletionOrderSection(
    state: CompletionUiState,
    onSelectOrder: (CompletionSortOrder) -> Unit,
) {
    Text(
        text = stringResource(R.string.report_completion_order_label),
        style = MaterialTheme.typography.labelLarge,
    )
    FlowChipGroup {
        CompletionSortOrder.entries.forEach { order ->
            FilterChip(
                selected = state.order == order,
                onClick = { onSelectOrder(order) },
                label = {
                    Text(
                        stringResource(
                            when (order) {
                                CompletionSortOrder.ALPHABETICAL -> R.string.report_completion_order_alpha
                                CompletionSortOrder.PERCENT -> R.string.report_completion_order_percent
                            },
                        ),
                    )
                },
                modifier = Modifier.testTag(CompletionTags.order(order)),
            )
        }
    }
}

@Composable
private fun CompletionIndicators(state: CompletionUiState) {
    ReportSectionTitle(stringResource(R.string.report_completion_indicators_title))
    val fontScale = LocalConfiguration.current.fontScale
    val columns = if (fontScale >= 1.3f) 1 else 2
    val items = listOf(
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
                        tag = CompletionTags.metric(key),
                        modifier = Modifier.weight(1f),
                    )
                }
                repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
private fun CompletionCollectionCard(
    collection: CompletionCollection,
    onOpenCollection: (String) -> Unit,
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag(CompletionTags.collection(collection.collectionId)),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = collection.name,
                style = MaterialTheme.typography.titleMedium,
            )
            Text(
                text = statusLabel(collection.status),
                style = MaterialTheme.typography.labelLarge,
            )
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
            Text(
                text = stringResource(
                    R.string.report_completion_percent,
                    collection.percent?.let { "$it%" } ?: "—",
                ),
                style = MaterialTheme.typography.bodyMedium,
            )
            if (collection.percent != null) {
                ReportProgressRow(
                    label = stringResource(R.string.report_unit_units),
                    fraction = collection.percent!! / 100f,
                    valueText = "${collection.owned}/${collection.known}",
                )
            }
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
            TextButton(
                onClick = { onOpenCollection(collection.collectionId) },
                modifier = Modifier.testTag(CompletionTags.openCollection(collection.collectionId)),
            ) {
                Text(stringResource(R.string.report_completion_open_collection))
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
