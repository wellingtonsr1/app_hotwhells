package br.com.diecastcollector.feature.ads

import android.content.Context
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import br.com.diecastcollector.R
import br.com.diecastcollector.data.ads.AdsContentMapper
import br.com.diecastcollector.data.ads.AdsRenderer
import br.com.diecastcollector.domain.error.DomainError
import br.com.diecastcollector.domain.model.AdAvailableExemplar
import br.com.diecastcollector.domain.model.AdDraft
import br.com.diecastcollector.domain.model.AdDraftItem
import br.com.diecastcollector.domain.model.AdFile
import br.com.diecastcollector.domain.model.AdPaymentCondition
import br.com.diecastcollector.domain.model.AdPaymentMethod
import br.com.diecastcollector.domain.model.AdPreferences
import br.com.diecastcollector.domain.model.AdValidationError
import br.com.diecastcollector.domain.model.AdPriceMode
import br.com.diecastcollector.domain.model.AdsFormat
import br.com.diecastcollector.domain.model.AdsTemplate
import br.com.diecastcollector.domain.model.Advertisement
import br.com.diecastcollector.domain.model.AdvertisementItem
import br.com.diecastcollector.domain.model.AdvertisementKind
import br.com.diecastcollector.domain.model.AdvertisementStatus
import br.com.diecastcollector.domain.model.DuplicateAvailability
import br.com.diecastcollector.domain.repository.AdvertisementRepository
import br.com.diecastcollector.domain.usecase.AdvertisementRules
import br.com.diecastcollector.ui.UiMessage
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.time.Clock
import java.time.Instant
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

public data class AdEditorUiState(
    val loading: Boolean = true,
    val adId: String? = null,
    val existing: Advertisement? = null,
    val kind: AdvertisementKind = AdvertisementKind.INDIVIDUAL,
    val draft: AdDraft = AdDraft(),
    val step: Int = 0,
    val errors: Set<AdValidationError> = emptySet(),
    val exemplar: AdAvailableExemplar? = null,
    val availableExemplars: List<AdAvailableExemplar> = emptyList(),
    val previewBytes: ByteArray? = null,
    val previewing: Boolean = false,
    val busy: Boolean = false,
    val message: UiMessage? = null,
    val error: UiMessage? = null,
    val shareEvent: AdFile? = null,
    val saved: Boolean = false,
    val finished: Boolean = false,
    val noPhotoWarning: Boolean = false,
    val preferencesOpen: Boolean = false,
    val unavailable: Boolean = false,
    /** Há alterações desde a última gravação (P-12). */
    val dirty: Boolean = false,
    /** O usuário tentou avançar/gravar: mostra os erros agora (P-10). */
    val validationShown: Boolean = false,
    /** Erros da etapa atual, exibidos junto aos campos (P-10). */
    val stepErrors: Set<AdValidationError> = emptySet(),
    /** Aviso de disponibilidade alterada antes de gerar (FR-004 / P-27); nulo quando nada mudou. */
    val availabilityNotice: AdAvailabilityNotice? = null,
)

/** Exemplares do rascunho que deixaram de estar disponíveis na conferência de geração (P-27). */
public data class AdAvailabilityNotice(
    val kind: AdvertisementKind,
    val unavailableIds: List<String>,
    val unavailableNames: List<String>,
    val remainingItems: Int,
    val canContinueWithout: Boolean,
    val share: Boolean,
)

/**
 * Estado e geração do anúncio (spec 038, US1–US6).
 *
 * Nunca escreve no acervo: só grava anúncio (em «Salvar»/«Compartilhar»), preferências
 * e arquivos temporários em `cacheDir/anuncios`. O anúncio só é persistido ao tocar em
 * «Salvar» ou «Compartilhar» a arte (FR-035A).
 */
@HiltViewModel
public class AdEditorViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val repository: AdvertisementRepository,
    private val renderer: AdsRenderer,
    private val clock: Clock,
    @ApplicationContext private val context: Context,
) : ViewModel() {

    private val requestedAdId: String? = savedStateHandle.get<String>("adId")?.takeIf { it.isNotBlank() }
    private val requestedExemplarId: String? =
        savedStateHandle.get<String>("exemplarId")?.takeIf { it.isNotBlank() }
    private val requestedKind: AdvertisementKind =
        runCatching { AdvertisementKind.valueOf(savedStateHandle.get<String>("kind").orEmpty()) }
            .getOrDefault(AdvertisementKind.INDIVIDUAL)
    private val requestedExemplarIds: List<String> =
        savedStateHandle.get<String>("exemplarIds").orEmpty()
            .split(",")
            .map { it.trim() }
            .filter { it.isNotEmpty() }

    private val savedState: SavedStateHandle = savedStateHandle
    private val restoredDraft: AdDraft? = savedStateHandle.get<Any?>("draft") as? AdDraft
    private val restoredStep: Int = savedStateHandle.get<Int>("step") ?: 0

    private val _state = MutableStateFlow(AdEditorUiState())
    public val state: StateFlow<AdEditorUiState> = _state.asStateFlow()

    private var previewJob: Job? = null
    private var lastFailedShare: Boolean = false

    private val adsDir: File get() = File(context.cacheDir, "anuncios")

    init {
        cleanCache()
        viewModelScope.launch {
            repository.observeAvailableExemplars().collect { list ->
                val fresh = list.associate { it.exemplarId to it.availability }
                var changed = false
                _state.update { current ->
                    val items = current.draft.items.map { item ->
                        val availability = fresh[item.exemplarId]
                        if (availability != null && availability != item.availability) {
                            changed = true
                            item.copy(availability = availability)
                        } else {
                            item
                        }
                    }
                    if (!changed) {
                        current.copy(availableExemplars = list)
                    } else {
                        val draft = current.draft.copy(items = items)
                        val errors = AdvertisementRules.validate(draft)
                        current.copy(
                            availableExemplars = list,
                            draft = draft,
                            errors = errors,
                            stepErrors = if (current.validationShown) {
                                errors.intersect(errorsForStep(current.step))
                            } else {
                                emptySet()
                            },
                        ).also { persist(draft, current.step) }
                    }
                }
                if (changed) schedulePreview()
            }
        }
        if (restoredDraft != null) {
            restore(restoredDraft, restoredStep)
        } else {
            load()
        }
    }

    /** Restaura o rascunho salvo no `SavedStateHandle` após recriação da tela (P-13). */
    private fun restore(draft: AdDraft, step: Int) {
        _state.update {
            it.copy(
                loading = false,
                adId = requestedAdId,
                kind = draft.kind,
                draft = draft,
                step = step.coerceIn(0, 3),
                dirty = true,
            )
        }
        viewModelScope.launch {
            try {
                var exemplar: AdAvailableExemplar? = null
                when {
                    requestedAdId != null -> {
                        val ad = withContext(Dispatchers.IO) { repository.getById(requestedAdId) }
                        if (ad == null) {
                            _state.update {
                                it.copy(error = UiMessage(R.string.ad_error_load), dirty = false)
                            }
                            return@launch
                        }
                        val exemplars = withContext(Dispatchers.IO) {
                            ad.items.mapNotNull { item ->
                                repository.getExemplar(item.exemplarId)?.let { item.exemplarId to it }
                            }.toMap()
                        }
                        exemplar = ad.items.firstOrNull()?.let { item -> exemplars[item.exemplarId] }
                        _state.update { it.copy(existing = ad, exemplar = exemplar) }
                    }
                    requestedExemplarId != null -> {
                        val available = withContext(Dispatchers.IO) {
                            repository.getAvailableExemplars(listOf(requestedExemplarId))
                        }
                        exemplar = available.firstOrNull()
                        _state.update { current ->
                            current.copy(
                                exemplar = exemplar,
                                availableExemplars = chooseAvailable(current.availableExemplars, available),
                            )
                        }
                    }
                }
                updateErrors()
                if (step == 3) schedulePreview(immediate = true)
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (error: Exception) {
                _state.update {
                    it.copy(error = UiMessage(R.string.ad_error_load))
                }
            }
        }
    }

    private fun load() {
        viewModelScope.launch {
            try {
                if (requestedAdId != null) {
                    val ad = withContext(Dispatchers.IO) { repository.getById(requestedAdId) }
                    if (ad == null) {
                        _state.update {
                            it.copy(loading = false, error = UiMessage(R.string.ad_error_load))
                        }
                        return@launch
                    }
                    val exemplars = withContext(Dispatchers.IO) {
                        ad.items.mapNotNull { item ->
                            repository.getExemplar(item.exemplarId)?.let { item.exemplarId to it }
                        }.toMap()
                    }
                    _state.update {
                        it.copy(
                            loading = false,
                            adId = ad.id,
                            existing = ad,
                            kind = ad.kind,
                            draft = ad.toDraft(
                                exemplars.mapValues { (_, exemplar) -> exemplar.availability },
                            ),
                            exemplar = ad.items.firstOrNull()?.let { item -> exemplars[item.exemplarId] },
                        )
                    }
                    schedulePreview()
                    return@launch
                }
                val prefs = withContext(Dispatchers.IO) { repository.loadPreferences() }
                when {
                    requestedExemplarIds.isNotEmpty() -> {
                        val available = withContext(Dispatchers.IO) {
                            repository.getAvailableExemplars(requestedExemplarIds)
                        }
                        if (available.size < AdvertisementRules.MIN_BATCH_ITEMS) {
                            _state.update {
                                it.copy(loading = false, unavailable = true)
                            }
                            return@launch
                        }
                        val draft = AdvertisementRules.applyPreferences(
                            draftForBatch(available),
                            prefs,
                        )
                        _state.update {
                            it.copy(
                                loading = false,
                                kind = AdvertisementKind.BATCH,
                                draft = draft,
                                availableExemplars = chooseAvailable(it.availableExemplars, available),
                            )
                        }
                    }
                    requestedExemplarId != null -> {
                        val available = withContext(Dispatchers.IO) {
                            repository.getAvailableExemplars(listOf(requestedExemplarId))
                        }
                        val exemplar = available.firstOrNull()
                        if (exemplar == null) {
                            _state.update { it.copy(loading = false, unavailable = true) }
                            return@launch
                        }
                        val draft = AdvertisementRules.applyPreferences(
                            draftForIndividual(exemplar),
                            prefs,
                        )
                        _state.update {
                            it.copy(
                                loading = false,
                                kind = AdvertisementKind.INDIVIDUAL,
                                draft = draft,
                                exemplar = exemplar,
                                availableExemplars = chooseAvailable(it.availableExemplars, listOf(exemplar)),
                                noPhotoWarning = exemplar.photos.isEmpty(),
                            )
                        }
                    }
                    else -> {
                        val available = emptyList<AdAvailableExemplar>()
                        _state.update {
                            it.copy(
                                loading = false,
                                kind = requestedKind,
                                draft = AdvertisementRules.applyPreferences(
                                    draftForEmpty(requestedKind),
                                    prefs,
                                ),
                                availableExemplars = chooseAvailable(it.availableExemplars, available),
                            )
                        }
                    }
                }
                updateErrors()
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (error: Exception) {
                _state.update {
                    it.copy(loading = false, error = UiMessage(R.string.ad_error_load))
                }
            }
        }
    }

    private fun chooseAvailable(
        current: List<AdAvailableExemplar>,
        requested: List<AdAvailableExemplar>,
    ): List<AdAvailableExemplar> {
        if (current.isNotEmpty()) return current
        return requested
    }

    private fun draftForIndividual(exemplar: AdAvailableExemplar): AdDraft = AdDraft(
        kind = AdvertisementKind.INDIVIDUAL,
        template = AdsTemplate.SPORT,
        format = AdsFormat.VERTICAL,
        priceMode = null,
        items = listOf(
            AdDraftItem(
                exemplarId = exemplar.exemplarId,
                photoId = exemplar.defaultPhoto()?.photoId,
                sortOrder = 0,
                availability = exemplar.availability,
            ),
        ),
    )

    private fun draftForBatch(exemplars: List<AdAvailableExemplar>): AdDraft = AdDraft(
        kind = AdvertisementKind.BATCH,
        template = AdsTemplate.BATCH,
        format = AdsFormat.VERTICAL,
        items = exemplars.mapIndexed { index, exemplar ->
            AdDraftItem(
                exemplarId = exemplar.exemplarId,
                photoId = exemplar.defaultPhoto()?.photoId,
                sortOrder = index,
                availability = exemplar.availability,
            )
        },
    )

    private fun draftForEmpty(kind: AdvertisementKind): AdDraft = AdDraft(
        kind = kind,
        template = if (kind == AdvertisementKind.BATCH) AdsTemplate.BATCH else AdsTemplate.SPORT,
        format = AdsFormat.VERTICAL,
    )

    public fun updateDraft(transform: (AdDraft) -> AdDraft) {
        _state.update { current ->
            val updated = transform(current.draft).let { draft ->
                if (draft.kind == AdvertisementKind.BATCH) {
                    draft.copy(template = AdsTemplate.BATCH)
                } else if (draft.template == AdsTemplate.BATCH) {
                    draft.copy(template = AdsTemplate.SPORT)
                } else {
                    draft
                }
            }
            val errors = AdvertisementRules.validate(updated)
            current.copy(
                draft = updated,
                errors = errors,
                dirty = true,
                stepErrors = if (current.validationShown) {
                    errors.intersect(errorsForStep(current.step))
                } else {
                    emptySet()
                },
            ).also { persist(updated, it.step) }
        }
        schedulePreview()
    }

    public fun setStep(step: Int) {
        if (step !in 0..3) return
        if (step > _state.value.step) {
            if (!canAdvanceFrom(_state.value.step)) {
                // Erros junto aos campos em vez de Snackbar sobre os botões (P-10).
                _state.update { current ->
                    current.copy(
                        validationShown = true,
                        stepErrors = AdvertisementRules.validate(current.draft)
                            .intersect(errorsForStep(current.step)),
                    )
                }
                return
            }
        }
        _state.update { current ->
            current.copy(
                step = step,
                message = null,
                validationShown = false,
                stepErrors = emptySet(),
            ).also { persist(it.draft, step) }
        }
        if (step == 3) schedulePreview(immediate = true)
    }

    /** Guarda rascunho e etapa para sobreviver à recriação da tela (P-13). */
    private fun persist(draft: AdDraft, step: Int) {
        savedState["draft"] = draft
        savedState["step"] = step
    }

    public fun nextStep() = setStep((_state.value.step + 1).coerceAtMost(3))

    public fun backStep() = setStep((_state.value.step - 1).coerceAtLeast(0))

    private fun canAdvanceFrom(step: Int): Boolean {
        val errors = AdvertisementRules.validate(_state.value.draft)
        return errors.none { it in errorsForStep(step) }
    }

    private fun errorsForStep(step: Int): Set<AdValidationError> = when (step) {
        0 -> setOf(
            AdValidationError.ITEMS_INVALID,
            AdValidationError.BATCH_MIN_ITEMS,
            AdValidationError.TEMPLATE_INVALID,
        )
        1 -> setOf(
            AdValidationError.PRICE_REQUIRED,
            AdValidationError.PRICE_INVALID,
            AdValidationError.PRICE_MODE_REQUIRED,
            AdValidationError.BATCH_PRICE_REQUIRED,
            AdValidationError.BATCH_PRICE_INVALID,
            AdValidationError.ITEM_PRICE_INVALID,
            AdValidationError.ITEM_QUANTITY_INVALID,
            AdValidationError.PAYMENT_REQUIRED,
            AdValidationError.PAYMENT_OTHER_REQUIRED,
            AdValidationError.PAYMENT_OTHER_TOO_LONG,
            AdValidationError.PAYMENT_CONDITION_REQUIRED,
            AdValidationError.PAYMENT_CONDITION_TOO_LONG,
        )
        2 -> setOf(
            AdValidationError.PICKUP_CITY_REQUIRED,
            AdValidationError.PICKUP_STATE_REQUIRED,
            AdValidationError.PICKUP_TEXT_TOO_LONG,
            AdValidationError.CONTACT_REQUIRED,
            AdValidationError.CONTACT_TOO_LONG,
            AdValidationError.PROMO_TOO_LONG,
        )
        else -> AdValidationError.entries.toSet()
    }

    public fun selectPhoto(exemplarId: String, photoId: String?) {
        updateDraft { draft ->
            draft.copy(
                items = draft.items.map { item ->
                    if (item.exemplarId == exemplarId) item.copy(photoId = photoId) else item
                },
            )
        }
    }

    /**
     * Escolhe o exemplar no anúncio individual aberto sem exemplar (pelo menu «Meus
     * anúncios»). Só aceita exemplares disponíveis: a mesma lista que o lote mostra.
     */
    public fun selectExemplar(exemplarId: String) {
        val current = _state.value
        if (current.kind != AdvertisementKind.INDIVIDUAL) return
        val exemplar = current.availableExemplars.firstOrNull { it.exemplarId == exemplarId } ?: return
        updateDraft { draft ->
            draft.copy(
                items = listOf(
                    AdDraftItem(
                        exemplarId = exemplar.exemplarId,
                        photoId = exemplar.defaultPhoto()?.photoId,
                        sortOrder = 0,
                        availability = exemplar.availability,
                    ),
                ),
            )
        }
        _state.update {
            it.copy(
                exemplar = exemplar,
                noPhotoWarning = exemplar.photos.isEmpty(),
            )
        }
    }

    public fun toggleExemplarSelection(exemplarId: String) {
        val current = _state.value
        if (current.kind != AdvertisementKind.BATCH) return
        val exists = current.draft.items.any { it.exemplarId == exemplarId }
        if (exists) {
            updateDraft { draft ->
                draft.copy(
                    items = draft.items.filterNot { it.exemplarId == exemplarId }
                        .mapIndexed { index, item -> item.copy(sortOrder = index) },
                )
            }
            return
        }
        val exemplar = current.availableExemplars.firstOrNull { it.exemplarId == exemplarId } ?: return
        updateDraft { draft ->
            draft.copy(
                items = draft.items + AdDraftItem(
                    exemplarId = exemplarId,
                    photoId = exemplar.defaultPhoto()?.photoId,
                    sortOrder = draft.items.size,
                    availability = exemplar.availability,
                ),
            )
        }
    }

    public fun acknowledgeNoPhoto() = _state.update { it.copy(noPhotoWarning = false) }

    public fun onPreferencesOpen() = _state.update { it.copy(preferencesOpen = true) }

    public fun onPreferencesClose() = _state.update { it.copy(preferencesOpen = false) }

    public fun saveCurrentPreferences() {
        val draft = _state.value.draft
        val prefs = AdPreferences(
            paymentMethods = draft.paymentMethods,
            paymentOtherText = draft.paymentOtherText.trim().takeIf { it.isNotEmpty() },
            paymentCondition = draft.paymentCondition,
            paymentConditionText = draft.paymentConditionText.trim().takeIf { it.isNotEmpty() },
            pickupPhrase = draft.pickupPhrase,
            pickupCity = draft.pickupCity.trim().takeIf { it.isNotEmpty() },
            pickupState = draft.pickupState.trim().uppercase().takeIf { it.isNotEmpty() },
            pickupNeighborhood = draft.pickupNeighborhood.trim().takeIf { it.isNotEmpty() },
            promoText = draft.promoText.trim().takeIf { it.isNotEmpty() },
            contact = if (draft.contactEnabled) draft.contactText.trim().takeIf { it.isNotEmpty() } else null,
        )
        viewModelScope.launch {
            withContext(Dispatchers.IO) { repository.savePreferences(prefs) }
            _state.update {
                it.copy(preferencesOpen = false, message = UiMessage(R.string.ad_prefs_saved))
            }
        }
    }

    public fun clearPreferences() {
        viewModelScope.launch {
            withContext(Dispatchers.IO) { repository.clearPreferences() }
            _state.update {
                it.copy(preferencesOpen = false, message = UiMessage(R.string.ad_prefs_cleared))
            }
        }
    }

    public fun onSave() = runFinal(share = false)

    public fun onShare() = runFinal(share = true)

    /** Reativa o anúncio atual (CLOSED/WITHDRAWN) a partir do editor (P-006, FR-619). */
    public fun onReactivate() {
        val current = _state.value
        val ad = current.existing ?: return
        if (current.busy) return
        _state.update { it.copy(busy = true, message = null) }
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                repository.updateStatus(ad.id, AdvertisementStatus.AVAILABLE, ad.rowVersion)
            }
            result.fold(
                onSuccess = { updated ->
                    _state.update {
                        it.copy(
                            busy = false,
                            existing = updated,
                            message = UiMessage(R.string.ads_status_updated),
                        )
                    }
                },
                onFailure = { error ->
                    _state.update {
                        it.copy(
                            busy = false,
                            message = reactivationBlockedMessage(error),
                        )
                    }
                },
            )
        }
    }

    public fun onSavePermissionDenied() {
        _state.update {
            it.copy(message = UiMessage(R.string.ad_error_permission))
        }
    }

    public fun retry() {
        val current = _state.value
        if (current.error == null || current.busy) return
        if (current.unavailable) {
            _state.update { it.copy(error = null) }
            load()
        } else {
            runFinal(share = lastFailedShare)
        }
    }

    public fun onPermissionDenied() {
        _state.update { it.copy(message = UiMessage(R.string.ad_error_permission)) }
    }

    public fun onMessageShown() = _state.update { it.copy(message = null) }

    public fun onShareHandled() = _state.update { it.copy(shareEvent = null) }

    /**
     * Descarta o rascunho temporário ao sair pelo X ou pela confirmação «Descartar e sair».
     *
     * Limpa só o estado em memória e o `SavedStateHandle`; anúncios já salvos não são
     * alterados nem apagados.
     */
    public fun discardDraft() {
        previewJob?.cancel()
        savedState.remove<Any?>("draft")
        savedState.remove<Int>("step")
        _state.update { current ->
            current.copy(
                draft = AdDraft(),
                step = 0,
                errors = emptySet(),
                stepErrors = emptySet(),
                validationShown = false,
                previewBytes = null,
                previewing = false,
                busy = false,
                message = null,
                error = null,
                shareEvent = null,
                saved = false,
                finished = false,
                dirty = false,
                availabilityNotice = null,
            )
        }
    }

    /**
     * Cancela o aviso de disponibilidade e volta à seleção (etapa 1), preservando o rascunho
     * e os demais exemplares selecionados (P-27).
     */
    public fun onAvailabilityReturnToSelection() {
        val current = _state.value
        if (current.availabilityNotice == null) return
        _state.update {
            it.copy(
                availabilityNotice = null,
                step = 0,
                message = null,
                validationShown = false,
                stepErrors = emptySet(),
            ).also { updated -> persist(updated.draft, 0) }
        }
    }

    /**
     * Confirma o lote sem os exemplares que ficaram indisponíveis: remove só esses itens e
     * refaz a conferência de disponibilidade antes de gerar (P-27).
     */
    public fun onAvailabilityContinue() {
        val current = _state.value
        val notice = current.availabilityNotice ?: return
        if (current.busy || !notice.canContinueWithout) return
        val updated = AdvertisementRules.withoutUnavailableItems(current.draft, notice.unavailableIds)
        val errors = AdvertisementRules.validate(updated)
        _state.update { state ->
            state.copy(
                draft = updated,
                errors = errors,
                availabilityNotice = null,
                dirty = true,
                stepErrors = if (state.validationShown) {
                    errors.intersect(errorsForStep(state.step))
                } else {
                    emptySet()
                },
            ).also { persist(updated, state.step) }
        }
        runFinal(share = notice.share)
    }

    private fun runFinal(share: Boolean) {
        val current = _state.value
        if (current.busy || current.finished) return
        if (share && current.shareEvent != null) return
        if (share && current.existing?.status == AdvertisementStatus.WITHDRAWN) {
            _state.update {
                it.copy(message = UiMessage(R.string.ads_withdrawn_block_text))
            }
            return
        }
        if (share && current.existing?.status == AdvertisementStatus.CLOSED) {
            _state.update {
                it.copy(message = UiMessage(R.string.ads_share_blocked_closed))
            }
            return
        }
        val errors = AdvertisementRules.validate(current.draft)
        if (errors.isNotEmpty()) {
            _state.update {
                it.copy(
                    errors = errors,
                    message = UiMessage(R.string.ad_error_validation),
                    validationShown = true,
                    stepErrors = errors.intersect(errorsForStep(it.step)),
                )
            }
            return
        }
        _state.update { it.copy(busy = true, error = null, message = null, availabilityNotice = null) }
        viewModelScope.launch {
            try {
                // FR-004 / P-27: reconfere a disponibilidade atual antes de gerar ou salvar.
                val draft = current.draft
                val requestedIds = draft.items.map { it.exemplarId }
                val availableIds = withContext(Dispatchers.IO) {
                    repository.getAvailableExemplars(requestedIds).map { it.exemplarId }.toSet()
                }
                val missing = AdvertisementRules.unavailableExemplarIds(draft, availableIds)
                if (missing.isNotEmpty()) {
                    val names = withContext(Dispatchers.IO) {
                        missing.map { id ->
                            repository.getExemplar(id)?.modelName
                                ?: current.availableExemplars.firstOrNull { it.exemplarId == id }?.modelName
                                ?: id
                        }
                    }
                    val remaining = draft.items.count { it.exemplarId !in missing }
                    val canContinue = draft.kind == AdvertisementKind.BATCH &&
                        remaining >= AdvertisementRules.MIN_BATCH_ITEMS
                    _state.update {
                        it.copy(
                            busy = false,
                            availabilityNotice = AdAvailabilityNotice(
                                kind = draft.kind,
                                unavailableIds = missing,
                                unavailableNames = names,
                                remainingItems = remaining,
                                canContinueWithout = canContinue,
                                share = share,
                            ),
                        )
                    }
                    return@launch
                }
                if (share && current.existing != null) {
                    val shareCheck = withContext(Dispatchers.IO) {
                        repository.validateShare(current.existing.id)
                    }
                    if (shareCheck.isFailure) {
                        val blocked = shareBlockedMessage(
                            shareCheck.exceptionOrNull() ?: DomainError.Validation(""),
                        )
                        _state.update {
                            it.copy(
                                busy = false,
                                message = blocked,
                            )
                        }
                        return@launch
                    }
                }
                val saved = withContext(Dispatchers.IO) {
                    repository.save(draft, current.existing).getOrThrow()
                }
                val bytes = withContext(Dispatchers.IO) {
                    val content = repository.buildContent(saved)
                    renderer.render(content, saved.template, saved.format)
                }
                val fileName = AdsContentMapper.fileName(saved.id)
                if (share) {
                    val file = withContext(Dispatchers.IO) {
                        adsDir.mkdirs()
                        File(adsDir, fileName).apply { writeBytes(bytes) }
                    }
                    _state.update {
                        it.copy(
                            busy = false,
                            adId = saved.id,
                            existing = saved,
                            saved = true,
                            dirty = false,
                            validationShown = false,
                            stepErrors = emptySet(),
                            shareEvent = AdFile(file = file, displayName = fileName),
                        )
                    }
                } else {
                    withContext(Dispatchers.IO) {
                        AdImageSaver.save(context, bytes, fileName).getOrThrow()
                    }
                    _state.update {
                        it.copy(
                            busy = false,
                            adId = saved.id,
                            existing = saved,
                            saved = true,
                            finished = true,
                            dirty = false,
                            validationShown = false,
                            stepErrors = emptySet(),
                            message = UiMessage(R.string.ad_saved),
                        )
                    }
                }
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (error: Exception) {
                lastFailedShare = share
                _state.update {
                    it.copy(
                        busy = false,
                        error = UiMessage(R.string.ad_error_render),
                    )
                }
            }
        }
    }

    private fun updateErrors() {
        _state.update { it.copy(errors = AdvertisementRules.validate(it.draft)) }
    }

    private fun schedulePreview(immediate: Boolean = false) {
        previewJob?.cancel()
        previewJob = viewModelScope.launch {
            if (!immediate) delay(PREVIEW_DEBOUNCE_MS)
            renderPreview()
        }
    }

    private suspend fun renderPreview() {
        val current = _state.value
        val draft = current.draft
        if (draft.items.isEmpty() || AdvertisementRules.validate(draft).isNotEmpty()) {
            _state.update { it.copy(previewBytes = null, previewing = false) }
            return
        }
        _state.update { it.copy(previewing = true) }
        try {
            val ad = AdvertisementRules.buildAdvertisement(
                draft = draft,
                id = current.adId ?: "preview",
                createdAt = Instant.ofEpochMilli(clock.millis()),
            )
            val bytes = withContext(Dispatchers.IO) {
                val content = repository.buildContent(ad)
                renderer.render(content, ad.template, ad.format)
            }
            _state.update { it.copy(previewBytes = bytes, previewing = false) }
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (error: Exception) {
            _state.update { it.copy(previewBytes = null, previewing = false) }
        }
    }

    private fun cleanCache() {
        runCatching {
            if (adsDir.exists()) adsDir.listFiles()?.forEach { it.delete() }
        }
    }

    private fun Advertisement.toDraft(
        availabilities: Map<String, DuplicateAvailability?> = emptyMap(),
    ): AdDraft {
        val storedWithoutPrice = when (kind) {
            AdvertisementKind.INDIVIDUAL -> items.firstOrNull()?.unitPrice == null
            AdvertisementKind.BATCH -> batchPrice == null && items.all { it.unitPrice == null }
        }
        return AdDraft(
        kind = kind,
        template = template,
        format = format,
        promoText = promoText.orEmpty(),
        priceInput = when (kind) {
            AdvertisementKind.INDIVIDUAL -> items.firstOrNull()?.unitPrice?.formatPtBr().orEmpty()
            AdvertisementKind.BATCH -> ""
        },
        priceMode = priceMode,
        batchPriceInput = batchPrice?.formatPtBr().orEmpty(),
        paymentMethods = paymentMethods,
        paymentOtherText = paymentOtherText.orEmpty(),
        paymentCondition = paymentCondition,
        paymentConditionText = paymentConditionText.orEmpty(),
        pickupEnabled = !pickupCity.isNullOrBlank(),
        pickupPhrase = pickupPhrase,
        pickupCity = pickupCity.orEmpty(),
        pickupState = pickupState.orEmpty(),
        pickupNeighborhood = pickupNeighborhood.orEmpty(),
        pickupReference = pickupReference.orEmpty(),
        contactEnabled = contactEnabled,
        contactText = contactText.orEmpty(),
        items = items.sortedBy { it.sortOrder }.mapIndexed { index, item ->
            AdDraftItem(
                exemplarId = item.exemplarId,
                photoId = item.photoId,
                unitPriceInput = if (kind == AdvertisementKind.BATCH) {
                    item.unitPrice?.formatPtBr().orEmpty()
                } else {
                    ""
                },
                quantityInput = item.quantity.toString(),
                sortOrder = index,
                // Sem disponibilidade atual (exemplar fora da oferta), anúncio salvo sem
                // preço continua sendo de troca pura na reabertura.
                availability = availabilities[item.exemplarId]
                    ?: if (storedWithoutPrice) DuplicateAvailability.TRADE else null,
            )
        },
        )
    }

    private companion object {
        const val PREVIEW_DEBOUNCE_MS = 150L
    }
}
