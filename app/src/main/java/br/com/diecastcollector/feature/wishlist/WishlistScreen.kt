package br.com.diecastcollector.feature.wishlist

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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import br.com.diecastcollector.R
import br.com.diecastcollector.ui.components.HelpTopBarAction
import br.com.diecastcollector.domain.model.WishlistItem
import br.com.diecastcollector.domain.model.WishlistStatus
import br.com.diecastcollector.domain.repository.WishlistEntry
import br.com.diecastcollector.ui.components.ActionEmphasis
import br.com.diecastcollector.ui.components.AdaptableCardActions
import br.com.diecastcollector.ui.components.CardAction
import br.com.diecastcollector.ui.components.ItemThumbnail
import br.com.diecastcollector.ui.format.formatMoneyPtBr

/**
 * Lista de desejos (T077).
 *
 * O que está em aberto vem primeiro, por prioridade. Cada cartão permite converter em
 * aquisição, abrir o link de referência, editar ou desistir; o histórico continua visível
 * com o status em vez de desaparecer.
 */
@Composable
public fun WishlistScreen(
    onAdd: () -> Unit,
    onEdit: (itemId: String) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: WishlistViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }

    val messageText = state.message?.text()

    LaunchedEffect(state.message) {
        messageText?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.onMessageShown()
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { padding ->
        WishlistContent(
            state = state,
            onAdd = onAdd,
            onEdit = onEdit,
            onBuy = viewModel::onBuy,
            onDismiss = viewModel::onDismiss,
            modifier = Modifier.padding(padding),
        )
    }
}

@Composable
internal fun WishlistContent(
    state: WishlistUiState,
    onAdd: () -> Unit,
    onEdit: (String) -> Unit,
    onBuy: (WishlistEntry) -> Unit,
    onDismiss: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    // A pesquisa segue o padrão do Catálogo: o termo e o campo moram na tela, e a
    // lupa troca o cabeçalho pelo campo inline, sem empilhar as duas linhas.
    var searchOpen by rememberSaveable { mutableStateOf(false) }
    var query by rememberSaveable { mutableStateOf("") }
    // A ação só é executada depois da confirmação. Guardar o id, e não a entrada, evita
    // manter um objeto mutável na composição e permite achar o desejo atual na lista.
    var confirmBuyId by rememberSaveable { mutableStateOf<String?>(null) }
    var confirmDismissId by rememberSaveable { mutableStateOf<String?>(null) }
    val visibleItems = remember(state.items, query) {
        if (query.isBlank()) {
            state.items
        } else {
            state.items.filter { wishlistTitleMatches(it.title, query) }
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                // Mesmo topo do Painel e do Catálogo (12 dp), para o título ficar no
                // mesmo nível nas cinco telas das abas inferiores.
                .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (searchOpen) {
                WishlistSearchField(
                    query = query,
                    onQueryChange = { query = it },
                    onClearSearch = { query = "" },
                    onCloseSearch = {
                        query = ""
                        searchOpen = false
                    },
                    modifier = Modifier.padding(bottom = 4.dp),
                )
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    // Mesmo padrão de título da tela Ajustes: ícone da aba antes do texto.
                    Icon(
                        imageVector = Icons.Filled.FavoriteBorder,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(30.dp),
                    )
                    Spacer(Modifier.width(12.dp))
                    Text(
                        text = stringResource(R.string.wishlist_title),
                        style = MaterialTheme.typography.headlineSmall,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(
                        onClick = { searchOpen = true },
                        // 48 dp explícitos: alvo mínimo de toque, como na lupa do Catálogo.
                        modifier = Modifier.size(48.dp),
                    ) {
                        Icon(
                            Icons.Filled.Search,
                            contentDescription = stringResource(R.string.wishlist_search_open),
                        )
                    }
                    // A lupa vem antes da ajuda: busca é a ação principal do cabeçalho.
                    HelpTopBarAction()
                }
            }

            when {
                state.loading -> Text(
                    text = stringResource(R.string.wishlist_loading),
                    style = MaterialTheme.typography.bodyMedium,
                )
                state.items.isEmpty() -> Column(
                    modifier = Modifier.padding(top = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = stringResource(R.string.wishlist_empty_title),
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Text(
                        text = stringResource(R.string.wishlist_empty_hint),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                // Nenhum resultado é estado próprio, como no Catálogo: o campo e o termo
                // continuam acima e a mensagem ocupa o lugar da lista.
                visibleItems.isEmpty() -> WishlistNoResults(onClearSearch = { query = "" })
                else -> LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    // Espaço para o FAB estendido não cobrir o último cartão.
                    contentPadding = PaddingValues(bottom = 96.dp),
                ) {
                    items(visibleItems, key = { it.item.id }) { entry ->
                        WishlistCard(
                            entry = entry,
                            working = state.workingId == entry.item.id,
                            onEdit = { onEdit(entry.item.id) },
                            onBuy = { confirmBuyId = entry.item.id },
                            onDismiss = { confirmDismissId = entry.item.id },
                        )
                    }
                }
            }
        }
        // Mesmo formato e posição do «+ Mini» do Catálogo: ação estendida no canto
        // inferior direito, em vez do botão no cabeçalho (T341, FR-309). Fica dentro
        // do conteúdo para o estado continuar testável sem o ViewModel.
        ExtendedFloatingActionButton(
            onClick = onAdd,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp),
        ) {
            Text(stringResource(R.string.wishlist_add))
        }
    }

    val buyEntry = confirmBuyId?.let { id -> state.items.firstOrNull { it.item.id == id } }
    if (buyEntry != null) {
        AlertDialog(
            onDismissRequest = { confirmBuyId = null },
            title = { Text(stringResource(R.string.wishlist_buy_confirm_title)) },
            text = { Text(stringResource(R.string.wishlist_buy_confirm_message)) },
            confirmButton = {
                TextButton(
                    // Fecha antes de chamar: um segundo toque não encontra mais o diálogo.
                    onClick = {
                        confirmBuyId = null
                        onBuy(buyEntry)
                    },
                ) {
                    Text(stringResource(R.string.wishlist_buy_confirm_action))
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmBuyId = null }) {
                    Text(stringResource(R.string.common_cancel))
                }
            },
        )
    }

    if (confirmDismissId != null) {
        AlertDialog(
            onDismissRequest = { confirmDismissId = null },
            title = { Text(stringResource(R.string.wishlist_dismiss_confirm_title)) },
            text = { Text(stringResource(R.string.wishlist_dismiss_confirm_message)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        val id = confirmDismissId
                        confirmDismissId = null
                        if (id != null) onDismiss(id)
                    },
                ) {
                    Text(
                        text = stringResource(R.string.wishlist_dismiss_confirm_action),
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDismissId = null }) {
                    Text(stringResource(R.string.common_cancel))
                }
            },
        )
    }
}

/**
 * Correspondência do título do desejo com o mesmo critério da busca de Coleção e Séries
 * (spec 019): o termo é quebrado em sequências alfanuméricas e cada uma precisa ser prefixo
 * de uma palavra do título — sem exigir ordem, caixa ou acento.
 */
internal fun wishlistTitleMatches(title: String, query: String): Boolean {
    val terms = query.split(NON_ALPHANUMERIC).filter { it.isNotEmpty() }
    if (terms.isEmpty()) return true
    val words = title.split(NON_ALPHANUMERIC)
        .map { it.withoutAccents() }
        .filter { it.isNotEmpty() }
    return terms.all { term ->
        val normalized = term.withoutAccents()
        words.any { it.startsWith(normalized) }
    }
}

private val NON_ALPHANUMERIC = Regex("[^\\p{L}\\p{N}]+")

private fun String.withoutAccents(): String =
    java.text.Normalizer.normalize(this, java.text.Normalizer.Form.NFD)
        .replace(Regex("\\p{M}+"), "")
        .lowercase()

/**
 * Campo de pesquisa inline, na mesma forma do Catálogo: volta, campo com dica e limpar
 * quando houver termo. Encerrar devolve o cabeçalho normal e limpa o termo.
 */
@Composable
private fun WishlistSearchField(
    query: String,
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
            placeholder = { Text(stringResource(R.string.wishlist_search_hint)) },
        )
        // O botão só existe com termo digitado; limpar não fecha nem tira o foco.
        if (query.isNotEmpty()) {
            IconButton(onClick = onClearSearch, modifier = Modifier.size(48.dp)) {
                Icon(
                    Icons.Filled.Close,
                    contentDescription = stringResource(R.string.catalog_search_clear),
                )
            }
        }
    }
}

/** Nenhum desejo para o termo: mesma mensagem e ação de limpar do Catálogo. */
@Composable
private fun WishlistNoResults(onClearSearch: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(
            text = stringResource(R.string.wishlist_search_empty_title),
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
private fun WishlistCard(
    entry: WishlistEntry,
    working: Boolean,
    onEdit: () -> Unit,
    onBuy: () -> Unit,
    onDismiss: () -> Unit,
) {
    val item = entry.item
    val open = item.status == WishlistStatus.WANTED
    val context = LocalContext.current

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onEdit),
        colors = CardDefaults.cardColors(
            containerColor = if (open) {
                MaterialTheme.colorScheme.surface
            } else {
                MaterialTheme.colorScheme.surfaceVariant
            },
        ),
    ) {
        // A linha de ações ocupa a largura do cartão: dentro da coluna de texto, os três
        // rótulos inteiros não cabiam e caíam no menu de três pontos (FR-309).
        Column {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                // A miniatura é menor que o bloco de texto; centralizada, ela ficava abaixo
                // do título. Alinhada ao topo, acompanha a primeira linha do conteúdo.
                verticalAlignment = Alignment.Top,
            ) {
                val title = entry.title.ifBlank { stringResource(R.string.wishlist_untitled) }
                ItemThumbnail(
                    photoPath = entry.photoPath,
                    contentDescription = stringResource(R.string.catalog_thumbnail_photo, title),
                )
                Spacer(Modifier.width(12.dp))
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        // Prioridade é informação, não ação: vermelho no app é ação
                        // principal ou destrutiva. O neutro mantém o sentido de «Baixa».
                        Text(
                            text = priorityLabel(item.priority),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }

                    Text(
                        text = statusLabel(item.status),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )

                    PriceLine(item = item)

                    item.store?.let { store ->
                        Text(
                            text = stringResource(R.string.wishlist_store_value, store),
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }
            }
            if (open) {
                // Ações com rótulo inteiro ou em menu quando não couberem (T342, FR-309).
                // As de uso frequente ficam como cápsulas à esquerda; «Desistir», que é
                // destrutiva e menos frequente, vai para o menu de três pontos.
                // Durante o salvamento o toque é ignorado, o que preserva o
                // `enabled = false` dos botões anteriores.
                val acoes = wishlistCardActions(
                    referenceUrl = item.referenceUrl,
                    working = working,
                    onBuy = onBuy,
                    onDismiss = onDismiss,
                    onOpenLink = { url -> openReferenceLink(context, url) },
                )
                AdaptableCardActions(
                    actions = acoes.filter { it.emphasis != ActionEmphasis.DESTRUCTIVE },
                    overflowActions = acoes.filter {
                        it.emphasis == ActionEmphasis.DESTRUCTIVE
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 12.dp, end = 12.dp, bottom = 12.dp),
                )
            }
        }
    }
}

@Composable
private fun PriceLine(item: WishlistItem) {
    val max = item.maxPrice?.let { formatMoneyPtBr(it.cents) }
    val found = item.foundPrice?.let { formatMoneyPtBr(it.cents) }
    val text = when {
        max != null && found != null ->
            stringResource(R.string.wishlist_prices_both, max, found)
        max != null -> stringResource(R.string.wishlist_price_max, max)
        found != null -> stringResource(R.string.wishlist_price_found, found)
        else -> null
    }
    text?.let {
        Text(text = it, style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
private fun priorityLabel(priority: Int): String = when (priority) {
    1 -> stringResource(R.string.wishlist_priority_high)
    3 -> stringResource(R.string.wishlist_priority_low)
    else -> stringResource(R.string.wishlist_priority_medium)
}

@Composable
private fun statusLabel(status: WishlistStatus): String = when (status) {
    WishlistStatus.WANTED -> stringResource(R.string.wishlist_status_wanted)
    WishlistStatus.ACQUIRED -> stringResource(R.string.wishlist_status_acquired)
    WishlistStatus.DISMISSED -> stringResource(R.string.wishlist_status_dismissed)
}

/**
 * Ações do cartão de Desejos com a categoria de cada uma (SPEC 022).
 *
 * «Comprei» é a ação principal do cartão (tonal), «Abrir link» é alternativa com corpo de
 * botão e «Desistir» é destrutiva. Durante o salvamento o toque continua ignorado.
 */
@Composable
internal fun wishlistCardActions(
    referenceUrl: String?,
    working: Boolean,
    onBuy: () -> Unit,
    onDismiss: () -> Unit,
    onOpenLink: (String) -> Unit,
): List<CardAction> = buildList {
    add(
        CardAction(
            label = stringResource(R.string.wishlist_buy),
            onClick = { if (!working) onBuy() },
            emphasis = ActionEmphasis.CONTEXTUAL,
        ),
    )
    referenceUrl?.let { url ->
        add(
            CardAction(
                label = stringResource(R.string.wishlist_open_link),
                onClick = { onOpenLink(url) },
                emphasis = ActionEmphasis.SECONDARY,
            ),
        )
    }
    add(
        CardAction(
            label = stringResource(R.string.wishlist_dismiss),
            onClick = { if (!working) onDismiss() },
            emphasis = ActionEmphasis.DESTRUCTIVE,
        ),
    )
}
