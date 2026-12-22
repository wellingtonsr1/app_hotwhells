package br.com.diecastcollector.feature.reports

import android.content.Context
import androidx.annotation.StringRes
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import br.com.diecastcollector.R
import br.com.diecastcollector.domain.model.CompositionOptions
import br.com.diecastcollector.domain.model.CompositionOptionsBuilder
import br.com.diecastcollector.domain.model.IsoDate
import br.com.diecastcollector.domain.model.MoneyCents
import br.com.diecastcollector.domain.model.ReportPopulation
import br.com.diecastcollector.domain.model.ValuationExclusion
import br.com.diecastcollector.domain.model.ValuationFilter
import br.com.diecastcollector.domain.model.ValuationReport
import br.com.diecastcollector.domain.model.ValuationReportCalculator
import br.com.diecastcollector.domain.model.ValuationSortOrder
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

/** Estado da tela RF05 (filtros, ordem e entradas sobrevivem à recriação). */
public data class ValuationUiState(
    val loading: Boolean = true,
    val error: String? = null,
    val baseIsEmpty: Boolean = false,
    val order: ValuationSortOrder = ValuationSortOrder.PERCENT,
    val filter: ValuationFilter = ValuationFilter(),
    val options: CompositionOptions = CompositionOptions(),
    val report: ValuationReport = ValuationReport.empty(),
    val fromDateText: String = "",
    val toDateText: String = "",
    val minValueText: String = "",
    val maxValueText: String = "",
    @StringRes val filterErrorRes: Int? = null,
    val activeFilterCount: Int = filter.activeDimensionCount,
    val isFilterSheetOpen: Boolean = false,
    val expanded: Boolean = false,
    val visibleCount: Int = REPORT_PAGE_SIZE,
    val expandedItems: Set<String> = emptySet(),
    val exclusionsExpanded: Boolean = false,
    val expandedExclusionGroups: Set<ValuationExclusion> = emptySet(),
) {
    public val filteredEmpty: Boolean
        get() = !loading && error == null && !baseIsEmpty && report.isEmpty
}

/** ViewModel do RF05: custo de aquisição × avaliação atual e exclusões por motivo. */
@HiltViewModel
public class ValuationViewModel @Inject constructor(
    reportRepository: ReportRepository,
    private val savedStateHandle: SavedStateHandle,
    @ApplicationContext private val context: Context,
) : ViewModel() {

    private sealed interface DataState {
        data object Loading : DataState
        data class Error(val message: String) : DataState
        data class Ready(val population: ReportPopulation) : DataState
    }

    private data class FilterInput(
        val fromText: String = "",
        val toText: String = "",
        val minText: String = "",
        val maxText: String = "",
        @StringRes val errorRes: Int? = null,
    )

    private data class Presentation(
        val isFilterSheetOpen: Boolean = false,
        val visibleCount: Int = REPORT_PAGE_SIZE,
        val expandedItems: Set<String> = emptySet(),
        val exclusionsExpanded: Boolean = false,
        val expandedExclusionGroups: Set<ValuationExclusion> = emptySet(),
    )

    private val order = MutableStateFlow(readOrder())
    private val filter = MutableStateFlow(readFilter())
    private val input = MutableStateFlow(readInput())
    private val presentation = MutableStateFlow(Presentation())
    private val retry = MutableStateFlow(0)

    @OptIn(ExperimentalCoroutinesApi::class)
    private val data: Flow<DataState> = retry.flatMapLatest {
        reportRepository.observePopulation()
            .map<ReportPopulation, DataState> { DataState.Ready(it) }
            .onStart { emit(DataState.Loading) }
            .catch { error -> emit(DataState.Error(error.message.orEmpty())) }
    }

    public val state: StateFlow<ValuationUiState> = combine(
        data,
        order,
        filter,
        input,
        presentation,
    ) { dataState, currentOrder, currentFilter, currentInput, currentPresentation ->
        when (dataState) {
            DataState.Loading -> ValuationUiState(
                loading = true,
                order = currentOrder,
                filter = currentFilter,
                activeFilterCount = currentFilter.activeDimensionCount,
                isFilterSheetOpen = currentPresentation.isFilterSheetOpen,
                visibleCount = currentPresentation.visibleCount,
                expandedItems = currentPresentation.expandedItems,
                exclusionsExpanded = currentPresentation.exclusionsExpanded,
                expandedExclusionGroups = currentPresentation.expandedExclusionGroups,
            )
            is DataState.Error -> ValuationUiState(
                loading = false,
                error = dataState.message,
                order = currentOrder,
                filter = currentFilter,
                fromDateText = currentInput.fromText,
                toDateText = currentInput.toText,
                minValueText = currentInput.minText,
                maxValueText = currentInput.maxText,
                filterErrorRes = currentInput.errorRes,
                activeFilterCount = currentFilter.activeDimensionCount,
                isFilterSheetOpen = currentPresentation.isFilterSheetOpen,
                visibleCount = currentPresentation.visibleCount,
                expandedItems = currentPresentation.expandedItems,
                exclusionsExpanded = currentPresentation.exclusionsExpanded,
                expandedExclusionGroups = currentPresentation.expandedExclusionGroups,
            )
            is DataState.Ready -> {
                val population = dataState.population
                val noSeriesLabel = context.getString(R.string.report_no_series)
                val report = ValuationReportCalculator.build(
                    exemplars = population.exemplars,
                    order = currentOrder,
                    filter = currentFilter,
                    locations = population.locations,
                )
                val options = CompositionOptionsBuilder.from(
                    exemplars = population.exemplars,
                    locations = population.locations,
                    noSeriesLabel = noSeriesLabel,
                )
                ValuationUiState(
                    loading = false,
                    baseIsEmpty = population.exemplars.isEmpty(),
                    order = currentOrder,
                    filter = currentFilter,
                    options = options,
                    report = report,
                    fromDateText = currentInput.fromText,
                    toDateText = currentInput.toText,
                    minValueText = currentInput.minText,
                    maxValueText = currentInput.maxText,
                    filterErrorRes = currentInput.errorRes,
                    activeFilterCount = currentFilter.activeDimensionCount,
                    isFilterSheetOpen = currentPresentation.isFilterSheetOpen,
                    visibleCount = currentPresentation.visibleCount,
                    expandedItems = currentPresentation.expandedItems,
                    exclusionsExpanded = currentPresentation.exclusionsExpanded,
                    expandedExclusionGroups = currentPresentation.expandedExclusionGroups,
                )
            }
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ValuationUiState(),
    )

    public fun selectOrder(value: ValuationSortOrder) {
        order.value = value
        savedStateHandle[KEY_ORDER] = value.name
        collapsePresentation()
    }

    public fun applyFilter(value: ValuationFilter) {
        filter.value = value
        saveFilter(value)
        setInputError(null)
        collapsePresentation()
    }

    public fun clearFilters() {
        filter.value = ValuationFilter()
        saveFilter(ValuationFilter())
        input.value = FilterInput()
        savedStateHandle[KEY_FROM_TEXT] = ""
        savedStateHandle[KEY_TO_TEXT] = ""
        savedStateHandle[KEY_MIN_TEXT] = ""
        savedStateHandle[KEY_MAX_TEXT] = ""
        collapsePresentation()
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

    public fun toggleItemExpanded(exemplarId: String) {
        val current = presentation.value.expandedItems
        presentation.value = presentation.value.copy(
            expandedItems = if (exemplarId in current) current - exemplarId else current + exemplarId,
        )
    }

    public fun setExclusionsExpanded(expanded: Boolean) {
        presentation.value = presentation.value.copy(
            exclusionsExpanded = expanded,
            expandedExclusionGroups = emptySet(),
        )
    }

    public fun toggleExclusionGroup(group: ValuationExclusion) {
        val current = presentation.value.expandedExclusionGroups
        presentation.value = presentation.value.copy(
            expandedExclusionGroups = if (group in current) current - group else current + group,
        )
    }

    private fun collapsePresentation() {
        presentation.value = presentation.value.copy(
            visibleCount = REPORT_PAGE_SIZE,
            expandedItems = emptySet(),
            exclusionsExpanded = false,
            expandedExclusionGroups = emptySet(),
        )
    }

    public fun updateFromDate(raw: String) {
        updateInput(input.value.copy(fromText = raw))
        applyDateTexts()
    }

    public fun updateToDate(raw: String) {
        updateInput(input.value.copy(toText = raw))
        applyDateTexts()
    }

    public fun updateMinValue(raw: String) {
        updateInput(input.value.copy(minText = raw))
        applyValueTexts()
    }

    public fun updateMaxValue(raw: String) {
        updateInput(input.value.copy(maxText = raw))
        applyValueTexts()
    }

    public fun retry() {
        retry.value = retry.value + 1
    }

    private fun applyDateTexts() {
        val current = input.value
        val from = parseDateOrNull(current.fromText)
        val to = parseDateOrNull(current.toText)
        if (!dateFieldValid(current.fromText) || !dateFieldValid(current.toText)) {
            setInputError(R.string.report_filter_invalid_date)
            return
        }
        if (from != null && to != null && from.isAfter(to)) {
            setInputError(R.string.report_filter_inverted_period)
            return
        }
        setInputError(null)
        filter.value = filter.value.copy(fromDate = from, toDate = to)
        saveFilter(filter.value)
    }

    private fun applyValueTexts() {
        val current = input.value
        val min = parseMoneyOrNull(current.minText)
        val max = parseMoneyOrNull(current.maxText)
        if (!moneyFieldValid(current.minText) || !moneyFieldValid(current.maxText)) {
            setInputError(R.string.report_filter_invalid_value)
            return
        }
        if (min != null && max != null && min > max) {
            setInputError(R.string.report_filter_inverted_range)
            return
        }
        setInputError(null)
        filter.value = filter.value.copy(minValueCents = min, maxValueCents = max)
        saveFilter(filter.value)
    }

    private fun updateInput(value: FilterInput) {
        input.value = value
        savedStateHandle[KEY_FROM_TEXT] = value.fromText
        savedStateHandle[KEY_TO_TEXT] = value.toText
        savedStateHandle[KEY_MIN_TEXT] = value.minText
        savedStateHandle[KEY_MAX_TEXT] = value.maxText
    }

    private fun setInputError(@StringRes res: Int?) {
        input.value = input.value.copy(errorRes = res)
    }

    private fun dateFieldValid(raw: String): Boolean =
        raw.isBlank() || IsoDate.parsePtBrOrNull(raw) != null

    private fun parseDateOrNull(raw: String): IsoDate? =
        raw.takeIf { it.isNotBlank() }?.let { IsoDate.parsePtBrOrNull(it) }

    private fun moneyFieldValid(raw: String): Boolean =
        raw.isBlank() || MoneyCents.parsePtBrOrNull(raw) != null

    private fun parseMoneyOrNull(raw: String): Long? =
        raw.takeIf { it.isNotBlank() }?.let { MoneyCents.parsePtBrOrNull(it)?.cents }

    private fun saveFilter(value: ValuationFilter) {
        savedStateHandle[KEY_MANUFACTURER] = value.manufacturerId
        savedStateHandle[KEY_SERIES] = value.seriesId
        savedStateHandle[KEY_SCALE] = value.scale
        savedStateHandle[KEY_VARIANT] = value.variantId
        savedStateHandle[KEY_LOCATION] = value.locationId
        savedStateHandle[KEY_CONDITION] = value.condition
        savedStateHandle[KEY_FROM_DATE] = value.fromDate?.toIsoString()
        savedStateHandle[KEY_TO_DATE] = value.toDate?.toIsoString()
        savedStateHandle[KEY_MIN_VALUE] = value.minValueCents
        savedStateHandle[KEY_MAX_VALUE] = value.maxValueCents
    }

    private fun readOrder(): ValuationSortOrder =
        savedStateHandle.get<String>(KEY_ORDER)
            ?.let { name -> ValuationSortOrder.entries.firstOrNull { it.name == name } }
            ?: ValuationSortOrder.PERCENT

    private fun readFilter(): ValuationFilter = ValuationFilter(
        manufacturerId = savedStateHandle[KEY_MANUFACTURER],
        seriesId = savedStateHandle[KEY_SERIES],
        scale = savedStateHandle[KEY_SCALE],
        variantId = savedStateHandle[KEY_VARIANT],
        locationId = savedStateHandle[KEY_LOCATION],
        condition = savedStateHandle[KEY_CONDITION],
        fromDate = savedStateHandle.get<String>(KEY_FROM_DATE)?.let { IsoDate.parseIsoOrNull(it) },
        toDate = savedStateHandle.get<String>(KEY_TO_DATE)?.let { IsoDate.parseIsoOrNull(it) },
        minValueCents = savedStateHandle.get<Long>(KEY_MIN_VALUE),
        maxValueCents = savedStateHandle.get<Long>(KEY_MAX_VALUE),
    )

    private fun readInput(): FilterInput = FilterInput(
        fromText = savedStateHandle[KEY_FROM_TEXT] ?: "",
        toText = savedStateHandle[KEY_TO_TEXT] ?: "",
        minText = savedStateHandle[KEY_MIN_TEXT] ?: "",
        maxText = savedStateHandle[KEY_MAX_TEXT] ?: "",
    )

    private companion object {
        const val KEY_ORDER = "report_valuations_order"
        const val KEY_MANUFACTURER = "report_valuations_manufacturer"
        const val KEY_SERIES = "report_valuations_series"
        const val KEY_SCALE = "report_valuations_scale"
        const val KEY_VARIANT = "report_valuations_variant"
        const val KEY_LOCATION = "report_valuations_location"
        const val KEY_CONDITION = "report_valuations_condition"
        const val KEY_FROM_DATE = "report_valuations_from_date"
        const val KEY_TO_DATE = "report_valuations_to_date"
        const val KEY_MIN_VALUE = "report_valuations_min_value"
        const val KEY_MAX_VALUE = "report_valuations_max_value"
        const val KEY_FROM_TEXT = "report_valuations_from_text"
        const val KEY_TO_TEXT = "report_valuations_to_text"
        const val KEY_MIN_TEXT = "report_valuations_min_text"
        const val KEY_MAX_TEXT = "report_valuations_max_text"
    }
}
