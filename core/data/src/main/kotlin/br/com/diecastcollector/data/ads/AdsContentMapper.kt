package br.com.diecastcollector.data.ads

import br.com.diecastcollector.domain.model.AdItemContent
import br.com.diecastcollector.domain.model.AdPaymentCondition
import br.com.diecastcollector.domain.model.AdPaymentMethod
import br.com.diecastcollector.domain.model.AdPickupContent
import br.com.diecastcollector.domain.model.AdPickupPhrase
import br.com.diecastcollector.domain.model.AdPriceMode
import br.com.diecastcollector.domain.model.AdsTemplate
import br.com.diecastcollector.domain.model.AdvertisementContent
import br.com.diecastcollector.domain.model.AdvertisementKind
import br.com.diecastcollector.domain.model.MoneyCents
import br.com.diecastcollector.domain.usecase.AdvertisementRules

/**
 * Textos pt-BR da arte (spec 038, R-005/R-009, contrato `ad-format.md`).
 *
 * Só o conteúdo permitido entra: nada de série, frete, aquisição, estimado, notas, código
 * interno ou endereço completo.
 */
public object AdsContentMapper {

    public fun paymentLabel(method: AdPaymentMethod, otherText: String? = null): String = when (method) {
        AdPaymentMethod.PIX -> "Pix"
        AdPaymentMethod.CASH -> "Dinheiro"
        AdPaymentMethod.CREDIT_CARD -> "Cartão de crédito"
        AdPaymentMethod.DEBIT_CARD -> "Cartão de débito"
        AdPaymentMethod.BANK_TRANSFER -> "Transferência bancária"
        AdPaymentMethod.OTHER -> otherText?.trim()?.takeIf { it.isNotEmpty() } ?: "Outra forma"
    }

    public fun paymentLabels(methods: List<AdPaymentMethod>, otherText: String?): List<String> =
        methods.map { paymentLabel(it, otherText) }

    public fun priceModeLabel(mode: AdPriceMode?): String? = when (mode) {
        AdPriceMode.FIXED -> "Preço fixo"
        AdPriceMode.NEGOTIABLE -> "Preço negociável"
        null -> null
    }

    public fun paymentConditionLabel(condition: AdPaymentCondition, otherText: String?): String =
        when (condition) {
            AdPaymentCondition.ON_RESERVATION -> "Pagamento na reserva"
            AdPaymentCondition.ON_PICKUP -> "Pagamento na retirada"
            AdPaymentCondition.OTHER -> otherText?.trim()?.takeIf { it.isNotEmpty() } ?: "Outra condição"
        }

    public fun pickupPhraseLabel(phrase: AdPickupPhrase): String = when (phrase) {
        AdPickupPhrase.HANDS_ON -> "Retirada em mãos"
        AdPickupPhrase.AGREED_LOCATION -> "Retirada em local combinado"
        AdPickupPhrase.INFORMED_CITY -> "Retirada na cidade informada"
    }

    /** Linha do local: frase + cidade/UF + bairro + referência (nunca endereço completo). */
    public fun pickupLines(pickup: AdPickupContent): List<String> = buildList {
        add(pickupPhraseLabel(pickup.phrase))
        add("${pickup.city} - ${pickup.state}")
        pickup.neighborhood?.takeIf { it.isNotBlank() }?.let { add(it) }
        pickup.reference?.takeIf { it.isNotBlank() }?.let { add("Referência: $it") }
    }

    public fun priceText(value: MoneyCents?): String? = value?.let(AdvertisementRules::formatPrice)

    public fun title(content: AdvertisementContent): String = when (content.kind) {
        AdvertisementKind.INDIVIDUAL -> content.items.first().modelName.trim()
        AdvertisementKind.BATCH -> "Lote com ${totalQuantity(content)} exemplares"
    }

    public fun subtitle(content: AdvertisementContent): String? = when (content.kind) {
        AdvertisementKind.INDIVIDUAL -> {
            val item = content.items.first()
            "${item.manufacturerName.trim()} • ${item.scale.trim()}"
        }
        AdvertisementKind.BATCH -> content.items.joinToString(" • ") { it.modelName.trim() }
    }

    public fun totalQuantity(content: AdvertisementContent): Int =
        content.items.sumOf { it.quantity }

    public fun totalPieces(content: AdvertisementContent): Int = content.items.size

    /** Linha comercial de um item do lote: modelo, quantidade (se > 1) e preço unitário. */
    public fun batchItemLine(item: AdItemContent): String = buildList {
        add(item.modelName.trim())
        if (item.quantity > 1) add("${item.quantity} un.")
        item.unitPrice?.let { add(AdvertisementRules.formatPrice(it)) }
    }.joinToString(" — ")

    public fun visiblePhotos(content: AdvertisementContent): List<AdItemContent> =
        content.items.take(AdvertisementRules.MAX_VISIBLE_PHOTOS)

    public fun templateLabel(template: AdsTemplate): String = when (template) {
        AdsTemplate.SPORT -> "Esportivo"
        AdsTemplate.PREMIUM -> "Premium"
        AdsTemplate.PROMO -> "Promocional"
        AdsTemplate.BATCH -> "Lote"
        AdsTemplate.MINIMAL -> "Minimalista"
        AdsTemplate.FUTURISTIC -> "Futurista"
        AdsTemplate.RACING -> "Racing"
        AdsTemplate.VINTAGE -> "Vintage"
        AdsTemplate.LUXURY -> "Luxo"
        AdsTemplate.CATALOG -> "Catálogo"
    }

    /** Nome do arquivo: só o id curto, sem dado pessoal (FR-036). */
    public fun fileName(adId: String): String {
        val short = adId.take(8).ifBlank { "anuncio" }
        return "anuncio-$short.jpg"
    }
}
