package br.com.diecastcollector.feature.organization

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExtendedFloatingActionButton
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import br.com.diecastcollector.R
import br.com.diecastcollector.ui.components.BackTopBarAction
import br.com.diecastcollector.ui.components.HelpTopBarAction
import br.com.diecastcollector.domain.model.Series
import br.com.diecastcollector.ui.components.AdaptiveGrid
import br.com.diecastcollector.ui.components.DialogList
import br.com.diecastcollector.ui.components.MenuMaxHeight

/**
 * Correspondência do nome de série com o mesmo critério da Busca do acervo (spec 019):
 * o termo é quebrado em sequências alfanuméricas e cada uma precisa ser prefixo de uma
 * palavra do nome — sem exigir ordem, caixa ou acento.
 */
internal fun seriesNameMatches(name: String, query: String): Boolean {
    val terms = query.split(NON_ALPHANUMERIC).filter { it.isNotEmpty() }
    if (terms.isEmpty()) return true
    val words = name.split(NON_ALPHANUMERIC)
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

/** Marcas de teste das linhas e dos menus de série (T323, T366). */
public object SeriesTags {
    public const val ROW: String = "series-row"

    /** Menu de fabricante, no cabeçalho da tela. */
    public const val MANUFACTURER_MENU: String = "series-manufacturer-menu"

    /** Menu de série superior, dentro do formulário de série. */
    public const val PARENT_MENU: String = "series-parent-menu"
}

/**
 * Séries do fabricante (T070).
 *
 * Criar, renomear e arquivar. Arquivar não apaga a série nem mexe nas variantes: elas
 * continuam existindo, só perdem o agrupamento.
 */
@Composable
public fun SeriesScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SeriesViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsState()

    SeriesContent(
        state = state,
        onBack = onBack,
        onSelectManufacturer = viewModel::onSelectManufacturer,
        onClearManufacturer = viewModel::onClearManufacturer,
        onAdd = viewModel::onAdd,
        onRename = viewModel::onRename,
        onArchive = viewModel::onArchive,
        onMessageShown = viewModel::onMessageShown,
        modifier = modifier,
    )
}

@Composable
internal fun SeriesContent(
    state: SeriesUiState,
    onBack: () -> Unit,
    onSelectManufacturer: (String) -> Unit,
    onClearManufacturer: () -> Unit = {},
    onAdd: (name: String, parentId: String?) -> Unit,
    onRename: (id: String, name: String) -> Unit,
    onArchive: (id: String) -> Unit,
    onMessageShown: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val snackbarHostState = remember { SnackbarHostState() }
    var showAdd by remember { mutableStateOf(false) }
    var renameTarget by remember { mutableStateOf<Series?>(null) }
    var archiveTarget by remember { mutableStateOf<Series?>(null) }
    // O termo mora no campo, não no fluxo do ViewModel: o eco assíncrono do estado
    // reposicionava o cursor no início a cada letra ("|d").
    var query by rememberSaveable { mutableStateOf("") }
    val visibleItems = remember(state.items, query) {
        if (query.isBlank()) state.items else state.items.filter { seriesNameMatches(it.name, query) }
    }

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
            if (state.selectedManufacturerId != null) {
                ExtendedFloatingActionButton(onClick = { showAdd = true }) {
                    Text(stringResource(R.string.series_add))
                }
            } else {
                // Sem fabricante escolhido a série não tem onde encaixar: o botão fica
                // apagado, fora do toque e marcado como desativado no leitor de tela.
                DisabledAddButton()
            }
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            // Recuo da seta igual ao de Ajuda e Manual: 4 dp mais os 12 dp do alvo de
            // 48 dp põem o ícone a 16 dp da borda. O conteúdo abaixo mantém 16 dp.
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 4.dp, end = 16.dp, top = 8.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                BackTopBarAction(
                    onClick = onBack,
                    contentDescription = stringResource(R.string.collections_back),
                )
                Text(
                    text = stringResource(R.string.series_title),
                    style = MaterialTheme.typography.headlineSmall,
                    // 4 dp depois do alvo da seta: mesma folga de Ajuda e Manual.
                    modifier = Modifier
                        .weight(1f)
                        .padding(start = 4.dp),
                )
                HelpTopBarAction()
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                ManufacturerPicker(state, onSelectManufacturer)
                if (!state.loading && state.selectedManufacturerId != null) {
                    Text(
                        text = pluralStringResource(
                            R.plurals.series_count,
                            visibleItems.size,
                            visibleItems.size,
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (state.selectedManufacturerId != null) {
                    Spacer(Modifier.weight(1f))
                    // Limpa o seletor e volta ao estado sem fabricante escolhido.
                    IconButton(onClick = onClearManufacturer) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = stringResource(
                                R.string.series_manufacturer_clear,
                            ),
                        )
                    }
                }
            }
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                singleLine = true,
                placeholder = { Text(stringResource(R.string.series_search_hint)) },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Filled.Search,
                        contentDescription = null,
                    )
                },
                // O botão só existe com termo digitado, como na pesquisa da Coleção.
                trailingIcon = if (query.isEmpty()) {
                    null
                } else {
                    {
                        IconButton(onClick = { query = "" }) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = stringResource(R.string.catalog_search_clear),
                            )
                        }
                    }
                },
            )

            when {
                state.loading -> Text(
                    text = stringResource(R.string.collections_loading),
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
                state.selectedManufacturerId == null -> Unit
                state.items.isEmpty() -> Text(
                    text = stringResource(R.string.series_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
                visibleItems.isEmpty() -> Text(
                    text = stringResource(R.string.series_search_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
                else -> AdaptiveGrid(
                    // Nome da série e o menu de ações: 280 dp mantém o cartão legível em
                    // 1 coluna no celular e 2–3 no tablet (T319).
                    minItemSize = 280.dp,
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        bottom = 96.dp,
                    ),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(visibleItems, key = { it.id }) { series ->
                        SeriesRow(
                            series = series,
                            onRename = { renameTarget = series },
                            onArchive = { archiveTarget = series },
                        )
                    }
                }
            }
        }
    }

    if (showAdd) {
        SeriesFormDialog(
            title = stringResource(R.string.series_form_title),
            initialName = "",
            parents = state.items,
            onConfirm = { name, parentId ->
                onAdd(name, parentId)
                showAdd = false
            },
            onDismiss = { showAdd = false },
        )
    }

    renameTarget?.let { target ->
        SeriesFormDialog(
            title = stringResource(R.string.series_rename_title),
            initialName = target.name,
            parents = state.items.filter { it.id != target.id },
            onConfirm = { name, _ ->
                onRename(target.id, name)
                renameTarget = null
            },
            onDismiss = { renameTarget = null },
        )
    }

    archiveTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { archiveTarget = null },
            title = { Text(stringResource(R.string.series_archive)) },
            text = { Text(stringResource(R.string.series_archive_message)) },
            confirmButton = {
                TextButton(onClick = {
                    archiveTarget = null
                    onArchive(target.id)
                }) {
                    Text(stringResource(R.string.collection_detail_archive))
                }
            },
            dismissButton = {
                TextButton(onClick = { archiveTarget = null }) {
                    Text(stringResource(R.string.common_cancel))
                }
            },
        )
    }
}

/**
 * «+ Série» sem fabricante escolhido: mesma forma e posição do FAB estendido, sem
 * `clickable` e com `disabled()` na semântica — toque nenhum abre o formulário.
 */
@Composable
private fun DisabledAddButton() {
    Surface(
        modifier = Modifier
            .heightIn(min = 56.dp)
            .semantics { disabled() },
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHighest,
        contentColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = stringResource(R.string.series_add),
                style = MaterialTheme.typography.labelLarge,
            )
        }
    }
}

@Composable
private fun ManufacturerPicker(
    state: SeriesUiState,
    onSelectManufacturer: (String) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    // Sem escolha, o chip é só o rótulo "Fabricante" — nunca "Fabricante: Fabricante".
    val selectedName = state.manufacturers
        .firstOrNull { it.id == state.selectedManufacturerId }
        ?.name
    val label = if (selectedName == null) {
        stringResource(R.string.series_manufacturer)
    } else {
        stringResource(R.string.series_manufacturer_value, selectedName)
    }

    Box {
        AssistChip(
            onClick = { expanded = true },
            label = {
                Text(
                    text = label,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            },
            trailingIcon = {
                Icon(
                    imageVector = Icons.Filled.ArrowDropDown,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                )
            },
        )
        // T366/FR-319: com muitos fabricantes o menu rola em vez de crescer sem limite.
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            modifier = Modifier
                .heightIn(max = MenuMaxHeight)
                .testTag(SeriesTags.MANUFACTURER_MENU),
        ) {
            state.manufacturers.forEach { manufacturer ->
                DropdownMenuItem(
                    text = { Text(manufacturer.name) },
                    onClick = {
                        onSelectManufacturer(manufacturer.id)
                        expanded = false
                    },
                )
            }
        }
    }
}

@Composable
private fun SeriesRow(
    series: Series,
    onRename: () -> Unit,
    onArchive: () -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }

    Card(modifier = Modifier.fillMaxWidth().testTag(SeriesTags.ROW)) {
        Row(
            modifier = Modifier.padding(start = 14.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = series.name,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Box {
                IconButton(onClick = { expanded = true }) {
                    Icon(
                        imageVector = Icons.Filled.MoreVert,
                        contentDescription = stringResource(R.string.common_more_actions),
                    )
                }
                DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.collection_detail_edit)) },
                        onClick = {
                            expanded = false
                            onRename()
                        },
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.collection_detail_archive)) },
                        onClick = {
                            expanded = false
                            onArchive()
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun SeriesFormDialog(
    title: String,
    initialName: String,
    parents: List<Series>,
    onConfirm: (name: String, parentId: String?) -> Unit,
    onDismiss: () -> Unit,
) {
    var name by remember { mutableStateOf(initialName) }
    var parentId by remember { mutableStateOf<String?>(null) }
    var expanded by remember { mutableStateOf(false) }
    val parentName = parents.firstOrNull { it.id == parentId }?.name
        ?: stringResource(R.string.series_no_parent)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            // T367: formulário rola em paisagem; confirmar/cancelar ficam no rodapé.
            DialogList(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(stringResource(R.string.series_name)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Box {
                    TextButton(onClick = { expanded = true }) {
                        Text(stringResource(R.string.series_parent) + ": " + parentName)
                    }
                    DropdownMenu(
                        expanded = expanded,
                        onDismissRequest = { expanded = false },
                        modifier = Modifier
                            .heightIn(max = MenuMaxHeight)
                            .testTag(SeriesTags.PARENT_MENU),
                    ) {
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.series_no_parent)) },
                            onClick = {
                                parentId = null
                                expanded = false
                            },
                        )
                        parents.forEach { option ->
                            DropdownMenuItem(
                                text = { Text(option.name) },
                                onClick = {
                                    parentId = option.id
                                    expanded = false
                                },
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onConfirm(name, parentId) },
                enabled = name.isNotBlank(),
            ) {
                Text(stringResource(R.string.series_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.common_cancel))
            }
        },
    )
}
