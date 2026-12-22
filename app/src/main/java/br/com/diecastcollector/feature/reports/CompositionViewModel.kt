package br.com.diecastcollector.feature.reports

import android.content.Context
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import br.com.diecastcollector.R
import br.com.diecastcollector.domain.model.CompositionFilter
import br.com.diecastcollector.domain.model.CompositionOptions
import br.com.diecastcollector.domain.model.CompositionOptionsBuilder
import br.com.diecastcollector.domain.model.CompositionReport
import br.com.diecastcollector.domain.model.CompositionReportCalculator
import br.com.diecastcollector.domain.model.ReportExemplar
import br.com.diecastcollector.domain.model.ReportGrouping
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

/** Estado da tela RF01 (FR-6011: filtros e agrupamento sobrevivem à recriação). */
public data class CompositionUiState(
    val loading: Boolean = true,
    val error: String? = null,
    val baseExemplarCount: Int = 0,
    val baseIsEmpty: Boolean = false,
    val grouping: ReportGrouping = ReportGrouping.MANUFACTURER,
    val filter: CompositionFilter = CompositionFilter(),
    val options: CompositionOptions = CompositionOptions(),
    val report: CompositionReport = CompositionReport.empty(ReportGrouping.MANUFACTURER),
    val selectedGroupKey: String? = null,
    val selectedDetailKey: String? = null,
    val isFilterSheetOpen: Boolean = false,
    val barScaleMode: BarScaleMode = BarScaleMode.PROPORTIONAL,
    val expanded: Boolean = false,
    val visibleCount: Int = REPORT_PAGE_SIZE,
) {
    /** Dimensões de filtro preenchidas (0..6). */
    public val activeFilterCount: Int
        get() = listOf(
            filter.manufacturerId,
            filter.seriesId,
            filter.scale,
            filter.variantId,
            filter.locationId,
            filter.condition,
        ).count { it != null }

    public val selectedGroup: br.com.diecastcollector.domain.model.CompositionGroup?
        get() = report.groups.firstOrNull { it.key == selectedGroupKey }

    public val selectedMembers: List<ReportExemplar>
        get() = selectedGroupKey?.let { report.membersByKey[it] }.orEmpty()

    public val filteredEmpty: Boolean
        get() = !loading && error == null && !baseIsEmpty && report.totalExemplars == 0
}

/** ViewModel do RF01: observa a população local, aplica filtros e agrega o agrupamento. */
@HiltViewModel
public class CompositionViewModel @Inject constructor(
    reportRepository: ReportRepository,
    private val savedStateHandle: SavedStateHandle,
    @ApplicationContext private val context: Context,
) : ViewModel() {

    private sealed interface DataState {
        data object Loading : DataState
        data class Error(val message: String) : DataState
        data class Ready(val population: ReportPopulation) : DataState
    }

    private data class PresentationState(
        val isFilterSheetOpen: Boolean = false,
        val barScaleMode: BarScaleMode = BarScaleMode.PROPORTIONAL,
        val visibleCount: Int = REPORT_PAGE_SIZE,
        val selectedDetailKey: String? = null,
    )

    private val grouping = MutableStateFlow(readGrouping())
    private val filter = MutableStateFlow(readFilter())
    private val selectedGroup = MutableStateFlow(savedStateHandle.get<String>(KEY_GROUP))
    private val presentation = MutableStateFlow(PresentationState(visibleCount = readVisibleCount()))
    private val retry = MutableStateFlow(0)

    @OptIn(ExperimentalCoroutinesApi::class)
    private val data: Flow<DataState> = retry.flatMapLatest {
        reportRepository.observePopulation()
            .map<ReportPopulation, DataState> { DataState.Ready(it) }
            .onStart { emit(DataState.Loading) }
            .catch { error ->
                emit(DataState.Error(error.message.orEmpty()))
            }
    }

    public val state: StateFlow<CompositionUiState> = combine(
        data,
        grouping,
        filter,
        selectedGroup,
        presentation,
    ) { dataState, currentGrouping, currentFilter, currentGroupKey, currentPresentation ->
        when (dataState) {
            DataState.Loading -> CompositionUiState(
                loading = true,
                isFilterSheetOpen = currentPresentation.isFilterSheetOpen,
                barScaleMode = currentPresentation.barScaleMode,
                visibleCount = currentPresentation.visibleCount,
                selectedDetailKey = currentPresentation.selectedDetailKey,
            )
            is DataState.Error -> CompositionUiState(
                loading = false,
                error = dataState.message,
                grouping = currentGrouping,
                filter = currentFilter,
                isFilterSheetOpen = currentPresentation.isFilterSheetOpen,
                barScaleMode = currentPresentation.barScaleMode,
                visibleCount = currentPresentation.visibleCount,
                selectedDetailKey = currentPresentation.selectedDetailKey,
            )
            is DataState.Ready -> {
                val population = dataState.population
                val noSeriesLabel = context.getString(R.string.report_no_series)
                val report = CompositionReportCalculator.build(
                    exemplars = population.exemplars,
                    grouping = currentGrouping,
                    filter = currentFilter,
                    locations = population.locations,
                    noSeriesLabel = noSeriesLabel,
                )
                val options = CompositionOptionsBuilder.from(
                    exemplars = population.exemplars,
                    locations = population.locations,
                    noSeriesLabel = noSeriesLabel,
                )
                CompositionUiState(
                    loading = false,
                    baseExemplarCount = population.exemplars.size,
                    baseIsEmpty = population.exemplars.isEmpty(),
                    grouping = currentGrouping,
                    filter = currentFilter,
                    options = options,
                    report = report,
                    selectedGroupKey = currentGroupKey?.takeIf { key ->
                        report.groups.any { it.key == key }
                    },
                    selectedDetailKey = currentPresentation.selectedDetailKey?.takeIf { key ->
                        report.groups.any { it.key == key }
                    },
                    isFilterSheetOpen = currentPresentation.isFilterSheetOpen,
                    barScaleMode = currentPresentation.barScaleMode,
                    visibleCount = currentPresentation.visibleCount,
                )
            }
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = CompositionUiState(),
    )

    public fun selectGrouping(value: ReportGrouping) {
        if (grouping.value == value) return
        grouping.value = value
        savedStateHandle[KEY_GROUPING] = value.name
        clearSelectedGroup()
        presentation.value = presentation.value.copy(
            visibleCount = REPORT_PAGE_SIZE,
            selectedDetailKey = null,
        )
        savedStateHandle[KEY_VISIBLE_COUNT] = REPORT_PAGE_SIZE
    }

    public fun applyFilter(value: CompositionFilter) {
        filter.value = value
        savedStateHandle[KEY_MANUFACTURER] = value.manufacturerId
        savedStateHandle[KEY_SERIES] = value.seriesId
        savedStateHandle[KEY_SCALE] = value.scale
        savedStateHandle[KEY_VARIANT] = value.variantId
        savedStateHandle[KEY_LOCATION] = value.locationId
        savedStateHandle[KEY_CONDITION] = value.condition
        clearSelectedGroup()
        presentation.value = presentation.value.copy(
            visibleCount = REPORT_PAGE_SIZE,
            selectedDetailKey = null,
        )
        savedStateHandle[KEY_VISIBLE_COUNT] = REPORT_PAGE_SIZE
    }

    public fun clearFilters() {
        applyFilter(CompositionFilter())
    }

    public fun setFilterSheetOpen(open: Boolean) {
        presentation.value = presentation.value.copy(isFilterSheetOpen = open)
    }

    public fun selectBarScale(value: BarScaleMode) {
        presentation.value = presentation.value.copy(barScaleMode = value)
    }

    public fun setExpanded(expanded: Boolean) {
        val next = if (expanded) {
            reportNextVisibleCount(presentation.value.visibleCount)
        } else {
            REPORT_PAGE_SIZE
        }
        presentation.value = presentation.value.copy(visibleCount = next)
        savedStateHandle[KEY_VISIBLE_COUNT] = next
    }

    public fun loadMore() {
        setExpanded(true)
    }

    public fun toggleDetail(key: String) {
        presentation.value = presentation.value.let { current ->
            current.copy(
                selectedDetailKey = if (current.selectedDetailKey == key) null else key,
            )
        }
    }

    public fun openGroup(key: String) {
        selectedGroup.value = key
        savedStateHandle[KEY_GROUP] = key
        // Garante que o grupo aberto permaneça visível na lista ao voltar da ficha,
        // mesmo quando ele está além do bloco inicial (Top 5) paginado.
        val groups = state.value.report.groups
        val index = groups.indexOfFirst { it.key == key }
        if (index >= 0) {
            val needed = ((index + 1 + REPORT_PAGE_SIZE - 1) / REPORT_PAGE_SIZE) * REPORT_PAGE_SIZE
            val current = presentation.value.visibleCount
            if (needed > current) {
                presentation.value = presentation.value.copy(visibleCount = needed)
                savedStateHandle[KEY_VISIBLE_COUNT] = needed
            }
        }
    }

    public fun closeGroup() {
        clearSelectedGroup()
    }

    public fun retry() {
        retry.value = retry.value + 1
    }

    private fun clearSelectedGroup() {
        selectedGroup.value = null
        savedStateHandle.remove<String>(KEY_GROUP)
    }

    private fun readVisibleCount(): Int =
        savedStateHandle.get<Int>(KEY_VISIBLE_COUNT)?.coerceAtLeast(REPORT_PAGE_SIZE)
            ?: REPORT_PAGE_SIZE

    private fun readGrouping(): ReportGrouping =
        savedStateHandle.get<String>(KEY_GROUPING)
            ?.let { name -> ReportGrouping.entries.firstOrNull { it.name == name } }
            ?: ReportGrouping.MANUFACTURER

    private fun readFilter(): CompositionFilter = CompositionFilter(
        manufacturerId = savedStateHandle[KEY_MANUFACTURER],
        seriesId = savedStateHandle[KEY_SERIES],
        scale = savedStateHandle[KEY_SCALE],
        variantId = savedStateHandle[KEY_VARIANT],
        locationId = savedStateHandle[KEY_LOCATION],
        condition = savedStateHandle[KEY_CONDITION],
    )

    private companion object {
        const val KEY_GROUPING = "report_composition_grouping"
        const val KEY_GROUP = "report_composition_group"
        const val KEY_MANUFACTURER = "report_composition_manufacturer"
        const val KEY_SERIES = "report_composition_series"
        const val KEY_SCALE = "report_composition_scale"
        const val KEY_VARIANT = "report_composition_variant"
        const val KEY_LOCATION = "report_composition_location"
        const val KEY_CONDITION = "report_composition_condition"
        const val KEY_VISIBLE_COUNT = "report_composition_visible_count"
    }
}
