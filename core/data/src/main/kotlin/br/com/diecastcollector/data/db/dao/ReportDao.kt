package br.com.diecastcollector.data.db.dao

import androidx.room.ColumnInfo
import androidx.room.Dao
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

/**
 * Linha base dos relatórios (FR-6329, FR-6300, PD-01).
 *
 * Junta exemplar, variante, modelo, fabricante, série, localização, cor, aquisição,
 * última avaliação, oferta e negociação ativa em uma consulta só. Não há filtro de
 * `status`: todos os status entram, e as saídas são identificadas pela coluna `status`.
 */
public data class ReportPopulationRow(
    @ColumnInfo(name = "exemplar_id") val exemplarId: String,
    @ColumnInfo(name = "internal_code") val internalCode: String,
    @ColumnInfo(name = "condition") val condition: String,
    @ColumnInfo(name = "status") val status: String,
    @ColumnInfo(name = "location_id") val locationId: String?,
    @ColumnInfo(name = "location_name") val locationName: String?,
    @ColumnInfo(name = "variant_id") val variantId: String,
    @ColumnInfo(name = "model_id") val modelId: String,
    @ColumnInfo(name = "model_name") val modelName: String,
    @ColumnInfo(name = "manufacturer_id") val manufacturerId: String,
    @ColumnInfo(name = "manufacturer_name") val manufacturerName: String,
    @ColumnInfo(name = "series_id") val seriesId: String?,
    @ColumnInfo(name = "series_name") val seriesName: String?,
    @ColumnInfo(name = "scale") val scale: String,
    @ColumnInfo(name = "color_name") val colorName: String?,
    @ColumnInfo(name = "release_year") val releaseYear: Int?,
    @ColumnInfo(name = "acquisition_date") val acquisitionDate: String?,
    @ColumnInfo(name = "acquisition_price_cents") val acquisitionPriceCents: Long?,
    @ColumnInfo(name = "acquisition_shipping_cents") val acquisitionShippingCents: Long?,
    @ColumnInfo(name = "acquisition_discount_cents") val acquisitionDiscountCents: Long?,
    @ColumnInfo(name = "valuation_value_cents") val valuationValueCents: Long?,
    @ColumnInfo(name = "valuation_date") val valuationDate: String?,
    @ColumnInfo(name = "valuation_source") val valuationSource: String?,
    @ColumnInfo(name = "offer_availability") val offerAvailability: String?,
    @ColumnInfo(name = "offer_asking_price_cents") val offerAskingPriceCents: Long?,
    @ColumnInfo(name = "active_negotiation_type") val activeNegotiationType: String?,
    @ColumnInfo(name = "active_negotiation_status") val activeNegotiationStatus: String?,
    @ColumnInfo(name = "primary_photo_path") val primaryPhotoPath: String?,
)

/** Item de coleção para o RF06: posse `OWNED`, rótulo e alvo arquivado/ausente (RC-11). */
public data class CompletionItemRow(
    @ColumnInfo(name = "id") val id: String,
    @ColumnInfo(name = "collection_id") val collectionId: String,
    @ColumnInfo(name = "variant_id") val variantId: String?,
    @ColumnInfo(name = "model_id") val modelId: String?,
    @ColumnInfo(name = "expected") val expected: Int,
    @ColumnInfo(name = "non_collectible") val nonCollectible: Int,
    @ColumnInfo(name = "label") val label: String,
    @ColumnInfo(name = "owned") val owned: Int,
    @ColumnInfo(name = "photo_path") val photoPath: String?,
    @ColumnInfo(name = "target_missing") val targetMissing: Int,
    @ColumnInfo(name = "series_id") val seriesId: String?,
)

/** Série ativa com fabricante, para a lista de séries sem definição (FR-6136). */
public data class ActiveSeriesRow(
    @ColumnInfo(name = "id") val id: String,
    @ColumnInfo(name = "name") val name: String,
    @ColumnInfo(name = "manufacturer_name") val manufacturerName: String,
)

/** Projeção base da população, compartilhada pela consulta completa e pela paginada. */
private const val REPORT_POPULATION_SELECT = """
        SELECT e.id AS exemplar_id,
               e.internal_code AS internal_code,
               e.condition AS condition,
               e.status AS status,
               e.location_id AS location_id,
               loc.name AS location_name,
               v.id AS variant_id,
               cm.id AS model_id,
               cm.name AS model_name,
               mf.id AS manufacturer_id,
               mf.name AS manufacturer_name,
               s.id AS series_id,
               s.name AS series_name,
               cm.scale AS scale,
               c.name AS color_name,
               v.release_year AS release_year,
               a.date AS acquisition_date,
               a.price_cents AS acquisition_price_cents,
               a.shipping_cents AS acquisition_shipping_cents,
               a.discount_cents AS acquisition_discount_cents,
               val.value_cents AS valuation_value_cents,
               val.date AS valuation_date,
               val.source AS valuation_source,
               o.availability AS offer_availability,
               o.asking_price_cents AS offer_asking_price_cents,
               n.type AS active_negotiation_type,
               n.status AS active_negotiation_status,
               (SELECT p.path
                FROM photo p
                WHERE p.exemplar_id = e.id
                ORDER BY (1 - p.is_primary), p.sort_order, p.captured_at
                LIMIT 1) AS primary_photo_path
        FROM exemplar e
        JOIN variant v ON v.id = e.variant_id
        JOIN car_model cm ON cm.id = v.model_id
        JOIN manufacturer mf ON mf.id = cm.manufacturer_id
        LEFT JOIN series s ON s.id = v.series_id
        LEFT JOIN location loc ON loc.id = e.location_id
        LEFT JOIN color c ON c.id = v.primary_color_id
        LEFT JOIN acquisition a ON a.exemplar_id = e.id
        LEFT JOIN valuation val ON val.id = (
            SELECT v2.id FROM valuation v2
            WHERE v2.exemplar_id = e.id
            ORDER BY v2.date DESC, v2.created_at DESC
            LIMIT 1
        )
        LEFT JOIN duplicate_offer o ON o.exemplar_id = e.id
        LEFT JOIN negotiation n ON n.id = (
            SELECT n2.id FROM negotiation n2
            WHERE n2.exemplar_id = e.id AND n2.status IN ('OPEN', 'RESERVED')
            ORDER BY n2.started_at DESC
            LIMIT 1
        )
"""

@Dao
public interface ReportDao {

    /**
     * População de todos os relatórios: todos os exemplares, de todos os status.
     *
     * A última avaliação segue `date DESC, created_at DESC` (mesma ordem do `ValuationDao`).
     * A foto principal segue a prioridade do catálogo (`is_primary`, `sort_order`,
     * `captured_at`). Oferta e negociação ativa vêm na mesma linha, sem N+1.
     */
    @Query(
        "$REPORT_POPULATION_SELECT " +
            "ORDER BY mf.name COLLATE NOCASE, cm.name COLLATE NOCASE, e.internal_code, e.id",
    )
    public fun observePopulation(): Flow<List<ReportPopulationRow>>

    /** Página da população (A-01), com `e.id` como desempate estável. */
    @Query(
        "$REPORT_POPULATION_SELECT " +
            "ORDER BY mf.name COLLATE NOCASE, cm.name COLLATE NOCASE, e.internal_code, e.id " +
            "LIMIT :limit OFFSET :offset",
    )
    public fun observePopulationPage(limit: Int, offset: Int): Flow<List<ReportPopulationRow>>

    /**
     * Itens das coleções ativas para o RF06. Mesma regra de posse do `CollectionItemDao`
     * (`OWNED`, variante ou modelo inteiro) e marca de alvo arquivado/ausente (FR-6133).
     */
    @Query(
        """
        SELECT i.id AS id,
               i.collection_id AS collection_id,
               i.variant_id AS variant_id,
               i.model_id AS model_id,
               i.expected AS expected,
               i.non_collectible AS non_collectible,
               COALESCE(
                   mf.name || ' · ' || cm.name || COALESCE(' · ' || c.name, ''),
                   cm.name,
                   ''
               ) AS label,
               (SELECT COUNT(*) FROM exemplar e
                WHERE e.status = 'OWNED' AND e.variant_id = i.variant_id)
             + (SELECT COUNT(*) FROM exemplar e
                JOIN variant v ON v.id = e.variant_id
                WHERE e.status = 'OWNED' AND v.model_id = i.model_id) AS owned,
               (SELECT p.path
                FROM photo p
                JOIN exemplar e ON e.id = p.exemplar_id
                WHERE e.status = 'OWNED'
                  AND (e.variant_id = i.variant_id
                       OR e.variant_id IN (SELECT vx.id FROM variant vx
                                           WHERE vx.model_id = i.model_id))
                ORDER BY (1 - p.is_primary), p.sort_order, p.captured_at
                LIMIT 1) AS photo_path,
               CASE
                   WHEN i.variant_id IS NOT NULL AND NOT EXISTS (
                       SELECT 1 FROM variant vx
                       WHERE vx.id = i.variant_id AND vx.archived_at IS NULL
                   ) THEN 1
                   WHEN i.model_id IS NOT NULL AND NOT EXISTS (
                       SELECT 1 FROM car_model mx
                       WHERE mx.id = i.model_id AND mx.archived_at IS NULL
                   ) THEN 1
                   ELSE 0
               END AS target_missing,
               COALESCE(
                   v.series_id,
                   (SELECT vx.series_id FROM variant vx WHERE vx.model_id = i.model_id LIMIT 1)
               ) AS series_id
        FROM collection_item i
        JOIN collection col ON col.id = i.collection_id AND col.archived_at IS NULL
        LEFT JOIN variant v ON v.id = i.variant_id
        LEFT JOIN car_model cm ON cm.id = COALESCE(i.model_id, v.model_id)
        LEFT JOIN manufacturer mf ON mf.id = cm.manufacturer_id
        LEFT JOIN color c ON c.id = v.primary_color_id
        ORDER BY label COLLATE NOCASE
        """,
    )
    public fun observeCompletionItems(): Flow<List<CompletionItemRow>>

    /** Séries ativas com o fabricante, para o RF06 (FR-6136). */
    @Query(
        """
        SELECT s.id AS id, s.name AS name, mf.name AS manufacturer_name
        FROM series s
        JOIN manufacturer mf ON mf.id = s.manufacturer_id
        WHERE s.archived_at IS NULL
        ORDER BY mf.name COLLATE NOCASE, s.name COLLATE NOCASE
        """,
    )
    public fun observeActiveSeries(): Flow<List<ActiveSeriesRow>>
}
