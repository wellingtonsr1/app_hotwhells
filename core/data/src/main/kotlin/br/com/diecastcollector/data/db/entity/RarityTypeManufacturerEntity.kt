package br.com.diecastcollector.data.db.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey

/**
 * Aplicabilidade opcional de um tipo a fabricantes (data-model.md §3.2).
 * Sem linha = tipo aplicável a qualquer fabricante, que é o padrão (VI.2).
 */
@Entity(
    tableName = "rarity_type_manufacturer",
    primaryKeys = ["rarity_type_id", "manufacturer_id"],
    foreignKeys = [
        ForeignKey(
            entity = RarityTypeEntity::class,
            parentColumns = ["id"],
            childColumns = ["rarity_type_id"],
            onDelete = ForeignKey.RESTRICT,
        ),
        ForeignKey(
            entity = ManufacturerEntity::class,
            parentColumns = ["id"],
            childColumns = ["manufacturer_id"],
            onDelete = ForeignKey.RESTRICT,
        ),
    ],
    indices = [androidx.room.Index(value = ["manufacturer_id"])],
)
public data class RarityTypeManufacturerEntity(
    @ColumnInfo(name = "rarity_type_id")
    val rarityTypeId: String,
    @ColumnInfo(name = "manufacturer_id")
    val manufacturerId: String,
)
