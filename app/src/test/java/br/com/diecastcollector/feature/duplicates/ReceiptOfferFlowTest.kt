package br.com.diecastcollector.feature.duplicates

import androidx.lifecycle.SavedStateHandle
import br.com.diecastcollector.domain.model.Negotiation
import br.com.diecastcollector.domain.model.NegotiationStatus
import br.com.diecastcollector.domain.model.NegotiationType
import br.com.diecastcollector.domain.repository.NegotiationRepository
import br.com.diecastcollector.domain.usecase.CloseSaleUseCase
import br.com.diecastcollector.domain.usecase.CloseTradeUseCase
import br.com.diecastcollector.feature.catalog.FakeDuplicates
import br.com.diecastcollector.feature.catalog.FakeExemplarCatalog
import br.com.diecastcollector.feature.catalog.NOW
import br.com.diecastcollector.feature.catalog.negotiation
import br.com.diecastcollector.feature.catalog.ownedExemplar
import br.com.diecastcollector.feature.receipts.FakeReceiptRepository
import com.google.common.truth.Truth.assertThat
import java.time.Clock
import java.time.ZoneOffset
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.flow.map
import org.junit.After
import org.junit.Before
import org.junit.Test

/**
 * T026 — oferta de comprovante após concluir (SPEC 040, CT-701/CT-702).
 *
 * Recusar não cria registro; aceitar só abre a pré-visualização; fechar a pré-visualização
 * retoma a conclusão no fluxo de origem sem emitir automaticamente.
 */
@OptIn(ExperimentalCoroutinesApi::class)
public class ReceiptOfferFlowTest {

    private val dispatcher = UnconfinedTestDispatcher()
    private val clock: Clock = Clock.fixed(NOW, ZoneOffset.UTC)
    private val duplicates = FakeDuplicates()
    private val negotiations = OfferRecordingNegotiations()
    private val exemplars = FakeExemplarCatalog()
    private val receipts = FakeReceiptRepository()

    @Before
    public fun setUp() {
        Dispatchers.setMain(dispatcher)
        exemplars.exemplars.value = listOf(ownedExemplar("e1"))
        negotiations.active.value = mapOf("e1" to negotiation("n1", "e1"))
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
        variantRepository = OfferVariants(),
        closeSale = CloseSaleUseCase(negotiations),
        closeTrade = CloseTradeUseCase(negotiations),
        clock = clock,
        receipts = receipts,
    )

    @Test
    public fun `concluir venda mostra oferta e nao emite comprovante`(): Unit = runTest {
        val vm = viewModel()

        vm.onCloseSale("120,00", "")

        assertThat(vm.state.value.offerPending?.negotiationId).isEqualTo("n1")
        assertThat(receipts.emitRequests).isEmpty()
        assertThat(vm.state.value.finished).isFalse()
        assertThat(vm.state.value.message).isNull()
    }

    @Test
    public fun `recusar oferta conclui sem criar comprovante`(): Unit = runTest {
        val vm = viewModel()
        vm.onCloseSale("120,00", "")

        vm.onDeclineReceipt()

        assertThat(vm.state.value.offerPending).isNull()
        assertThat(vm.state.value.receiptToOpen).isNull()
        assertThat(receipts.emitRequests).isEmpty()
        assertThat(vm.state.value.finished).isFalse()
        assertThat(vm.state.value.message).isNotNull()
    }

    @Test
    public fun `aceitar oferta abre previa sem emitir e voltar retoma conclusao`(): Unit = runTest {
        val vm = viewModel()
        vm.onCloseSale("120,00", "")

        vm.onEmitReceipt()

        assertThat(vm.state.value.receiptToOpen).isEqualTo("n1")
        assertThat(vm.state.value.offerPending).isNull()
        assertThat(receipts.emitRequests).isEmpty()
        assertThat(vm.state.value.finished).isFalse()

        vm.onReceiptOpened()
        assertThat(vm.state.value.receiptToOpen).isNull()
        vm.onReceiptFlowClosed()
        assertThat(vm.state.value.message).isNotNull()
        assertThat(receipts.emitRequests).isEmpty()
    }

    @Test
    public fun `concluir troca tambem mostra oferta com tipo troca`(): Unit = runTest {
        negotiations.active.value = mapOf(
            "e1" to negotiation("n1", "e1").copy(type = NegotiationType.TRADE),
        )
        val vm = viewModel()

        vm.onCloseTrade(null, "")

        assertThat(vm.state.value.offerPending?.type).isEqualTo(NegotiationType.TRADE)
        assertThat(receipts.emitRequests).isEmpty()
    }
}

internal class OfferRecordingNegotiations : NegotiationRepository {
    val active = kotlinx.coroutines.flow.MutableStateFlow<Map<String, Negotiation>>(emptyMap())
    val opened = mutableListOf<br.com.diecastcollector.domain.repository.NewNegotiation>()
    val closedSales = mutableListOf<String>()
    val closedTrades = mutableListOf<String>()

    override fun observeByExemplar(exemplarId: String) =
        active.map { map -> listOfNotNull(map[exemplarId]) }

    override fun observeActiveByVariant(variantId: String) = active

    override fun observeEventsForExemplar(exemplarId: String) =
        kotlinx.coroutines.flow.MutableStateFlow<List<br.com.diecastcollector.domain.model.NegotiationEvent>>(emptyList())

    override suspend fun open(draft: br.com.diecastcollector.domain.repository.NewNegotiation) =
        Result.failure<br.com.diecastcollector.domain.model.Negotiation>(br.com.diecastcollector.domain.error.DomainError.NotFound)

    override suspend fun closeSale(
        negotiationId: String,
        amount: br.com.diecastcollector.domain.model.MoneyCents,
        date: br.com.diecastcollector.domain.model.IsoDate?,
        counterparty: String?,
    ) = Result.success<Unit>(Unit).also { closedSales += negotiationId }

    override suspend fun closeTrade(negotiationId: String, receivedExemplarId: String?, note: String?) =
        Result.success<Unit>(Unit).also { closedTrades += negotiationId }

    override suspend fun cancel(negotiationId: String) = Result.success<Unit>(Unit)
}

internal class OfferVariants : br.com.diecastcollector.domain.repository.VariantRepository {
    override fun observeSummaries() = kotlinx.coroutines.flow.MutableStateFlow<List<br.com.diecastcollector.domain.model.VariantSummary>>(emptyList())
    override fun observeSummariesByModel(modelId: String) = kotlinx.coroutines.flow.MutableStateFlow<List<br.com.diecastcollector.domain.model.VariantSummary>>(emptyList())
    override fun observeByModel(modelId: String) = kotlinx.coroutines.flow.MutableStateFlow<List<br.com.diecastcollector.domain.model.Variant>>(emptyList())
    override suspend fun findById(id: String): br.com.diecastcollector.domain.model.Variant? = null
    override suspend fun findActiveByFingerprint(fingerprint: String): br.com.diecastcollector.domain.model.Variant? = null
    override suspend fun create(variant: br.com.diecastcollector.domain.model.Variant) = Result.failure<br.com.diecastcollector.domain.model.Variant>(br.com.diecastcollector.domain.error.DomainError.NotFound)
    override suspend fun update(variant: br.com.diecastcollector.domain.model.Variant) = Result.failure<br.com.diecastcollector.domain.model.Variant>(br.com.diecastcollector.domain.error.DomainError.NotFound)
    override suspend fun archive(id: String) = Result.failure<Unit>(br.com.diecastcollector.domain.error.DomainError.NotFound)
    override suspend fun mergeVariants(targetId: String, absorbedId: String) = Result.failure<Unit>(br.com.diecastcollector.domain.error.DomainError.NotFound)
}
