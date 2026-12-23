package br.com.diecastcollector.feature.reports

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import br.com.diecastcollector.R
import br.com.diecastcollector.data.importexport.ReportFormat
import br.com.diecastcollector.data.importexport.ReportWriters
import br.com.diecastcollector.data.repository.InventoryReport
import br.com.diecastcollector.ui.components.FilterChip
import br.com.diecastcollector.ui.components.FlowChipGroup
import br.com.diecastcollector.ui.components.FormColumn
import br.com.diecastcollector.ui.components.HelpTopBarAction
import br.com.diecastcollector.ui.components.OperationProgress
import br.com.diecastcollector.ui.components.SubscreenTopBar
import java.time.Instant

/**
 * Hub de Relatórios (spec 025, FR-6002/FR-6202).
 *
 * Mantém a exportação do inventário atual e mostra os relatórios analíticos em cartões
 * (cinco no hub; «Duplicatas disponíveis» saiu do hub, mas mantém rota própria).
 * A rota continua `settings/reports`; as cinco abas principais não mudam.
 */
@Composable
public fun ReportsScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    onOpenReport: (ReportKind) -> Unit = {},
    viewModel: ReportsViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsState()
    var formatIndex by rememberSaveable { mutableIntStateOf(0) }
    val format = ReportFormat.entries[formatIndex]

    val pdfLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument(ReportFormat.PDF.mimeType),
    ) { uri -> uri?.let { viewModel.generate(it, ReportFormat.PDF) } }
    val csvLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument(ReportFormat.CSV.mimeType),
    ) { uri -> uri?.let { viewModel.generate(it, ReportFormat.CSV) } }
    val xlsxLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument(ReportFormat.XLSX.mimeType),
    ) { uri -> uri?.let { viewModel.generate(it, ReportFormat.XLSX) } }

    ReportsHubContent(
        state = state,
        selectedFormat = format,
        onSelectFormat = { selected -> formatIndex = selected.ordinal },
        onBack = onBack,
        onOpenReport = onOpenReport,
        onGenerate = {
            val name = ReportWriters.fileName("colecao-inventario", format, Instant.now())
            when (format) {
                ReportFormat.PDF -> pdfLauncher.launch(name)
                ReportFormat.CSV -> csvLauncher.launch(name)
                ReportFormat.XLSX -> xlsxLauncher.launch(name)
            }
        },
        onDismissMessage = viewModel::clearMessage,
        modifier = modifier,
    )
}

@Composable
internal fun ReportsHubContent(
    state: ReportsViewModel.State,
    selectedFormat: ReportFormat,
    onSelectFormat: (ReportFormat) -> Unit,
    onBack: () -> Unit,
    onOpenReport: (ReportKind) -> Unit,
    onGenerate: () -> Unit,
    onDismissMessage: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var showLeaveConfirm by remember { mutableStateOf(false) }
    val tryBack = {
        if (state.busy) showLeaveConfirm = true else onBack()
    }
    BackHandler(enabled = state.busy) { showLeaveConfirm = true }
    Column(
        modifier = modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
        SubscreenTopBar(
            title = stringResource(R.string.reports_title),
            onBack = tryBack,
            backContentDescription = stringResource(R.string.reports_back),
        ) {
            HelpTopBarAction()
        }
        if (state.busy) {
            OperationProgress(
                label = stringResource(R.string.reports_busy),
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            )
        }
        FormColumn(
            modifier = Modifier.weight(1f),
            scrollable = true,
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = stringResource(R.string.reports_hub_intro),
                style = MaterialTheme.typography.bodyMedium,
            )
            ReportSectionTitle(stringResource(R.string.reports_section_analytical))
            reportHubItems().forEach { item ->
                ReportHubCard(item = item, onClick = { onOpenReport(item.kind) })
            }
            ReportSectionTitle(stringResource(R.string.reports_section_inventory))
            Text(
                text = stringResource(R.string.reports_intro),
                style = MaterialTheme.typography.bodyMedium,
            )
            InventoryExportContent(
                state = state,
                selectedFormat = selectedFormat,
                onSelectFormat = onSelectFormat,
                onGenerate = onGenerate,
                onDismissMessage = onDismissMessage,
            )
        }
    }
    if (showLeaveConfirm) {
        OperationLeaveDialog(
            onExit = {
                showLeaveConfirm = false
                onBack()
            },
            onStay = { showLeaveConfirm = false },
        )
    }
}

@Composable
private fun ReportHubCard(item: ReportHubItem, onClick: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .heightIn(min = 56.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Icon(
                imageVector = item.icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(24.dp),
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = stringResource(item.titleRes),
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(
                    text = stringResource(item.descriptionRes),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(24.dp),
            )
        }
    }
}

/**
 * Conteúdo atual da tela de Relatórios (inventário).
 *
 * Mantido com a mesma assinatura para os testes de responsividade e tema existentes
 * (SC-012); o hub usa a mesma seção de exportação dentro de [ReportsHubContent].
 */
@Composable
internal fun ReportsContent(
    state: ReportsViewModel.State,
    selectedFormat: ReportFormat,
    onSelectFormat: (ReportFormat) -> Unit,
    onBack: () -> Unit,
    onGenerate: () -> Unit,
    onDismissMessage: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var showLeaveConfirm by remember { mutableStateOf(false) }
    val tryBack = {
        if (state.busy) showLeaveConfirm = true else onBack()
    }
    BackHandler(enabled = state.busy) { showLeaveConfirm = true }
    Column(
        modifier = modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
        SubscreenTopBar(
            title = stringResource(R.string.reports_title),
            onBack = tryBack,
            backContentDescription = stringResource(R.string.reports_back),
        ) {
            HelpTopBarAction()
        }
        if (state.busy) {
            OperationProgress(
                label = stringResource(R.string.reports_busy),
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            )
        }
        FormColumn(
            modifier = Modifier.weight(1f),
            scrollable = true,
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = stringResource(R.string.reports_intro),
                style = MaterialTheme.typography.bodyMedium,
            )
            InventoryExportContent(
                state = state,
                selectedFormat = selectedFormat,
                onSelectFormat = onSelectFormat,
                onGenerate = onGenerate,
                onDismissMessage = onDismissMessage,
            )
        }
    }
    if (showLeaveConfirm) {
        OperationLeaveDialog(
            onExit = {
                showLeaveConfirm = false
                onBack()
            },
            onStay = { showLeaveConfirm = false },
        )
    }
}

@Composable
private fun OperationLeaveDialog(
    onExit: () -> Unit,
    onStay: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onStay,
        title = { Text(stringResource(R.string.operation_leave_title)) },
        text = { Text(stringResource(R.string.operation_leave_body)) },
        confirmButton = {
            TextButton(onClick = onExit) {
                Text(stringResource(R.string.operation_leave_exit))
            }
        },
        dismissButton = {
            TextButton(onClick = onStay) {
                Text(stringResource(R.string.operation_leave_stay))
            }
        },
    )
}

@Composable
private fun InventoryExportContent(
    state: ReportsViewModel.State,
    selectedFormat: ReportFormat,
    onSelectFormat: (ReportFormat) -> Unit,
    onGenerate: () -> Unit,
    onDismissMessage: () -> Unit,
) {
    // Spec 021, T070: o recorte de raridades entra no mesmo relatório; a tela só
    // informa o que será incluído e como cada variante é contada.
    Text(
        text = stringResource(
            when (selectedFormat) {
                ReportFormat.PDF, ReportFormat.XLSX -> R.string.reports_rarity_note_pdf_xlsx
                ReportFormat.CSV -> R.string.reports_rarity_note_csv
            },
        ),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )

    Text(
        text = stringResource(R.string.reports_format_label),
        style = MaterialTheme.typography.titleSmall,
    )
    FlowChipGroup {
        ReportFormat.entries.forEach { format ->
            FilterChip(
                selected = format == selectedFormat,
                onClick = { onSelectFormat(format) },
                label = { Text(formatLabel(format)) },
                enabled = !state.busy,
            )
        }
    }

    Button(
        onClick = onGenerate,
        enabled = !state.busy,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(stringResource(R.string.reports_generate))
    }

    state.created?.let { result -> CreatedCard(result = result, onDismiss = onDismissMessage) }

    state.failure?.let { detail ->
        Card {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = stringResource(R.string.reports_error_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.error,
                )
                if (detail.isNotBlank()) {
                    Text(
                        text = detail,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                TextButton(onClick = onDismissMessage) {
                    Text(stringResource(R.string.reports_dismiss))
                }
            }
        }
    }
}

@Composable
private fun formatLabel(format: ReportFormat): String = stringResource(
    when (format) {
        ReportFormat.PDF -> R.string.reports_format_pdf
        ReportFormat.CSV -> R.string.reports_format_csv
        ReportFormat.XLSX -> R.string.reports_format_xlsx
    },
)

@Composable
private fun CreatedCard(result: InventoryReport, onDismiss: () -> Unit) {
    Card {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = stringResource(R.string.reports_created_title),
                style = MaterialTheme.typography.titleMedium,
            )
            Text(
                text = stringResource(R.string.reports_created_file, result.fileName),
            )
            Text(
                text = if (result.pageCount > 0) {
                    pluralStringResource(
                        R.plurals.reports_created_summary,
                        result.totalExemplares,
                        result.totalExemplares,
                        result.pageCount,
                    )
                } else {
                    pluralStringResource(
                        R.plurals.reports_created_summary_no_pages,
                        result.totalExemplares,
                        result.totalExemplares,
                    )
                },
            )
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.reports_dismiss))
            }
        }
    }
}
