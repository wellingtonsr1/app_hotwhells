package br.com.diecastcollector.data.db.dao

import androidx.room.ColumnInfo
import androidx.room.Dao
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

/**
 * Linha de leitura da vitrine (spec 036, data-model.md).
 *
 * `photo_path` vem sempre preenchido: a consulta só devolve exemplar com foto.
 */
public data class ShowcaseRow(
    @ColumnInfo(name = "exemplar_id") val exemplarId: String,
    @ColumnInfo(name = "manufacturer_name") val manufacturerName: String,
    @ColumnInfo(name = "model_name") val modelName: String,
    @ColumnInfo(name = "variant_label") val variantLabel: String?,
    @ColumnInfo(name = "photo_path") val photoPath: String,
)

/**
 * Consultas somente leitura da vitrine (spec 036, FR-002, FR-003, FR-004).
 *
 * Regras comuns: exemplar `OWNED`, variante ativa e existência de foto. A foto escolhida
 * segue a prioridade do catálogo (`is_primary`, `sort_order`, `captured_at`).
 */
@Dao
public interface ShowcaseDao {

    /** Acervo inteiro, na ordem do Catálogo: fabricante, modelo, variante, exemplar. */
    @Query(
        """
        SELECT e.id AS exemplar_id,
               mf.name AS manufacturer_name,
               m.name AS model_name,
               c.name AS variant_label,
               COALESCE(
                   (SELECT p.path FROM photo p
                    WHERE p.exemplar_id = e.id
                    ORDER BY (1 - p.is_primary), p.sort_order, p.captured_at
                    LIMIT 1),
                   ''
               ) AS photo_path
        FROM exemplar e
        JOIN variant v ON v.id = e.variant_id
        JOIN car_model m ON m.id = v.model_id
        JOIN manufacturer mf ON mf.id = m.manufacturer_id
        LEFT JOIN color c ON c.id = v.primary_color_id
        WHERE e.status = 'OWNED'
          AND v.archived_at IS NULL
          AND EXISTS (SELECT 1 FROM photo p2 WHERE p2.exemplar_id = e.id)
        ORDER BY mf.name COLLATE NOCASE,
                 m.name COLLATE NOCASE,
                 v.created_at,
                 v.id,
                 e.created_at,
                 e.id
        """,
    )
    public fun observeAll(): Flow<List<ShowcaseRow>>

    /**
     * Exemplares dos itens de uma coleção: item de variante casa pela variante; item de
     * modelo casa pelo modelo da variante. Item não colecionável continua valendo — a
     * marcação só afeta o progresso (FR-002, edge case).
     *
     * Sem `DISTINCT`: o `EXISTS` garante um exemplar por linha mesmo quando a coleção tem
     * item de variante e item de modelo para o mesmo exemplar.
     */
    @Query(
        """
        SELECT e.id AS exemplar_id,
               mf.name AS manufacturer_name,
               m.name AS model_name,
               c.name AS variant_label,
               COALESCE(
                   (SELECT p.path FROM photo p
                    WHERE p.exemplar_id = e.id
                    ORDER BY (1 - p.is_primary), p.sort_order, p.captured_at
                    LIMIT 1),
                   ''
               ) AS photo_path
        FROM exemplar e
        JOIN variant v ON v.id = e.variant_id
        JOIN car_model m ON m.id = v.model_id
        JOIN manufacturer mf ON mf.id = m.manufacturer_id
        LEFT JOIN color c ON c.id = v.primary_color_id
        WHERE e.status = 'OWNED'
          AND v.archived_at IS NULL
          AND EXISTS (SELECT 1 FROM photo p2 WHERE p2.exemplar_id = e.id)
          AND EXISTS (
              SELECT 1 FROM collection_item ci
              JOIN collection col ON col.id = ci.collection_id
              WHERE ci.collection_id = :collectionId
                AND col.archived_at IS NULL
                AND (
                    ci.variant_id = e.variant_id
                    OR (ci.model_id IS NOT NULL AND ci.model_id = v.model_id)
                )
          )
        ORDER BY COALESCE(
                     mf.name || ' · ' || m.name || COALESCE(' · ' || c.name, ''),
                     m.name,
                     ''
                 ) COLLATE NOCASE,
                 e.created_at,
                 e.id
        """,
    )
    public fun observeCollection(collectionId: String): Flow<List<ShowcaseRow>>
}
