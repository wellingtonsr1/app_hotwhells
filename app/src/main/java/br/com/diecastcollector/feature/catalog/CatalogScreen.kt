package br.com.diecastcollector.feature.catalog

import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ViewList
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Card
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import br.com.diecastcollector.R
import br.com.diecastcollector.ui.components.HelpTopBarAction
import br.com.diecastcollector.domain.model.RarityFilter
import br.com.diecastcollector.domain.model.RaritySummary
import br.com.diecastcollector.domain.label.LabelPreset
import br.com.diecastcollector.domain.model.VariantSummary
import br.com.diecastcollector.ui.components.ActionEmphasis
import br.com.diecastcollector.ui.components.ActionPresentation
import br.com.diecastcollector.ui.components.AdaptiveGrid
import br.com.diecastcollector.ui.components.AppActionButton
import br.com.diecastcollector.ui.components.FlowChipGroup
import br.com.diecastcollector.ui.components.ItemThumbnail
import br.com.diecastcollector.ui.theme.DiecastTheme

/** Marcas de teste dos cartões do acervo (T323). */
public object CatalogTags {
    public const val CARD: String = "catalog-card"
}

/**
 * Entrada do app: as variantes do acervo.
 *
 * Tocar no cartão abre a tela do modelo (spec 010, D-07): o cartão entrega a variante
 * inteira, porque o destino precisa do modelo e da variante de origem no mesmo toque.
 * Quando existe modelo sem variante, o cabeçalho mostra o atalho para completá-lo
 * (FR-029).
 */
@Composable
public fun CatalogScreen(
    onVariantClick: (VariantSummary) -> Unit,
    onOpenExemplars: (variantId: String) -> Unit,
    onCreateEntry: () -> Unit,
    onOpenIncomplete: () -> Unit,
    onOpenCollections: () -> Unit,
    onOpenDuplicates: () -> Unit,
    onOpenBarcode: () -> Unit,
    modifier: Modifier = Modifier,
    // Ponto de entrada da geração de etiquetas: o que está na tela entra selecionado.
    onLabel: (preset: String) -> Unit = {},
    // Atalho para ler a etiqueta de qualquer registro (FR-4038).
    onOpenLabelScan: () -> Unit = {},
    // Vitrine do acervo inteiro (spec 036, FR-001).
    onOpenShowcase: () -> Unit = {},
    // Meus anúncios (spec 038, R-003).
    onOpenAds: () -> Unit = {},
    viewModel: CatalogViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsState()
    CatalogContent(
        state = state,
        onLabel = {
            onLabel(LabelPreset.encode(state.variants.map { LabelPreset.forVariant(it.variantId) }))
        },
        onVariantClick = onVariantClick,
        onOpenExemplars = onOpenExemplars,
        onCreateEntry = onCreateEntry,
        onOpenIncomplete = onOpenIncomplete,
        onOpenSearch = viewModel::onOpenSearch,
        onOpenCollections = onOpenCollections,
        onOpenDuplicates = onOpenDuplicates,
        onOpenBarcode = onOpenBarcode,
        onOpenLabelScan = onOpenLabelScan,
        onOpenShowcase = onOpenShowcase,
        onOpenAds = onOpenAds,
        onCloseSearch = viewModel::onCloseSearch,
        onClearSearch = viewModel::onClearSearch,
        onQueryChange = viewModel::onQueryChange,
        onApplyRarityFilter = viewModel::onApplyRarityFilter,
        onClearRarityFilter = viewModel::onClearRarityFilter,
        openRarityFilter = state.openRarityFilter,
        onRarityFilterOpened = viewModel::onRarityFilterOpened,
        onLoadMore = viewModel::loadMore,
        modifier = modifier,
    )
}

@Composable
internal fun CatalogContent(
    state: CatalogUiState,
    onVariantClick: (VariantSummary) -> Unit,
    onOpenExemplars: (String) -> Unit,
    onCreateEntry: () -> Unit,
    modifier: Modifier = Modifier,
    onLabel: () -> Unit = {},
    onOpenIncomplete: () -> Unit = {},
    onOpenSearch: () -> Unit = {},
    onOpenCollections: () -> Unit = {},
    onOpenDuplicates: () -> Unit = {},
    onOpenBarcode: () -> Unit = {},
    onOpenLabelScan: () -> Unit = {},
    onOpenShowcase: () -> Unit = {},
    onOpenAds: () -> Unit = {},
    onCloseSearch: () -> Unit = {},
    onClearSearch: () -> Unit = {},
    onQueryChange: (String) -> Unit = {},
    onApplyRarityFilter: (RarityFilter) -> Unit = {},
    onClearRarityFilter: () -> Unit = {},
    openRarityFilter: Boolean = false,
    onRarityFilterOpened: () -> Unit = {},
    onLoadMore: () -> Unit = {},
) {
    Scaffold(
        modifier = modifier.fillMaxSize(),
        floatingActionButton = {
            ExtendedFloatingActionButton(onClick = onCreateEntry) {
                Text(stringResource(R.string.catalog_add))
            }
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp),
        ) {
            // Aberta a pesquisa, o campo toma o lugar da linha do título (D-06): empilhar
            // as duas linhas tiraria altura da lista justamente com o teclado aberto.
            val magnifierFocus = remember { FocusRequester() }
            var searchWasOpen by remember { mutableStateOf(false) }
            var returnFocusToMagnifier by remember { mutableStateOf(false) }
            LaunchedEffect(state.searchOpen) {
                if (state.searchOpen) {
                    searchWasOpen = true
                } else if (searchWasOpen) {
                    searchWasOpen = false
                    returnFocusToMagnifier = true
                }
            }
            if (state.searchOpen) {
                CatalogSearchField(
                    query = state.query,
                    onQueryChange = onQueryChange,
                    onClearSearch = onClearSearch,
                    onCloseSearch = onCloseSearch,
                    modifier = Modifier.padding(top = 12.dp, bottom = 4.dp),
                )
            } else {
                // O pedido de foco mora aqui, e não no efeito do `searchOpen`: só neste ramo
                // a lupa existe na composição, então o alvo já está posicionado (FR-916).
                LaunchedEffect(returnFocusToMagnifier) {
                    if (returnFocusToMagnifier) {
                        magnifierFocus.requestFocus()
                        returnFocusToMagnifier = false
                    }
                }
                // O recuo do topo fica na linha, não em cada filho: aplicado só no botão da
                // busca, ele descia 6 dp em relação ao botão de ajuda (T1055).
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    // Mesmo padrão de título da tela Ajustes: ícone da aba antes do texto.
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ViewList,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(30.dp),
                    )
                    Spacer(Modifier.width(12.dp))
                    Text(
                        text = stringResource(R.string.catalog_title),
                        style = MaterialTheme.typography.headlineSmall,
                        modifier = Modifier
                            .weight(1f)
                            .padding(bottom = 4.dp),
                    )
                    IconButton(
                        onClick = onOpenSearch,
                        // 48 dp explícitos: o IconButton do Material 3 mede 40 dp por padrão,
                        // abaixo do alvo mínimo de toque (FR-916, VII.10).
                        // `focusable()` explícito: em modo toque o `IconButton` do Material não
                        // entra na árvore de foco, e sem isso o foco não volta para a lupa ao
                        // encerrar a pesquisa (FR-916).
                        modifier = Modifier
                            .size(48.dp)
                            .focusRequester(magnifierFocus)
                            .focusable(),
                    ) {
                        Icon(
                            Icons.Filled.Search,
                            contentDescription = stringResource(R.string.search_open),
                        )
                    }
                    // A lupa vem antes da ajuda: busca é a ação principal do cabeçalho.
                    HelpTopBarAction()
                    // Ações de etiqueta no menu de três pontos: na linha de atalhos elas
                    // somavam dois botões e empurravam o grupo para três linhas no telefone.
                    var labelMenuOpen by remember { mutableStateOf(false) }
                    Box {
                        IconButton(
                            onClick = { labelMenuOpen = true },
                            modifier = Modifier.size(48.dp),
                        ) {
                            Icon(
                                Icons.Filled.MoreVert,
                                contentDescription = stringResource(R.string.common_more_actions),
                            )
                        }
                        DropdownMenu(
                            expanded = labelMenuOpen,
                            onDismissRequest = { labelMenuOpen = false },
                        ) {
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.showcase_open)) },
                                onClick = {
                                    labelMenuOpen = false
                                    onOpenShowcase()
                                },
                                modifier = Modifier.testTag("catalog_showcase"),
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.label_scan_title)) },
                                onClick = {
                                    labelMenuOpen = false
                                    onOpenLabelScan()
                                },
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.labels_action_results)) },
                                onClick = {
                                    labelMenuOpen = false
                                    onLabel()
                                },
                                modifier = Modifier.testTag("catalog_label"),
                            )
                            // «Código de barras» saiu da linha de atalhos: na linha ele
                            // empurrava o grupo para duas linhas no telefone. Continua aqui,
                            // a um toque, sem gastar altura da lista.
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.recognition_barcode_title)) },
                                onClick = {
                                    labelMenuOpen = false
                                    onOpenBarcode()
                                },
                                modifier = Modifier.testTag("catalog_barcode"),
                            )
                        }
                    }
                }
            }
            // Atalhos numa linha própria: no cabeçalho eles não cabiam e «Duplicados»
            // quebrava uma letra por linha em telas estreitas. O grupo quebra em linhas
            // em todas as larguras (FR-4033, FR-4048): a rolagem horizontal escondia
            // botões sem nenhum aviso.
            FlowChipGroup(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalArrangement = Arrangement.spacedBy(0.dp),
            ) {
                CatalogShortcuts(
                    hasIncomplete = state.hasIncomplete,
                    incompleteCount = state.incompleteCount,
                    onOpenIncomplete = onOpenIncomplete,
                    onOpenCollections = onOpenCollections,
                    onOpenDuplicates = onOpenDuplicates,
                    onOpenAds = onOpenAds,
                )
            }

            var rarityFilterOpen by remember { mutableStateOf(false) }
            // T053: pedido vindo da ficha do modelo; consumido uma única vez.
            LaunchedEffect(openRarityFilter) {
                if (openRarityFilter) {
                    rarityFilterOpen = true
                    onRarityFilterOpened()
                }
            }
            // Barra de ações abaixo dos atalhos, como na imagem de referência: a contagem
            // à esquerda e o filtro como ícone à direita. O filtro deixa de gastar uma
            // linha só para ele (FR-4033: nada de altura desperdiçada).
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CatalogSummaryText(
                    count = state.variants.size,
                    hasMore = state.hasMore,
                    modifier = Modifier.weight(1f),
                )
                if (!state.rarityFilter.isEmpty) {
                    TextButton(onClick = onClearRarityFilter) {
                        Text(stringResource(R.string.rarity_filter_clear))
                    }
                }
                val filterActive = state.rarityFilterCount > 0
                val filterDescription = if (filterActive) {
                    stringResource(R.string.rarity_filter_active_count, state.rarityFilterCount)
                } else {
                    stringResource(R.string.rarity_filter)
                }
                IconButton(
                    onClick = { rarityFilterOpen = true },
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("catalog_filter"),
                ) {
                    BadgedBox(
                        badge = {
                            if (filterActive) {
                                Badge { Text(state.rarityFilterCount.toString()) }
                            }
                        },
                    ) {
                        Icon(
                            imageVector = Icons.Default.FilterList,
                            contentDescription = filterDescription,
                            tint = if (filterActive) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                        )
                    }
                }
            }
            if (rarityFilterOpen) {
                RarityFilterSheet(
                    types = state.rarityTypes,
                    initial = state.rarityFilter,
                    onDismiss = { rarityFilterOpen = false },
                    onApply = { filter ->
                        rarityFilterOpen = false
                        onApplyRarityFilter(filter)
                    },
                )
            }

            when {
                // Nenhum resultado é estado próprio (D-07): o campo e o termo continuam
                // acima, e a mensagem ocupa o lugar da grade, não o do acervo vazio.
                state.rarityEmpty -> RarityEmpty(onClearFilters = onClearRarityFilter)
                state.noResults -> NoResults(onClearSearch = onClearSearch)
                state.isEmpty -> EmptyCatalog()
                else -> AdaptiveGrid(
                    // Cartão do acervo tem miniatura e três linhas de texto: 280 dp de
                    // mínimo dá 1 coluna em 360, 2 em 700 e 3 em 1.000 dp (T315).
                    minItemSize = 280.dp,
                    contentPadding = PaddingValues(top = 8.dp, bottom = 96.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(state.variants, key = { it.variantId }) { variant ->
                        VariantCard(
                            variant = variant,
                            badge = state.badges[variant.variantId],
                            onClick = { onVariantClick(variant) },
                            onOpenExemplars = { onOpenExemplars(variant.variantId) },
                        )
                    }
                    if (state.hasMore) {
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                AppActionButton(
                                    label = stringResource(R.string.catalog_load_more),
                                    emphasis = ActionEmphasis.SECONDARY,
                                    onClick = onLoadMore,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Campo de pesquisa inline (spec 011, FR-901–FR-905, D-06).
 *
 * Só existe enquanto `searchOpen`: encerrar devolve o cabeçalho normal, limpar esvazia o
 * termo e mantém o campo aberto. A linha não passa de 720 dp para a leitura não se espalhar
 * em média/expandida (FR-919).
 */
@Composable
private fun CatalogSearchField(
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
        // `widthIn` antes de `fillMaxWidth`: na ordem inversa o `fillMaxWidth` fixa a largura
        // do pai e o limite de 720 dp é ignorado (FR-919).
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
            placeholder = { Text(stringResource(R.string.search_hint)) },
            // O botão só existe com termo digitado; limpar não fecha nem tira o foco do campo.
            // Fica dentro do campo: o X limpa o texto, não fecha a pesquisa (a seta faz isso).
            // 48 dp explícitos: abaixo do alvo mínimo de toque (FR-916, VII.10).
            trailingIcon = if (query.isEmpty()) {
                null
            } else {
                {
                    IconButton(onClick = onClearSearch, modifier = Modifier.size(48.dp)) {
                        Icon(
                            Icons.Filled.Close,
                            contentDescription = stringResource(R.string.catalog_search_clear),
                        )
                    }
                }
            },
        )
    }
}

/**
 * Os quatro atalhos do acervo, compartilhados pelas duas formas de linha (T316).
 *
 * Ficam num composable só para que a versão com rolagem (compacta) e a versão que quebra
 * linha (média/expandida) mostrem exatamente as mesmas ações, na mesma ordem.
 */
@Composable
private fun CatalogShortcuts(
    hasIncomplete: Boolean,
    incompleteCount: Int,
    onOpenIncomplete: () -> Unit,
    onOpenCollections: () -> Unit,
    onOpenDuplicates: () -> Unit,
    onOpenAds: () -> Unit,
) {
    if (hasIncomplete) {
        ShortcutButton(
            text = stringResource(R.string.catalog_incomplete_action, incompleteCount),
            onClick = onOpenIncomplete,
        )
    }
    ShortcutButton(
        text = stringResource(R.string.collections_open),
        onClick = onOpenCollections,
    )
    ShortcutButton(
        text = stringResource(R.string.duplicates_open),
        onClick = onOpenDuplicates,
    )
    ShortcutButton(
        text = stringResource(R.string.ads_open),
        onClick = onOpenAds,
        modifier = Modifier.testTag("catalog_ads"),
    )
}

/** Contagem do acervo na barra de ações: «N miniaturas»; com mais páginas, «N+ miniaturas». */
@Composable
private fun CatalogSummaryText(
    count: Int,
    hasMore: Boolean,
    modifier: Modifier = Modifier,
) {
    val text = if (hasMore) {
        stringResource(R.string.catalog_summary_count_more, count)
    } else {
        pluralStringResource(R.plurals.catalog_summary_count, count, count)
    }
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier,
    )
}

/**
 * Atalho em cápsula tonal compacta, como na imagem de referência: fundo do tema, rótulo
 * curto e uma linha só. Sem ícone: em telas estreitas (e com fonte ampliada no aparelho) o
 * ícone empurrava «Anúncios» para uma segunda linha. A área de toque de 48 dp fica no
 * componente compacto.
 */
@Composable
private fun ShortcutButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    AppActionButton(
        label = text,
        emphasis = ActionEmphasis.CONTEXTUAL,
        presentation = ActionPresentation.COMPACT,
        onClick = onClick,
        modifier = modifier,
    )
}

@Composable
private fun VariantCard(
    variant: VariantSummary,
    badge: RaritySummary? = null,
    onClick: () -> Unit,
    onOpenExemplars: () -> Unit,
) {
    // `Card(onClick = …)` em vez de `clickable`: o cartão ganha ondulação e papel de
    // botão na árvore semântica, então se mostra tocável sem mudar o layout (FR-4010).
    Card(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .testTag(CatalogTags.CARD),
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                ItemThumbnail(
                    photoPath = variant.primaryPhotoPath,
                    contentDescription = variantPhotoDescription(variant),
                )
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = variant.modelName,
                        style = MaterialTheme.typography.titleMedium,
                        // Duas linhas bastam para identificar o carrinho; sem o limite, o
                        // nome longo esticava o cartão e quebrava o ritmo da lista.
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = variantSubtitle(variant),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    badge?.let { RarityBadgeMark(it, Modifier.padding(top = 4.dp)) }
                }
            }
            // O atalho fica abaixo do texto: com a miniatura ao lado, na mesma linha ele
            // espremia o nome em telas estreitas e em fonte ampliada.
            // O cartão continua abrindo o cadastro rápido; este atalho leva às unidades
            // já existentes, onde ficam edição, movimentação e arquivamento (FR-028).
            // Cápsula compacta, como as demais ações de cartão (seção 16, FR-4042).
            AppActionButton(
                label = stringResource(R.string.catalog_open_exemplars),
                emphasis = ActionEmphasis.CONTEXTUAL,
                onClick = onOpenExemplars,
                presentation = ActionPresentation.COMPACT,
                modifier = Modifier.align(Alignment.End),
            )
        }
    }
}

/**
 * Segunda linha do cartão: fabricante · ano · contagem de exemplares.
 *
 * O texto é montado aqui, na apresentação, e não no domínio: `VariantSummary` é projeção
 * de dados e não deve carregar idioma (T131, Art. IV).
 */
@Composable
private fun variantSubtitle(variant: VariantSummary): String {
    val exemplarText = if (variant.exemplarCount == 0) {
        stringResource(R.string.catalog_exemplar_none)
    } else {
        pluralStringResource(
            R.plurals.catalog_exemplar_count,
            variant.exemplarCount,
            variant.exemplarCount,
        )
    }
    return listOfNotNull(
        variant.manufacturerName,
        variant.releaseYear?.toString(),
        exemplarText,
    ).joinToString(" · ")
}

/**
 * Descrição da miniatura para o leitor de tela: nome do modelo e, quando houver, cor e
 * ano. Só o nome deixaria duas variantes do mesmo modelo com a mesma descrição.
 */
@Composable
private fun variantPhotoDescription(variant: VariantSummary): String =
    stringResource(
        R.string.catalog_thumbnail_photo,
        listOfNotNull(
            variant.modelName,
            variant.colorName,
            variant.releaseYear?.toString(),
        ).joinToString(" · "),
    )

/**
 * Nenhum resultado para o termo (spec 011, FR-917, D-07).
 *
 * Rola dentro de si para continuar alcançável com o teclado aberto e em altura reduzida.
 * Título e dica ficam num nó só para o leitor de tela; a ação de limpar tem rótulo próprio.
 */
@Composable
private fun NoResults(onClearSearch: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(24.dp),
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.semantics(mergeDescendants = true) {},
            ) {
                Text(
                    text = stringResource(R.string.catalog_search_empty_title),
                    style = MaterialTheme.typography.titleMedium,
                    textAlign = TextAlign.Center,
                )
                Text(
                    text = stringResource(R.string.catalog_search_empty_hint),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 8.dp),
                )
            }
            TextButton(
                onClick = onClearSearch,
                modifier = Modifier.padding(top = 8.dp),
            ) {
                Text(stringResource(R.string.catalog_search_clear))
            }
        }
    }
}

/** Nenhuma variante atende ao filtro de raridade (FR-3082, estado vazio). */
@Composable
private fun RarityEmpty(onClearFilters: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(24.dp),
        ) {
            Text(
                text = stringResource(R.string.rarity_empty_filtered),
                style = MaterialTheme.typography.titleMedium,
                textAlign = TextAlign.Center,
            )
            TextButton(
                onClick = onClearFilters,
                modifier = Modifier.padding(top = 8.dp),
            ) {
                Text(stringResource(R.string.rarity_filter_clear))
            }
        }
    }
}

@Composable
private fun EmptyCatalog() {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(24.dp),
        ) {
            Text(
                text = stringResource(R.string.catalog_empty_title),
                style = MaterialTheme.typography.titleMedium,
                textAlign = TextAlign.Center,
            )
            Text(
                text = stringResource(R.string.catalog_empty_hint),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 8.dp),
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun CatalogPreview() {
    DiecastTheme {
        CatalogContent(
            state = CatalogUiState(
                variants = listOf(
                    VariantSummary("v1", "Twin Mill", "Hot Wheels", "Vermelho", 2024, 2),
                    VariantSummary("v2", "Bone Shaker", "Hot Wheels", null, null, 0),
                ),
                loading = false,
            ),
            onVariantClick = {},
            onOpenExemplars = {},
            onCreateEntry = {},
            onOpenIncomplete = {},
            onOpenSearch = {},
        )
    }
}
