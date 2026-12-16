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
import br.com.diecastcollector.domain.model.PriceBase
import br.com.diecastcollector.domain.model.PriceRankingFilter
import br.com.diecastcollector.domain.model.PriceRankingReport
import br.com.diecastcollector.domain.model.PriceRankingReportCalculator
import br.com.diecastcollector.domain.model.PriceSortOrder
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

/** Estado da tela RF02 (FR-6011: base, ordem e filtros sobrevivem à recriação). */
public data class PriceRankingUiState(
    val loading: Boolean = true,
    val error: String? = null,
    val baseExemplarCount: Int = 0,
    val baseIsEmpty: Boolean = false,
    val base: PriceBase = PriceBase.ESTIMATED,
    val order: PriceSortOrder = PriceSortOrder.DESC,
    val filter: PriceRankingFilter = PriceRankingFilter(),
    val options: CompositionOptions = CompositionOptions(),
    val report: PriceRankingReport = PriceRankingReport.empty(),
    val fromDateText: String = "",
    val toDateText: String = "",
    val minValueText: String = "",
    val maxValueText: String = "",
    @StringRes val filterErrorRes: Int? = null,
) {
    public val filteredEmpty: Boolean
        get() = !loading && error == null && !baseIsEmpty && report.items.isEmpty()
}

/** ViewModel do RF02: base «Valor estimado» (padrão) ou «Valor pago», ordem e filtros. */
@HiltViewModel
public class PriceRankingViewModel @Inject constructor(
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

    private val base = MutableStateFlow(readBase())
    private val order = MutableStateFlow(readOrder())
    private val filter = MutableStateFlow(readFilter())
    private val input = MutableStateFlow(readInput())
    private val retry = MutableStateFlow(0)

    @OptIn(ExperimentalCoroutinesApi::class)
    private val data: Flow<DataState> = retry.flatMapLatest {
        reportRepository.observePopulation()
            .map<ReportPopulation, DataState> { DataState.Ready(it) }
            .onStart { emit(DataState.Loading) }
            .catch { error -> emit(DataState.Error(error.message.orEmpty())) }
    }

    public val state: StateFlow<PriceRankingUiState> = combine(
        data,
        base,
        order,
        filter,
        input,
    ) { dataState, currentBase, currentOrder, currentFilter, currentInput ->
        when (dataState) {
            DataState.Loading -> PriceRankingUiState(loading = true)
            is DataState.Error -> PriceRankingUiState(
                loading = false,
                error = dataState.message,
                base = currentBase,
                order = currentOrder,
                filter = currentFilter,
                fromDateText = currentInput.fromText,
                toDateText = currentInput.toText,
                minValueText = currentInput.minText,
                maxValueText = currentInput.maxText,
                filterErrorRes = currentInput.errorRes,
            )
            is DataState.Ready -> {
                val population = dataState.population
                val noSeriesLabel = context.getString(R.string.report_no_series)
                val report = PriceRankingReportCalculator.build(
                    exemplars = population.exemplars,
                    base = currentBase,
                    order = currentOrder,
                    filter = currentFilter,
                    locations = population.locations,
                )
                val options = CompositionOptionsBuilder.from(
                    exemplars = population.exemplars,
                    locations = population.locations,
                    noSeriesLabel = noSeriesLabel,
                )
                PriceRankingUiState(
                    loading = false,
                    baseExemplarCount = population.exemplars.size,
                    baseIsEmpty = population.exemplars.isEmpty(),
                    base = currentBase,
                    order = currentOrder,
                    filter = currentFilter,
                    options = options,
                    report = report,
                    fromDateText = currentInput.fromText,
                    toDateText = currentInput.toText,
                    minValueText = currentInput.minText,
                    maxValueText = currentInput.maxText,
                    filterErrorRes = currentInput.errorRes,
                )
            }
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = PriceRankingUiState(),
    )

    public fun selectBase(value: PriceBase) {
        if (base.value == value) return
        base.value = value
        savedStateHandle[KEY_BASE] = value.name
    }

    public fun toggleOrder() {
        val next = if (order.value == PriceSortOrder.DESC) {
            PriceSortOrder.ASC
        } else {
            PriceSortOrder.DESC
        }
        order.value = next
        savedStateHandle[KEY_ORDER] = next.name
    }

    public fun applyFilter(value: PriceRankingFilter) {
        filter.value = value
        saveFilter(value)
        setInputError(null)
    }

    public fun clearFilters() {
        filter.value = PriceRankingFilter()
        saveFilter(PriceRankingFilter())
        val cleared = FilterInput()
        input.value = cleared
        savedStateHandle[KEY_FROM_TEXT] = ""
        savedStateHandle[KEY_TO_TEXT] = ""
        savedStateHandle[KEY_MIN_TEXT] = ""
        savedStateHandle[KEY_MAX_TEXT] = ""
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

    private fun saveFilter(value: PriceRankingFilter) {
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

    private fun readBase(): PriceBase =
        savedStateHandle.get<String>(KEY_BASE)
            ?.let { name -> PriceBase.entries.firstOrNull { it.name == name } }
            ?: PriceBase.ESTIMATED

    private fun readOrder(): PriceSortOrder =
        savedStateHandle.get<String>(KEY_ORDER)
            ?.let { name -> PriceSortOrder.entries.firstOrNull { it.name == name } }
            ?: PriceSortOrder.DESC

    private fun readFilter(): PriceRankingFilter = PriceRankingFilter(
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
        const val KEY_BASE = "report_priciest_base"
        const val KEY_ORDER = "report_priciest_order"
        const val KEY_MANUFACTURER = "report_priciest_manufacturer"
        const val KEY_SERIES = "report_priciest_series"
        const val KEY_SCALE = "report_priciest_scale"
        const val KEY_VARIANT = "report_priciest_variant"
        const val KEY_LOCATION = "report_priciest_location"
        const val KEY_CONDITION = "report_priciest_condition"
        const val KEY_FROM_DATE = "report_priciest_from_date"
        const val KEY_TO_DATE = "report_priciest_to_date"
        const val KEY_MIN_VALUE = "report_priciest_min_value"
        const val KEY_MAX_VALUE = "report_priciest_max_value"
        const val KEY_FROM_TEXT = "report_priciest_from_text"
        const val KEY_TO_TEXT = "report_priciest_to_text"
        const val KEY_MIN_TEXT = "report_priciest_min_text"
        const val KEY_MAX_TEXT = "report_priciest_max_text"
    }
}
