package br.com.diecastcollector.feature.locations

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import br.com.diecastcollector.R
import br.com.diecastcollector.domain.label.LabelPreset
import br.com.diecastcollector.domain.model.InventoryItem
import br.com.diecastcollector.feature.catalog.labelRes
import br.com.diecastcollector.ui.components.AdaptiveGrid
import br.com.diecastcollector.ui.components.CardAction
import br.com.diecastcollector.ui.components.CompactActionRow
import br.com.diecastcollector.ui.components.HelpTopBarAction
import br.com.diecastcollector.ui.components.LocationTargetField
import br.com.diecastcollector.ui.components.LocationTargetOption
import br.com.diecastcollector.ui.components.SubscreenTopBar

/** Callbacks do modo de seleção em lote (spec 041); vazios fora do fluxo real. */
internal data class BatchActions(
    val onStartSelection: () -> Unit = {},
    val onCancelMode: () -> Unit = {},
    val onToggleSelection: (String) -> Unit = {},
    val onOpenSearch: () -> Unit = {},
    val onCloseSearch: () -> Unit = {},
    val onQueryChange: (String) -> Unit = {},
    val onClearSearch: () -> Unit = {},
    val onSelectResults: () -> Unit = {},
    val onClearResults: () -> Unit = {},
    val onSelectAllClick: () -> Unit = {},
    val onConfirmSelectAll: () -> Unit = {},
    val onDismissSelectAll: () -> Unit = {},
    val onClearSelection: () -> Unit = {},
    val onRemoveInvalidSelection: () -> Unit = {},
    val onMoveClick: () -> Unit = {},
    val onDestinationSelected: (String?) -> Unit = {},
    val onNoteChange: (String) -> Unit = {},
    val onBackStep: () -> Unit = {},
    val onUnselectAtDestination: () -> Unit = {},
    val onContinueToConfirm: () -> Unit = {},
    val onConfirm: () -> Unit = {},
)

/** Inventário da localização e das sublocalizações (T105/T106) + movimentação em lote (041). */
@Composable
public fun LocationContentsScreen(
    onBack: () -> Unit,
    onOpenExemplar: (exemplarId: String) -> Unit,
    modifier: Modifier = Modifier,
    // Ponto de entrada da geração de etiquetas: esta localização já entra selecionada.
    onLabel: (preset: String) -> Unit = {},
    viewModel: LocationContentsViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    val message = state.message?.let { batchMessageText(it) }
    LaunchedEffect(state.message) {
        if (message != null) {
            snackbarHostState.showSnackbar(message)
            viewModel.onMessageShown()
        }
    }
    LocationContentsContent(
        state = state,
        onBack = onBack,
        onOpenExemplar = onOpenExemplar,
        onLabel = { onLabel(LabelPreset.forLocation(state.locationId)) },
        onLabelItems = { onLabel(LabelPreset.forLocationItems(state.locationId)) },
        modifier = modifier,
        snackbarHostState = snackbarHostState,
        actions = BatchActions(
            onStartSelection = viewModel::onStartSelection,
            onCancelMode = viewModel::onCancelMode,
            onToggleSelection = viewModel::onToggleSelection,
            onOpenSearch = viewModel::onSearchOpen,
            onCloseSearch = viewModel::onCloseSearch,
            onQueryChange = viewModel::onQueryChange,
            onClearSearch = viewModel::onClearSearch,
            onSelectResults = viewModel::onSelectResults,
            onClearResults = viewModel::onClearResults,
            onSelectAllClick = viewModel::onSelectAllClick,
            onConfirmSelectAll = viewModel::onConfirmSelectAll,
            onDismissSelectAll = viewModel::onDismissSelectAll,
            onClearSelection = viewModel::onClearSelection,
            onRemoveInvalidSelection = viewModel::onRemoveInvalidSelection,
            onMoveClick = viewModel::onMoveClick,
            onDestinationSelected = viewModel::onDestinationSelected,
            onNoteChange = viewModel::onNoteChange,
            onBackStep = viewModel::onBackStep,
            onUnselectAtDestination = viewModel::onUnselectAtDestination,
            onContinueToConfirm = viewModel::onContinueToConfirm,
            onConfirm = viewModel::onConfirm,
        ),
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun LocationContentsContent(
    state: LocationContentsUiState,
    onBack: () -> Unit,
    onOpenExemplar: (String) -> Unit,
    modifier: Modifier = Modifier,
    onLabel: () -> Unit = {},
    onLabelItems: () -> Unit = {},
    snackbarHostState: SnackbarHostState? = null,
    actions: BatchActions = BatchActions(),
) {
    val hostState = snackbarHostState ?: remember { SnackbarHostState() }
    // Fonte única do filtro é o estado; estados montados em testes sem `visibleItems`
    // (query vazia) continuam mostrando todos os itens.
    val visible = if (state.visibleItems.isEmpty() && state.query.isBlank()) {
        state.items
    } else {
        state.visibleItems
    }
    var discardOpen by remember { mutableStateOf(false) }

    fun requestExitMode() {
        if (state.hasPendingInput) {
            discardOpen = true
        } else {
            actions.onCancelMode()
        }
    }

    BackHandler(enabled = state.selectionMode) { requestExitMode() }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        snackbarHost = { SnackbarHost(hostState) },
        bottomBar = {
            if (state.selectionMode) {
                BatchBottomBar(
                    count = state.selected.size,
                    executing = state.executing,
                    onMove = actions.onMoveClick,
                )
            }
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            if (state.searchOpen) {
                LocationSearchField(
                    query = state.query,
                    hint = stringResource(R.string.inventory_search_hint),
                    onQueryChange = actions.onQueryChange,
                    onClearSearch = actions.onClearSearch,
                    onCloseSearch = actions.onCloseSearch,
                    modifier = Modifier.padding(start = 4.dp, end = 16.dp, top = 8.dp, bottom = 4.dp),
                )
            } else if (state.selectionMode) {
                SubscreenTopBar(
                    title = stringResource(R.string.location_batch_title_select),
                    onBack = { requestExitMode() },
                    backContentDescription = stringResource(R.string.common_cancel),
                    titleMaxLines = 1,
                    fitTitle = true,
                ) {
                    IconButton(
                        onClick = actions.onOpenSearch,
                        modifier = Modifier.size(48.dp),
                    ) {
                        Icon(
                            Icons.Filled.Search,
                            contentDescription = stringResource(R.string.inventory_search_open),
                        )
                    }
                    HelpTopBarAction()
                }
            } else {
                SubscreenTopBar(
                    title = state.name.ifBlank { stringResource(R.string.inventory_title) },
                    onBack = onBack,
                    backContentDescription = stringResource(R.string.locations_back),
                    titleMaxLines = 2,
                ) {
                    IconButton(
                        onClick = actions.onOpenSearch,
                        // 48 dp explícitos: alvo mínimo de toque, como na lupa do Catálogo.
                        modifier = Modifier.size(48.dp),
                    ) {
                        Icon(
                            Icons.Filled.Search,
                            contentDescription = stringResource(R.string.inventory_search_open),
                        )
                    }
                    // A lupa vem antes da ajuda: busca é a ação principal do cabeçalho.
                    HelpTopBarAction()
                }
            }

            if (state.selectionMode) {
                SelectionActionRow(
                    state = state,
                    actions = actions,
                )
            } else {
                // FlowRow: em largura compacta as três ações quebram de linha sem comprimir
                // os rótulos (a Row simples espremia o terceiro botão até o texto quebrar).
                FlowRow(
                    modifier = Modifier.padding(horizontal = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    TextButton(
                        onClick = onLabel,
                        modifier = Modifier.testTag("location_label"),
                    ) {
                        Text(stringResource(R.string.labels_action_location))
                    }
                    TextButton(
                        onClick = onLabelItems,
                        enabled = state.items.isNotEmpty(),
                        modifier = Modifier.testTag("location_label_items"),
                    ) {
                        Text(stringResource(R.string.labels_action_location_tree))
                    }
                    // Ponto de entrada do lote no detalhe (D-041-01): só com itens no escopo.
                    if (state.items.isNotEmpty()) {
                        TextButton(
                            onClick = actions.onStartSelection,
                            modifier = Modifier.testTag("location_batch_start"),
                        ) {
                            Text(stringResource(R.string.location_batch_action_move))
                        }
                    }
                }
            }

            // Na etapa de destino/observação o próprio diálogo mostra o aviso: evita duplicar
            // o anúncio na árvore de semântica.
            if (state.selectionMode && state.step == BatchStep.SELECTING) {
                BatchValidationNotice(
                    state = state,
                    actions = actions,
                )
            }

            if (state.archived) {
                Text(
                    text = stringResource(R.string.inventory_archived_notice),
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                        .testTag("inventory_archived"),
                )
            }

            when {
                state.loading -> Text(
                    text = stringResource(R.string.inventory_loading),
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
                // Nenhum resultado é estado próprio, como no Catálogo: o campo e o termo
                // continuam acima e a mensagem ocupa o lugar da lista.
                visible.isEmpty() && state.query.isNotBlank() -> LocationNoResults(
                    title = stringResource(R.string.inventory_search_empty),
                    onClearSearch = actions.onClearSearch,
                )
                state.items.isEmpty() -> Text(
                    text = stringResource(R.string.inventory_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
                else -> {
                    Text(
                        text = pluralStringResource(
                            R.plurals.locations_exemplar_count,
                            visible.size,
                            visible.size,
                        ) + " · " + stringResource(R.string.inventory_includes_children),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 16.dp),
                    )
                    AdaptiveGrid(
                        // Inventário cresce por localização: largura mínima de 300 dp
                        // dá colunas a partir da janela média (T320).
                        modifier = Modifier
                            .padding(top = 8.dp)
                            .testTag("location_contents_grid"),
                        minItemSize = 300.dp,
                        contentPadding = PaddingValues(
                            start = 16.dp,
                            end = 16.dp,
                            bottom = 24.dp,
                        ),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        items(visible, key = { it.exemplarId }) { item ->
                            InventoryRow(
                                item = item,
                                selectionMode = state.selectionMode,
                                selected = state.selected.containsKey(item.exemplarId),
                                onClick = {
                                    if (state.selectionMode) {
                                        // Tocar na linha alterna só este exemplar e não
                                        // abre a ficha (FR-811; clarificação 2026-12-31).
                                        actions.onToggleSelection(item.exemplarId)
                                    } else {
                                        onOpenExemplar(item.exemplarId)
                                    }
                                },
                            )
                        }
                    }
                }
            }
        }
    }

    if (state.selectionMode && state.step == BatchStep.DESTINATION) {
        DestinationDialog(state = state, actions = actions)
    }
    if (state.selectionMode && state.step == BatchStep.CONFIRMING) {
        ConfirmDialog(state = state, actions = actions)
    }
    if (state.confirmSelectAllOpen) {
        SelectAllConfirmDialog(state = state, actions = actions)
    }
    if (discardOpen) {
        AlertDialog(
            onDismissRequest = { discardOpen = false },
            title = { Text(stringResource(R.string.location_batch_discard_title)) },
            text = { Text(stringResource(R.string.location_batch_discard_body)) },
            confirmButton = {
                TextButton(onClick = {
                    discardOpen = false
                    actions.onCancelMode()
                }) {
                    Text(stringResource(R.string.location_batch_discard_confirm))
                }
            },
            dismissButton = {
                TextButton(onClick = { discardOpen = false }) {
                    Text(stringResource(R.string.common_cancel))
                }
            },
        )
    }
}

@Composable
private fun SelectionActionRow(
    state: LocationContentsUiState,
    actions: BatchActions,
) {
    val shown = if (state.visibleItems.isEmpty() && state.query.isBlank()) {
        state.items
    } else {
        state.visibleItems
    }
    val searching = state.query.isNotBlank()
    val allSelected = state.items.isNotEmpty() &&
        state.items.all { state.selected.containsKey(it.exemplarId) }
    val allShownSelected = shown.isNotEmpty() &&
        shown.all { state.selected.containsKey(it.exemplarId) }
    val items = buildList {
        if (searching) {
            // Sob pesquisa só age sobre os resultados visíveis; «Selecionar todos» global
            // fica oculto para não misturar os dois escopos.
            if (shown.isNotEmpty()) {
                if (allShownSelected) {
                    add(
                        CardAction(
                            label = pluralStringResource(
                                R.plurals.location_batch_clear_results,
                                shown.size,
                                shown.size,
                            ),
                            onClick = actions.onClearResults,
                        ),
                    )
                } else {
                    add(
                        CardAction(
                            label = pluralStringResource(
                                R.plurals.location_batch_select_results,
                                shown.size,
                                shown.size,
                            ),
                            onClick = actions.onSelectResults,
                        ),
                    )
                }
            }
        } else if (state.items.isNotEmpty()) {
            // Ação contextual única: alterna entre selecionar todos e desmarcar, sem
            // mostrar os dois botões ao mesmo tempo.
            add(
                if (allSelected) {
                    CardAction(
                        label = stringResource(R.string.labels_clear_all),
                        onClick = actions.onClearSelection,
                    )
                } else {
                    CardAction(
                        label = pluralStringResource(
                            R.plurals.location_batch_select_all,
                            state.items.size,
                            state.items.size,
                        ),
                        onClick = actions.onSelectAllClick,
                    )
                },
            )
        }
    }
    CompactActionRow(
        actions = items,
        modifier = Modifier
            .padding(horizontal = 16.dp)
            .testTag("location_batch_actions"),
    )
}

@Composable
private fun BatchValidationNotice(
    state: LocationContentsUiState,
    actions: BatchActions,
) {
    when {
        state.invalidSelected.isNotEmpty() -> Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
        ) {
            Text(
                text = pluralStringResource(
                    R.plurals.location_batch_unavailable_items,
                    state.invalidSelected.size,
                    state.invalidSelected.size,
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
            )
            TextButton(onClick = actions.onRemoveInvalidSelection) {
                Text(stringResource(R.string.location_batch_remove_unavailable))
            }
        }
        state.validation == BatchValidation.SAME_ORIGIN && state.selectedAtDestinationCount > 0 -> Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
        ) {
            Text(
                text = pluralStringResource(
                    R.plurals.location_batch_same_origin,
                    state.selectedAtDestinationCount,
                    state.selectedAtDestinationCount,
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
            )
            TextButton(onClick = actions.onUnselectAtDestination) {
                Text(stringResource(R.string.location_batch_unselect_at_destination))
            }
        }
    }
}

@Composable
private fun BatchBottomBar(
    count: Int,
    executing: Boolean,
    onMove: () -> Unit,
) {
    Surface(
        color = MaterialTheme.colorScheme.background,
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .testTag("location_batch_bottom_bar"),
    ) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = pluralStringResource(R.plurals.location_batch_selected_count, count, count),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                )
                Button(
                    onClick = onMove,
                    enabled = count > 0 && !executing,
                    shape = CircleShape,
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 0.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("location_batch_move_button"),
                ) {
                    Text(
                        text = pluralStringResource(R.plurals.location_batch_move_button, count, count),
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

@Composable
private fun DestinationDialog(
    state: LocationContentsUiState,
    actions: BatchActions,
) {
    val count = state.selected.size
    val noLocation = stringResource(R.string.add_exemplar_no_location)
    val selectedLabel = when {
        !state.destinationChosen -> ""
        state.destinationId == null -> noLocation
        else -> state.destinationOptions
            .firstOrNull { it.id == state.destinationId }?.label
            ?: state.locationLabels[state.destinationId]
            ?: state.destinationId.orEmpty()
    }
    val options = listOf(LocationTargetOption(null, noLocation)) +
        state.destinationOptions.map { option -> LocationTargetOption(option.id, option.label) }
    AlertDialog(
        onDismissRequest = actions.onBackStep,
        title = {
            Text(pluralStringResource(R.plurals.location_batch_move_button, count, count))
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                LocationTargetField(
                    label = stringResource(R.string.location_batch_destination_label),
                    selectedLabel = selectedLabel,
                    options = options,
                    onSelect = actions.onDestinationSelected,
                    testTagValue = "location_batch_destination",
                )
                OutlinedTextField(
                    value = state.note,
                    onValueChange = actions.onNoteChange,
                    label = { Text(stringResource(R.string.exemplar_move_note)) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("location_batch_note"),
                )
                when {
                    state.validation == BatchValidation.DESTINATION_REQUIRED -> Text(
                        text = stringResource(R.string.location_batch_destination_required),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                    state.validation == BatchValidation.SAME_ORIGIN && state.selectedAtDestinationCount > 0 -> {
                        Text(
                            text = pluralStringResource(
                                R.plurals.location_batch_same_origin,
                                state.selectedAtDestinationCount,
                                state.selectedAtDestinationCount,
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                        )
                        TextButton(onClick = actions.onUnselectAtDestination) {
                            Text(stringResource(R.string.location_batch_unselect_at_destination))
                        }
                    }
                    state.validation == BatchValidation.UNAVAILABLE_ITEMS || state.invalidSelected.isNotEmpty() -> {
                        val invalidCount = state.invalidSelected.size.coerceAtLeast(1)
                        Text(
                            text = pluralStringResource(
                                R.plurals.location_batch_unavailable_items,
                                invalidCount,
                                invalidCount,
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                        )
                        TextButton(onClick = actions.onRemoveInvalidSelection) {
                            Text(stringResource(R.string.location_batch_remove_unavailable))
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = actions.onContinueToConfirm) {
                Text(stringResource(R.string.location_batch_continue))
            }
        },
        dismissButton = {
            TextButton(onClick = actions.onBackStep) {
                Text(stringResource(R.string.common_cancel))
            }
        },
    )
}

@Composable
private fun ConfirmDialog(
    state: LocationContentsUiState,
    actions: BatchActions,
) {
    val noLocation = stringResource(R.string.add_exemplar_no_location)
    val destinationLabel = when (state.destinationId) {
        null -> noLocation
        else -> state.destinationOptions.firstOrNull { it.id == state.destinationId }?.label
            ?: state.locationLabels[state.destinationId]
            ?: state.destinationId
    }
    AlertDialog(
        onDismissRequest = { if (!state.executing) actions.onBackStep() },
        title = { Text(stringResource(R.string.location_batch_confirm_title)) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                if (state.origins.size <= 1) {
                    val origin = state.origins.firstOrNull()
                    val originLabel = when {
                        origin == null -> "—"
                        origin.locationId == null -> noLocation
                        else -> origin.label ?: origin.locationId
                    }
                    Text(stringResource(R.string.location_batch_summary_origin, originLabel))
                } else {
                    Text(stringResource(R.string.location_batch_summary_origins))
                    state.origins.forEach { origin ->
                        val originLabel = if (origin.locationId == null) {
                            noLocation
                        } else {
                            origin.label ?: origin.locationId.orEmpty()
                        }
                        Text(
                            text = pluralStringResource(
                                R.plurals.location_batch_summary_origin_line,
                                origin.count,
                                originLabel,
                                origin.count,
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                    Text(
                        stringResource(
                            R.string.location_batch_summary_origin_locations,
                            state.origins.size,
                        ),
                    )
                }
                Text(stringResource(R.string.location_batch_summary_destination, destinationLabel))
                Text(
                    stringResource(
                        R.string.location_batch_summary_count,
                        state.selected.size,
                    ),
                )
                if (state.note.isNotBlank()) {
                    Text(
                        stringResource(
                            R.string.location_batch_summary_note,
                            state.note.trim(),
                        ),
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(stringResource(R.string.location_batch_confirm_question))
                if (state.executing) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp))
                        Text(stringResource(R.string.location_batch_progress))
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = actions.onConfirm,
                enabled = !state.executing,
                modifier = Modifier.testTag("location_batch_confirm"),
            ) {
                Text(stringResource(R.string.location_batch_confirm_button))
            }
        },
        dismissButton = {
            TextButton(
                onClick = actions.onBackStep,
                enabled = !state.executing,
            ) {
                Text(stringResource(R.string.common_cancel))
            }
        },
    )
}

@Composable
private fun SelectAllConfirmDialog(
    state: LocationContentsUiState,
    actions: BatchActions,
) {
    val shown = if (state.visibleItems.isEmpty() && state.query.isBlank()) {
        state.items
    } else {
        state.visibleItems
    }
    val outside = (state.items.size - shown.size).coerceAtLeast(0)
    AlertDialog(
        onDismissRequest = actions.onDismissSelectAll,
        title = { Text(stringResource(R.string.location_batch_select_all_confirm_title)) },
        text = {
            Text(
                pluralStringResource(
                    R.plurals.location_batch_select_all_confirm_body,
                    outside,
                    outside,
                    state.items.size,
                ),
            )
        },
        confirmButton = {
            TextButton(onClick = actions.onConfirmSelectAll) {
                Text(stringResource(R.string.labels_select_all))
            }
        },
        dismissButton = {
            TextButton(onClick = actions.onDismissSelectAll) {
                Text(stringResource(R.string.common_cancel))
            }
        },
    )
}

@Composable
private fun batchMessageText(message: BatchMessage): String = when (message) {
    is BatchMessage.Success -> {
        val destination = message.destinationName
            ?: stringResource(R.string.add_exemplar_no_location)
        pluralStringResource(
            R.plurals.location_batch_success,
            message.count,
            message.count,
            destination,
        )
    }
    is BatchMessage.Error -> stringResource(
        when (message.kind) {
            BatchErrorKind.EMPTY -> R.string.location_batch_error_empty
            BatchErrorKind.DUPLICATES -> R.string.location_batch_error_duplicates
            BatchErrorKind.DESTINATION_MISSING -> R.string.location_batch_error_destination_missing
            BatchErrorKind.DESTINATION_ARCHIVED -> R.string.location_batch_error_destination_archived
            BatchErrorKind.ITEM_MISSING -> R.string.location_batch_error_item_missing
            BatchErrorKind.ITEM_CHANGED -> R.string.location_batch_error_item_changed
            BatchErrorKind.UNAVAILABLE -> R.string.location_batch_error_unavailable
            BatchErrorKind.SAME_ORIGIN -> R.string.location_batch_error_same_origin
            BatchErrorKind.FAILED -> R.string.location_batch_error_failed
        },
    )
}

@Composable
private fun InventoryRow(
    item: InventoryItem,
    selectionMode: Boolean,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val selectedText = stringResource(R.string.location_batch_state_selected)
    val notSelectedText = stringResource(R.string.location_batch_state_not_selected)
    val rowModifier = if (selectionMode) {
        Modifier
            .fillMaxWidth()
            .toggleable(value = selected, role = Role.Checkbox, onValueChange = { onClick() })
            .semantics { stateDescription = if (selected) selectedText else notSelectedText }
            .testTag("location_batch_item_${item.exemplarId}")
    } else {
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    }
    Card(modifier = rowModifier) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .then(if (selectionMode) Modifier.heightIn(min = 48.dp) else Modifier)
                .padding(
                    horizontal = if (selectionMode) 12.dp else 14.dp,
                    vertical = if (selectionMode) 4.dp else 10.dp,
                ),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (selectionMode) {
                // O Checkbox é parte do mesmo alvo da linha: não recebe clique próprio para
                // não duplicar o anúncio (ui-contract «Acessibilidade»).
                Checkbox(checked = selected, onCheckedChange = null)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.title,
                    style = if (selectionMode) {
                        MaterialTheme.typography.bodyMedium
                    } else {
                        MaterialTheme.typography.titleMedium
                    },
                )
                Text(
                    text = listOfNotNull(
                        item.internalCode,
                        item.locationName,
                        stringResource(item.condition.labelRes()),
                    ).joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
