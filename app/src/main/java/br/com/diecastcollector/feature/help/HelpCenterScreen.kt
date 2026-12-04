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
import androidx.compose.material3.windowsizeclass.WindowSizeClass
import androidx.hilt.navigation.compose.hiltViewModel
import br.com.diecastcollector.R
import br.com.diecastcollector.ui.components.LocalWindowSizeClass
import br.com.diecastcollector.ui.components.isMediumOrWider

/** Compacta empilha; média/expandida abre lista-detalhe (T1041, VII.5). */
internal fun helpUsesTwoPane(sizeClass: WindowSizeClass): Boolean = sizeClass.isMediumOrWider

/**
 * Central de ajuda com lista-detalhe adaptativa (T1041, VII.5).
 *
 * Em janela compacta a central empilha como sempre; em média/expandida o índice fica à
 * esquerda e o capítulo selecionado à direita, sem sair da central. A árvore é a mesma do
 * leitor, e a posição do painel também alimenta «Continuar leitura».
 */
@Composable
public fun HelpCenterScreen(
    onBack: () -> Unit,
    onOpenTopic: (HelpDestination) -> Unit,
    modifier: Modifier = Modifier,
    searchFocus: Boolean = false,
) {
    val twoPane = helpUsesTwoPane(LocalWindowSizeClass.current)
    var selectedTopicId by rememberSaveable { mutableStateOf<String?>(null) }
    var selectedSectionId by rememberSaveable { mutableStateOf<String?>(null) }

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
                onOpenTopic = { destination ->
                    selectedTopicId = destination.topicId
                    selectedSectionId = destination.sectionId
                },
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
                    sectionId = selectedSectionId,
                    onHome = {
                        selectedTopicId = null
                        selectedSectionId = null
                    },
                    onOpenTopic = { destination ->
                        selectedTopicId = destination.topicId
                        selectedSectionId = destination.sectionId
                    },
                    onSearch = {
                        selectedTopicId = null
                        selectedSectionId = null
                    },
                )
            }
        }
    }
}

@Composable
private fun HelpTopicPane(
    topicId: String,
    sectionId: String?,
    onHome: () -> Unit,
    onOpenTopic: (HelpDestination) -> Unit,
    onSearch: () -> Unit,
) {
    val viewModel: HelpPaneViewModel = hiltViewModel(key = "help-pane-$topicId")
    val historyViewModel: HelpHistoryViewModel = hiltViewModel()
    val state by viewModel.state.collectAsState()

    LaunchedEffect(topicId, sectionId) { viewModel.load(topicId, sectionId) }
    val ready = state as? HelpTopicUiState.Ready
    LaunchedEffect(ready?.topic?.id, ready?.sectionId) {
        ready?.let {
            historyViewModel.record(it.topic.id, it.topic.title)
            historyViewModel.recordPosition(it.topic.id, it.sectionId)
        }
    }

    HelpTopicContent(
        state = state,
        onBack = onHome,
        onOpenTopic = onOpenTopic,
        onHome = onHome,
        onSearch = onSearch,
        onRetry = viewModel::retry,
        showTocAction = false,
        onSectionVisible = { visibleSection ->
            ready?.topic?.id?.let { id ->
                historyViewModel.recordPosition(id, visibleSection)
            }
        },
    )
}
