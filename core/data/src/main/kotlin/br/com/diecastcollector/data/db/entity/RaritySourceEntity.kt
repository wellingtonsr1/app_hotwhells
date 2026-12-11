package br.com.diecastcollector.data.db.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/** Fonte que sustenta a classificação (FR-3069, FR-3074; data-model.md §3.4). */
@Entity(
    tableName = "rarity_source",
    foreignKeys = [
        ForeignKey(
            entity = RarityClassificationEntity::class,
            parentColumns = ["id"],
            childColumns = ["classification_id"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index(value = ["classification_id"])],
)
public data class RaritySourceEntity(
    @PrimaryKey
    @ColumnInfo(name = "id")
    val id: String,
    @ColumnInfo(name = "classification_id")
    val classificationId: String,
    @ColumnInfo(name = "category")
    val category: String,
    @ColumnInfo(name = "title")
    val title: String,
    @ColumnInfo(name = "reference")
    val reference: String? = null,
    @ColumnInfo(name = "consulted_at")
    val consultedAt: Long? = null,
    @ColumnInfo(name = "notes")
    val notes: String? = null,
    @ColumnInfo(name = "created_at")
    val createdAt: Long,
)
