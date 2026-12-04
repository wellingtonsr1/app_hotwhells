package br.com.diecastcollector.feature.help

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.Toc
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import br.com.diecastcollector.R
import br.com.diecastcollector.ui.components.LocalWindowSizeClass
import br.com.diecastcollector.ui.components.isMediumOrWider
import coil.compose.AsyncImage
import coil.request.ImageRequest
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged

/**
 * Leitura de um capítulo com sumário, posição, progresso e navegação sequencial.
 *
 * A tela registra a posição e mantém a ajuda contextual intacta: o capítulo aberto por
 * uma tela do app continua na pilha e a seta «Voltar» retorna a ela.
 */
@Composable
public fun HelpTopicScreen(
    onBack: () -> Unit,
    onOpenTopic: (HelpDestination) -> Unit,
    onHome: () -> Unit,
    onSearch: () -> Unit,
    modifier: Modifier = Modifier,
    showTocAction: Boolean = true,
    viewModel: HelpTopicViewModel = hiltViewModel(),
    historyViewModel: HelpHistoryViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsState()
    val ready = state as? HelpTopicUiState.Ready

    // FR-1008: abrir o capítulo registra a leitura e a posição inicial.
    LaunchedEffect(ready?.topic?.id, ready?.sectionId) {
        ready?.let {
            historyViewModel.record(it.topic.id, it.topic.title)
            historyViewModel.recordPosition(it.topic.id, it.sectionId)
        }
    }

    HelpTopicContent(
        state = state,
        onBack = onBack,
        onOpenTopic = onOpenTopic,
        onHome = onHome,
        onSearch = onSearch,
        onRetry = viewModel::load,
        onSectionVisible = { sectionId ->
            ready?.topic?.id?.let { topicId ->
                historyViewModel.recordPosition(topicId, sectionId)
            }
        },
        showTocAction = showTocAction,
        modifier = modifier,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun HelpTopicContent(
    state: HelpTopicUiState,
    onBack: () -> Unit,
    onOpenTopic: (HelpDestination) -> Unit,
    onHome: () -> Unit,
    onSearch: () -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
    showTocAction: Boolean = true,
    onSectionVisible: (String?) -> Unit = {},
) {
    val ready = state as? HelpTopicUiState.Ready
    val twoPane = LocalWindowSizeClass.current.isMediumOrWider
    var tocOpen by rememberSaveable { mutableStateOf(false) }
    var visibleSectionId by rememberSaveable(ready?.topic?.id) {
        mutableStateOf(ready?.sectionId)
    }
    LaunchedEffect(ready?.sectionId) { visibleSectionId = ready?.sectionId }
    val drawerState = rememberDrawerState(DrawerValue.Closed)

    LaunchedEffect(tocOpen, twoPane) {
        if (!twoPane) {
            if (tocOpen && drawerState.isClosed) drawerState.open()
            if (!tocOpen && drawerState.isOpen) drawerState.close()
        }
    }
    BackHandler(enabled = tocOpen && !twoPane) {
        tocOpen = false
    }

    val reader: @Composable () -> Unit = {
        Scaffold(
            modifier = modifier.fillMaxSize(),
            topBar = {
                TopAppBar(
                    title = {
                        Text(
                            text = ready?.topic?.title ?: stringResource(R.string.help_title),
                            maxLines = 1,
                        )
                    },
                    navigationIcon = {
                        IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
                            Icon(
                                Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = stringResource(R.string.help_back),
                            )
                        }
                    },
                    actions = {
                        if (showTocAction) {
                            IconButton(
                                onClick = { tocOpen = true },
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag(HelpTestTags.TOC_ACTION),
                            ) {
                                Icon(
                                    Icons.AutoMirrored.Filled.Toc,
                                    contentDescription = stringResource(R.string.help_toc_action),
                                )
                            }
                        }
                        IconButton(onClick = onSearch, modifier = Modifier.size(48.dp)) {
                            Icon(
                                Icons.Filled.Search,
                                contentDescription = stringResource(R.string.help_search_hint),
                            )
                        }
                    },
                )
            },
            bottomBar = {
                if (ready != null) {
                    ReaderBottomBar(
                        previousTopicId = ready.previousTopicId,
                        nextTopicId = ready.nextTopicId,
                        onHome = onHome,
                        onPrevious = {
                            ready.previousTopicId?.let { id ->
                                onOpenTopic(HelpDestination(topicId = id))
                            }
                        },
                        onNext = {
                            ready.nextTopicId?.let { id ->
                                onOpenTopic(HelpDestination(topicId = id))
                            }
                        },
                    )
                }
            },
        ) { padding ->
            when (state) {
                HelpTopicUiState.Loading -> Box(
                    modifier = Modifier.fillMaxSize().padding(padding),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator()
                }

                is HelpTopicUiState.Error -> HelpError(
                    correlationId = state.correlationId,
                    onRetry = onRetry,
                    modifier = Modifier.fillMaxSize().padding(padding),
                )

                is HelpTopicUiState.Ready -> Column(
                    modifier = Modifier.fillMaxSize().padding(padding),
                ) {
                    PositionStrip(state = state, sectionId = visibleSectionId)
                    HelpArticle(
                        state = state,
                        onOpenTopic = onOpenTopic,
                        onSectionVisible = { sectionId ->
                            visibleSectionId = sectionId
                            onSectionVisible(sectionId)
                        },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }

    when {
        !twoPane -> ModalNavigationDrawer(
            drawerState = drawerState,
            gesturesEnabled = tocOpen,
            // Fechada, a gaveta não compõe o sumário: sem conteúdo fora da tela
            // duplicando títulos de capítulo na árvore de acessibilidade.
            drawerContent = {
                if (tocOpen) {
                    ModalDrawerSheet {
                        ready?.manifest?.let { manifest ->
                            HelpTocPanel(
                                manifest = manifest,
                                currentTopicId = ready.topic.id,
                                currentSectionId = ready.sectionId,
                                onOpenTopic = onOpenTopic,
                                onClose = { tocOpen = false },
                            )
                        }
                    }
                }
            },
        ) { reader() }

        ready != null && tocOpen -> Row(modifier = modifier.fillMaxSize()) {
            HelpTocPanel(
                manifest = ready.manifest ?: return@Row,
                currentTopicId = ready.topic.id,
                currentSectionId = ready.sectionId,
                onOpenTopic = onOpenTopic,
                onClose = { tocOpen = false },
            )
            HorizontalDivider(
                modifier = Modifier.fillMaxHeight().widthIn(max = 1.dp),
            )
            Box(modifier = Modifier.weight(1f)) { reader() }
        }

        else -> reader()
    }
}

@Composable
private fun PositionStrip(state: HelpTopicUiState.Ready, sectionId: String?) {
    val group = state.manifest?.group(state.topic.groupId)?.title.orEmpty()
    val position = progressPercent(state.chapterPosition, state.totalChapters)
    val sectionTitle = state.topic.sections
        .firstOrNull { it.id == sectionId }
        ?.title
        ?: stringResource(R.string.help_intro)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .testTag(HelpTestTags.POSITION)
            .semantics {
                progressBarRangeInfo = ProgressBarRangeInfo(
                    current = position.toFloat(),
                    range = 0f..100f,
                )
            },
    ) {
        Text(
            text = stringResource(
                R.string.help_chapter_position,
                group,
                state.chapterPosition,
                state.totalChapters,
                position,
            ),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = stringResource(R.string.help_chapter_section, sectionTitle),
            style = MaterialTheme.typography.bodySmall,
        )
        LinearProgressIndicator(
            progress = { position / 100f },
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp)
                .testTag(HelpTestTags.PROGRESS)
                .semantics {
                    progressBarRangeInfo = ProgressBarRangeInfo(
                        current = position.toFloat(),
                        range = 0f..100f,
                    )
                },
        )
    }
}

@Composable
private fun ReaderBottomBar(
    previousTopicId: String?,
    nextTopicId: String?,
    onHome: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
) {
    Surface(tonalElevation = 3.dp) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .heightIn(min = 56.dp)
                .padding(horizontal = 24.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            ReaderAction(
                label = stringResource(R.string.help_previous_chapter),
                icon = Icons.AutoMirrored.Filled.ArrowBack,
                enabled = previousTopicId != null,
                testTag = HelpTestTags.PREVIOUS,
                alignment = Alignment.CenterStart,
                modifier = Modifier.weight(1f),
                onClick = onPrevious,
            )
            ReaderAction(
                label = stringResource(R.string.help_home),
                icon = Icons.Filled.Home,
                enabled = true,
                testTag = HelpTestTags.HOME,
                alignment = Alignment.Center,
                modifier = Modifier.weight(1f),
                onClick = onHome,
            )
            ReaderAction(
                label = stringResource(R.string.help_next_chapter),
                icon = Icons.AutoMirrored.Filled.ArrowForward,
                enabled = nextTopicId != null,
                testTag = HelpTestTags.NEXT,
                alignment = Alignment.CenterEnd,
                modifier = Modifier.weight(1f),
                onClick = onNext,
            )
        }
    }
}

@Composable
private fun ReaderAction(
    label: String,
    icon: ImageVector,
    enabled: Boolean,
    testTag: String,
    alignment: Alignment = Alignment.Center,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    TextButton(
        onClick = onClick,
        enabled = enabled,
        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp),
        modifier = modifier
            .heightIn(min = 56.dp)
            .testTag(testTag),
    ) {
        Box(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = alignment,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (enabled) {
                        LocalContentColor.current
                    } else {
                        MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
                    },
                    modifier = Modifier.size(24.dp),
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun HelpArticle(
    state: HelpTopicUiState.Ready,
    onOpenTopic: (HelpDestination) -> Unit,
    onSectionVisible: (String?) -> Unit,
    modifier: Modifier = Modifier,
) {
    val topic = state.topic
    val listState = rememberLazyListState()
    val items = chapterItems(topic)

    LaunchedEffect(topic.id, state.blockId, state.sectionId) {
        val block = state.blockId?.let { blockIndex(topic, it) }
        val section = sectionItemIndex(topic, state.sectionId)
        when {
            block != null -> listState.scrollToItem(block)
            section != null -> listState.scrollToItem(section)
        }
    }

    LaunchedEffect(items) {
        snapshotFlow { listState.firstVisibleItemIndex }
            .distinctUntilChanged()
            .collectLatest { index ->
                delay(350)
                onSectionVisible(sectionAt(index, items))
            }
    }

    Box(modifier = modifier, contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxHeight().widthIn(max = 720.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            items(items, key = { it.key }) { item ->
                when (item) {
                    is ChapterItem.Title -> Text(
                        text = "${item.number}. ${item.title}",
                        style = MaterialTheme.typography.headlineSmall,
                    )
                    is ChapterItem.IntroBlock -> HelpBlockView(item.block)
                    is ChapterItem.SectionHeader -> Text(
                        text = item.title,
                        style = MaterialTheme.typography.titleLarge,
                        modifier = Modifier.padding(top = 8.dp),
                    )
                    is ChapterItem.Block -> HelpBlockView(item.block)
                }
            }
        }
    }
}

@Composable
private fun HelpBlockView(block: HelpBlock) {
    when (block) {
        is HelpBlock.Paragraph -> Text(
            text = inlineMarkdown(block.text),
            style = MaterialTheme.typography.bodyMedium,
        )

        is HelpBlock.Bullets -> Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            block.items.forEachIndexed { index, item ->
                Row {
                    Text(
                        text = if (block.ordered) "${index + 1}. " else "• ",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Text(
                        text = inlineMarkdown(item),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
        }

        is HelpBlock.Table -> HelpTableView(block)

        is HelpBlock.Figure -> HelpFigureView(block)

        is HelpBlock.Callout -> Surface(
            color = MaterialTheme.colorScheme.secondaryContainer,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                text = inlineMarkdown(block.text),
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(12.dp),
            )
        }
    }
}

/**
 * Índice do bloco na lista do capítulo: título (0), introdução e, por seção, um item de
 * título e um por bloco. `null` quando o bloco não pertence ao capítulo.
 */
internal fun blockIndex(topic: HelpTopic, blockId: String?): Int? {
    if (blockId.isNullOrBlank()) return null
    val items = chapterItems(topic)
    return items.indexOfFirst { item ->
        when (item) {
            is ChapterItem.IntroBlock -> item.block.id == blockId
            is ChapterItem.Block -> item.block.id == blockId
            else -> false
        }
    }.takeIf { it >= 0 }
}

/** Tabela do manual, sem rolagem horizontal (VII.5). */
@Composable
private fun HelpTableView(block: HelpBlock.Table) {
    val compact = block.header.size > 3
    val labelColor = MaterialTheme.colorScheme.onSurfaceVariant
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        block.rows.forEach { row ->
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                row.forEachIndexed { index, cell ->
                    if (compact) {
                        Text(
                            text = labelledCell(block.header.getOrNull(index).orEmpty(), cell, labelColor),
                            style = MaterialTheme.typography.bodySmall,
                        )
                    } else {
                        Text(
                            text = inlineMarkdown(cell),
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = if (index == 0) FontWeight.Medium else null,
                        )
                    }
                }
            }
            HorizontalDivider()
        }
    }
}

private fun labelledCell(label: String, cell: String, labelColor: Color): AnnotatedString =
    buildAnnotatedString {
        if (label.isNotEmpty()) {
            withStyle(SpanStyle(color = labelColor, fontWeight = FontWeight.Medium)) {
                append("$label: ")
            }
        }
        append(inlineMarkdown(cell))
    }

@Composable
private fun HelpFigureView(block: HelpBlock.Figure) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        if (block.missing) {
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
            ) {
                Text(
                    text = stringResource(R.string.help_figure_missing, block.alt),
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(12.dp),
                )
            }
        } else {
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                AsyncImage(
                    model = ImageRequest.Builder(LocalContext.current)
                        .data("file:///android_asset/manual/figures/${block.path}")
                        .crossfade(false)
                        .build(),
                    contentDescription = block.alt,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 120.dp, max = maxWidth * FIGURE_MAX_HEIGHT_RATIO),
                )
            }
        }
        Text(
            text = block.caption,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

private const val FIGURE_MAX_HEIGHT_RATIO = 2f

/** Markdown inline limitado do manual. */
internal fun inlineMarkdown(text: String): AnnotatedString = buildAnnotatedString {
    val pattern = Regex("\\*\\*(.+?)\\*\\*|`([^`]+)`|\\[([^]]+)]\\(([^)]+)\\)")
    var cursor = 0
    pattern.findAll(text).forEach { match ->
        append(text.substring(cursor, match.range.first))
        when {
            match.groupValues[1].isNotEmpty() -> withStyle(SpanStyle(fontWeight = FontWeight.Bold)) {
                append(match.groupValues[1])
            }

            match.groupValues[2].isNotEmpty() -> withStyle(
                SpanStyle(fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace),
            ) {
                append(match.groupValues[2])
            }

            match.groupValues[3].isNotEmpty() -> append(match.groupValues[3])
            else -> append(match.value)
        }
        cursor = match.range.last + 1
    }
    append(text.substring(cursor))
}
