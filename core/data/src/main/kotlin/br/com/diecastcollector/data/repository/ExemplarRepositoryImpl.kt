package br.com.diecastcollector.data.repository

import android.database.sqlite.SQLiteConstraintException
import br.com.diecastcollector.data.db.AuditLogWriter
import br.com.diecastcollector.data.db.AppDatabase
import br.com.diecastcollector.data.db.TransactionRunner
import br.com.diecastcollector.data.db.entity.AcquisitionEntity
import br.com.diecastcollector.data.db.entity.ExemplarEntity
import br.com.diecastcollector.data.db.entity.MovementEntity
import br.com.diecastcollector.data.mapper.toDomain
import br.com.diecastcollector.domain.error.DomainError
import br.com.diecastcollector.domain.error.DomainResult
import br.com.diecastcollector.domain.model.Condition
import br.com.diecastcollector.domain.model.Exemplar
import br.com.diecastcollector.domain.model.ExemplarStatus
import br.com.diecastcollector.domain.model.PageResult
import br.com.diecastcollector.domain.model.PackagingCondition
import br.com.diecastcollector.domain.repository.AddExemplarOutcome
import br.com.diecastcollector.domain.repository.ExemplarDependents
import br.com.diecastcollector.domain.repository.ExemplarMoveRequest
import br.com.diecastcollector.domain.repository.ExemplarRepository
import br.com.diecastcollector.domain.repository.NewAcquisition
import br.com.diecastcollector.domain.repository.NewExemplar
import java.io.IOException
import java.time.Clock
import java.time.Instant
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * Cadastro de exemplar em **uma transação** (regra 1 de `data-model.md`).
 *
 * O que a transação garante: ou nascem exemplar + aquisição + movimentação inicial +
 * trilha de auditoria, ou não nasce nada. Um cadastro com preço e sem exemplar (ou o
 * contrário) é impossível por construção.
 *
 * O código interno é gerado aqui, e não na tela, porque é aqui que existe acesso ao
 * banco para garantir unicidade (FR-038). A coluna tem índice único; se outra escrita
 * ganhar a corrida, o erro vira `Duplicate` em vez de estourar como SQL cru.
 */
@Singleton
public class ExemplarRepositoryImpl @Inject constructor(
    private val database: AppDatabase,
    private val transactionRunner: TransactionRunner,
    private val auditLogWriter: AuditLogWriter,
    private val clock: Clock,
) : ExemplarRepository {

    override fun observeOwned(): Flow<List<Exemplar>> =
        database.exemplarDao().observeOwned().map { rows -> rows.map { it.toDomain() } }

    override fun observeOwnedPage(limit: Int, offset: Int): Flow<PageResult<Exemplar>> {
        val safeLimit = limit.coerceAtLeast(1)
        val safeOffset = offset.coerceAtLeast(0)
        return database.exemplarDao().observeOwnedPage(safeLimit + 1, safeOffset).map { rows ->
            PageResult(
                items = rows.take(safeLimit).map { it.toDomain() },
                hasMore = rows.size > safeLimit,
            )
        }
    }

    override fun observeByVariant(variantId: String): Flow<List<Exemplar>> =
        database.exemplarDao().observeByVariant(variantId).map { rows -> rows.map { it.toDomain() } }

    override suspend fun findById(id: String): Exemplar? =
        database.exemplarDao().findById(id)?.toDomain()

    override suspend fun add(draft: NewExemplar): DomainResult<AddExemplarOutcome> = try {
        Result.success(insertInTransaction(draft))
    } catch (error: Throwable) {
        Result.failure(mapError(error))
    }

    private suspend fun insertInTransaction(draft: NewExemplar): AddExemplarOutcome =
        transactionRunner.inTransaction {
            val now = Instant.now(clock)
            val millis = now.toEpochMilli()
            val exemplarDao = database.exemplarDao()
            val exemplarId = UUID.randomUUID().toString()

            exemplarDao.insert(
                ExemplarEntity(
                    id = exemplarId,
                    variantId = draft.variantId,
                    internalCode = nextInternalCode(),
                    condition = draft.condition.name,
                    packagingCondition = draft.packagingCondition?.name,
                    locationId = draft.locationId,
                    status = "OWNED",
                    notes = draft.notes,
                    rowVersion = 0L,
                    createdAt = millis,
                    updatedAt = millis,
                ),
            )

            // Movimentação inicial: mesmo já estando no lugar, o histórico começa aqui.
            if (draft.locationId != null) {
                database.movementDao().insert(
                    MovementEntity(
                        id = UUID.randomUUID().toString(),
                        exemplarId = exemplarId,
                        at = millis,
                        fromLocationId = null,
                        toLocationId = draft.locationId,
                        note = "Cadastro inicial",
                    ),
                )
            }

            draft.acquisition?.let { acquisition ->
                database.acquisitionDao().insert(acquisition.toEntity(exemplarId, millis))
            }

            auditLogWriter.record(
                entityType = ENTITY_TYPE,
                entityId = exemplarId,
                field = "created",
                oldValue = null,
                newValue = "exemplar da variante ${draft.variantId}",
                source = "app",
                at = now,
            )

            val stored = exemplarDao.findById(exemplarId) ?: error("Exemplar sumiu após inserção.")
            AddExemplarOutcome(
                exemplar = stored.toDomain(),
                sameVariantCount = exemplarDao.countByVariant(draft.variantId),
            )
        }

    override suspend fun updateDetails(
        id: String,
        condition: Condition,
        packagingCondition: PackagingCondition?,
        notes: String?,
        expectedRowVersion: Long,
    ): DomainResult<Exemplar> = try {
        val stored = transactionRunner.inTransaction {
            val current = database.exemplarDao().findById(id)
                ?: throw DomainError.NotFound
            val now = Instant.now(clock)
            val updated = database.exemplarDao().updateWithVersion(
                id = id,
                condition = condition.name,
                packagingCondition = packagingCondition?.name,
                notes = notes,
                updatedAt = now.toEpochMilli(),
                expectedVersion = expectedRowVersion,
            )
            if (updated == 0) throw DomainError.StaleWrite

            // Só o campo que mudou entra na trilha: auditoria de edição não é snapshot.
            if (current.condition != condition.name) {
                auditLogWriter.record(
                    entityType = ENTITY_TYPE,
                    entityId = id,
                    field = "condition",
                    oldValue = current.condition,
                    newValue = condition.name,
                    source = "app",
                    at = now,
                )
            }
            val newPackaging = packagingCondition?.name
            if (current.packagingCondition != newPackaging) {
                auditLogWriter.record(
                    entityType = ENTITY_TYPE,
                    entityId = id,
                    field = "packaging_condition",
                    oldValue = current.packagingCondition,
                    newValue = newPackaging,
                    source = "app",
                    at = now,
                )
            }
            if (current.notes != notes) {
                auditLogWriter.record(
                    entityType = ENTITY_TYPE,
                    entityId = id,
                    field = "notes",
                    oldValue = current.notes,
                    newValue = notes,
                    source = "app",
                    at = now,
                )
            }
            database.exemplarDao().findById(id) ?: throw DomainError.NotFound
        }
        Result.success(stored.toDomain())
    } catch (error: Throwable) {
        Result.failure(mapError(error))
    }

    override suspend fun move(
        id: String,
        toLocationId: String?,
        expectedRowVersion: Long,
        note: String?,
    ): DomainResult<Unit> = try {
        transactionRunner.inTransaction {
            val current = database.exemplarDao().findById(id)
                ?: throw DomainError.NotFound
            changeLocation(
                current = current,
                toLocationId = toLocationId,
                expectedRowVersion = expectedRowVersion,
                now = Instant.now(clock),
                note = note,
            )
        }
        Result.success(Unit)
    } catch (error: Throwable) {
        Result.failure(mapError(error))
    }

    /**
     * Movimentação em lote em uma única transação (FR-824, FR-835–FR-836, FR-838, FR-843–FR-844;
     * D-041-11). Valida tudo sobre o estado lido dentro da própria transação: lista vazia ou com
     * IDs repetidos, destino inexistente/arquivado, exemplar ausente/não OWNED, versão divergente
     * e destino igual à origem real de qualquer exemplar (D-041-06). Qualquer falha desfaz tudo.
     * A observação é trimada uma vez e replicada em cada `movement.note`; `exemplar.notes` não
     * é tocado (FR-828–FR-829).
     */
    override suspend fun moveMany(
        requests: List<ExemplarMoveRequest>,
        toLocationId: String?,
        note: String?,
    ): DomainResult<Int> = try {
        val moved = transactionRunner.inTransaction {
            if (requests.isEmpty()) {
                throw DomainError.Validation("Nenhum exemplar selecionado.")
            }
            if (requests.map { it.exemplarId }.toSet().size != requests.size) {
                throw DomainError.Validation("A seleção contém exemplares repetidos.")
            }
            if (toLocationId != null) {
                val destination = database.locationDao().findById(toLocationId)
                    ?: throw DomainError.NotFound
                if (destination.archivedAt != null) {
                    throw DomainError.Validation("A localização de destino está arquivada.")
                }
            }
            val now = Instant.now(clock)
            val normalizedNote = note?.trim()?.ifBlank { null }
            val exemplarDao = database.exemplarDao()
            requests.forEach { request ->
                val current = exemplarDao.findById(request.exemplarId)
                    ?: throw DomainError.NotFound
                if (current.status != ExemplarStatus.OWNED.name) {
                    throw DomainError.Validation("Um ou mais exemplares não estão disponíveis no acervo.")
                }
                if (current.rowVersion != request.expectedRowVersion) {
                    throw DomainError.StaleWrite
                }
                if (current.locationId == toLocationId) {
                    throw DomainError.Validation("Um ou mais exemplares já estão na localização de destino.")
                }
                changeLocation(
                    current = current,
                    toLocationId = toLocationId,
                    expectedRowVersion = request.expectedRowVersion,
                    now = now,
                    note = normalizedNote,
                )
            }
            requests.size
        }
        Result.success(moved)
    } catch (error: Throwable) {
        Result.failure(mapError(error))
    }

    /**
     * Efetiva a troca de localização de um exemplar já lido: vínculo, histórico e auditoria.
     * Quem chama decide a regra (o individual aceita a mesma origem com observação; o lote não).
     */
    private suspend fun changeLocation(
        current: ExemplarEntity,
        toLocationId: String?,
        expectedRowVersion: Long,
        now: Instant,
        note: String?,
    ) {
        val millis = now.toEpochMilli()
        val updated = database.exemplarDao().setLocation(
            id = current.id,
            locationId = toLocationId,
            at = millis,
            expectedVersion = expectedRowVersion,
        )
        if (updated == 0) throw DomainError.StaleWrite
        database.movementDao().insert(
            MovementEntity(
                id = UUID.randomUUID().toString(),
                exemplarId = current.id,
                at = millis,
                fromLocationId = current.locationId,
                toLocationId = toLocationId,
                note = note,
            ),
        )
        auditLogWriter.record(
            entityType = ENTITY_TYPE,
            entityId = current.id,
            field = "location_id",
            oldValue = current.locationId,
            newValue = toLocationId,
            source = "app",
            at = now,
        )
    }

    override suspend fun reassignVariant(id: String, toVariantId: String): DomainResult<Unit> = try {
        transactionRunner.inTransaction {
            val current = database.exemplarDao().findById(id)
                ?: throw DomainError.NotFound
            database.variantDao().findById(toVariantId)
                ?: throw DomainError.Validation("Variante de destino não encontrada.")
            val now = Instant.now(clock)
            val updated = database.exemplarDao().setVariant(
                id = id,
                variantId = toVariantId,
                updatedAt = now.toEpochMilli(),
                expectedVersion = current.rowVersion,
            )
            if (updated == 0) throw DomainError.StaleWrite
            // Classificação de escopo exemplar (Error Car) acompanha a unidade; a de
            // escopo variante fica na origem (data-model.md §8).
            database.rarityDao().moveExemplarClassifications(
                exemplarId = id,
                targetId = toVariantId,
                now = now.toEpochMilli(),
            )
            auditLogWriter.record(
                entityType = ENTITY_TYPE,
                entityId = id,
                field = "variant_id",
                oldValue = current.variantId,
                newValue = toVariantId,
                source = "app",
                at = now,
            )
        }
        Result.success(Unit)
    } catch (error: Throwable) {
        Result.failure(mapError(error))
    }

    override suspend fun countByVariant(variantId: String): Int =
        database.exemplarDao().countByVariant(variantId)

    override suspend fun archive(id: String, expectedRowVersion: Long): DomainResult<Unit> = try {
        transactionRunner.inTransaction {
            val current = database.exemplarDao().findById(id)
                ?: throw DomainError.NotFound
            if (current.status == ExemplarStatus.ARCHIVED.name) return@inTransaction

            val now = Instant.now(clock)
            val updated = database.exemplarDao().setStatus(
                id = id,
                status = ExemplarStatus.ARCHIVED.name,
                at = now.toEpochMilli(),
                expectedVersion = expectedRowVersion,
            )
            if (updated == 0) throw DomainError.StaleWrite
            auditLogWriter.record(
                entityType = ENTITY_TYPE,
                entityId = id,
                field = "status",
                oldValue = current.status,
                newValue = ExemplarStatus.ARCHIVED.name,
                source = "app",
                at = now,
            )
        }
        Result.success(Unit)
    } catch (error: Throwable) {
        Result.failure(mapError(error))
    }

    override suspend fun dependents(id: String): ExemplarDependents = ExemplarDependents(
        photos = database.photoDao().countByExemplar(id),
        acquisitions = database.acquisitionDao().countByExemplar(id),
        valuations = database.valuationDao().countByExemplar(id),
        movements = database.movementDao().countByExemplar(id),
        negotiations = database.negotiationDao().countByExemplar(id),
    )

    override suspend fun delete(id: String): DomainResult<Unit> = try {
        transactionRunner.inTransaction {
            database.exemplarDao().findById(id) ?: throw DomainError.NotFound
            val deps = dependents(id)
            if (deps.hasAny) throw DomainError.Blocked(blockedMessage(deps))

            // Error Car é da unidade física: encerra com histórico antes de remover o
            // exemplar, senão a FK RESTRICT bloquearia a exclusão (data-model.md §8).
            database.rarityDao().classificationsOfExemplar(id).forEach { classification ->
                database.rarityDao().deleteClassification(classification.id)
                auditLogWriter.record(
                    entityType = "rarity_classification",
                    entityId = classification.id,
                    field = "deleted",
                    oldValue = classification.status,
                    newValue = "exemplar excluído",
                    source = "rarity",
                    at = Instant.now(clock),
                )
            }

            database.exemplarDao().deleteById(id)
            auditLogWriter.record(
                entityType = ENTITY_TYPE,
                entityId = id,
                field = "deleted",
                oldValue = "exemplar sem vínculos",
                newValue = null,
                source = "app",
                at = Instant.now(clock),
            )
        }
        Result.success(Unit)
    } catch (error: Throwable) {
        Result.failure(mapError(error))
    }

    /** Explica o bloqueio em pt-BR com os vínculos que existem (FR-028). */
    private fun blockedMessage(deps: ExemplarDependents): String {
        val parts = buildList {
            if (deps.photos > 0) add("${deps.photos} foto(s)")
            if (deps.acquisitions > 0) add("${deps.acquisitions} aquisição(ões)")
            if (deps.valuations > 0) add("${deps.valuations} avaliação(ões)")
            if (deps.movements > 0) add("${deps.movements} movimentação(ões)")
            if (deps.negotiations > 0) add("${deps.negotiations} negociação(ões)")
        }
        return "Este exemplar tem ${parts.joinToString(", ")}. " +
            "Vínculos impedem a exclusão — arquive em vez de excluir."
    }

    /**
     * Código legível, sequencial na prática: `HW-000123`.
     * A tentativa extra existe porque duas telas podem cadastrar ao mesmo tempo; o
     * índice único é a garantia final, não o `COUNT`.
     */
    private suspend fun nextInternalCode(): String {
        val exemplarDao = database.exemplarDao()
        var candidate = exemplarDao.countAll() + 1
        repeat(MAX_CODE_ATTEMPTS) {
            val code = "HW-%06d".format(candidate)
            if (exemplarDao.findByInternalCode(code) == null) return code
            candidate++
        }
        return "HW-${UUID.randomUUID().toString().take(8).uppercase()}"
    }

    private fun mapError(error: Throwable): Throwable = when {
        error is DomainError -> error
        error is SQLiteConstraintException && error.message?.contains("internal_code") == true ->
            DomainError.Duplicate
        error is SQLiteConstraintException ->
            DomainError.Validation("Registro viola uma regra de integridade do banco.")
        error is IOException -> DomainError.Storage(error.message ?: "Falha de armazenamento.")
        else -> DomainError.Storage(error.message ?: "Falha ao salvar o exemplar.")
    }

    private companion object {
        const val ENTITY_TYPE = "exemplar"
        const val MAX_CODE_ATTEMPTS = 5
    }
}

private fun NewAcquisition.toEntity(exemplarId: String, millis: Long): AcquisitionEntity = AcquisitionEntity(
    id = UUID.randomUUID().toString(),
    exemplarId = exemplarId,
    date = date.toIsoString(),
    priceCents = price?.cents,
    shippingCents = shipping?.cents,
    discountCents = discount?.cents,
    currency = "BRL",
    store = store,
    seller = seller,
    method = method,
    notes = notes,
    createdAt = millis,
    updatedAt = millis,
)
