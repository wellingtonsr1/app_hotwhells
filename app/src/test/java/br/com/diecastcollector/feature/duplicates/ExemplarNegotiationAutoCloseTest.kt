package br.com.diecastcollector.feature.duplicates

import androidx.lifecycle.SavedStateHandle
import br.com.diecastcollector.domain.error.DomainError
import br.com.diecastcollector.domain.error.DomainResult
import br.com.diecastcollector.domain.model.Negotiation
import br.com.diecastcollector.domain.model.NegotiationEvent
import br.com.diecastcollector.domain.model.NegotiationType
import br.com.diecastcollector.domain.repository.NegotiationRepository
import br.com.diecastcollector.domain.repository.NewNegotiation
import br.com.diecastcollector.domain.usecase.CloseSaleUseCase
import br.com.diecastcollector.domain.usecase.CloseTradeUseCase
import br.com.diecastcollector.feature.catalog.FakeDuplicates
import br.com.diecastcollector.feature.catalog.FakeExemplarCatalog
import br.com.diecastcollector.feature.catalog.NOW
import br.com.diecastcollector.feature.catalog.negotiation
import br.com.diecastcollector.feature.catalog.ownedExemplar
import com.google.common.truth.Truth.assertThat
import java.time.Clock
import java.time.ZoneOffset
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Before
import org.junit.Test

/**
 * US3 (SPEC 039): conclusão iniciada pela ficha/duplicados (sem `adId`) continua igual, mas o
 * repositório único encerra os anúncios ativos. Sem forçar retorno a `ads`; cancelar não grava;
 * recriar a tela não duplica encerramento.
 */
@OptIn(ExperimentalCoroutinesApi::class)
public class ExemplarNegotiationAutoCloseTest {

    private val dispatcher = UnconfinedTestDispatcher()
    private val clock: Clock = Clock.fixed(NOW, ZoneOffset.UTC)
    private val duplicates = FakeDuplicates()
    private val negotiations = AutoCloseNegotiations()
    private val exemplars = FakeExemplarCatalog()

    @Before
    public fun setUp() {
        Dispatchers.setMain(dispatcher)
        exemplars.exemplars.value = listOf(ownedExemplar("e1"))
    }

    @After
    public fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun viewModel(): NegotiationViewModel = NegotiationViewModel(
        savedStateHandle = SavedStateHandle(mapOf(NegotiationViewModel.ARG_EXEMPLAR_ID to "e1")),
        negotiations = negotiations,
        duplicates = duplicates,
        exemplarRepository = exemplars,
        variantRepository = EmptyVariants(),
        closeSale = CloseSaleUseCase(negotiations),
        closeTrade = CloseTradeUseCase(negotiations),
        clock = clock,
    )

    @Test
    fun `venda sem adId fecha anuncios via repositorio e nao forca retorno`() = runTest {
        negotiations.active.value = mapOf("e1" to negotiation("n1", "e1"))
        val vm = viewModel()

        vm.onCloseSale("120,00", "")

        assertThat(negotiations.closedSales).containsExactly("n1")
        assertThat(negotiations.adClosedBySale).isEqualTo(1)
        assertThat(vm.state.value.offerPending).isNotNull()
        vm.onDeclineReceipt()
        assertThat(vm.state.value.finished).isFalse()
        assertThat(vm.state.value.message).isNotNull()
    }

    @Test
    fun `troca sem adId tambem fecha anuncios via repositorio`() = runTest {
        negotiations.active.value = mapOf(
            "e1" to negotiation("n1", "e1").copy(type = NegotiationType.TRADE),
        )
        val vm = viewModel()

        vm.onCloseTrade(null, "")

        assertThat(negotiations.closedTrades).containsExactly("n1")
        assertThat(negotiations.adClosedByTrade).isEqualTo(1)
        assertThat(vm.state.value.finished).isFalse()
    }

    @Test
    fun `cancelamento nao fecha anuncios`() = runTest {
        negotiations.active.value = mapOf("e1" to negotiation("n1", "e1"))
        val vm = viewModel()

        vm.onCancel("n1")

        assertThat(negotiations.adClosedBySale).isEqualTo(0)
        assertThat(negotiations.adClosedByTrade).isEqualTo(0)
    }

    @Test
    fun `recriar a tela nao duplica encerramento`() = runTest {
        negotiations.active.value = mapOf("e1" to negotiation("n1", "e1"))
        viewModel()

        val recreated = viewModel()

        assertThat(recreated.state.value.active?.id).isEqualTo("n1")
        assertThat(negotiations.adClosedBySale).isEqualTo(0)
        assertThat(negotiations.closedSales).isEmpty()
    }

    /** Simula o hook transacional: cada conclusão incrementa o contador de anúncios fechados. */
    private class AutoCloseNegotiations : NegotiationRepository {
        val active = MutableStateFlow<Map<String, Negotiation>>(emptyMap())
        val closedSales = mutableListOf<String>()
        val closedTrades = mutableListOf<String>()
        var adClosedBySale = 0
        var adClosedByTrade = 0

        override fun observeByExemplar(exemplarId: String): Flow<List<Negotiation>> =
            active.map { map -> listOfNotNull(map[exemplarId]) }

        override fun observeActiveByVariant(variantId: String): Flow<Map<String, Negotiation>> =
            active

        override fun observeEventsForExemplar(exemplarId: String): Flow<List<NegotiationEvent>> =
            MutableStateFlow(emptyList())

        override suspend fun open(draft: NewNegotiation): DomainResult<Negotiation> =
            Result.failure(DomainError.NotFound)

        override suspend fun closeSale(
            negotiationId: String,
            amount: br.com.diecastcollector.domain.model.MoneyCents,
            date: br.com.diecastcollector.domain.model.IsoDate?,
            counterparty: String?,
        ): DomainResult<Unit> {
            closedSales += negotiationId
            adClosedBySale += 1
            return Result.success(Unit)
        }

        override suspend fun closeTrade(
            negotiationId: String,
            receivedExemplarId: String?,
            note: String?,
        ): DomainResult<Unit> {
            closedTrades += negotiationId
            adClosedByTrade += 1
            return Result.success(Unit)
        }

        override suspend fun cancel(negotiationId: String): DomainResult<Unit> =
            Result.success(Unit)
    }
}

private class EmptyVariants : br.com.diecastcollector.domain.repository.VariantRepository {
    override fun observeSummaries(): Flow<List<br.com.diecastcollector.domain.model.VariantSummary>> =
        MutableStateFlow(emptyList())

    override fun observeSummariesByModel(
        modelId: String,
    ): Flow<List<br.com.diecastcollector.domain.model.VariantSummary>> =
        MutableStateFlow(emptyList())

    override fun observeByModel(modelId: String): Flow<List<br.com.diecastcollector.domain.model.Variant>> =
        MutableStateFlow(emptyList())

    override suspend fun findById(id: String): br.com.diecastcollector.domain.model.Variant? = null

    override suspend fun findActiveByFingerprint(
        fingerprint: String,
    ): br.com.diecastcollector.domain.model.Variant? = null

    override suspend fun create(
        variant: br.com.diecastcollector.domain.model.Variant,
    ): DomainResult<br.com.diecastcollector.domain.model.Variant> = Result.failure(DomainError.NotFound)

    override suspend fun update(
        variant: br.com.diecastcollector.domain.model.Variant,
    ): DomainResult<br.com.diecastcollector.domain.model.Variant> = Result.failure(DomainError.NotFound)

    override suspend fun archive(id: String): DomainResult<Unit> = Result.failure(DomainError.NotFound)

    override suspend fun mergeVariants(targetId: String, absorbedId: String): DomainResult<Unit> =
        Result.failure(DomainError.NotFound)
}
