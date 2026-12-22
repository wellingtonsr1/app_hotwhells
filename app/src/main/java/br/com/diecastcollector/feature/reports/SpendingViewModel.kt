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
import br.com.diecastcollector.domain.model.SpendingDrillDownKind
import br.com.diecastcollector.domain.model.SpendingFilter
import br.com.diecastcollector.domain.model.SpendingPeriod
import br.com.diecastcollector.domain.model.SpendingPeriodCalculator
import br.com.diecastcollector.domain.model.SpendingPeriodPreset
import br.com.diecastcollector.domain.model.SpendingReport
import br.com.diecastcollector.domain.model.SpendingReportCalculator
import br.com.diecastcollector.domain.repository.ReportRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.Clock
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

/** Estado da tela RF03 (FR-6011/FR-6072: período e filtros sobrevivem à recriação). */
public data class SpendingUiState(
    val loading: Boolean = true,
    val error: String? = null,
    val baseExemplarCount: Int = 0,
    val baseIsEmpty: Boolean = false,
    val period: SpendingPeriod = SpendingPeriod(),
    val filter: SpendingFilter = SpendingFilter(),
    val options: CompositionOptions = CompositionOptions(),
    val report: SpendingReport = SpendingReport.empty(),
    val customFromText: String = "",
    val customToText: String = "",
    val minValueText: String = "",
    val maxValueText: String = "",
    @StringRes val filterErrorRes: Int? = null,
    val drillDownKind: SpendingDrillDownKind? = null,
    val drillDownKey: String? = null,
    val showWithoutValue: Boolean = false,
    val activeTab: SpendingTab = SpendingTab.MONTH,
    val barScaleMode: BarScaleMode = BarScaleMode.PROPORTIONAL,
    val expandedTabs: Set<SpendingTab> = emptySet(),
    val visibleCount: Int = REPORT_PAGE_SIZE,
    val selectedDetailKey: String? = null,
    val isFilterSheetOpen: Boolean = false,
    val isPeriodSheetOpen: Boolean = false,
) {
    /** Quantidade de filtros ativos (dimensões + faixa de valor), para o badge do ícone. */
    public val activeFilterCount: Int
        get() = listOf(
            filter.manufacturerId,
            filter.seriesId,
            filter.scale,
            filter.variantId,
            filter.locationId,
            filter.condition,
            filter.minValueCents,
            filter.maxValueCents,
        ).count { it != null }

    public val drillDownLabel: String?
        get() = drillDownKind?.let { kind ->
            drillDownKey?.let { key -> report.labelFor(kind, key) }
        }

    public val drillDownItems: List<br.com.diecastcollector.domain.model.SpendingAcquisitionItem>
        get() = drillDownKind?.let { kind ->
            drillDownKey?.let { key -> report.membersFor(kind, key) }
        }.orEmpty()

    public val filteredEmpty: Boolean
        get() = !loading && error == null && !baseIsEmpty && report.isEmpty

    /** Exportação só existe com dados (FR-6288). */
    public val canExport: Boolean
        get() = !loading && error == null && !baseIsEmpty && !report.isEmpty
}

/** ViewModel do RF03: período (padrão 30 dias), filtros, agregações e drill-down. */
@HiltViewModel
public class SpendingViewModel @Inject constructor(
    reportRepository: ReportRepository,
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
        val customFromText: String = "",
        val customToText: String = "",
        val minText: String = "",
        val maxText: String = "",
        @StringRes val errorRes: Int? = null,
    )

    private data class DrillState(
        val kind: SpendingDrillDownKind? = null,
        val key: String? = null,
        val showWithoutValue: Boolean = false,
    )

    private val period = MutableStateFlow(readPeriod())
    private val filter = MutableStateFlow(readFilter())
    private val input = MutableStateFlow(readInput())
    private val drill = MutableStateFlow(readDrill())
    private val retry = MutableStateFlow(0)
    private val presentation = MutableStateFlow(PresentationState())

    private data class PresentationState(
        val activeTab: SpendingTab = SpendingTab.MONTH,
        val barScaleMode: BarScaleMode = BarScaleMode.PROPORTIONAL,
        val visibleByTab: Map<SpendingTab, Int> = emptyMap(),
        val selectedDetailKey: String? = null,
        val isFilterSheetOpen: Boolean = false,
        val isPeriodSheetOpen: Boolean = false,
    )

    @OptIn(ExperimentalCoroutinesApi::class)
    private val data: Flow<DataState> = retry.flatMapLatest {
        reportRepository.observePopulation()
            .map<ReportPopulation, DataState> { DataState.Ready(it) }
            .onStart { emit(DataState.Loading) }
            .catch { error -> emit(DataState.Error(error.message.orEmpty())) }
    }

    public val state: StateFlow<SpendingUiState> = combine(
        data,
        period,
        filter,
        input,
        drill,
    ) { dataState, currentPeriod, currentFilter, currentInput, currentDrill ->
        when (dataState) {
            DataState.Loading -> SpendingUiState(loading = true)
            is DataState.Error -> SpendingUiState(
                loading = false,
                error = dataState.message,
                period = currentPeriod,
                filter = currentFilter,
                customFromText = currentInput.customFromText,
                customToText = currentInput.customToText,
                minValueText = currentInput.minText,
                maxValueText = currentInput.maxText,
                filterErrorRes = currentInput.errorRes,
                drillDownKind = currentDrill.kind,
                drillDownKey = currentDrill.key,
                showWithoutValue = currentDrill.showWithoutValue,
            )
            is DataState.Ready -> {
                val population = dataState.population
                val noSeriesLabel = context.getString(R.string.report_no_series)
                val report = SpendingReportCalculator.build(
                    exemplars = population.exemplars,
                    period = currentPeriod,
                    filter = currentFilter,
                    locations = population.locations,
                    today = IsoDate.today(clock),
                    noSeriesLabel = noSeriesLabel,
                )
                val options = CompositionOptionsBuilder.from(
                    exemplars = population.exemplars,
                    locations = population.locations,
                    noSeriesLabel = noSeriesLabel,
                )
                SpendingUiState(
                    loading = false,
                    baseExemplarCount = population.exemplars.size,
                    baseIsEmpty = population.exemplars.isEmpty(),
                    period = currentPeriod,
                    filter = currentFilter,
                    options = options,
                    report = report,
                    customFromText = currentInput.customFromText,
                    customToText = currentInput.customToText,
                    minValueText = currentInput.minText,
                    maxValueText = currentInput.maxText,
                    filterErrorRes = currentInput.errorRes,
                    drillDownKind = currentDrill.kind,
                    drillDownKey = currentDrill.key,
                    showWithoutValue = currentDrill.showWithoutValue,
                )
            }
        }
    }.combine(presentation) { ui, p ->
        ui.copy(
            activeTab = p.activeTab,
            barScaleMode = p.barScaleMode,
            expandedTabs = p.visibleByTab.filterValues { it > REPORT_PAGE_SIZE }.keys,
            visibleCount = p.visibleByTab[p.activeTab] ?: REPORT_PAGE_SIZE,
            selectedDetailKey = p.selectedDetailKey,
            isFilterSheetOpen = p.isFilterSheetOpen,
            isPeriodSheetOpen = p.isPeriodSheetOpen,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SpendingUiState(),
    )

    public fun selectTab(tab: SpendingTab) {
        presentation.update { it.copy(activeTab = tab) }
    }

    public fun selectBarScale(mode: BarScaleMode) {
        presentation.update { it.copy(barScaleMode = mode) }
    }

    public fun toggleExpanded(tab: SpendingTab) {
        val total = spendingEntryCount(state.value.report, tab)
        presentation.update { state ->
            val current = state.visibleByTab[tab] ?: REPORT_PAGE_SIZE
            val next = if (current < total) {
                reportNextVisibleCount(current)
            } else {
                REPORT_PAGE_SIZE
            }
            state.copy(visibleByTab = state.visibleByTab + (tab to next))
        }
    }

    public fun loadMore(tab: SpendingTab) {
        if (state.value.activeTab == tab) toggleExpanded(tab)
    }

    private fun spendingEntryCount(
        report: SpendingReport,
        tab: SpendingTab,
    ): Int = when (tab) {
        SpendingTab.MONTH -> report.byMonth.size
        SpendingTab.MANUFACTURER -> report.byManufacturer.size
        SpendingTab.SERIES -> report.bySeries.size
    }

    public fun toggleDetail(kind: SpendingDrillDownKind, key: String) {
        val target = "${kind.name}:$key"
        presentation.update { state ->
            state.copy(selectedDetailKey = if (state.selectedDetailKey == target) null else target)
        }
    }

    public fun setFilterSheetOpen(open: Boolean) {
        presentation.update { it.copy(isFilterSheetOpen = open) }
    }

    public fun selectPreset(preset: SpendingPeriodPreset) {
        presentation.update { it.copy(visibleByTab = emptyMap()) }
        if (preset == SpendingPeriodPreset.CUSTOM) {
            period.value = SpendingPeriod(SpendingPeriodPreset.CUSTOM)
            savedStateHandle[KEY_FROM_DATE] = null
            savedStateHandle[KEY_TO_DATE] = null
            input.value = input.value.copy(
                customFromText = "",
                customToText = "",
                errorRes = null,
            )
            savedStateHandle[KEY_FROM_TEXT] = ""
            savedStateHandle[KEY_TO_TEXT] = ""
        } else {
            period.value = SpendingPeriod(preset)
            savedStateHandle[KEY_FROM_DATE] = null
            savedStateHandle[KEY_TO_DATE] = null
            input.value = input.value.copy(
                customFromText = "",
                customToText = "",
                errorRes = null,
            )
            savedStateHandle[KEY_FROM_TEXT] = ""
            savedStateHandle[KEY_TO_TEXT] = ""
        }
        savedStateHandle[KEY_PERIOD] = preset.name
        clearDrill()
    }

    public fun setPeriodSheetOpen(open: Boolean) {
        presentation.update { it.copy(isPeriodSheetOpen = open) }
    }

    /** Abre o sheet «Período» já preenchido com o intervalo ativo (RF-02, opção aprovada). */
    public fun openPeriodSheet() {
        val window = SpendingPeriodCalculator.resolve(period.value, IsoDate.today(clock))
        val from = window.from?.formatPtBr().orEmpty()
        val to = window.to?.formatPtBr().orEmpty()
        input.value = input.value.copy(
            customFromText = from,
            customToText = to,
            errorRes = null,
        )
        savedStateHandle[KEY_FROM_TEXT] = from
        savedStateHandle[KEY_TO_TEXT] = to
        setPeriodSheetOpen(true)
    }

    public fun updateCustomFrom(raw: String) {
        input.value = input.value.copy(customFromText = raw, errorRes = null)
        savedStateHandle[KEY_FROM_TEXT] = raw
    }

    public fun updateCustomTo(raw: String) {
        input.value = input.value.copy(customToText = raw, errorRes = null)
        savedStateHandle[KEY_TO_TEXT] = raw
    }

    /** Valida «De»/«Até» e aplica o período; em erro mantém o período anterior. */
    public fun applyCustomPeriod() {
        if (applyCustomDates()) {
            presentation.update { it.copy(visibleByTab = emptyMap()) }
            setPeriodSheetOpen(false)
        }
    }

    public fun applyFilter(value: SpendingFilter) {
        presentation.update { it.copy(visibleByTab = emptyMap()) }
        filter.value = value
        saveFilter(value)
        setInputError(null)
        clearDrill()
    }

    public fun clearFilters() {
        filter.value = SpendingFilter()
        saveFilter(SpendingFilter())
        period.value = SpendingPeriod()
        savedStateHandle[KEY_PERIOD] = SpendingPeriodPreset.LAST_30_DAYS.name
        savedStateHandle[KEY_FROM_DATE] = null
        savedStateHandle[KEY_TO_DATE] = null
        val cleared = FilterInput()
        input.value = cleared
        savedStateHandle[KEY_FROM_TEXT] = ""
        savedStateHandle[KEY_TO_TEXT] = ""
        savedStateHandle[KEY_MIN_TEXT] = ""
        savedStateHandle[KEY_MAX_TEXT] = ""
        presentation.update { it.copy(isPeriodSheetOpen = false, visibleByTab = emptyMap()) }
        clearDrill()
    }

    public fun updateMinValue(raw: String) {
        input.value = input.value.copy(minText = raw)
        savedStateHandle[KEY_MIN_TEXT] = raw
        applyValueTexts()
    }

    public fun updateMaxValue(raw: String) {
        input.value = input.value.copy(maxText = raw)
        savedStateHandle[KEY_MAX_TEXT] = raw
        applyValueTexts()
    }

    public fun openGroup(kind: SpendingDrillDownKind, key: String) {
        val next = drill.value.copy(kind = kind, key = key, showWithoutValue = false)
        drill.value = next
        savedStateHandle[KEY_DRILL_KIND] = kind.name
        savedStateHandle[KEY_DRILL_KEY] = key
        savedStateHandle[KEY_SHOW_WITHOUT] = false
    }

    public fun closeGroup() {
        clearDrill()
    }

    public fun toggleWithoutValue() {
        val next = drill.value.copy(
            kind = null,
            key = null,
            showWithoutValue = !drill.value.showWithoutValue,
        )
        drill.value = next
        savedStateHandle.remove<String>(KEY_DRILL_KIND)
        savedStateHandle.remove<String>(KEY_DRILL_KEY)
        savedStateHandle[KEY_SHOW_WITHOUT] = next.showWithoutValue
    }

    public fun retry() {
        retry.value = retry.value + 1
    }

    private fun applyCustomDates(): Boolean {
        val currentInput = input.value
        if (currentInput.customFromText.isBlank() || currentInput.customToText.isBlank()) {
            setInputError(R.string.report_spending_period_required)
            return false
        }
        if (!dateFieldValid(currentInput.customFromText) ||
            !dateFieldValid(currentInput.customToText)
        ) {
            setInputError(R.string.report_filter_invalid_date)
            return false
        }
        val from = parseDateOrNull(currentInput.customFromText)
        val to = parseDateOrNull(currentInput.customToText)
        val candidate = SpendingPeriod(SpendingPeriodPreset.CUSTOM, from, to)
        if (!SpendingPeriodCalculator.isValid(candidate)) {
            setInputError(R.string.report_filter_inverted_period)
            return false
        }
        setInputError(null)
        period.value = candidate
        savedStateHandle[KEY_PERIOD] = SpendingPeriodPreset.CUSTOM.name
        savedStateHandle[KEY_FROM_DATE] = from?.toIsoString()
        savedStateHandle[KEY_TO_DATE] = to?.toIsoString()
        clearDrill()
        return true
    }

    private fun applyValueTexts() {
        val currentInput = input.value
        val min = parseMoneyOrNull(currentInput.minText)
        val max = parseMoneyOrNull(currentInput.maxText)
        if (!moneyFieldValid(currentInput.minText) || !moneyFieldValid(currentInput.maxText)) {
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

    private fun clearDrill() {
        drill.value = DrillState()
        savedStateHandle.remove<String>(KEY_DRILL_KIND)
        savedStateHandle.remove<String>(KEY_DRILL_KEY)
        savedStateHandle[KEY_SHOW_WITHOUT] = false
    }

    private fun saveFilter(value: SpendingFilter) {
        savedStateHandle[KEY_MANUFACTURER] = value.manufacturerId
        savedStateHandle[KEY_SERIES] = value.seriesId
        savedStateHandle[KEY_SCALE] = value.scale
        savedStateHandle[KEY_VARIANT] = value.variantId
        savedStateHandle[KEY_LOCATION] = value.locationId
        savedStateHandle[KEY_CONDITION] = value.condition
        savedStateHandle[KEY_MIN_VALUE] = value.minValueCents
        savedStateHandle[KEY_MAX_VALUE] = value.maxValueCents
    }

    private fun readPeriod(): SpendingPeriod {
        val preset = savedStateHandle.get<String>(KEY_PERIOD)
            ?.let { name -> SpendingPeriodPreset.entries.firstOrNull { it.name == name } }
            ?: SpendingPeriodPreset.LAST_30_DAYS
        if (preset != SpendingPeriodPreset.CUSTOM) return SpendingPeriod(preset)
        return SpendingPeriod(
            preset = SpendingPeriodPreset.CUSTOM,
            from = savedStateHandle.get<String>(KEY_FROM_DATE)?.let { IsoDate.parseIsoOrNull(it) },
            to = savedStateHandle.get<String>(KEY_TO_DATE)?.let { IsoDate.parseIsoOrNull(it) },
        )
    }

    private fun readFilter(): SpendingFilter = SpendingFilter(
        manufacturerId = savedStateHandle[KEY_MANUFACTURER],
        seriesId = savedStateHandle[KEY_SERIES],
        scale = savedStateHandle[KEY_SCALE],
        variantId = savedStateHandle[KEY_VARIANT],
        locationId = savedStateHandle[KEY_LOCATION],
        condition = savedStateHandle[KEY_CONDITION],
        minValueCents = savedStateHandle.get<Long>(KEY_MIN_VALUE),
        maxValueCents = savedStateHandle.get<Long>(KEY_MAX_VALUE),
    )

    private fun readInput(): FilterInput = FilterInput(
        customFromText = savedStateHandle[KEY_FROM_TEXT] ?: "",
        customToText = savedStateHandle[KEY_TO_TEXT] ?: "",
        minText = savedStateHandle[KEY_MIN_TEXT] ?: "",
        maxText = savedStateHandle[KEY_MAX_TEXT] ?: "",
    )

    private fun readDrill(): DrillState = DrillState(
        kind = savedStateHandle.get<String>(KEY_DRILL_KIND)
            ?.let { name -> SpendingDrillDownKind.entries.firstOrNull { it.name == name } },
        key = savedStateHandle[KEY_DRILL_KEY],
        showWithoutValue = savedStateHandle[KEY_SHOW_WITHOUT] ?: false,
    )

    private companion object {
        const val KEY_PERIOD = "report_spending_period"
        const val KEY_FROM_DATE = "report_spending_from_date"
        const val KEY_TO_DATE = "report_spending_to_date"
        const val KEY_FROM_TEXT = "report_spending_from_text"
        const val KEY_TO_TEXT = "report_spending_to_text"
        const val KEY_MANUFACTURER = "report_spending_manufacturer"
        const val KEY_SERIES = "report_spending_series"
        const val KEY_SCALE = "report_spending_scale"
        const val KEY_VARIANT = "report_spending_variant"
        const val KEY_LOCATION = "report_spending_location"
        const val KEY_CONDITION = "report_spending_condition"
        const val KEY_MIN_VALUE = "report_spending_min_value"
        const val KEY_MAX_VALUE = "report_spending_max_value"
        const val KEY_MIN_TEXT = "report_spending_min_text"
        const val KEY_MAX_TEXT = "report_spending_max_text"
        const val KEY_DRILL_KIND = "report_spending_drill_kind"
        const val KEY_DRILL_KEY = "report_spending_drill_key"
        const val KEY_SHOW_WITHOUT = "report_spending_show_without"
    }
}
