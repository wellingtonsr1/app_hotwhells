package br.com.diecastcollector.feature.catalog

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import br.com.diecastcollector.domain.model.VariantSummary
import br.com.diecastcollector.domain.repository.CarModelRepository
import br.com.diecastcollector.domain.repository.SearchRepository
import br.com.diecastcollector.domain.repository.VariantRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.shareIn
import kotlinx.coroutines.flow.stateIn

/**
 * Lista de variantes com a contagem de exemplares de cada uma e quantos cadastros ficaram
 * incompletos (modelo sem variante ou variante sem cor/ano). O contador só aparece quando
 * há algo a completar.
 *
 * `variants` já chega filtrada pelo termo quando a pesquisa está aberta; a tela não
 * recalcula nada (D-05). `isEmpty` é acervo vazio **sem** termo e `noResults` é nenhum
 * resultado **para o termo** — dois estados distintos e mutuamente exclusivos.
 */
public data class CatalogUiState(
    val variants: List<VariantSummary> = emptyList(),
    val loading: Boolean = true,
    val incompleteCount: Int = 0,
    val query: String = "",
    val searchOpen: Boolean = false,
) {
    public val isEmpty: Boolean get() = !loading && variants.isEmpty() && query.isBlank()
    public val noResults: Boolean get() = !loading && variants.isEmpty() && query.isNotBlank()
    public val hasIncomplete: Boolean get() = incompleteCount > 0
}

/**
 * Pesquisa integrada ao Catálogo (spec 011, FR-901–FR-938).
 *
 * A correspondência textual é a da Busca — `SearchRepository.variantIds`, o mesmo índice
 * FTS4 (D-01, FR-923, FR-935); aqui só se filtra a lista de variantes que o Catálogo já
 * tem em memória, preservando a ordem do acervo e a chave dos itens.
 */
@OptIn(FlowPreview::class, ExperimentalCoroutinesApi::class)
@HiltViewModel
public class CatalogViewModel @Inject constructor(
    variantRepository: VariantRepository,
    carModelRepository: CarModelRepository,
    searchRepository: SearchRepository,
) : ViewModel() {

    private val query = MutableStateFlow("")
    private val searchOpen = MutableStateFlow(false)

    /** Uma única coleta do acervo, compartilhada entre o estado e o gatilho da consulta. */
    private val variants: Flow<List<VariantSummary>> = variantRepository.observeSummaries()
        .shareIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            replay = 1,
        )

    /**
     * Ids correspondentes ao termo; `null` significa «sem filtro» (termo vazio).
     *
     * O `debounce` é aplicado ao termo e não espera quando ele fica em branco, para a lista
     * normal voltar no mesmo instante em que o último caractere é apagado. O fluxo interno
     * observa [variants]: incluir, editar, arquivar ou excluir durante a pesquisa refaz a
     * consulta com o mesmo termo, em vez de manter um conjunto de ids obsoleto.
     */
    private val matchingIds: Flow<Set<String>?> = query
        .debounce { term -> if (term.isBlank()) 0L else SEARCH_DEBOUNCE_MS }
        .distinctUntilChanged()
        .flatMapLatest { term ->
            if (term.isBlank()) {
                flowOf(null)
            } else {
                variants
                    .map { searchRepository.variantIds(term, CATALOG_SEARCH_LIMIT).toSet() }
                    .distinctUntilChanged()
            }
        }

    public val state: StateFlow<CatalogUiState> = combine(
        variants,
        carModelRepository.observeIncomplete(),
        query,
        searchOpen,
        matchingIds,
    ) { allVariants, incomplete, term, open, ids ->
        CatalogUiState(
            variants = if (ids == null) allVariants else allVariants.filter { it.variantId in ids },
            loading = false,
            incompleteCount = incomplete.size,
            query = term,
            searchOpen = open,
        )
    }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = CatalogUiState(),
        )

    /** Abre o campo inline sem limpar o termo (na prática ele já está vazio após encerrar). */
    public fun onOpenSearch() {
        searchOpen.value = true
    }

    public fun onQueryChange(value: String) {
        query.value = value
    }

    /** Limpa o termo e mantém o campo aberto e focado. */
    public fun onClearSearch() {
        query.value = ""
    }

    /** Encerra a pesquisa: termo limpo e cabeçalho normal de volta. */
    public fun onCloseSearch() {
        query.value = ""
        searchOpen.value = false
    }

    private companion object {
        const val STOP_TIMEOUT_MS = 5_000L

        /**
         * Ajustado **por medição** (R.7/NFR-901): com 150 ms a lista levava 352 ms para
         * atualizar no volume de referência; com 50 ms, 284 ms. Continua acima do intervalo
         * entre teclas rápidas, que o `debounce` precisa agrupar (FR-936, NFR-905).
         */
        const val SEARCH_DEBOUNCE_MS = 50L

        /**
         * Proteção de consulta, não regra de negócio: acima do volume de referência de
         * 10.000 exemplares e compatível com a lista que o Catálogo já carrega inteira (D-01).
         */
        const val CATALOG_SEARCH_LIMIT = 20_000
    }
}
