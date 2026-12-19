package br.com.diecastcollector.feature.reports

import androidx.lifecycle.SavedStateHandle
import br.com.diecastcollector.domain.model.Acquisition
import br.com.diecastcollector.domain.model.CompletionSource
import br.com.diecastcollector.domain.model.PriceBase
import br.com.diecastcollector.domain.model.ReportExemplar
import br.com.diecastcollector.domain.model.ReportPopulation
import br.com.diecastcollector.domain.model.Valuation
import br.com.diecastcollector.domain.repository.AcquisitionRepository
import br.com.diecastcollector.domain.repository.ReportRepository
import br.com.diecastcollector.domain.repository.ValuationRepository
import com.google.common.truth.Truth.assertThat
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/** Edição inline das pendências do RF02: grava a base ativa e recalcula o relatório. */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
public class PriceRankingPendingViewModelTest {

    private val dispatcher = UnconfinedTestDispatcher()
    private val clock: Clock = Clock.fixed(
        Instant.parse("2026-12-15T12:00:00Z"),
        ZoneOffset.UTC,
    )
    private val reportRepository = FakeReportRepository()
    private val acquisitions = FakeAcquisitionRepository(reportRepository)
    private val valuations = FakeValuationRepository(reportRepository)

    @Before
    public fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @After
    public fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    public fun `salvar valor pago preenche aquisicao e tira do ranking de pendentes`() = runTest {
        val viewModel = viewModel()
        val collector = backgroundScope.launch(dispatcher) { viewModel.state.collect {} }
        viewModel.selectBase(PriceBase.PAID)
        assertThat(viewModel.state.value.report.withoutBaseValueCount).isEqualTo(1)
        assertThat(viewModel.state.value.report.pendingItems.map { it.exemplarId })
            .containsExactly("e1")

        viewModel.savePendingValue("e1", "25,00")
        val state = viewModel.state.value
        assertThat(acquisitions.saved).hasSize(1)
        assertThat(acquisitions.saved.single().price?.cents).isEqualTo(2500L)
        assertThat(acquisitions.saved.single().date.toIsoString()).isEqualTo("2026-12-15")
        assertThat(state.report.withoutBaseValueCount).isEqualTo(0)
        assertThat(state.report.pendingItems).isEmpty()
        assertThat(state.report.items.map { it.exemplarId }).containsExactly("e1")
        assertThat(state.report.items.single().baseValueCents).isEqualTo(2500L)
        collector.cancel()
    }

    @Test
    public fun `cortesia nao grava valor na base estimada`() = runTest {
        val viewModel = viewModel()
        val collector = backgroundScope.launch(dispatcher) { viewModel.state.collect {} }
        assertThat(viewModel.state.value.report.pendingItems.map { it.exemplarId })
            .containsExactly("e1")

        viewModel.markPendingCourtesy("e1")
        val state: StateFlow<PriceRankingUiState> = viewModel.state
        assertThat(valuations.added).isEmpty()
        assertThat(acquisitions.saved).isEmpty()
        assertThat(state.value.report.withoutBaseValueCount).isEqualTo(1)
        assertThat(state.value.report.items).isEmpty()
        collector.cancel()
    }

    @Test
    public fun `cortesia na base valor pago grava aquisicao zerada`() = runTest {
        val viewModel = viewModel()
        val collector = backgroundScope.launch(dispatcher) { viewModel.state.collect {} }
        viewModel.selectBase(PriceBase.PAID)
        assertThat(viewModel.state.value.report.pendingItems.map { it.exemplarId })
            .containsExactly("e1")

        viewModel.markPendingCourtesy("e1")
        val state: StateFlow<PriceRankingUiState> = viewModel.state
        assertThat(acquisitions.saved).hasSize(1)
        assertThat(acquisitions.saved.single().price?.cents).isEqualTo(0L)
        assertThat(acquisitions.saved.single().shipping).isNull()
        assertThat(acquisitions.saved.single().discount).isNull()
        assertThat(state.value.report.withoutBaseValueCount).isEqualTo(0)
        assertThat(state.value.report.items.single().baseValueCents).isEqualTo(0L)
        collector.cancel()
    }

    @Test
    public fun `valor invalido mostra erro e nao grava`() = runTest {
        val viewModel = viewModel()
        val collector = backgroundScope.launch(dispatcher) { viewModel.state.collect {} }
        viewModel.setPendingSheetOpen(true)
        viewModel.savePendingValue("e1", "abc")

        assertThat(acquisitions.saved).isEmpty()
        assertThat(valuations.added).isEmpty()
        assertThat(viewModel.state.value.pendingError).isNotNull()
        collector.cancel()
    }

    private fun viewModel(): PriceRankingViewModel = PriceRankingViewModel(
        reportRepository = reportRepository,
        acquisitionRepository = acquisitions,
        valuationRepository = valuations,
        savedStateHandle = SavedStateHandle(),
        context = RuntimeEnvironment.getApplication(),
        clock = clock,
    )

    private class FakeReportRepository : ReportRepository {
        val population = MutableStateFlow(
            ReportPopulation(
                exemplars = listOf(
                    ReportExemplar(
                        exemplarId = "e1",
                        internalCode = "HW-0001",
                        modelId = "cm1",
                        modelName = "Twin Mill",
                        manufacturerId = "mf1",
                        manufacturerName = "Hot Wheels",
                        scale = "1:64",
                        variantId = "v1",
                        condition = "SEALED",
                        status = "OWNED",
                        locationId = "loc1",
                        locationName = "Caixa 12",
                    ),
                ),
            ),
        )

        override fun observePopulation(): Flow<ReportPopulation> = population

        override fun observeCompletionSource(): Flow<CompletionSource> = population.map {
            CompletionSource()
        }

        fun updateExemplar(id: String, transform: (ReportExemplar) -> ReportExemplar) {
            population.value = population.value.copy(
                exemplars = population.value.exemplars.map { exemplar ->
                    if (exemplar.exemplarId == id) transform(exemplar) else exemplar
                },
            )
        }
    }

    private class FakeAcquisitionRepository(
        private val reportRepository: FakeReportRepository,
    ) : AcquisitionRepository {
        val saved = mutableListOf<Acquisition>()

        override suspend fun findByExemplar(exemplarId: String): Acquisition? =
            saved.lastOrNull { it.exemplarId == exemplarId }

        override suspend fun save(acquisition: Acquisition): Result<Acquisition> {
            saved += acquisition
            reportRepository.updateExemplar(acquisition.exemplarId) { exemplar ->
                exemplar.copy(
                    acquisitionDate = acquisition.date.toIsoString(),
                    acquisitionPriceCents = acquisition.price?.cents,
                    acquisitionShippingCents = acquisition.shipping?.cents,
                    acquisitionDiscountCents = acquisition.discount?.cents,
                )
            }
            return Result.success(acquisition)
        }

        override fun observeTotalInvested(): Flow<Long> = MutableStateFlow(0L)
    }

    private class FakeValuationRepository(
        private val reportRepository: FakeReportRepository,
    ) : ValuationRepository {
        val added = mutableListOf<Valuation>()

        override fun observeByExemplar(exemplarId: String): Flow<List<Valuation>> =
            MutableStateFlow(added.filter { it.exemplarId == exemplarId })

        override suspend fun add(valuation: Valuation): Result<Valuation> {
            added += valuation
            reportRepository.updateExemplar(valuation.exemplarId) { exemplar ->
                exemplar.copy(
                    valuationValueCents = valuation.value.cents,
                    valuationDate = valuation.date.toIsoString(),
                    valuationSource = valuation.source,
                )
            }
            return Result.success(valuation)
        }

        override fun observeCurrentEstimated(): Flow<Long> = MutableStateFlow(0L)
    }
}
