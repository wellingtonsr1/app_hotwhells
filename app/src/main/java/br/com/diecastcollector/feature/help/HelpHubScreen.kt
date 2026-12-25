package br.com.diecastcollector.feature.help

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import br.com.diecastcollector.R
import br.com.diecastcollector.ui.components.FormColumn

/**
 * Central de ajuda (T1021/T1027): campo de pesquisa sempre visível, índice por grupos,
 * leitura sequencial e identificação do manual.
 *
 * O índice vem inteiro do manifest — grupos vazios não aparecem e o capítulo histórico não
 * está no pacote (FR-1005, FR-1013, SC-1003). Todo texto de conteúdo vem do pacote; aqui só
 * há rótulos de interface (FR-1011).
 */
@Composable
public fun HelpHubScreen(
    onBack: () -> Unit,
    onOpenTopic: (HelpDestination) -> Unit,
    modifier: Modifier = Modifier,
    searchFocus: Boolean = false,
    viewModel: HelpViewModel = hiltViewModel(),
    historyViewModel: HelpHistoryViewModel = hiltViewModel(),
    faqViewModel: HelpFaqViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsState()
    val search by viewModel.search.collectAsState()
    val history by historyViewModel.history.collectAsState()
    val lastPosition by historyViewModel.lastPosition.collectAsState()
    val faq by faqViewModel.state.collectAsState()
    // KIND_PROBLEM/KIND_MESSAGE ou nulo para o índice; sobrevive à rotação (Art. IV.7).
    var faqKind by rememberSaveable { mutableStateOf<String?>(null) }

    // Voltar de um capítulo recompõe a central: relê o histórico para «Continuar de
    // onde parei» refletir a leitura feita no capítulo (FR-1008).
    LaunchedEffect(Unit) { historyViewModel.refresh() }
    // O termo sobrevive a sair do capítulo e voltar, e também a rotação/redesenho
    // (Art. IV.7): só a busca do manual é estado de tela, sem tocar no acervo.
    var query by rememberSaveable { mutableStateOf("") }

    HelpHubContent(
        state = state,
        search = search,
        query = query,
        searchFocus = searchFocus,
        onQueryChange = { text ->
            query = text
            viewModel.onQueryChange(text)
        },
        onClearSearch = {
            query = ""
            viewModel.clearSearch()
        },
        onOpenTopic = onOpenTopic,
        onBack = onBack,
        onRetry = viewModel::load,
        history = history,
        lastPosition = lastPosition,
        faq = faq,
        faqKind = faqKind,
        onFaqKindChange = { faqKind = it },
        onClearHistory = historyViewModel::clear,
        onRetryFaq = faqViewModel::load,
        modifier = modifier,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun HelpHubContent(
    state: HelpHubUiState,
    search: HelpSearchUiState,
    query: String,
    onQueryChange: (String) -> Unit,
    onClearSearch: () -> Unit,
    onOpenTopic: (HelpDestination) -> Unit,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
    searchFocus: Boolean = false,
    history: List<HistoryEntry> = emptyList(),
    lastPosition: StoredReadingPosition? = null,
    faq: HelpFaqViewModel.State = HelpFaqViewModel.State.Loading,
    faqKind: String? = null,
    onFaqKindChange: (String?) -> Unit = {},
    onClearHistory: () -> Unit = {},
    onRetryFaq: () -> Unit = {},
) {
    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.help_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.help_back),
                        )
                    }
                },
            )
        },
    ) { padding ->
        when (state) {
            HelpHubUiState.Loading -> Box(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator()
            }

            is HelpHubUiState.Error -> HelpError(
                correlationId = state.correlationId,
                onRetry = onRetry,
                modifier = Modifier.fillMaxSize().padding(padding),
            )

            is HelpHubUiState.Ready -> Column(
                modifier = Modifier.fillMaxSize().padding(padding),
            ) {
                if (faqKind != null) {
                    HelpFaqContent(
                        manifest = state.manifest,
                        state = faq,
                        kind = faqKind,
                        onOpenTopic = onOpenTopic,
                        onBackToIndex = { onFaqKindChange(null) },
                        onRetry = onRetryFaq,
                        modifier = Modifier.fillMaxSize(),
                    )
                    return@Column
                }
                HelpSearchField(
                    query = query,
                    onQueryChange = onQueryChange,
                    onClearSearch = onClearSearch,
                    searchFocus = searchFocus,
                )
                when (val current = search) {
                    HelpSearchUiState.Idle -> HelpIndex(
                        manifest = state.manifest,
                        onOpenTopic = onOpenTopic,
                        history = history,
                        lastPosition = lastPosition,
                        onClearHistory = onClearHistory,
                        onFaqKindChange = onFaqKindChange,
                        modifier = Modifier.fillMaxSize(),
                    )

                    is HelpSearchUiState.Results -> if (current.results.isEmpty()) {
                        HelpNoResults(
                            onClear = onClearSearch,
                            modifier = Modifier.fillMaxSize(),
                        )
                                } else {
                HelpResults(
                    state = current,
                    onOpenTopic = onOpenTopic,
                    modifier = Modifier.fillMaxSize(),
                )
                    }
                }
            }
        }
    }
}

@Composable
private fun HelpSearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    onClearSearch: () -> Unit,
    searchFocus: Boolean,
) {
    val focusRequester = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current

    // FR-1006: a ação de pesquisa do capítulo abre a central com o campo focado. O foco é
    // pedido uma vez, na chegada; rolar ou digitar não o rouba de volta.
    LaunchedEffect(searchFocus) {
        if (searchFocus) {
            focusRequester.requestFocus()
            keyboard?.show()
        }
    }

    OutlinedTextField(
        value = query,
        onValueChange = onQueryChange,
        singleLine = true,
        label = { Text(stringResource(R.string.help_search_hint)) },
        // Lupa e X ficam dentro do campo, como na busca de variante do desejo: o X limpa
        // o termo e devolve o índice, sem fechar a tela.
        leadingIcon = {
            Icon(imageVector = Icons.Filled.Search, contentDescription = null)
        },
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
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(onSearch = { keyboard?.hide() }),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .focusRequester(focusRequester),
    )
}

@Composable
private fun HelpIndex(
    manifest: ManualManifest,
    onOpenTopic: (HelpDestination) -> Unit,
    modifier: Modifier = Modifier,
    history: List<HistoryEntry> = emptyList(),
    lastPosition: StoredReadingPosition? = null,
    onClearHistory: () -> Unit = {},
    onFaqKindChange: (String?) -> Unit = {},
) {
    val firstTopic = manifest.topics.minByOrNull { it.order }
    val validPosition = lastPosition?.let { validateReadingPosition(it, manifest) }
    var expandedGroups by rememberSaveable {
        mutableStateOf(manifest.groups.map { it.id })
    }
    var expandedTopics by rememberSaveable { mutableStateOf(emptyList<String>()) }
    var confirmClear by remember { mutableStateOf(false) }

    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            title = { Text(stringResource(R.string.help_history_clear)) },
            text = { Text(stringResource(R.string.help_history_clear_confirm)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmClear = false
                        onClearHistory()
                    },
                ) {
                    Text(
                        text = stringResource(R.string.help_history_clear),
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmClear = false }) {
                    Text(stringResource(R.string.help_field_close))
                }
            },
        )
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item(key = "faq-links") {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(onClick = { onFaqKindChange(HelpFaqViewModel.KIND_PROBLEM) }) {
                    Text(stringResource(R.string.help_faq_title))
                }
                TextButton(onClick = { onFaqKindChange(HelpFaqViewModel.KIND_MESSAGE) }) {
                    Text(stringResource(R.string.help_troubleshooting_title))
                }
            }
        }
        if (firstTopic != null) {
            item(key = "read-all") {
                TextButton(
                    onClick = { onOpenTopic(HelpDestination(topicId = firstTopic.id)) },
                ) {
                    Text(stringResource(R.string.help_full_manual))
                }
            }
        }
        val recentHistory = if (validPosition != null) {
            history.filterNot { it.topicId == validPosition.topicId }
        } else {
            history
        }
        if (validPosition != null || recentHistory.isNotEmpty()) {
            item(key = "history-title") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(R.string.help_history_title),
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.weight(1f),
                    )
                    TextButton(onClick = { confirmClear = true }) {
                        Text(stringResource(R.string.help_history_clear))
                    }
                }
            }
        }
        if (validPosition != null) {
            item(key = "continue-reading") {
                val topic = manifest.topic(validPosition.topicId)
                val section = topic?.sections?.firstOrNull { it.id == validPosition.sectionId }
                // Ação principal da central: fica num botão tonal, separada das linhas de
                // histórico (que são só títulos em cartão).
                FilledTonalButton(
                    onClick = {
                        onOpenTopic(
                            HelpDestination(
                                topicId = validPosition.topicId,
                                sectionId = validPosition.sectionId,
                            ),
                        )
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag(HelpTestTags.CONTINUE_READING),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.Start,
                    ) {
                        Text(
                            text = stringResource(R.string.help_continue_reading),
                            style = MaterialTheme.typography.titleSmall,
                        )
                        if (topic != null) {
                            Text(
                                text = "${topic.number}. ${topic.title}" +
                                    (section?.let { " · ${it.title}" } ?: ""),
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }
                    }
                }
            }
        }
        if (recentHistory.isNotEmpty()) {
            item(key = "history-recent-title") {
                Text(
                    text = stringResource(R.string.help_history_recent),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 4.dp, top = 8.dp),
                )
            }
        }
        items(recentHistory, key = { "history-${it.topicId}" }) { entry ->
            HistoryRow(
                title = entry.title,
                onOpen = { onOpenTopic(HelpDestination(topicId = entry.topicId)) },
            )
        }
        helpTocItems(
            manifest = manifest,
            expandedGroups = expandedGroups.toSet(),
            expandedTopics = expandedTopics.toSet(),
            currentTopicId = null,
            currentSectionId = null,
            onToggleGroup = { id ->
                expandedGroups = if (id in expandedGroups) {
                    expandedGroups - id
                } else {
                    expandedGroups + id
                }
            },
            onToggleTopic = { id ->
                expandedTopics = if (id in expandedTopics) {
                    expandedTopics - id
                } else {
                    expandedTopics + id
                }
            },
            onOpenTopic = onOpenTopic,
        )
        item(key = "versions") {
            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
            Text(
                text = stringResource(
                    R.string.help_version_line,
                    manifest.manualVersion,
                    manifest.stampCommit,
                    "${manifest.appVersionName} (${manifest.appVersionCode})",
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun HelpResults(
    state: HelpSearchUiState.Results,
    onOpenTopic: (HelpDestination) -> Unit,
    modifier: Modifier = Modifier,
) {
    // A lista tem no máximo DEFAULT_LIMIT itens: coluna com rolagem basta e mantém todos
    // os resultados no teste/semântica, sem a reciclagem da LazyColumn.
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = pluralStringResource(
                R.plurals.help_result_count,
                state.results.size,
                state.results.size,
            ),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            // TalkBack anuncia a nova contagem quando a lista muda (FR-1040).
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        )
        state.results.forEach { result ->
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clickable {
                        onOpenTopic(
                            HelpDestination(
                                topicId = result.topicId,
                                blockId = result.blockId,
                            ),
                        )
                    },
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = result.topicTitle,
                        style = MaterialTheme.typography.titleSmall,
                    )
                    Text(
                        text = highlight(result.snippet, state.query),
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
        }
    }
}

@Composable
private fun HelpNoResults(onClear: () -> Unit, modifier: Modifier = Modifier) {
    FormColumn(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = PaddingValues(16.dp),
    ) {
        Text(
            text = stringResource(R.string.help_search_empty_title),
            style = MaterialTheme.typography.titleMedium,
        )
        Text(
            text = stringResource(R.string.help_search_empty_hint),
            style = MaterialTheme.typography.bodyMedium,
        )
        TextButton(onClick = onClear) {
            Text(stringResource(R.string.help_clear_search))
        }
    }
}

@Composable
private fun HelpTopicRow(topic: HelpTopicSummary, onOpen: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clickable(onClick = onOpen),
    ) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
            Text(
                text = "${topic.number}. ${topic.title}",
                style = MaterialTheme.typography.bodyLarge,
            )
        }
    }
}

@Composable
internal fun HelpError(
    correlationId: String,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    FormColumn(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(16.dp),
        contentPadding = PaddingValues(16.dp),
    ) {
        Text(
            text = stringResource(R.string.help_package_error, correlationId),
            style = MaterialTheme.typography.bodyMedium,
        )
        TextButton(onClick = onRetry) {
            Text(stringResource(R.string.help_retry))
        }
    }
}

@Composable
private fun HistoryRow(title: String, onOpen: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clickable(onClick = onOpen),
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
        )
    }
}

/**
 * Perguntas frequentes e solução de problemas (T1038, FR-1009).
 *
 * Mesmos itens do manual, filtrados por tipo e agrupados pelo grupo do índice; cada item
 * abre o capítulo no bloco onde o texto aparece.
 */
@Composable
private fun HelpFaqContent(
    manifest: ManualManifest,
    state: HelpFaqViewModel.State,
    kind: String,
    onOpenTopic: (HelpDestination) -> Unit,
    onBackToIndex: () -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        TextButton(onClick = onBackToIndex, modifier = Modifier.padding(horizontal = 8.dp)) {
            Text(stringResource(R.string.help_back))
        }
        when (state) {
            HelpFaqViewModel.State.Loading -> Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator()
            }

            HelpFaqViewModel.State.Failed -> HelpError(
                correlationId = "faq",
                onRetry = onRetry,
                modifier = Modifier.fillMaxSize(),
            )

            is HelpFaqViewModel.State.Ready -> {
                val items = if (kind == HelpFaqViewModel.KIND_MESSAGE) {
                    state.messages
                } else {
                    state.problems
                }
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    manifest.groups.forEach { group ->
                        val ofGroup = items.filter { it.groupId == group.id }
                        if (ofGroup.isEmpty()) return@forEach
                        item(key = "faq-group-${group.id}") {
                            Text(
                                text = group.title,
                                style = MaterialTheme.typography.titleMedium,
                                modifier = Modifier.padding(top = 8.dp),
                            )
                        }
                        items(ofGroup, key = { it.id }) { item ->
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .clickable {
                                        onOpenTopic(
                                            HelpDestination(
                                                topicId = item.topicId,
                                                blockId = item.blockId,
                                            ),
                                        )
                                    },
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Text(
                                        text = item.question,
                                        style = MaterialTheme.typography.bodyLarge,
                                    )
                                    if (item.answer.isNotBlank()) {
                                        Text(
                                            text = item.answer,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/** Trecho com as ocorrências do termo destacadas, sem alterar o texto do manual. */
internal fun highlight(text: String, query: String): AnnotatedString {
    val ranges = SearchText.ranges(text, query)
    if (ranges.isEmpty()) return AnnotatedString(text)
    return buildAnnotatedString {
        var cursor = 0
        ranges.forEach { range ->
            if (range.first >= cursor && range.last < text.length) {
                append(text.substring(cursor, range.first))
                withStyle(SpanStyle(fontWeight = FontWeight.Bold)) {
                    append(text.substring(range.first, range.last + 1))
                }
                cursor = range.last + 1
            }
        }
        append(text.substring(cursor))
    }
}
