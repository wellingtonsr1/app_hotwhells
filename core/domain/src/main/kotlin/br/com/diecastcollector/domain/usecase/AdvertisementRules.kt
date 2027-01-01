package br.com.diecastcollector.domain.usecase

import br.com.diecastcollector.domain.model.AdClosureReason
import br.com.diecastcollector.domain.model.AdClosureTarget
import br.com.diecastcollector.domain.model.AdClosureValidationError
import br.com.diecastcollector.domain.model.AdDraft
import br.com.diecastcollector.domain.model.AdExemplarBlock
import br.com.diecastcollector.domain.model.AdShareBlock
import br.com.diecastcollector.domain.model.ExemplarStatus
import br.com.diecastcollector.domain.model.AdPaymentCondition
import br.com.diecastcollector.domain.model.AdPickupPhrase
import br.com.diecastcollector.domain.model.AdPreferences
import br.com.diecastcollector.domain.model.AdPriceMode
import br.com.diecastcollector.domain.model.AdsTemplate
import br.com.diecastcollector.domain.model.Advertisement
import br.com.diecastcollector.domain.model.AdvertisementItem
import br.com.diecastcollector.domain.model.AdvertisementKind
import br.com.diecastcollector.domain.model.AdPickupContent
import br.com.diecastcollector.domain.model.AdAvailableExemplar
import br.com.diecastcollector.domain.model.AdItemContent
import br.com.diecastcollector.domain.model.AdvertisementContent
import br.com.diecastcollector.domain.model.AdValidationError
import br.com.diecastcollector.domain.model.AdvertisementStatus
import br.com.diecastcollector.domain.model.DuplicateAvailability
import br.com.diecastcollector.domain.model.MoneyCents
import java.time.Instant

/** Regras puras do anúncio (validação, preço, textos e sugestões). */
public object AdvertisementRules {

    public const val MAX_PRICE_CENTS: Long = 100_000_000L
    public const val MAX_PROMO: Int = 80
    public const val MAX_CONTACT: Int = 80
    public const val MAX_OTHER_PAYMENT: Int = 40
    public const val MAX_CONDITION_TEXT: Int = 60
    public const val MAX_PICKUP_TEXT: Int = 60
    public const val MIN_BATCH_ITEMS: Int = 2
    public const val MIN_QUANTITY: Int = 1
    public const val MAX_QUANTITY: Int = 99
    public const val MAX_VISIBLE_PHOTOS: Int = 6
    public const val MAX_CLOSURE_DESCRIPTION: Int = 200

    /** Valida motivo/descrição de encerramento. `SOLD`/`TRADED` só são aceitos pelo fluxo de negociação. */
    public fun validateClosure(
        reason: AdClosureReason,
        description: String?,
    ): Set<AdClosureValidationError> {
        val errors = mutableSetOf<AdClosureValidationError>()
        if (reason != AdClosureReason.GAVE_UP && reason != AdClosureReason.OTHER) {
            errors += AdClosureValidationError.CLOSURE_REASON_INVALID
        }
        val text = description?.trim().orEmpty()
        if (reason == AdClosureReason.OTHER && text.isEmpty()) {
            errors += AdClosureValidationError.CLOSURE_DESCRIPTION_REQUIRED
        }
        if (text.length > MAX_CLOSURE_DESCRIPTION) {
            errors += AdClosureValidationError.CLOSURE_DESCRIPTION_TOO_LONG
        }
        return errors
    }

    /** Primeiro bloqueio de reativação por exemplar (todos precisam existir e estar `OWNED`). */
    public fun canReactivate(targets: List<AdClosureTarget>): AdExemplarBlock? {
        if (targets.isEmpty()) return AdExemplarBlock.MISSING
        for (target in targets) {
            if (target.status == null) return AdExemplarBlock.MISSING
            if (target.status != ExemplarStatus.OWNED) return AdExemplarBlock.NOT_OWNED
        }
        return null
    }

    /** Primeiro bloqueio de compartilhamento: anúncio ativo e todos os exemplares existentes `OWNED`. */
    public fun canShare(
        status: AdvertisementStatus,
        targets: List<AdClosureTarget>,
    ): AdShareBlock? {
        if (status != AdvertisementStatus.AVAILABLE && status != AdvertisementStatus.RESERVED) {
            return AdShareBlock.NOT_ACTIVE
        }
        if (targets.isEmpty()) return AdShareBlock.MISSING
        for (target in targets) {
            if (target.status == null) return AdShareBlock.MISSING
            if (target.status != ExemplarStatus.OWNED) return AdShareBlock.NOT_OWNED
        }
        return null
    }

    /** Itens do anúncio selecionáveis para negociar; lote sem nenhum `OWNED` é bloqueado. */
    public fun closureTargets(items: List<AdClosureTarget>): List<AdClosureTarget> =
        items.filter { it.selectable }

    /** Ordem de exibição: os três originais seguidos dos seis novos (spec 042). */
    public val individualTemplates: List<AdsTemplate> = listOf(
        AdsTemplate.SPORT,
        AdsTemplate.PREMIUM,
        AdsTemplate.PROMO,
        AdsTemplate.MINIMAL,
        AdsTemplate.FUTURISTIC,
        AdsTemplate.RACING,
        AdsTemplate.VINTAGE,
        AdsTemplate.LUXURY,
        AdsTemplate.CATALOG,
    )

    public fun availableTemplates(kind: AdvertisementKind): List<AdsTemplate> = when (kind) {
        AdvertisementKind.INDIVIDUAL -> individualTemplates
        AdvertisementKind.BATCH -> listOf(AdsTemplate.BATCH)
    }

    /** Preço informado: maior que zero e até R$ 1.000.000,00. `null` quando inválido. */
    public fun parsePrice(input: String): MoneyCents? {
        val parsed = MoneyCents.parsePtBrOrNull(input) ?: return null
        if (parsed.cents <= 0L || parsed.cents > MAX_PRICE_CENTS) return null
        return parsed
    }

    public fun parseQuantity(input: String): Int? {
        val value = input.trim().toIntOrNull() ?: return null
        return value.takeIf { it in MIN_QUANTITY..MAX_QUANTITY }
    }

    public fun formatPrice(value: MoneyCents): String = "R$ ${value.formatPtBr()}"

    public fun suggestions(hasSale: Boolean, hasTrade: Boolean): List<String> = buildList {
        add("Garanta já o seu!")
        if (hasSale) add("Disponível para venda!")
        if (hasTrade) add("Aceito propostas de troca!")
        add("Consulte disponibilidade!")
    }

    /**
     * Sugestões a partir só dos exemplares selecionados no anúncio (FR-021 / P-06).
     * Sem disponibilidade conhecida, não restringe venda nem troca.
     */
    public fun suggestionsFor(availabilities: List<DuplicateAvailability?>): List<String> {
        val known = availabilities.filterNotNull()
        val hasSale = known.isEmpty() || known.any {
            it == DuplicateAvailability.SALE || it == DuplicateAvailability.BOTH
        }
        val hasTrade = known.isEmpty() || known.any {
            it == DuplicateAvailability.TRADE || it == DuplicateAvailability.BOTH
        }
        // Troca pura não sugere frases de compra.
        if (known.isNotEmpty() && !hasSale && hasTrade) {
            return listOf(
                "Disponível para troca",
                "Aceito propostas de troca!",
                "Consulte disponibilidade!",
            )
        }
        return suggestions(hasSale, hasTrade)
    }

    /**
     * Texto promocional padrão quando o usuário deixa o campo vazio.
     *
     * Troca pura mostra «Disponível para troca»; venda com troca (`BOTH`) mostra
     * «Aceito propostas de troca!». Em venda pura não há rótulo, pois o preço já
     * comunica a oferta.
     */
    public fun defaultPromoLabel(availabilities: List<DuplicateAvailability?>): String? {
        val known = availabilities.filterNotNull()
        if (known.isEmpty()) return null
        val hasSale = known.any {
            it == DuplicateAvailability.SALE || it == DuplicateAvailability.BOTH
        }
        val hasTrade = known.any {
            it == DuplicateAvailability.TRADE || it == DuplicateAvailability.BOTH
        }
        return when {
            hasSale && hasTrade -> "Aceito propostas de troca!"
            hasTrade -> "Disponível para troca"
            else -> null
        }
    }

    /** Item de troca pura não tem preço; venda, venda/troca e disponibilidade desconhecida têm. */
    public fun itemRequiresPrice(availability: DuplicateAvailability?): Boolean =
        availability != DuplicateAvailability.TRADE

    /** O anúncio exige preço e condição do preço se ao menos um item não for só de troca. */
    public fun requiresPrice(draft: AdDraft): Boolean =
        draft.items.any { itemRequiresPrice(it.availability) }

    /** Anúncio só de troca: todos os itens com disponibilidade `TRADE`. */
    public fun isTradeOnly(draft: AdDraft): Boolean =
        draft.items.isNotEmpty() && !requiresPrice(draft)

    public fun suggestPickupPhrase(
        hasCity: Boolean,
        hasReference: Boolean,
        hasNeighborhood: Boolean = false,
    ): AdPickupPhrase = when {
        hasReference || hasNeighborhood -> AdPickupPhrase.AGREED_LOCATION
        hasCity -> AdPickupPhrase.INFORMED_CITY
        else -> AdPickupPhrase.HANDS_ON
    }

    public fun validate(draft: AdDraft): Set<AdValidationError> {
        val errors = mutableSetOf<AdValidationError>()
        val requiresPrice = requiresPrice(draft)
        when (draft.kind) {
            AdvertisementKind.INDIVIDUAL -> {
                if (draft.template == AdsTemplate.BATCH) errors += AdValidationError.TEMPLATE_INVALID
                if (draft.items.size != 1) errors += AdValidationError.ITEMS_INVALID
                // Troca pura dispensa preço e condição do preço (FR-008/FR-009).
                if (requiresPrice) {
                    if (draft.priceInput.isNotBlank() && parsePrice(draft.priceInput) == null) {
                        errors += AdValidationError.PRICE_INVALID
                    }
                    if (draft.priceInput.isBlank()) errors += AdValidationError.PRICE_REQUIRED
                    if (draft.priceMode == null) errors += AdValidationError.PRICE_MODE_REQUIRED
                }
            }
            AdvertisementKind.BATCH -> {
                if (draft.items.size < MIN_BATCH_ITEMS) errors += AdValidationError.BATCH_MIN_ITEMS
                if (draft.template != AdsTemplate.BATCH) errors += AdValidationError.TEMPLATE_INVALID
                draft.items.forEach { item ->
                    // Item só de troca ignora preço; item de venda/venda-troca valida o valor.
                    if (itemRequiresPrice(item.availability) &&
                        item.unitPriceInput.isNotBlank() && parsePrice(item.unitPriceInput) == null
                    ) {
                        errors += AdValidationError.ITEM_PRICE_INVALID
                    }
                    if (parseQuantity(item.quantityInput) == null) {
                        errors += AdValidationError.ITEM_QUANTITY_INVALID
                    }
                }
                if (requiresPrice) {
                    if (draft.batchPriceInput.isNotBlank() && parsePrice(draft.batchPriceInput) == null) {
                        errors += AdValidationError.BATCH_PRICE_INVALID
                    }
                    val hasAny = draft.batchPriceInput.isNotBlank() || draft.items.any {
                        itemRequiresPrice(it.availability) && it.unitPriceInput.isNotBlank()
                    }
                    if (!hasAny) errors += AdValidationError.BATCH_PRICE_REQUIRED
                    if (draft.priceMode == null) errors += AdValidationError.PRICE_MODE_REQUIRED
                }
            }
        }
        // Troca pura não tem preço nem pagamento (FR-013/FR-014).
        if (requiresPrice) {
            if (draft.paymentMethods.isEmpty()) errors += AdValidationError.PAYMENT_REQUIRED
            if (br.com.diecastcollector.domain.model.AdPaymentMethod.OTHER in draft.paymentMethods) {
                val other = draft.paymentOtherText.trim()
                if (other.isEmpty()) errors += AdValidationError.PAYMENT_OTHER_REQUIRED
                if (other.length > MAX_OTHER_PAYMENT) errors += AdValidationError.PAYMENT_OTHER_TOO_LONG
            }
            if (draft.paymentCondition == AdPaymentCondition.OTHER) {
                val text = draft.paymentConditionText.trim()
                if (text.isEmpty()) errors += AdValidationError.PAYMENT_CONDITION_REQUIRED
                if (text.length > MAX_CONDITION_TEXT) errors += AdValidationError.PAYMENT_CONDITION_TOO_LONG
            }
        }
        if (draft.pickupEnabled) {
            if (draft.pickupCity.trim().isEmpty()) errors += AdValidationError.PICKUP_CITY_REQUIRED
            val uf = draft.pickupState.trim().uppercase()
            if (uf.length != 2 || !uf.all { it.isLetter() }) {
                errors += AdValidationError.PICKUP_STATE_REQUIRED
            }
            if (draft.pickupNeighborhood.trim().length > MAX_PICKUP_TEXT ||
                draft.pickupReference.trim().length > MAX_PICKUP_TEXT
            ) {
                errors += AdValidationError.PICKUP_TEXT_TOO_LONG
            }
        }
        if (draft.contactEnabled) {
            if (draft.contactText.trim().isEmpty()) errors += AdValidationError.CONTACT_REQUIRED
            if (draft.contactText.trim().length > MAX_CONTACT) {
                errors += AdValidationError.CONTACT_TOO_LONG
            }
        }
        if (draft.promoText.trim().length > MAX_PROMO) errors += AdValidationError.PROMO_TOO_LONG
        return errors
    }

    /** Monta o anúncio a partir do rascunho validado. */
    public fun buildAdvertisement(
        draft: AdDraft,
        id: String,
        createdAt: Instant,
        updatedAt: Instant = createdAt,
        status: AdvertisementStatus = AdvertisementStatus.AVAILABLE,
        rowVersion: Long = 0L,
    ): Advertisement {
        val errors = validate(draft)
        require(errors.isEmpty()) { "Rascunho inválido: $errors" }
        val requiresPrice = requiresPrice(draft)
        val items = draft.items.mapIndexed { index, item ->
            AdvertisementItem(
                exemplarId = item.exemplarId,
                photoId = item.photoId,
                unitPrice = if (!itemRequiresPrice(item.availability)) {
                    null
                } else {
                    when (draft.kind) {
                        AdvertisementKind.INDIVIDUAL -> parsePrice(draft.priceInput)
                        AdvertisementKind.BATCH -> item.unitPriceInput.takeIf { it.isNotBlank() }
                            ?.let(::parsePrice)
                    }
                },
                quantity = parseQuantity(item.quantityInput) ?: 1,
                sortOrder = index,
            )
        }
        val pickupPhrase = if (draft.pickupEnabled) {
            draft.pickupPhrase ?: suggestPickupPhrase(
                hasCity = draft.pickupCity.isNotBlank(),
                hasReference = draft.pickupReference.isNotBlank(),
                hasNeighborhood = draft.pickupNeighborhood.isNotBlank(),
            )
        } else {
            null
        }
        return Advertisement(
            id = id,
            kind = draft.kind,
            status = status,
            template = draft.template,
            format = draft.format,
            promoText = draft.promoText.trim().takeIf { it.isNotEmpty() },
            priceMode = if (requiresPrice) {
                draft.priceMode ?: throw IllegalArgumentException("Condição do preço obrigatória.")
            } else {
                null
            },
            batchPrice = if (draft.kind == AdvertisementKind.BATCH && requiresPrice) {
                draft.batchPriceInput.takeIf { it.isNotBlank() }?.let(::parsePrice)
            } else {
                null
            },
            paymentMethods = if (requiresPrice) draft.paymentMethods else emptySet(),
            paymentOtherText = if (requiresPrice) {
                draft.paymentOtherText.trim().takeIf { it.isNotEmpty() }
            } else {
                null
            },
            paymentCondition = if (requiresPrice) draft.paymentCondition else null,
            paymentConditionText = if (requiresPrice) {
                draft.paymentConditionText.trim().takeIf { it.isNotEmpty() }
            } else {
                null
            },
            pickupPhrase = pickupPhrase,
            pickupCity = draft.pickupCity.trim().takeIf { it.isNotEmpty() && draft.pickupEnabled },
            pickupState = draft.pickupState.trim().uppercase()
                .takeIf { it.isNotEmpty() && draft.pickupEnabled },
            pickupNeighborhood = draft.pickupNeighborhood.trim()
                .takeIf { it.isNotEmpty() && draft.pickupEnabled },
            pickupReference = draft.pickupReference.trim()
                .takeIf { it.isNotEmpty() && draft.pickupEnabled },
            contactEnabled = draft.contactEnabled,
            contactText = draft.contactText.trim().takeIf { it.isNotEmpty() && draft.contactEnabled },
            items = items,
            createdAt = createdAt,
            updatedAt = updatedAt,
            rowVersion = rowVersion,
        )
    }

    /** Preenche o rascunho com as preferências salvas; o contato só preenche o campo. */
    public fun applyPreferences(draft: AdDraft, prefs: AdPreferences): AdDraft = draft.copy(
        paymentMethods = if (draft.paymentMethods.isEmpty()) prefs.paymentMethods else draft.paymentMethods,
        paymentOtherText = if (draft.paymentOtherText.isBlank()) prefs.paymentOtherText.orEmpty() else draft.paymentOtherText,
        paymentCondition = draft.paymentCondition ?: prefs.paymentCondition,
        paymentConditionText = if (draft.paymentConditionText.isBlank()) {
            prefs.paymentConditionText.orEmpty()
        } else {
            draft.paymentConditionText
        },
        pickupPhrase = draft.pickupPhrase ?: prefs.pickupPhrase,
        pickupCity = if (draft.pickupCity.isBlank()) prefs.pickupCity.orEmpty() else draft.pickupCity,
        pickupState = if (draft.pickupState.isBlank()) prefs.pickupState.orEmpty() else draft.pickupState,
        pickupNeighborhood = if (draft.pickupNeighborhood.isBlank()) prefs.pickupNeighborhood.orEmpty() else draft.pickupNeighborhood,
        promoText = if (draft.promoText.isBlank()) prefs.promoText.orEmpty() else draft.promoText,
        contactText = if (draft.contactText.isBlank()) prefs.contact.orEmpty() else draft.contactText,
    )

    /**
     * IDs do rascunho que não constam da lista atual de exemplares disponíveis (FR-004 / P-27).
     * A ordem do rascunho é preservada e cada ID aparece uma vez.
     */
    public fun unavailableExemplarIds(draft: AdDraft, availableIds: Set<String>): List<String> =
        draft.items.map { it.exemplarId }.distinct().filterNot { it in availableIds }

    /** Remove os itens indisponíveis e renumera a ordem, preservando os demais (FR-004 / P-27). */
    public fun withoutUnavailableItems(
        draft: AdDraft,
        unavailableIds: Collection<String>,
    ): AdDraft = draft.copy(
        items = draft.items
            .filterNot { it.exemplarId in unavailableIds }
            .mapIndexed { index, item -> item.copy(sortOrder = index) },
    )

    /** Monta o conteúdo fechado de renderização (só o permitido; sem campos proibidos). */
    public fun buildContent(
        ad: Advertisement,
        exemplars: Map<String, AdAvailableExemplar>,
        photoLoader: (String) -> ByteArray?,
        generatedAt: Instant,
    ): AdvertisementContent {
        val items = ad.items.sortedBy { it.sortOrder }.map { item ->
            val exemplar = exemplars[item.exemplarId]
                ?: throw IllegalArgumentException("Exemplar do anúncio não encontrado.")
            val photo = if (item.photoId == null) {
                exemplar.defaultPhoto()
            } else {
                exemplar.photos.firstOrNull { it.photoId == item.photoId }
            }
            val bytes = photo?.path?.let(photoLoader)
            AdItemContent(
                exemplarId = item.exemplarId,
                modelName = exemplar.modelName,
                manufacturerName = exemplar.manufacturerName,
                scale = exemplar.scale,
                photoBytes = bytes,
                unitPrice = item.unitPrice,
                quantity = item.quantity,
            )
        }
        val pickup = if (!ad.pickupCity.isNullOrBlank() && !ad.pickupState.isNullOrBlank()) {
            AdPickupContent(
                phrase = ad.pickupPhrase ?: suggestPickupPhrase(
                    hasCity = true,
                    hasReference = !ad.pickupReference.isNullOrBlank(),
                    hasNeighborhood = !ad.pickupNeighborhood.isNullOrBlank(),
                ),
                city = ad.pickupCity.trim(),
                state = ad.pickupState.trim().uppercase(),
                neighborhood = ad.pickupNeighborhood?.trim()?.takeIf { it.isNotEmpty() },
                reference = ad.pickupReference?.trim()?.takeIf { it.isNotEmpty() },
            )
        } else {
            null
        }
        return AdvertisementContent(
            kind = ad.kind,
            template = ad.template,
            format = ad.format,
            promoText = ad.promoText?.trim()?.takeIf { it.isNotEmpty() }
                ?: defaultPromoLabel(exemplars.values.map { it.availability }),
            priceMode = ad.priceMode,
            items = items,
            batchPrice = ad.batchPrice,
            paymentMethods = ad.paymentMethods.sortedBy { it.ordinal },
            paymentOtherText = ad.paymentOtherText,
            paymentCondition = ad.paymentCondition,
            paymentConditionText = ad.paymentConditionText,
            pickup = pickup,
            contactText = if (ad.contactEnabled) ad.contactText?.trim()?.takeIf { it.isNotEmpty() } else null,
            generatedAt = generatedAt,
        )
    }
}
