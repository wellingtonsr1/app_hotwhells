@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class, androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package br.com.diecastcollector.feature.settings

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.DateRange
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import br.com.diecastcollector.R
import br.com.diecastcollector.data.diagnostics.DiagnosticCategory
import br.com.diecastcollector.data.diagnostics.DiagnosticEventDetail
import br.com.diecastcollector.data.diagnostics.DiagnosticEventSummary
import br.com.diecastcollector.data.diagnostics.DiagnosticLevel
import br.com.diecastcollector.data.diagnostics.DiagnosticLevelFilter
import br.com.diecastcollector.data.diagnostics.DiagnosticsFilter
import br.com.diecastcollector.data.diagnostics.DiagnosticsPeriod
import br.com.diecastcollector.data.diagnostics.DiagnosticsSummary
import br.com.diecastcollector.data.diagnostics.IntegrityLastRun
import br.com.diecastcollector.data.diagnostics.LastBackupState
import br.com.diecastcollector.data.diagnostics.LastRestoreState
import br.com.diecastcollector.domain.model.DatabaseIntegrity
import br.com.diecastcollector.domain.backup.ReportEntity
import br.com.diecastcollector.domain.model.IsoDate
import br.com.diecastcollector.domain.model.IntegrityState
import br.com.diecastcollector.ui.components.FilterChip
import br.com.diecastcollector.ui.components.HelpTopBarAction
import br.com.diecastcollector.ui.components.SubscreenTopBar
import br.com.diecastcollector.ui.components.formMaxWidth
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@Composable
public fun DiagnosticsRoute(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: DiagnosticsViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsState()

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument(DIAGNOSTICS_EXPORT_MIME),
    ) { uri -> uri?.let(viewModel::exportDiagnostics) }

    DiagnosticsContent(
        state = state,
        onBack = onBack,
        onApplyFilter = viewModel::applyFilter,
        onLoadMore = viewModel::loadMore,
        onOpenDetail = viewModel::openDetail,
        onCloseDetail = viewModel::closeDetail,
        onExport = { exportLauncher.launch(diagnosticsExportFileName()) },
        onRunIntegrity = viewModel::runIntegrityCheck,
        modifier = modifier,
    )

    state.detail?.let { detail ->
        DiagnosticDetailDialog(detail = detail, onDismiss = viewModel::closeDetail)
    }
}

@Composable
public fun DiagnosticsContent(
    state: DiagnosticsScreenState,
    onBack: () -> Unit,
    onApplyFilter: (DiagnosticsFilter) -> Unit,
    onLoadMore: () -> Unit,
    onOpenDetail: (String) -> Unit,
    onCloseDetail: () -> Unit,
    onExport: () -> Unit,
    onRunIntegrity: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
        SubscreenTopBar(
            title = stringResource(R.string.diagnostics_screen_title),
            onBack = onBack,
            backContentDescription = stringResource(R.string.action_back),
            actions = { HelpTopBarAction() },
        )
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .weight(1f),
            contentAlignment = Alignment.TopCenter,
        ) {
            val contentWidth = minOf(maxWidth, formMaxWidth)
            LazyColumn(
                modifier = Modifier
                    .width(contentWidth)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item { DiagnosticsSummaryCard(state.summary, state.filter.period) }
                item {
                    DiagnosticsIntegrityCard(
                        running = state.integrityRunning,
                        last = state.integrityLast,
                        result = state.integrityResult,
                        failed = state.integrityFailed,
                        onRun = onRunIntegrity,
                    )
                }
                item { DiagnosticsBackupCard(state.backupLast) }
                item { DiagnosticsRestoreCard(state.restoreLast) }
                item { DiagnosticsEventsCard(state, onApplyFilter) }
                if (state.loading) {
                    item { LoadingIndicator() }
                }
                if (state.events.isEmpty() && !state.loading) {
                    item { EmptyState(text = stringResource(R.string.diagnostics_empty_filtered)) }
                }
                items(state.events, key = { it.eventId }) { event ->
                    EventLogItem(event = event, onClick = { onOpenDetail(event.eventId) })
                }
                if (state.hasMore) {
                    item {
                        TextButton(
                            onClick = onLoadMore,
                            colors = ButtonDefaults.textButtonColors(
                                contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            ),
                        ) {
                            Text(text = stringResource(R.string.diagnostics_load_more))
                        }
                    }
                }
                if (state.loadingMore) {
                    item { LoadingIndicator() }
                }
                item {
                    DiagnosticsExportCard(
                        onExport = onExport,
                        exporting = state.exporting,
                        result = state.exportResult,
                    )
                }
            }
        }
    }
}

@Composable
private fun LoadingIndicator() {
    val description = stringResource(R.string.diagnostics_loading)
    CircularProgressIndicator(
        modifier = Modifier.semantics { contentDescription = description },
    )
}

@Composable
private fun EmptyState(text: String) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        border = CardDefaults.outlinedCardBorder(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun DiagnosticsCard(
    title: String,
    trailing: @Composable (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        border = CardDefaults.outlinedCardBorder(),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier
                        .weight(1f)
                        .semantics { heading() },
                )
                trailing?.invoke()
            }
            Spacer(Modifier.height(12.dp))
            content()
        }
    }
}

/** Status colors follow the app palette and change with the theme (contrast). */
private enum class StatusTone(val light: Long, val dark: Long) {
    SUCCESS(0xFF2E7D32, 0xFF81C784),
    WARNING(0xFFB26A00, 0xFFFFB74D),
    ERROR(0xFFD3242B, 0xFFE57373),
    NEUTRAL(0xFF6B6B6B, 0xFF9E9E9E),
    INFO(0xFF006874, 0xFF4FC3F7),
}

@Composable
private fun StatusTone.color(): Color {
    val darkTheme = MaterialTheme.colorScheme.background.luminance() < 0.5f
    return Color(if (darkTheme) dark else light)
}

@Composable
private fun DiagnosticsSummaryCard(summary: DiagnosticsSummary, period: DiagnosticsPeriod) {
    DiagnosticsCard(
        title = stringResource(R.string.diagnostics_summary_title),
        trailing = {
            Text(
                text = periodLabel(period),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        },
    ) {
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            MetricBox(
                label = stringResource(R.string.diagnostics_total_events),
                value = summary.eventCount.toString(),
                modifier = Modifier.weight(1f),
            )
            MetricBox(
                label = stringResource(R.string.diagnostics_errors),
                value = summary.errorCount.toString(),
                valueColor = StatusTone.ERROR.color(),
                borderColor = StatusTone.ERROR.color(),
                modifier = Modifier.weight(1f),
            )
            MetricBox(
                label = stringResource(R.string.diagnostics_warnings),
                value = summary.warningCount.toString(),
                valueColor = StatusTone.WARNING.color(),
                borderColor = StatusTone.WARNING.color(),
                modifier = Modifier.weight(1f),
            )
        }
        Spacer(Modifier.height(12.dp))
        KeyValueRow(
            label = stringResource(R.string.diagnostics_newest),
            value = formatInstant(summary.newestTimestamp),
        )
        KeyValueRow(
            label = stringResource(R.string.diagnostics_oldest),
            value = formatInstant(summary.oldestTimestamp),
        )
        if (summary.eventCount == 0) {
            Spacer(Modifier.height(8.dp))
            Text(
                text = stringResource(R.string.diagnostics_empty),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun periodLabel(period: DiagnosticsPeriod): String = when (period) {
    DiagnosticsPeriod.All -> stringResource(R.string.diagnostics_period_all)
    DiagnosticsPeriod.Today -> stringResource(R.string.diagnostics_period_today)
    DiagnosticsPeriod.Last7Days -> stringResource(R.string.diagnostics_period_7)
    DiagnosticsPeriod.Last30Days -> stringResource(R.string.diagnostics_period_30)
    is DiagnosticsPeriod.Custom -> stringResource(R.string.diagnostics_period_custom)
}

@Composable
private fun MetricBox(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    valueColor: Color = MaterialTheme.colorScheme.onSurface,
    borderColor: Color? = null,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .then(
                if (borderColor != null) Modifier.border(1.dp, borderColor, RoundedCornerShape(12.dp))
                else Modifier,
            )
            .padding(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = valueColor,
        )
    }
}

@Composable
private fun DiagnosticsIntegrityCard(
    running: Boolean,
    last: IntegrityLastRun?,
    result: DatabaseIntegrity?,
    failed: Boolean,
    onRun: () -> Unit,
) {
    var showDetails by remember { mutableStateOf(false) }
    DiagnosticsCard(
        title = stringResource(R.string.diagnostics_integrity_title),
        trailing = {
            last?.let { run ->
                IntegrityBadge(state = run.state)
            }
        },
    ) {
        last?.let { run ->
            Column(
                modifier = Modifier.semantics(mergeDescendants = true) {
                    liveRegion = LiveRegionMode.Polite
                },
            ) {
                Text(
                    text = pluralStringResource(
                        R.plurals.diagnostics_inconsistencias_line,
                        run.issueCount,
                        run.issueCount,
                        run.violationCount,
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = stringResource(
                        R.string.diagnostics_ausentes_orfas,
                        run.missingPhotos,
                        run.orphanPhotos,
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(Modifier.height(12.dp))
        }
        if (running) {
            val runningDescription = stringResource(R.string.diagnostics_integrity_running)
            Row(verticalAlignment = Alignment.CenterVertically) {
                CircularProgressIndicator(
                    modifier = Modifier
                        .size(18.dp)
                        .semantics { contentDescription = runningDescription },
                    strokeWidth = 2.dp,
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.diagnostics_integrity_running),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(Modifier.height(8.dp))
        }
        OutlinedActionButton(
            text = stringResource(R.string.diagnostics_run_integrity),
            onClick = onRun,
            enabled = !running,
        )
        if (failed && !running) {
            Spacer(Modifier.height(8.dp))
            Text(
                text = stringResource(R.string.diagnostics_integrity_error),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            )
        }
        last?.let {
            Spacer(Modifier.height(8.dp))
            Text(
                text = stringResource(R.string.diagnostics_integrity_last),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(4.dp))
            DetailLink(onClick = { showDetails = true })
        }
        if (showDetails) {
            val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
            ModalBottomSheet(
                onDismissRequest = { showDetails = false },
                sheetState = sheetState,
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    SheetHeader(
                        title = stringResource(R.string.diagnostics_details_integrity_title),
                        onDismiss = { showDetails = false },
                    )
                    Spacer(Modifier.height(12.dp))
                    result?.items?.forEach { item ->
                        Text(text = "${item.kind}: ${item.passed}")
                    }
                    last?.let { run ->
                        Text(text = "${stringResource(R.string.diagnostics_estado)}: ${integrityStateLabel(run.state)}")
                        Text(text = "${stringResource(R.string.diagnostics_inconsistencias)}: ${run.issueCount}")
                        Text(text = "${stringResource(R.string.diagnostics_violacoes)}: ${run.violationCount}")
                    }
                    Spacer(Modifier.height(16.dp))
                    OutlinedActionButton(
                        text = stringResource(R.string.common_close),
                        onClick = { showDetails = false },
                    )
                }
            }
        }
    }
}

@Composable
private fun DetailLink(onClick: () -> Unit) {
    TextButton(
        onClick = onClick,
        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.onSurfaceVariant),
    ) { Text(text = stringResource(R.string.diagnostics_see_details)) }
}

@Composable
private fun SheetHeader(title: String, onDismiss: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier
                .weight(1f)
                .semantics { heading() },
        )
        IconButton(onClick = onDismiss) {
            Icon(
                imageVector = Icons.Filled.Close,
                contentDescription = stringResource(R.string.common_close),
            )
        }
    }
}

@Composable
private fun IntegrityBadge(state: IntegrityState) {
    val tone = when (state) {
        IntegrityState.INTACT -> StatusTone.SUCCESS
        IntegrityState.ATTENTION -> StatusTone.WARNING
        IntegrityState.FAILED -> StatusTone.ERROR
        IntegrityState.NOT_COMPLETED -> StatusTone.NEUTRAL
    }
    val color = tone.color()
    val label = integrityStateLabel(state)
    Surface(
        shape = RoundedCornerShape(50),
        color = Color.Transparent,
        border = BorderStroke(1.dp, color),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(RoundedCornerShape(50))
                    .background(color),
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = color,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}

@Composable
private fun integrityStateLabel(state: IntegrityState): String = when (state) {
    IntegrityState.INTACT -> stringResource(R.string.diagnostics_state_intact)
    IntegrityState.ATTENTION -> stringResource(R.string.diagnostics_state_attention)
    IntegrityState.FAILED -> stringResource(R.string.diagnostics_state_failed)
    IntegrityState.NOT_COMPLETED -> stringResource(R.string.diagnostics_state_not_completed)
}

@Composable
private fun resultStateLabel(raw: String?): String? {
    if (raw.isNullOrBlank()) return null
    val res = when (raw.trim().lowercase()) {
        "success" -> R.string.diagnostics_result_success
        "failure", "failed", "failed_rollback" -> R.string.diagnostics_result_fail
        "cancelled", "canceled" -> R.string.diagnostics_result_cancelled
        "interrupted" -> R.string.diagnostics_result_interrupted
        "ok" -> R.string.diagnostics_result_ok
        "warn" -> R.string.diagnostics_level_warn
        "intact" -> R.string.diagnostics_state_intact
        "attention" -> R.string.diagnostics_state_attention
        "not_completed" -> R.string.diagnostics_state_not_completed
        "validated" -> R.string.diagnostics_result_validated
        "invalid" -> R.string.diagnostics_result_invalid
        else -> null
    }
    return res?.let { stringResource(it) } ?: raw
}

@Composable
private fun modeLabel(raw: String?): String? {
    if (raw.isNullOrBlank()) return null
    val res = when (raw.trim().lowercase()) {
        "replace" -> R.string.diagnostics_mode_replace
        "merge" -> R.string.diagnostics_mode_merge
        else -> null
    }
    return res?.let { stringResource(it) } ?: raw
}

@Composable
private fun checkLabel(code: String): String = when (code.trim().uppercase()) {
    "FORMAT" -> stringResource(R.string.diagnostics_check_format)
    "SCHEMA" -> stringResource(R.string.diagnostics_check_schema)
    "STRUCTURE" -> stringResource(R.string.diagnostics_check_structure)
    "DATABASE" -> stringResource(R.string.diagnostics_check_database)
    "FOREIGN_KEYS", "FK" -> stringResource(R.string.diagnostics_check_foreign_keys)
    "COUNTS" -> stringResource(R.string.diagnostics_check_counts)
    "PHOTOS" -> stringResource(R.string.diagnostics_check_photos)
    else -> code
}

@Composable
private fun checkStatusLabel(status: String): String = when (status.trim().uppercase()) {
    "OK" -> stringResource(R.string.diagnostics_ok)
    "WARN" -> stringResource(R.string.diagnostics_check_warn)
    "FAIL" -> stringResource(R.string.diagnostics_check_fail)
    else -> status
}

@Composable
private fun checksText(raw: String?): String {
    val parts = raw.orEmpty().split(Regex("\\s+")).filter { it.contains(':') }
    val labels = parts.map { part ->
        val separator = part.indexOf(':')
        "${checkLabel(part.substring(0, separator))}: ${checkStatusLabel(part.substring(separator + 1))}"
    }
    return labels.joinToString(" · ")
}

@Composable
private fun DiagnosticsBackupCard(last: LastBackupState?) {
    var showDetails by remember { mutableStateOf(false) }
    DiagnosticsCard(title = stringResource(R.string.diagnostics_last_backup_title)) {
        last?.let { run ->
            KeyValueRow(label = stringResource(R.string.diagnostics_data), value = formatInstant(run.checkedAt))
            val resultText = resultStateLabel(run.resultState)
            KeyValueRow(
                label = stringResource(R.string.diagnostics_resultado),
                value = resultText ?: stringResource(R.string.diagnostics_no_record),
                valueColor = if (resultText == null) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                italic = resultText == null,
            )
            run.validationChecks?.takeIf { it.isNotBlank() }?.let {
                KeyValueRow(label = stringResource(R.string.diagnostics_verificacoes), value = checksText(it))
            }
            if (run.warningCount > 0) {
                KeyValueRow(label = stringResource(R.string.diagnostics_warnings), value = run.warningCount.toString())
            }
            if (run.missingCount > 0) {
                KeyValueRow(label = stringResource(R.string.diagnostics_fotos_ausentes), value = run.missingCount.toString())
            }
            Spacer(Modifier.height(8.dp))
            DetailLink(onClick = { showDetails = true })
        } ?: EmptyHint()
        if (showDetails && last != null) {
            val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
            ModalBottomSheet(
                onDismissRequest = { showDetails = false },
                sheetState = sheetState,
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    SheetHeader(
                        title = stringResource(R.string.diagnostics_details_backup_title),
                        onDismiss = { showDetails = false },
                    )
                    Spacer(Modifier.height(12.dp))
                    Text(text = "${stringResource(R.string.diagnostics_data)}: ${formatInstant(last.checkedAt)}")
                    Text(text = "${stringResource(R.string.diagnostics_resultado)}: ${resultStateLabel(last.resultState) ?: stringResource(R.string.diagnostics_no_record)}")
                    last.validationChecks?.takeIf { it.isNotBlank() }?.let {
                        Text(text = "${stringResource(R.string.diagnostics_verificacoes)}: ${checksText(it)}")
                    }
                    Text(text = "${stringResource(R.string.diagnostics_warnings)}: ${last.warningCount}")
                    Text(text = "${stringResource(R.string.diagnostics_fotos_ausentes)}: ${last.missingCount}")
                    Spacer(Modifier.height(16.dp))
                    OutlinedActionButton(
                        text = stringResource(R.string.common_close),
                        onClick = { showDetails = false },
                    )
                }
            }
        }
    }
}

@Composable
private fun EmptyHint() {
    Text(
        text = stringResource(R.string.diagnostics_nenhuma),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
private fun DiagnosticsRestoreCard(last: LastRestoreState?) {
    var showDetails by remember { mutableStateOf(false) }
    DiagnosticsCard(title = stringResource(R.string.diagnostics_last_restore_title)) {
        last?.let { run ->
            KeyValueRow(label = stringResource(R.string.diagnostics_data), value = formatInstant(run.checkedAt))
            KeyValueRow(label = stringResource(R.string.diagnostics_modo), value = modeLabel(run.mode) ?: "—")
            val resultText = resultStateLabel(run.resultState)
                ?: if (run.interrupted) stringResource(R.string.diagnostics_interrupted_message) else "—"
            KeyValueRow(
                label = stringResource(R.string.diagnostics_resultado),
                value = resultText,
                valueColor = restoreResultTone(run).color(),
            )
            val beforeTotal = totalOfCounts(run.beforeCounts)
            val afterTotal = totalOfCounts(run.afterCounts)
            if (run.beforeCounts?.isNotBlank() == true || run.afterCounts?.isNotBlank() == true) {
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    MetricBox(
                        label = stringResource(R.string.diagnostics_antes),
                        value = beforeTotal?.toString() ?: "—",
                        modifier = Modifier.weight(1f),
                    )
                    MetricBox(
                        label = stringResource(R.string.diagnostics_depois),
                        value = afterTotal?.toString() ?: "—",
                        modifier = Modifier.weight(1f),
                    )
                }
            }
            run.restoredPhotos?.let {
                KeyValueRow(label = stringResource(R.string.diagnostics_fotografias), value = it.toString())
            }
            if (run.warningCount > 0) {
                KeyValueRow(label = stringResource(R.string.diagnostics_warnings), value = run.warningCount.toString())
            }
            run.preserved?.let {
                KeyValueRow(
                    label = stringResource(R.string.diagnostics_preservado),
                    value = stringResource(
                        if (it) R.string.diagnostics_preserved_yes else R.string.diagnostics_preserved_no,
                    ),
                )
            }
            if (run.interrupted) {
                KeyValueRow(
                    label = stringResource(R.string.diagnostics_interrompida),
                    value = stringResource(R.string.diagnostics_interrupted_message),
                )
            }
            Spacer(Modifier.height(8.dp))
            DetailLink(onClick = { showDetails = true })
        } ?: EmptyHint()
        if (showDetails && last != null) {
            val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
            ModalBottomSheet(
                onDismissRequest = { showDetails = false },
                sheetState = sheetState,
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    SheetHeader(
                        title = stringResource(R.string.diagnostics_details_restore_title),
                        onDismiss = { showDetails = false },
                    )
                    Spacer(Modifier.height(12.dp))
                    Text(text = "${stringResource(R.string.diagnostics_data)}: ${formatInstant(last.checkedAt)}")
                    Text(text = "${stringResource(R.string.diagnostics_modo)}: ${modeLabel(last.mode) ?: ""}")
                    Text(
                        text = "${stringResource(R.string.diagnostics_resultado)}: ${resultStateLabel(last.resultState) ?: ""}",
                        color = restoreResultTone(last).color(),
                    )
                    last.beforeCounts?.takeIf { it.isNotBlank() }?.let { raw ->
                        Spacer(Modifier.height(8.dp))
                        Text(text = stringResource(R.string.diagnostics_antes))
                        countsToList(raw).forEach { (key, value) ->
                            Text(text = "  ${labelForCountKey(key)}: $value", style = MaterialTheme.typography.bodySmall)
                        }
                        Text(
                            text = "  ${stringResource(R.string.diagnostics_total)}: ${totalOfCounts(raw)}",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    last.afterCounts?.takeIf { it.isNotBlank() }?.let { raw ->
                        Spacer(Modifier.height(4.dp))
                        Text(text = stringResource(R.string.diagnostics_depois))
                        countsToList(raw).forEach { (key, value) ->
                            Text(text = "  ${labelForCountKey(key)}: $value", style = MaterialTheme.typography.bodySmall)
                        }
                        Text(
                            text = "  ${stringResource(R.string.diagnostics_total)}: ${totalOfCounts(raw)}",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    last.restoredPhotos?.let {
                        Text(text = "${stringResource(R.string.diagnostics_fotografias)}: $it")
                    }
                    Text(text = "${stringResource(R.string.diagnostics_warnings)}: ${last.warningCount}")
                    last.preserved?.let {
                        Text(
                            text = "${stringResource(R.string.diagnostics_preservado)}: " +
                                stringResource(
                                    if (it) R.string.diagnostics_preserved_yes else R.string.diagnostics_preserved_no,
                                ),
                        )
                    }
                    if (last.interrupted) Text(text = stringResource(R.string.diagnostics_interrupted_message))
                    Spacer(Modifier.height(16.dp))
                    OutlinedActionButton(
                        text = stringResource(R.string.common_close),
                        onClick = { showDetails = false },
                    )
                }
            }
        }
    }
}

@Composable
private fun restoreResultTone(run: LastRestoreState): StatusTone =
    if (run.interrupted) StatusTone.WARNING
    else when (run.resultState?.trim()?.lowercase()) {
        "success", "ok", "validated", "intact" -> StatusTone.SUCCESS
        "cancelled", "canceled" -> StatusTone.WARNING
        "failure", "failed", "failed_rollback", "invalid" -> StatusTone.ERROR
        else -> StatusTone.NEUTRAL
    }

private fun totalOfCounts(raw: String?): Int? {
    if (raw.isNullOrBlank()) return null
    return raw.split(Regex("\\s+"))
        .sumOf { part ->
            val separator = part.indexOf(':')
            if (separator < 0) 0 else part.substring(separator + 1).toIntOrNull() ?: 0
        }
}

private fun countsToList(raw: String): List<Pair<String, String>> =
    raw.split(Regex("\\s+")).mapNotNull { part ->
        val separator = part.indexOf(':')
        if (separator <= 0) null else part.substring(0, separator) to part.substring(separator + 1)
    }

private fun labelForCountKey(key: String): String =
    ReportEntity.canonical.firstOrNull { it.key == key }?.label ?: key


@Composable
private fun KeyValueRow(
    label: String,
    value: String,
    valueColor: Color = MaterialTheme.colorScheme.onSurface,
    italic: Boolean = false,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            color = valueColor,
            textAlign = TextAlign.End,
            fontStyle = if (italic) androidx.compose.ui.text.font.FontStyle.Italic else androidx.compose.ui.text.font.FontStyle.Normal,
        )
    }
}

@Composable
private fun OutlinedActionButton(
    text: String,
    onClick: () -> Unit,
    enabled: Boolean = true,
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = text,
                textAlign = TextAlign.Center,
                color = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
            )
        }
    }
}

@Composable
private fun DiagnosticsEventsCard(
    state: DiagnosticsScreenState,
    onApplyFilter: (DiagnosticsFilter) -> Unit,
) {
    var showCustomPeriod by remember { mutableStateOf(false) }
    var showCategorySheet by remember { mutableStateOf(false) }
    var datePickerField by remember { mutableStateOf<String?>(null) }
    var customFrom by remember { mutableStateOf("") }
    var customTo by remember { mutableStateOf("") }

    DiagnosticsCard(
        title = stringResource(R.string.diagnostics_events_title),
        trailing = {
            Text(
                text = pluralStringResource(
                    R.plurals.diagnostics_event_count,
                    state.totalFound,
                    state.totalFound,
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        },
    ) {
        // Level filter pills
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            FilterPill(
                label = stringResource(R.string.diagnostics_filter_all),
                selected = state.filter.level == DiagnosticLevelFilter.ALL,
                onClick = { onApplyFilter(state.filter.copy(level = DiagnosticLevelFilter.ALL)) },
            )
            FilterPill(
                label = stringResource(R.string.diagnostics_filter_info),
                selected = state.filter.level == DiagnosticLevelFilter.INFO,
                onClick = { onApplyFilter(state.filter.copy(level = DiagnosticLevelFilter.INFO)) },
            )
            FilterPill(
                label = stringResource(R.string.diagnostics_filter_warn),
                selected = state.filter.level == DiagnosticLevelFilter.WARN,
                onClick = { onApplyFilter(state.filter.copy(level = DiagnosticLevelFilter.WARN)) },
            )
            FilterPill(
                label = stringResource(R.string.diagnostics_filter_error),
                selected = state.filter.level == DiagnosticLevelFilter.ERROR,
                onClick = { onApplyFilter(state.filter.copy(level = DiagnosticLevelFilter.ERROR)) },
            )
        }
        Spacer(Modifier.height(8.dp))
        // Period filter pills
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            FilterPill(
                label = stringResource(R.string.diagnostics_period_all),
                selected = state.filter.period == DiagnosticsPeriod.All,
                onClick = { onApplyFilter(state.filter.copy(period = DiagnosticsPeriod.All)) },
            )
            FilterPill(
                label = stringResource(R.string.diagnostics_period_today),
                selected = state.filter.period == DiagnosticsPeriod.Today,
                onClick = { onApplyFilter(state.filter.copy(period = DiagnosticsPeriod.Today)) },
            )
            FilterPill(
                label = stringResource(R.string.diagnostics_period_7),
                selected = state.filter.period == DiagnosticsPeriod.Last7Days,
                onClick = { onApplyFilter(state.filter.copy(period = DiagnosticsPeriod.Last7Days)) },
            )
            FilterPill(
                label = stringResource(R.string.diagnostics_period_30),
                selected = state.filter.period == DiagnosticsPeriod.Last30Days,
                onClick = { onApplyFilter(state.filter.copy(period = DiagnosticsPeriod.Last30Days)) },
            )
            FilterPill(
                label = stringResource(R.string.diagnostics_period_custom),
                selected = state.filter.period is DiagnosticsPeriod.Custom,
                onClick = { showCustomPeriod = true },
            )
        }
        Spacer(Modifier.height(8.dp))
        // Category filter button + sheet
        val currentCategory = state.filter.category?.let { categoryLabel(it) }
            ?: stringResource(R.string.diagnostics_category_all)
        OutlinedActionButton(
            text = stringResource(R.string.diagnostics_category_button, currentCategory),
            onClick = { showCategorySheet = true },
        )
        if (showCategorySheet) {
            val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
            ModalBottomSheet(
                onDismissRequest = { showCategorySheet = false },
                sheetState = sheetState,
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    SheetHeader(
                        title = stringResource(R.string.diagnostics_category_sheet_title),
                        onDismiss = { showCategorySheet = false },
                    )
                    Spacer(Modifier.height(12.dp))
                    CategoryOption(
                        label = stringResource(R.string.diagnostics_category_all),
                        selected = state.filter.category == null,
                        onClick = {
                            onApplyFilter(state.filter.copy(category = null))
                            showCategorySheet = false
                        },
                    )
                    DiagnosticCategory.entries.forEach { category ->
                        CategoryOption(
                            label = categoryLabel(category),
                            selected = state.filter.category == category,
                            onClick = {
                                onApplyFilter(state.filter.copy(category = category))
                                showCategorySheet = false
                            },
                        )
                    }
                }
            }
        }

        if (showCustomPeriod) {
            AlertDialog(
                onDismissRequest = { showCustomPeriod = false },
                title = { Text(stringResource(R.string.diagnostics_period_custom_title)) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        OutlinedTextField(
                            value = customFrom,
                            onValueChange = { customFrom = formatDateMask(it) },
                            label = { Text(stringResource(R.string.diagnostics_period_from)) },
                            placeholder = { Text(stringResource(R.string.common_date_placeholder)) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            trailingIcon = {
                                IconButton(onClick = { datePickerField = "from" }) {
                                    Icon(Icons.Outlined.DateRange, contentDescription = null)
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                        )
                        OutlinedTextField(
                            value = customTo,
                            onValueChange = { customTo = formatDateMask(it) },
                            label = { Text(stringResource(R.string.diagnostics_period_to)) },
                            placeholder = { Text(stringResource(R.string.common_date_placeholder)) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            trailingIcon = {
                                IconButton(onClick = { datePickerField = "to" }) {
                                    Icon(Icons.Outlined.DateRange, contentDescription = null)
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                },
                confirmButton = {
                    TextButton(onClick = {
                        val from = IsoDate.parsePtBrOrNull(customFrom)?.value
                        val to = IsoDate.parsePtBrOrNull(customTo)?.value
                        onApplyFilter(state.filter.copy(period = DiagnosticsPeriod.Custom(from, to)))
                        showCustomPeriod = false
                    }) { Text(stringResource(R.string.diagnostics_ok)) }
                },
                dismissButton = {
                    TextButton(onClick = { showCustomPeriod = false }) { Text(stringResource(R.string.common_cancel)) }
                },
            )
        }

        datePickerField?.let { field ->
            val initialMillis = parseDateMillis(if (field == "from") customFrom else customTo)
            val pickerState = rememberDatePickerState(initialSelectedDateMillis = initialMillis)
            DatePickerDialog(
                onDismissRequest = { datePickerField = null },
                confirmButton = {
                    TextButton(onClick = {
                        pickerState.selectedDateMillis?.let { millis ->
                            val text = millisToPtBr(millis)
                            if (field == "from") customFrom = text else customTo = text
                        }
                        datePickerField = null
                    }) { Text(stringResource(R.string.diagnostics_ok)) }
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
}

private fun parseDateMillis(value: String): Long? {
    val date = IsoDate.parsePtBrOrNull(value)?.value ?: return null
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

@Composable
private fun categoryLabel(category: DiagnosticCategory): String = when (category) {
    DiagnosticCategory.APP -> stringResource(R.string.diagnostics_category_app)
    DiagnosticCategory.DATA -> stringResource(R.string.diagnostics_category_data)
    DiagnosticCategory.IMPORT -> stringResource(R.string.diagnostics_category_import)
    DiagnosticCategory.BACKUP -> stringResource(R.string.diagnostics_category_backup)
    DiagnosticCategory.RECOGNITION -> stringResource(R.string.diagnostics_category_recognition)
    DiagnosticCategory.UI -> stringResource(R.string.diagnostics_category_ui)
    DiagnosticCategory.SECURITY -> stringResource(R.string.diagnostics_category_security)
    DiagnosticCategory.DIAGNOSTICS -> stringResource(R.string.diagnostics_category_diagnostics)
}

@Composable
private fun CategoryOption(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onClick)
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(RoundedCornerShape(50))
                .background(if (selected) tint else Color.Transparent)
                .border(1.dp, tint, RoundedCornerShape(50)),
        )
        Spacer(Modifier.width(12.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
        )
    }
}

@Composable
private fun FilterPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(text = label, style = MaterialTheme.typography.labelSmall) },
    )
}

@Composable
private fun EventLogItem(
    event: DiagnosticEventSummary,
    onClick: () -> Unit,
) {
    val (badgeRes, tone) = when (event.level) {
        DiagnosticLevel.ERROR, DiagnosticLevel.FATAL -> R.string.diagnostics_level_error to StatusTone.ERROR
        DiagnosticLevel.WARN -> R.string.diagnostics_level_warn to StatusTone.WARNING
        else -> R.string.diagnostics_level_info to StatusTone.INFO
    }
    val badgeColor = tone.color()
    val badgeLabel = stringResource(badgeRes)
    val clickLabel = stringResource(R.string.diagnostics_event_open)
    val description = eventDescription(event)
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClickLabel = clickLabel, onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = badgeColor.copy(alpha = 0.2f),
                ) {
                    Text(
                        text = badgeLabel,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                        style = MaterialTheme.typography.labelSmall,
                        color = badgeColor,
                        fontWeight = FontWeight.Bold,
                    )
                }
                Text(
                    text = formatInstant(event.instant),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(Modifier.height(4.dp))
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

@Composable
private fun DiagnosticsExportCard(
    onExport: () -> Unit,
    exporting: Boolean,
    result: DiagnosticsExportUiResult?,
) {
    DiagnosticsCard(title = stringResource(R.string.diagnostics_export)) {
        if (exporting) {
            LoadingIndicator()
        } else {
            OutlinedActionButton(text = stringResource(R.string.diagnostics_export), onClick = onExport)
        }
        result?.let { exported ->
            val message = when (exported) {
                is DiagnosticsExportUiResult.Success -> stringResource(
                    R.string.settings_diagnostics_success,
                    pluralStringResource(
                        R.plurals.settings_diagnostics_events,
                        exported.eventCount,
                        exported.eventCount,
                    ),
                    exported.bytes / 1024,
                )
                DiagnosticsExportUiResult.Empty -> stringResource(R.string.settings_diagnostics_empty_export)
                is DiagnosticsExportUiResult.Failure -> when {
                    exported.reason == br.com.diecastcollector.data.diagnostics.ExportFailure.OPEN_FAILED ->
                        stringResource(R.string.settings_diagnostics_failure_open)
                    exported.leftoverPossible -> stringResource(R.string.settings_diagnostics_failure_write_empty)
                    else -> stringResource(R.string.settings_diagnostics_failure_write)
                }
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = if (exported is DiagnosticsExportUiResult.Failure) {
                    MaterialTheme.colorScheme.error
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            )
        }
    }
}

@Composable
private fun DiagnosticDetailDialog(detail: DiagnosticEventDetail, onDismiss: () -> Unit) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            SheetHeader(
                title = stringResource(R.string.diagnostics_detail_title),
                onDismiss = onDismiss,
            )
            Spacer(Modifier.height(12.dp))
            Text(text = detail.eventId)
            Text(text = detail.timestamp)
            Text(text = detail.level.name)
            Text(text = detail.category.name)
            Text(text = detail.origin.name)
            Text(text = detail.eventCode)
            detail.message?.let { Text(text = it) }
            detail.exceptionType?.let { Text(text = it) }
            detail.fields.forEach { (field, value) ->
                Text(text = "${field.key}: $value")
            }
            Spacer(Modifier.height(16.dp))
            OutlinedActionButton(text = stringResource(R.string.common_close), onClick = onDismiss)
        }
    }
}

@Composable
private fun eventDescription(event: DiagnosticEventSummary): String {
    if (event.description.isNotBlank() && event.description != event.eventCode) return event.description
    val labelRes = when (event.eventCode) {
        "APP_START" -> R.string.diagnostics_event_app_start
        "APP_STOP" -> R.string.diagnostics_event_app_stop
        "APP_UNCLEAN_EXIT" -> R.string.diagnostics_event_app_unclean_exit
        "APP_EXIT_REASON" -> R.string.diagnostics_event_app_exit_reason
        "APP_CRASH" -> R.string.diagnostics_event_app_crash
        "OPERATION_STARTED" -> R.string.diagnostics_event_operation_started
        "OPERATION_FINISHED" -> R.string.diagnostics_event_operation_finished
        "OPERATION_FAILED" -> R.string.diagnostics_event_operation_failed
        "IMPORT_STARTED" -> R.string.diagnostics_event_import_started
        "IMPORT_FAILED" -> R.string.diagnostics_event_import_failed
        "IMPORT_FINISHED" -> R.string.diagnostics_event_import_finished
        "BACKUP_STARTED" -> R.string.diagnostics_event_backup_started
        "BACKUP_FAILED" -> R.string.diagnostics_event_backup_failed
        "RESTORE_STARTED" -> R.string.diagnostics_event_restore_started
        "RESTORE_FAILED" -> R.string.diagnostics_event_restore_failed
        "DATA_DELETE_STARTED" -> R.string.diagnostics_event_data_delete_started
        "DATA_DELETE_FAILED" -> R.string.diagnostics_event_data_delete_failed
        "RECOGNITION_FAILED" -> R.string.diagnostics_event_recognition_failed
        "INTEGRITY_CHECK_STARTED" -> R.string.diagnostics_event_integrity_started
        "INTEGRITY_CHECK_FINISHED" -> R.string.diagnostics_event_integrity_finished
        "INTEGRITY_CHECK_FAILED" -> R.string.diagnostics_event_integrity_failed
        "DIAGNOSTICS_FIELD_REJECTED" -> R.string.diagnostics_event_field_rejected
        "DIAGNOSTICS_DROPPED" -> R.string.diagnostics_event_dropped
        "DIAGNOSTICS_WRITE_FAILED" -> R.string.diagnostics_event_write_failed
        "EXPORT_STARTED" -> R.string.diagnostics_event_export_started
        "EXPORT_SUCCEEDED" -> R.string.diagnostics_event_export_succeeded
        "EXPORT_FAILED" -> R.string.diagnostics_event_export_failed
        else -> null
    }
    return labelRes?.let { stringResource(it) } ?: event.eventCode
}

private fun formatInstant(instant: Instant?): String =
    instant?.atZone(ZoneId.systemDefault())?.format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm")) ?: "-"
