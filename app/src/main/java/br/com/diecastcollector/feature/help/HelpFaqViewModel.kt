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
 * Perguntas frequentes e solução de problemas da central (T1038, FR-1009, D-05).
 *
 * Os dois modos saem das **mesmas** listas `perguntas`/`problemas` do manual, apenas
 * separadas por tipo e agrupadas pelo grupo do índice: os problema não têm texto próprio
 * nesta tela, só o que a fonte publica.
 */
@HiltViewModel
public class HelpFaqViewModel @Inject constructor(
    private val repository: ManualContentRepository,
) : ViewModel() {

    public sealed interface State {
        public data object Loading : State
        public data object Failed : State
        public data class Ready(
            public val problems: List<HelpFaqItem>,
            public val messages: List<HelpFaqItem>,
        ) : State
    }

    public companion object {
        /** Tipos publicados pelo gerador; qualquer outro valor é ignorado. */
        public const val KIND_PROBLEM: String = "problema"
        public const val KIND_MESSAGE: String = "mensagem"
    }

    private val _state = MutableStateFlow<State>(State.Loading)
    public val state: StateFlow<State> = _state.asStateFlow()

    init {
        load()
    }

    public fun load() {
        _state.value = State.Loading
        viewModelScope.launch {
            _state.value = runCatching { repository.faq() }
                .fold(
                    onSuccess = { items ->
                        State.Ready(
                            problems = items.filter { it.kind == KIND_PROBLEM },
                            messages = items.filter { it.kind == KIND_MESSAGE },
                        )
                    },
                    onFailure = { State.Failed },
                )
        }
    }
}
