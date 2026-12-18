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
import br.com.diecastcollector.domain.model.DuplicateReportExemplar
import br.com.diecastcollector.domain.model.DuplicatesFilter
import br.com.diecastcollector.domain.model.DuplicatesReportGroup
import br.com.diecastcollector.domain.model.ReportAvailability
import br.com.diecastcollector.feature.catalog.labelRes
import br.com.diecastcollector.ui.components.FilterChip
import br.com.diecastcollector.ui.components.HelpTopBarAction
import br.com.diecastcollector.ui.components.ItemThumbnail
import br.com.diecastcollector.ui.components.MetricCard
import br.com.diecastcollector.ui.components.SubscreenTopBar
import br.com.diecastcollector.ui.format.formatMoneyPtBr

/** Marcas de teste do RF04 (T026). */
internal object DuplicatesTags {
    const val LIST = "report-duplicates-list"
    const val EXPORT = "report-duplicates-export"

    fun group(variantId: String): String = "report-duplicates-group-$variantId"

    fun exemplar(id: String): String = "report-duplicates-exemplar-$id"

    fun filterOption(dimension: String, value: String): String =
        "report-duplicates-filter-$dimension-$value"

    fun filterHeader(dimension: String): String =
        "report-duplicates-filter-header-$dimension"

    fun filterShowMore(dimension: String): String =
        "report-duplicates-filter-more-$dimension"

    fun metric(key: String): String = "report-duplicates-metric-$key"
}

@Composable
public fun DuplicatesScreen(
    onBack: () -> Unit,
    onOpenExemplar: (String) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: DuplicatesViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsState()
    DuplicatesContent(
        state = state,
        onBack = onBack,
        onFilterChange = viewModel::applyFilter,
        onClearFilters = viewModel::clearFilters,
        onOpenExemplar = onOpenExemplar,
        onRetry = viewModel::retry,
        modifier = modifier,
    )
}

@Composable
internal fun DuplicatesContent(
    state: DuplicatesUiState,
    onBack: () -> Unit,
    onFilterChange: (DuplicatesFilter) -> Unit,
    onClearFilters: () -> Unit,
    onOpenExemplar: (String) -> Unit,
    modifier: Modifier = Modifier,
    onRetry: () -> Unit = {},
) {
    val exportSpec = duplicatesExportSpec(state, filterSummary(state))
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
            title = stringResource(R.string.report_duplicates_title),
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
                    .testTag(DuplicatesTags.LIST),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item(key = "filters") {
                    FilterSection(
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
                    )
                }
                if (state.filteredEmpty) {
                    item(key = "empty") {
                        if (state.filter.isActive) {
                            ReportStateMessage(
                                state = ReportScreenState.EmptyByFilter,
                                onClearFilters = onClearFilters,
                            )
                        } else {
                            DuplicatesEmptyState()
                        }
                    }
                } else {
                    item(key = "indicators") {
                        Indicators(state = state)
                    }
                    items(state.report.groups, key = { it.variantId }) { group ->
                        DuplicatesGroupCard(
                            group = group,
                            onOpenExemplar = onOpenExemplar,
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
                        testTag = DuplicatesTags.EXPORT,
                    )
                }
            }
        }
    }
}

@Composable
private fun duplicatesExportSpec(
    state: DuplicatesUiState,
    filters: String,
): ReportExportSpec = ReportExportSpec(
    title = stringResource(R.string.report_duplicates_title),
    slug = "duplicatas-disponiveis",
    summaryLines = listOf(
        stringResource(
            R.string.report_duplicates_origin,
            state.report.consideredCount,
            state.report.exitedCount,
            filters,
        ),
        stringResource(
            R.string.report_duplicates_summary,
            state.report.groups.size,
            state.report.availableGroupCount,
        ),
        stringResource(R.string.report_duplicates_note),
    ),
    tables = listOf(
        ExportTable(
            name = stringResource(R.string.report_export_table_duplicates),
            headers = listOf(
                stringResource(R.string.report_export_col_manufacturer),
                stringResource(R.string.report_export_col_model),
                stringResource(R.string.report_export_col_series),
                stringResource(R.string.report_export_col_variant),
                stringResource(R.string.report_export_col_code),
                stringResource(R.string.report_export_col_condition),
                stringResource(R.string.report_export_col_availability),
                stringResource(R.string.report_export_col_negotiation),
                stringResource(R.string.report_export_col_asking),
            ),
            rows = state.report.groups.flatMap { group ->
                group.exemplars.map { exemplar ->
                    listOf(
                        group.manufacturerName,
                        group.modelName,
                        group.seriesName ?: stringResource(R.string.report_no_series),
                        group.variantLabel ?: stringResource(R.string.report_no_data),
                        exemplar.internalCode,
                        exemplar.condition,
                        availabilityLabel(exemplar.offerStatus),
                        exemplar.negotiationType?.let { negotiationLabel(it) }
                            ?: stringResource(R.string.report_no_data),
                        exemplar.askingPriceCents?.let { formatMoneyPtBr(it) }
                            ?: stringResource(R.string.report_no_data),
                    )
                }
            },
        ),
    ),
)

@Composable
private fun OriginSection(state: DuplicatesUiState) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        ReportOriginNote(
            text = stringResource(
                R.string.report_duplicates_origin,
                state.report.consideredCount,
                state.report.exitedCount,
                filterSummary(state),
            ),
        )
        ReportOriginNote(text = stringResource(R.string.report_duplicates_note))
    }
}

@Composable
private fun Indicators(state: DuplicatesUiState) {
    ReportSectionTitle(stringResource(R.string.report_spending_indicators_title))
    val fontScale = LocalConfiguration.current.fontScale
    val columns = if (fontScale >= 1.3f) 1 else 2
    val items = listOf(
        Triple(
            "groups",
            stringResource(R.string.report_duplicates_metric_groups),
            state.report.groups.size.toString(),
        ),
        Triple(
            "available",
            stringResource(R.string.report_duplicates_metric_available),
            state.report.availableGroupCount.toString(),
        ),
        Triple(
            "exemplars",
            stringResource(R.string.report_duplicates_metric_exemplars),
            state.report.duplicateExemplars.toString(),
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
                        tag = DuplicatesTags.metric(key),
                        modifier = Modifier.weight(1f),
                    )
                }
                repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
private fun DuplicatesEmptyState() {
    Text(
        text = stringResource(R.string.duplicates_empty_title),
        style = MaterialTheme.typography.titleMedium,
    )
    Text(
        text = stringResource(R.string.duplicates_empty_hint),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
private fun FilterSection(
    state: DuplicatesUiState,
    expandedSections: List<String>,
    onToggleSection: (String) -> Unit,
    onFilterChange: (DuplicatesFilter) -> Unit,
    onClearFilters: () -> Unit,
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
        headerTag = DuplicatesTags.filterHeader(dimension),
        optionTag = { value -> DuplicatesTags.filterOption(dimension, value) },
        showMoreTag = DuplicatesTags.filterShowMore(dimension),
    )
}

@Composable
private fun DuplicatesGroupCard(
    group: DuplicatesReportGroup,
    onOpenExemplar: (String) -> Unit,
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag(DuplicatesTags.group(group.variantId)),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.Top,
            ) {
                ItemThumbnail(
                    photoPath = group.primaryPhotoPath,
                    contentDescription = stringResource(
                        R.string.report_duplicates_photo_desc,
                        group.modelName,
                    ),
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = "${group.manufacturerName} · ${group.modelName}",
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Text(
                        text = group.seriesName ?: stringResource(R.string.report_no_series),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = stringResource(
                            R.string.report_duplicates_variant,
                            group.variantLabel ?: stringResource(R.string.report_no_data),
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = stringResource(
                            R.string.report_duplicates_group_counts,
                            group.total,
                            group.available,
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    if (!group.isAvailable) {
                        Text(
                            text = stringResource(R.string.report_duplicates_none),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                    if (group.activeNegotiationCount > 0) {
                        Text(
                            text = stringResource(
                                R.string.report_duplicates_negotiations_count,
                                group.activeNegotiationCount,
                            ),
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }
            }
            group.exemplars.forEach { exemplar ->
                DuplicateExemplarRow(
                    exemplar = exemplar,
                    onClick = { onOpenExemplar(exemplar.exemplarId) },
                )
            }
        }
    }
}

@Composable
private fun DuplicateExemplarRow(
    exemplar: DuplicateReportExemplar,
    onClick: () -> Unit,
) {
    val conditionLabel = Condition.entries.firstOrNull { it.name == exemplar.condition }
        ?.let { stringResource(it.labelRes()) }
        ?: exemplar.condition
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clickable(onClick = onClick)
            .testTag(DuplicatesTags.exemplar(exemplar.exemplarId)),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = "${exemplar.internalCode} · $conditionLabel",
                style = MaterialTheme.typography.titleSmall,
            )
            Text(
                text = stringResource(
                    R.string.report_duplicates_availability_line,
                    availabilityLabel(exemplar.offerStatus),
                ),
                style = MaterialTheme.typography.bodySmall,
            )
            exemplar.askingPriceCents?.let { asking ->
                Text(
                    text = stringResource(
                        R.string.report_duplicates_asking_price,
                        formatMoneyPtBr(asking),
                    ),
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            exemplar.negotiationType?.let { type ->
                Text(
                    text = stringResource(
                        R.string.report_duplicates_active_negotiation,
                        negotiationLabel(type),
                    ),
                    style = MaterialTheme.typography.bodySmall,
                )
            }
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
private fun availabilityLabel(status: ReportAvailability): String = stringResource(
    when (status) {
        ReportAvailability.TRADE -> R.string.duplicates_availability_trade
        ReportAvailability.SALE -> R.string.duplicates_availability_sale
        ReportAvailability.BOTH -> R.string.report_duplicates_availability_both
        ReportAvailability.UNAVAILABLE -> R.string.report_unavailable
        ReportAvailability.NONE -> R.string.report_no_offer
    },
)

@Composable
private fun negotiationLabel(type: String): String = when (type.uppercase()) {
    "SALE" -> stringResource(R.string.negotiation_type_sale)
    "TRADE" -> stringResource(R.string.negotiation_type_trade)
    else -> type
}

@Composable
private fun filterSummary(state: DuplicatesUiState): String {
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
    return if (parts.isEmpty()) {
        stringResource(R.string.report_origin_no_filters)
    } else {
        parts.joinToString(" · ")
    }
}
