package br.com.diecastcollector.feature.organization

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.Card
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import br.com.diecastcollector.R
import br.com.diecastcollector.ui.components.HelpTopBarAction
import br.com.diecastcollector.domain.model.CollectionItemStatus
import br.com.diecastcollector.ui.components.ActionEmphasis
import br.com.diecastcollector.ui.components.AdaptableCardActions
import br.com.diecastcollector.ui.components.AdaptiveGrid
import br.com.diecastcollector.ui.components.CardAction
import br.com.diecastcollector.ui.components.ItemThumbnail
import br.com.diecastcollector.ui.components.ProgressBar
import br.com.diecastcollector.ui.components.SubscreenTopBar

/** Marcas de teste dos itens da coleção (T323). */
public object CollectionDetailTags {
    public const val ITEM: String = "collection-item"

    /** Confirmação de remoção — o rótulo «Remover» também está no item da lista (T323). */
    public const val CONFIRM_REMOVE: String = "collection-item-remove-confirm"

    /** Menu de ações do cabeçalho (⋮ do topo), onde fica «Arquivar». */
    public const val HEADER_MENU: String = "collection-header-menu"
}

/**
 * Detalhe da coleção (T071, T072).
 *
 * Duas listas com papéis diferentes: "faltando" responde o que comprar; "itens" permite
 * marcar o que não é colecionável ou remover. Marcar como não colecionável não apaga nada —
 * só tira o item do denominador do progresso.
 */
@Composable
public fun CollectionDetailScreen(
    onBack: () -> Unit,
    onEdit: (collectionId: String) -> Unit,
    modifier: Modifier = Modifier,
    onShowcase: (collectionId: String) -> Unit = {},
    viewModel: CollectionDetailViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsState()

    LaunchedEffect(state.archived) {
        if (state.archived) onBack()
    }

    CollectionDetailContent(
        state = state,
        onBack = onBack,
        onEdit = { onEdit(state.collectionId) },
        onShowcase = { onShowcase(state.collectionId) },
        onAdd = viewModel::onAdd,
        onToggleNonCollectible = viewModel::onToggleNonCollectible,
        onRemoveItem = viewModel::onRemoveItem,
        onArchive = viewModel::onArchive,
        onMessageShown = viewModel::onMessageShown,
        modifier = modifier,
    )
}

@Composable
internal fun CollectionDetailContent(
    state: CollectionDetailUiState,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onAdd: (CollectionOption) -> Unit,
    onShowcase: () -> Unit = {},
    onToggleNonCollectible: (CollectionItemStatus) -> Unit,
    onRemoveItem: (CollectionItemStatus) -> Unit,
    onArchive: () -> Unit,
    onMessageShown: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val snackbarHostState = remember { SnackbarHostState() }
    var showPicker by remember { mutableStateOf(false) }
    var headerMenuOpen by remember { mutableStateOf(false) }
    var confirmArchive by remember { mutableStateOf(false) }
    // Guarda o id, não o item: a confirmação remove sempre o item atual da lista.
    var confirmRemoveId by remember { mutableStateOf<String?>(null) }
    val confirmRemove = state.items.firstOrNull { it.itemId == confirmRemoveId }

    val messageText = state.message?.text()

    LaunchedEffect(state.message) {
        messageText?.let {
            snackbarHostState.showSnackbar(it)
            onMessageShown()
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        floatingActionButton = {
            if (state.progress != null) {
                // Com rótulo dentro, o FAB tem de ser o estendido: o redondo corta
                // o texto (SPEC 022, seção 15 — FR-4037).
                ExtendedFloatingActionButton(onClick = { showPicker = true }) {
                    Text(stringResource(R.string.collection_detail_add_item))
                }
            }
        },
    ) { padding ->
        when {
            state.loading -> Text(
                text = stringResource(R.string.collections_loading),
                modifier = Modifier.padding(padding).padding(16.dp),
                style = MaterialTheme.typography.bodyMedium,
            )
            state.notFound -> Column(
                modifier = Modifier.padding(padding).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = stringResource(R.string.collection_detail_not_found),
                    style = MaterialTheme.typography.titleMedium,
                )
                HelpTopBarAction()
                TextButton(onClick = onBack) {
                    Text(stringResource(R.string.collections_back))
                }
            }
            else -> Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
            ) {
                SubscreenTopBar(
                    title = state.name,
                    subtitle = stringResource(R.string.collection_detail_label),
                    onBack = onBack,
                    backContentDescription = stringResource(R.string.collections_back),
                    titleMaxLines = 2,
                    actions = {
                        // Arquivar é ação pouco frequente: fica no menu ⋮ do topo para o
                        // cabeçalho mostrar só o que é usado (Vitrine e Editar).
                        Box {
                            IconButton(
                                onClick = { headerMenuOpen = true },
                                modifier = Modifier.testTag(CollectionDetailTags.HEADER_MENU),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.MoreVert,
                                    contentDescription = stringResource(R.string.common_more_actions),
                                )
                            }
                            DropdownMenu(
                                expanded = headerMenuOpen,
                                onDismissRequest = { headerMenuOpen = false },
                            ) {
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.collection_detail_archive)) },
                                    onClick = {
                                        headerMenuOpen = false
                                        confirmArchive = true
                                    },
                                )
                            }
                        }
                    },
                )
                AdaptiveGrid(
                    modifier = Modifier.weight(1f),
                    // O cabeçalho ocupa a linha toda; os itens da coleção ganham a segunda
                    // coluna a partir da janela média e param nela mesmo em 1.000 dp, porque
                    // o cartão tem foto, nome, contagem e duas ações (T318, FR-307).
                    minItemSize = 320.dp,
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 96.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        HeaderActions(
                            state = state,
                            onEdit = onEdit,
                            onShowcase = onShowcase,
                        )
                    }
                    // Coleção sem itens não tem progresso nem faltantes: mostrar barra vazia,
                    // «0%» e «Nada faltando» confundia. O cabeçalho avisa que ainda não há itens.
                    val emptyCollection = state.progress?.itemCount == 0
                    if (!emptyCollection) {
                        item(span = { GridItemSpan(maxLineSpan) }) { ProgressCard(state) }
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            Text(
                                text = stringResource(
                                    R.string.collection_detail_missing_title,
                                    state.missing.size,
                                ),
                                style = MaterialTheme.typography.titleMedium,
                                modifier = Modifier.padding(top = 8.dp),
                            )
                        }
                        if (state.missing.isEmpty()) {
                            item(span = { GridItemSpan(maxLineSpan) }) {
                                Text(
                                    text = stringResource(R.string.collection_detail_missing_empty),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        } else {
                            items(state.missing, key = { "missing-${it.itemId}" }) { item ->
                                MissingRow(item)
                            }
                        }
                    }
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        Text(
                            text = stringResource(R.string.collection_detail_items_title),
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.padding(top = 8.dp),
                        )
                    }
                    if (state.items.isEmpty()) {
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            Text(
                                text = stringResource(R.string.collection_detail_items_empty),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    } else {
                        items(state.items, key = { it.itemId }) { item ->
                            ItemRow(
                                item = item,
                                enabled = !state.busy,
                                onToggleNonCollectible = { onToggleNonCollectible(item) },
                                onRemove = { confirmRemoveId = item.itemId },
                            )
                        }
                    }
                }
            }
        }
    }

    if (showPicker) {
        CollectionItemPicker(
            options = state.options,
            onPick = { option ->
                onAdd(option)
                showPicker = false
            },
            onDismiss = { showPicker = false },
        )
    }

    if (confirmArchive) {
        AlertDialog(
            onDismissRequest = { confirmArchive = false },
            title = { Text(stringResource(R.string.collection_detail_archive_title)) },
            text = { Text(stringResource(R.string.collection_detail_archive_message)) },
            confirmButton = {
                TextButton(onClick = {
                    confirmArchive = false
                    onArchive()
                }) {
                    Text(stringResource(R.string.collection_detail_archive))
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmArchive = false }) {
                    Text(stringResource(R.string.common_cancel))
                }
            },
        )
    }

    // Remover tira o item do progresso e não tem desfazer: por isso pede confirmação,
    // como o arquivamento. O diálogo fecha antes da chamada para o toque duplo não
    // executar a remoção duas vezes.
    if (confirmRemove != null) {
        AlertDialog(
            onDismissRequest = { confirmRemoveId = null },
            title = { Text(stringResource(R.string.collection_detail_remove_title)) },
            text = { Text(stringResource(R.string.collection_detail_remove_message)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmRemoveId = null
                        onRemoveItem(confirmRemove)
                    },
                    modifier = Modifier.testTag(CollectionDetailTags.CONFIRM_REMOVE),
                ) {
                    Text(stringResource(R.string.collection_detail_remove))
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmRemoveId = null }) {
                    Text(stringResource(R.string.common_cancel))
                }
            },
        )
    }
}

@Composable
private fun HeaderActions(
    state: CollectionDetailUiState,
    onEdit: () -> Unit,
    onShowcase: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        // Duas ações com papéis claros: Editar é a principal (preenchida) e Vitrine, a
        // alternativa (contornada). Em fonte ampliada as duas passam a menu em vez de sair
        // da tela, e o título fica com a largura que sobra (T318, FR-309). Arquivar fica
        // no menu ⋮ do SubscreenTopBar; Voltar é a seta de lá.
        AdaptableCardActions(
            modifier = Modifier.fillMaxWidth(),
            actions = listOfNotNull(
                if (state.progress != null) {
                    CardAction(
                        label = stringResource(R.string.showcase_open),
                        onClick = onShowcase,
                        emphasis = ActionEmphasis.SECONDARY,
                    )
                } else {
                    null
                },
                CardAction(
                    label = stringResource(R.string.collection_detail_edit),
                    onClick = onEdit,
                    emphasis = ActionEmphasis.PRIMARY,
                ),
            ),
        )
        if (state.progress?.itemCount == 0) {
            Text(
                text = stringResource(R.string.collections_no_items),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun ProgressCard(state: CollectionDetailUiState) {
    val progress = state.progress ?: return
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ProgressBar(
                    fraction = progress.percent / 100f,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = stringResource(R.string.collections_percent, progress.percent),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            Text(
                text = pluralStringResource(
                    R.plurals.collections_progress,
                    progress.known,
                    progress.owned,
                    progress.known,
                ),
                style = MaterialTheme.typography.bodyMedium,
            )
            Text(
                text = pluralStringResource(
                    R.plurals.collection_detail_missing_progress,
                    progress.itemCount,
                    state.missing.size,
                    progress.itemCount,
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun MissingRow(item: CollectionItemStatus) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = item.label,
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = stringResource(
                    R.string.collection_detail_units,
                    item.ownedUnits,
                    item.expected,
                ),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.error,
            )
        }
    }
}

@Composable
private fun ItemRow(
    item: CollectionItemStatus,
    enabled: Boolean,
    onToggleNonCollectible: () -> Unit,
    onRemove: () -> Unit,
) {
    var menuOpen by remember { mutableStateOf(false) }
    val menuDescription = stringResource(R.string.common_more_actions)
    Card(modifier = Modifier.fillMaxWidth().testTag(CollectionDetailTags.ITEM)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 14.dp, end = 4.dp, top = 10.dp, bottom = 10.dp),
            // Topo: o menu de três pontos acompanha o título e o contador, não o centro.
            verticalAlignment = Alignment.Top,
        ) {
            // A foto vem do exemplar possuído do item (o DAO pega a principal, senão a
            // primeira da variante/modelo). Item sem exemplar possuído mostra o marcador
            // neutro: a linha continua legível e diz "0 de 1".
            ItemThumbnail(
                photoPath = item.photoPath,
                contentDescription = stringResource(R.string.catalog_thumbnail_photo, item.label),
                size = 64.dp,
            )
            Spacer(Modifier.width(12.dp))
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = item.label,
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                // Status de leitura, igual nos dois estados: não parece botão. As duas
                // ações ficam no menu de três pontos à direita do cartão.
                Text(
                    text = stringResource(
                        if (item.nonCollectible) {
                            R.string.collection_detail_ignored
                        } else {
                            R.string.collection_detail_in_progress
                        },
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(Modifier.width(8.dp))
            // Canto superior direito: contador e ⋮ na mesma linha, no topo do cartão.
            Row(verticalAlignment = Alignment.Top) {
                Text(
                    text = stringResource(
                        R.string.collection_detail_units,
                        item.ownedUnits,
                        item.expected,
                    ),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    // Centraliza com o glifo do ⋮, que fica no topo da área de toque.
                    modifier = Modifier.padding(top = 4.dp),
                )
                Box {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .clickable(
                                enabled = enabled,
                                role = Role.Button,
                                onClick = { menuOpen = true },
                            )
                            .semantics { contentDescription = menuDescription },
                        contentAlignment = Alignment.TopCenter,
                    ) {
                        Icon(
                            imageVector = Icons.Filled.MoreVert,
                            contentDescription = null,
                            modifier = Modifier.size(24.dp),
                        )
                    }
                    DropdownMenu(
                        expanded = menuOpen,
                        onDismissRequest = { menuOpen = false },
                    ) {
                        DropdownMenuItem(
                            text = {
                                Text(
                                    stringResource(
                                        if (item.nonCollectible) {
                                            R.string.collection_detail_unmark_non_collectible
                                        } else {
                                            R.string.collection_detail_mark_non_collectible
                                        },
                                    ),
                                )
                            },
                            onClick = {
                                menuOpen = false
                                onToggleNonCollectible()
                            },
                            enabled = enabled,
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.collection_detail_remove)) },
                            onClick = {
                                menuOpen = false
                                onRemove()
                            },
                            enabled = enabled,
                        )
                    }
                }
            }
        }
    }
}
