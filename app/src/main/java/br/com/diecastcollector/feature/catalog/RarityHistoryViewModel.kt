package br.com.diecastcollector.feature.catalog

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import br.com.diecastcollector.domain.model.HistoryEntry
import br.com.diecastcollector.domain.repository.HistoryRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn

/**
 * Fonte do histórico do diálogo. A interface deixa a seção testável sem Hilt.
 */
internal interface RarityHistorySource {
    public val entries: StateFlow<List<HistoryEntry>>
    public fun load(classificationId: String)
    public fun clear()
}

/**
 * Histórico append-only de uma classificação (spec 021, T062).
 *
 * A entidade usa o mesmo `history_entry` das demais escritas (`entity_type =
 * rarity_classification`); a tela só lista o que o repositório devolve, do mais recente
 * para o mais antigo.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
internal class RarityHistoryViewModel @Inject constructor(
    private val historyRepository: HistoryRepository,
) : ViewModel(), RarityHistorySource {

    private val classificationId = MutableStateFlow<String?>(null)

    override val entries: StateFlow<List<HistoryEntry>> = classificationId
        .flatMapLatest { id ->
            if (id.isNullOrBlank()) {
                flowOf(emptyList())
            } else {
                historyRepository.observeFor(ENTITY_TYPE, id)
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    override fun load(classificationId: String) {
        this.classificationId.value = classificationId
    }

    override fun clear() {
        classificationId.value = null
    }

    private companion object {
        const val ENTITY_TYPE = "rarity_classification"
        const val STOP_TIMEOUT_MS = 5_000L
    }
}
