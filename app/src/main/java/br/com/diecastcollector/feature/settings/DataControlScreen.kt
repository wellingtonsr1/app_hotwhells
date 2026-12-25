package br.com.diecastcollector.feature.settings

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
import androidx.compose.material3.ButtonDefaults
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
import br.com.diecastcollector.feature.transfer.formatBytes
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

/**
 * Controle de dados (T146, FR-142, FR-157, FR-163, Art. III.7).
 *
 * Duas coisas moram aqui, e só elas: **exportar tudo** em formato aberto (o mesmo pacote
 * do backup: banco, fotos, JSON e CSV) e **excluir tudo** do aparelho. A exclusão nunca
 * acontece no primeiro toque: a primeira confirmação explica o que vai embora e oferece
 * exportar antes; a segunda é a definitiva.
 */
@Composable
public fun DataControlRoute(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: DataControlViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsState()

    val createLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument(ZIP_MIME),
    ) { uri -> uri?.let(viewModel::exportTo) }

    DataControlContent(
        state = state,
        onBack = onBack,
        onExport = { createLauncher.launch(defaultExportName()) },
        onDelete = viewModel::deleteAll,
        onRetryPhotos = viewModel::retryRemainingPhotos,
        onDismissMessage = viewModel::clearMessage,
        modifier = modifier,
    )
}

@Composable
public fun DataControlContent(
    state: DataControlViewModel.State,
    onBack: () -> Unit,
    onExport: () -> Unit,
    onDelete: () -> Unit,
    onDismissMessage: () -> Unit,
    modifier: Modifier = Modifier,
    onRetryPhotos: () -> Unit = {},
) {
    var showFirstConfirm by remember { mutableStateOf(false) }
    var showFinalConfirm by remember { mutableStateOf(false) }
    var showLeaveConfirm by remember { mutableStateOf(false) }
    val counts = state.counts
    val tryBack = {
        if (state.busy) showLeaveConfirm = true else onBack()
    }
    BackHandler(enabled = state.busy) { showLeaveConfirm = true }
    val busyLabel = stringResource(
        when (state.operation) {
            DataControlViewModel.Operation.DELETE -> R.string.data_control_busy_delete
            DataControlViewModel.Operation.RETRY_PHOTOS -> R.string.data_control_busy_retry
            else -> R.string.data_control_busy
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
            title = stringResource(R.string.data_control_title),
            onBack = tryBack,
            backContentDescription = stringResource(R.string.data_control_back),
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
                text = stringResource(R.string.data_control_intro),
                style = MaterialTheme.typography.bodyMedium,
            )

            Card {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = stringResource(R.string.data_control_counts_title),
                        style = MaterialTheme.typography.titleMedium,
                    )
                    if (counts.isEmpty) {
                        Text(stringResource(R.string.data_control_empty))
                    } else {
                        Text(
                            text = pluralStringResource(
                                R.plurals.backup_counts_exemplars,
                                counts.exemplars,
                                counts.exemplars,
                            ) + " · " + pluralStringResource(
                                R.plurals.backup_counts_photos,
                                counts.photos,
                                counts.photos,
                            ),
                        )
                        Text(
                            text = stringResource(R.string.data_control_counts_more),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            AppActionButton(
                label = stringResource(R.string.data_control_export),
                emphasis = ActionEmphasis.PRIMARY,
                onClick = onExport,
                enabled = !state.busy && !counts.isEmpty,
                modifier = Modifier.fillMaxWidth(),
            )
            Text(
                text = stringResource(R.string.data_control_export_help),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            AppActionButton(
                label = stringResource(R.string.data_control_delete),
                emphasis = ActionEmphasis.DESTRUCTIVE,
                onClick = { showFirstConfirm = true },
                enabled = !state.busy && !counts.isEmpty,
                modifier = Modifier.fillMaxWidth(),
            )
            Text(
                text = stringResource(R.string.data_control_delete_help),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            state.exportedBytes?.let { bytes ->
                Card {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.data_control_exported_title),
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Text(stringResource(R.string.data_control_exported_body, formatBytes(bytes)))
                        TextButton(onClick = onDismissMessage) {
                            Text(stringResource(R.string.backup_dismiss))
                        }
                    }
                }
            }

            if (state.deleted) {
                val pending = state.photosPending
                Card {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = stringResource(
                                if (pending != null) {
                                    R.string.data_control_photos_pending_title
                                } else {
                                    R.string.data_control_deleted_title
                                },
                            ),
                            style = MaterialTheme.typography.titleMedium,
                        )
                        if (pending != null) {
                            // Banco já apagado: a mensagem não pode chamar isto de falha total.
                            Text(
                                text = pluralStringResource(
                                    R.plurals.data_control_photos_pending_body,
                                    pending,
                                    pending,
                                ),
                            )
                            AppActionButton(
                                label = stringResource(R.string.data_control_photos_pending_action),
                                emphasis = ActionEmphasis.PRIMARY,
                                onClick = onRetryPhotos,
                                enabled = !state.busy,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            AppActionButton(
                                label = stringResource(R.string.data_control_deleted_back),
                                emphasis = ActionEmphasis.TERTIARY,
                                onClick = onBack,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        } else {
                            Text(stringResource(R.string.data_control_deleted_body))
                            AppActionButton(
                                label = stringResource(R.string.data_control_deleted_back),
                                emphasis = ActionEmphasis.PRIMARY,
                                onClick = onBack,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }
            }

            state.failure?.let { failure ->
                Card {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.data_control_error_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.error,
                        )
                        Text(
                            text = stringResource(
                                when (failure) {
                                    DataControlViewModel.Failure.EXPORT -> R.string.data_control_error_export
                                    DataControlViewModel.Failure.DELETE -> R.string.data_control_error_delete
                                },
                            ),
                        )
                        state.failureDetail?.takeIf { it.isNotBlank() }?.let { detail ->
                            Text(
                                text = detail,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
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

    if (showFirstConfirm) {
        AlertDialog(
            onDismissRequest = { showFirstConfirm = false },
            title = { Text(stringResource(R.string.data_control_confirm_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = stringResource(
                            R.string.data_control_confirm_body,
                            pluralStringResource(
                                R.plurals.backup_counts_exemplars,
                                counts.exemplars,
                                counts.exemplars,
                            ),
                            pluralStringResource(
                                R.plurals.backup_counts_photos,
                                counts.photos,
                                counts.photos,
                            ),
                        ),
                    )
                    // A oferta de exportar vem antes da exclusão, no próprio aviso (FR-163).
                    TextButton(
                        onClick = {
                            showFirstConfirm = false
                            onExport()
                        },
                    ) {
                        Text(stringResource(R.string.data_control_confirm_export))
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showFirstConfirm = false
                        showFinalConfirm = true
                    },
                ) {
                    Text(stringResource(R.string.data_control_confirm_continue))
                }
            },
            dismissButton = {
                TextButton(onClick = { showFirstConfirm = false }) {
                    Text(stringResource(R.string.data_control_cancel))
                }
            },
        )
    }

    if (showFinalConfirm) {
        AlertDialog(
            onDismissRequest = { showFinalConfirm = false },
            title = { Text(stringResource(R.string.data_control_final_title)) },
            text = { Text(stringResource(R.string.data_control_final_body)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showFinalConfirm = false
                        onDelete()
                    },
                    colors = ButtonDefaults.textButtonColors(
                        contentColor = MaterialTheme.colorScheme.error,
                    ),
                ) {
                    Text(stringResource(R.string.data_control_final_action))
                }
            },
            dismissButton = {
                TextButton(onClick = { showFinalConfirm = false }) {
                    Text(stringResource(R.string.data_control_cancel))
                }
            },
        )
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

private fun defaultExportName(): String {
    val stamp = LocalDateTime.now()
        .format(DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss"))
    return "colecao-export-$stamp.zip"
}

private const val ZIP_MIME = "application/zip"
