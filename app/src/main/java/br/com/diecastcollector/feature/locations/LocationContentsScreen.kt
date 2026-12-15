package br.com.diecastcollector.feature.locations

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import br.com.diecastcollector.R
import br.com.diecastcollector.ui.components.SubscreenTopBar
import br.com.diecastcollector.ui.components.HelpTopBarAction
import br.com.diecastcollector.domain.model.InventoryItem
import br.com.diecastcollector.domain.label.LabelPreset
import br.com.diecastcollector.feature.catalog.labelRes
import br.com.diecastcollector.ui.components.AdaptiveGrid

/** Inventário da localização e das sublocalizações (T105/T106). */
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
    LocationContentsContent(
        state = state,
        onBack = onBack,
        onOpenExemplar = onOpenExemplar,
        onLabel = { onLabel(LabelPreset.forLocation(state.locationId)) },
        onLabelItems = { onLabel(LabelPreset.forLocationItems(state.locationId)) },
        modifier = modifier,
    )
}

@Composable
internal fun LocationContentsContent(
    state: LocationContentsUiState,
    onBack: () -> Unit,
    onOpenExemplar: (String) -> Unit,
    modifier: Modifier = Modifier,
    onLabel: () -> Unit = {},
    onLabelItems: () -> Unit = {},
) {
    // A lupa mora no detalhe da localização, no mesmo formato do Catálogo: ela troca o
    // cabeçalho pelo campo inline e filtra os exemplares exibidos, sem sair da tela.
    var searchOpen by rememberSaveable { mutableStateOf(false) }
    var query by rememberSaveable { mutableStateOf("") }
    val visibleItems = remember(state.items, query) {
        if (query.isBlank()) {
            state.items
        } else {
            state.items.filter { locationSearchMatches(it.title, query) }
        }
    }

    Scaffold(modifier = modifier.fillMaxSize()) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            if (searchOpen) {
                LocationSearchField(
                    query = query,
                    hint = stringResource(R.string.inventory_search_hint),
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
                    title = state.name.ifBlank { stringResource(R.string.inventory_title) },
                    onBack = onBack,
                    backContentDescription = stringResource(R.string.locations_back),
                    titleMaxLines = 2,
                ) {
                    IconButton(
                        onClick = { searchOpen = true },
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

            Row(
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
                visibleItems.isEmpty() && query.isNotBlank() -> LocationNoResults(
                    title = stringResource(R.string.inventory_search_empty),
                    onClearSearch = { query = "" },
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
                            visibleItems.size,
                            visibleItems.size,
                        ) + " · " + stringResource(R.string.inventory_includes_children),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 16.dp),
                    )
                    AdaptiveGrid(
                        // Inventário cresce por localização: largura mínima de 300 dp
                        // dá colunas a partir da janela média (T320).
                        modifier = Modifier.padding(top = 8.dp),
                        minItemSize = 300.dp,
                        contentPadding = PaddingValues(
                            start = 16.dp,
                            end = 16.dp,
                            bottom = 24.dp,
                        ),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        items(visibleItems, key = { it.exemplarId }) { item ->
                            InventoryRow(item = item, onClick = { onOpenExemplar(item.exemplarId) })
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun InventoryRow(item: InventoryItem, onClick: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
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
