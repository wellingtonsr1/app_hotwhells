package br.com.diecastcollector.feature.duplicates

import androidx.lifecycle.SavedStateHandle
import br.com.diecastcollector.domain.error.DomainError
import br.com.diecastcollector.domain.error.DomainResult
import br.com.diecastcollector.domain.model.Negotiation
import br.com.diecastcollector.domain.model.NegotiationEvent
import br.com.diecastcollector.domain.model.NegotiationStatus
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
 * US1/US2 (SPEC 039): negociação aberta a partir de **Encerrar anúncio**.
 *
 * Com `adId`/`closeReason`, o tipo é pré-selecionado, a negociação ativa existente é
 * reaproveitada e, ao concluir, a tela sinaliza retorno a `ads`. Sem argumentos, nada muda.
 */
@OptIn(ExperimentalCoroutinesApi::class)
public class NegotiationViewModelAdCloseTest {

    private val dispatcher = UnconfinedTestDispatcher()
    private val clock: Clock = Clock.fixed(NOW, ZoneOffset.UTC)
    private val duplicates = FakeDuplicates()
    private val negotiations = RecordingNegotiations()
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

    private fun viewModel(vararg args: Pair<String, Any?>): NegotiationViewModel =
        NegotiationViewModel(
            savedStateHandle = SavedStateHandle(
                mapOf(NegotiationViewModel.ARG_EXEMPLAR_ID to "e1") + args.toMap(),
            ),
            negotiations = negotiations,
            duplicates = duplicates,
            exemplarRepository = exemplars,
            variantRepository = FakeVariantsAdClose(),
            closeSale = CloseSaleUseCase(negotiations),
            closeTrade = CloseTradeUseCase(negotiations),
            clock = clock,
        )

    @Test
    fun `adId com closeReason SOLD prese-seleciona venda`() = runTest {
        val vm = viewModel(
            NegotiationViewModel.ARG_AD_ID to "ad-1",
            NegotiationViewModel.ARG_CLOSE_REASON to "SOLD",
            NegotiationViewModel.ARG_CLOSE_SOURCE to "ADS",
        )

        assertThat(vm.state.value.type).isEqualTo(NegotiationType.SALE)
        assertThat(vm.state.value.closeAdId).isEqualTo("ad-1")
        assertThat(vm.state.value.closeReason).isEqualTo("SOLD")
    }

    @Test
    fun `adId com closeReason TRADED prese-seleciona troca`() = runTest {
        val vm = viewModel(
            NegotiationViewModel.ARG_AD_ID to "ad-1",
            NegotiationViewModel.ARG_CLOSE_REASON to "TRADED",
            NegotiationViewModel.ARG_CLOSE_SOURCE to "ADS",
        )

        assertThat(vm.state.value.type).isEqualTo(NegotiationType.TRADE)
    }

    @Test
    fun `com negociacao ativa existente reaproveita e nao cria segunda`() = runTest {
        negotiations.active.value = mapOf("e1" to negotiation("n1", "e1"))
        val vm = viewModel(
            NegotiationViewModel.ARG_AD_ID to "ad-1",
            NegotiationViewModel.ARG_CLOSE_REASON to "SOLD",
        )

        assertThat(vm.state.value.active?.id).isEqualTo("n1")
        vm.onOpen()
        assertThat(negotiations.opened).isEmpty()
    }

    @Test
    fun `P-002 avisa quando motivo SOLD difere de negociacao ativa TRADE`() = runTest {
        negotiations.active.value = mapOf(
            "e1" to negotiation("n1", "e1").copy(type = NegotiationType.TRADE),
        )
        val vm = viewModel(
            NegotiationViewModel.ARG_AD_ID to "ad-1",
            NegotiationViewModel.ARG_CLOSE_REASON to "SOLD",
        )

        assertThat(vm.state.value.closeReasonMismatch).isTrue()
        vm.onOpen()
        assertThat(negotiations.opened).isEmpty()
    }

    @Test
    fun `P-002 nao avisa quando motivo e tipo da negociacao ativa coincidem`() = runTest {
        negotiations.active.value = mapOf("e1" to negotiation("n1", "e1"))
        val vm = viewModel(
            NegotiationViewModel.ARG_AD_ID to "ad-1",
            NegotiationViewModel.ARG_CLOSE_REASON to "SOLD",
        )

        assertThat(vm.state.value.closeReasonMismatch).isFalse()
    }

    @Test
    fun `P-002 avisa quando motivo TRADED difere de negociacao ativa SALE`() = runTest {
        negotiations.active.value = mapOf("e1" to negotiation("n1", "e1"))
        val vm = viewModel(
            NegotiationViewModel.ARG_AD_ID to "ad-1",
            NegotiationViewModel.ARG_CLOSE_REASON to "TRADED",
        )

        assertThat(vm.state.value.closeReasonMismatch).isTrue()
    }

    @Test
    fun `sucesso com adId sinaliza retorno sem mensagem local`() = runTest {
        negotiations.active.value = mapOf("e1" to negotiation("n1", "e1"))
        val vm = viewModel(
            NegotiationViewModel.ARG_AD_ID to "ad-1",
            NegotiationViewModel.ARG_CLOSE_REASON to "SOLD",
        )

        vm.onCloseSale("120,00", "")
        assertThat(negotiations.closedSales).containsExactly("n1")
        // SPEC 040: a conclusão aguarda a escolha explícita sobre o comprovante.
        assertThat(vm.state.value.offerPending?.negotiationId).isEqualTo("n1")
        assertThat(vm.state.value.finished).isFalse()
        vm.onDeclineReceipt()
        assertThat(vm.state.value.finished).isTrue()
        assertThat(vm.state.value.message).isNull()
    }

    @Test
    fun `sucesso com closeReason TRADED sinaliza retorno a ads`() = runTest {
        negotiations.active.value = mapOf(
            "e1" to negotiation("n1", "e1").copy(type = NegotiationType.TRADE),
        )
        val vm = viewModel(
            NegotiationViewModel.ARG_AD_ID to "ad-1",
            NegotiationViewModel.ARG_CLOSE_REASON to "TRADED",
            NegotiationViewModel.ARG_CLOSE_SOURCE to "ADS",
        )

        vm.onCloseTrade(null, "")

        assertThat(negotiations.closedTrades).containsExactly("n1")
        assertThat(vm.state.value.offerPending?.type).isEqualTo(NegotiationType.TRADE)
        vm.onDeclineReceipt()
        assertThat(vm.state.value.finished).isTrue()
        assertThat(vm.state.value.closeReason).isEqualTo("TRADED")
        assertThat(vm.state.value.message).isNull()
    }

    @Test
    fun `sucesso sem adId mantem mensagem local e nao forca retorno`() = runTest {
        negotiations.active.value = mapOf("e1" to negotiation("n1", "e1"))
        val vm = viewModel()

        vm.onCloseSale("120,00", "")

        assertThat(vm.state.value.offerPending).isNotNull()
        assertThat(vm.state.value.finished).isFalse()
        assertThat(vm.state.value.message).isNull()
        vm.onDeclineReceipt()
        assertThat(vm.state.value.finished).isFalse()
        assertThat(vm.state.value.message).isNotNull()
    }

    @Test
    fun `escolher emitir abre a tela de comprovante sem concluir`() = runTest {
        negotiations.active.value = mapOf("e1" to negotiation("n1", "e1"))
        val vm = viewModel(
            NegotiationViewModel.ARG_AD_ID to "ad-1",
            NegotiationViewModel.ARG_CLOSE_REASON to "SOLD",
        )

        vm.onCloseSale("120,00", "")
        vm.onEmitReceipt()

        assertThat(vm.state.value.offerPending).isNull()
        assertThat(vm.state.value.receiptToOpen).isEqualTo("n1")
        assertThat(vm.state.value.finished).isFalse()
        vm.onReceiptOpened()
        assertThat(vm.state.value.receiptToOpen).isNull()
        vm.onReceiptFlowClosed()
        assertThat(vm.state.value.finished).isTrue()
        assertThat(vm.state.value.message).isNull()
    }

    @Test
    fun `cancelar e voltar nao gravam`() = runTest {
        negotiations.active.value = mapOf("e1" to negotiation("n1", "e1"))
        val vm = viewModel(
            NegotiationViewModel.ARG_AD_ID to "ad-1",
            NegotiationViewModel.ARG_CLOSE_REASON to "SOLD",
        )

        vm.onCancel("n1")

        assertThat(negotiations.closedSales).isEmpty()
        assertThat(negotiations.closedTrades).isEmpty()
        assertThat(vm.state.value.finished).isFalse()
    }

    @Test
    fun `sem argumentos o comportamento atual permanece`() = runTest {
        val vm = viewModel()

        assertThat(vm.state.value.closeAdId).isNull()
        assertThat(vm.state.value.closeReason).isNull()
        assertThat(vm.state.value.type).isEqualTo(NegotiationType.SALE)
    }

    private class RecordingNegotiations : NegotiationRepository {
        val active = MutableStateFlow<Map<String, Negotiation>>(emptyMap())
        val opened = mutableListOf<NewNegotiation>()
        val closedSales = mutableListOf<String>()
        val closedTrades = mutableListOf<String>()

        override fun observeByExemplar(exemplarId: String): Flow<List<Negotiation>> =
            active.map { map -> listOfNotNull(map[exemplarId]) }

        override fun observeActiveByVariant(variantId: String): Flow<Map<String, Negotiation>> =
            active

        override fun observeEventsForExemplar(exemplarId: String): Flow<List<NegotiationEvent>> =
            MutableStateFlow(emptyList())

        override suspend fun open(draft: NewNegotiation): DomainResult<Negotiation> {
            opened += draft
            return Result.failure(DomainError.NotFound)
        }

        override suspend fun closeSale(
            negotiationId: String,
            amount: br.com.diecastcollector.domain.model.MoneyCents,
            date: br.com.diecastcollector.domain.model.IsoDate?,
            counterparty: String?,
        ): DomainResult<Unit> {
            closedSales += negotiationId
            return Result.success(Unit)
        }

        override suspend fun closeTrade(
            negotiationId: String,
            receivedExemplarId: String?,
            note: String?,
        ): DomainResult<Unit> {
            closedTrades += negotiationId
            return Result.success(Unit)
        }

        override suspend fun cancel(negotiationId: String): DomainResult<Unit> =
            Result.success(Unit)
    }
}

private class FakeVariantsAdClose : br.com.diecastcollector.domain.repository.VariantRepository {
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
