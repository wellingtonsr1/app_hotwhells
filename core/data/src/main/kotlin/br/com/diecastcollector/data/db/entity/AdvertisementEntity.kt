package br.com.diecastcollector.data.db.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Tabela `advertisement` (spec 038, data-model.md).
 *
 * Dados comerciais do anúncio, separados do exemplar. O estado (`status`) é independente
 * da situação do acervo e da negociação existente.
 */
@Entity(
    tableName = "advertisement",
    foreignKeys = [
        ForeignKey(
            entity = NegotiationEntity::class,
            parentColumns = ["id"],
            childColumns = ["closed_negotiation_id"],
            onDelete = ForeignKey.SET_NULL,
        ),
    ],
    indices = [
        Index(value = ["status"]),
        Index(value = ["updated_at"]),
        Index(value = ["closed_negotiation_id"]),
    ],
)
public data class AdvertisementEntity(
    @PrimaryKey
    @ColumnInfo(name = "id")
    val id: String,
    @ColumnInfo(name = "kind")
    val kind: String,
    @ColumnInfo(name = "status", defaultValue = "AVAILABLE")
    val status: String = "AVAILABLE",
    @ColumnInfo(name = "template")
    val template: String,
    @ColumnInfo(name = "format", defaultValue = "VERTICAL")
    val format: String = "VERTICAL",
    @ColumnInfo(name = "promo_text")
    val promoText: String? = null,
    /** Nulo em anúncio exclusivamente de troca (preço não aplicável). */
    @ColumnInfo(name = "price_mode")
    val priceMode: String? = null,
    @ColumnInfo(name = "batch_price_cents")
    val batchPriceCents: Long? = null,
    @ColumnInfo(name = "payment_condition")
    val paymentCondition: String? = null,
    @ColumnInfo(name = "payment_condition_text")
    val paymentConditionText: String? = null,
    @ColumnInfo(name = "payment_other_text")
    val paymentOtherText: String? = null,
    @ColumnInfo(name = "pickup_phrase")
    val pickupPhrase: String? = null,
    @ColumnInfo(name = "pickup_city")
    val pickupCity: String? = null,
    @ColumnInfo(name = "pickup_state")
    val pickupState: String? = null,
    @ColumnInfo(name = "pickup_neighborhood")
    val pickupNeighborhood: String? = null,
    @ColumnInfo(name = "pickup_reference")
    val pickupReference: String? = null,
    @ColumnInfo(name = "contact_enabled", defaultValue = "0")
    val contactEnabled: Boolean = false,
    @ColumnInfo(name = "contact_text")
    val contactText: String? = null,
    @ColumnInfo(name = "created_at")
    val createdAt: Long,
    @ColumnInfo(name = "updated_at")
    val updatedAt: Long,
    @ColumnInfo(name = "row_version", defaultValue = "0")
    val rowVersion: Long = 0L,
    @ColumnInfo(name = "closure_reason")
    val closureReason: String? = null,
    @ColumnInfo(name = "closure_description")
    val closureDescription: String? = null,
    @ColumnInfo(name = "closed_at")
    val closedAt: Long? = null,
    @ColumnInfo(name = "closed_negotiation_id")
    val closedNegotiationId: String? = null,
)
