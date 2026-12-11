package br.com.diecastcollector.data.db.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Catálogo local de tipos de raridade (FR-3061, FR-3099; data-model.md §3.1).
 *
 * `code` é o identificador estável usado na importação; `id` do seed é fixo
 * (`rarity-th`), o de tipo do usuário é UUID. Desativar não apaga classificação.
 */
@Entity(
    tableName = "rarity_type",
    indices = [
        Index(value = ["code"], unique = true),
        Index(value = ["family", "sort_order"]),
    ],
)
public data class RarityTypeEntity(
    @PrimaryKey
    @ColumnInfo(name = "id")
    val id: String,
    @ColumnInfo(name = "code")
    val code: String,
    @ColumnInfo(name = "name")
    val name: String,
    @ColumnInfo(name = "family")
    val family: String,
    @ColumnInfo(name = "target_scope")
    val targetScope: String,
    @ColumnInfo(name = "description")
    val description: String? = null,
    @ColumnInfo(name = "identifying_features")
    val identifyingFeatures: String? = null,
    @ColumnInfo(name = "is_system")
    val isSystem: Boolean = false,
    @ColumnInfo(name = "is_active")
    val isActive: Boolean = true,
    @ColumnInfo(name = "sort_order")
    val sortOrder: Int = 0,
    @ColumnInfo(name = "archived_at")
    val archivedAt: Long? = null,
    @ColumnInfo(name = "created_at")
    val createdAt: Long,
    @ColumnInfo(name = "updated_at")
    val updatedAt: Long,
)
