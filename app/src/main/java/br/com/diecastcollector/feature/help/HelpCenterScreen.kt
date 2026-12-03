package br.com.diecastcollector.feature.help

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import br.com.diecastcollector.R
import br.com.diecastcollector.ui.components.LocalWindowSizeClass
import androidx.compose.material3.windowsizeclass.WindowSizeClass
import br.com.diecastcollector.ui.components.isMediumOrWider

/** Compacta empilha; média/expandida abre lista-detalhe (T1041, VII.5). */
internal fun helpUsesTwoPane(sizeClass: WindowSizeClass): Boolean = sizeClass.isMediumOrWider

/**
 * Central de ajuda com lista-detalhe adaptativa (T1041, VII.5).
 *
 * Em janela compacta a central empilha como sempre: índice/FAQ e, ao abrir, o capítulo em
 * outra rota. Em média/expandida o índice fica à esquerda e o capítulo selecionado à
 * direita, sem sair da central — voltar no painel apenas limpa a seleção; a rolagem do
 * índice e o termo de pesquisa continuam onde estavam.
 */
@Composable
public fun HelpCenterScreen(
    onBack: () -> Unit,
    onOpenTopic: (topicId: String, blockId: String?) -> Unit,
    modifier: Modifier = Modifier,
    searchFocus: Boolean = false,
) {
    val twoPane = helpUsesTwoPane(LocalWindowSizeClass.current)
    // Seleção sobrevive à rotação/redimensionamento; some ao voltar para compacta.
    var selectedTopicId by rememberSaveable { mutableStateOf<String?>(null) }

    if (!twoPane) {
        HelpHubScreen(
            onBack = onBack,
            onOpenTopic = onOpenTopic,
            searchFocus = searchFocus,
            modifier = modifier,
        )
        return
    }

    Row(modifier = modifier.fillMaxSize()) {
        Box(modifier = Modifier.weight(0.42f).fillMaxHeight()) {
            HelpHubScreen(
                onBack = onBack,
                // Na lista-detalhe o capítulo abre ao lado; a rota só é usada em compacta
                // (e quando a ajuda contextual chega de fora).
                onOpenTopic = { topicId, _ -> selectedTopicId = topicId },
                searchFocus = searchFocus,
            )
        }
        VerticalDivider()
        Box(modifier = Modifier.weight(0.58f).fillMaxHeight()) {
            val topicId = selectedTopicId
            if (topicId == null) {
                Text(
                    text = stringResource(R.string.help_choose_topic),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(24.dp),
                )
            } else {
                HelpTopicPane(
                    topicId = topicId,
                    onBackToIndex = { selectedTopicId = null },
                    onOpenTopic = { nextId -> selectedTopicId = nextId },
                    onSearch = { selectedTopicId = null },
                )
            }
        }
    }
}

@Composable
private fun HelpTopicPane(
    topicId: String,
    onBackToIndex: () -> Unit,
    onOpenTopic: (String) -> Unit,
    onSearch: () -> Unit,
) {
    // Chave por capítulo: trocar de item no índice não reaproveita estado do anterior.
    val viewModel: HelpPaneViewModel = hiltViewModel(key = "help-pane-$topicId")
    val historyViewModel: HelpHistoryViewModel = hiltViewModel()
    val state by viewModel.state.collectAsState()

    LaunchedEffect(topicId) { viewModel.load(topicId) }
    val ready = state as? HelpTopicUiState.Ready
    LaunchedEffect(ready?.topic?.id) {
        ready?.let { historyViewModel.record(it.topic.id, it.topic.title) }
    }

    HelpTopicContent(
        state = state,
        onBackToIndex = onBackToIndex,
        onOpenTopic = onOpenTopic,
        onSearch = onSearch,
        onRetry = viewModel::retry,
    )
}
