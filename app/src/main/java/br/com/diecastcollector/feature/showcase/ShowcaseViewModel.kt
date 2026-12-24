package br.com.diecastcollector.feature.showcase

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import br.com.diecastcollector.domain.model.ShowcaseItem
import br.com.diecastcollector.domain.model.ShowcasePager
import br.com.diecastcollector.domain.model.ShowcaseScope
import br.com.diecastcollector.domain.repository.ShowcaseRepository
import br.com.diecastcollector.navigation.RouteArgs
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Estado da vitrine (spec 036, data-model.md).
 *
 * Nada é persistido: índice, pausa e legenda existem só em memória enquanto a tela está
 * aberta (FR-012, FR-018).
 */
public data class ShowcaseUiState(
    val loading: Boolean = true,
    val items: List<ShowcaseItem> = emptyList(),
    val currentIndex: Int = -1,
    val pausedByUser: Boolean = false,
    val pausedBySystem: Boolean = false,
    val legendVisible: Boolean = true,
    val error: Boolean = false,
) {
    public val currentItem: ShowcaseItem? get() = items.getOrNull(currentIndex)

    public val paused: Boolean get() = pausedByUser || pausedBySystem

    /** Chave do avanço automático: `null` quando o tempo deve ficar parado. */
    internal val autoAdvanceKey: Int?
        get() = if (items.size > 1 && !paused && !error && currentIndex in items.indices) {
            currentIndex
        } else {
            null
        }
}

/**
 * Vitrine / apresentação (spec 036).
 *
 * O escopo vem da rota (`collectionId` ausente = acervo inteiro). A leitura é somente
 * do repositório; o avanço de 4 s roda em coroutine e reinicia a espera sempre que a
 * pausa ou o exemplar atual mudam — despausar espera 4 s cheios (FR-006, US2).
 */
@HiltViewModel
public class ShowcaseViewModel @Inject constructor(
    private val repository: ShowcaseRepository,
    savedStateHandle: SavedStateHandle,
) : ViewModel() {

    private val scope: ShowcaseScope = savedStateHandle
        .get<String>(RouteArgs.COLLECTION_ID)
        ?.takeIf { it.isNotBlank() }
        ?.let { ShowcaseScope.Collection(it) }
        ?: ShowcaseScope.All

    private val _state = MutableStateFlow(ShowcaseUiState())
    public val state: StateFlow<ShowcaseUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            repository.observe(scope)
                .catch {
                    _state.update {
                        it.copy(loading = false, error = true, currentIndex = -1)
                    }
                }
                .collect { items -> onItems(items) }
        }
        viewModelScope.launch {
            _state
                .map { it.autoAdvanceKey }
                .distinctUntilChanged()
                .collectLatest { key ->
                    if (key == null) return@collectLatest
                    delay(INTERVAL_MS)
                    next()
                }
        }
    }

    public fun next() {
        _state.update { current ->
            if (current.items.isEmpty()) current
            else current.copy(
                currentIndex = ShowcasePager.next(current.currentIndex, current.items.size),
            )
        }
    }

    public fun previous() {
        _state.update { current ->
            if (current.items.isEmpty()) current
            else current.copy(
                currentIndex = ShowcasePager.previous(current.currentIndex, current.items.size),
            )
        }
    }

    /** Foto que não carregou: pula para o próximo sem travar (FR-015). */
    public fun skipUnloadable() {
        if (_state.value.items.size <= 1) return
        next()
    }

    public fun togglePause() {
        _state.update { it.copy(pausedByUser = !it.pausedByUser) }
    }

    public fun toggleLegend() {
        _state.update { it.copy(legendVisible = !it.legendVisible) }
    }

    /** Chamado quando a tela perde o primeiro plano (chamada, bloqueio, segundo plano). */
    public fun onSystemPause() {
        _state.update { it.copy(pausedBySystem = true) }
    }

    /** Retoma no mesmo exemplar; a pausa manual, se ativa, continua valendo (FR-013). */
    public fun onSystemResume() {
        _state.update { it.copy(pausedBySystem = false) }
    }

    private fun onItems(items: List<ShowcaseItem>) {
        _state.update { current ->
            when {
                items.isEmpty() -> current.copy(
                    loading = false,
                    items = items,
                    currentIndex = -1,
                    error = false,
                )

                current.currentIndex in items.indices -> current.copy(
                    loading = false,
                    items = items,
                    error = false,
                )

                else -> current.copy(
                    loading = false,
                    items = items,
                    currentIndex = 0,
                    error = false,
                )
            }
        }
    }

    private companion object {
        const val INTERVAL_MS: Long = 4_000L
    }
}
