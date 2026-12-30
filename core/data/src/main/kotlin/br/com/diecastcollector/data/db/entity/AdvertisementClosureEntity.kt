package br.com.diecastcollector.data.db.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Tabela `advertisement_closure` (SPEC 039): histórico append-only de encerramentos.
 *
 * `ad_id` CASCADE só existe para o hipotético caso de exclusão de anúncio (não há exclusão
 * na aplicação); `negotiation_id` SET NULL preserva o histórico se a negociação deixar de
 * existir. `reason`/`closed_at` nulos representam legado ou registro de ação antiga.
 */
@Entity(
    tableName = "advertisement_closure",
    foreignKeys = [
        ForeignKey(
            entity = AdvertisementEntity::class,
            parentColumns = ["id"],
            childColumns = ["ad_id"],
            onDelete = ForeignKey.CASCADE,
        ),
        ForeignKey(
            entity = NegotiationEntity::class,
            parentColumns = ["id"],
            childColumns = ["negotiation_id"],
            onDelete = ForeignKey.SET_NULL,
        ),
    ],
    indices = [
        Index(value = ["ad_id"]),
        Index(value = ["negotiation_id"]),
    ],
)
public data class AdvertisementClosureEntity(
    @PrimaryKey
    @ColumnInfo(name = "id")
    val id: String,
    @ColumnInfo(name = "ad_id")
    val adId: String,
    @ColumnInfo(name = "reason")
    val reason: String? = null,
    @ColumnInfo(name = "description")
    val description: String? = null,
    @ColumnInfo(name = "closed_at")
    val closedAt: Long? = null,
    @ColumnInfo(name = "negotiation_id")
    val negotiationId: String? = null,
)
