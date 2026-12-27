package br.com.diecastcollector.data.db.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Tabela `advertisement_item` (spec 038, data-model.md).
 *
 * `ad_id` CASCADE (item não vive sem anúncio); `exemplar_id` RESTRICT (exemplar com anúncio
 * não é apagado sem decisão explícita, FR-043); `photo_id` SET NULL (foto apagada deixa o
 * anúncio válido sem foto).
 */
@Entity(
    tableName = "advertisement_item",
    foreignKeys = [
        ForeignKey(
            entity = AdvertisementEntity::class,
            parentColumns = ["id"],
            childColumns = ["ad_id"],
            onDelete = ForeignKey.CASCADE,
        ),
        ForeignKey(
            entity = ExemplarEntity::class,
            parentColumns = ["id"],
            childColumns = ["exemplar_id"],
            onDelete = ForeignKey.RESTRICT,
        ),
        ForeignKey(
            entity = PhotoEntity::class,
            parentColumns = ["id"],
            childColumns = ["photo_id"],
            onDelete = ForeignKey.SET_NULL,
        ),
    ],
    indices = [
        Index(value = ["ad_id", "exemplar_id"], unique = true),
        Index(value = ["exemplar_id"]),
        Index(value = ["photo_id"]),
    ],
)
public data class AdvertisementItemEntity(
    @PrimaryKey
    @ColumnInfo(name = "id")
    val id: String,
    @ColumnInfo(name = "ad_id")
    val adId: String,
    @ColumnInfo(name = "exemplar_id")
    val exemplarId: String,
    @ColumnInfo(name = "photo_id")
    val photoId: String? = null,
    @ColumnInfo(name = "unit_price_cents")
    val unitPriceCents: Long? = null,
    @ColumnInfo(name = "quantity", defaultValue = "1")
    val quantity: Int = 1,
    @ColumnInfo(name = "sort_order", defaultValue = "0")
    val sortOrder: Int = 0,
)
