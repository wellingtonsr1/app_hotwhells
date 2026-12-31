package br.com.diecastcollector.data.db.dao

import androidx.room.ColumnInfo
import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import br.com.diecastcollector.data.db.entity.NegotiationReceiptEntity
import br.com.diecastcollector.data.db.entity.NegotiationReceiptRevisionEntity
import br.com.diecastcollector.data.db.entity.NegotiationSnapshotEntity
import br.com.diecastcollector.data.db.entity.NegotiationSnapshotItemEntity
import br.com.diecastcollector.data.db.entity.ValuationEntity
import kotlinx.coroutines.flow.Flow

/** Linha da consulta de snapshot de exemplar com os dados do catálogo no momento atual. */
public data class SnapshotExemplarRow(
    @ColumnInfo(name = "exemplar_id") public val exemplarId: String,
    @ColumnInfo(name = "internal_code") public val internalCode: String?,
    @ColumnInfo(name = "model_name") public val modelName: String?,
    @ColumnInfo(name = "manufacturer_name") public val manufacturerName: String?,
    @ColumnInfo(name = "series_name") public val seriesName: String?,
    @ColumnInfo(name = "scale") public val scale: String?,
    @ColumnInfo(name = "manufacturer_code") public val manufacturerCode: String?,
    @ColumnInfo(name = "color_name") public val colorName: String?,
    @ColumnInfo(name = "variant_name") public val variantName: String?,
    @ColumnInfo(name = "condition") public val condition: String?,
    @ColumnInfo(name = "notes") public val notes: String?,
)

/** Linha de resumo de comprovante por exemplar (histórico). */
public data class ReceiptSummaryRow(
    @ColumnInfo(name = "negotiation_id") public val negotiationId: String,
    @ColumnInfo(name = "exemplar_id") public val exemplarId: String,
    @ColumnInfo(name = "display_code") public val displayCode: String,
    @ColumnInfo(name = "current_revision") public val currentRevision: Int,
    @ColumnInfo(name = "snapshot_source") public val snapshotSource: String,
    @ColumnInfo(name = "updated_at") public val updatedAt: Long,
)

@Dao
public interface ReceiptDao {

    // -------------------------------------------------------------- snapshot

    @Insert(onConflict = OnConflictStrategy.ABORT)
    public suspend fun insertSnapshot(entity: NegotiationSnapshotEntity)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    public suspend fun insertSnapshotItems(items: List<NegotiationSnapshotItemEntity>)

    @Query("SELECT * FROM negotiation_snapshot WHERE negotiation_id = :negotiationId")
    public suspend fun findSnapshot(negotiationId: String): NegotiationSnapshotEntity?

    @Query("SELECT * FROM negotiation_snapshot_item WHERE negotiation_id = :negotiationId ORDER BY role, sort_order")
    public suspend fun findSnapshotItems(negotiationId: String): List<NegotiationSnapshotItemEntity>

    @Query(
        "SELECT * FROM negotiation_snapshot_item WHERE negotiation_id = :negotiationId " +
            "AND role = :role ORDER BY sort_order",
    )
    public suspend fun findSnapshotItemsByRole(
        negotiationId: String,
        role: String,
    ): List<NegotiationSnapshotItemEntity>

    // -------------------------------------------------------------- comprovante

    @Insert(onConflict = OnConflictStrategy.ABORT)
    public suspend fun insertReceipt(entity: NegotiationReceiptEntity)

    /** Atualiza só a revisão atual, a data e a versão (conteúdo do comprovante não muda). */
    @Query(
        "UPDATE negotiation_receipt SET current_revision = :currentRevision, " +
            "updated_at = :updatedAt, row_version = row_version + 1 " +
            "WHERE id = :id AND row_version = :expectedVersion",
    )
    public suspend fun advanceReceipt(
        id: String,
        currentRevision: Int,
        updatedAt: Long,
        expectedVersion: Long,
    ): Int

    @Query("SELECT * FROM negotiation_receipt WHERE id = :id")
    public suspend fun findReceiptById(id: String): NegotiationReceiptEntity?

    @Query("SELECT * FROM negotiation_receipt WHERE negotiation_id = :negotiationId")
    public suspend fun findReceiptForNegotiation(negotiationId: String): NegotiationReceiptEntity?

    @Query("SELECT * FROM negotiation_receipt WHERE display_code = :displayCode")
    public suspend fun findReceiptByDisplayCode(displayCode: String): NegotiationReceiptEntity?

    // -------------------------------------------------------------- revisão

    @Insert(onConflict = OnConflictStrategy.ABORT)
    public suspend fun insertRevision(entity: NegotiationReceiptRevisionEntity)

    @Query("SELECT * FROM negotiation_receipt_revision WHERE id = :id")
    public suspend fun findRevisionById(id: String): NegotiationReceiptRevisionEntity?

    @Query("SELECT * FROM negotiation_receipt_revision WHERE request_id = :requestId")
    public suspend fun findRevisionByRequestId(requestId: String): NegotiationReceiptRevisionEntity?

    @Query("SELECT * FROM negotiation_receipt_revision WHERE receipt_id = :receiptId ORDER BY revision_number ASC")
    public suspend fun findRevisions(receiptId: String): List<NegotiationReceiptRevisionEntity>

    // -------------------------------------------------------------- histórico

    /**
     * Resumos de comprovantes ligados ao exemplar (como negociado ou recebido em troca).
     * Usado pelo histórico para mostrar **Emitir comprovante** / **Ver comprovante**.
     */
    @Query(
        """
        SELECT r.negotiation_id AS negotiation_id,
               n.exemplar_id AS exemplar_id,
               r.display_code AS display_code,
               r.current_revision AS current_revision,
               COALESCE(s.source, 'LEGACY_AT_EMISSION') AS snapshot_source,
               r.updated_at AS updated_at
        FROM negotiation_receipt r
        JOIN negotiation n ON n.id = r.negotiation_id
        LEFT JOIN negotiation_snapshot s ON s.negotiation_id = r.negotiation_id
        WHERE n.exemplar_id = :exemplarId OR n.received_exemplar_id = :exemplarId
        ORDER BY r.updated_at DESC
        """,
    )
    public fun observeReceiptsForExemplar(exemplarId: String): Flow<List<ReceiptSummaryRow>>

    @Query(
        """
        SELECT r.negotiation_id AS negotiation_id,
               n.exemplar_id AS exemplar_id,
               r.display_code AS display_code,
               r.current_revision AS current_revision,
               COALESCE(s.source, 'LEGACY_AT_EMISSION') AS snapshot_source,
               r.updated_at AS updated_at
        FROM negotiation_receipt r
        JOIN negotiation n ON n.id = r.negotiation_id
        LEFT JOIN negotiation_snapshot s ON s.negotiation_id = r.negotiation_id
        ORDER BY r.updated_at DESC
        """,
    )
    public fun observeAllReceiptSummaries(): Flow<List<ReceiptSummaryRow>>

    // -------------------------------------------------------------- leitura de exemplar

    @Query(
        """
        SELECT e.id AS exemplar_id,
               e.internal_code AS internal_code,
               cm.name AS model_name,
               mf.name AS manufacturer_name,
               s.name AS series_name,
               cm.scale AS scale,
               v.manufacturer_code AS manufacturer_code,
               c.name AS color_name,
               COALESCE(v.edition, v.collection_number, v.decoration) AS variant_name,
               e.condition AS condition,
               e.notes AS notes
        FROM exemplar e
        JOIN variant v ON v.id = e.variant_id
        JOIN car_model cm ON cm.id = v.model_id
        JOIN manufacturer mf ON mf.id = cm.manufacturer_id
        LEFT JOIN series s ON s.id = v.series_id
        LEFT JOIN color c ON c.id = v.primary_color_id
        WHERE e.id = :exemplarId
        """,
    )
    public suspend fun findSnapshotExemplarRow(exemplarId: String): SnapshotExemplarRow?

    /** Última avaliação registrada do exemplar com data até a data da negociação. */
    @Query(
        """
        SELECT * FROM valuation
        WHERE exemplar_id = :exemplarId AND date <= :dateIso
        ORDER BY date DESC, created_at DESC
        LIMIT 1
        """,
    )
    public suspend fun findLastValuationUntil(exemplarId: String, dateIso: String): ValuationEntity?

    /** Foto principal (ou primeira disponível) do exemplar. */
    @Query(
        """
        SELECT path FROM photo
        WHERE exemplar_id = :exemplarId
        ORDER BY (1 - is_primary), sort_order, captured_at
        LIMIT 1
        """,
    )
    public suspend fun findPrimaryPhotoPath(exemplarId: String): String?

    /**
     * Data de fechamento da negociação para corte de avaliação e cópia de snapshot.
     */
    @Query("SELECT closed_at FROM negotiation WHERE id = :negotiationId")
    public suspend fun findClosedAt(negotiationId: String): Long?

    /** Prova de que o snapshot nunca é atualizado: não existe UPDATE de conteúdo aqui. */
    @Query("SELECT COUNT(*) FROM negotiation_snapshot_item WHERE negotiation_id = :negotiationId")
    public suspend fun countSnapshotItems(negotiationId: String): Int

    // -------------------------------------------------------------- exclusão total

    @Query("DELETE FROM negotiation_receipt_revision")
    public suspend fun deleteAllRevisions()

    @Query("DELETE FROM negotiation_receipt")
    public suspend fun deleteAllReceipts()

    @Query("DELETE FROM negotiation_snapshot_item")
    public suspend fun deleteAllSnapshotItems()

    @Query("DELETE FROM negotiation_snapshot")
    public suspend fun deleteAllSnapshots()
}
