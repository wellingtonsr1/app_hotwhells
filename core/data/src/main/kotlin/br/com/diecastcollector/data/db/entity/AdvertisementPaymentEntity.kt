package br.com.diecastcollector.data.db.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey

/** Tabela `advertisement_payment`: formas de pagamento do anúncio (PK composta). */
@Entity(
    tableName = "advertisement_payment",
    primaryKeys = ["ad_id", "method"],
    foreignKeys = [
        ForeignKey(
            entity = AdvertisementEntity::class,
            parentColumns = ["id"],
            childColumns = ["ad_id"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
)
public data class AdvertisementPaymentEntity(
    @ColumnInfo(name = "ad_id")
    val adId: String,
    @ColumnInfo(name = "method")
    val method: String,
)
