package br.com.diecastcollector.feature.catalog

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import br.com.diecastcollector.domain.model.RarityFilter
import br.com.diecastcollector.domain.model.RaritySummary
import br.com.diecastcollector.domain.model.RarityType
import br.com.diecastcollector.domain.model.VariantSummary
import br.com.diecastcollector.domain.repository.CarModelRepository
import br.com.diecastcollector.domain.repository.RarityRepository
import br.com.diecastcollector.domain.repository.SearchRepository
import br.com.diecastcollector.domain.repository.VariantRepository
import br.com.diecastcollector.navigation.RouteArgs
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
    val badges: Map<String, RaritySummary> = emptyMap(),
    val rarityTypes: List<RarityType> = emptyList(),
    val rarityFilter: RarityFilter = RarityFilter(),
    /** Pedido vindo da ficha do modelo (T053): abrir a folha de filtro ao entrar. */
    val openRarityFilter: Boolean = false,
) {
    public val isEmpty: Boolean
        get() = !loading && variants.isEmpty() && query.isBlank() && rarityFilter.isEmpty
    public val noResults: Boolean
        get() = !loading && variants.isEmpty() && query.isNotBlank()
    public val hasIncomplete: Boolean get() = incompleteCount > 0

    /** Nenhuma variante atende ao filtro de raridade (com ou sem termo). */
    public val rarityEmpty: Boolean
        get() = !loading && variants.isEmpty() && !rarityFilter.isEmpty

    public val rarityFilterCount: Int
        get() = rarityFilter.typeIds.size + rarityFilter.families.size + rarityFilter.statuses.size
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
    rarityRepository: RarityRepository,
    private val savedStateHandle: SavedStateHandle,
) : ViewModel() {

    private val query = MutableStateFlow("")
    private val searchOpen = MutableStateFlow(false)
    private val rarityFilter = MutableStateFlow(RarityFilter())

    /**
     * Sinal de uso único da ficha do modelo (T053). Vem do `SavedStateHandle` e não de um
     * campo local: o ViewModel do Catálogo continua vivo enquanto a ficha está aberta, então
     * só o fluxo do handle percebe o pedido gravado na volta.
     */
    private val openRarityFilter: StateFlow<Boolean> =
        savedStateHandle.getStateFlow(RouteArgs.OPEN_RARITY_FILTER, false)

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
                combine(variants, rarityRepository.observeBadges()) { all, badges ->
                    // FR-3085: o termo também encontra pelo nome do tipo de raridade
                    // («chase», «treasure»), sem tocar no índice FTS4 existente.
                    val needle = term.trim().lowercase()
                    val byRarity = badges.filterValues { summary ->
                        summary.badges.any { badge -> badge.typeName.lowercase().contains(needle) }
                    }.keys
                    searchRepository.variantIds(term, CATALOG_SEARCH_LIMIT).toSet() + byRarity
                }.distinctUntilChanged()
            }
        }

    /** Termo, campo aberto e ids da busca, num pacote só: `combine` tipado vai até cinco. */
    private val searchState = combine(query, searchOpen, matchingIds) { term, open, ids ->
        Triple(term, open, ids)
    }

    /** Metadados da lista: incompletos, selos, filtro e tipos do seletor. */
    private val rarityState = combine(
        carModelRepository.observeIncomplete(),
        rarityRepository.observeBadges(),
        rarityFilter,
        rarityRepository.observeTypes(),
        openRarityFilter,
    ) { incomplete, badges, filter, types, openFilter ->
        RarityMeta(incomplete.size, badges, filter, types, openFilter)
    }

    public val state: StateFlow<CatalogUiState> = combine(
        variants,
        searchState,
        rarityState,
    ) { allVariants, search, rarity ->
        val bySearch = if (search.third == null) {
            allVariants
        } else {
            allVariants.filter { it.variantId in search.third.orEmpty() }
        }
        CatalogUiState(
            variants = bySearch.filter { rarity.filter.accepts(rarity.badges[it.variantId]) },
            loading = false,
            incompleteCount = rarity.incompleteCount,
            query = search.first,
            searchOpen = search.second,
            badges = rarity.badges,
            rarityTypes = rarity.types,
            rarityFilter = rarity.filter,
            openRarityFilter = rarity.openRarityFilter,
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

    /** Aplica o filtro de raridade sem tocar no termo (FR-3084). */
    public fun onApplyRarityFilter(filter: RarityFilter) {
        rarityFilter.value = filter
    }

    public fun onClearRarityFilter() {
        rarityFilter.value = RarityFilter()
    }

    /** Marca o pedido de abertura da folha como consumido, para não reabrir a cada volta. */
    public fun onRarityFilterOpened() {
        savedStateHandle[RouteArgs.OPEN_RARITY_FILTER] = false
    }

    private data class RarityMeta(
        val incompleteCount: Int,
        val badges: Map<String, RaritySummary>,
        val filter: RarityFilter,
        val types: List<RarityType>,
        val openRarityFilter: Boolean,
    )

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
