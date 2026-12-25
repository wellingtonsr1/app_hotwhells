package br.com.diecastcollector.feature.transfer

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
import br.com.diecastcollector.ui.components.OperationProgress
import br.com.diecastcollector.data.importexport.ImportApplyResult
import br.com.diecastcollector.data.importexport.ImportPreview

/**
 * Importação de CSV (T115, FR-134–FR-139).
 *
 * Fluxo em duas etapas: escolher o arquivo mostra a pré-visualização com as contagens e o
 * motivo de cada erro; só o toque em "Importar válidas" grava. O relatório de erros pode
 * ser salvo em CSV antes de importar.
 */
@Composable
public fun ImportScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ImportViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsState()
    val requestNotificationPermission = rememberNotificationPermissionAction()

    val openLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri -> uri?.let(viewModel::load) }

    val errorReportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument(CSV_MIME),
    ) { uri -> uri?.let(viewModel::saveErrorReport) }

    ImportContent(
        state = state,
        onBack = onBack,
        onPick = { openLauncher.launch(CSV_MIME_ARRAY) },
        onSaveErrors = { errorReportLauncher.launch("import-erros.csv") },
        onImport = { requestNotificationPermission(viewModel::import) },
        onDismissMessage = viewModel::clearMessage,
        modifier = modifier,
    )
}

@Composable
internal fun ImportContent(
    state: ImportViewModel.State,
    onBack: () -> Unit,
    onPick: () -> Unit,
    onSaveErrors: () -> Unit,
    onImport: () -> Unit,
    onDismissMessage: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var showLeaveConfirm by remember { mutableStateOf(false) }
    val tryBack = {
        if (state.busy) showLeaveConfirm = true else onBack()
    }
    BackHandler(enabled = state.busy) { showLeaveConfirm = true }
    val busyLabel = stringResource(
        if (state.operation == ImportViewModel.Operation.IMPORT) {
            R.string.import_busy_apply
        } else {
            R.string.import_busy
        },
    )
    // T369: largura de leitura e rolagem próprias em E. Tela empilhada, sem Scaffold:
    // reserva a barra de status e a de navegação aqui; o cabeçalho ocupa a largura toda.
    Column(
        modifier = modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
        SubscreenTopBar(
            title = stringResource(R.string.import_title),
            onBack = tryBack,
            backContentDescription = stringResource(R.string.import_back),
        ) {
            HelpTopBarAction()
        }
        if (state.busy) {
            OperationProgress(
                label = busyLabel,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            )
        }
        FormColumn(
            modifier = Modifier.weight(1f),
            scrollable = true,
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(
                text = stringResource(R.string.import_intro),
                style = MaterialTheme.typography.bodyMedium,
            )

            AppActionButton(
                label = stringResource(R.string.import_pick),
                emphasis = ActionEmphasis.PRIMARY,
                onClick = onPick,
                enabled = !state.busy,
                modifier = Modifier.fillMaxWidth(),
            )

            state.preview?.let { preview ->
                PreviewCard(
                    preview = preview,
                    onSaveErrors = onSaveErrors,
                    onImport = onImport,
                    canImport = !state.busy && preview.validRows > 0,
                )
            }

            state.imported?.let { result -> AppliedCard(result = result, onDismiss = onDismissMessage) }

            state.failure?.let { detail ->
                Card {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.import_error_title),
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
                            Text(stringResource(R.string.import_dismiss))
                        }
                    }
                }
            }
        }
    }

    if (showLeaveConfirm) {
        AlertDialog(
            onDismissRequest = { showLeaveConfirm = false },
            title = { Text(stringResource(R.string.operation_leave_title)) },
            text = { Text(stringResource(R.string.operation_leave_body)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showLeaveConfirm = false
                        onBack()
                    },
                ) {
                    Text(stringResource(R.string.operation_leave_exit))
                }
            },
            dismissButton = {
                TextButton(onClick = { showLeaveConfirm = false }) {
                    Text(stringResource(R.string.operation_leave_stay))
                }
            },
        )
    }
}

@Composable
private fun PreviewCard(
    preview: ImportPreview,
    onSaveErrors: () -> Unit,
    onImport: () -> Unit,
    canImport: Boolean,
) {
    Card {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                text = stringResource(R.string.import_preview_title),
                style = MaterialTheme.typography.titleMedium,
            )
            Text(
                text = stringResource(
                    R.string.import_preview_summary,
                    preview.totalRows,
                    preview.validRows,
                    preview.invalidRows,
                    preview.duplicateRows,
                ),
            )
            val estimate = preview.creationEstimate
            if (!estimate.isEmpty) {
                Text(
                    text = stringResource(
                        R.string.import_preview_creations,
                        estimate.manufacturers,
                        estimate.models,
                        estimate.variants,
                        estimate.colors,
                    ),
                    style = MaterialTheme.typography.bodySmall,
                )
                Text(
                    text = stringResource(
                        R.string.import_preview_creations_aux,
                        estimate.series,
                        estimate.collections,
                        estimate.brands,
                        estimate.realVehicles,
                        estimate.locations,
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (preview.problems.isNotEmpty()) {
                AppActionButton(
                    label = stringResource(R.string.import_save_errors),
                    emphasis = ActionEmphasis.SECONDARY,
                    onClick = onSaveErrors,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            AppActionButton(
                label = stringResource(R.string.import_apply),
                emphasis = ActionEmphasis.PRIMARY,
                onClick = onImport,
                enabled = canImport,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun AppliedCard(result: ImportApplyResult, onDismiss: () -> Unit) {
    Card {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = stringResource(R.string.import_result_title),
                style = MaterialTheme.typography.titleMedium,
            )
            Text(
                text = pluralStringResource(
                    R.plurals.import_result_body,
                    result.importedExemplars,
                    result.importedExemplars,
                    result.skippedDuplicates,
                ),
            )
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.import_dismiss))
            }
        }
    }
}

private const val CSV_MIME = "text/csv"

private val CSV_MIME_ARRAY = arrayOf(
    "text/csv",
    "text/comma-separated-values",
    "text/plain",
    "application/csv",
    "application/octet-stream",
    "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
    "application/zip",
)
