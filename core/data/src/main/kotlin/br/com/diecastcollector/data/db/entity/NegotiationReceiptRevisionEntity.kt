package br.com.diecastcollector.data.db.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Tabela `negotiation_receipt_revision` (SPEC 040): cada emissão confirmada gera uma
 * revisão imutável. `request_id` é único (idempotência); `(receipt_id, revision_number)`
 * é único e sequencial 1..N.
 */
@Entity(
    tableName = "negotiation_receipt_revision",
    foreignKeys = [
        ForeignKey(
            entity = NegotiationReceiptEntity::class,
            parentColumns = ["id"],
            childColumns = ["receipt_id"],
            onDelete = ForeignKey.RESTRICT,
        ),
    ],
    indices = [
        Index(value = ["receipt_id", "revision_number"], unique = true),
        Index(value = ["request_id"], unique = true),
    ],
)
public data class NegotiationReceiptRevisionEntity(
    @PrimaryKey
    @ColumnInfo(name = "id")
    val id: String,
    @ColumnInfo(name = "request_id")
    val requestId: String,
    @ColumnInfo(name = "receipt_id")
    val receiptId: String,
    @ColumnInfo(name = "revision_number")
    val revisionNumber: Int,
    @ColumnInfo(name = "issued_at")
    val issuedAt: Long,
    @ColumnInfo(name = "format")
    val format: String,
    @ColumnInfo(name = "snapshot_source")
    val snapshotSource: String,
    @ColumnInfo(name = "include_photos", defaultValue = "1")
    val includePhotos: Boolean = true,
    @ColumnInfo(name = "include_values", defaultValue = "1")
    val includeValues: Boolean = true,
    @ColumnInfo(name = "include_participants", defaultValue = "0")
    val includeParticipants: Boolean = false,
    @ColumnInfo(name = "include_notes", defaultValue = "1")
    val includeNotes: Boolean = true,
    @ColumnInfo(name = "include_manufacturer_code", defaultValue = "1")
    val includeManufacturerCode: Boolean = true,
    @ColumnInfo(name = "include_series", defaultValue = "1")
    val includeSeries: Boolean = true,
    @ColumnInfo(name = "include_scale", defaultValue = "1")
    val includeScale: Boolean = true,
    @ColumnInfo(name = "include_color", defaultValue = "1")
    val includeColor: Boolean = true,
    @ColumnInfo(name = "include_variant", defaultValue = "1")
    val includeVariant: Boolean = true,
    @ColumnInfo(name = "include_condition", defaultValue = "1")
    val includeCondition: Boolean = true,
    @ColumnInfo(name = "include_app_branding", defaultValue = "1")
    val includeAppBranding: Boolean = true,
    @ColumnInfo(name = "display_name")
    val displayName: String?,
    @ColumnInfo(name = "collection_name")
    val collectionName: String?,
    @ColumnInfo(name = "alias")
    val alias: String?,
    @ColumnInfo(name = "logo_snapshot_path")
    val logoSnapshotPath: String?,
    @ColumnInfo(name = "logo_sha256")
    val logoSha256: String?,
    @ColumnInfo(name = "content_hash")
    val contentHash: String,
) {
    init {
        require(revisionNumber >= 1) { "Número de revisão deve ser maior que zero." }
    }
}
