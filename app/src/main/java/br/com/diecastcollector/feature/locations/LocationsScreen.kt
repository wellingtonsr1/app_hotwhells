package br.com.diecastcollector.feature.locations

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import br.com.diecastcollector.ui.components.FilterChip
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import br.com.diecastcollector.R
import br.com.diecastcollector.ui.components.CardAction
import br.com.diecastcollector.ui.components.CompactActionRow
import br.com.diecastcollector.ui.components.SubscreenTopBar
import br.com.diecastcollector.ui.components.HelpTopBarAction
import br.com.diecastcollector.domain.model.LocationArchivePolicy
import br.com.diecastcollector.domain.label.LabelPreset
import br.com.diecastcollector.domain.model.LocationType
import br.com.diecastcollector.ui.components.AdaptiveGrid

/**
 * Árvore de localizações (T102) e o diálogo de exclusão com decisão explícita (T104).
 *
 * A exclusão nunca decide pelos exemplares: com exemplares dentro, o colecionador escolhe
 * mover ou arquivar; com sublocalização ativa, a exclusão é recusada e explicada.
 */
@Composable
public fun LocationsScreen(
    onBack: () -> Unit,
    onOpenContents: (locationId: String) -> Unit,
    modifier: Modifier = Modifier,
    // Ponto de entrada da geração de etiquetas: a localização da linha entra selecionada.
    onLabel: (preset: String) -> Unit = {},
    // Abre o conteúdo da localização já no modo de seleção em lote (spec 041, D-041-01).
    onMoveExemplars: (locationId: String) -> Unit = {},
    viewModel: LocationsViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsState()

    LocationsContent(
        state = state,
        onBack = onBack,
        onOpenContents = onOpenContents,
        onLabel = onLabel,
        onMoveExemplars = onMoveExemplars,
        onAdd = viewModel::onAdd,
        onEdit = viewModel::onEdit,
        onArchive = viewModel::onArchive,
        onMessageShown = viewModel::onMessageShown,
        modifier = modifier,
    )
}

@Composable
internal fun LocationsContent(
    state: LocationsUiState,
    onBack: () -> Unit,
    onOpenContents: (String) -> Unit,
    onAdd: (LocationType, String, String?) -> Unit,
    onEdit: (String, String, LocationType) -> Unit,
    onArchive: (String, LocationArchivePolicy) -> Unit,
    onMessageShown: () -> Unit,
    modifier: Modifier = Modifier,
    onLabel: (String) -> Unit = {},
    onMoveExemplars: (String) -> Unit = {},
) {
    val snackbarHostState = remember { SnackbarHostState() }
    var addOpen by remember { mutableStateOf(false) }
    var addParentId by remember { mutableStateOf<String?>(null) }
    var renameTarget by remember { mutableStateOf<LocationRowModel?>(null) }
    var deleteTarget by remember { mutableStateOf<LocationRowModel?>(null) }
    // Busca no mesmo formato do Catálogo e da Lista de desejos: a lupa troca o
    // cabeçalho pelo campo inline, e o termo filtra os cards sem sair da tela.
    var searchOpen by rememberSaveable { mutableStateOf(false) }
    var query by rememberSaveable { mutableStateOf("") }
    val visibleRows = remember(state.rows, query) {
        if (query.isBlank()) {
            state.rows
        } else {
            state.rows.filter { locationSearchMatches(it.name, query) }
        }
    }

    val message = state.message?.asText()
    LaunchedEffect(state.message) {
        if (message != null) {
            snackbarHostState.showSnackbar(message)
            onMessageShown()
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        floatingActionButton = {
            // FAB estendido: o rótulo precisa caber inteiro (SPEC 022, FR-4037).
            ExtendedFloatingActionButton(onClick = {
                addParentId = null
                addOpen = true
            }) {
                Text(stringResource(R.string.locations_add))
            }
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            if (searchOpen) {
                LocationSearchField(
                    query = query,
                    hint = stringResource(R.string.locations_search_hint),
                    onQueryChange = { query = it },
                    onClearSearch = { query = "" },
                    onCloseSearch = {
                        query = ""
                        searchOpen = false
                    },
                    modifier = Modifier.padding(start = 4.dp, end = 16.dp, top = 8.dp, bottom = 4.dp),
                )
            } else {
                SubscreenTopBar(
                    title = stringResource(R.string.locations_title),
                    onBack = onBack,
                    backContentDescription = stringResource(R.string.locations_back),
                ) {
                    IconButton(
                        onClick = { searchOpen = true },
                        // 48 dp explícitos: alvo mínimo de toque, como na lupa do Catálogo.
                        modifier = Modifier.size(48.dp),
                    ) {
                        Icon(
                            Icons.Filled.Search,
                            contentDescription = stringResource(R.string.locations_search_open),
                        )
                    }
                    // A lupa vem antes da ajuda: busca é a ação principal do cabeçalho.
                    HelpTopBarAction()
                }
            }

            when {
                state.loading -> Text(
                    text = stringResource(R.string.locations_loading),
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
                // Nenhum resultado é estado próprio, como no Catálogo: o campo e o termo
                // continuam acima e a mensagem ocupa o lugar da lista.
                visibleRows.isEmpty() && query.isNotBlank() -> LocationNoResults(
                    title = stringResource(R.string.locations_search_empty_title),
                    onClearSearch = { query = "" },
                )
                state.isEmpty -> Column(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = stringResource(R.string.locations_empty_title),
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Text(
                        text = stringResource(R.string.locations_empty_hint),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                else -> AdaptiveGrid(
                    // Localização tem recuo de hierarquia e três ações: 300 dp mantém
                    // 1 coluna no celular e 2–3 no tablet sem apertar os botões (T320).
                    minItemSize = 300.dp,
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        top = 8.dp,
                        bottom = 96.dp,
                    ),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    items(visibleRows, key = { it.id }) { row ->
                        LocationRow(
                            row = row,
                            onOpen = { onOpenContents(row.id) },
                            onLabel = { onLabel(LabelPreset.forLocationItems(row.id)) },
                            onMove = { onMoveExemplars(row.id) },
                            onAddChild = {
                                addParentId = row.id
                                addOpen = true
                            },
                            onRename = { renameTarget = row },
                            onDelete = { deleteTarget = row },
                        )
                    }
                }
            }
        }
    }

    if (addOpen) {
        AddLocationDialog(
            parentId = addParentId,
            parentName = state.rows.firstOrNull { it.id == addParentId }?.name,
            onConfirm = { type, name ->
                onAdd(type, name, addParentId)
                addOpen = false
            },
            onDismiss = { addOpen = false },
        )
    }

    renameTarget?.let { target ->
        EditLocationDialog(
            initialName = target.name,
            initialType = target.type,
            onConfirm = { name, type ->
                onEdit(target.id, name, type)
                renameTarget = null
            },
            onDismiss = { renameTarget = null },
        )
    }

    deleteTarget?.let { target ->
        DeleteLocationDialog(
            row = target,
            moveTargets = state.moveTargets(target.id),
            onConfirm = { policy ->
                onArchive(target.id, policy)
                deleteTarget = null
            },
            onDismiss = { deleteTarget = null },
        )
    }
}

/**
 * Correspondência do nome da localização com o mesmo critério da busca de Catálogo,
 * Coleções e Lista de desejos (spec 019): o termo é quebrado em sequências alfanuméricas e
 * cada uma precisa ser prefixo de uma palavra do nome — sem exigir ordem, caixa ou acento.
 */
internal fun locationSearchMatches(name: String, query: String): Boolean {
    val terms = query.split(LOCATION_NON_ALPHANUMERIC).filter { it.isNotEmpty() }
    if (terms.isEmpty()) return true
    val words = name.split(LOCATION_NON_ALPHANUMERIC)
        .map { it.withoutAccents() }
        .filter { it.isNotEmpty() }
    return terms.all { term ->
        val normalized = term.withoutAccents()
        words.any { it.startsWith(normalized) }
    }
}

private val LOCATION_NON_ALPHANUMERIC = Regex("[^\\p{L}\\p{N}]+")

private val ACCENT_MARKS = Regex("\\p{M}+")

private fun String.withoutAccents(): String {
    // ASCII não tem marcas combinantes: evita Normalizer e regex na maioria dos nomes.
    if (all { it.code < 0x80 }) return lowercase()
    return java.text.Normalizer.normalize(this, java.text.Normalizer.Form.NFD)
        .replace(ACCENT_MARKS, "")
        .lowercase()
}

/**
 * Campo de pesquisa inline, com lupa à esquerda e X à direita dentro do campo.
 * O X limpa o termo e devolve o índice; a seta encerra a pesquisa.
 */
@Composable
internal fun LocationSearchField(
    query: String,
    hint: String,
    onQueryChange: (String) -> Unit,
    onClearSearch: () -> Unit,
    onCloseSearch: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val fieldFocus = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    LaunchedEffect(Unit) { fieldFocus.requestFocus() }
    Row(
        // `widthIn` antes de `fillMaxWidth`: na ordem inversa o `fillMaxWidth` fixa a
        // largura do pai e o limite de 720 dp é ignorado.
        modifier = modifier
            .widthIn(max = 720.dp)
            .fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(
            onClick = {
                keyboard?.hide()
                onCloseSearch()
            },
            modifier = Modifier.size(48.dp),
        ) {
            Icon(
                Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = stringResource(R.string.catalog_search_close),
            )
        }
        OutlinedTextField(
            value = query,
            onValueChange = onQueryChange,
            modifier = Modifier
                .weight(1f)
                .focusRequester(fieldFocus),
            singleLine = true,
            trailingIcon = if (query.isEmpty()) {
                null
            } else {
                {
                    IconButton(onClick = onClearSearch, modifier = Modifier.size(48.dp)) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = stringResource(R.string.catalog_search_clear),
                        )
                    }
                }
            },
        )
    }
}

/** Nenhuma localização para o termo: mesma mensagem e ação de limpar do Catálogo. */
@Composable
internal fun LocationNoResults(title: String, onClearSearch: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center,
        )
        Text(
            text = stringResource(R.string.catalog_search_empty_hint),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        TextButton(onClick = onClearSearch) {
            Text(stringResource(R.string.catalog_search_clear))
        }
    }
}

@Composable
private fun LocationRow(
    row: LocationRowModel,
    onOpen: () -> Unit,
    onAddChild: () -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit,
    onLabel: () -> Unit = {},
    onMove: () -> Unit = {},
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = (row.depth * 16).dp)
            .clickable(onClick = onOpen),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            var menuOpen by remember { mutableStateOf(false) }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = row.name,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = pluralStringResource(
                        R.plurals.locations_exemplar_count,
                        row.exemplarCount,
                        row.exemplarCount,
                    ),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                // Ações menos frequentes ficam no canto superior direito do cartão.
                Box {
                    IconButton(
                        onClick = { menuOpen = true },
                        modifier = Modifier.size(48.dp),
                    ) {
                        Icon(
                            Icons.Filled.MoreVert,
                            contentDescription = stringResource(R.string.common_more_actions),
                        )
                    }
                    DropdownMenu(
                        expanded = menuOpen,
                        onDismissRequest = { menuOpen = false },
                    ) {
                        // BR-824: a ação «Mover exemplares» só é oferecida quando há
                        // exemplares no escopo (sem exemplares, o menu mostra só «Excluir»).
                        if (row.exemplarCount > 0) {
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.location_batch_action_move)) },
                                onClick = {
                                    menuOpen = false
                                    onMove()
                                },
                            )
                        }
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.locations_delete)) },
                            onClick = {
                                menuOpen = false
                                onDelete()
                            },
                        )
                    }
                }
            }
            Text(
                text = buildString {
                    append(stringResource(row.type.labelRes()))
                    if (row.hasChildren) {
                        append(" · ")
                        append(stringResource(R.string.locations_subtree_count, row.subtreeCount))
                    }
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            // As ações frequentes ficam visíveis no cartão; «Excluir» fica no menu do topo.
            CompactActionRow(
                actions = listOf(
                    CardAction(
                        label = stringResource(R.string.locations_add_child),
                        onClick = onAddChild,
                    ),
                    CardAction(
                        label = stringResource(R.string.locations_rename),
                        onClick = onRename,
                    ),
                    CardAction(
                        label = stringResource(R.string.labels_action_exemplars),
                        onClick = onLabel,
                    ),
                ),
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddLocationDialog(
    parentId: String?,
    parentName: String?,
    onConfirm: (LocationType, String) -> Unit,
    onDismiss: () -> Unit,
) {
    var name by remember { mutableStateOf("") }
    var type by remember { mutableStateOf(LocationType.SHELF) }
    var expanded by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                stringResource(
                    if (parentId == null) {
                        R.string.locations_add_title
                    } else {
                        R.string.locations_add_child_title
                    },
                ),
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(stringResource(R.string.locations_name)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                LocationTypeField(
                    type = type,
                    expanded = expanded,
                    onExpandedChange = { expanded = it },
                    onSelect = {
                        type = it
                        expanded = false
                    },
                )
                Text(
                    text = stringResource(R.string.locations_parent) + ": " +
                        (parentName ?: stringResource(R.string.locations_no_parent)),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onConfirm(type, name) },
                enabled = name.isNotBlank(),
            ) {
                Text(stringResource(R.string.locations_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.common_cancel))
            }
        },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LocationTypeField(
    type: LocationType,
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    onSelect: (LocationType) -> Unit,
) {
    // Campo de lista suspensa com seta: o texto solto não indicava que o tipo se podia mudar.
    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = onExpandedChange,
    ) {
        OutlinedTextField(
            value = stringResource(type.labelRes()),
            onValueChange = {},
            readOnly = true,
            label = { Text(stringResource(R.string.locations_type)) },
            trailingIcon = {
                ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded)
            },
            modifier = Modifier
                .fillMaxWidth()
                .menuAnchor(MenuAnchorType.PrimaryNotEditable),
        )
        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { onExpandedChange(false) },
        ) {
            LocationType.entries.forEach { option ->
                DropdownMenuItem(
                    text = { Text(stringResource(option.labelRes())) },
                    onClick = { onSelect(option) },
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EditLocationDialog(
    initialName: String,
    initialType: LocationType,
    onConfirm: (String, LocationType) -> Unit,
    onDismiss: () -> Unit,
) {
    var name by remember { mutableStateOf(initialName) }
    var type by remember { mutableStateOf(initialType) }
    var expanded by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.locations_edit_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(stringResource(R.string.locations_name)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                LocationTypeField(
                    type = type,
                    expanded = expanded,
                    onExpandedChange = { expanded = it },
                    onSelect = {
                        type = it
                        expanded = false
                    },
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(name, type) }, enabled = name.isNotBlank()) {
                Text(stringResource(R.string.locations_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.common_cancel))
            }
        },
    )
}

@Composable
internal fun DeleteLocationDialog(
    row: LocationRowModel,
    moveTargets: List<LocationRowModel>,
    onConfirm: (LocationArchivePolicy) -> Unit,
    onDismiss: () -> Unit,
) {
    var moveChosen by remember { mutableStateOf(false) }
    var targetId by remember { mutableStateOf<String?>(null) }
    var targetExpanded by remember { mutableStateOf(false) }

    val blocked = row.hasChildren
    // A exclusão só trata os possuídos desta localização; com sublocalização ela nem passa.
    val hasExemplars = row.exemplarCount > 0

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.locations_delete_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(row.name, style = MaterialTheme.typography.titleMedium)
                when {
                    blocked -> Text(
                        pluralStringResource(
                            R.plurals.locations_delete_blocked,
                            row.childCount,
                            row.childCount,
                        ),
                        color = MaterialTheme.colorScheme.error,
                    )
                    !hasExemplars -> Text(stringResource(R.string.locations_delete_empty))
                    else -> {
                        Text(
                            pluralStringResource(
                                R.plurals.locations_delete_with_exemplars,
                                row.exemplarCount,
                                row.exemplarCount,
                            ),
                        )
                        // Empilhados: lado a lado, o rótulo de "Mover" ocupa a largura do
                        // diálogo e o de "Arquivar" fica fora da tela.
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            FilterChip(
                                selected = moveChosen,
                                onClick = { moveChosen = true },
                                label = { Text(stringResource(R.string.locations_delete_move)) },
                            )
                            FilterChip(
                                selected = !moveChosen,
                                onClick = { moveChosen = false },
                                label = { Text(stringResource(R.string.locations_delete_archive)) },
                            )
                        }
                        if (moveChosen) {
                            Box {
                                TextButton(onClick = { targetExpanded = true }) {
                                    val label = moveTargets.firstOrNull { it.id == targetId }?.name
                                        ?: stringResource(R.string.locations_move_target)
                                    Text(
                                        stringResource(R.string.locations_move_target) + ": " + label,
                                    )
                                }
                                DropdownMenu(
                                    expanded = targetExpanded,
                                    onDismissRequest = { targetExpanded = false },
                                ) {
                                    moveTargets.forEach { option ->
                                        DropdownMenuItem(
                                            text = { Text(option.name) },
                                            onClick = {
                                                targetId = option.id
                                                targetExpanded = false
                                            },
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (!blocked) {
                val enabled = !hasExemplars || (moveChosen && targetId != null) || !moveChosen
                TextButton(
                    onClick = {
                        val policy = when {
                            !hasExemplars -> LocationArchivePolicy.None
                            moveChosen -> LocationArchivePolicy.MoveTo(targetId.orEmpty())
                            else -> LocationArchivePolicy.ArchiveExemplars
                        }
                        onConfirm(policy)
                    },
                    enabled = enabled,
                ) {
                    Text(
                        text = stringResource(R.string.locations_delete_confirm),
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.common_close))
            }
        },
    )
}

@Composable
private fun LocationsMessage.asText(): String = when (this) {
    is LocationsMessage.MovedExemplars ->
        pluralStringResource(R.plurals.locations_archived_moved, count, count)
    is LocationsMessage.ArchivedExemplars ->
        pluralStringResource(R.plurals.locations_archived_archived, count, count)
    LocationsMessage.ArchivedLocation -> stringResource(R.string.locations_archived_empty)
    is LocationsMessage.Failure -> message.text()
}

private fun LocationType.labelRes(): Int = when (this) {
    LocationType.ENVIRONMENT -> R.string.location_type_environment
    LocationType.CABINET -> R.string.location_type_cabinet
    LocationType.RACK -> R.string.location_type_rack
    LocationType.SHELF -> R.string.location_type_shelf
    LocationType.CRATE -> R.string.location_type_crate
    LocationType.DRAWER -> R.string.location_type_drawer
    LocationType.DISPLAY -> R.string.location_type_display
    LocationType.COMPARTMENT -> R.string.location_type_compartment
    LocationType.CUSTOM -> R.string.location_type_custom
}
