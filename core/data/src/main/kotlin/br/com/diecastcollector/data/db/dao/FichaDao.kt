package br.com.diecastcollector.data.db.dao

import androidx.room.ColumnInfo
import androidx.room.Dao
import androidx.room.Query

/**
 * Linha da ficha do exemplar (spec 037, data-model.md).
 *
 * Junta exemplar, variante, modelo, fabricante, série, cor, localização, aquisição, última
 * avaliação e existência de negociação aberta. Somente leitura.
 */
public data class FichaRow(
    @ColumnInfo(name = "exemplar_id") val exemplarId: String,
    @ColumnInfo(name = "internal_code") val internalCode: String,
    @ColumnInfo(name = "status") val status: String,
    @ColumnInfo(name = "condition") val condition: String,
    @ColumnInfo(name = "packaging_condition") val packagingCondition: String?,
    @ColumnInfo(name = "notes") val notes: String?,
    @ColumnInfo(name = "location_id") val locationId: String?,
    @ColumnInfo(name = "location_name") val locationName: String?,
    @ColumnInfo(name = "manufacturer_name") val manufacturerName: String,
    @ColumnInfo(name = "model_name") val modelName: String,
    @ColumnInfo(name = "variant_name") val variantName: String?,
    @ColumnInfo(name = "release_year") val releaseYear: Int?,
    @ColumnInfo(name = "series_name") val seriesName: String?,
    @ColumnInfo(name = "series_number") val seriesNumber: String?,
    @ColumnInfo(name = "collection_number") val collectionNumber: String?,
    @ColumnInfo(name = "acquisition_date") val acquisitionDate: String?,
    @ColumnInfo(name = "acquisition_price_cents") val acquisitionPriceCents: Long?,
    @ColumnInfo(name = "acquisition_shipping_cents") val acquisitionShippingCents: Long?,
    @ColumnInfo(name = "acquisition_discount_cents") val acquisitionDiscountCents: Long?,
    @ColumnInfo(name = "valuation_value_cents") val valuationValueCents: Long?,
    @ColumnInfo(name = "valuation_date") val valuationDate: String?,
    @ColumnInfo(name = "valuation_source") val valuationSource: String?,
    @ColumnInfo(name = "negotiation_open") val negotiationOpen: Boolean,
)

/** Foto do exemplar na ordem da galeria (principal primeiro). */
public data class FichaPhotoRow(
    @ColumnInfo(name = "photo_id") val photoId: String,
    @ColumnInfo(name = "angle") val angle: String,
    @ColumnInfo(name = "path") val path: String,
    @ColumnInfo(name = "is_primary") val isPrimary: Boolean,
    @ColumnInfo(name = "width") val width: Int?,
    @ColumnInfo(name = "height") val height: Int?,
)

/** Nó de localização para montar o caminho atual sem N+1. */
public data class FichaLocationRow(
    @ColumnInfo(name = "id") val id: String,
    @ColumnInfo(name = "name") val name: String,
    @ColumnInfo(name = "parent_id") val parentId: String?,
)

/**
 * Consultas somente leitura da ficha (spec 037, R-001, FR-005).
 *
 * Nenhum método de escrita: o compartilhamento não altera o acervo.
 */
@Dao
public interface FichaDao {

    @Query(
        """
        SELECT e.id AS exemplar_id,
               e.internal_code AS internal_code,
               e.status AS status,
               e.condition AS condition,
               e.packaging_condition AS packaging_condition,
               e.notes AS notes,
               e.location_id AS location_id,
               loc.name AS location_name,
               mf.name AS manufacturer_name,
               m.name AS model_name,
               c.name AS variant_name,
               v.release_year AS release_year,
               s.name AS series_name,
               v.series_number AS series_number,
               v.collection_number AS collection_number,
               a.date AS acquisition_date,
               a.price_cents AS acquisition_price_cents,
               a.shipping_cents AS acquisition_shipping_cents,
               a.discount_cents AS acquisition_discount_cents,
               val.value_cents AS valuation_value_cents,
               val.date AS valuation_date,
               val.source AS valuation_source,
               EXISTS(
                   SELECT 1 FROM negotiation n
                   WHERE n.exemplar_id = e.id AND n.status IN ('OPEN', 'RESERVED')
               ) AS negotiation_open
        FROM exemplar e
        JOIN variant v ON v.id = e.variant_id
        JOIN car_model m ON m.id = v.model_id
        JOIN manufacturer mf ON mf.id = m.manufacturer_id
        LEFT JOIN series s ON s.id = v.series_id
        LEFT JOIN color c ON c.id = v.primary_color_id
        LEFT JOIN location loc ON loc.id = e.location_id
        LEFT JOIN acquisition a ON a.exemplar_id = e.id
        LEFT JOIN valuation val ON val.id = (
            SELECT vv.id FROM valuation vv
            WHERE vv.exemplar_id = e.id
            ORDER BY vv.date DESC, vv.created_at DESC
            LIMIT 1
        )
        WHERE e.id = :exemplarId
        """,
    )
    public suspend fun loadExemplar(exemplarId: String): FichaRow?

    @Query(
        """
        SELECT id AS photo_id,
               angle AS angle,
               path AS path,
               is_primary AS is_primary,
               width AS width,
               height AS height
        FROM photo
        WHERE exemplar_id = :exemplarId
        ORDER BY is_primary DESC, sort_order ASC, captured_at ASC
        """,
    )
    public suspend fun loadPhotos(exemplarId: String): List<FichaPhotoRow>

    /** Todas as localizações (inclusive arquivadas) para montar o caminho atual. */
    @Query("SELECT id, name, parent_id FROM location")
    public suspend fun loadLocations(): List<FichaLocationRow>
}
