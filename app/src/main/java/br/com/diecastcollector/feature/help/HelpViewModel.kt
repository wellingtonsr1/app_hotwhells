package br.com.diecastcollector.feature.help

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import br.com.diecastcollector.navigation.RouteArgs
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** Estado da central de ajuda (T1024): carregando, conteúdo ou erro tipado. */
public sealed interface HelpHubUiState {
    public data object Loading : HelpHubUiState

    public data class Ready(public val manifest: ManualManifest) : HelpHubUiState

    /** Erro de pacote: a tela mostra a mensagem pt-BR e o código de correlação (V.6). */
    public data class Error(public val correlationId: String) : HelpHubUiState
}

/** Um resultado da pesquisa: tópico, bloco de origem e trecho do texto (FR-1023). */
public data class HelpSearchResult(
    public val topicId: String,
    public val topicTitle: String,
    public val blockId: String,
    public val snippet: String,
)

/** Estado da pesquisa. O índice volta a `Idle` só quando o termo fica vazio. */
public sealed interface HelpSearchUiState {
    public data object Idle : HelpSearchUiState

    /** Termo ativo; `results` vazio é o estado de nenhum resultado (FR-1025). */
    public data class Results(
        public val query: String,
        public val results: List<HelpSearchResult>,
    ) : HelpSearchUiState
}

/** Estado de um capítulo aberto. */
public sealed interface HelpTopicUiState {
    public data object Loading : HelpTopicUiState

    public data class Ready(
        public val topic: HelpTopic,
        public val blockId: String?,
        public val openAtStart: Boolean,
        /** Próximo capítulo na ordem de leitura; nulo no último (FR-1004). */
        public val nextTopicId: String?,
    ) : HelpTopicUiState

    public data class Error(public val correlationId: String) : HelpTopicUiState
}

/**
 * Estado da central e do capítulo.
 *
 * Não guarda histórico de leitura: essa superfície é exclusiva de «Continuar de onde parei»
 * (D1 da análise). Nada é persistido entre sessões — ao reabrir, a central volta ao índice.
 */
@HiltViewModel
public class HelpViewModel @Inject constructor(
    private val repository: ManualContentRepository,
) : ViewModel() {

    private companion object {
        const val DEBOUNCE_MS: Long = 150
    }

    private val _state = MutableStateFlow<HelpHubUiState>(HelpHubUiState.Loading)
    public val state: StateFlow<HelpHubUiState> = _state.asStateFlow()

    private val _search = MutableStateFlow<HelpSearchUiState>(HelpSearchUiState.Idle)
    public val search: StateFlow<HelpSearchUiState> = _search.asStateFlow()

    private var searchJob: Job? = null

    init {
        load()
    }

    /**
     * Atualiza a consulta a cada caractere, sem Enter nem botão (FR-1021). O atraso de
     * 150 ms (FR-1028) é aplicado aqui e os resultados anteriores permanecem visíveis
     * durante a espera — a lista nunca pisca entre dois termos.
     */
    public fun onQueryChange(text: String) {
        searchJob?.cancel()
        if (ManualSearchIndex.tokens(text).isEmpty()) {
            _search.value = HelpSearchUiState.Idle
            return
        }
        searchJob = viewModelScope.launch {
            delay(DEBOUNCE_MS)
            _search.value = HelpSearchUiState.Results(text, query(text))
        }
    }

    public fun clearSearch() {
        searchJob?.cancel()
        _search.value = HelpSearchUiState.Idle
    }

    private suspend fun query(text: String): List<HelpSearchResult> {
        val postings = repository.searchIndex().search(text)
        return postings.groupBy { it.topicId }.flatMap { (topicId, found) ->
            val topic = runCatching { repository.topic(topicId) }.getOrNull()
                ?: return@flatMap emptyList()
            found.take(2).mapNotNull { posting ->
                val block = topic.blocks.firstOrNull { it.id == posting.blockId }
                    ?: return@mapNotNull null
                val content = blockText(block)
                if (content.isBlank()) return@mapNotNull null
                HelpSearchResult(
                    topicId = topicId,
                    topicTitle = "${topic.number}. ${topic.title}",
                    blockId = posting.blockId,
                    snippet = SearchText.snippet(content, text),
                )
            }
        }
    }

    private fun blockText(block: HelpBlock): String = when (block) {
        is HelpBlock.Paragraph -> block.text
        is HelpBlock.Bullets -> block.items.joinToString(" ")
        is HelpBlock.Table -> block.rows.joinToString(" ") { row -> row.joinToString(" ") }
        is HelpBlock.Callout -> block.text
        is HelpBlock.Figure -> block.caption
    }

    public fun load() {
        _state.value = HelpHubUiState.Loading
        viewModelScope.launch {
            _state.value = runCatching { repository.manifest() }
                .fold(
                    onSuccess = { HelpHubUiState.Ready(it) },
                    onFailure = { error ->
                        HelpHubUiState.Error(
                            (error as? HelpPackageException)?.correlationId ?: "pacote",
                        )
                    },
                )
        }
    }
}

/**
 * Capítulo aberto pela rota: `topicId` é obrigatório; `blockId` e `entry` vêm da busca ou
 * do capítulo-mãe (D-08). A posição inicial é decidida aqui, não na tela.
 */
@HiltViewModel
public class HelpTopicViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val repository: ManualContentRepository,
) : ViewModel() {

    private val topicId: String = savedStateHandle.get<String>(RouteArgs.TOPIC_ID).orEmpty()
    private val blockId: String? = savedStateHandle.get<String>(RouteArgs.BLOCK_ID)
        ?.takeIf { it.isNotBlank() }
    private val openAtStart: Boolean =
        savedStateHandle.get<String>(RouteArgs.ENTRY) == RouteArgs.ENTRY_START

    private val _state = MutableStateFlow<HelpTopicUiState>(HelpTopicUiState.Loading)
    public val state: StateFlow<HelpTopicUiState> = _state.asStateFlow()

    init {
        load()
    }

    public fun load() {
        if (topicId.isBlank()) {
            _state.value = HelpTopicUiState.Error("capítulo")
            return
        }
        _state.value = HelpTopicUiState.Loading
        viewModelScope.launch {
            _state.value = loadTopicState(repository, topicId, blockId, openAtStart)
        }
    }
}

/**
 * Carrega um capítulo e calcula o próximo da leitura sequencial.
 *
 * Compartilhado pela rota de capítulo e pelo painel da lista-detalhe (T1041) para que a
 * regra de «próximo» e o erro tipado existam uma vez só.
 */
internal suspend fun loadTopicState(
    repository: ManualContentRepository,
    topicId: String,
    blockId: String?,
    openAtStart: Boolean,
): HelpTopicUiState = runCatching {
    val manifest = repository.manifest()
    val ordered = manifest.topics.sortedBy { it.order }
    val index = ordered.indexOfFirst { it.id == topicId }
    val next = if (index >= 0) ordered.getOrNull(index + 1)?.id else null
    HelpTopicUiState.Ready(
        topic = repository.topic(topicId),
        blockId = blockId,
        openAtStart = openAtStart,
        nextTopicId = next,
    )
}.getOrElse { error ->
    HelpTopicUiState.Error((error as? HelpPackageException)?.correlationId ?: "capítulo")
}
