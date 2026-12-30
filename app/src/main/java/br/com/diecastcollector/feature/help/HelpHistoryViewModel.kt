package br.com.diecastcollector.feature.help

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import br.com.diecastcollector.di.ApplicationScope
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * «Continuar de onde parei» (T1039, FR-1008).
 *
 * Superfície única do histórico de leitura: a central lista e limpa, e o capítulo registra
 * a abertura. Guarda no máximo 5 entradas, mais recente primeiro, no DataStore próprio
 * `manual_history` — fora do backup e do acervo (D-06, FR-1035).
 */
@HiltViewModel
public class HelpHistoryViewModel @Inject constructor(
    private val store: ManualHistoryStore,
    @ApplicationScope private val applicationScope: CoroutineScope,
) : ViewModel() {

    private val _history = MutableStateFlow<List<HistoryEntry>>(emptyList())
    public val history: StateFlow<List<HistoryEntry>> = _history.asStateFlow()

    private val _lastPosition = MutableStateFlow<StoredReadingPosition?>(null)
    public val lastPosition: StateFlow<StoredReadingPosition?> = _lastPosition.asStateFlow()

    init {
        refresh()
    }

    /**
     * Registra a abertura de um capítulo; história ilegível nunca derruba a central.
     *
     * A gravação roda no escopo do app: o ViewModel da tela do capítulo é limpo ao voltar,
     * e o cancelamento do `viewModelScope` não pode perder a leitura feita.
     */
    public fun record(topicId: String, title: String) {
        applicationScope.launch {
            runCatching { store.recordRead(topicId, title) }
            runCatching { refreshNow() }
        }
    }

    /** Registra a posição sem alterar a lista de «Continuar de onde parei». */
    public fun recordPosition(topicId: String, sectionId: String?) {
        applicationScope.launch {
            runCatching { store.recordPosition(topicId, sectionId) }
            runCatching { refreshNow() }
        }
    }

    public fun clear() {
        applicationScope.launch {
            runCatching { store.clearHistory() }
            runCatching { refreshNow() }
        }
    }

    public fun refresh() {
        viewModelScope.launch { refreshNow() }
    }

    private suspend fun refreshNow() {
        _history.value = runCatching { store.history() }.getOrDefault(emptyList())
        _lastPosition.value = runCatching { store.lastPosition() }.getOrNull()
    }
}
