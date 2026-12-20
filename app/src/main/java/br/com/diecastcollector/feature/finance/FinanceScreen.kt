package br.com.diecastcollector.feature.finance

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AttachMoney
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.ui.graphics.Color
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import kotlinx.coroutines.launch
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import br.com.diecastcollector.R
import br.com.diecastcollector.ui.components.ActionEmphasis
import br.com.diecastcollector.ui.components.ActionPresentation
import br.com.diecastcollector.ui.components.AppActionButton
import br.com.diecastcollector.ui.components.AppActionDefaults
import br.com.diecastcollector.ui.components.HelpTopBarAction
import br.com.diecastcollector.domain.model.FinanceSummary
import br.com.diecastcollector.domain.model.FinancialDisposal
import br.com.diecastcollector.domain.model.FinancialHistory
import br.com.diecastcollector.domain.model.NegotiationType
import br.com.diecastcollector.domain.model.PeriodSpending
import br.com.diecastcollector.domain.model.SpendingSlice
import br.com.diecastcollector.ui.components.AdaptiveFieldPair
import br.com.diecastcollector.ui.components.MetricCard
import br.com.diecastcollector.ui.format.formatIsoDatePtBr
import br.com.diecastcollector.ui.format.formatMoneyPtBr
import br.com.diecastcollector.ui.format.formatYearMonthPtBr
import br.com.diecastcollector.ui.theme.DiecastTheme
import java.time.ZoneId
import java.time.format.DateTimeFormatter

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
        )
    }
}

@Composable
internal fun FinanceContent(
    state: FinanceUiState,
    onFromChange: (String) -> Unit,
    onToChange: (String) -> Unit,
    onApplyPeriod: () -> Unit,
    onClearPeriod: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scrollState = rememberScrollState()
    var focusedDateField by remember { mutableStateOf<String?>(null) }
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
            // Mesmo padrão de título da tela Ajustes: ícone da aba antes do texto.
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
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {

        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            MetricCard(
                label = stringResource(R.string.dashboard_metric_invested),
                value = formatMoneyPtBr(state.summary.investedCents),
                modifier = Modifier.weight(1f),
            )
            MetricCard(
                label = stringResource(R.string.dashboard_metric_estimated),
                value = formatMoneyPtBr(state.summary.estimatedCents),
                modifier = Modifier.weight(1f),
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            MetricCard(
                label = stringResource(R.string.dashboard_metric_difference),
                value = formatMoneyPtBr(state.summary.differenceCents),
                valueColor = if (state.summary.differenceCents < 0) {
                    MaterialTheme.colorScheme.error
                } else {
                    Color.Unspecified
                },
                modifier = Modifier.weight(1f),
            )
            MetricCard(
                label = stringResource(R.string.finance_average_cost),
                value = state.summary.averageCostCents
                    ?.let { formatMoneyPtBr(it) }
                    ?: stringResource(R.string.finance_average_none),
                modifier = Modifier.weight(1f),
            )
        }

        Text(
            text = stringResource(R.string.valuation_hint),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        state.summary.latestValuationDate?.let { date ->
            Text(
                text = stringResource(R.string.dashboard_estimate_until, formatIsoDatePtBr(date)),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (state.summary.exemplarsWithoutValuation > 0) {
            Text(
                text = stringResource(
                    R.string.dashboard_estimate_missing,
                    state.summary.exemplarsWithoutValuation,
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (state.summary.exemplarsWithoutValue > 0) {
            Text(
                text = pluralStringResource(
                    R.plurals.finance_average_note,
                    state.summary.exemplarsWithoutValue,
                    state.summary.exemplarsWithoutValue,
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        FinancialHistorySection(history = state.history)

        SpendingSection(
            title = stringResource(R.string.finance_spending_manufacturer),
            slices = state.byManufacturer,
        )
        SpendingSection(
            title = stringResource(R.string.finance_spending_series),
            slices = state.bySeries,
            emptyLabel = stringResource(R.string.finance_no_series),
        )
        SpendingSection(
            title = stringResource(R.string.finance_spending_collection),
            slices = state.byCollection,
            emptyLabel = stringResource(R.string.finance_no_collection),
        )

        Text(
            text = stringResource(R.string.finance_spending_month),
            style = MaterialTheme.typography.titleMedium,
        )
        // Par de datas lado a lado a partir da janela média; empilha em 360 dp/F (T338).
        AdaptiveFieldPair(
            first = { fieldModifier ->
                OutlinedTextField(
                    value = state.fromText,
                    onValueChange = onFromChange,
                    label = { Text(stringResource(R.string.finance_period_from)) },
                    singleLine = true,
                    modifier = fieldModifier.onFocusChanged { focusState ->
                        focusedDateField = if (focusState.isFocused) "from" else null
                    },
                )
            },
            second = { fieldModifier ->
                OutlinedTextField(
                    value = state.toText,
                    onValueChange = onToChange,
                    label = { Text(stringResource(R.string.finance_period_to)) },
                    singleLine = true,
                    modifier = fieldModifier.onFocusChanged { focusState ->
                        focusedDateField = if (focusState.isFocused) "to" else null
                    },
                )
            },
        )
        // Duas ações curtas: largura pelo conteúdo, sem dividir a linha em partes iguais
        // (seção 16, FR-4041). A sobra fica com o contêiner.
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(
                AppActionDefaults.Spacing,
                Alignment.End,
            ),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AppActionButton(
                label = stringResource(R.string.finance_period_apply),
                emphasis = ActionEmphasis.SECONDARY,
                onClick = {
                    keyboardController?.hide()
                    focusManager.clearFocus()
                    onApplyPeriod()
                },
                presentation = ActionPresentation.COMPACT,
            )
            AppActionButton(
                label = stringResource(R.string.finance_period_clear),
                emphasis = ActionEmphasis.SECONDARY,
                onClick = onClearPeriod,
                presentation = ActionPresentation.COMPACT,
            )
        }
        if (state.byMonth.isEmpty()) {
            EmptySpending()
        } else {
            var showAllMonths by rememberSaveable { mutableStateOf(false) }
            val visibleMonths = if (showAllMonths || state.byMonth.size <= FINANCE_TOP_VISIBLE) {
                state.byMonth
            } else {
                state.byMonth.take(FINANCE_TOP_VISIBLE)
            }
            visibleMonths.forEach { month ->
                SpendingRow(
                    label = formatYearMonthPtBr(month.yearMonth),
                    cents = month.cents,
                )
            }
            if (state.byMonth.size > FINANCE_TOP_VISIBLE) {
                TextButton(
                    onClick = { showAllMonths = !showAllMonths },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp),
                ) {
                    Text(
                        if (showAllMonths) {
                            stringResource(R.string.report_spending_see_less)
                        } else {
                            stringResource(R.string.report_spending_see_all, state.byMonth.size)
                        },
                    )
                }
            }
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
    Text(
        text = stringResource(R.string.finance_history_title),
        style = MaterialTheme.typography.titleMedium,
    )
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        MetricCard(
            label = stringResource(R.string.finance_history_sales),
            value = formatMoneyPtBr(history.salesCents),
            modifier = Modifier.weight(1f),
        )
        MetricCard(
            label = stringResource(R.string.finance_history_trades),
            value = stringResource(
                R.string.finance_history_trades_value,
                history.tradeCount,
            ),
            modifier = Modifier.weight(1f),
        )
    }
    Text(
        text = stringResource(R.string.finance_history_hint),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    if (history.entries.isEmpty()) {
        Text(
            text = stringResource(R.string.finance_history_empty),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    } else {
        var showAll by rememberSaveable { mutableStateOf(false) }
        val visible = if (showAll || history.entries.size <= FINANCE_TOP_VISIBLE) {
            history.entries
        } else {
            history.entries.take(FINANCE_TOP_VISIBLE)
        }
        visible.forEach { entry -> DisposalRowItem(entry) }
        if (history.entries.size > FINANCE_TOP_VISIBLE) {
            TextButton(
                onClick = { showAll = !showAll },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp),
            ) {
                Text(
                    if (showAll) {
                        stringResource(R.string.report_spending_see_less)
                    } else {
                        stringResource(R.string.report_spending_see_all, history.entries.size)
                    },
                )
            }
        }
    }
}

@Composable
private fun DisposalRowItem(entry: FinancialDisposal) {
    Column(
        modifier = Modifier.fillMaxWidth(),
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

private const val FINANCE_TOP_VISIBLE = 5

@Composable
private fun SpendingSection(
    title: String,
    slices: List<SpendingSlice>,
    emptyLabel: String? = null,
) {
    var showAll by rememberSaveable { mutableStateOf(false) }
    val visible = if (showAll || slices.size <= FINANCE_TOP_VISIBLE) {
        slices
    } else {
        slices.take(FINANCE_TOP_VISIBLE)
    }
    Text(text = title, style = MaterialTheme.typography.titleMedium)
    if (slices.isEmpty()) {
        EmptySpending()
    } else {
        visible.forEach { slice ->
            SpendingRow(
                label = slice.label ?: emptyLabel.orEmpty(),
                cents = slice.cents,
            )
        }
        if (slices.size > FINANCE_TOP_VISIBLE) {
            TextButton(
                onClick = { showAll = !showAll },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp),
            ) {
                Text(
                    if (showAll) {
                        stringResource(R.string.report_spending_see_less)
                    } else {
                        stringResource(R.string.report_spending_see_all, slices.size)
                    },
                )
            }
        }
    }
}

/**
 * Linha de gasto com rótulo à esquerda e valor à direita.
 *
 * O rótulo cede a largura (`weight`) e trunca em duas linhas: sem isso, um fabricante de
 * 40 caracteres em 360 dp com fonte ampliada empurrava o valor para fora da tela
 * (T331, FR-310).
 */
@Composable
private fun SpendingRow(label: String, cents: Long) {
    Row(
        modifier = Modifier.fillMaxWidth(),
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
        Text(text = formatMoneyPtBr(cents), style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun EmptySpending() {
    Text(
        text = stringResource(R.string.finance_spending_empty),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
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
                byManufacturer = listOf(SpendingSlice("Mattel", 100_000)),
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
