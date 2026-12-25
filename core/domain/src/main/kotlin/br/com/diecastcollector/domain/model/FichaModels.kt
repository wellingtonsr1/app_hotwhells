package br.com.diecastcollector.domain.model

import java.io.File
import java.time.Instant

/** Nome do aplicativo que aparece na ficha gerada. */
public const val FICHA_APP_NAME: String = "Diecast Collector"

/** Foto pronta para entrar na ficha (spec 037, data-model.md). */
public data class FichaPhoto(
    public val photoId: String,
    public val angle: PhotoAngle,
    /** Caminho relativo a `filesDir`; nunca vazio. */
    public val path: String,
    public val isPrimary: Boolean = false,
    public val width: Int? = null,
    public val height: Int? = null,
) {
    init {
        require(photoId.isNotBlank()) { "Identificador da foto é obrigatório." }
        require(path.isNotBlank()) { "Caminho da foto é obrigatório." }
    }
}

/** Formato do arquivo da ficha: PDF paginado ou imagem PNG de página única. */
public enum class FichaFormat(
    public val mimeType: String,
    public val extension: String,
) {
    PDF("application/pdf", "pdf"),
    IMAGE("image/png", "png"),
}

/** Campos opcionais: todos começam desligados em toda abertura da folha. */
public enum class FichaField {
    LOCATION,
    NOTES,
    ACQUISITION_DATE,
    PURCHASE_PRICE,
    ESTIMATED_VALUE,
}

/** Escolhas da confirmação; existem só em memória e são descartadas ao fechar. */
public data class FichaOptions(
    public val format: FichaFormat = FichaFormat.PDF,
    public val enabledFields: Set<FichaField> = emptySet(),
)

/**
 * Instantâneo somente leitura do exemplar, usado para montar a ficha.
 *
 * Não é persistido. Os dados financeiros e pessoais ficam nos campos opcionais e só
 * entram no [FichaContent] quando confirmados.
 */
public data class ExemplarFicha(
    public val exemplarId: String,
    public val internalCode: String,
    public val status: ExemplarStatus = ExemplarStatus.OWNED,
    public val condition: Condition,
    public val packagingCondition: PackagingCondition? = null,
    public val notes: String? = null,
    public val manufacturerName: String,
    public val modelName: String,
    public val variantName: String? = null,
    public val releaseYear: Int? = null,
    public val seriesName: String? = null,
    public val seriesNumber: String? = null,
    public val collectionNumber: String? = null,
    public val locationPath: String? = null,
    public val acquisitionDate: IsoDate? = null,
    public val purchaseTotal: MoneyCents? = null,
    public val estimatedValue: MoneyCents? = null,
    public val estimatedDate: IsoDate? = null,
    public val estimatedSource: String? = null,
    public val photos: List<FichaPhoto> = emptyList(),
    public val negotiationOpen: Boolean = false,
) {
    init {
        require(exemplarId.isNotBlank()) { "Identificador do exemplar é obrigatório." }
        require(internalCode.isNotBlank()) { "Código interno é obrigatório." }
        require(manufacturerName.isNotBlank()) { "Fabricante é obrigatório." }
        require(modelName.isNotBlank()) { "Modelo é obrigatório." }
    }
}

/**
 * Recorte fechado que vai para os escritores.
 *
 * Contém os campos fixos e apenas os blocos opcionais ligados **e** com dado. O que não
 * foi confirmado fica `null` — nenhum escritor consulta o banco nem decide privacidade.
 */
public data class FichaContent(
    public val exemplarId: String,
    public val internalCode: String,
    public val status: ExemplarStatus,
    public val condition: Condition,
    public val packagingCondition: PackagingCondition? = null,
    public val manufacturerName: String,
    public val modelName: String,
    public val variantName: String? = null,
    public val releaseYear: Int? = null,
    public val seriesName: String? = null,
    public val seriesNumber: String? = null,
    public val collectionNumber: String? = null,
    public val locationPath: String? = null,
    public val notes: String? = null,
    public val acquisitionDate: IsoDate? = null,
    public val purchaseTotal: MoneyCents? = null,
    public val estimatedValue: MoneyCents? = null,
    public val estimatedDate: IsoDate? = null,
    public val estimatedSource: String? = null,
    public val photos: List<FichaPhoto> = emptyList(),
    public val qrPayload: String,
    public val generatedAt: Instant,
    public val appName: String = FICHA_APP_NAME,
    public val negotiationOpen: Boolean = false,
) {
    init {
        require(exemplarId.isNotBlank()) { "Identificador do exemplar é obrigatório." }
        require(internalCode.isNotBlank()) { "Código interno é obrigatório." }
        require(qrPayload.startsWith("DCC1:EX:")) { "QR da ficha deve usar o formato da etiqueta." }
        require(photos.all { it.path.isNotBlank() }) { "Foto sem caminho não entra na ficha." }
    }
}

/** Arquivo gerado e pronto para o seletor do Android. */
public data class FichaFile(
    public val file: File,
    public val mimeType: String,
    public val displayName: String,
) {
    init {
        require(displayName.isNotBlank()) { "Nome do arquivo é obrigatório." }
    }
}
