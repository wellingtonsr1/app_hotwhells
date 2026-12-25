package br.com.diecastcollector.feature.finance

import androidx.compose.foundation.BorderStroke
import br.com.diecastcollector.ui.components.ActionEmphasis
import br.com.diecastcollector.ui.components.AppActionButton
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AttachMoney
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.outlined.DateRange
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import br.com.diecastcollector.R
import br.com.diecastcollector.domain.model.FinanceSummary
import br.com.diecastcollector.domain.model.FinancialDisposal
import br.com.diecastcollector.domain.model.FinancialHistory
import br.com.diecastcollector.domain.model.NegotiationType
import br.com.diecastcollector.domain.model.PeriodSpending
import br.com.diecastcollector.domain.model.SpendingSlice
import br.com.diecastcollector.ui.components.FilterChip
import br.com.diecastcollector.ui.components.HelpTopBarAction
import br.com.diecastcollector.ui.components.HorizontalScrollHintBox
import br.com.diecastcollector.ui.components.LocalWindowSizeClass
import br.com.diecastcollector.ui.components.MetricCard
import br.com.diecastcollector.ui.components.ProgressBar
import br.com.diecastcollector.ui.components.isMediumOrWider
import br.com.diecastcollector.ui.format.formatIsoDatePtBr
import br.com.diecastcollector.ui.format.formatMoneyPtBr
import br.com.diecastcollector.ui.format.formatYearMonthPtBr
import br.com.diecastcollector.ui.theme.DiecastTheme
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Finanças da coleção (US8, FR-077–FR-086).
 *
 * Investido, estimado, diferença e custo médio saem do mesmo snapshot; gastos por
 * fabricante, série, coleção e mês vêm de agregações no banco. Todo valor estimado é
 * rotulado como estimativa do colecionador, com a data das avaliações.
 */
@Composable
public fun FinanceScreen(
    modifier: Modifier = Modifier,
    viewModel: FinanceViewModel = hiltViewModel(),
    onOpenSpendingReport: () -> Unit = {},
) {
    val state by viewModel.state.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }

    val periodMessageText = state.periodMessage?.text()

    LaunchedEffect(state.periodMessage) {
        periodMessageText?.let { message ->
            snackbarHostState.showSnackbar(message)
            viewModel.onMessageShown()
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { padding ->
        FinanceContent(
            state = state,
            modifier = Modifier.padding(padding),
            onFromChange = viewModel::onFromChange,
            onToChange = viewModel::onToChange,
            onApplyPeriod = viewModel::onApplyPeriod,
            onClearPeriod = viewModel::onClearPeriod,
            onOpenSpendingReport = onOpenSpendingReport,
        )
    }
}

private enum class FinanceGroup(
    val labelRes: Int,
    val emptyTitleRes: Int,
    val emptyDescriptionRes: Int,
) {
    MANUFACTURER(
        labelRes = R.string.finance_group_manufacturer,
        emptyTitleRes = R.string.finance_group_empty_manufacturer_title,
        emptyDescriptionRes = R.string.finance_group_empty_manufacturer_description,
    ),
    SERIES(
        labelRes = R.string.finance_group_series,
        emptyTitleRes = R.string.finance_group_empty_series_title,
        emptyDescriptionRes = R.string.finance_group_empty_series_description,
    ),
    COLLECTION(
        labelRes = R.string.finance_group_collection,
        emptyTitleRes = R.string.finance_group_empty_collection_title,
        emptyDescriptionRes = R.string.finance_group_empty_collection_description,
    ),
}

@Composable
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
internal fun FinanceContent(
    state: FinanceUiState,
    onFromChange: (String) -> Unit,
    onToChange: (String) -> Unit,
    onApplyPeriod: () -> Unit,
    onClearPeriod: () -> Unit,
    modifier: Modifier = Modifier,
    onOpenSpendingReport: () -> Unit = {},
) {
    val scrollState = rememberScrollState()
    var focusedDateField by remember { mutableStateOf<String?>(null) }
    var selectedPreset by rememberSaveable { mutableStateOf<String?>(null) }
    var showPeriodDialog by remember { mutableStateOf(false) }
    var datePickerField by remember { mutableStateOf<String?>(null) }
    var selectedGroup by rememberSaveable { mutableStateOf(FinanceGroup.MANUFACTURER) }
    var showAllGroup by rememberSaveable { mutableStateOf(false) }
    val keyboardController = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current

    val density = LocalDensity.current
    val imeBottom = WindowInsets.ime.getBottom(density)
    LaunchedEffect(imeBottom, focusedDateField) {
        if (imeBottom > 0 && focusedDateField != null) {
            kotlinx.coroutines.delay(100)
            scrollState.animateScrollTo(scrollState.maxValue)
        }
    }

    val periodFilterActive = state.fromText.isNotBlank() || state.toText.isNotBlank()

    Column(
        modifier = modifier
            .fillMaxSize()
            // Mesmo topo do Painel e do Catálogo (12 dp): título no mesmo nível das
            // outras abas, fixo acima da área rolável.
            .padding(start = 16.dp, end = 16.dp, top = 12.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(bottom = 12.dp),
        ) {
            Icon(
                imageVector = Icons.Filled.AttachMoney,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(30.dp),
            )
            Spacer(Modifier.width(12.dp))
            Text(
                text = stringResource(R.string.finance_title),
                style = MaterialTheme.typography.headlineSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            HelpTopBarAction()
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(scrollState)
                .imePadding()
                .padding(bottom = 16.dp),
        ) {
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.TopCenter,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 720.dp),
                    // 16 dp entre seções (2× os 8 dp internos) para separar os blocos.
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    FinanceSummarySection(summary = state.summary)

                    FinancialHistorySection(history = state.history)

                    SpendingGroupSection(
                        state = state,
                        selectedGroup = selectedGroup,
                        onSelectGroup = { group ->
                            selectedGroup = group
                            showAllGroup = false
                        },
                        showAll = showAllGroup,
                        onToggleShowAll = { showAllGroup = !showAllGroup },
                    )

                    SpendingMonthSection(
                        state = state,
                        selectedPreset = selectedPreset,
                        onSelectPreset = { preset ->
                            selectedPreset = preset
                            applyDatePreset(preset, onFromChange, onToChange)
                            onApplyPeriod()
                        },
                        periodFilterActive = periodFilterActive,
                        onOpenPeriod = { showPeriodDialog = true },
                        onOpenSpendingReport = onOpenSpendingReport,
                    )
                }
            }
        }
    }

    if (showPeriodDialog) {
        AlertDialog(
            onDismissRequest = { showPeriodDialog = false },
            title = { Text(stringResource(R.string.finance_period_label)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = state.fromText,
                        onValueChange = { onFromChange(formatDateMask(it)) },
                        label = { Text(stringResource(R.string.finance_period_from_label)) },
                        placeholder = { Text(stringResource(R.string.common_date_placeholder)) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        trailingIcon = {
                            IconButton(onClick = { datePickerField = "from" }) {
                                Icon(Icons.Outlined.DateRange, contentDescription = null)
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .onFocusChanged { focus ->
                                if (focus.isFocused) focusedDateField = "from"
                            },
                    )
                    OutlinedTextField(
                        value = state.toText,
                        onValueChange = { onToChange(formatDateMask(it)) },
                        label = { Text(stringResource(R.string.finance_period_to_label)) },
                        placeholder = { Text(stringResource(R.string.common_date_placeholder)) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        trailingIcon = {
                            IconButton(onClick = { datePickerField = "to" }) {
                                Icon(Icons.Outlined.DateRange, contentDescription = null)
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .onFocusChanged { focus ->
                                if (focus.isFocused) focusedDateField = "to"
                            },
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    selectedPreset = null
                    onApplyPeriod()
                    keyboardController?.hide()
                    focusManager.clearFocus()
                    showPeriodDialog = false
                }) { Text(stringResource(R.string.finance_period_apply)) }
            },
            dismissButton = {
                TextButton(onClick = {
                    selectedPreset = null
                    onClearPeriod()
                    showPeriodDialog = false
                }) { Text(stringResource(R.string.finance_period_clear)) }
            },
        )
    }

    datePickerField?.let { field ->
        val initialMillis = parseDateMillis(
            if (field == "from") state.fromText else state.toText,
        )
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = initialMillis,
        )
        DatePickerDialog(
            onDismissRequest = { datePickerField = null },
            confirmButton = {
                TextButton(onClick = {
                    pickerState.selectedDateMillis?.let { millis ->
                        val text = millisToPtBr(millis)
                        if (field == "from") {
                            onFromChange(text)
                        } else {
                            onToChange(text)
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

@Composable
private fun FinanceSummarySection(summary: FinanceSummary) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = stringResource(R.string.finance_summary_title),
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.semantics { heading() },
        )
        val fontScale = LocalConfiguration.current.fontScale
        val mediumOrWider = LocalWindowSizeClass.current.isMediumOrWider
        val columns = when {
            fontScale >= 1.3f && mediumOrWider -> 2
            fontScale >= 1.3f -> 1
            mediumOrWider -> 4
            else -> 2
        }
        val cards = listOf(
            Triple(
                stringResource(R.string.dashboard_metric_invested),
                formatMoneyPtBr(summary.investedCents),
                "finance-metric-invested",
            ) to Color.Unspecified,
            Triple(
                stringResource(R.string.dashboard_metric_estimated),
                formatMoneyPtBr(summary.estimatedCents),
                "finance-metric-estimated",
            ) to Color.Unspecified,
            Triple(
                stringResource(R.string.dashboard_metric_difference),
                formatMoneyPtBr(summary.differenceCents),
                "finance-metric-difference",
            ) to if (summary.differenceCents < 0) {
                MaterialTheme.colorScheme.error
            } else {
                Color.Unspecified
            },
            Triple(
                stringResource(R.string.finance_average_cost),
                summary.averageCostCents
                    ?.let { formatMoneyPtBr(it) }
                    ?: stringResource(R.string.finance_average_none),
                "finance-metric-average",
            ) to Color.Unspecified,
        )
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            cards.chunked(columns).forEach { rowCards ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    rowCards.forEach { (card, valueColor) ->
                        val (label, value, tag) = card
                        MetricCard(
                            label = label,
                            value = value,
                            valueFirst = true,
                            valueColor = valueColor,
                            tag = tag,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    repeat(columns - rowCards.size) {
                        Spacer(Modifier.weight(1f))
                    }
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = stringResource(R.string.valuation_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            summary.latestValuationDate?.let { date ->
                Text(
                    text = stringResource(
                        R.string.dashboard_estimate_until,
                        formatIsoDatePtBr(date),
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (summary.exemplarsWithoutValuation > 0) {
                Text(
                    text = pluralStringResource(
                        R.plurals.dashboard_estimate_missing,
                        summary.exemplarsWithoutValuation,
                        summary.exemplarsWithoutValuation,
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (summary.exemplarsWithoutValue > 0) {
                Text(
                    text = pluralStringResource(
                        R.plurals.finance_average_note,
                        summary.exemplarsWithoutValue,
                        summary.exemplarsWithoutValue,
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

/**
 * Vendas e trocas concluídas (FR-087).
 *
 * Fica visível na mesma tela do investido, mas em bloco próprio: são saídas do acervo e
 * não entram em nenhuma soma de gasto. O custo histórico de aquisição continua o mesmo.
 */
@Composable
private fun FinancialHistorySection(history: FinancialHistory) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = stringResource(R.string.finance_history_title),
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.semantics { heading() },
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            MetricCard(
                label = stringResource(R.string.finance_history_sales),
                value = formatMoneyPtBr(history.salesCents),
                valueFirst = true,
                tag = "finance-history-sales",
                modifier = Modifier.weight(1f),
            )
            MetricCard(
                label = stringResource(R.string.finance_history_trades),
                value = stringResource(
                    R.string.finance_history_trades_value,
                    history.tradeCount,
                ),
                valueFirst = true,
                tag = "finance-history-trades",
                modifier = Modifier.weight(1f),
            )
        }
        Text(
            text = stringResource(R.string.finance_history_hint),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (history.entries.isEmpty()) {
            EmptyFinanceState(
                icon = Icons.Outlined.Info,
                title = stringResource(R.string.finance_history_empty),
            )
        } else {
            var showAll by rememberSaveable { mutableStateOf(false) }
            val visible = if (showAll || history.entries.size <= FINANCE_TOP_VISIBLE) {
                history.entries
            } else {
                history.entries.take(FINANCE_TOP_VISIBLE)
            }
            visible.forEach { entry ->
                key(entry.negotiationId) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        DisposalRowItem(
                            entry = entry,
                            modifier = Modifier.padding(12.dp),
                        )
                    }
                }
            }
            if (history.entries.size > FINANCE_TOP_VISIBLE) {
                SeeAllButton(
                    showAll = showAll,
                    count = history.entries.size,
                    onToggle = { showAll = !showAll },
                    tag = "finance-see-all-history",
                )
            }
        }
    }
}

@Composable
private fun SpendingGroupSection(
    state: FinanceUiState,
    selectedGroup: FinanceGroup,
    onSelectGroup: (FinanceGroup) -> Unit,
    showAll: Boolean,
    onToggleShowAll: () -> Unit,
) {
    val slices = when (selectedGroup) {
        FinanceGroup.MANUFACTURER -> state.byManufacturer
        FinanceGroup.SERIES -> state.bySeries
        FinanceGroup.COLLECTION -> state.byCollection
    }
    val emptyLabel = when (selectedGroup) {
        FinanceGroup.MANUFACTURER -> stringResource(R.string.finance_no_manufacturer)
        FinanceGroup.SERIES -> stringResource(R.string.finance_no_series)
        FinanceGroup.COLLECTION -> stringResource(R.string.finance_no_collection)
    }
    val totalCents = slices.sumOf { it.cents }
    val visible = if (showAll || slices.size <= FINANCE_TOP_VISIBLE) {
        slices
    } else {
        slices.take(FINANCE_TOP_VISIBLE)
    }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = stringResource(R.string.finance_spending_group),
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.semantics { heading() },
        )
        val chipsScroll = rememberScrollState()
        HorizontalScrollHintBox(
            state = chipsScroll,
            moreStartContentDescription = stringResource(
                R.string.report_composition_grouping_more_start,
            ),
            moreEndContentDescription = stringResource(
                R.string.report_composition_grouping_more_end,
            ),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier
                    .horizontalScroll(chipsScroll)
                    .padding(end = 24.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FinanceGroup.entries.forEach { group ->
                    FilterChip(
                        selected = selectedGroup == group,
                        onClick = { onSelectGroup(group) },
                        label = { Text(stringResource(group.labelRes)) },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("finance-group-${group.name}"),
                    )
                }
            }
        }
        if (slices.isEmpty()) {
            EmptyFinanceState(
                icon = Icons.Outlined.Info,
                title = stringResource(selectedGroup.emptyTitleRes),
                description = stringResource(selectedGroup.emptyDescriptionRes),
                modifier = Modifier.testTag("finance-empty-group"),
            )
        } else {
            visible.forEachIndexed { index, slice ->
                SpendingGroupCard(
                    label = slice.label ?: emptyLabel,
                    cents = slice.cents,
                    percent = groupPercent(slice.cents, totalCents),
                    tag = "finance-group-card-$index",
                )
            }
            if (slices.size > FINANCE_TOP_VISIBLE) {
                SeeAllButton(
                    showAll = showAll,
                    count = slices.size,
                    onToggle = onToggleShowAll,
                    tag = "finance-see-all-group",
                )
            }
        }
    }
}

internal fun groupPercent(cents: Long, totalCents: Long): Double? =
    if (totalCents > 0L) (cents * 100.0) / totalCents else null

private fun formatGroupPercent(percent: Double?): String =
    percent?.let { String.format(Locale.forLanguageTag("pt-BR"), "%.1f%%", it) } ?: "—"

@Composable
private fun SpendingGroupCard(
    label: String,
    cents: Long,
    percent: Double?,
    tag: String,
) {
    val valueText = formatMoneyPtBr(cents)
    val percentText = formatGroupPercent(percent)
    val barDescription = if (percent != null) {
        stringResource(
            R.string.finance_group_percent_description,
            label,
            percentText,
        )
    } else {
        stringResource(R.string.finance_group_percent_unavailable, label)
    }
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .testTag(tag),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.Top,
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = valueText,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(
                text = percentText,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (percent != null) {
                ProgressBar(
                    fraction = (percent / 100.0).toFloat(),
                    barHeight = 8.dp,
                    modifier = Modifier.semantics {
                        contentDescription = barDescription
                    },
                )
            }
        }
    }
}

@Composable
private fun SpendingMonthSection(
    state: FinanceUiState,
    selectedPreset: String?,
    onSelectPreset: (String) -> Unit,
    periodFilterActive: Boolean,
    onOpenPeriod: () -> Unit,
    onOpenSpendingReport: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = stringResource(R.string.finance_spending_month),
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.semantics { heading() },
        )
        val presetsScroll = rememberScrollState()
        HorizontalScrollHintBox(
            state = presetsScroll,
            moreStartContentDescription = stringResource(
                R.string.report_composition_grouping_more_start,
            ),
            moreEndContentDescription = stringResource(
                R.string.report_composition_grouping_more_end,
            ),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier
                    .horizontalScroll(presetsScroll)
                    .padding(end = 24.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                listOf(
                    "thisMonth" to R.string.finance_period_this_month,
                    "lastMonth" to R.string.finance_period_last_month,
                    "last3" to R.string.finance_period_last_3_months,
                ).forEach { (key, labelRes) ->
                    FilterChip(
                        selected = selectedPreset == key,
                        onClick = { onSelectPreset(key) },
                        label = { Text(stringResource(labelRes)) },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("finance-preset-$key"),
                    )
                }
            }
        }

        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("finance-period-card")
                .clickable(onClick = onOpenPeriod),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier.size(40.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Outlined.DateRange,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.finance_period_label),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = "${state.fromText.ifBlank { "--/--/----" }} – ${state.toText.ifBlank { "--/--/----" }}",
                        style = MaterialTheme.typography.bodyMedium,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Icon(
                    imageVector = Icons.Filled.KeyboardArrowDown,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("finance-total-period"),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.finance_total_period),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Text(
                        text = pluralStringResource(
                            R.plurals.finance_months_shown,
                            state.byMonth.size,
                            state.byMonth.size,
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                Text(
                    text = formatMoneyPtBr(state.byMonth.sumOf { it.cents }),
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                )
            }
        }

        if (state.byMonth.isEmpty()) {
            val emptyStateTag = if (periodFilterActive) {
                "finance-empty-filtered"
            } else {
                "finance-empty-month"
            }
            EmptyFinanceState(
                icon = Icons.Outlined.Info,
                title = stringResource(
                    if (periodFilterActive) {
                        R.string.finance_month_empty_filtered_title
                    } else {
                        R.string.finance_month_empty_title
                    },
                ),
                description = stringResource(
                    if (periodFilterActive) {
                        R.string.finance_month_empty_filtered_description
                    } else {
                        R.string.finance_month_empty_description
                    },
                ),
                modifier = Modifier.testTag(emptyStateTag),
            )
        } else {
            var showAllMonths by rememberSaveable { mutableStateOf(false) }
            val visibleMonths = if (
                showAllMonths || state.byMonth.size <= FINANCE_TOP_VISIBLE
            ) {
                state.byMonth
            } else {
                state.byMonth.take(FINANCE_TOP_VISIBLE)
            }
            visibleMonths.forEach { month ->
                key(month.yearMonth) {
                    SpendingRow(
                        label = formatYearMonthPtBr(month.yearMonth),
                        cents = month.cents,
                        modifier = Modifier.testTag("finance-month-${month.yearMonth}"),
                    )
                }
            }
            if (state.byMonth.size > FINANCE_TOP_VISIBLE) {
                SeeAllButton(
                    showAll = showAllMonths,
                    count = state.byMonth.size,
                    onToggle = { showAllMonths = !showAllMonths },
                    tag = "finance-see-all-month",
                )
            }
        }

        AppActionButton(
            label = stringResource(R.string.finance_open_full_report),
            emphasis = ActionEmphasis.TERTIARY,
            onClick = onOpenSpendingReport,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .testTag("finance-open-report"),
        )
    }
}

@Composable
private fun SeeAllButton(
    showAll: Boolean,
    count: Int,
    onToggle: () -> Unit,
    tag: String,
) {
    TextButton(
        onClick = onToggle,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .testTag(tag),
    ) {
        Text(
            if (showAll) {
                stringResource(R.string.report_spending_see_less)
            } else {
                stringResource(R.string.report_spending_see_all, count)
            },
        )
    }
}

@Composable
private fun DisposalRowItem(
    entry: FinancialDisposal,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = "${DISPOSAL_DATE.format(entry.closedAt)} · ${entry.internalCode}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = stringResource(
                    if (entry.type == NegotiationType.SALE) {
                        R.string.finance_history_sale
                    } else {
                        R.string.finance_history_trade
                    },
                ),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
            )
        }
        Text(
            text = listOf(entry.manufacturerName, entry.modelName).joinToString(" · "),
            style = MaterialTheme.typography.bodyMedium,
        )
        val detail = listOfNotNull(
            entry.amount?.let { formatMoneyPtBr(it.cents) },
            entry.counterparty?.let {
                stringResource(R.string.finance_history_counterparty, it)
            },
            entry.receivedExemplarCode?.let {
                stringResource(R.string.finance_history_received, it)
            },
        ).joinToString(" · ")
        if (detail.isNotBlank()) {
            Text(
                text = detail,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

private val DISPOSAL_DATE: DateTimeFormatter =
    DateTimeFormatter.ofPattern("dd/MM/yyyy").withZone(ZoneId.systemDefault())

private fun applyDatePreset(
    preset: String,
    onFromChange: (String) -> Unit,
    onToChange: (String) -> Unit,
) {
    val today = LocalDate.now()
    val from = when (preset) {
        "thisMonth" -> today.withDayOfMonth(1)
        "lastMonth" -> today.minusMonths(1).withDayOfMonth(1)
        "last3" -> today.minusMonths(3).withDayOfMonth(1)
        else -> today
    }
    val to = when (preset) {
        "lastMonth" -> today.minusMonths(1).withDayOfMonth(today.minusMonths(1).lengthOfMonth())
        else -> today
    }
    val formatter = DateTimeFormatter.ofPattern("dd/MM/yyyy")
    onFromChange(from.format(formatter))
    onToChange(to.format(formatter))
}

private fun parseDateMillis(value: String): Long? {
    val date = br.com.diecastcollector.domain.model.IsoDate.parsePtBrOrNull(value)?.value
        ?: return null
    return date.atStartOfDay(java.time.ZoneOffset.UTC).toInstant().toEpochMilli()
}

private fun millisToPtBr(millis: Long): String {
    val date = Instant.ofEpochMilli(millis).atZone(java.time.ZoneOffset.UTC).toLocalDate()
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

private const val FINANCE_TOP_VISIBLE = 5

/**
 * Linha de gasto com rótulo à esquerda e valor à direita.
 *
 * O rótulo cede a largura (`weight`) e trunca em duas linhas: sem isso, um fabricante de
 * 40 caracteres em 360 dp com fonte ampliada empurrava o valor para fora da tela
 * (T331, FR-310).
 */
@Composable
private fun SpendingRow(
    label: String,
    cents: Long,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = formatMoneyPtBr(cents),
            style = MaterialTheme.typography.bodyMedium,
            maxLines = 1,
        )
    }
}

@Composable
private fun EmptyFinanceState(
    icon: ImageVector,
    title: String,
    modifier: Modifier = Modifier,
    description: String? = null,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(24.dp),
        )
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
            )
            description?.let { text ->
                Text(
                    text = text,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun FinancePreview() {
    DiecastTheme {
        FinanceContent(
            state = FinanceUiState(
                summary = FinanceSummary(
                    investedCents = 123_456,
                    estimatedCents = 90_000,
                    ownedExemplars = 7,
                    exemplarsWithValue = 5,
                    exemplarsWithoutValuation = 2,
                    latestValuationDate = "2026-11-10",
                ),
                byManufacturer = listOf(
                    SpendingSlice("Mattel", 100_000),
                    SpendingSlice("CKS", 23_456),
                ),
                bySeries = listOf(SpendingSlice("Car Culture", 80_000)),
                byCollection = listOf(SpendingSlice(null, 50_000)),
                byMonth = listOf(PeriodSpending("2026-11", 60_000)),
                loading = false,
            ),
            onFromChange = {},
            onToChange = {},
            onApplyPeriod = {},
            onClearPeriod = {},
        )
    }
}
