package br.com.diecastcollector.feature.help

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import br.com.diecastcollector.R
import coil.compose.AsyncImage
import coil.request.ImageRequest

/**
 * Leitura de um capítulo (T1022): seções na ordem do manual, blocos tipados e figuras do
 * próprio aparelho. Seção ausente não vira título vazio (FR-1014); figura ausente mostra um
 * marcador neutro com a legenda, sem quebrar o layout (FR-1019).
 */
@Composable
public fun HelpTopicScreen(
    onBackToIndex: () -> Unit,
    onOpenTopic: (topicId: String) -> Unit,
    onSearch: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: HelpTopicViewModel = hiltViewModel(),
    historyViewModel: HelpHistoryViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsState()

    // FR-1008: abrir o capítulo registra a leitura para «Continuar de onde parei».
    // Chaveado pelo título: voltar ao mesmo capítulo não grava de novo.
    val ready = state as? HelpTopicUiState.Ready
    LaunchedEffect(ready?.topic?.id) {
        ready?.let { historyViewModel.record(it.topic.id, it.topic.title) }
    }
    HelpTopicContent(
        state = state,
        onBackToIndex = onBackToIndex,
        onOpenTopic = onOpenTopic,
        onSearch = onSearch,
        onRetry = viewModel::load,
        modifier = modifier,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun HelpTopicContent(
    state: HelpTopicUiState,
    onBackToIndex: () -> Unit,
    onOpenTopic: (String) -> Unit,
    onSearch: () -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = when (state) {
                            is HelpTopicUiState.Ready -> state.topic.title
                            else -> stringResource(R.string.help_title)
                        },
                        maxLines = 1,
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBackToIndex, modifier = Modifier.size(48.dp)) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.help_back_to_index),
                        )
                    }
                },
                // FR-1006: a pesquisa fica alcançável do capítulo em um toque, sem sair
                // da central; o capítulo continua na pilha para a volta.
                actions = {
                    IconButton(onClick = onSearch) {
                        Icon(
                            Icons.Filled.Search,
                            contentDescription = stringResource(R.string.help_search_hint),
                        )
                    }
                },
            )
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

            is HelpTopicUiState.Ready -> HelpArticle(
                state = state,
                onOpenTopic = onOpenTopic,
                modifier = Modifier.fillMaxSize().padding(padding),
            )
        }
    }
}

@Composable
private fun HelpArticle(
    state: HelpTopicUiState.Ready,
    onOpenTopic: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val topic = state.topic
    val listState = rememberLazyListState()

    // FR-1024/SC-1008: o capítulo abre no bloco encontrado pela busca. Bloco inexistente
    // cai no início do capítulo, sem erro.
    LaunchedEffect(topic.id, state.blockId) {
        if (!state.openAtStart) {
            blockIndex(topic, state.blockId)?.let { index -> listState.scrollToItem(index) }
        }
    }

    // Largura de leitura limitada a 720 dp e centralizada em tablet/dobra (T1041, VII.5):
    // em janela larga o texto não estica até a borda, e em compacta usa a largura toda.
    Box(modifier = modifier, contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxHeight().widthIn(max = 720.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
        item(key = "title") {
            Text(
                text = "${topic.number}. ${topic.title}",
                style = MaterialTheme.typography.headlineSmall,
            )
        }
        item(key = "intro") {
            topic.intro.forEach { block -> HelpBlockView(block) }
        }
        topic.sections.forEach { section ->
            item(key = "section-${section.id}") {
                Text(
                    text = section.title,
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.padding(top = 8.dp),
                )
            }
            items(section.blocks, key = { it.id }) { block -> HelpBlockView(block) }
        }
        state.nextTopicId?.let { nextTopicId ->
            item(key = "next") {
                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                TextButton(onClick = { onOpenTopic(nextTopicId) }) {
                    Text(stringResource(R.string.help_next_topic))
                }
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
 * Índice do bloco na lista do capítulo: título (0), intro (1) e, por seção, um item de
 * título e um por bloco. `null` quando o bloco não pertence ao capítulo.
 */
internal fun blockIndex(topic: HelpTopic, blockId: String?): Int? {
    if (blockId.isNullOrBlank()) return null
    var index = 2
    topic.sections.forEach { section ->
        index += 1
        section.blocks.forEach { block ->
            if (block.id == blockId) return index
            index += 1
        }
    }
    return null
}

/**
 * Tabela do manual. Mais de três colunas viram pares rótulo/valor na **mesma linha** para não
 * exigir rolagem horizontal (VII.5) — a fonte tem tabelas de até seis colunas, que não cabem
 * legíveis em nenhuma largura de celular; com três colunas ou menos, as células empilham por
 * linha. O par na mesma linha evita o bloco de texto solto («Tipo:» numa linha, o valor na
 * seguinte) das tabelas «Elementos da tela».
 */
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

/** «Rótulo: valor» numa única linha; o valor quebra abaixo, alinhado ao início do texto. */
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
            // Teto de altura proporcional à largura da coluna, não um valor fixo em dp: com
            // 480 dp fixos, uma captura retrato (1080 x 2340) ficava presa em ~222 dp de
            // largura em qualquer tela — 68% da coluna no celular e 32% no tablet (VII.5).
            // Agora ela ocupa a largura disponível e cresce junto com a janela.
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

/**
 * Altura máxima de uma figura em múltiplos da largura da coluna. Uma captura de celular tem
 * proporção ~0,46 (1080 x 2340), então o teto de 2x a largura a deixa com ~92% da coluna —
 * quase a largura toda — sem estourar a tela em tabelas e tablets.
 */
private const val FIGURE_MAX_HEIGHT_RATIO = 2f

/**
 * Markdown inline limitado do manual (`**negrito**`, `*ênfase*`, `` `código` ``, links).
 * O texto não muda: só a marcação vira estilo, e o link aparece com o rótulo original.
 */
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
