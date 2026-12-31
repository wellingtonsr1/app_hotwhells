package br.com.diecastcollector.data.db.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Tabela `negotiation_snapshot_item` (SPEC 040): itens congelados do snapshot, por papel.
 * `UNIQUE(negotiation_id, role, sort_order)`; `quantity >= 1`.
 */
@Entity(
    tableName = "negotiation_snapshot_item",
    foreignKeys = [
        ForeignKey(
            entity = NegotiationSnapshotEntity::class,
            parentColumns = ["negotiation_id"],
            childColumns = ["negotiation_id"],
            onDelete = ForeignKey.RESTRICT,
        ),
    ],
    indices = [
        Index(value = ["negotiation_id", "role", "sort_order"], unique = true),
    ],
)
public data class NegotiationSnapshotItemEntity(
    @PrimaryKey
    @ColumnInfo(name = "id")
    val id: String,
    @ColumnInfo(name = "negotiation_id")
    val negotiationId: String,
    @ColumnInfo(name = "role")
    val role: String,
    @ColumnInfo(name = "sort_order")
    val sortOrder: Int,
    @ColumnInfo(name = "exemplar_id")
    val exemplarId: String?,
    @ColumnInfo(name = "internal_code")
    val internalCode: String?,
    @ColumnInfo(name = "model_name")
    val modelName: String?,
    @ColumnInfo(name = "manufacturer_name")
    val manufacturerName: String?,
    @ColumnInfo(name = "series_name")
    val seriesName: String?,
    @ColumnInfo(name = "scale")
    val scale: String?,
    @ColumnInfo(name = "manufacturer_code")
    val manufacturerCode: String?,
    @ColumnInfo(name = "color_name")
    val colorName: String?,
    @ColumnInfo(name = "variant_name")
    val variantName: String?,
    @ColumnInfo(name = "condition")
    val condition: String?,
    @ColumnInfo(name = "quantity", defaultValue = "1")
    val quantity: Int = 1,
    @ColumnInfo(name = "estimated_value_cents")
    val estimatedValueCents: Long?,
    @ColumnInfo(name = "estimated_value_date")
    val estimatedValueDate: String?,
    @ColumnInfo(name = "notes")
    val notes: String?,
    @ColumnInfo(name = "photo_snapshot_path")
    val photoSnapshotPath: String?,
    @ColumnInfo(name = "photo_sha256")
    val photoSha256: String?,
    @ColumnInfo(name = "photo_unavailable", defaultValue = "0")
    val photoUnavailable: Boolean = false,
) {
    init {
        require(quantity >= 1) { "Quantidade do item deve ser maior que zero." }
    }
}
