package br.com.diecastcollector.domain.label

/**
 * Modelos predefinidos de etiqueta (spec 023, data-model.md §2.3, FR-4019, FR-4020).
 *
 * Os três modelos vivem em código, sem tabela nem coluna (P-01-A). O QR e o código estão
 * sempre ligados; o texto varia com o modelo. Os limites de exibição ficam aqui, para o
 * layout não usar números soltos (data-model.md §2.5, FR-4024).
 */
public object LabelTemplates {

    public val MINIATURA: LabelTemplate = LabelTemplate(
        id = "miniatura",
        displayName = "Miniatura",
        widthMm = 50f,
        heightMm = 30f,
        maxPerPage = 24,
        qrSideMm = 20f,
        fields = setOf(
            LabelField.QR,
            LabelField.CODE,
            LabelField.NAME,
            LabelField.MANUFACTURER,
            LabelField.SERIES,
        ),
        textLimits = mapOf(
            LabelField.NAME to 28,
            LabelField.MANUFACTURER to 22,
            LabelField.SERIES to 20,
        ),
    )

    public val CAIXA: LabelTemplate = LabelTemplate(
        id = "caixa",
        displayName = "Caixa",
        widthMm = 70f,
        heightMm = 40f,
        maxPerPage = 12,
        qrSideMm = 24f,
        fields = setOf(
            LabelField.QR,
            LabelField.CODE,
            LabelField.NAME,
            LabelField.PATH,
            LabelField.ITEM_COUNT,
        ),
        textLimits = mapOf(
            LabelField.NAME to 28,
            LabelField.PATH to 30,
            LabelField.ITEM_COUNT to 12,
        ),
    )

    public val ESTANTE: LabelTemplate = LabelTemplate(
        id = "estante",
        displayName = "Estante/Prateleira",
        widthMm = 90f,
        heightMm = 50f,
        maxPerPage = 6,
        qrSideMm = 28f,
        fields = setOf(
            LabelField.QR,
            LabelField.CODE,
            LabelField.NAME,
            LabelField.TYPE,
            LabelField.PATH,
        ),
        textLimits = mapOf(
            LabelField.NAME to 28,
            LabelField.TYPE to 14,
            LabelField.PATH to 30,
        ),
    )

    /** Os três modelos, pela ordem em que a tela os mostra. */
    public val all: List<LabelTemplate> = listOf(MINIATURA, CAIXA, ESTANTE)

    /** Modelo usado quando a tela abre sem escolha anterior. */
    public val DEFAULT: LabelTemplate = MINIATURA

    public fun byId(id: String): LabelTemplate? = all.firstOrNull { it.id == id }

    /**
     * Modelo inicial de uma etiqueta de localização pelo tipo da localização (T056):
     * caixa, gaveta e compartimento usam Caixa; estante, prateleira, rack e armário usam
     * Estante; os demais usam Caixa.
     */
    public fun forLocationType(typeName: String?): LabelTemplate = when (typeName?.uppercase()) {
        "SHELF", "RACK", "CABINET" -> ESTANTE
        "CRATE", "DRAWER", "COMPARTMENT" -> CAIXA
        else -> CAIXA
    }

    /** Configuração inicial de um modelo: margem de 5 mm, sem espaçamento, QR e código visíveis. */
    public fun configFor(
        template: LabelTemplate = DEFAULT,
        copies: Int = 1,
        orientation: LabelOrientation = LabelOrientation.PORTRAIT,
    ): LabelSheetConfig = LabelSheetConfig(
        templateId = template.id,
        labelWidthMm = template.widthMm,
        labelHeightMm = template.heightMm,
        marginMm = 5f,
        gapXMm = 0f,
        gapYMm = 0f,
        orientation = orientation,
        copies = copies.coerceIn(1, 50),
        showQr = template.fields.contains(LabelField.QR),
        showCode = template.fields.contains(LabelField.CODE),
    )
}
