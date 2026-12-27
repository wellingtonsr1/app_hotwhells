package br.com.diecastcollector.feature.catalog

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import br.com.diecastcollector.R
import br.com.diecastcollector.domain.error.DomainError
import br.com.diecastcollector.domain.model.Acquisition
import br.com.diecastcollector.domain.model.Condition
import br.com.diecastcollector.domain.model.DuplicateAvailability
import br.com.diecastcollector.domain.model.DuplicateOffer
import br.com.diecastcollector.domain.model.ExemplarStatus
import br.com.diecastcollector.domain.model.IsoDate
import br.com.diecastcollector.domain.model.Location
import br.com.diecastcollector.domain.model.MoneyCents
import br.com.diecastcollector.domain.repository.AdvertisementRepository
import br.com.diecastcollector.domain.model.Movement
import br.com.diecastcollector.domain.model.Negotiation
import br.com.diecastcollector.domain.model.NegotiationStatus
import br.com.diecastcollector.domain.model.PackagingCondition
import br.com.diecastcollector.domain.model.Photo
import br.com.diecastcollector.domain.model.PhotoAngle
import br.com.diecastcollector.domain.model.PhotoEdit
import br.com.diecastcollector.domain.model.RarityClassification
import br.com.diecastcollector.domain.model.RarityClassificationDraft
import br.com.diecastcollector.domain.model.RarityType
import br.com.diecastcollector.domain.model.Valuation
import br.com.diecastcollector.domain.model.VariantSummary
import br.com.diecastcollector.domain.repository.AcquisitionRepository
import br.com.diecastcollector.domain.repository.DuplicateRepository
import br.com.diecastcollector.domain.repository.ExemplarDependents
import br.com.diecastcollector.domain.repository.ExemplarRepository
import br.com.diecastcollector.domain.repository.LocationRepository
import br.com.diecastcollector.domain.repository.NegotiationRepository
import br.com.diecastcollector.domain.repository.PhotoRepository
import br.com.diecastcollector.domain.repository.RarityRepository
import br.com.diecastcollector.domain.repository.ValuationRepository
import br.com.diecastcollector.domain.repository.VariantRepository
import br.com.diecastcollector.domain.usecase.RemoveRarityClassification
import br.com.diecastcollector.domain.usecase.SaveRarityClassification
import br.com.diecastcollector.domain.usecase.UniqueExemplarPolicy
import br.com.diecastcollector.feature.duplicates.PendingOffer
import br.com.diecastcollector.navigation.RouteArgs
import br.com.diecastcollector.ui.UiMessage
import br.com.diecastcollector.ui.toUiMessage
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.Clock
import java.time.Instant
import java.util.UUID
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Ação recusada por versão desatualizada; define o botão que a tela repete (FR-011). */
public enum class ExemplarConflictAction { MOVE, ARCHIVE }

/** Foto nova capturada no formulário de edição, gravada só ao tocar em «Salvar alterações». */
public class PendingExemplarPhoto(
    public val id: String,
    public val angle: PhotoAngle,
    public val bytes: ByteArray,
)

/**
 * Estado da edição de um exemplar.
 *
 * `dependents` existe na tela antes de qualquer tentativa de exclusão: o botão já aparece
 * explicando por que está bloqueado, em vez de o usuário tocar e receber um erro depois
 * (FR-028, Art. I.6).
 */
public data class ExemplarDetailUiState(
    val exemplarId: String = "",
    val internalCode: String = "",
    val status: ExemplarStatus? = null,
    val condition: Condition = Condition.SEALED,
    val packagingCondition: PackagingCondition? = null,
    val notes: String = "",
    // Valores persistidos, para detectar alteração pendente no formulário de edição.
    val originalCondition: Condition = Condition.SEALED,
    val originalPackaging: PackagingCondition? = null,
    val originalNotes: String = "",
    /** Resumo da variante exibido como leitura na ficha (nunca editado aqui). */
    val variantSummary: VariantSummary? = null,
    val locations: List<Location> = emptyList(),
    val currentLocationId: String? = null,
    val targetLocationId: String? = null,
    val moveNote: String = "",
    val movements: List<Movement> = emptyList(),
    val dependents: ExemplarDependents = ExemplarDependents(),
    /** Fotos gravadas do exemplar, na ordem do repositório (principal primeiro). */
    val photos: List<Photo> = emptyList(),
    /** Fotos novas ainda não gravadas (spec 024: entram em «Salvar/Cancelar»). */
    val pendingPhotos: List<PendingExemplarPhoto> = emptyList(),
    /** Fotos gravadas marcadas para remoção, aplicada no «Salvar alterações». */
    val pendingRemovedPhotoIds: Set<String> = emptySet(),
    /** Foto escolhida como principal, aplicada no «Salvar alterações». */
    val pendingPrimaryPhotoId: String? = null,
    val workingPhoto: Boolean = false,
    /** Grava ou remove a sequência 360° do exemplar (teste da opção A). */
    val savingSpin: Boolean = false,
    val rowVersion: Long = 0L,
    val createdAt: Instant? = null,
    val updatedAt: Instant? = null,
    val loading: Boolean = true,
    val saving: Boolean = false,
    val notFound: Boolean = false,
    val message: UiMessage? = null,
    val finished: Boolean = false,

    /**
     * Escrita recusada porque o exemplar mudou em outra tela (FR-011). Enquanto houver
     * conflito, mover/arquivar não repetem às cegas: é preciso recarregar antes.
     */
    val conflict: ExemplarConflictAction? = null,

    // Aquisição (FR-074–FR-076): editável aqui, uma linha por exemplar.
    val acquisition: Acquisition? = null,
    val acquisitionPrice: String = "",
    val acquisitionShipping: String = "",
    val acquisitionDiscount: String = "",
    val acquisitionDate: String = "",
    val acquisitionStore: String = "",
    val acquisitionSeller: String = "",
    val acquisitionMethod: String = "",
    val acquisitionNotes: String = "",
    val savingAcquisition: Boolean = false,

    // Avaliações (FR-082–FR-084): append-only, mais recente primeiro.
    val valuations: List<Valuation> = emptyList(),
    val valuationValue: String = "",
    val valuationDate: String = "",
    val valuationSource: String = "",
    val valuationNotes: String = "",
    val savingValuation: Boolean = false,

    // Disponibilidade e negociação do próprio exemplar (FR-507, FR-511, FR-515).
    val variantId: String = "",
    val offer: DuplicateOffer? = null,
    val activeNegotiation: Negotiation? = null,
    val sheetOpen: Boolean = false,
    val pendingOffer: PendingOffer? = null,
    val uniqueWarning: Boolean = false,
    /** Exemplar à espera do **Continuar** do aviso de negociação (FR-515b). */
    val pendingNegotiation: Boolean = false,
    /** A tela deve navegar para a negociação; consumido por `onNegotiationOpened`. */
    val negotiationRequested: Boolean = false,
    val savingOffer: Boolean = false,

    // Error Car e demais tipos de escopo EXEMPLAR (spec 021, T030).
    val rarityTypes: List<RarityType> = emptyList(),
    val exemplarRarities: List<RarityClassification> = emptyList(),
    val raritySaving: Boolean = false,
) {
    public val isArchived: Boolean get() = status == ExemplarStatus.ARCHIVED

    /** Condição, embalagem, observações e fotos entram em «Salvar/Cancelar». */
    public val hasPendingChanges: Boolean
        get() = condition != originalCondition ||
            packagingCondition != originalPackaging ||
            notes.trim() != originalNotes.trim() ||
            pendingPhotos.isNotEmpty() ||
            pendingRemovedPhotoIds.isNotEmpty() ||
            pendingPrimaryPhotoId != null

    /** O botão de excluir só habilita sem vínculos; com qualquer um, a tela oferece arquivar. */
    public val canDelete: Boolean get() = !loading && !notFound && !dependents.hasAny

    /** Avaliação mais recente = valor atual (FR-083). */
    public val currentValuation: Valuation? get() = valuations.firstOrNull()
}

@HiltViewModel
public class ExemplarDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val exemplarRepository: ExemplarRepository,
    locationRepository: LocationRepository,
    private val acquisitionRepository: AcquisitionRepository,
    private val valuationRepository: ValuationRepository,
    private val photoRepository: PhotoRepository,
    private val duplicates: DuplicateRepository,
    private val negotiations: NegotiationRepository,
    private val rarityRepository: RarityRepository,
    private val saveRarity: SaveRarityClassification,
    private val removeRarity: RemoveRarityClassification,
    private val clock: Clock,
    private val variants: VariantRepository,
    private val advertisements: AdvertisementRepository,
) : ViewModel() {

    private val exemplarId: String = savedStateHandle[RouteArgs.EXEMPLAR_ID] ?: ""
    private val today: String = IsoDate.today(clock).formatPtBr()

    private val _state = MutableStateFlow(
        ExemplarDetailUiState(
            exemplarId = exemplarId,
            acquisitionDate = today,
            valuationDate = today,
        ),
    )

    public val state: StateFlow<ExemplarDetailUiState> = _state.asStateFlow()

    init {
        refresh()
        loadAcquisition()
        viewModelScope.launch {
            locationRepository.observeActive().collect { locations ->
                _state.update { it.copy(locations = locations) }
            }
        }
        viewModelScope.launch {
            locationRepository.movements(exemplarId).collect { movements ->
                _state.update { it.copy(movements = movements) }
            }
        }
        viewModelScope.launch {
            valuationRepository.observeByExemplar(exemplarId).collect { valuations ->
                _state.update { it.copy(valuations = valuations) }
            }
        }
        viewModelScope.launch {
            photoRepository.observeByExemplar(exemplarId).collect { photos ->
                _state.update { it.copy(photos = photos) }
            }
        }
        viewModelScope.launch {
            duplicates.observeOffer(exemplarId).collect { offer ->
                _state.update { it.copy(offer = offer) }
            }
        }
        viewModelScope.launch {
            rarityRepository.observeTypes().collect { types ->
                _state.update { it.copy(rarityTypes = types) }
            }
        }
        viewModelScope.launch {
            rarityRepository.observeByExemplar(exemplarId).collect { classifications ->
                _state.update { it.copy(exemplarRarities = classifications) }
            }
        }
        viewModelScope.launch {
            negotiations.observeByExemplar(exemplarId).collect { history ->
                _state.update { current ->
                    current.copy(
                        activeNegotiation = history.firstOrNull {
                            it.status == NegotiationStatus.OPEN ||
                                it.status == NegotiationStatus.RESERVED
                        },
                    )
                }
            }
        }
    }

    // ---- Fotografias -------------------------------------------------------------

    /** Nova captura fica pendente no formulário de edição; a gravação ocorre no «Salvar».
     */
    public fun onAddPhoto(bytes: ByteArray, angle: PhotoAngle) {
        if (bytes.isEmpty()) return
        _state.update {
            it.copy(
                pendingPhotos = it.pendingPhotos + PendingExemplarPhoto(
                    id = UUID.randomUUID().toString(),
                    angle = angle,
                    bytes = bytes,
                ),
            )
        }
    }

    public fun onSetPrimaryPhoto(photoId: String) {
        _state.update {
            val alreadyPrimary = it.photos.firstOrNull { photo -> photo.id == photoId }
                ?.isPrimary == true
            it.copy(pendingPrimaryPhotoId = if (alreadyPrimary) null else photoId)
        }
    }

    /** Troca só o ângulo de uma foto já salva; a imagem não muda. */
    public fun onUpdatePhotoAngle(photoId: String, angle: PhotoAngle) {
        if (_state.value.workingPhoto) return
        _state.update { it.copy(workingPhoto = true) }
        viewModelScope.launch {
            photoRepository.updateAngle(photoId, angle).fold(
                onSuccess = {
                    _state.update {
                        it.copy(
                            workingPhoto = false,
                            message = UiMessage(R.string.photo_angle_changed),
                        )
                    }
                    refresh(showLoading = false)
                },
                onFailure = { error ->
                    _state.update { it.copy(workingPhoto = false, message = error.toMessage()) }
                },
            )
        }
    }

    /**
     * Salva a versão editada de uma foto já cadastrada (FR-218, FR-219).
     *
     * Sem nenhuma alteração efetiva ("restaurou tudo e salvou"), a ação correta é voltar ao
     * original em vez de gravar uma derivada idêntica.
     */
    public fun onSavePhotoEdit(photoId: String, bytes: ByteArray, edit: PhotoEdit) {
        if (_state.value.workingPhoto) return
        _state.update { it.copy(workingPhoto = true) }
        viewModelScope.launch {
            val wasEdited = _state.value.photos.firstOrNull { it.id == photoId }?.isEdited == true
            val outcome = when {
                !edit.isNeutral -> photoRepository.saveEdit(photoId, bytes, edit.toParameters())
                    .map { UiMessage(R.string.photo_editor_saved) }

                // Restaurar tudo e salvar numa foto editada equivale a voltar ao original.
                wasEdited -> photoRepository.restoreOriginal(photoId)
                    .map { UiMessage(R.string.photo_editor_restored) }

                // Foto nunca editada e nada alterado: não grava derivada idêntica.
                else -> Result.success(UiMessage(R.string.photo_editor_unchanged))
            }
            outcome.fold(
                onSuccess = { message ->
                    _state.update { it.copy(workingPhoto = false, message = message) }
                    refresh(showLoading = false)
                },
                onFailure = { error ->
                    _state.update { it.copy(workingPhoto = false, message = error.toMessage()) }
                },
            )
        }
    }

    /** Remove a derivada e volta a foto original, mantendo categoria, exemplar e principal. */
    public fun onRestorePhotoOriginal(photoId: String) {
        if (_state.value.workingPhoto) return
        _state.update { it.copy(workingPhoto = true) }
        viewModelScope.launch {
            photoRepository.restoreOriginal(photoId).fold(
                onSuccess = {
                    _state.update {
                        it.copy(
                            workingPhoto = false,
                            message = UiMessage(R.string.photo_editor_restored),
                        )
                    }
                    refresh(showLoading = false)
                },
                onFailure = { error ->
                    _state.update { it.copy(workingPhoto = false, message = error.toMessage()) }
                },
            )
        }
    }

    /** Remoção fica pendente até «Salvar alterações»; fotos novas saem da lista pendente. */
    public fun onRemovePhoto(photoId: String) {
        _state.update {
            val wasPending = it.pendingPhotos.any { photo -> photo.id == photoId }
            if (wasPending) {
                it.copy(
                    pendingPhotos = it.pendingPhotos.filterNot { photo -> photo.id == photoId },
                    pendingPrimaryPhotoId = it.pendingPrimaryPhotoId.takeIf { id -> id != photoId },
                )
            } else {
                it.copy(
                    pendingRemovedPhotoIds = it.pendingRemovedPhotoIds + photoId,
                    pendingPrimaryPhotoId = it.pendingPrimaryPhotoId.takeIf { id -> id != photoId },
                )
            }
        }
    }

    /**
     * Grava a sequência 360° (teste da opção A). Cada foto escolhida vira um quadro na
     * ordem recebida; a lista vazia remove a sequência. A ficha relê as fotos e os
     * dependentes pelo fluxo ao final.
     */
    public fun onSaveSpinFrames(frames: List<ByteArray>) {
        if (_state.value.savingSpin) return
        _state.update { it.copy(savingSpin = true) }
        viewModelScope.launch {
            photoRepository.replaceTurnFrames(exemplarId, frames).fold(
                onSuccess = {
                    _state.update {
                        it.copy(
                            savingSpin = false,
                            message = UiMessage(
                                if (frames.isEmpty()) R.string.spin360_removed else R.string.spin360_saved,
                            ),
                        )
                    }
                    refresh(showLoading = false)
                },
                onFailure = { error ->
                    _state.update { it.copy(savingSpin = false, message = error.toMessage()) }
                },
            )
        }
    }

    public fun onConditionChange(condition: Condition) = _state.update { it.copy(condition = condition) }

    public fun onPackagingChange(packaging: PackagingCondition?) =
        _state.update { it.copy(packagingCondition = packaging) }

    public fun onNotesChange(value: String) = _state.update { it.copy(notes = value) }

    public fun onTargetLocationChange(locationId: String?) =
        _state.update { it.copy(targetLocationId = locationId) }

    public fun onMoveNoteChange(value: String) = _state.update { it.copy(moveNote = value) }

    public fun onMessageShown() = _state.update { it.copy(message = null) }

    // ---- Raridades do exemplar (spec 021, T030) ---------------------------------

    /**
     * Grava a classificação no exemplar físico. O tipo vem do editor já limitado ao escopo
     * EXEMPLAR; a variante é a do próprio exemplar e o histórico é escrito pelo caso de uso.
     */
    public fun onSaveRarity(draft: RarityClassificationDraft) {
        if (_state.value.raritySaving) return
        _state.update { it.copy(raritySaving = true) }
        viewModelScope.launch {
            saveRarity(
                draft.copy(variantId = _state.value.variantId, exemplarId = exemplarId),
            ).fold(
                onSuccess = {
                    _state.update {
                        it.copy(
                            raritySaving = false,
                            message = UiMessage(R.string.rarity_saved),
                        )
                    }
                },
                onFailure = { error ->
                    val message = if (error == DomainError.Duplicate) {
                        UiMessage(R.string.error_rarity_duplicate)
                    } else {
                        error.toUiMessage(R.string.error_generic_save)
                    }
                    _state.update { it.copy(raritySaving = false, message = message) }
                },
            )
        }
    }

    /** Remove a classificação do exemplar; nada do cadastro é tocado (FR-3091). */
    public fun onRemoveRarity(classificationId: String) {
        if (_state.value.raritySaving) return
        _state.update { it.copy(raritySaving = true) }
        viewModelScope.launch {
            removeRarity(classificationId).fold(
                onSuccess = {
                    _state.update {
                        it.copy(
                            raritySaving = false,
                            message = UiMessage(R.string.rarity_removed),
                        )
                    }
                },
                onFailure = { error ->
                    _state.update {
                        it.copy(
                            raritySaving = false,
                            message = error.toUiMessage(R.string.error_generic_save),
                        )
                    }
                },
            )
        }
    }

    // ---- Aquisição ----------------------------------------------------------------

    public fun onAcquisitionPriceChange(value: String) =
        _state.update { it.copy(acquisitionPrice = value) }

    public fun onAcquisitionShippingChange(value: String) =
        _state.update { it.copy(acquisitionShipping = value) }

    public fun onAcquisitionDiscountChange(value: String) =
        _state.update { it.copy(acquisitionDiscount = value) }

    public fun onAcquisitionDateChange(value: String) =
        _state.update { it.copy(acquisitionDate = value) }

    public fun onAcquisitionStoreChange(value: String) =
        _state.update { it.copy(acquisitionStore = value) }

    public fun onAcquisitionSellerChange(value: String) =
        _state.update { it.copy(acquisitionSeller = value) }

    public fun onAcquisitionMethodChange(value: String) =
        _state.update { it.copy(acquisitionMethod = value) }

    public fun onAcquisitionNotesChange(value: String) =
        _state.update { it.copy(acquisitionNotes = value) }

    public fun onSaveAcquisition() {
        val current = _state.value
        if (current.savingAcquisition || current.loading || current.notFound) return

        val price = parseMoney(current.acquisitionPrice)
        val shipping = parseMoney(current.acquisitionShipping)
        val discount = parseMoney(current.acquisitionDiscount)
        if (price.isInvalid || shipping.isInvalid || discount.isInvalid) {
            _state.update { it.copy(message = UiMessage(R.string.error_invalid_money)) }
            return
        }
        val date = IsoDate.parsePtBrOrNull(current.acquisitionDate)
        if (date == null) {
            _state.update { it.copy(message = UiMessage(R.string.error_invalid_date)) }
            return
        }

        val existing = current.acquisition
        val now = Instant.now(clock)
        val acquisition = Acquisition(
            id = existing?.id ?: UUID.randomUUID().toString(),
            exemplarId = exemplarId,
            date = date,
            price = price.value,
            shipping = shipping.value,
            discount = discount.value,
            store = current.acquisitionStore.trim().ifBlank { null },
            seller = current.acquisitionSeller.trim().ifBlank { null },
            method = current.acquisitionMethod.trim().ifBlank { null },
            notes = current.acquisitionNotes.trim().ifBlank { null },
            createdAt = existing?.createdAt ?: now,
            updatedAt = now,
        )

        _state.update { it.copy(savingAcquisition = true) }
        viewModelScope.launch {
            acquisitionRepository.save(acquisition).fold(
                onSuccess = { saved ->
                    _state.update {
                        it.copy(
                            savingAcquisition = false,
                            message = UiMessage(R.string.exemplar_acquisition_saved),
                        )
                    }
                    applyAcquisition(saved)
                },
                onFailure = { error ->
                    _state.update {
                        it.copy(savingAcquisition = false, message = error.toMessage())
                    }
                },
            )
        }
    }

    // ---- Avaliações ---------------------------------------------------------------

    public fun onValuationValueChange(value: String) =
        _state.update { it.copy(valuationValue = value) }

    public fun onValuationDateChange(value: String) =
        _state.update { it.copy(valuationDate = value) }

    public fun onValuationSourceChange(value: String) =
        _state.update { it.copy(valuationSource = value) }

    public fun onValuationNotesChange(value: String) =
        _state.update { it.copy(valuationNotes = value) }

    public fun onAddValuation() {
        val current = _state.value
        if (current.savingValuation || current.loading || current.notFound) return

        val value = parseMoney(current.valuationValue)
        if (value.isInvalid || value.value == null || value.value.cents <= 0L) {
            _state.update {
                it.copy(message = UiMessage(R.string.exemplar_valuation_value_required))
            }
            return
        }
        val date = IsoDate.parsePtBrOrNull(current.valuationDate)
        if (date == null) {
            _state.update { it.copy(message = UiMessage(R.string.error_invalid_date)) }
            return
        }

        val valuation = Valuation(
            id = UUID.randomUUID().toString(),
            exemplarId = exemplarId,
            date = date,
            value = value.value,
            source = current.valuationSource.trim().ifBlank { null },
            notes = current.valuationNotes.trim().ifBlank { null },
            createdAt = Instant.now(clock),
        )

        _state.update { it.copy(savingValuation = true) }
        viewModelScope.launch {
            valuationRepository.add(valuation).fold(
                onSuccess = {
                    _state.update {
                        it.copy(
                            savingValuation = false,
                            valuationValue = "",
                            valuationSource = "",
                            valuationNotes = "",
                            valuationDate = today,
                            message = UiMessage(R.string.exemplar_valuation_registered),
                        )
                    }
                },
                onFailure = { error ->
                    _state.update { it.copy(savingValuation = false, message = error.toMessage()) }
                },
            )
        }
    }

    // ---- Disponibilidade e negociação ---------------------------------------------

    /**
     * Abre a folha de disponibilidade. Fora do acervo (`SOLD`, `TRADED`, `ARCHIVED`) a ação
     * não existe: a tela explica em vez de gravar (FR-506).
     */
    public fun onOpenOfferSheet() {
        val current = _state.value
        if (current.loading || current.notFound) return
        if (current.status != ExemplarStatus.OWNED) {
            _state.update {
                it.copy(message = UiMessage(R.string.exemplar_negotiation_blocked))
            }
            return
        }
        _state.update { it.copy(sheetOpen = true) }
    }

    public fun onDismissOfferSheet() = _state.update {
        it.copy(sheetOpen = false, pendingOffer = null, uniqueWarning = false)
    }

    /**
     * A janela foi recriada (rotação, redimensionamento): a intenção pendente é só
     * memória e não pode ser restaurada (SC-505). O ViewModel sobrevive à recriação, então
     * a tela limpa aqui o que estava à espera de confirmação; o estado do exemplar e da
     * oferta continua vindo do repositório.
     */
    public fun onWindowRecreated() = _state.update {
        it.copy(pendingOffer = null, uniqueWarning = false, pendingNegotiation = false)
    }

    /**
     * Recarrega o exemplar ao entrar na tela. O `status` é a fonte do bloqueio (FR-506):
     * ao voltar da negociação concluída, a ficha precisa refletir `SOLD`/`TRADED` sem
     * depender de reabrir o app.
     */
    public fun onScreenEntered() {
        if (!_state.value.loading) refresh(showLoading = false)
    }

    /**
     * Confirma a folha. O aviso de exemplar único vem **antes** da gravação e a contagem é
     * reconsultada no instante da ação, nunca reaproveitada da carga da tela (FR-511).
     */
    public fun onSaveOffer(
        availability: DuplicateAvailability,
        condition: Condition?,
        priceText: String,
        notes: String,
    ) {
        val current = _state.value
        if (current.savingOffer || current.loading || current.notFound) return
        val status = current.status ?: return

        val askingPrice = if (priceText.isBlank()) {
            null
        } else {
            MoneyCents.parsePtBrOrNull(priceText)
                ?: return _state.update {
                    it.copy(message = UiMessage(R.string.error_invalid_money))
                }
        }
        val pending = PendingOffer(
            availability = availability,
            condition = condition,
            askingPrice = askingPrice,
            notes = notes,
        )

        viewModelScope.launch {
            val owned = exemplarRepository.countByVariant(current.variantId)
            val warns = UniqueExemplarPolicy.warnsOnAvailability(
                ownedInVariant = owned,
                status = status,
                availability = availability,
                hasActiveNegotiation = current.activeNegotiation != null,
            )
            if (warns) {
                _state.update { it.copy(pendingOffer = pending, uniqueWarning = true) }
            } else {
                persistOffer(pending)
            }
        }
    }

    public fun onContinueUniqueWarning() {
        val current = _state.value
        if (current.pendingNegotiation) {
            _state.update {
                it.copy(
                    negotiationRequested = true,
                    pendingNegotiation = false,
                    uniqueWarning = false,
                )
            }
            return
        }
        val pending = current.pendingOffer ?: return
        persistOffer(pending)
    }

    /** Cancelar não grava nem navega: mantém a folha aberta com os valores digitados. */
    public fun onCancelUniqueWarning() = _state.update {
        it.copy(pendingOffer = null, pendingNegotiation = false, uniqueWarning = false)
    }

    /**
     * Intenção de negociar a partir da ficha (FR-513, FR-515b).
     *
     * O aviso só aparece na única unidade do acervo e sem negociação ativa; nesse caso a
     * contagem é reconsultada no instante do toque.
     */
    public fun onNegotiate() {
        val current = _state.value
        if (current.loading || current.notFound) return
        val status = current.status ?: return
        if (status != ExemplarStatus.OWNED) {
            _state.update {
                it.copy(message = UiMessage(R.string.exemplar_negotiation_blocked))
            }
            return
        }
        if (current.activeNegotiation != null) {
            _state.update { it.copy(negotiationRequested = true) }
            return
        }
        viewModelScope.launch {
            val owned = exemplarRepository.countByVariant(current.variantId)
            if (UniqueExemplarPolicy.warnsOnNegotiation(owned, status, false)) {
                _state.update { it.copy(pendingNegotiation = true, uniqueWarning = true) }
            } else {
                _state.update { it.copy(negotiationRequested = true) }
            }
        }
    }

    /** A tela já navegou: limpa o pedido para não reabrir na próxima composição. */
    public fun onNegotiationOpened() = _state.update {
        it.copy(negotiationRequested = false, pendingNegotiation = false, uniqueWarning = false)
    }

    private fun persistOffer(pending: PendingOffer) {
        _state.update { it.copy(savingOffer = true, uniqueWarning = false, pendingOffer = null) }
        viewModelScope.launch {
            duplicates.setOffer(
                exemplarId = exemplarId,
                availability = pending.availability,
                condition = pending.condition,
                askingPrice = pending.askingPrice,
                notes = pending.notes,
            ).fold(
                onSuccess = {
                    _state.update {
                        it.copy(
                            savingOffer = false,
                            sheetOpen = false,
                            message = UiMessage(R.string.availability_updated),
                        )
                    }
                },
                onFailure = { error ->
                    // Falhou: a folha continua aberta e o texto digitado não é perdido.
                    _state.update {
                        it.copy(
                            savingOffer = false,
                            message = error.toUiMessage(R.string.duplicates_error_save),
                        )
                    }
                },
            )
        }
    }

    // ---- Exemplar, movimentação e arquivamento ------------------------------------

    public fun onSaveDetails() {
        val current = _state.value
        if (current.saving || current.loading || current.notFound) return

        _state.update { it.copy(saving = true) }
        viewModelScope.launch {
            val result = exemplarRepository.updateDetails(
                id = exemplarId,
                condition = current.condition,
                packagingCondition = current.packagingCondition,
                notes = current.notes.trim().ifBlank { null },
                expectedRowVersion = current.rowVersion,
            )
            val exemplar = result.getOrNull()
            if (exemplar == null) {
                _state.update {
                    it.copy(
                        saving = false,
                        message = (result.exceptionOrNull() as? DomainError ?: DomainError.Storage("Falha ao gravar foto.")).toMessage(),
                    )
                }
                return@launch
            }

            // Detalhes já gravados: zera a pendência textual antes das fotos, para que
            // uma falha de foto não faça o usuário regravar os campos.
            _state.update {
                it.copy(
                    status = exemplar.status,
                    condition = exemplar.condition,
                    packagingCondition = exemplar.packagingCondition,
                    notes = exemplar.notes.orEmpty(),
                    originalCondition = exemplar.condition,
                    originalPackaging = exemplar.packagingCondition,
                    originalNotes = exemplar.notes.orEmpty(),
                    rowVersion = exemplar.rowVersion,
                )
            }

            var photoError: DomainError? = null
            val addedIds = mutableMapOf<String, String>()
            for (pending in _state.value.pendingPhotos) {
                val added = photoRepository.add(exemplarId, pending.angle, pending.bytes)
                val photo = added.getOrNull()
                if (photo == null) {
                    photoError = added.exceptionOrNull() as? DomainError ?: DomainError.Storage("Falha ao gravar foto.")
                    break
                }
                addedIds[pending.id] = photo.id
                _state.update { state ->
                    state.copy(
                        pendingPhotos = state.pendingPhotos.filterNot { it.id == pending.id },
                    )
                }
            }

            if (photoError == null) {
                for (photoId in _state.value.pendingRemovedPhotoIds) {
                    val removed = photoRepository.remove(photoId)
                    if (removed.isFailure) {
                        photoError = removed.exceptionOrNull() as? DomainError ?: DomainError.Storage("Falha ao gravar foto.")
                        break
                    }
                    _state.update { state ->
                        state.copy(
                            pendingRemovedPhotoIds = state.pendingRemovedPhotoIds - photoId,
                        )
                    }
                }
            }

            val pendingPrimary = _state.value.pendingPrimaryPhotoId
            if (photoError == null && pendingPrimary != null) {
                val targetId = addedIds[pendingPrimary] ?: pendingPrimary
                val primaryResult = photoRepository.setPrimary(exemplarId, targetId)
                if (primaryResult.isFailure) {
                    photoError = primaryResult.exceptionOrNull() as? DomainError ?: DomainError.Storage("Falha ao gravar foto.")
                } else {
                    _state.update { it.copy(pendingPrimaryPhotoId = null) }
                }
            }

            val errorAtEnd = photoError
            _state.update {
                it.copy(
                    saving = false,
                    message = if (errorAtEnd == null) {
                        UiMessage(R.string.exemplar_changes_saved)
                    } else {
                        errorAtEnd.toMessage()
                    },
                )
            }
        }
    }

    /** Mover grava localização e movimentação juntas; o histórico recarrega pelo `Flow`. */
    public fun onMove() {
        val current = _state.value
        if (current.saving || current.loading || current.notFound) return
        if (current.conflict != null) return
        if (current.targetLocationId == current.currentLocationId && current.moveNote.isBlank()) {
            _state.update {
                it.copy(message = UiMessage(R.string.exemplar_move_note_required))
            }
            return
        }

        _state.update { it.copy(saving = true) }
        viewModelScope.launch {
            val result = exemplarRepository.move(
                id = exemplarId,
                toLocationId = current.targetLocationId,
                expectedRowVersion = current.rowVersion,
                note = current.moveNote.trim().ifBlank { null },
            )
            result.fold(
                onSuccess = {
                    _state.update {
                        it.copy(
                            saving = false,
                            moveNote = "",
                            message = UiMessage(R.string.exemplar_location_updated),
                        )
                    }
                    refresh(showLoading = false)
                },
                onFailure = { error ->
                    _state.update {
                        if (error == DomainError.StaleWrite) {
                            it.copy(
                                saving = false,
                                conflict = ExemplarConflictAction.MOVE,
                                message = null,
                            )
                        } else {
                            it.copy(saving = false, message = error.toMessage())
                        }
                    }
                },
            )
        }
    }

    public fun onArchive() {
        val current = _state.value
        if (current.saving || current.conflict != null) return
        _state.update { it.copy(saving = true) }
        viewModelScope.launch {
            exemplarRepository.archive(
                id = exemplarId,
                expectedRowVersion = current.rowVersion,
            ).fold(
                onSuccess = {
                    _state.update {
                        it.copy(
                            saving = false,
                            finished = true,
                            message = UiMessage(R.string.exemplar_archived),
                        )
                    }
                },
                onFailure = { error ->
                    _state.update {
                        if (error == DomainError.StaleWrite) {
                            it.copy(
                                saving = false,
                                conflict = ExemplarConflictAction.ARCHIVE,
                                message = null,
                            )
                        } else {
                            it.copy(saving = false, message = error.toMessage())
                        }
                    }
                },
            )
        }
    }

    /**
     * Recarrega a versão lida depois de um conflito e libera nova tentativa (FR-011).
     * Sem conflito pendente não há nada a recarregar.
     */
    public fun reloadAfterConflict() {
        if (_state.value.conflict == null) return
        _state.update { it.copy(conflict = null) }
        refresh(showLoading = false)
    }

    /**
     * Recarrega e repete a ação recusada, já com a versão vigente (FR-011).
     * A intenção (destino da movimentação e observação) é preservada pela recarga.
     */
    public fun retryAfterConflict() {
        val action = _state.value.conflict ?: return
        val intendedTarget = _state.value.targetLocationId
        val intendedNote = _state.value.moveNote
        _state.update { it.copy(conflict = null) }
        viewModelScope.launch {
            reload(showLoading = false)
            if (action == ExemplarConflictAction.MOVE) {
                _state.update {
                    it.copy(targetLocationId = intendedTarget, moveNote = intendedNote)
                }
                onMove()
            } else {
                onArchive()
            }
        }
    }

    public fun onDelete() {
        if (_state.value.saving) return
        _state.update { it.copy(saving = true) }
        viewModelScope.launch {
            exemplarRepository.delete(exemplarId).fold(
                onSuccess = {
                    _state.update {
                        it.copy(
                            saving = false,
                            finished = true,
                            message = UiMessage(R.string.exemplar_deleted),
                        )
                    }
                },
                onFailure = { error ->
                    // Bloqueio por vínculo: recarrega os dependentes e deixa a tela explicar.
                    _state.update { it.copy(saving = false, message = error.toMessage()) }
                    refresh(showLoading = false)
                },
            )
        }
    }

    private fun refresh(showLoading: Boolean = true) {
        viewModelScope.launch { reload(showLoading) }
    }

    private suspend fun reload(showLoading: Boolean = true) {
        if (showLoading) _state.update { it.copy(loading = true) }
        val exemplar = exemplarRepository.findById(exemplarId)
        val baseDependents = exemplarRepository.dependents(exemplarId)
        val adCount = if (advertisements.hasAdForExemplar(exemplarId)) 1 else 0
        val dependents = baseDependents.copy(ads = adCount)
        if (exemplar == null) {
            _state.update { it.copy(loading = false, notFound = true, dependents = dependents) }
            return
        }
        val summary = variants.observeSummaries().first()
            .firstOrNull { it.variantId == exemplar.variantId }
        _state.update {
            it.copy(
                internalCode = exemplar.internalCode,
                variantId = exemplar.variantId,
                variantSummary = summary,
                status = exemplar.status,
                condition = exemplar.condition,
                packagingCondition = exemplar.packagingCondition,
                notes = exemplar.notes.orEmpty(),
                originalCondition = exemplar.condition,
                originalPackaging = exemplar.packagingCondition,
                originalNotes = exemplar.notes.orEmpty(),
                currentLocationId = exemplar.locationId,
                targetLocationId = exemplar.locationId,
                rowVersion = exemplar.rowVersion,
                createdAt = exemplar.createdAt,
                updatedAt = exemplar.updatedAt,
                dependents = dependents,
                loading = false,
                notFound = false,
            )
        }
    }

    private fun loadAcquisition() {
        viewModelScope.launch {
            applyAcquisition(acquisitionRepository.findByExemplar(exemplarId))
        }
    }

    private fun applyAcquisition(acquisition: Acquisition?) {
        _state.update {
            it.copy(
                acquisition = acquisition,
                acquisitionPrice = acquisition?.price?.formatPtBr().orEmpty(),
                acquisitionShipping = acquisition?.shipping?.formatPtBr().orEmpty(),
                acquisitionDiscount = acquisition?.discount?.formatPtBr().orEmpty(),
                acquisitionDate = acquisition?.date?.formatPtBr() ?: today,
                acquisitionStore = acquisition?.store.orEmpty(),
                acquisitionSeller = acquisition?.seller.orEmpty(),
                acquisitionMethod = acquisition?.method.orEmpty(),
                acquisitionNotes = acquisition?.notes.orEmpty(),
            )
        }
    }

    private fun parseMoney(text: String): ParsedMoney {
        if (text.isBlank()) return ParsedMoney(null, isInvalid = false)
        val value = MoneyCents.parsePtBrOrNull(text)
        return ParsedMoney(value, isInvalid = value == null)
    }

    private fun Throwable.toMessage(): UiMessage = when (this) {
        DomainError.Duplicate -> UiMessage(R.string.error_duplicate_record)
        DomainError.NotFound -> UiMessage(R.string.error_exemplar_not_found)
        else -> toUiMessage()
    }

    private data class ParsedMoney(val value: MoneyCents?, val isInvalid: Boolean)
}
