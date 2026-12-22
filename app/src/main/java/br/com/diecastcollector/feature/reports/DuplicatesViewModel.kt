package br.com.diecastcollector.feature.reports

import android.content.Context
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import br.com.diecastcollector.R
import br.com.diecastcollector.domain.model.CompositionOptions
import br.com.diecastcollector.domain.model.CompositionOptionsBuilder
import br.com.diecastcollector.domain.model.DuplicatesFilter
import br.com.diecastcollector.domain.model.DuplicatesReport
import br.com.diecastcollector.domain.model.DuplicatesReportCalculator
import br.com.diecastcollector.domain.model.ReportPopulation
import br.com.diecastcollector.domain.repository.ReportRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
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

/** Estado da tela RF04 (filtros sobrevivem à recriação). */
public data class DuplicatesUiState(
    val loading: Boolean = true,
    val error: String? = null,
    val baseIsEmpty: Boolean = false,
    val filter: DuplicatesFilter = DuplicatesFilter(),
    val options: CompositionOptions = CompositionOptions(),
    val report: DuplicatesReport = DuplicatesReport.empty(),
    val activeFilterCount: Int = filter.activeDimensionCount,
    val isFilterSheetOpen: Boolean = false,
    val expanded: Boolean = false,
    val visibleCount: Int = REPORT_PAGE_SIZE,
) {
    public val filteredEmpty: Boolean
        get() = !loading && error == null && !baseIsEmpty && report.groups.isEmpty()
}

/** ViewModel do RF04: filtros de dimensão e relatório de duplicatas da população. */
@HiltViewModel
public class DuplicatesViewModel @Inject constructor(
    reportRepository: ReportRepository,
    private val savedStateHandle: SavedStateHandle,
    @ApplicationContext private val context: Context,
) : ViewModel() {

    private sealed interface DataState {
        data object Loading : DataState
        data class Error(val message: String) : DataState
        data class Ready(val population: ReportPopulation) : DataState
    }

    private data class Presentation(
        val isFilterSheetOpen: Boolean = false,
        val visibleCount: Int = REPORT_PAGE_SIZE,
    )

    private val filter = MutableStateFlow(readFilter())
    private val retry = MutableStateFlow(0)
    private val presentation = MutableStateFlow(Presentation())

    @OptIn(ExperimentalCoroutinesApi::class)
    private val data: Flow<DataState> = retry.flatMapLatest {
        reportRepository.observePopulation()
            .map<ReportPopulation, DataState> { DataState.Ready(it) }
            .onStart { emit(DataState.Loading) }
            .catch { error -> emit(DataState.Error(error.message.orEmpty())) }
    }

    public val state: StateFlow<DuplicatesUiState> = combine(
        data,
        filter,
        presentation,
    ) { dataState, currentFilter, currentPresentation ->
        when (dataState) {
            DataState.Loading -> DuplicatesUiState(
                loading = true,
                filter = currentFilter,
                activeFilterCount = currentFilter.activeDimensionCount,
                isFilterSheetOpen = currentPresentation.isFilterSheetOpen,
                visibleCount = currentPresentation.visibleCount,
            )
            is DataState.Error -> DuplicatesUiState(
                loading = false,
                error = dataState.message,
                filter = currentFilter,
                activeFilterCount = currentFilter.activeDimensionCount,
                isFilterSheetOpen = currentPresentation.isFilterSheetOpen,
                visibleCount = currentPresentation.visibleCount,
            )
            is DataState.Ready -> {
                val population = dataState.population
                val noSeriesLabel = context.getString(R.string.report_no_series)
                val report = DuplicatesReportCalculator.build(
                    exemplars = population.exemplars,
                    filter = currentFilter,
                    locations = population.locations,
                )
                val options = CompositionOptionsBuilder.from(
                    exemplars = population.exemplars,
                    locations = population.locations,
                    noSeriesLabel = noSeriesLabel,
                )
                DuplicatesUiState(
                    loading = false,
                    baseIsEmpty = population.exemplars.isEmpty(),
                    filter = currentFilter,
                    options = options,
                    report = report,
                    activeFilterCount = currentFilter.activeDimensionCount,
                    isFilterSheetOpen = currentPresentation.isFilterSheetOpen,
                    visibleCount = currentPresentation.visibleCount,
                )
            }
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = DuplicatesUiState(),
    )

    public fun applyFilter(value: DuplicatesFilter) {
        presentation.value = presentation.value.copy(visibleCount = REPORT_PAGE_SIZE)
        filter.value = value
        savedStateHandle[KEY_MANUFACTURER] = value.manufacturerId
        savedStateHandle[KEY_SERIES] = value.seriesId
        savedStateHandle[KEY_SCALE] = value.scale
        savedStateHandle[KEY_VARIANT] = value.variantId
        savedStateHandle[KEY_LOCATION] = value.locationId
        savedStateHandle[KEY_CONDITION] = value.condition
    }

    public fun clearFilters() {
        applyFilter(DuplicatesFilter())
    }

    public fun setFilterSheetOpen(open: Boolean) {
        presentation.value = presentation.value.copy(isFilterSheetOpen = open)
    }

    public fun setExpanded(expanded: Boolean) {
        presentation.value = presentation.value.copy(
            visibleCount = if (expanded) {
                reportNextVisibleCount(presentation.value.visibleCount)
            } else {
                REPORT_PAGE_SIZE
            },
        )
    }

    public fun loadMore() {
        setExpanded(true)
    }

    public fun retry() {
        retry.value = retry.value + 1
    }

    private fun readFilter(): DuplicatesFilter = DuplicatesFilter(
        manufacturerId = savedStateHandle[KEY_MANUFACTURER],
        seriesId = savedStateHandle[KEY_SERIES],
        scale = savedStateHandle[KEY_SCALE],
        variantId = savedStateHandle[KEY_VARIANT],
        locationId = savedStateHandle[KEY_LOCATION],
        condition = savedStateHandle[KEY_CONDITION],
    )

    private companion object {
        const val KEY_MANUFACTURER = "report_duplicates_manufacturer"
        const val KEY_SERIES = "report_duplicates_series"
        const val KEY_SCALE = "report_duplicates_scale"
        const val KEY_VARIANT = "report_duplicates_variant"
        const val KEY_LOCATION = "report_duplicates_location"
        const val KEY_CONDITION = "report_duplicates_condition"
    }
}
