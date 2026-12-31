package br.com.diecastcollector.data.db.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.PrimaryKey

/**
 * Tabela `negotiation_snapshot` (SPEC 040): conteúdo congelado de uma negociação.
 * Imutável após criação; exclusão apenas em exclusão total de dados.
 */
@Entity(
    tableName = "negotiation_snapshot",
    foreignKeys = [
        ForeignKey(
            entity = NegotiationEntity::class,
            parentColumns = ["id"],
            childColumns = ["negotiation_id"],
            onDelete = ForeignKey.RESTRICT,
        ),
    ],
)
public data class NegotiationSnapshotEntity(
    @PrimaryKey
    @ColumnInfo(name = "negotiation_id")
    val negotiationId: String,
    @ColumnInfo(name = "source")
    val source: String,
    @ColumnInfo(name = "captured_at")
    val capturedAt: Long,
    @ColumnInfo(name = "negotiation_type")
    val negotiationType: String,
    @ColumnInfo(name = "negotiation_status")
    val negotiationStatus: String,
    @ColumnInfo(name = "started_at")
    val startedAt: Long,
    @ColumnInfo(name = "closed_at")
    val closedAt: Long,
    @ColumnInfo(name = "counterparty")
    val counterparty: String?,
    @ColumnInfo(name = "channel")
    val channel: String?,
    @ColumnInfo(name = "amount_cents")
    val amountCents: Long?,
    @ColumnInfo(name = "currency")
    val currency: String?,
    @ColumnInfo(name = "notes")
    val notes: String?,
    @ColumnInfo(name = "delivered_exemplar_id")
    val deliveredExemplarId: String?,
    @ColumnInfo(name = "received_exemplar_id")
    val receivedExemplarId: String?,
    @ColumnInfo(name = "row_version", defaultValue = "0")
    val rowVersion: Long = 0L,
)
