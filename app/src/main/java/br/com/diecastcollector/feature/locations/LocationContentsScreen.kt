package br.com.diecastcollector.feature.locations

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import br.com.diecastcollector.R
import br.com.diecastcollector.ui.components.BackTopBarAction
import br.com.diecastcollector.ui.components.HelpTopBarAction
import br.com.diecastcollector.domain.model.InventoryItem
import br.com.diecastcollector.feature.catalog.labelRes
import br.com.diecastcollector.ui.components.AdaptiveGrid

/** Inventário da localização e das sublocalizações (T105/T106). */
@Composable
public fun LocationContentsScreen(
    onBack: () -> Unit,
    onOpenExemplar: (exemplarId: String) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: LocationContentsViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsState()
    LocationContentsContent(
        state = state,
        onBack = onBack,
        onOpenExemplar = onOpenExemplar,
        modifier = modifier,
    )
}

@Composable
internal fun LocationContentsContent(
    state: LocationContentsUiState,
    onBack: () -> Unit,
    onOpenExemplar: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(modifier = modifier.fillMaxSize()) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp),
        ) {
            // T1059: recuo de 12 dp na `Row`, como em Localizações e nas telas de formulário.
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                BackTopBarAction(
                    onClick = onBack,
                    contentDescription = stringResource(R.string.locations_back),
                )
                Text(
                    text = state.name.ifBlank { stringResource(R.string.inventory_title) },
                    style = MaterialTheme.typography.headlineSmall,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                HelpTopBarAction()
            }

            when {
                state.loading -> Text(
                    text = stringResource(R.string.inventory_loading),
                    style = MaterialTheme.typography.bodyMedium,
                )
                state.items.isEmpty() -> Text(
                    text = stringResource(R.string.inventory_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                else -> {
                    Text(
                        text = pluralStringResource(
                            R.plurals.locations_exemplar_count,
                            state.items.size,
                            state.items.size,
                        ) + " · " + stringResource(R.string.inventory_includes_children),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    AdaptiveGrid(
                        // Inventário cresce por localização: largura mínima de 300 dp
                        // dá colunas a partir da janela média (T320).
                        modifier = Modifier.padding(top = 8.dp),
                        minItemSize = 300.dp,
                        contentPadding = PaddingValues(bottom = 24.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        items(state.items, key = { it.exemplarId }) { item ->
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
