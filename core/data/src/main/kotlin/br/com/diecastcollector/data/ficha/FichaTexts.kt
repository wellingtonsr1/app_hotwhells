package br.com.diecastcollector.data.ficha

import br.com.diecastcollector.domain.model.Condition
import br.com.diecastcollector.domain.model.ExemplarStatus
import br.com.diecastcollector.domain.model.FichaContent
import br.com.diecastcollector.domain.model.IsoDate
import br.com.diecastcollector.domain.model.MoneyCents
import br.com.diecastcollector.domain.model.PackagingCondition
import br.com.diecastcollector.domain.model.PhotoAngle
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Textos pt-BR e formatação usados pelos escritores da ficha (PDF e imagem).
 *
 * Os textos seguem o contrato `ficha-format.md`; a interface da folha usa `strings.xml`.
 */
internal object FichaTexts {

    private val DATE_TIME: DateTimeFormatter =
        DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm", Locale("pt", "BR"))

    const val DOCUMENT_TITLE: String = "Ficha do exemplar"
    const val SECTION_IDENTIFICATION: String = "Identificação"
    const val SECTION_PHOTOS: String = "Fotos"
    const val SECTION_CONDITION: String = "Condição e situação"
    const val SECTION_OPTIONAL: String = "Informações adicionais"
    const val LABEL_MANUFACTURER: String = "Fabricante"
    const val LABEL_MODEL: String = "Modelo"
    const val LABEL_VARIANT: String = "Variante"
    const val LABEL_YEAR: String = "Ano"
    const val LABEL_SERIES: String = "Série"
    const val LABEL_SERIES_NUMBER: String = "Número na série"
    const val LABEL_COLLECTION_NUMBER: String = "Número na coleção"
    const val LABEL_CODE: String = "Código"
    const val LABEL_CONDITION: String = "Condição"
    const val LABEL_PACKAGING: String = "Embalagem"
    const val LABEL_STATUS: String = "Situação"
    const val LABEL_LOCATION: String = "Localização"
    const val LABEL_NOTES: String = "Notas"
    const val LABEL_ACQUISITION_DATE: String = "Data de aquisição"
    const val LABEL_PURCHASE_PRICE: String = "Valor de compra"
    const val LABEL_ESTIMATED_VALUE: String = "Valor estimado"
    const val STATUS_NEGOTIATING: String = "Em negociação"

    fun generatedAt(instant: Instant, zone: ZoneId): String =
        DATE_TIME.format(instant.atZone(zone))

    fun footerText(content: FichaContent, zone: ZoneId): String =
        "Gerado por ${content.appName} em ${generatedAt(content.generatedAt, zone)}"

    fun pageLabel(current: Int, total: Int): String = "página $current de $total"

    fun conditionLabel(condition: Condition): String = when (condition) {
        Condition.SEALED -> "Lacrado"
        Condition.LOOSE -> "Solto"
        Condition.DAMAGED -> "Danificado"
        Condition.RESTORED -> "Restaurado"
        Condition.INCOMPLETE -> "Incompleto"
    }

    fun packagingLabel(packaging: PackagingCondition): String = when (packaging) {
        PackagingCondition.SEALED -> "Lacrada"
        PackagingCondition.OPENED -> "Aberta"
        PackagingCondition.DAMAGED -> "Danificada"
        PackagingCondition.NONE -> "Sem embalagem"
    }

    fun statusLabel(status: ExemplarStatus, negotiationOpen: Boolean): String? = when {
        status == ExemplarStatus.SOLD -> "Vendido"
        status == ExemplarStatus.TRADED -> "Trocado"
        status == ExemplarStatus.ARCHIVED -> "Arquivado"
        negotiationOpen -> STATUS_NEGOTIATING
        else -> null
    }

    fun angleLabel(angle: PhotoAngle): String = when (angle) {
        PhotoAngle.FRONT -> "Frente"
        PhotoAngle.FRONT_RIGHT -> "Frente-direita"
        PhotoAngle.FRONT_LEFT -> "Frente-esquerda"
        PhotoAngle.BACK -> "Traseira"
        PhotoAngle.BACK_RIGHT -> "Traseira-direita"
        PhotoAngle.BACK_LEFT -> "Traseira-esquerda"
        PhotoAngle.LEFT -> "Lateral esquerda"
        PhotoAngle.RIGHT -> "Lateral direita"
        PhotoAngle.TOP -> "Superior"
        PhotoAngle.BASE -> "Base"
        PhotoAngle.PACKAGING -> "Embalagem"
        PhotoAngle.DETAIL -> "Detalhe"
        PhotoAngle.TURN_360 -> "Sequência 360°"
    }

    fun money(value: MoneyCents): String = "R$ ${value.formatPtBr()}"

    fun date(date: IsoDate): String = date.formatPtBr()

    /** Linhas de identificação na ordem do contrato `ficha-format.md`. */
    fun identificationRows(content: FichaContent): List<Pair<String, String>> = buildList {
        add(LABEL_MANUFACTURER to content.manufacturerName)
        add(LABEL_MODEL to content.modelName)
        content.variantName?.takeIf { it.isNotBlank() }?.let { add(LABEL_VARIANT to it) }
        content.releaseYear?.let { add(LABEL_YEAR to it.toString()) }
        content.seriesName?.takeIf { it.isNotBlank() }?.let { add(LABEL_SERIES to it) }
        content.seriesNumber?.takeIf { it.isNotBlank() }?.let { add(LABEL_SERIES_NUMBER to it) }
        content.collectionNumber?.takeIf { it.isNotBlank() }?.let { add(LABEL_COLLECTION_NUMBER to it) }
        add(LABEL_CODE to content.internalCode)
    }

    /** Linhas de condição e situação na ordem do contrato. */
    fun conditionRows(content: FichaContent): List<Pair<String, String>> = buildList {
        add(LABEL_CONDITION to conditionLabel(content.condition))
        content.packagingCondition?.let { add(LABEL_PACKAGING to packagingLabel(it)) }
        statusLabel(content.status, content.negotiationOpen)?.let { add(LABEL_STATUS to it) }
    }

    /** Linhas opcionais confirmadas, na ordem do contrato; vazias quando nada foi ligado. */
    fun optionalRows(content: FichaContent): List<Pair<String, String>> = buildList {
        content.locationPath?.takeIf { it.isNotBlank() }?.let { add(LABEL_LOCATION to it) }
        content.notes?.takeIf { it.isNotBlank() }?.let { add(LABEL_NOTES to it) }
        content.acquisitionDate?.let { add(LABEL_ACQUISITION_DATE to date(it)) }
        content.purchaseTotal?.let { add(LABEL_PURCHASE_PRICE to money(it)) }
        content.estimatedValue?.let { value ->
            val details = buildList {
                add(money(value))
                content.estimatedDate?.let { add(date(it)) }
                content.estimatedSource?.takeIf { it.isNotBlank() }?.let { add(it) }
            }.joinToString(" · ")
            add(LABEL_ESTIMATED_VALUE to "Estimativa: $details")
        }
    }
}
