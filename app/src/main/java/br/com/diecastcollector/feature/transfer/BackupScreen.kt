package br.com.diecastcollector.feature.transfer

import android.content.Context
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Card
import androidx.compose.material3.Surface
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import br.com.diecastcollector.R
import br.com.diecastcollector.ui.components.ActionEmphasis
import br.com.diecastcollector.ui.components.AppActionButton
import br.com.diecastcollector.ui.components.SubscreenTopBar
import br.com.diecastcollector.ui.components.HelpTopBarAction
import br.com.diecastcollector.ui.components.FormColumn
import br.com.diecastcollector.domain.backup.BackupCheckStatus
import br.com.diecastcollector.domain.backup.BackupFailure
import br.com.diecastcollector.domain.backup.BackupSummary
import br.com.diecastcollector.domain.backup.ReportEntity
import br.com.diecastcollector.domain.backup.RestoreMode
import br.com.diecastcollector.domain.backup.RestoreReport
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.system.exitProcess

/**
 * Backup manual (T119/T120, FR-140–FR-145).
 *
 * O fluxo é deliberadamente em duas etapas: escolher o arquivo mostra o **resumo
 * validado**, e só o segundo toque substitui os dados (FR-163). O pacote inclui banco,
 * fotos e manifesto; o Auto Backup do Android não cobre as fotos, e a tela avisa isso.
 */
@Composable
public fun BackupScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: BackupViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsState()
    val context = LocalContext.current

    val createLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument(ZIP_MIME),
    ) { uri -> uri?.let(viewModel::create) }
    val openLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri -> uri?.let(viewModel::inspect) }

    BackupContent(
        state = state,
        onBack = onBack,
        onCreate = { createLauncher.launch(defaultBackupName()) },
        onPick = { openLauncher.launch(arrayOf(ZIP_MIME, "application/octet-stream")) },
        onConfirmRestore = viewModel::confirmRestore,
        onConfirmMerge = viewModel::confirmMerge,
        onDismissPending = viewModel::dismissPending,
        onDismissMessage = viewModel::clearMessage,
        onRestart = { restart(context) },
        modifier = modifier,
    )
}

@Composable
internal fun BackupContent(
    state: BackupViewModel.State,
    onBack: () -> Unit,
    onCreate: () -> Unit,
    onPick: () -> Unit,
    onConfirmRestore: () -> Unit,
    onConfirmMerge: () -> Unit,
    onDismissPending: () -> Unit,
    onDismissMessage: () -> Unit,
    onRestart: () -> Unit,
    modifier: Modifier = Modifier,
) {
    // T362/T369: mesma largura de leitura e rolagem própria das demais telas de ajuste.
    // Tela empilhada, sem Scaffold: reserva a barra de status e a de navegação aqui; o
    // cabeçalho ocupa a largura toda, como em Coleções.
    Column(
        modifier = modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
        SubscreenTopBar(
            title = stringResource(R.string.backup_title),
            onBack = onBack,
            backContentDescription = stringResource(R.string.backup_back),
        ) {
            HelpTopBarAction()
        }
        FormColumn(
            modifier = Modifier.weight(1f),
            scrollable = true,
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = stringResource(R.string.backup_intro),
                style = MaterialTheme.typography.bodyMedium,
            )
            Text(
                text = stringResource(R.string.backup_promise_shared),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            AppActionButton(
                label = stringResource(R.string.backup_create),
                emphasis = ActionEmphasis.PRIMARY,
                onClick = onCreate,
                enabled = !state.busy,
                modifier = Modifier.fillMaxWidth(),
            )
            AppActionButton(
                label = stringResource(R.string.backup_restore),
                emphasis = ActionEmphasis.SECONDARY,
                onClick = onPick,
                enabled = !state.busy,
                modifier = Modifier.fillMaxWidth(),
            )

            if (state.busy) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    CircularProgressIndicator(modifier = Modifier.padding(4.dp))
                    Text(stringResource(R.string.backup_busy))
                }
            }

            state.created?.let { summary ->
                SummaryCard(
                    title = stringResource(R.string.backup_created_title),
                    summary = summary,
                    onDismiss = onDismissMessage,
                )
            }

            if (state.failure != null) {
                Box(modifier = Modifier.testTag("backup-failure-preserved")) {
                    Card(modifier = Modifier.testTag("restore-failure-preserved")) {
                        Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.backup_error_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.error,
                        )
                        Text(text = stringResource(state.failure.messageRes()))
                        state.failureDetail?.takeIf { it.isNotBlank() }?.let { detail ->
                            Text(
                                text = detail,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        state.failurePreserved?.let { preserved ->
                            Text(
                                text = stringResource(
                                    if (preserved) R.string.backup_report_preserved else R.string.backup_report_not_preserved,
                                ),
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }
                        TextButton(onClick = onDismissMessage) {
                            Text(stringResource(R.string.backup_dismiss))
                        }
                    }
                }
            }
            }

    }

    val restoreReport = state.restored ?: state.merged
    if (restoreReport != null) {
        val merged = state.merged != null
        val modeText = reportModeLabel(restoreReport.mode)
        Dialog(onDismissRequest = {}) {
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                tonalElevation = 6.dp,
            ) {
                Column(
                    modifier = Modifier
                        .testTag("restore-report")
                        .padding(24.dp)
                        .widthIn(max = 560.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        text = stringResource(
                            if (merged) R.string.backup_merged_title else R.string.backup_restored_title,
                        ),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    // Metadados compactos.
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "${stringResource(R.string.backup_report_date)}: ${DATE_FORMAT.format(restoreReport.restoredAt)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = "${stringResource(R.string.backup_report_backup_version)}: ${restoreReport.backupSchemaVersion}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = "${stringResource(R.string.backup_report_schema_version)}: ${restoreReport.appSchemaVersion}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = "${stringResource(R.string.backup_report_mode)}: $modeText",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.testTag("restore-report-mode"),
                        )
                    }
                    // Chips de estado final.
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        StatusChip(text = reportResultLabel(restoreReport.resultState))
                        StatusChip(text = "${stringResource(R.string.backup_report_warnings)}: ${restoreReport.warningCount}")
                        StatusChip(text = "${stringResource(R.string.backup_report_photos)}: ${restoreReport.restoredPhotos}")
                    }
                    // Tabela estruturada.
                    Column(
                        modifier = Modifier
                            .testTag("restore-compare-table")
                            .fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = stringResource(R.string.backup_report_entity),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f),
                            )
                            Text(
                                text = stringResource(R.string.backup_report_before),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                textAlign = TextAlign.End,
                                modifier = Modifier.width(56.dp),
                            )
                            Text(
                                text = stringResource(R.string.backup_report_after),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                textAlign = TextAlign.End,
                                modifier = Modifier.width(56.dp),
                            )
                        }
                        HorizontalDivider()
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 220.dp)
                                .verticalScroll(rememberScrollState()),
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                reportRows(restoreReport).forEach { (label, before, after) ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.weight(1f),
                                        )
                                        Text(
                                            text = before.toString(),
                                            style = MaterialTheme.typography.bodySmall.copy(
                                                fontFeatureSettings = "tnum",
                                            ),
                                            color = MaterialTheme.colorScheme.onSurface,
                                            textAlign = TextAlign.End,
                                            modifier = Modifier.width(56.dp),
                                        )
                                        Text(
                                            text = after.toString(),
                                            style = MaterialTheme.typography.bodySmall.copy(
                                                fontFeatureSettings = "tnum",
                                            ),
                                            color = MaterialTheme.colorScheme.onSurface,
                                            textAlign = TextAlign.End,
                                            modifier = Modifier.width(56.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                    if (restoreReport.warnings.isNotEmpty()) {
                        Text(
                            text = restoreReport.warnings.joinToString(),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.testTag("restore-report-warnings"),
                        )
                    }
                    if (!restoreReport.preserved) {
                        Text(
                            text = stringResource(R.string.backup_report_not_preserved),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                    Text(
                        text = stringResource(
                            if (merged) R.string.backup_merged_body else R.string.backup_restored_body,
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Button(
                        onClick = onRestart,
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding(),
                    ) {
                        Text(stringResource(R.string.backup_restart))
                    }
                }
            }
        }
    }

    state.pending?.let { pending ->
        AlertDialog(
            onDismissRequest = onDismissPending,
            title = { Text(stringResource(R.string.backup_confirm_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        stringResource(
                            R.string.backup_confirm_created_at,
                            DATE_FORMAT.format(pending.summary.createdAt),
                        ),
                    )
                    pending.summary.device?.let { device ->
                        Text(stringResource(R.string.backup_confirm_device, device))
                    }
                    CountsText(
                        exemplars = pending.summary.counts["exemplar"] ?: 0,
                        photos = pending.summary.imageCount,
                    )
                    Text(
                        stringResource(
                            R.string.backup_confirm_size,
                            formatBytes(pending.summary.totalBytes),
                        ),
                    )
                    if (pending.summary.missingImages > 0) {
                        Text(
                            pluralStringResource(
                                R.plurals.backup_confirm_missing_images,
                                pending.summary.missingImages,
                            ),
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                    Text(stringResource(R.string.backup_confirm_warning))
                }
            },
            confirmButton = {
                // Duas ações: em 360 dp com fonte ampliada elas empilham em vez de sair
                // do diálogo (T340, FR-316).
                BoxWithConstraints {
                    val stacked = maxWidth < 200.dp
                    val merge = @Composable {
                        TextButton(onClick = onConfirmMerge) {
                            Text(stringResource(R.string.backup_merge_action))
                        }
                    }
                    val restore = @Composable {
                        TextButton(onClick = onConfirmRestore) {
                            Text(stringResource(R.string.backup_confirm_action))
                        }
                    }
                    if (stacked) {
                        Column(horizontalAlignment = Alignment.End) {
                            merge()
                            restore()
                        }
                    } else {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            merge()
                            restore()
                        }
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = onDismissPending) {
                    Text(stringResource(R.string.backup_cancel))
                }
            },
        )
        }
    }
}

@Composable
private fun SummaryCard(
    title: String,
    summary: BackupSummary,
    onDismiss: () -> Unit,
) {
    Card(
        modifier = Modifier.testTag("backup-created-validation"),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(text = title, style = MaterialTheme.typography.titleMedium)
            Text(
                stringResource(R.string.backup_confirm_created_at, DATE_FORMAT.format(summary.createdAt)),
            )
            CountsText(
                exemplars = summary.counts["exemplar"] ?: 0,
                photos = summary.imageCount,
            )
            Text(stringResource(R.string.backup_confirm_size, formatBytes(summary.totalBytes)))
            if (summary.missingImages > 0) {
                Text(
                    text = pluralStringResource(
                        R.plurals.backup_missing_images,
                        summary.missingImages,
                    ),
                    color = MaterialTheme.colorScheme.error,
                )
            }
            summary.validation?.let { validation ->
                Column(
                    modifier = Modifier.testTag("backup-validation-table"),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    validation.items.forEach { item ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            val status = validationStatusLabel(item.status)
                            Icon(
                                imageVector = when (item.status) {
                                    BackupCheckStatus.OK -> Icons.Filled.CheckCircle
                                    BackupCheckStatus.WARN -> Icons.Filled.Warning
                                    BackupCheckStatus.FAIL -> Icons.Filled.Error
                                },
                                contentDescription = status,
                                tint = when (item.status) {
                                    BackupCheckStatus.OK -> MaterialTheme.colorScheme.primary
                                    BackupCheckStatus.WARN -> MaterialTheme.colorScheme.tertiary
                                    BackupCheckStatus.FAIL -> MaterialTheme.colorScheme.error
                                },
                                modifier = Modifier.size(18.dp),
                            )
                            Text(text = "${validationCheckLabel(item.check)}: $status")
                        }
                    }
                }
                Text(
                    text = stringResource(
                        if (validation.validated) R.string.backup_validated else R.string.backup_validation_failed,
                    ),
                    style = MaterialTheme.typography.titleSmall,
                    modifier = Modifier.testTag("backup-validation-final"),
                )
            }
            Text(
                text = stringResource(R.string.backup_created_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.backup_dismiss))
            }
        }
    }
}

@Composable
private fun CountsText(exemplars: Int, photos: Int) {
    Text(
        text = pluralStringResource(R.plurals.backup_counts_exemplars, exemplars, exemplars) +
            " · " +
            pluralStringResource(R.plurals.backup_counts_photos, photos, photos),
    )
}

private fun BackupFailure.messageRes(): Int = when (this) {
    BackupFailure.NOT_A_PACKAGE -> R.string.backup_error_not_a_package
    BackupFailure.UNSUPPORTED_FORMAT -> R.string.backup_error_unsupported_format
    BackupFailure.MISSING_FILE -> R.string.backup_error_missing_file
    BackupFailure.SIZE_MISMATCH -> R.string.backup_error_size
    BackupFailure.CHECKSUM_MISMATCH -> R.string.backup_error_checksum
    BackupFailure.COUNT_MISMATCH -> R.string.backup_error_count
    BackupFailure.INVALID_DATABASE -> R.string.backup_error_database
    BackupFailure.NEWER_SCHEMA -> R.string.backup_error_newer_schema
    BackupFailure.FOREIGN_KEY_BROKEN -> R.string.backup_error_foreign_key
    BackupFailure.WRITE_FAILED -> R.string.backup_error_write
}

private fun reportRows(report: RestoreReport): List<Triple<String, Int, Int>> {
    val rows = ReportEntity.canonical
        .map { entity ->
            Triple(
                entity.label,
                report.beforeCounts[entity.table] ?: 0,
                report.afterCounts[entity.table] ?: 0,
            )
        }
        .filter { (_, before, after) -> before != 0 || after != 0 }
    if (rows.isNotEmpty()) return rows
    return (report.beforeCounts.keys + report.afterCounts.keys).toSortedSet().map { key ->
        Triple(key, report.beforeCounts[key] ?: 0, report.afterCounts[key] ?: 0)
    }
}

@Composable
private fun reportModeLabel(mode: RestoreMode): String = stringResource(
    when (mode) {
        RestoreMode.REPLACE -> R.string.backup_report_mode_replace
        RestoreMode.MERGE -> R.string.backup_report_mode_merge
    },
)

@Composable
private fun reportResultLabel(raw: String): String = when (raw.trim().lowercase()) {
    "success", "ok" -> stringResource(R.string.backup_report_success)
    "cancelled", "canceled", "interrupted" -> stringResource(R.string.backup_report_cancelled)
    else -> stringResource(R.string.backup_report_failure)
}

@Composable
private fun validationCheckLabel(code: String): String = when (code.trim().uppercase()) {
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
private fun validationStatusLabel(status: BackupCheckStatus): String = when (status) {
    BackupCheckStatus.OK -> stringResource(R.string.diagnostics_ok)
    BackupCheckStatus.WARN -> stringResource(R.string.diagnostics_check_warn)
    BackupCheckStatus.FAIL -> stringResource(R.string.diagnostics_check_fail)
}

@Composable
private fun StatusChip(text: String) {
    Surface(
        shape = RoundedCornerShape(50),
        color = MaterialTheme.colorScheme.surfaceContainerHighest,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
        )
    }
}

internal fun formatBytes(bytes: Long): String {
    val megabytes = bytes / (1024.0 * 1024.0)
    return if (megabytes >= 1.0) {
        String.format(LOCALE_PT_BR, "%.1f MB", megabytes)
    } else {
        String.format(LOCALE_PT_BR, "%.0f KB", bytes / 1024.0)
    }
}

private fun defaultBackupName(): String {
    val stamp = java.time.LocalDateTime.now()
        .format(DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss"))
    return "colecao-backup-$stamp.zip"
}

/** Depois da restauração o banco injetado está fechado: só um processo novo o reabre. */
private fun restart(context: Context) {
    val intent = context.packageManager
        .getLaunchIntentForPackage(context.packageName)
        ?.apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
        }
    if (intent != null) context.startActivity(intent)
    exitProcess(0)
}

private const val ZIP_MIME = "application/zip"

private val LOCALE_PT_BR: Locale = Locale.forLanguageTag("pt-BR")

private val DATE_FORMAT: DateTimeFormatter =
    DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm").withZone(ZoneId.systemDefault())
