package br.com.diecastcollector.feature.reports

import android.content.Context
import androidx.annotation.StringRes
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import br.com.diecastcollector.R
import br.com.diecastcollector.domain.model.Acquisition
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
import br.com.diecastcollector.domain.model.Valuation
import br.com.diecastcollector.domain.repository.AcquisitionRepository
import br.com.diecastcollector.domain.repository.ReportRepository
import br.com.diecastcollector.domain.repository.ValuationRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.Clock
import java.time.Instant
import java.util.UUID
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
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
import kotlinx.coroutines.launch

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
    val activeFilterCount: Int = 0,
    val isFilterSheetOpen: Boolean = false,
    val expanded: Boolean = false,
    val visibleCount: Int = REPORT_PAGE_SIZE,
    val isPendingSheetOpen: Boolean = false,
    val pendingError: String? = null,
    val pendingSavingIds: Set<String> = emptySet(),
) {
    public val filteredEmpty: Boolean
        get() = !loading && error == null && !baseIsEmpty && report.items.isEmpty()
}

/** ViewModel do RF02: base «Valor estimado» (padrão) ou «Valor pago», ordem e filtros. */
@HiltViewModel
public class PriceRankingViewModel @Inject constructor(
    reportRepository: ReportRepository,
    private val acquisitionRepository: AcquisitionRepository,
    private val valuationRepository: ValuationRepository,
    private val savedStateHandle: SavedStateHandle,
    @ApplicationContext private val context: Context,
    private val clock: Clock,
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

    private data class Selection(
        val dataState: DataState,
        val base: PriceBase,
        val order: PriceSortOrder,
        val filter: PriceRankingFilter,
    )

    private data class Presentation(
        val isFilterSheetOpen: Boolean = false,
        val visibleCount: Int = REPORT_PAGE_SIZE,
        val isPendingSheetOpen: Boolean = false,
        val pendingError: String? = null,
        val pendingSavingIds: Set<String> = emptySet(),
    )

    private val base = MutableStateFlow(readBase())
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

    private val selection = combine(data, base, order, filter) {
            dataState, currentBase, currentOrder, currentFilter ->
        Selection(dataState, currentBase, currentOrder, currentFilter)
    }

    public val state: StateFlow<PriceRankingUiState> = combine(
        selection,
        input,
        presentation,
    ) { current, currentInput, currentPresentation ->
        val currentBase = current.base
        val currentOrder = current.order
        val currentFilter = current.filter
        val activeFilterCount = currentFilter.activeDimensionCount
        when (val dataState = current.dataState) {
            DataState.Loading -> PriceRankingUiState(
                loading = true,
                isFilterSheetOpen = currentPresentation.isFilterSheetOpen,
                visibleCount = currentPresentation.visibleCount,
                isPendingSheetOpen = currentPresentation.isPendingSheetOpen,
                pendingError = currentPresentation.pendingError,
                pendingSavingIds = currentPresentation.pendingSavingIds,
            )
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
                activeFilterCount = activeFilterCount,
                isFilterSheetOpen = currentPresentation.isFilterSheetOpen,
                visibleCount = currentPresentation.visibleCount,
                isPendingSheetOpen = currentPresentation.isPendingSheetOpen,
                pendingError = currentPresentation.pendingError,
                pendingSavingIds = currentPresentation.pendingSavingIds,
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
                    activeFilterCount = activeFilterCount,
                    isFilterSheetOpen = currentPresentation.isFilterSheetOpen,
                    visibleCount = currentPresentation.visibleCount,
                    isPendingSheetOpen = currentPresentation.isPendingSheetOpen,
                    pendingError = currentPresentation.pendingError,
                    pendingSavingIds = currentPresentation.pendingSavingIds,
                )
            }
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = PriceRankingUiState(),
    )

    public fun selectBase(value: PriceBase) {
        if (base.value != value) {
            base.value = value
            savedStateHandle[KEY_BASE] = value.name
        }
        collapseList()
    }

    public fun selectOrder(value: PriceSortOrder) {
        if (order.value != value) {
            order.value = value
            savedStateHandle[KEY_ORDER] = value.name
        }
        collapseList()
    }

    public fun toggleOrder() {
        selectOrder(
            if (order.value == PriceSortOrder.DESC) PriceSortOrder.ASC else PriceSortOrder.DESC,
        )
    }

    public fun setFilterSheetOpen(open: Boolean) {
        presentation.value = presentation.value.copy(isFilterSheetOpen = open)
    }

    public fun setExpanded(value: Boolean) {
        presentation.value = presentation.value.copy(
            visibleCount = if (value) {
                reportNextVisibleCount(presentation.value.visibleCount)
            } else {
                REPORT_PAGE_SIZE
            },
        )
    }

    public fun loadMore() {
        setExpanded(true)
    }

    public fun setPendingSheetOpen(open: Boolean) {
        presentation.update { current ->
            current.copy(
                isPendingSheetOpen = open,
                pendingError = if (open) current.pendingError else null,
            )
        }
    }

    public fun savePendingValue(exemplarId: String, raw: String) {
        val value = MoneyCents.parsePtBrOrNull(raw)
        if (value == null) {
            presentation.update {
                it.copy(pendingError = context.getString(R.string.error_invalid_money))
            }
            return
        }
        persistPendingValue(exemplarId, value, courtesy = false)
    }

    public fun markPendingCourtesy(exemplarId: String) {
        if (base.value != PriceBase.PAID) return
        persistPendingValue(exemplarId, MoneyCents.ZERO, courtesy = true)
    }

    private fun persistPendingValue(
        exemplarId: String,
        value: MoneyCents,
        courtesy: Boolean,
    ) {
        if (exemplarId in presentation.value.pendingSavingIds) return
        presentation.update {
            it.copy(
                pendingSavingIds = it.pendingSavingIds + exemplarId,
                pendingError = null,
            )
        }
        val selectedBase = base.value
        viewModelScope.launch {
            val fallbackError = context.getString(R.string.report_priciest_pending_save_error)
            val errorMessage = try {
                val now = Instant.now(clock)
                val result: Result<*> = if (selectedBase == PriceBase.PAID) {
                    val existing = acquisitionRepository.findByExemplar(exemplarId)
                    val acquisition = Acquisition(
                        id = existing?.id ?: UUID.randomUUID().toString(),
                        exemplarId = exemplarId,
                        date = existing?.date ?: IsoDate.today(clock),
                        currency = existing?.currency ?: "BRL",
                        price = value,
                        shipping = if (courtesy) null else existing?.shipping,
                        discount = if (courtesy) null else existing?.discount,
                        store = existing?.store,
                        seller = existing?.seller,
                        method = existing?.method,
                        notes = existing?.notes,
                        createdAt = existing?.createdAt ?: now,
                        updatedAt = now,
                    )
                    acquisitionRepository.save(acquisition)
                } else {
                    valuationRepository.add(
                        Valuation(
                            id = UUID.randomUUID().toString(),
                            exemplarId = exemplarId,
                            date = IsoDate.today(clock),
                            value = value,
                            currency = "BRL",
                            source = null,
                            notes = null,
                            createdAt = now,
                        ),
                    )
                }
                result.exceptionOrNull()?.let { error ->
                    error.message?.takeIf { it.isNotBlank() } ?: fallbackError
                }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Throwable) {
                error.message?.takeIf { it.isNotBlank() } ?: fallbackError
            }
            presentation.update {
                it.copy(
                    pendingSavingIds = it.pendingSavingIds - exemplarId,
                    pendingError = errorMessage,
                )
            }
        }
    }

    public fun applyFilter(value: PriceRankingFilter) {
        filter.value = value
        saveFilter(value)
        setInputError(null)
        collapseList()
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
        collapseList()
    }

    private fun collapseList() {
        presentation.value = presentation.value.copy(visibleCount = REPORT_PAGE_SIZE)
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
