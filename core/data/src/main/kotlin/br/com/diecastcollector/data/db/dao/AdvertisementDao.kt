package br.com.diecastcollector.data.db.dao

import androidx.room.ColumnInfo
import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import br.com.diecastcollector.data.db.entity.AdvertisementClosureEntity
import br.com.diecastcollector.data.db.entity.AdvertisementEntity
import br.com.diecastcollector.data.db.entity.AdvertisementItemEntity
import br.com.diecastcollector.data.db.entity.AdvertisementPaymentEntity
import kotlinx.coroutines.flow.Flow

/** Linha de exemplar disponível com a foto (LEFT JOIN: exemplar sem foto gera uma linha). */
public data class AdAvailableRow(
    @ColumnInfo(name = "exemplar_id") val exemplarId: String,
    @ColumnInfo(name = "internal_code") val internalCode: String,
    @ColumnInfo(name = "status") val status: String,
    @ColumnInfo(name = "model_name") val modelName: String,
    @ColumnInfo(name = "manufacturer_name") val manufacturerName: String,
    @ColumnInfo(name = "scale") val scale: String,
    @ColumnInfo(name = "photo_id") val photoId: String?,
    @ColumnInfo(name = "photo_path") val photoPath: String?,
    @ColumnInfo(name = "photo_primary") val photoPrimary: Boolean?,
    @ColumnInfo(name = "photo_sort") val photoSort: Int?,
    @ColumnInfo(name = "availability") val availability: String? = null,
)

/** Item de anúncio com o estado real do exemplar (LEFT JOIN; ausente → status nulo). */
public data class AdItemExemplarRow(
    @ColumnInfo(name = "exemplar_id") val exemplarId: String,
    @ColumnInfo(name = "internal_code") val internalCode: String?,
    @ColumnInfo(name = "model_name") val modelName: String?,
    @ColumnInfo(name = "exemplar_status") val exemplarStatus: String?,
)

@Dao
public interface AdvertisementDao {

    @Query("SELECT * FROM advertisement ORDER BY updated_at DESC, id DESC")
    public fun observeAll(): Flow<List<AdvertisementEntity>>

    @Query("SELECT * FROM advertisement WHERE id = :id LIMIT 1")
    public fun observeById(id: String): Flow<AdvertisementEntity?>

    @Query("SELECT * FROM advertisement WHERE id = :id LIMIT 1")
    public suspend fun findById(id: String): AdvertisementEntity?

    @Query("SELECT * FROM advertisement_item ORDER BY ad_id, sort_order, id")
    public fun observeAllItems(): Flow<List<AdvertisementItemEntity>>

    @Query("SELECT * FROM advertisement_payment")
    public fun observeAllPayments(): Flow<List<AdvertisementPaymentEntity>>

    @Query("SELECT * FROM advertisement_item WHERE ad_id = :adId ORDER BY sort_order, id")
    public suspend fun itemsFor(adId: String): List<AdvertisementItemEntity>

    @Query("SELECT * FROM advertisement_payment WHERE ad_id = :adId ORDER BY method")
    public suspend fun paymentsFor(adId: String): List<AdvertisementPaymentEntity>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    public suspend fun insertAdvertisement(entity: AdvertisementEntity)

    @Update
    public suspend fun updateAdvertisement(entity: AdvertisementEntity)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    public suspend fun insertItems(items: List<AdvertisementItemEntity>)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    public suspend fun insertPayments(payments: List<AdvertisementPaymentEntity>)

    @Query("DELETE FROM advertisement_item WHERE ad_id = :adId")
    public suspend fun deleteItems(adId: String)

    @Query("DELETE FROM advertisement_payment WHERE ad_id = :adId")
    public suspend fun deletePayments(adId: String)

    @Query("DELETE FROM advertisement WHERE id = :id")
    public suspend fun deleteAdvertisement(id: String)

    /** Atualiza o estado com controle de versão (Art. I.12); devolve linhas afetadas. */
    @Query(
        "UPDATE advertisement SET status = :status, updated_at = :now, " +
            "row_version = row_version + 1 WHERE id = :id AND row_version = :expected",
    )
    public suspend fun updateStatus(
        id: String,
        status: String,
        now: Long,
        expected: Long,
    ): Int

    @Query(
        "SELECT e.id AS exemplar_id, e.internal_code AS internal_code, e.status AS status, " +
            "m.name AS model_name, mf.name AS manufacturer_name, m.scale AS scale, " +
            "p.id AS photo_id, p.path AS photo_path, p.is_primary AS photo_primary, " +
            "p.sort_order AS photo_sort, o.availability AS availability " +
            "FROM exemplar e " +
            "JOIN variant v ON v.id = e.variant_id " +
            "JOIN car_model m ON m.id = v.model_id " +
            "JOIN manufacturer mf ON mf.id = m.manufacturer_id " +
            "JOIN duplicate_offer o ON o.exemplar_id = e.id " +
            "LEFT JOIN photo p ON p.exemplar_id = e.id " +
            "WHERE e.status = 'OWNED' AND o.availability IN ('SALE', 'TRADE', 'BOTH') " +
            "ORDER BY m.name COLLATE NOCASE, e.internal_code, " +
            "p.is_primary DESC, p.sort_order ASC, p.captured_at ASC",
    )
    public fun observeAvailableExemplars(): Flow<List<AdAvailableRow>>

    @Query(
        "SELECT e.id AS exemplar_id, e.internal_code AS internal_code, e.status AS status, " +
            "m.name AS model_name, mf.name AS manufacturer_name, m.scale AS scale, " +
            "p.id AS photo_id, p.path AS photo_path, p.is_primary AS photo_primary, " +
            "p.sort_order AS photo_sort, o.availability AS availability " +
            "FROM exemplar e " +
            "JOIN variant v ON v.id = e.variant_id " +
            "JOIN car_model m ON m.id = v.model_id " +
            "JOIN manufacturer mf ON mf.id = m.manufacturer_id " +
            "LEFT JOIN duplicate_offer o ON o.exemplar_id = e.id " +
            "LEFT JOIN photo p ON p.exemplar_id = e.id " +
            "WHERE e.id IN (:ids) " +
            "ORDER BY m.name COLLATE NOCASE, e.internal_code, " +
            "p.is_primary DESC, p.sort_order ASC, p.captured_at ASC",
    )
    public suspend fun availableExemplarsByIds(ids: List<String>): List<AdAvailableRow>

    @Query(
        "SELECT e.id AS exemplar_id, e.internal_code AS internal_code, e.status AS status, " +
            "m.name AS model_name, mf.name AS manufacturer_name, m.scale AS scale, " +
            "p.id AS photo_id, p.path AS photo_path, p.is_primary AS photo_primary, " +
            "p.sort_order AS photo_sort " +
            "FROM exemplar e " +
            "JOIN variant v ON v.id = e.variant_id " +
            "JOIN car_model m ON m.id = v.model_id " +
            "JOIN manufacturer mf ON mf.id = m.manufacturer_id " +
            "LEFT JOIN photo p ON p.exemplar_id = e.id " +
            "WHERE e.id = :exemplarId " +
            "ORDER BY p.is_primary DESC, p.sort_order ASC, p.captured_at ASC",
    )
    public suspend fun exemplarRow(exemplarId: String): List<AdAvailableRow>

    @Query(
        "SELECT e.id FROM exemplar e " +
            "JOIN duplicate_offer o ON o.exemplar_id = e.id " +
            "WHERE e.id = :exemplarId AND e.status = 'OWNED' " +
            "AND o.availability IN ('SALE', 'TRADE', 'BOTH') LIMIT 1",
    )
    public suspend fun findAvailableExemplarId(exemplarId: String): String?

    @Query("SELECT EXISTS(SELECT 1 FROM advertisement_item WHERE exemplar_id = :exemplarId)")
    public suspend fun hasAdForExemplar(exemplarId: String): Boolean

    /** Anúncios ativos (`AVAILABLE`/`RESERVED`) vinculados ao exemplar negociado. */
    @Query(
        "SELECT a.* FROM advertisement a " +
            "JOIN advertisement_item i ON i.ad_id = a.id " +
            "WHERE i.exemplar_id = :exemplarId AND a.status IN ('AVAILABLE', 'RESERVED') " +
            "ORDER BY a.id",
    )
    public suspend fun findActiveAdsForExemplar(exemplarId: String): List<AdvertisementEntity>

    /** Atualiza o encerramento com controle de versão; 0 linhas = corrida/estado inválido. */
    @Query(
        "UPDATE advertisement SET status = :status, closure_reason = :reason, " +
            "closure_description = :description, closed_at = :closedAt, " +
            "closed_negotiation_id = :negotiationId, updated_at = :now, " +
            "row_version = row_version + 1 " +
            "WHERE id = :id AND row_version = :expected AND status IN ('AVAILABLE', 'RESERVED')",
    )
    public suspend fun updateClosure(
        id: String,
        status: String,
        reason: String?,
        description: String?,
        closedAt: Long?,
        negotiationId: String?,
        now: Long,
        expected: Long,
    ): Int

    @Insert(onConflict = OnConflictStrategy.ABORT)
    public suspend fun insertClosure(entity: AdvertisementClosureEntity)

    @Query(
        "SELECT * FROM advertisement_closure WHERE ad_id = :adId " +
            "ORDER BY (closed_at IS NULL), closed_at DESC, rowid DESC",
    )
    public suspend fun closuresFor(adId: String): List<AdvertisementClosureEntity>

    @Query(
        "SELECT i.exemplar_id AS exemplar_id, e.internal_code AS internal_code, " +
            "m.name AS model_name, e.status AS exemplar_status " +
            "FROM advertisement_item i " +
            "LEFT JOIN exemplar e ON e.id = i.exemplar_id " +
            "LEFT JOIN variant v ON v.id = e.variant_id " +
            "LEFT JOIN car_model m ON m.id = v.model_id " +
            "WHERE i.ad_id = :adId ORDER BY i.sort_order, i.id",
    )
    public suspend fun itemsWithExemplar(adId: String): List<AdItemExemplarRow>

    /** Reativação validada: volta para `AVAILABLE` e limpa os campos de encerramento atuais. */
    @Query(
        "UPDATE advertisement SET status = 'AVAILABLE', closure_reason = NULL, " +
            "closure_description = NULL, closed_at = NULL, closed_negotiation_id = NULL, " +
            "updated_at = :now, row_version = row_version + 1 " +
            "WHERE id = :id AND row_version = :expected",
    )
    public suspend fun reactivate(id: String, now: Long, expected: Long): Int
}
