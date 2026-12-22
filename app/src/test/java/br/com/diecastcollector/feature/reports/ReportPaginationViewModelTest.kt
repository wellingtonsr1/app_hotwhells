package br.com.diecastcollector.feature.reports

import androidx.lifecycle.SavedStateHandle
import br.com.diecastcollector.domain.error.DomainResult
import br.com.diecastcollector.domain.model.Acquisition
import br.com.diecastcollector.domain.model.CompletionSource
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
import kotlinx.coroutines.flow.flowOf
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

/**
 * A-01 nos relatórios: as listas crescem de 5 em 5, mas os indicadores continuam
 * calculados sobre todos os exemplares da população.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
public class ReportPaginationViewModelTest {

    private val dispatcher = UnconfinedTestDispatcher()
    private val clock: Clock = Clock.fixed(
        Instant.parse("2026-12-15T12:00:00Z"),
        ZoneOffset.UTC,
    )
    private val repository = FakeReportRepository(population())
    private val context get() = RuntimeEnvironment.getApplication()

    @Before
    public fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @After
    public fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    public fun `valuation pagina a lista sem mudar totais`() = runTest {
        val viewModel = ValuationViewModel(repository, SavedStateHandle(), context)
        val collector = backgroundScope.launch(dispatcher) { viewModel.state.collect {} }

        assertThat(viewModel.state.value.report.items).hasSize(24)
        assertThat(viewModel.state.value.report.consideredCount).isEqualTo(24)
        assertThat(viewModel.state.value.visibleCount).isEqualTo(5)

        viewModel.setExpanded(true)
        assertThat(viewModel.state.value.visibleCount).isEqualTo(10)
        assertThat(viewModel.state.value.report.consideredCount).isEqualTo(24)

        viewModel.setExpanded(true)
        assertThat(viewModel.state.value.visibleCount).isEqualTo(15)
        viewModel.setExpanded(false)
        assertThat(viewModel.state.value.visibleCount).isEqualTo(5)
        assertThat(viewModel.state.value.report.exclusions).isEmpty()
        collector.cancel()
    }

    @Test
    public fun `price ranking pagina a lista sem mudar totais`() = runTest {
        val viewModel = PriceRankingViewModel(
            reportRepository = repository,
            acquisitionRepository = EmptyAcquisitionRepository,
            valuationRepository = EmptyValuationRepository,
            savedStateHandle = SavedStateHandle(),
            context = context,
            clock = clock,
        )
        val collector = backgroundScope.launch(dispatcher) { viewModel.state.collect {} }

        assertThat(viewModel.state.value.baseExemplarCount).isEqualTo(24)
        assertThat(viewModel.state.value.report.items).hasSize(24)
        assertThat(viewModel.state.value.report.consideredCount).isEqualTo(24)
        assertThat(viewModel.state.value.visibleCount).isEqualTo(5)

        viewModel.setExpanded(true)
        assertThat(viewModel.state.value.visibleCount).isEqualTo(10)
        assertThat(viewModel.state.value.report.consideredCount).isEqualTo(24)

        viewModel.setExpanded(false)
        assertThat(viewModel.state.value.visibleCount).isEqualTo(5)
        collector.cancel()
    }

    @Test
    public fun `duplicates pagina grupos sem mudar contagens`() = runTest {
        val viewModel = DuplicatesViewModel(repository, SavedStateHandle(), context)
        val collector = backgroundScope.launch(dispatcher) { viewModel.state.collect {} }

        assertThat(viewModel.state.value.report.groups).hasSize(12)
        assertThat(viewModel.state.value.report.consideredCount).isEqualTo(24)
        assertThat(viewModel.state.value.visibleCount).isEqualTo(5)

        viewModel.setExpanded(true)
        assertThat(viewModel.state.value.visibleCount).isEqualTo(10)
        assertThat(viewModel.state.value.report.consideredCount).isEqualTo(24)
        assertThat(viewModel.state.value.report.groups).hasSize(12)

        viewModel.applyFilter(br.com.diecastcollector.domain.model.DuplicatesFilter())
        assertThat(viewModel.state.value.visibleCount).isEqualTo(5)
        collector.cancel()
    }

    @Test
    public fun `composition pagina grupos sem mudar totais`() = runTest {
        val viewModel = CompositionViewModel(repository, SavedStateHandle(), context)
        val collector = backgroundScope.launch(dispatcher) { viewModel.state.collect {} }

        assertThat(viewModel.state.value.report.totalExemplars).isEqualTo(24)
        assertThat(viewModel.state.value.report.groups).hasSize(24)
        assertThat(viewModel.state.value.visibleCount).isEqualTo(5)

        viewModel.setExpanded(true)
        assertThat(viewModel.state.value.visibleCount).isEqualTo(10)
        viewModel.setExpanded(true)
        assertThat(viewModel.state.value.visibleCount).isEqualTo(15)
        assertThat(viewModel.state.value.report.totalExemplars).isEqualTo(24)
        assertThat(viewModel.state.value.report.groups).hasSize(24)

        viewModel.setExpanded(false)
        assertThat(viewModel.state.value.visibleCount).isEqualTo(5)
        collector.cancel()
    }

    @Test
    public fun `spending pagina ranking por aba sem mudar total`() = runTest {
        val viewModel = SpendingViewModel(
            reportRepository = repository,
            savedStateHandle = SavedStateHandle(),
            context = context,
            clock = clock,
        )
        val collector = backgroundScope.launch(dispatcher) { viewModel.state.collect {} }
        viewModel.selectTab(SpendingTab.MANUFACTURER)

        assertThat(viewModel.state.value.report.byManufacturer).hasSize(24)
        assertThat(viewModel.state.value.report.totalCents).isEqualTo(24_000L)
        assertThat(viewModel.state.value.visibleCount).isEqualTo(5)

        viewModel.toggleExpanded(SpendingTab.MANUFACTURER)
        assertThat(viewModel.state.value.visibleCount).isEqualTo(10)
        assertThat(viewModel.state.value.report.totalCents).isEqualTo(24_000L)

        viewModel.toggleExpanded(SpendingTab.MANUFACTURER)
        assertThat(viewModel.state.value.visibleCount).isEqualTo(15)
        viewModel.toggleExpanded(SpendingTab.MANUFACTURER)
        assertThat(viewModel.state.value.visibleCount).isEqualTo(20)
        viewModel.toggleExpanded(SpendingTab.MANUFACTURER)
        assertThat(viewModel.state.value.visibleCount).isEqualTo(25)
        viewModel.toggleExpanded(SpendingTab.MANUFACTURER)
        assertThat(viewModel.state.value.visibleCount).isEqualTo(5)
        assertThat(viewModel.state.value.report.totalCents).isEqualTo(24_000L)
        collector.cancel()
    }

    private fun population(): ReportPopulation = ReportPopulation(
        exemplars = (1..24).map { index ->
            ReportExemplar(
                exemplarId = "e$index",
                internalCode = "HW-%04d".format(index),
                modelId = "cm${(index + 1) / 2}",
                modelName = "Modelo ${(index + 1) / 2}",
                manufacturerId = "mf$index",
                manufacturerName = "Marca $index",
                seriesId = "s$index",
                seriesName = "Série $index",
                scale = "1:64",
                variantId = "v${(index + 1) / 2}",
                condition = "SEALED",
                status = "OWNED",
                acquisitionDate = "2026-12-01",
                acquisitionPriceCents = 1_000L,
                valuationValueCents = 1_500L,
                valuationDate = "2026-12-10",
            )
        },
    )

    private class FakeReportRepository(
        private val current: ReportPopulation,
    ) : ReportRepository {
        override fun observePopulation(): Flow<ReportPopulation> = flowOf(current)

        override fun observeCompletionSource(): Flow<CompletionSource> =
            flowOf(CompletionSource())
    }

    private object EmptyAcquisitionRepository : AcquisitionRepository {
        override suspend fun findByExemplar(exemplarId: String): Acquisition? = null

        override suspend fun save(acquisition: Acquisition): DomainResult<Acquisition> =
            Result.success(acquisition)

        override fun observeTotalInvested(): Flow<Long> = flowOf(0L)
    }

    private object EmptyValuationRepository : ValuationRepository {
        override fun observeByExemplar(exemplarId: String): Flow<List<Valuation>> =
            flowOf(emptyList())

        override suspend fun add(valuation: Valuation): DomainResult<Valuation> =
            Result.success(valuation)

        override fun observeCurrentEstimated(): Flow<Long> = flowOf(0L)
    }
}
