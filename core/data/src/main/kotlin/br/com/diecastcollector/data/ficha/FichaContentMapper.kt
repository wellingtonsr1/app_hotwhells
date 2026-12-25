package br.com.diecastcollector.data.ficha

import br.com.diecastcollector.domain.label.LabelPayloadCodec
import br.com.diecastcollector.domain.label.LabelType
import br.com.diecastcollector.domain.model.ExemplarFicha
import br.com.diecastcollector.domain.model.FichaContent
import br.com.diecastcollector.domain.model.FichaField
import br.com.diecastcollector.domain.model.FichaFormat
import br.com.diecastcollector.domain.model.FichaOptions
import java.time.Instant

/**
 * Monta o recorte confirmado da ficha (spec 037, R-008, FR-008).
 *
 * Regra de privacidade por construção: campo opcional desligado nunca é copiado para o
 * [FichaContent]; campo ligado sem dado também não entra. Nome do arquivo carrega só o
 * código interno sanitizado, sem valor, local ou nome de pessoa.
 */
public object FichaContentMapper {

    private val INVALID_CODE_CHARS = Regex("[^A-Za-z0-9_-]")

    /** Opcionais que têm dado no exemplar; só esses aparecem na folha. */
    public fun availableFields(ficha: ExemplarFicha): Set<FichaField> = buildSet {
        if (!ficha.locationPath.isNullOrBlank()) add(FichaField.LOCATION)
        if (!ficha.notes.isNullOrBlank()) add(FichaField.NOTES)
        if (ficha.acquisitionDate != null) add(FichaField.ACQUISITION_DATE)
        if (ficha.purchaseTotal != null) add(FichaField.PURCHASE_PRICE)
        if (ficha.estimatedValue != null) add(FichaField.ESTIMATED_VALUE)
    }

    /** Recorte fechado: fixos + opcionais ligados em [options] que também existem. */
    public fun buildContent(
        ficha: ExemplarFicha,
        options: FichaOptions,
        generatedAt: Instant,
    ): FichaContent {
        val enabled = options.enabledFields intersect availableFields(ficha)
        val useLocation = FichaField.LOCATION in enabled
        val useNotes = FichaField.NOTES in enabled
        val useAcquisitionDate = FichaField.ACQUISITION_DATE in enabled
        val usePurchasePrice = FichaField.PURCHASE_PRICE in enabled
        val useEstimated = FichaField.ESTIMATED_VALUE in enabled
        return FichaContent(
            exemplarId = ficha.exemplarId,
            internalCode = ficha.internalCode,
            status = ficha.status,
            condition = ficha.condition,
            packagingCondition = ficha.packagingCondition,
            manufacturerName = ficha.manufacturerName,
            modelName = ficha.modelName,
            variantName = ficha.variantName,
            releaseYear = ficha.releaseYear,
            seriesName = ficha.seriesName,
            seriesNumber = ficha.seriesNumber,
            collectionNumber = ficha.collectionNumber,
            locationPath = if (useLocation) ficha.locationPath?.takeIf { it.isNotBlank() } else null,
            notes = if (useNotes) ficha.notes?.takeIf { it.isNotBlank() } else null,
            acquisitionDate = if (useAcquisitionDate) ficha.acquisitionDate else null,
            purchaseTotal = if (usePurchasePrice) ficha.purchaseTotal else null,
            estimatedValue = if (useEstimated) ficha.estimatedValue else null,
            estimatedDate = if (useEstimated) ficha.estimatedDate else null,
            estimatedSource = if (useEstimated) ficha.estimatedSource?.takeIf { it.isNotBlank() } else null,
            photos = ficha.photos,
            qrPayload = LabelPayloadCodec.format(LabelType.EXEMPLAR, ficha.exemplarId),
            generatedAt = generatedAt,
            appName = br.com.diecastcollector.domain.model.FICHA_APP_NAME,
            negotiationOpen = ficha.negotiationOpen,
        )
    }

    /** Código sanitizado: `[A-Za-z0-9-_]`, o resto vira `-`; vazio vira `exemplar`. */
    public fun sanitizeCode(internalCode: String): String {
        if (internalCode.isBlank()) return "exemplar"
        return internalCode.replace(INVALID_CODE_CHARS, "-")
    }

    /** `ficha-<codigo-sanitizado>.<pdf|png>`. */
    public fun fileName(internalCode: String, format: FichaFormat): String =
        "ficha-${sanitizeCode(internalCode)}.${format.extension}"

    /** MIME do formato escolhido. */
    public fun mimeType(format: FichaFormat): String = format.mimeType
}
