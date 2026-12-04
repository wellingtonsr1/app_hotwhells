package br.com.diecastcollector.feature.help

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Capítulo exibido no painel direito da lista-detalhe (T1041).
 *
 * A rota de capítulo recebe o `topicId` pelo `SavedStateHandle`; aqui não há rota, então o
 * painel pede o capítulo pelo id do item selecionado. A regra de carregamento e de
 * «próximo capítulo» é a mesma da rota (`loadTopicState`), sem duplicar comportamento.
 */
@HiltViewModel
public class HelpPaneViewModel @Inject constructor(
    private val repository: ManualContentRepository,
) : ViewModel() {

    private val _state = MutableStateFlow<HelpTopicUiState>(HelpTopicUiState.Loading)
    public val state: StateFlow<HelpTopicUiState> = _state.asStateFlow()

    private var currentId: String? = null
    private var currentSection: String? = null

    public fun load(topicId: String, sectionId: String? = null) {
        if (currentId == topicId && currentSection == sectionId &&
            _state.value is HelpTopicUiState.Ready
        ) {
            return
        }
        currentId = topicId
        currentSection = sectionId
        _state.value = HelpTopicUiState.Loading
        viewModelScope.launch {
            _state.value = loadTopicState(
                repository = repository,
                topicId = topicId,
                blockId = null,
                openAtStart = false,
                sectionId = sectionId,
            )
        }
    }

    public fun retry() {
        currentId?.let { id ->
            val section = currentSection
            currentId = null
            currentSection = null
            load(id, section)
        }
    }
}
