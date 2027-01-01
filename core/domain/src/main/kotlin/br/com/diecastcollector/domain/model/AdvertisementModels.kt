package br.com.diecastcollector.domain.model

import java.io.File
import java.time.Instant

/** Nome do app exibido na arte do anúncio (IP.1). */
public const val ADS_APP_NAME: String = "Diecast Collector"

public enum class AdvertisementKind { INDIVIDUAL, BATCH }

public enum class AdvertisementStatus { AVAILABLE, RESERVED, CLOSED, WITHDRAWN }

/** Motivo do encerramento do anúncio (SPEC 039). Ausência de motivo = `null` (legado). */
public enum class AdClosureReason { SOLD, TRADED, GAVE_UP, OTHER }

/** Erros de validação do encerramento de anúncio. */
public enum class AdClosureValidationError {
    CLOSURE_DESCRIPTION_REQUIRED,
    CLOSURE_DESCRIPTION_TOO_LONG,
    CLOSURE_REASON_INVALID,
    CLOSURE_NOT_ACTIVE,
    CLOSURE_EXEMPLAR_NOT_OWNED,
    CLOSURE_BATCH_NO_OWNED_ITEM,
}

/** Item de exemplar vinculado a um anúncio, para validação e seletor de lote. */
public data class AdClosureTarget(
    public val exemplarId: String,
    public val internalCode: String,
    public val modelName: String,
    public val status: ExemplarStatus?,
    public val selectable: Boolean = status == ExemplarStatus.OWNED,
)

/** Registro append-only de um encerramento de anúncio. */
public data class AdvertisementClosure(
    public val id: String,
    public val adId: String,
    public val reason: AdClosureReason? = null,
    public val description: String? = null,
    public val closedAt: Instant? = null,
    public val negotiationId: String? = null,
    /** Valor da negociação vinculada (venda), quando houver (P-009). */
    public val linkedAmountCents: Long? = null,
    /** Projeção somente leitura: vínculo com negociação concluída de venda/troca elegível ao comprovante (FR-746a). */
    public val receiptEligible: Boolean = false,
    /** Projeção somente leitura: já existe comprovante emitido para a negociação vinculada. */
    public val hasReceipt: Boolean = false,
)

/** Bloqueio de reativação de anúncio por estado do exemplar. */
public enum class AdExemplarBlock { NOT_OWNED, MISSING }

/** Bloqueio de compartilhamento de anúncio. */
public enum class AdShareBlock { NOT_ACTIVE, NOT_OWNED, MISSING }

/** Modelos visuais (spec 042). Identificador persistido pelo nome: a ordem não muda dados antigos. */
public enum class AdsTemplate { SPORT, PREMIUM, PROMO, BATCH, MINIMAL, FUTURISTIC, RACING, VINTAGE, LUXURY, CATALOG }

public enum class AdsFormat { VERTICAL, SQUARE }

public enum class AdPriceMode { FIXED, NEGOTIABLE }

public enum class AdPaymentMethod { PIX, CASH, CREDIT_CARD, DEBIT_CARD, BANK_TRANSFER, OTHER }

public enum class AdPaymentCondition { ON_RESERVATION, ON_PICKUP, OTHER }

public enum class AdPickupPhrase { HANDS_ON, AGREED_LOCATION, INFORMED_CITY }

/** Erros de validação do rascunho, traduzidos em pt-BR pela interface. */
public enum class AdValidationError {
    PRICE_REQUIRED,
    PRICE_INVALID,
    PRICE_MODE_REQUIRED,
    PAYMENT_REQUIRED,
    PAYMENT_OTHER_REQUIRED,
    PAYMENT_OTHER_TOO_LONG,
    PAYMENT_CONDITION_REQUIRED,
    PAYMENT_CONDITION_TOO_LONG,
    CONTACT_REQUIRED,
    CONTACT_TOO_LONG,
    PROMO_TOO_LONG,
    PICKUP_CITY_REQUIRED,
    PICKUP_STATE_REQUIRED,
    PICKUP_TEXT_TOO_LONG,
    TEMPLATE_INVALID,
    ITEMS_INVALID,
    BATCH_MIN_ITEMS,
    BATCH_PRICE_REQUIRED,
    BATCH_PRICE_INVALID,
    ITEM_PRICE_INVALID,
    ITEM_QUANTITY_INVALID,
}

/** Foto disponível de um exemplar para escolha no anúncio. */
public data class AdPhotoRef(
    public val photoId: String,
    public val path: String,
    public val isPrimary: Boolean = false,
    public val sortOrder: Int = 0,
)

/** Dados de leitura do exemplar disponível para anúncio (sem série, sem financeiros). */
public data class AdAvailableExemplar(
    public val exemplarId: String,
    public val internalCode: String,
    public val status: ExemplarStatus = ExemplarStatus.OWNED,
    public val modelName: String,
    public val manufacturerName: String,
    public val scale: String,
    public val photos: List<AdPhotoRef> = emptyList(),
    public val availability: DuplicateAvailability? = null,
) {
    init {
        require(exemplarId.isNotBlank()) { "Identificador do exemplar é obrigatório." }
    }

    /** Foto escolhida por padrão: a principal; se não houver, a primeira da galeria. */
    public fun defaultPhoto(): AdPhotoRef? =
        photos.firstOrNull { it.isPrimary } ?: photos.firstOrNull()
}

/** Item do anúncio. */
public data class AdvertisementItem(
    public val exemplarId: String,
    public val photoId: String? = null,
    public val unitPrice: MoneyCents? = null,
    public val quantity: Int = 1,
    public val sortOrder: Int = 0,
) {
    init {
        require(exemplarId.isNotBlank()) { "Item exige exemplar." }
        require(quantity in 1..99) { "Quantidade deve ficar entre 1 e 99." }
    }
}

/** Anúncio salvo. O estado é comercial e independente do acervo. */
public data class Advertisement(
    public val id: String,
    public val kind: AdvertisementKind,
    public val status: AdvertisementStatus = AdvertisementStatus.AVAILABLE,
    public val template: AdsTemplate,
    public val format: AdsFormat = AdsFormat.VERTICAL,
    public val promoText: String? = null,
    /** Nulo em anúncio exclusivamente de troca (preço não aplicável). */
    public val priceMode: AdPriceMode? = null,
    public val batchPrice: MoneyCents? = null,
    public val paymentMethods: Set<AdPaymentMethod>,
    public val paymentOtherText: String? = null,
    public val paymentCondition: AdPaymentCondition? = null,
    public val paymentConditionText: String? = null,
    public val pickupPhrase: AdPickupPhrase? = null,
    public val pickupCity: String? = null,
    public val pickupState: String? = null,
    public val pickupNeighborhood: String? = null,
    public val pickupReference: String? = null,
    public val contactEnabled: Boolean = false,
    public val contactText: String? = null,
    public val items: List<AdvertisementItem>,
    public val createdAt: Instant,
    public val updatedAt: Instant,
    public val rowVersion: Long = 0L,
    public val closureReason: AdClosureReason? = null,
    public val closureDescription: String? = null,
    public val closedAt: Instant? = null,
    public val closedNegotiationId: String? = null,
) {
    init {
        require(id.isNotBlank()) { "Identificador do anúncio é obrigatório." }
        require((closureDescription?.length ?: 0) <= 200) { "Descrição do encerramento acima do limite." }
        if (closureReason == AdClosureReason.OTHER) {
            require(!closureDescription.isNullOrBlank()) { "Outro motivo exige descrição." }
        }
        // Troca pura pode não ter forma de pagamento; venda/venda-troca são validadas no rascunho.
        require(
            (promoText?.length ?: 0) <= 80 &&
                (contactText?.length ?: 0) <= 80 &&
                (paymentOtherText?.length ?: 0) <= 40 &&
                (paymentConditionText?.length ?: 0) <= 60 &&
                (pickupNeighborhood?.length ?: 0) <= 60 &&
                (pickupReference?.length ?: 0) <= 60,
        ) { "Texto acima do limite permitido." }
        when (kind) {
            AdvertisementKind.INDIVIDUAL -> {
                require(items.size == 1) { "Anúncio individual tem exatamente um item." }
                require(template != AdsTemplate.BATCH) { "Modelo Lote é exclusivo de lotes." }
                // Preço obrigatório só existe em anúncio de venda ou venda/troca;
                // anúncio só de troca é salvo sem preço (regra aplicada na validação do rascunho).
                val unitPrice = items.first().unitPrice
                require(unitPrice == null || unitPrice.cents > 0L) {
                    "Preço do anúncio deve ser maior que zero."
                }
            }
            AdvertisementKind.BATCH -> {
                require(items.size >= 2) { "Lote exige dois ou mais exemplares." }
                require(template == AdsTemplate.BATCH) { "Lote usa o modelo Lote." }
                require(batchPrice == null || batchPrice.cents > 0L) {
                    "Preço do lote deve ser maior que zero."
                }
                require(items.all { item -> item.unitPrice?.let { it.cents > 0L } != false }) {
                    "Preço do item deve ser maior que zero."
                }
            }
        }
    }
}

/**
 * Rascunho editável do anúncio, com textos como o usuário digitou.
 *
 * `Serializable` permite guardar o rascunho no `SavedStateHandle` (P-13) sem
 * carregar bitmaps: só textos, enums e ids.
 */
public data class AdDraftItem(
    public val exemplarId: String,
    public val photoId: String? = null,
    public val unitPriceInput: String = "",
    public val quantityInput: String = "1",
    public val sortOrder: Int = 0,
    /** Disponibilidade atual do exemplar (`TRADE` puro dispensa preço). */
    public val availability: DuplicateAvailability? = null,
) : java.io.Serializable

public data class AdDraft(
    public val kind: AdvertisementKind = AdvertisementKind.INDIVIDUAL,
    public val template: AdsTemplate = AdsTemplate.SPORT,
    public val format: AdsFormat = AdsFormat.VERTICAL,
    public val promoText: String = "",
    public val priceInput: String = "",
    public val priceMode: AdPriceMode? = null,
    public val batchPriceInput: String = "",
    public val paymentMethods: Set<AdPaymentMethod> = emptySet(),
    public val paymentOtherText: String = "",
    public val paymentCondition: AdPaymentCondition? = null,
    public val paymentConditionText: String = "",
    public val pickupEnabled: Boolean = false,
    public val pickupPhrase: AdPickupPhrase? = null,
    public val pickupCity: String = "",
    public val pickupState: String = "",
    public val pickupNeighborhood: String = "",
    public val pickupReference: String = "",
    public val contactEnabled: Boolean = false,
    public val contactText: String = "",
    public val items: List<AdDraftItem> = emptyList(),
) : java.io.Serializable

/** Preferências comerciais padrão (guardadas em `app_setting`). */
public data class AdPreferences(
    public val paymentMethods: Set<AdPaymentMethod> = emptySet(),
    public val paymentOtherText: String? = null,
    public val paymentCondition: AdPaymentCondition? = null,
    public val paymentConditionText: String? = null,
    public val pickupPhrase: AdPickupPhrase? = null,
    public val pickupCity: String? = null,
    public val pickupState: String? = null,
    public val pickupNeighborhood: String? = null,
    public val promoText: String? = null,
    public val contact: String? = null,
) {
    public val isEmpty: Boolean
        get() = paymentMethods.isEmpty() && paymentCondition == null &&
            pickupPhrase == null &&
            pickupCity.isNullOrBlank() && pickupState.isNullOrBlank() &&
            pickupNeighborhood.isNullOrBlank() && promoText.isNullOrBlank() &&
            contact.isNullOrBlank()
}

public data class AdPickupContent(
    public val phrase: AdPickupPhrase,
    public val city: String,
    public val state: String,
    public val neighborhood: String? = null,
    public val reference: String? = null,
)

public data class AdItemContent(
    public val exemplarId: String,
    public val modelName: String,
    public val manufacturerName: String,
    public val scale: String,
    public val photoBytes: ByteArray? = null,
    public val unitPrice: MoneyCents? = null,
    public val quantity: Int = 1,
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is AdItemContent) return false
        return exemplarId == other.exemplarId && modelName == other.modelName &&
            manufacturerName == other.manufacturerName && scale == other.scale &&
            (photoBytes?.contentEquals(other.photoBytes) ?: (other.photoBytes == null)) &&
            unitPrice == other.unitPrice && quantity == other.quantity
    }

    override fun hashCode(): Int {
        var result = exemplarId.hashCode()
        result = 31 * result + modelName.hashCode()
        result = 31 * result + manufacturerName.hashCode()
        result = 31 * result + scale.hashCode()
        result = 31 * result + (photoBytes?.contentHashCode() ?: 0)
        result = 31 * result + (unitPrice?.hashCode() ?: 0)
        result = 31 * result + quantity
        return result
    }
}

/** Conteúdo fechado para a renderização da arte. Nada proibido entra aqui. */
public data class AdvertisementContent(
    public val kind: AdvertisementKind,
    public val template: AdsTemplate,
    public val format: AdsFormat,
    public val promoText: String? = null,
    public val priceMode: AdPriceMode? = null,
    public val items: List<AdItemContent>,
    public val batchPrice: MoneyCents? = null,
    public val paymentMethods: List<AdPaymentMethod> = emptyList(),
    public val paymentOtherText: String? = null,
    public val paymentCondition: AdPaymentCondition? = null,
    public val paymentConditionText: String? = null,
    public val pickup: AdPickupContent? = null,
    public val contactText: String? = null,
    public val generatedAt: Instant,
    public val appName: String = ADS_APP_NAME,
) {
    init {
        require(items.isNotEmpty()) { "Anúncio sem itens não gera arte." }
    }
}

/** Arquivo de imagem gerado (JPEG). */
public data class AdFile(
    public val file: File,
    public val mimeType: String = "image/jpeg",
    public val displayName: String,
) {
    init {
        require(displayName.isNotBlank()) { "Nome do arquivo é obrigatório." }
    }
}
