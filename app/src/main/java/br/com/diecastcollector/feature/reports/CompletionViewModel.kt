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

/** Estado da tela RF06 (filtro local por status e ordenação sobrevivem à recriação). */
public data class CompletionUiState(
    val loading: Boolean = true,
    val error: String? = null,
    val sourceIsEmpty: Boolean = false,
    val statusFilter: CollectionReportStatus? = null,
    val order: CompletionSortOrder = CompletionSortOrder.ALPHABETICAL,
    val report: CompletionReport = CompletionReport.empty(),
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

    private val statusFilter = MutableStateFlow(readFilter())
    private val order = MutableStateFlow(readOrder())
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
    ) { dataState, currentFilter, currentOrder ->
        when (dataState) {
            DataState.Loading -> CompletionUiState(loading = true)
            is DataState.Error -> CompletionUiState(
                loading = false,
                error = dataState.message,
                statusFilter = currentFilter,
                order = currentOrder,
            )
            is DataState.Ready -> {
                val source = dataState.source
                val report = CompletionReportCalculator.build(
                    source = source,
                    statusFilter = currentFilter,
                    order = currentOrder,
                )
                CompletionUiState(
                    loading = false,
                    sourceIsEmpty = source.collections.isEmpty() && source.series.isEmpty(),
                    statusFilter = currentFilter,
                    order = currentOrder,
                    report = report,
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
    }

    public fun clearFilters() {
        selectStatusFilter(null)
    }

    public fun selectOrder(value: CompletionSortOrder) {
        order.value = value
        savedStateHandle[KEY_ORDER] = value.name
    }

    public fun retry() {
        retry.value = retry.value + 1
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
