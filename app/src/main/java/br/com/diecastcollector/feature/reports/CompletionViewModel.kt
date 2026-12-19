package br.com.diecastcollector.feature.reports

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import br.com.diecastcollector.domain.model.CollectionReportStatus
import br.com.diecastcollector.domain.model.CompletionReport
import br.com.diecastcollector.domain.model.CompletionReportCalculator
import br.com.diecastcollector.domain.model.CompletionSortOrder
import br.com.diecastcollector.domain.model.CompletionSource
import br.com.diecastcollector.domain.repository.ReportRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update

/** Estado da tela RF06 (filtro local por status e ordenação sobrevivem à recriação). */
public data class CompletionUiState(
    val loading: Boolean = true,
    val error: String? = null,
    val sourceIsEmpty: Boolean = false,
    val statusFilter: CollectionReportStatus? = null,
    val order: CompletionSortOrder = CompletionSortOrder.ALPHABETICAL,
    val report: CompletionReport = CompletionReport.empty(),
    val activeFilterCount: Int = if (statusFilter != null) 1 else 0,
    val isFilterSheetOpen: Boolean = false,
    val expandedCollections: Set<String> = emptySet(),
    val seriesExpanded: Boolean = false,
    val totalKnown: Int = 0,
    val totalOwned: Int = 0,
    val overallPercent: Int? = null,
) {
    public val filteredEmpty: Boolean
        get() = !loading && error == null && !sourceIsEmpty && report.isEmpty

    public val filterActive: Boolean get() = statusFilter != null
}

/** ViewModel do RF06: coleções ativas classificadas pela regra única de progresso. */
@HiltViewModel
public class CompletionViewModel @Inject constructor(
    reportRepository: ReportRepository,
    private val savedStateHandle: SavedStateHandle,
) : ViewModel() {

    private sealed interface DataState {
        data object Loading : DataState
        data class Error(val message: String) : DataState
        data class Ready(val source: CompletionSource) : DataState
    }

    private data class Presentation(
        val isFilterSheetOpen: Boolean = false,
        val expandedCollections: Set<String> = emptySet(),
        val seriesExpanded: Boolean = false,
    )

    private val statusFilter = MutableStateFlow(readFilter())
    private val order = MutableStateFlow(readOrder())
    private val presentation = MutableStateFlow(Presentation())
    private val retry = MutableStateFlow(0)

    @OptIn(ExperimentalCoroutinesApi::class)
    private val data: Flow<DataState> = retry.flatMapLatest {
        reportRepository.observeCompletionSource()
            .map<CompletionSource, DataState> { DataState.Ready(it) }
            .onStart { emit(DataState.Loading) }
            .catch { error -> emit(DataState.Error(error.message.orEmpty())) }
    }

    public val state: StateFlow<CompletionUiState> = combine(
        data,
        statusFilter,
        order,
        presentation,
    ) { dataState, currentFilter, currentOrder, currentPresentation ->
        when (dataState) {
            DataState.Loading -> CompletionUiState(
                loading = true,
                statusFilter = currentFilter,
                order = currentOrder,
                activeFilterCount = if (currentFilter != null) 1 else 0,
                isFilterSheetOpen = currentPresentation.isFilterSheetOpen,
                expandedCollections = currentPresentation.expandedCollections,
                seriesExpanded = currentPresentation.seriesExpanded,
            )
            is DataState.Error -> CompletionUiState(
                loading = false,
                error = dataState.message,
                statusFilter = currentFilter,
                order = currentOrder,
                activeFilterCount = if (currentFilter != null) 1 else 0,
                isFilterSheetOpen = currentPresentation.isFilterSheetOpen,
                expandedCollections = currentPresentation.expandedCollections,
                seriesExpanded = currentPresentation.seriesExpanded,
            )
            is DataState.Ready -> {
                val source = dataState.source
                val report = CompletionReportCalculator.build(
                    source = source,
                    statusFilter = currentFilter,
                    order = currentOrder,
                )
                // Indicadores e «Completude geral» usam todas as coleções ativas, não só a
                // lista filtrada (FR-6138). Reaproveita o relatório quando não há filtro.
                val unfiltered = if (currentFilter == null) {
                    report
                } else {
                    CompletionReportCalculator.build(
                        source = source,
                        statusFilter = null,
                        order = currentOrder,
                    )
                }
                CompletionUiState(
                    loading = false,
                    sourceIsEmpty = source.collections.isEmpty() && source.series.isEmpty(),
                    statusFilter = currentFilter,
                    order = currentOrder,
                    report = report,
                    activeFilterCount = if (currentFilter != null) 1 else 0,
                    isFilterSheetOpen = currentPresentation.isFilterSheetOpen,
                    expandedCollections = currentPresentation.expandedCollections,
                    seriesExpanded = currentPresentation.seriesExpanded,
                    totalKnown = unfiltered.collections.sumOf { it.known },
                    totalOwned = unfiltered.collections.sumOf { it.owned },
                    overallPercent = completionOverallPercent(unfiltered.collections),
                )
            }
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = CompletionUiState(),
    )

    public fun selectStatusFilter(value: CollectionReportStatus?) {
        statusFilter.value = value
        savedStateHandle[KEY_STATUS] = value?.name
        collapseExpandedCollections()
    }

    public fun clearFilters() {
        selectStatusFilter(null)
    }

    public fun selectOrder(value: CompletionSortOrder) {
        order.value = value
        savedStateHandle[KEY_ORDER] = value.name
        collapseExpandedCollections()
    }

    public fun setFilterSheetOpen(open: Boolean) {
        presentation.update { it.copy(isFilterSheetOpen = open) }
    }

    public fun toggleCollectionExpanded(collectionId: String) {
        presentation.update { current ->
            val expanded = current.expandedCollections
            current.copy(
                expandedCollections = if (collectionId in expanded) {
                    expanded - collectionId
                } else {
                    expanded + collectionId
                },
            )
        }
    }

    public fun setSeriesExpanded(expanded: Boolean) {
        presentation.update { it.copy(seriesExpanded = expanded) }
    }

    public fun retry() {
        retry.value = retry.value + 1
    }

    private fun collapseExpandedCollections() {
        presentation.update { it.copy(expandedCollections = emptySet()) }
    }

    private fun readFilter(): CollectionReportStatus? =
        savedStateHandle.get<String>(KEY_STATUS)
            ?.let { name -> CollectionReportStatus.entries.firstOrNull { it.name == name } }

    private fun readOrder(): CompletionSortOrder =
        savedStateHandle.get<String>(KEY_ORDER)
            ?.let { name -> CompletionSortOrder.entries.firstOrNull { it.name == name } }
            ?: CompletionSortOrder.ALPHABETICAL

    private companion object {
        const val KEY_STATUS = "report_completion_status"
        const val KEY_ORDER = "report_completion_order"
    }
}
