package br.com.diecastcollector.data.db.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Classificação de raridade (FR-3060–FR-3065; data-model.md §3.3).
 *
 * Sempre aponta para uma variante; `exemplar_id` só existe para tipos de escopo EXEMPLAR
 * (Error Car). A unicidade por tipo e alvo é feita por índices parciais criados no callback
 * do banco, que o `@Index` do Room não representa.
 */
@Entity(
    tableName = "rarity_classification",
    foreignKeys = [
        ForeignKey(
            entity = RarityTypeEntity::class,
            parentColumns = ["id"],
            childColumns = ["rarity_type_id"],
            onDelete = ForeignKey.RESTRICT,
        ),
        ForeignKey(
            entity = VariantEntity::class,
            parentColumns = ["id"],
            childColumns = ["variant_id"],
            onDelete = ForeignKey.RESTRICT,
        ),
        ForeignKey(
            entity = ExemplarEntity::class,
            parentColumns = ["id"],
            childColumns = ["exemplar_id"],
            onDelete = ForeignKey.RESTRICT,
        ),
        ForeignKey(
            entity = SeriesEntity::class,
            parentColumns = ["id"],
            childColumns = ["series_id"],
            onDelete = ForeignKey.RESTRICT,
        ),
        ForeignKey(
            entity = ManufacturerEntity::class,
            parentColumns = ["id"],
            childColumns = ["manufacturer_id"],
            onDelete = ForeignKey.RESTRICT,
        ),
    ],
    indices = [
        Index(value = ["variant_id"]),
        Index(value = ["exemplar_id"]),
        Index(value = ["rarity_type_id"]),
        Index(value = ["status"]),
        Index(value = ["series_id"]),
        Index(value = ["manufacturer_id"]),
    ],
)
public data class RarityClassificationEntity(
    @PrimaryKey
    @ColumnInfo(name = "id")
    val id: String,
    @ColumnInfo(name = "rarity_type_id")
    val rarityTypeId: String,
    @ColumnInfo(name = "variant_id")
    val variantId: String,
    @ColumnInfo(name = "exemplar_id")
    val exemplarId: String? = null,
    @ColumnInfo(name = "status")
    val status: String,
    @ColumnInfo(name = "edition_name")
    val editionName: String? = null,
    @ColumnInfo(name = "series_id")
    val seriesId: String? = null,
    @ColumnInfo(name = "year")
    val year: Int? = null,
    @ColumnInfo(name = "manufacturer_id")
    val manufacturerId: String? = null,
    @ColumnInfo(name = "edition_code")
    val editionCode: String? = null,
    @ColumnInfo(name = "production_quantity")
    val productionQuantity: Int? = null,
    @ColumnInfo(name = "region")
    val region: String? = null,
    @ColumnInfo(name = "event_name")
    val eventName: String? = null,
    @ColumnInfo(name = "store_name")
    val storeName: String? = null,
    @ColumnInfo(name = "special_features")
    val specialFeatures: String? = null,
    @ColumnInfo(name = "notes")
    val notes: String? = null,
    @ColumnInfo(name = "created_at")
    val createdAt: Long,
    @ColumnInfo(name = "updated_at")
    val updatedAt: Long,
)
