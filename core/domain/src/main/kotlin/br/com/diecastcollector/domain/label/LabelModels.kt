package br.com.diecastcollector.domain.label

/**
 * Tipos de etiqueta e payload do QR (spec 023, D-04, FR-4008).
 *
 * O payload guarda só identidade: versão, tipo e UUID. Nome, localização, preço e observação
 * ficam fora do símbolo (RN-01, RN-09).
 */
public enum class LabelType(public val wireValue: String) {
    EXEMPLAR("EX"),
    LOCATION("LC"),
    ;

    public companion object {
        public fun fromWire(value: String): LabelType? = entries.firstOrNull { it.wireValue == value }
    }
}

/** Conteúdo já validado de um QR de etiqueta. */
public data class LabelPayload(
    public val type: LabelType,
    public val entityId: String,
)

/** Motivos de recusa do parse, distintos porque a tela mostra mensagens distintas (§9.5). */
public sealed interface LabelPayloadError {
    /** Texto sem `DCC1`: não é uma etiqueta do aplicativo. */
    public data object UnknownLabel : LabelPayloadError

    /** Prefixo `DCCx` com `x ≠ 1`: etiqueta de uma versão mais nova. */
    public data object UnsupportedVersion : LabelPayloadError

    /** Versão certa, conteúdo inválido: tipo, UUID ou separadores. */
    public data object MalformedPayload : LabelPayloadError
}

/** Resultado do parse, sem exceções no caminho normal. */
public sealed interface LabelParseResult {
    public data class Success(public val payload: LabelPayload) : LabelParseResult

    public data class Failure(public val error: LabelPayloadError) : LabelParseResult
}

/** Campos que podem aparecer na etiqueta (data-model.md §2.3). O QR guarda só a identidade. */
public enum class LabelField {
    QR,
    CODE,
    NAME,
    MANUFACTURER,
    SERIES,
    PATH,
    ITEM_COUNT,
    TYPE,
}

/** Modelo predefinido em código: dimensões, campos ligados e limites de exibição (FR-4019, FR-4020). */
public data class LabelTemplate(
    public val id: String,
    public val displayName: String,
    public val widthMm: Float,
    public val heightMm: Float,
    public val maxPerPage: Int,
    public val qrSideMm: Float,
    public val fields: Set<LabelField>,
    public val textLimits: Map<LabelField, Int>,
) {
    /** Limite de exibição do campo; o código nunca é truncado (data-model.md §2.5). */
    public fun limitFor(field: LabelField): Int = textLimits[field] ?: Int.MAX_VALUE
}

public enum class LabelOrientation {
    PORTRAIT,
    LANDSCAPE,
}

/** Tamanho em milímetros, usado na sugestão quando a etiqueta não cabe. */
public data class LabelSize(
    public val widthMm: Float,
    public val heightMm: Float,
)

/** Configuração da folha na sessão (data-model.md §2.4). Nada é persistido. */
public data class LabelSheetConfig(
    public val templateId: String,
    public val labelWidthMm: Float,
    public val labelHeightMm: Float,
    public val marginMm: Float,
    public val gapXMm: Float,
    public val gapYMm: Float,
    public val orientation: LabelOrientation,
    public val copies: Int,
    public val showQr: Boolean,
    public val showCode: Boolean,
    /** Lado do QR em mm; `null` usa o lado do modelo predefinido. */
    public val qrSideMm: Float? = null,
    /** Folha adesiva: sem guias de recorte (FR-4034). */
    public val adhesive: Boolean = false,
)

/** Linha de texto já medida e limitada, pronta para a prévia e para o PDF. */
public data class TextBlock(
    public val text: String,
    public val sizePt: Float,
    public val maxChars: Int,
    public val bold: Boolean = false,
)

/** QR posicionado: matriz de módulos e lado impresso (≥ 20 mm, RN-04). */
public data class QrBlock(
    public val matrix: QrMatrix,
    public val sideMm: Float,
    public val quietZoneModules: Int = 4,
)

/** Etiqueta com posição na página, em milímetros (contracts/label-page.md §2). */
public data class PlacedLabel(
    public val entityId: String,
    public val xMm: Float,
    public val yMm: Float,
    public val widthMm: Float,
    public val heightMm: Float,
    public val qr: QrBlock?,
    public val code: TextBlock?,
    public val lines: List<TextBlock>,
    public val truncations: Set<LabelField>,
)

/** Página pronta: A4 em milímetros, com as etiquetas na ordem de preenchimento. */
public data class LabelPage(
    public val widthMm: Float,
    public val heightMm: Float,
    public val labels: List<PlacedLabel>,
    public val cutGuides: Boolean,
)

/** Dados de um elemento a etiquetar. Só campos do registo entram aqui (RN-09). */
public data class LabelItem(
    public val type: LabelType,
    public val entityId: String,
    public val code: String,
    public val name: String,
    public val manufacturer: String? = null,
    public val series: String? = null,
    public val path: String? = null,
    public val itemCount: Int? = null,
    public val countedAt: String? = null,
    public val locationTypeName: String? = null,
    public val copies: Int = 1,
)

/** Motivos de recusa do layout; cada um leva uma mensagem em pt-BR (§9.5). */
public enum class LabelLayoutError(public val message: String) {
    LABEL_WIDER_THAN_CONTENT("A etiqueta é mais larga que a área útil. Reduza a largura ou a margem."),
    LABEL_TALLER_THAN_CONTENT("A etiqueta é mais alta que a área útil. Reduza a altura ou a margem."),
    NO_SPACE_FOR_LABEL("As margens não deixam espaço para uma etiqueta."),
    QR_TOO_SMALL("O QR precisa de pelo menos 20 mm de lado e de caber na etiqueta."),
    NOTHING_VISIBLE("Escolha o QR, o código ou os dois."),
    TOO_MANY_LABELS("O limite é de 1.000 etiquetas por lote."),
}

/** Saída do motor de layout: páginas prontas ou recusa com explicação. */
public sealed interface LabelLayoutOutcome {
    public data class Ready(
        public val pages: List<LabelPage>,
        public val perPage: Int,
    ) : LabelLayoutOutcome

    public data class Rejected(
        public val errors: List<LabelLayoutError>,
        public val suggestion: LabelSize? = null,
    ) : LabelLayoutOutcome {
        public val message: String = errors.joinToString(" ") { it.message }
    }
}
