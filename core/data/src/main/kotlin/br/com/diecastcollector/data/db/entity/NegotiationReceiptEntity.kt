package br.com.diecastcollector.data.db.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Tabela `negotiation_receipt` (SPEC 040): identidade lógica única do comprovante de uma
 * negociação. `display_code` = `CP-` + 12 hex maiúsculos do UUID; `row_version` controla
 * concorrência; sem `DELETE` pela interface.
 */
@Entity(
    tableName = "negotiation_receipt",
    foreignKeys = [
        ForeignKey(
            entity = NegotiationEntity::class,
            parentColumns = ["id"],
            childColumns = ["negotiation_id"],
            onDelete = ForeignKey.RESTRICT,
        ),
    ],
    indices = [
        Index(value = ["negotiation_id"], unique = true),
        Index(value = ["display_code"], unique = true),
    ],
)
public data class NegotiationReceiptEntity(
    @PrimaryKey
    @ColumnInfo(name = "id")
    val id: String,
    @ColumnInfo(name = "negotiation_id")
    val negotiationId: String,
    @ColumnInfo(name = "display_code")
    val displayCode: String,
    @ColumnInfo(name = "created_at")
    val createdAt: Long,
    @ColumnInfo(name = "updated_at")
    val updatedAt: Long,
    @ColumnInfo(name = "current_revision", defaultValue = "1")
    val currentRevision: Int = 1,
    @ColumnInfo(name = "row_version", defaultValue = "0")
    val rowVersion: Long = 0L,
)
