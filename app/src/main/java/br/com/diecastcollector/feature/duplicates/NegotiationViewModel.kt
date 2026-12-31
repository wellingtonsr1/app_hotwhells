package br.com.diecastcollector.feature.duplicates

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import br.com.diecastcollector.R
import br.com.diecastcollector.domain.model.DuplicateAvailability
import br.com.diecastcollector.domain.model.Exemplar
import br.com.diecastcollector.domain.model.IsoDate
import br.com.diecastcollector.domain.model.MoneyCents
import br.com.diecastcollector.domain.model.Negotiation
import br.com.diecastcollector.domain.model.NegotiationEvent
import br.com.diecastcollector.domain.model.NegotiationStatus
import br.com.diecastcollector.domain.model.NegotiationType
import br.com.diecastcollector.domain.model.ReceiptSummary
import br.com.diecastcollector.domain.repository.DuplicateRepository
import br.com.diecastcollector.domain.repository.ReceiptRepository
import br.com.diecastcollector.domain.repository.ExemplarRepository
import br.com.diecastcollector.domain.repository.NegotiationRepository
import br.com.diecastcollector.domain.repository.NewNegotiation
import br.com.diecastcollector.domain.repository.VariantRepository
import br.com.diecastcollector.domain.usecase.CloseSaleUseCase
import br.com.diecastcollector.domain.usecase.CloseTradeUseCase
import br.com.diecastcollector.ui.UiMessage
import br.com.diecastcollector.ui.toUiMessage
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.Clock
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Negociação concluída aguardando a escolha explícita sobre o comprovante (SPEC 040). */
public data class ReceiptOfferPending(
    val negotiationId: String,
    val type: NegotiationType,
    val fromAd: Boolean,
)

public data class NegotiationUiState(
    val internalCode: String? = null,
    val title: String = "",
    val today: String = "",
    val negotiations: List<Negotiation> = emptyList(),
    val events: List<NegotiationEvent> = emptyList(),
    val ownedExemplars: List<Exemplar> = emptyList(),
    val loading: Boolean = true,
    val working: Boolean = false,
    val type: NegotiationType = NegotiationType.SALE,
    val counterparty: String = "",
    val channel: String = "",
    val amountText: String = "",
    val notes: String = "",
    val reserve: Boolean = true,
    val message: UiMessage? = null,
    val closeAdId: String? = null,
    val closeReason: String? = null,
    val finished: Boolean = false,
    val offerPending: ReceiptOfferPending? = null,
    val receiptToOpen: String? = null,
    val receiptSummaries: Map<String, ReceiptSummary> = emptyMap(),
) {
    public val active: Negotiation? = negotiations.firstOrNull {
        it.status == NegotiationStatus.OPEN || it.status == NegotiationStatus.RESERVED
    }

    /** P-002: aviso quando o motivo escolhido difere do tipo da negociação ativa reaproveitada. */
    public val closeReasonMismatch: Boolean
        get() {
            val current = active ?: return false
            return when (closeReason) {
                "SOLD" -> current.type != NegotiationType.SALE
                "TRADED" -> current.type != NegotiationType.TRADE
                else -> false
            }
        }
}

/**
 * Negociação de um exemplar (US7, FR-068–FR-073).
 *
 * A tela abre a negociação, conclui venda/troca e cancela. O histórico vem de outra
 * consulta e não depende do estado ativo: concluir ou cancelar não apaga nada.
 */
@HiltViewModel
public class NegotiationViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val negotiations: NegotiationRepository,
    private val duplicates: DuplicateRepository,
    exemplarRepository: ExemplarRepository,
    variantRepository: VariantRepository,
    private val closeSale: CloseSaleUseCase,
    private val closeTrade: CloseTradeUseCase,
    clock: Clock,
    private val receipts: ReceiptRepository? = null,
) : ViewModel() {

    private val exemplarId: String =
        savedStateHandle.get<String>(ARG_EXEMPLAR_ID).orEmpty()
    private val adId: String? =
        savedStateHandle.get<String>(ARG_AD_ID)?.takeIf { it.isNotBlank() }
    private val closeReason: String? =
        savedStateHandle.get<String>(ARG_CLOSE_REASON)?.takeIf { it.isNotBlank() }

    private val _state = MutableStateFlow(
        NegotiationUiState(
            today = IsoDate.today(clock).formatPtBr(),
            closeAdId = adId,
            closeReason = closeReason,
        ),
    )
    public val state: StateFlow<NegotiationUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            preselectType()
        }
        viewModelScope.launch {
            val exemplar = exemplarRepository.findById(exemplarId)
            _state.update {
                it.copy(internalCode = exemplar?.internalCode, loading = exemplar == null)
            }
            val variantId = exemplar?.variantId ?: return@launch
            variantRepository.observeSummaries().collect { summaries ->
                val summary = summaries.firstOrNull { it.variantId == variantId } ?: return@collect
                _state.update { current ->
                    current.copy(
                        title = listOfNotNull(
                            summary.manufacturerName,
                            summary.modelName,
                            summary.colorName,
                        ).joinToString(" · "),
                    )
                }
            }
        }
        viewModelScope.launch {
            exemplarRepository.observeOwned().collect { owned ->
                _state.update {
                    it.copy(ownedExemplars = owned.filter { item -> item.id != exemplarId })
                }
            }
        }
        viewModelScope.launch {
            negotiations.observeByExemplar(exemplarId).collect { list ->
                _state.update { it.copy(negotiations = list) }
            }
        }
        viewModelScope.launch {
            negotiations.observeEventsForExemplar(exemplarId).collect { list ->
                _state.update { it.copy(events = list) }
            }
        }
        viewModelScope.launch {
            receipts?.observeReceiptForExemplar(exemplarId)?.collect { list ->
                _state.update { current ->
                    current.copy(receiptSummaries = list.associateBy { it.negotiationId })
                }
            }
        }
    }

    /**
     * Tipo inicial pela oferta salva (T518, FR-514).
     *
     * `SALE` e `TRADE` explícitos mandam; **Troca e venda**, **Indisponível** e ausência de
     * oferta continuam em **Venda**, que é o caminho mais comum. Com negociação ativa nada
     * muda: o tipo não é oferecido de novo e a tela mostra o estado ativo.
     */
    private suspend fun preselectType() {
        val hasNegotiation = negotiations.observeByExemplar(exemplarId).first().any {
            it.status == NegotiationStatus.OPEN || it.status == NegotiationStatus.RESERVED
        }
        if (hasNegotiation) return
        val availability = duplicates.offerFor(exemplarId)?.availability
        val type = when (closeReason) {
            "TRADED" -> NegotiationType.TRADE
            "SOLD" -> NegotiationType.SALE
            else -> if (availability == DuplicateAvailability.TRADE) {
                NegotiationType.TRADE
            } else {
                NegotiationType.SALE
            }
        }
        _state.update { current -> if (current.active != null) current else current.copy(type = type) }
    }

    public fun onTypeChange(type: NegotiationType) = _state.update { it.copy(type = type) }

    public fun onCounterpartyChange(value: String) = _state.update {
        it.copy(counterparty = value)
    }

    public fun onChannelChange(value: String) = _state.update { it.copy(channel = value) }

    public fun onAmountChange(value: String) = _state.update { it.copy(amountText = value) }

    public fun onNotesChange(value: String) = _state.update { it.copy(notes = value) }

    public fun onReserveChange(value: Boolean) = _state.update { it.copy(reserve = value) }

    public fun onMessageShown() = _state.update { it.copy(message = null) }

    public fun onOpen() {
        val current = _state.value
        if (current.working || current.active != null) return
        val amount = if (current.amountText.isBlank()) {
            null
        } else {
            MoneyCents.parsePtBrOrNull(current.amountText)
                ?: return _state.update {
                    it.copy(message = UiMessage(R.string.error_invalid_money))
                }
        }

        runOperation(
            onSuccess = {
                _state.update {
                    it.copy(
                        counterparty = "",
                        channel = "",
                        amountText = "",
                        notes = "",
                        message = UiMessage(R.string.negotiation_opened),
                    )
                }
            },
        ) {
            negotiations.open(
                NewNegotiation(
                    exemplarId = exemplarId,
                    type = current.type,
                    counterparty = current.counterparty,
                    channel = current.channel,
                    amount = amount,
                    notes = current.notes,
                    reserve = current.reserve,
                ),
            ).map { Unit }
        }
    }

    public fun onCloseSale(amountText: String, dateText: String) {
        val active = _state.value.active ?: return
        val amount = MoneyCents.parsePtBrOrNull(amountText)
            ?: return _state.update {
                it.copy(message = UiMessage(R.string.negotiation_value_required))
            }
        val date = if (dateText.isBlank()) {
            null
        } else {
            IsoDate.parsePtBrOrNull(dateText)
                ?: return _state.update {
                    it.copy(message = UiMessage(R.string.error_invalid_date))
                }
        }

        val negotiationId = active.id
        runOperation(
            onSuccess = {
                // Oferta de comprovante só depois da persistência; conclusão depende da escolha.
                _state.update {
                    it.copy(
                        offerPending = ReceiptOfferPending(
                            negotiationId = negotiationId,
                            type = NegotiationType.SALE,
                            fromAd = it.closeAdId != null,
                        ),
                    )
                }
            },
        ) {
            closeSale.close(negotiationId, amount, date).map { Unit }
        }
    }

    public fun onCloseTrade(receivedExemplarId: String?, note: String) {
        val active = _state.value.active ?: return
        val negotiationId = active.id
        runOperation(
            onSuccess = {
                _state.update {
                    it.copy(
                        offerPending = ReceiptOfferPending(
                            negotiationId = negotiationId,
                            type = NegotiationType.TRADE,
                            fromAd = it.closeAdId != null,
                        ),
                    )
                }
            },
        ) {
            closeTrade.close(negotiationId, receivedExemplarId, note).map { Unit }
        }
    }

    /** **Emitir comprovante**: abre `receipts/{negotiationId}` sem criar registro. */
    public fun onEmitReceipt() {
        val pending = _state.value.offerPending ?: return
        _state.update { it.copy(offerPending = null, receiptToOpen = pending.negotiationId) }
    }

    public fun onReceiptOpened() {
        _state.update { it.copy(receiptToOpen = null) }
    }

    /** **Concluir sem comprovante**: segue o caminho atual sem criar comprovante. */
    public fun onDeclineReceipt() {
        val pending = _state.value.offerPending ?: return
        _state.update { current ->
            if (pending.fromAd || current.closeAdId != null) {
                current.copy(offerPending = null, finished = true)
            } else {
                current.copy(
                    offerPending = null,
                    message = UiMessage(
                        if (pending.type == NegotiationType.SALE) {
                            R.string.negotiation_sale_closed
                        } else {
                            R.string.negotiation_trade_closed
                        },
                    ),
                )
            }
        }
    }

    /** Retorno da tela de comprovante: no fluxo de anúncio, volta a Meus anúncios. */
    public fun onReceiptFlowClosed() {
        _state.update { current ->
            if (current.closeAdId != null) {
                current.copy(finished = true)
            } else {
                current.copy(message = UiMessage(R.string.negotiation_receipt_closed))
            }
        }
    }

    public fun onCancel(negotiationId: String) {
        runOperation(
            onSuccess = {
                _state.update { it.copy(message = UiMessage(R.string.negotiation_cancelled)) }
            },
        ) {
            negotiations.cancel(negotiationId).map { Unit }
        }
    }

    /** Executa uma operação com o indicador de trabalho e a mensagem de erro padronizados. */
    private fun runOperation(
        onSuccess: () -> Unit,
        operation: suspend () -> Result<Unit>,
    ) {
        if (_state.value.working) return
        _state.update { it.copy(working = true) }
        viewModelScope.launch {
            operation().fold(
                onSuccess = {
                    _state.update { it.copy(working = false) }
                    onSuccess()
                },
                onFailure = { error ->
                    _state.update {
                        it.copy(
                            working = false,
                            message = error.toUiMessage(),
                        )
                    }
                },
            )
        }
    }

    public companion object {
        public const val ARG_EXEMPLAR_ID: String = "exemplarId"
        public const val ARG_AD_ID: String = "adId"
        public const val ARG_CLOSE_REASON: String = "closeReason"
        public const val ARG_CLOSE_SOURCE: String = "closeSource"
    }
}
