package br.com.diecastcollector.domain.model

import java.time.Instant

/** Formato de um documento/revisão de comprovante (contrato receipt-format.md). */
public enum class ReceiptFormat { PDF, PNG, PRINT }

/** Papel de um item congelado no snapshot da negociação. */
public enum class ReceiptItemRole { DELIVERED, RECEIVED }

/** Origem do snapshot de uma negociação. */
public enum class ReceiptSnapshotSource { NEGOTIATION_CLOSE, LEGACY_AT_EMISSION }

/**
 * Opções de exibição de um comprovante.
 *
 * Padrão: participantes desligados (privacidade por padrão); fotos, valores, observações,
 * detalhes do exemplar e identificação visual do app ligados.
 */
public data class ReceiptOptions(
    val includePhotos: Boolean = true,
    val includeValues: Boolean = true,
    val includeParticipants: Boolean = false,
    val includeNotes: Boolean = true,
    val includeManufacturerCode: Boolean = true,
    val includeSeries: Boolean = true,
    val includeScale: Boolean = true,
    val includeColor: Boolean = true,
    val includeVariant: Boolean = true,
    val includeCondition: Boolean = true,
    val includeAppBranding: Boolean = true,
)

/** Identidade opcional do colecionador exibida no cabeçalho do comprovante. */
public data class ReceiptIdentity(
    val displayName: String? = null,
    val collectionName: String? = null,
    val alias: String? = null,
)

/** Logotipo opcional validado (PNG/JPEG/WebP, ≤ 256 KB, até 512×512 px). */
public class ReceiptLogo(
    public val bytes: ByteArray,
    public val mimeType: String,
    public val width: Int,
    public val height: Int,
) {
    public val sizeBytes: Int get() = bytes.size

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is ReceiptLogo) return false
        return mimeType == other.mimeType && width == other.width &&
            height == other.height && bytes.contentEquals(other.bytes)
    }

    override fun hashCode(): Int {
        var result = bytes.contentHashCode()
        result = 31 * result + mimeType.hashCode()
        result = 31 * result + width
        result = 31 * result + height
        return result
    }
}

/** Preferências de comprovante persistidas em `app_setting` (`receipts.preferences`). */
public data class ReceiptPreferences(
    val preferredFormat: ReceiptFormat = ReceiptFormat.PDF,
    val identity: ReceiptIdentity = ReceiptIdentity(),
    val options: ReceiptOptions = ReceiptOptions(),
    val logo: ReceiptLogo? = null,
)

/** Item congelado no snapshot de uma negociação. */
public data class NegotiationSnapshotItem(
    val id: String,
    val negotiationId: String,
    val role: ReceiptItemRole,
    val sortOrder: Int,
    val exemplarId: String? = null,
    val internalCode: String? = null,
    val modelName: String? = null,
    val manufacturerName: String? = null,
    val seriesName: String? = null,
    val scale: String? = null,
    val manufacturerCode: String? = null,
    val colorName: String? = null,
    val variantName: String? = null,
    val condition: Condition? = null,
    val quantity: Int = 1,
    val estimatedValue: MoneyCents? = null,
    val estimatedValueDate: IsoDate? = null,
    val notes: String? = null,
    val photoSnapshotPath: String? = null,
    val photoSha256: String? = null,
    val photoUnavailable: Boolean = false,
) {
    init {
        require(quantity >= 1) { "Quantidade do item deve ser maior que zero." }
        require((estimatedValue == null) == (estimatedValueDate == null)) {
            "Valor estimado e data da avaliação devem existir juntos."
        }
    }

    /** Item identificável: tem exemplar, código interno ou modelo preenchido. */
    public val isIdentifiable: Boolean
        get() = !exemplarId.isNullOrBlank() || !internalCode.isNullOrBlank() || !modelName.isNullOrBlank()
}

/** Snapshot imutável de uma negociação concluída. */
public data class NegotiationSnapshot(
    val negotiationId: String,
    val source: ReceiptSnapshotSource,
    val capturedAt: Instant,
    val negotiationType: NegotiationType,
    val negotiationStatus: NegotiationStatus,
    val startedAt: Instant,
    val closedAt: Instant,
    val counterparty: String? = null,
    val channel: String? = null,
    val amount: MoneyCents? = null,
    val currency: String? = null,
    val notes: String? = null,
    val deliveredExemplarId: String? = null,
    val receivedExemplarId: String? = null,
    val items: List<NegotiationSnapshotItem> = emptyList(),
) {
    public fun itemsFor(role: ReceiptItemRole): List<NegotiationSnapshotItem> =
        items.filter { it.role == role }.sortedBy { it.sortOrder }
}

/** Identidade lógica do comprovante de uma negociação. */
public data class Receipt(
    val id: String,
    val negotiationId: String,
    val displayCode: String,
    val createdAt: Instant,
    val updatedAt: Instant,
    val currentRevision: Int,
    val rowVersion: Long = 0L,
) {
    init {
        require(currentRevision >= 1) { "Comprovante precisa ter ao menos uma revisão." }
    }
}

/** Resumo de comprovante usado pelo histórico e pela observação por exemplar. */
public data class ReceiptSummary(
    val negotiationId: String,
    val exemplarId: String,
    val displayCode: String,
    val currentRevision: Int,
    val snapshotSource: ReceiptSnapshotSource,
    val updatedAt: Instant,
)

/** Revisão imutável de um comprovante. */
public data class ReceiptRevision(
    val id: String,
    val requestId: String,
    val receiptId: String,
    val revisionNumber: Int,
    val issuedAt: Instant,
    val format: ReceiptFormat,
    val snapshotSource: ReceiptSnapshotSource,
    val options: ReceiptOptions,
    val identity: ReceiptIdentity,
    val logoSnapshotPath: String? = null,
    val logoSha256: String? = null,
    val contentHash: String,
) {
    init {
        require(revisionNumber >= 1) { "Número de revisão deve ser maior que zero." }
    }
}

/** Pedido de emissão confirmada. `requestId` torna a emissão idempotente. */
public data class ReceiptEmitRequest(
    val negotiationId: String,
    val requestId: String,
    val format: ReceiptFormat,
    val options: ReceiptOptions = ReceiptOptions(),
    val identity: ReceiptIdentity = ReceiptIdentity(),
    val logo: ReceiptLogo? = null,
)

/** Resultado de uma emissão confirmada. */
public data class ReceiptEmitResult(
    val receipt: Receipt,
    val revision: ReceiptRevision,
)

/** Resultado de `preparePreview` (somente leitura). */
public data class ReceiptPreview(
    val document: ReceiptDocument,
    val snapshotSource: ReceiptSnapshotSource,
    val displayCode: String,
    val revisionNumber: Int,
    val hasReceipt: Boolean,
    val eligible: Boolean = true,
    val blockMessage: String? = null,
)

// ---------------------------------------------------------------- documento

/** Rótulo e valor de um campo do documento. */
public data class ReceiptField(val label: String, val value: String)

/** Bloco de conteúdo do comprovante, antes do layout. */
public sealed class ReceiptBlock {
    /** Título de seção. `secondary = true` usa faixa neutra (ex.: Participantes, Observações). */
    public data class Heading(val text: String, val secondary: Boolean = false) : ReceiptBlock()
    public data class Paragraph(val text: String) : ReceiptBlock()
    public data class FieldLine(val field: ReceiptField) : ReceiptBlock()
    public data class Item(
        val lines: List<ReceiptField>,
        val photoPath: String? = null,
        val photoUnavailable: Boolean = false,
        val showPhoto: Boolean = true,
    ) : ReceiptBlock()
    public data class SummaryLine(
        val label: String,
        val value: String,
        val note: String? = null,
        val emphasized: Boolean = false,
    ) : ReceiptBlock()
    public data class Notice(val text: String) : ReceiptBlock()
}

/** Documento estruturado que o layout puro transforma em páginas/partes. */
public data class ReceiptDocument(
    val title: String,
    val subtitle: String,
    val displayCode: String,
    val revisionNumber: Int,
    val negotiationId: String,
    val dateTimeText: String,
    val identity: ReceiptIdentity,
    val logoPath: String? = null,
    val includeAppBranding: Boolean = true,
    val snapshotSource: ReceiptSnapshotSource = ReceiptSnapshotSource.NEGOTIATION_CLOSE,
    val legacyNotice: String? = null,
    val blocks: List<ReceiptBlock> = emptyList(),
    val disclaimer: String = DEFAULT_DISCLAIMER,
) {
    public companion object {
        public const val TITLE: String = "Comprovante particular de negociação"
        public const val SUBTITLE_SALE: String = "Venda de miniatura"
        public const val SUBTITLE_TRADE: String = "Troca de miniaturas"
        public const val DISCLAIMER: String =
            "Documento particular de registro da negociação. " +
                "Não substitui documento fiscal ou comprovante bancário."
        public const val LEGACY_NOTICE: String =
            "Dados disponíveis na primeira emissão; o cadastro pode ter mudado após a negociação."
        public const val APP_BRANDING: String = "Diecast Collector"
        /** Caminho simbólico da logo do app; o renderizador a carrega dos recursos internos. */
        public const val APP_LOGO_PATH: String = "brand:app-logo"
        public const val PLACEHOLDER_PHOTO: String = "Sem foto"
        public const val DEFAULT_DISCLAIMER: String = DISCLAIMER
    }
}

/** Operação de desenho emitida pelo layout puro. Coordenadas em pontos/pixels do alvo. */
public sealed class ReceiptDrawOp {
    public data class Text(
        val x: Float,
        val y: Float,
        val text: String,
        val fontSize: Float,
        val bold: Boolean = false,
        val colorArgb: Long = TEXT_COLOR,
        val maxWidth: Float = 0f,
    ) : ReceiptDrawOp()

    public data class Rect(
        val x: Float,
        val y: Float,
        val width: Float,
        val height: Float,
        val colorArgb: Long,
    ) : ReceiptDrawOp()

    public data class Image(
        val x: Float,
        val y: Float,
        val width: Float,
        val height: Float,
        val path: String,
    ) : ReceiptDrawOp()

    public companion object {
        public const val TEXT_COLOR: Long = 0xFF1A1A1A
        public const val MUTED_COLOR: Long = 0xFF555555
        public const val BACKGROUND_COLOR: Long = 0xFFFFFFFF
        public const val BORDER_COLOR: Long = 0xFFCCCCCC
        public const val PLACEHOLDER_COLOR: Long = 0xFFF2F2F2
        public const val BRAND_RED: Long = 0xFFD3242B
        public const val BRAND_BLACK: Long = 0xFF121212
        public const val BRAND_WHITE: Long = 0xFFFFFFFF
    }
}

/** Página (PDF) ou parte (PNG) pronta para o renderizador. */
public data class ReceiptPage(
    val index: Int,
    val width: Float,
    val height: Float,
    val operations: List<ReceiptDrawOp>,
    val label: String,
)

/** Layout completo de um documento. */
public data class ReceiptDocumentLayout(
    val document: ReceiptDocument,
    val pages: List<ReceiptPage>,
)

/** Erros de estado/elegibilidade do comprovante. */
public sealed class ReceiptBlockReason(public val message: String) {
    public data object NotFound : ReceiptBlockReason("Negociação não encontrada.")
    public data object NotClosed : ReceiptBlockReason("Esta negociação ainda não foi concluída.")
    public data object Cancelled : ReceiptBlockReason("Negociação cancelada não gera comprovante.")
    public data object InvalidType : ReceiptBlockReason("Esta negociação não gera comprovante.")
    public data object MissingData :
        ReceiptBlockReason("Esta negociação não tem dados suficientes para um comprovante.")
}
