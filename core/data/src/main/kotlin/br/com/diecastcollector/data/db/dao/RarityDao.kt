package br.com.diecastcollector.data.db.dao

import androidx.room.ColumnInfo
import androidx.room.Dao
import androidx.room.Embedded
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import br.com.diecastcollector.data.db.entity.RarityClassificationEntity
import br.com.diecastcollector.data.db.entity.RarityClassificationPhotoEntity
import br.com.diecastcollector.data.db.entity.RaritySourceEntity
import br.com.diecastcollector.data.db.entity.RarityTypeEntity
import kotlinx.coroutines.flow.Flow

/** Classificação com o tipo já resolvido: a ficha não faz segunda consulta por linha. */
public data class RarityClassificationRow(
    @Embedded public val classification: RarityClassificationEntity,
    @ColumnInfo(name = "type_name") public val typeName: String,
    @ColumnInfo(name = "type_code") public val typeCode: String,
    @ColumnInfo(name = "family") public val family: String,
)

/** Selo de uma variante: só o essencial para o cartão do Catálogo. */
public data class RarityBadgeRow(
    @ColumnInfo(name = "variant_id") public val variantId: String,
    @ColumnInfo(name = "type_id") public val typeId: String,
    @ColumnInfo(name = "type_name") public val typeName: String,
    @ColumnInfo(name = "type_code") public val typeCode: String,
    @ColumnInfo(name = "family") public val family: String,
    @ColumnInfo(name = "status") public val status: String,
)

/** Contagem distinta por tipo para o relatório (FR-3088). */
public data class RarityCountRow(
    @ColumnInfo(name = "type_id") public val typeId: String,
    @ColumnInfo(name = "type_name") public val typeName: String,
    @ColumnInfo(name = "family") public val family: String,
    @ColumnInfo(name = "variant_count") public val variantCount: Int,
    @ColumnInfo(name = "exemplar_count") public val exemplarCount: Int,
)

/** Uma variante do recorte «por variante» do relatório (spec 021, contrato §4.2). */
public data class RarityVariantReportRow(
    @ColumnInfo(name = "model_name") public val modelName: String,
    @ColumnInfo(name = "variant_label") public val variantLabel: String,
    @ColumnInfo(name = "manufacturer_name") public val manufacturerName: String,
    @ColumnInfo(name = "type_codes") public val typeCodes: String,
    @ColumnInfo(name = "strongest_status") public val strongestStatus: String,
    @ColumnInfo(name = "primary_source") public val primarySource: String?,
)

/** Classificação não confirmada, para o recorte de pendências. */
public data class RarityPendingRowDb(
    @ColumnInfo(name = "variant_id") public val variantId: String,
    @ColumnInfo(name = "variant_label") public val variantLabel: String,
    @ColumnInfo(name = "type_id") public val typeId: String,
    @ColumnInfo(name = "type_name") public val typeName: String,
    @ColumnInfo(name = "status") public val status: String,
    @ColumnInfo(name = "event_name") public val eventName: String?,
    @ColumnInfo(name = "store_name") public val storeName: String?,
    @ColumnInfo(name = "region") public val region: String?,
    @ColumnInfo(name = "edition_name") public val editionName: String?,
    @ColumnInfo(name = "edition_code") public val editionCode: String?,
    @ColumnInfo(name = "production_quantity") public val productionQuantity: Int?,
    @ColumnInfo(name = "special_features") public val specialFeatures: String?,
    @ColumnInfo(name = "notes") public val notes: String?,
    @ColumnInfo(name = "updated_at") public val updatedAt: Long,
)

@Dao
public interface RarityDao {

    @Query(
        """
        SELECT * FROM rarity_type
        WHERE archived_at IS NULL AND (:includeInactive OR is_active = 1)
        ORDER BY family, sort_order, name COLLATE NOCASE
        """,
    )
    public fun observeTypes(includeInactive: Boolean): Flow<List<RarityTypeEntity>>

    @Query("SELECT * FROM rarity_type WHERE archived_at IS NULL ORDER BY family, sort_order")
    public suspend fun allTypes(): List<RarityTypeEntity>

    @Query("SELECT * FROM rarity_type WHERE id = :id")
    public suspend fun findType(id: String): RarityTypeEntity?

    @Query("SELECT * FROM rarity_type WHERE code = :code")
    public suspend fun findTypeByCode(code: String): RarityTypeEntity?

    @Query("SELECT COUNT(*) FROM rarity_classification WHERE rarity_type_id = :typeId")
    public suspend fun countClassifications(typeId: String): Int

    @Insert(onConflict = OnConflictStrategy.ABORT)
    public suspend fun insertType(entity: RarityTypeEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    public suspend fun insertTypeIgnoring(entity: RarityTypeEntity)

    @Update
    public suspend fun updateType(entity: RarityTypeEntity)

    @Query("UPDATE rarity_type SET is_active = :active, updated_at = :now WHERE id = :id")
    public suspend fun setTypeActive(id: String, active: Boolean, now: Long)

    @Query(
        "UPDATE rarity_type SET archived_at = :now, is_active = 0, updated_at = :now WHERE id = :id",
    )
    public suspend fun archiveType(id: String, now: Long)

    @Query(
        """
        SELECT c.*, t.name AS type_name, t.code AS type_code, t.family AS family
        FROM rarity_classification c
        JOIN rarity_type t ON t.id = c.rarity_type_id
        WHERE c.variant_id = :variantId AND c.exemplar_id IS NULL
        ORDER BY t.sort_order, t.name COLLATE NOCASE
        """,
    )
    public fun observeByVariant(variantId: String): Flow<List<RarityClassificationRow>>

    @Query(
        """
        SELECT c.*, t.name AS type_name, t.code AS type_code, t.family AS family
        FROM rarity_classification c
        JOIN rarity_type t ON t.id = c.rarity_type_id
        WHERE c.exemplar_id = :exemplarId
        ORDER BY t.sort_order, t.name COLLATE NOCASE
        """,
    )
    public fun observeByExemplar(exemplarId: String): Flow<List<RarityClassificationRow>>

    @Query(
        """
        SELECT c.variant_id AS variant_id, c.rarity_type_id AS type_id,
               t.name AS type_name, t.code AS type_code, t.family AS family,
               c.status AS status
        FROM rarity_classification c
        JOIN rarity_type t ON t.id = c.rarity_type_id
        JOIN variant v ON v.id = c.variant_id
        WHERE c.exemplar_id IS NULL AND v.archived_at IS NULL AND t.archived_at IS NULL
        ORDER BY t.sort_order, t.name COLLATE NOCASE
        """,
    )
    public fun observeBadges(): Flow<List<RarityBadgeRow>>

    @Query(
        """
        SELECT c.*, t.name AS type_name, t.code AS type_code, t.family AS family
        FROM rarity_classification c
        JOIN rarity_type t ON t.id = c.rarity_type_id
        WHERE c.id = :id
        """,
    )
    public suspend fun findClassification(id: String): RarityClassificationRow?

    @Query("SELECT * FROM rarity_classification WHERE id = :id")
    public suspend fun findClassificationEntity(id: String): RarityClassificationEntity?

    @Query("SELECT * FROM rarity_classification WHERE exemplar_id = :exemplarId")
    public suspend fun classificationsOfExemplar(
        exemplarId: String,
    ): List<RarityClassificationEntity>

    /** Error Car acompanha o exemplar quando ele muda de variante (split, data-model.md §8). */
    @Query(
        "UPDATE rarity_classification SET variant_id = :targetId, updated_at = :now " +
            "WHERE exemplar_id = :exemplarId",
    )
    public suspend fun moveExemplarClassifications(
        exemplarId: String,
        targetId: String,
        now: Long,
    )

    @Query(
        """
        SELECT * FROM rarity_classification
        WHERE variant_id = :variantId AND rarity_type_id = :typeId AND exemplar_id IS NULL
        """,
    )
    public suspend fun findVariantClassification(
        variantId: String,
        typeId: String,
    ): RarityClassificationEntity?

    @Query(
        """
        SELECT * FROM rarity_classification
        WHERE exemplar_id = :exemplarId AND rarity_type_id = :typeId
        """,
    )
    public suspend fun findExemplarClassification(
        exemplarId: String,
        typeId: String,
    ): RarityClassificationEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    public suspend fun insertClassification(entity: RarityClassificationEntity)

    @Update
    public suspend fun updateClassification(entity: RarityClassificationEntity)

    @Query("DELETE FROM rarity_classification WHERE id = :id")
    public suspend fun deleteClassification(id: String)

    @Query("SELECT variant_id FROM exemplar WHERE id = :exemplarId")
    public suspend fun findExemplarVariant(exemplarId: String): String?

    @Query("SELECT * FROM rarity_source WHERE classification_id = :classificationId ORDER BY created_at")
    public suspend fun sourcesOf(classificationId: String): List<RaritySourceEntity>

    @Query(
        """
        SELECT * FROM rarity_source
        WHERE classification_id IN (:classificationIds)
        ORDER BY created_at
        """,
    )
    public fun observeSources(classificationIds: List<String>): Flow<List<RaritySourceEntity>>

    @Query("SELECT photo_id FROM rarity_classification_photo WHERE classification_id = :classificationId ORDER BY sort_order")
    public suspend fun photoIdsOf(classificationId: String): List<String>

    /** Vínculos completos, com a legenda opcional (spec 021, T061). */
    @Query(
        "SELECT * FROM rarity_classification_photo WHERE classification_id = :classificationId ORDER BY sort_order",
    )
    public suspend fun photoLinksOf(classificationId: String): List<RarityClassificationPhotoEntity>

    /** Foto existente no acervo; vínculo com id desconhecido é descartado (contrato §2.1). */
    @Query("SELECT EXISTS(SELECT 1 FROM photo WHERE id = :photoId)")
    public suspend fun photoExists(photoId: String): Boolean

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    public suspend fun insertSource(entity: RaritySourceEntity)

    @Query("DELETE FROM rarity_source WHERE classification_id = :classificationId")
    public suspend fun deleteSources(classificationId: String)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    public suspend fun insertPhotoLink(entity: RarityClassificationPhotoEntity)

    @Query("DELETE FROM rarity_classification_photo WHERE classification_id = :classificationId")
    public suspend fun deletePhotoLinks(classificationId: String)

    /** Converte todas as classificações de variante de A para o destino T (merge). */
    @Query(
        """
        UPDATE rarity_classification SET variant_id = :targetId, updated_at = :now
        WHERE variant_id = :absorbedId AND exemplar_id IS NULL
        """,
    )
    public suspend fun moveVariantClassifications(
        absorbedId: String,
        targetId: String,
        now: Long,
    ): Int

    /** Classificações de variante da absorvida que colidem com o destino (RN-08). */
    @Query(
        """
        SELECT a.* FROM rarity_classification a
        WHERE a.variant_id = :absorbedId AND a.exemplar_id IS NULL
          AND EXISTS (
              SELECT 1 FROM rarity_classification b
              WHERE b.variant_id = :targetId AND b.exemplar_id IS NULL
                AND b.rarity_type_id = a.rarity_type_id
          )
        """,
    )
    public suspend fun collidingVariantClassifications(
        absorbedId: String,
        targetId: String,
    ): List<RarityClassificationEntity>

    @Query(
        """
        SELECT t.id AS type_id, t.name AS type_name, t.family AS family,
               COUNT(DISTINCT CASE WHEN v.archived_at IS NULL THEN c.variant_id END) AS variant_count,
               COUNT(DISTINCT CASE WHEN v.archived_at IS NULL THEN c.exemplar_id END) AS exemplar_count
        FROM rarity_type t
        LEFT JOIN rarity_classification c ON c.rarity_type_id = t.id
        LEFT JOIN variant v ON v.id = c.variant_id
        WHERE t.archived_at IS NULL
        GROUP BY t.id
        ORDER BY t.family, t.sort_order
        """,
    )
    public suspend fun reportCounts(): List<RarityCountRow>

    @Query(
        """
        SELECT c.variant_id AS variant_id,
               COALESCE(mf.name || ' · ' || cm.name, cm.name, '') AS variant_label,
               t.id AS type_id, t.name AS type_name, c.status AS status,
               c.event_name AS event_name, c.store_name AS store_name, c.region AS region,
               c.edition_name AS edition_name, c.edition_code AS edition_code,
               c.production_quantity AS production_quantity,
               c.special_features AS special_features, c.notes AS notes,
               c.updated_at AS updated_at
        FROM rarity_classification c
        JOIN rarity_type t ON t.id = c.rarity_type_id
        JOIN variant v ON v.id = c.variant_id AND v.archived_at IS NULL
        JOIN car_model cm ON cm.id = v.model_id
        JOIN manufacturer mf ON mf.id = cm.manufacturer_id
        WHERE c.status <> 'CONFIRMED'
        ORDER BY c.updated_at DESC
        """,
    )
    public suspend fun reportPending(): List<RarityPendingRowDb>

    /**
     * Recorte «por variante»: tipos da variante, situação mais forte e fonte principal, com a
     * mesma ordem de força e a mesma regra de fonte do CSV (contrato §4.1/§4.3).
     */
    @Query(
        """
        SELECT cm.name AS model_name,
               COALESCE(col.name, '') AS variant_label,
               mf.name AS manufacturer_name,
               GROUP_CONCAT(t.code, ';') AS type_codes,
               (SELECT c2.status FROM rarity_classification c2
                WHERE c2.variant_id = v.id AND c2.exemplar_id IS NULL
                ORDER BY CASE c2.status WHEN 'CONFIRMED' THEN 3 WHEN 'DISPUTED' THEN 2
                                        WHEN 'REPORTED' THEN 1 ELSE 0 END DESC,
                         c2.created_at
                LIMIT 1) AS strongest_status,
               (SELECT s.title || '|' ||
                    CASE s.category
                        WHEN 'MANUFACTURER_OFFICIAL' THEN 'oficial'
                        WHEN 'DISTRIBUTOR' THEN 'distribuidor'
                        WHEN 'SPECIALIST_PUBLICATION' THEN 'publicacao'
                        WHEN 'COLLECTOR' THEN 'colecionador'
                        WHEN 'USER' THEN 'usuario'
                        ELSE 'outra'
                    END
                FROM rarity_source s
                JOIN rarity_classification c3 ON c3.id = s.classification_id
                WHERE c3.variant_id = v.id AND c3.exemplar_id IS NULL
                ORDER BY CASE c3.status WHEN 'CONFIRMED' THEN 3 WHEN 'DISPUTED' THEN 2
                                        WHEN 'REPORTED' THEN 1 ELSE 0 END DESC,
                         CASE WHEN s.category IN
                             ('MANUFACTURER_OFFICIAL', 'DISTRIBUTOR', 'SPECIALIST_PUBLICATION')
                             THEN 0 ELSE 1 END,
                         COALESCE(s.consulted_at, s.created_at),
                         s.id
                LIMIT 1) AS primary_source
        FROM rarity_classification c
        JOIN rarity_type t ON t.id = c.rarity_type_id
        JOIN variant v ON v.id = c.variant_id AND v.archived_at IS NULL
        JOIN car_model cm ON cm.id = v.model_id
        JOIN manufacturer mf ON mf.id = cm.manufacturer_id
        LEFT JOIN color col ON col.id = v.primary_color_id
        WHERE c.exemplar_id IS NULL
        GROUP BY v.id
        ORDER BY mf.name COLLATE NOCASE, cm.name COLLATE NOCASE, variant_label
        """,
    )
    public suspend fun reportByVariant(): List<RarityVariantReportRow>

    /** Total do recorte ativo: variante arquivada sai do relatório e volta se reativada. */
    @Query(
        """
        SELECT COUNT(DISTINCT c.variant_id)
        FROM rarity_classification c
        JOIN variant v ON v.id = c.variant_id
        WHERE v.archived_at IS NULL
        """,
    )
    public suspend fun distinctVariantTotal(): Int

    @Query(
        """
        SELECT COUNT(DISTINCT c.exemplar_id)
        FROM rarity_classification c
        JOIN variant v ON v.id = c.variant_id
        WHERE c.exemplar_id IS NOT NULL AND v.archived_at IS NULL
        """,
    )
    public suspend fun distinctExemplarTotal(): Int
}
