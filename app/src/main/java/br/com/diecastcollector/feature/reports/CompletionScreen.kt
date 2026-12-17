package br.com.diecastcollector.feature.reports

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import br.com.diecastcollector.R
import br.com.diecastcollector.domain.model.CollectionItemStatus
import br.com.diecastcollector.domain.model.CollectionReportStatus
import br.com.diecastcollector.domain.model.CompletionCollection
import br.com.diecastcollector.domain.model.CompletionSortOrder
import br.com.diecastcollector.ui.components.FlowChipGroup

/** Marcas de teste do RF06 (T034). */
internal object CompletionTags {
    fun filter(status: CollectionReportStatus?): String =
        "report-completion-filter-${status?.name ?: "ALL"}"

    fun order(order: CompletionSortOrder): String = "report-completion-order-${order.name}"

    fun collection(id: String): String = "report-completion-collection-$id"

    fun openCollection(id: String): String = "report-completion-open-$id"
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
    ReportScreenScaffold(
        title = stringResource(R.string.report_completion_title),
        onBack = onBack,
        modifier = modifier,
    ) {
        when {
            state.loading -> ReportStateMessage(state = ReportScreenState.Loading)
            state.error != null -> ReportStateMessage(
                state = ReportScreenState.Error(state.error),
                onRetry = onRetry,
            )
            state.sourceIsEmpty -> ReportStateMessage(state = ReportScreenState.Empty)
            else -> {
                ReportOriginNote(
                    text = stringResource(
                        R.string.report_completion_origin,
                        state.report.totalCount,
                        state.report.seriesWithoutDefinition.size,
                        filterSummary(state),
                    ),
                )
                CompletionFilterSection(state = state, onSelectStatus = onSelectStatus)
                CompletionOrderSection(state = state, onSelectOrder = onSelectOrder)
                if (state.filterActive) {
                    TextButton(onClick = onClearFilters) {
                        Text(stringResource(R.string.report_clear_filters))
                    }
                }
                CompletionIndicators(state = state)
                if (state.filteredEmpty) {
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
                } else {
                    state.report.collections.forEach { collection ->
                        CompletionCollectionCard(
                            collection = collection,
                            onOpenCollection = onOpenCollection,
                        )
                    }
                }
                if (state.report.seriesWithoutDefinition.isNotEmpty()) {
                    ReportSectionTitle(stringResource(R.string.report_completion_series_title))
                    state.report.seriesWithoutDefinition.forEach { series ->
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
                ReportOriginNote(text = stringResource(R.string.report_completion_history_note))
                ReportExportPanel(
                    controller = export,
                    enabled = !state.filteredEmpty && state.error == null,
                )
            }
        }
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
        stringResource(
            R.string.report_completion_origin,
            state.report.totalCount,
            state.report.seriesWithoutDefinition.size,
            filters,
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
    onSelectStatus: (CollectionReportStatus?) -> Unit,
) {
    Text(
        text = stringResource(R.string.report_completion_filter_title),
        style = MaterialTheme.typography.labelLarge,
    )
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
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = stringResource(
                    R.string.report_completion_indicators_line,
                    state.report.completeCount,
                    state.report.incompleteCount,
                    state.report.undefinedCount,
                    state.report.insufficientCount,
                ),
                style = MaterialTheme.typography.bodyMedium,
            )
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
private fun filterSummary(state: CompletionUiState): String = state.statusFilter
    ?.let { statusLabel(it) }
    ?: stringResource(R.string.report_origin_no_filters)
