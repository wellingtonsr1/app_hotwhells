package br.com.diecastcollector.data.db

/**
 * Única fonte da verdade para as tabelas do esquema atual (Spec 033, D-03/II.5).
 *
 * Reutilizado por backup e verificação de integridade para evitar duplicação de regra.
 */
public object DatabaseSchema {
    public const val EXPECTED_VERSION: Int = AppDatabase.VERSION

    /** Tabelas do modelo presentes no schema atual. */
    public val TABLES: List<String> = listOf(
        "manufacturer", "brand", "real_vehicle", "color", "car_model", "series",
        "variant", "variant_secondary_color", "exemplar", "photo", "location",
        "movement", "acquisition", "valuation", "collection", "collection_item",
        "wishlist_item", "negotiation", "negotiation_event", "recognition_result",
        "history_entry", "app_setting", "search_index", "duplicate_offer",
        "rarity_type", "rarity_type_manufacturer", "rarity_classification",
        "rarity_source", "rarity_classification_photo",
        "advertisement", "advertisement_item", "advertisement_payment",
        "advertisement_closure",
        "negotiation_snapshot", "negotiation_snapshot_item",
        "negotiation_receipt", "negotiation_receipt_revision",
    )

    /** Tabelas exportadas em JSON/CSV; `search_index` é derivado e fica de fora. */
    public val EXPORT_TABLES: List<String> = TABLES.filter { it != "search_index" }

    /** Ordem topológica usada no modo mesclar: pais antes dos filhos. */
    public val MERGE_ORDER: List<String> = listOf(
        "manufacturer", "brand", "real_vehicle", "color", "car_model", "series",
        "location", "variant", "variant_secondary_color", "exemplar", "photo",
        "acquisition", "valuation", "movement", "collection", "collection_item",
        "wishlist_item", "negotiation", "negotiation_event", "recognition_result",
        "history_entry", "app_setting", "duplicate_offer",
        "rarity_type", "rarity_type_manufacturer", "rarity_classification",
        "rarity_source", "rarity_classification_photo",
        "advertisement", "advertisement_item", "advertisement_payment",
        "advertisement_closure",
        "negotiation_snapshot", "negotiation_snapshot_item",
        "negotiation_receipt", "negotiation_receipt_revision",
    )

    /** Colunas da chave primária de cada tabela (só as que importam ao mesclar). */
    public val PRIMARY_KEYS: Map<String, List<String>> = mapOf(
        "variant_secondary_color" to listOf("variant_id", "color_id"),
        "rarity_type_manufacturer" to listOf("rarity_type_id", "manufacturer_id"),
        "rarity_classification_photo" to listOf("classification_id", "photo_id"),
        "advertisement_payment" to listOf("ad_id", "method"),
        "advertisement_closure" to listOf("id"),
        "app_setting" to listOf("key"),
        "negotiation_snapshot" to listOf("negotiation_id"),
    ).withDefault { listOf("id") }

    /**
     * Chave natural das entidades de catálogo: se já existir no banco atual, a linha do
     * backup é mapeada para a existente em vez de duplicada.
     */
    public val NATURAL_KEYS: Map<String, List<String>> = mapOf(
        "manufacturer" to listOf("name"),
        "brand" to listOf("manufacturer_id", "name"),
        "color" to listOf("name"),
        "car_model" to listOf("manufacturer_id", "name", "scale"),
    )
}
