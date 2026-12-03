package br.com.diecastcollector.feature.help

/**
 * Identificadores de ajuda rápida usados pelos formulários (T1035, FR-1012).
 *
 * Cada constante é o `elementos:` do manual — o texto continua vindo **só** de
 * `docs/manual/MANUAL_USUARIO_COMPLETO.md`. [ElementIdsContractTest] garante que todo
 * identificador usado por uma tela existe no pacote e que nenhum elemento publicado fica
 * sem botão. Nomear um elemento aqui não escreve ajuda em código (FR-1011).
 */
public object HelpElementIds {
    // 08 — Cadastro inicial
    public const val CREATE_MANUFACTURER: String = "create-manufacturer"
    public const val CREATE_MODEL: String = "create-model"
    public const val CREATE_SCALE: String = "create-scale"

    // 09 — Formulário de variante e primeiro exemplar
    public const val VARIANT_FORM_COLOR: String = "variant-form-color"
    public const val VARIANT_FORM_YEAR: String = "variant-form-year"
    public const val VARIANT_FORM_SERIES: String = "variant-form-series"
    public const val EXEMPLAR_FORM_CONDITION: String = "exemplar-form-condition"

    // 11 — Edição de modelo
    public const val MODEL_FORM_NAME: String = "model-form-name"
    public const val MODEL_FORM_SCALE: String = "model-form-scale"
    public const val MODEL_FORM_BODY: String = "model-form-body"
    public const val MODEL_FORM_MATERIAL: String = "model-form-material"
    public const val MODEL_FORM_COUNTRY: String = "model-form-country"
    public const val MODEL_FORM_NOTES: String = "model-form-notes"
    public const val MODEL_FORM_REAL_VEHICLE: String = "model-form-real-vehicle"

    // 12 — Edição de variante
    public const val VARIANT_EDIT_COLOR: String = "variant-edit-color"
    public const val VARIANT_EDIT_YEAR: String = "variant-edit-year"

    // 13 — Adicionar exemplar
    public const val EXEMPLAR_ADD_CONDITION: String = "exemplar-add-condition"
    public const val EXEMPLAR_ADD_LOCATION: String = "exemplar-add-location"
    public const val EXEMPLAR_ADD_PRICE: String = "exemplar-add-price"
    public const val EXEMPLAR_ADD_SHIPPING: String = "exemplar-add-shipping"
    public const val EXEMPLAR_ADD_DISCOUNT: String = "exemplar-add-discount"
    public const val EXEMPLAR_ADD_PURCHASE_DATE: String = "exemplar-add-purchase-date"
    public const val EXEMPLAR_ADD_STORE: String = "exemplar-add-store"
    public const val EXEMPLAR_ADD_NOTES: String = "exemplar-add-notes"

    /** Todos os identificadores usados por alguma tela; a ordem é a do manual. */
    public val all: List<String> = listOf(
        CREATE_MANUFACTURER, CREATE_MODEL, CREATE_SCALE,
        VARIANT_FORM_COLOR, VARIANT_FORM_YEAR, VARIANT_FORM_SERIES, EXEMPLAR_FORM_CONDITION,
        MODEL_FORM_NAME, MODEL_FORM_SCALE, MODEL_FORM_BODY, MODEL_FORM_MATERIAL,
        MODEL_FORM_COUNTRY, MODEL_FORM_NOTES, MODEL_FORM_REAL_VEHICLE,
        VARIANT_EDIT_COLOR, VARIANT_EDIT_YEAR,
        EXEMPLAR_ADD_CONDITION, EXEMPLAR_ADD_LOCATION, EXEMPLAR_ADD_PRICE,
        EXEMPLAR_ADD_SHIPPING, EXEMPLAR_ADD_DISCOUNT, EXEMPLAR_ADD_PURCHASE_DATE,
        EXEMPLAR_ADD_STORE, EXEMPLAR_ADD_NOTES,
    )
}
