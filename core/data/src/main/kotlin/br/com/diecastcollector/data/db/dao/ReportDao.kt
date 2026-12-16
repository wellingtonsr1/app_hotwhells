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
        """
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
        ORDER BY mf.name COLLATE NOCASE, cm.name COLLATE NOCASE, e.internal_code
        """,
    )
    public fun observePopulation(): Flow<List<ReportPopulationRow>>
}
