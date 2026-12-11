package br.com.diecastcollector.data.db.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index

/**
 * Foto existente usada como evidência (D-06; data-model.md §3.5).
 * Nenhum arquivo é copiado: a foto continua pertencendo ao exemplar.
 */
@Entity(
    tableName = "rarity_classification_photo",
    primaryKeys = ["classification_id", "photo_id"],
    foreignKeys = [
        ForeignKey(
            entity = RarityClassificationEntity::class,
            parentColumns = ["id"],
            childColumns = ["classification_id"],
            onDelete = ForeignKey.CASCADE,
        ),
        ForeignKey(
            entity = PhotoEntity::class,
            parentColumns = ["id"],
            childColumns = ["photo_id"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index(value = ["photo_id"])],
)
public data class RarityClassificationPhotoEntity(
    @ColumnInfo(name = "classification_id")
    val classificationId: String,
    @ColumnInfo(name = "photo_id")
    val photoId: String,
    @ColumnInfo(name = "caption")
    val caption: String? = null,
    @ColumnInfo(name = "sort_order")
    val sortOrder: Int = 0,
)
