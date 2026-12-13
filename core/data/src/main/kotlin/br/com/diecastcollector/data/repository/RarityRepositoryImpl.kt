package br.com.diecastcollector.data.repository

import br.com.diecastcollector.data.db.AppDatabase
import br.com.diecastcollector.data.db.AuditLogWriter
import br.com.diecastcollector.data.db.TransactionRunner
import br.com.diecastcollector.data.db.dao.RarityBadgeRow
import br.com.diecastcollector.data.db.dao.RarityClassificationRow
import br.com.diecastcollector.data.db.entity.RarityClassificationEntity
import br.com.diecastcollector.data.db.entity.RarityClassificationPhotoEntity
import br.com.diecastcollector.data.db.entity.RaritySourceEntity
import br.com.diecastcollector.data.db.entity.RarityTypeEntity
import br.com.diecastcollector.domain.error.DomainError
import br.com.diecastcollector.domain.error.DomainResult
import br.com.diecastcollector.domain.model.RarityBadge
import br.com.diecastcollector.domain.model.RarityClassification
import br.com.diecastcollector.domain.model.RarityClassificationDraft
import br.com.diecastcollector.domain.model.RarityCount
import br.com.diecastcollector.domain.model.RarityFamily
import br.com.diecastcollector.domain.model.RarityPendingRow
import br.com.diecastcollector.domain.model.RarityPhotoEvidence
import br.com.diecastcollector.domain.model.RarityReport
import br.com.diecastcollector.domain.model.RaritySource
import br.com.diecastcollector.domain.model.RaritySourceCategory
import br.com.diecastcollector.domain.model.RarityStatus
import br.com.diecastcollector.domain.model.RaritySummary
import br.com.diecastcollector.domain.model.RarityTargetScope
import br.com.diecastcollector.domain.model.RarityType
import br.com.diecastcollector.domain.repository.RarityRepository
import br.com.diecastcollector.domain.usecase.RarityRules
import java.time.Clock
import java.time.Instant
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * Implementação local das raridades (FR-3060–FR-3101).
 *
 * Toda escrita passa por uma transação: a classificação, as fontes, os vínculos de foto e a
 * trilha de auditoria entram juntos ou não entram (Art. I.8). Nenhum valor financeiro é lido
 * ou escrito aqui (RN-04).
 */
@Singleton
public class RarityRepositoryImpl @Inject constructor(
    private val database: AppDatabase,
    private val transactionRunner: TransactionRunner,
    private val auditLogWriter: AuditLogWriter,
    private val clock: Clock,
) : RarityRepository {

    override fun observeTypes(includeInactive: Boolean): Flow<List<RarityType>> =
        database.rarityDao().observeTypes(includeInactive)
            .map { rows -> rows.map(RarityTypeEntity::toDomain) }

    override fun observeByVariant(variantId: String): Flow<List<RarityClassification>> =
        database.rarityDao().observeByVariant(variantId).map { rows -> rows.map { toDomain(it) } }

    override fun observeByExemplar(exemplarId: String): Flow<List<RarityClassification>> =
        database.rarityDao().observeByExemplar(exemplarId).map { rows -> rows.map { toDomain(it) } }

    override fun observeBadges(): Flow<Map<String, RaritySummary>> =
        database.rarityDao().observeBadges().map { rows -> rows.toSummaries() }

    override suspend fun findType(id: String): RarityType? =
        database.rarityDao().findType(id)?.toDomain()

    override suspend fun findClassification(id: String): RarityClassification? {
        val row = database.rarityDao().findClassification(id) ?: return null
        return toDomain(row)
    }

    override suspend fun exemplarVariantId(exemplarId: String): String? =
        database.rarityDao().findExemplarVariant(exemplarId)

    override suspend fun saveType(type: RarityType): DomainResult<RarityType> = try {
        RarityRules.requireValidTypeName(type.name)
        val dao = database.rarityDao()
        val current = dao.findType(type.id)
        val now = Instant.now(clock).toEpochMilli()
        if (current == null) {
            dao.insertType(
                RarityTypeEntity(
                    id = type.id,
                    code = type.code,
                    name = type.name.trim(),
                    family = type.family.name,
                    targetScope = type.targetScope.name,
                    description = type.description,
                    identifyingFeatures = type.identifyingFeatures,
                    isSystem = type.isSystem,
                    isActive = true,
                    sortOrder = type.sortOrder,
                    archivedAt = null,
                    createdAt = now,
                    updatedAt = now,
                ),
            )
        } else {
            dao.updateType(
                current.copy(
                    name = type.name.trim(),
                    description = type.description ?: current.description,
                    identifyingFeatures = type.identifyingFeatures ?: current.identifyingFeatures,
                    sortOrder = type.sortOrder,
                    updatedAt = now,
                ),
            )
        }
        Result.success(type.copy(name = type.name.trim()))
    } catch (error: Throwable) {
        Result.failure(error.asRarityError("Falha ao salvar o tipo de raridade."))
    }

    override suspend fun setTypeActive(id: String, active: Boolean): DomainResult<Unit> = try {
        database.rarityDao().setTypeActive(id, active, Instant.now(clock).toEpochMilli())
        Result.success(Unit)
    } catch (error: Throwable) {
        Result.failure(error.asRarityError("Falha ao atualizar o tipo de raridade."))
    }

    override suspend fun deleteType(id: String): DomainResult<Unit> = try {
        val dao = database.rarityDao()
        val type = dao.findType(id) ?: throw DomainError.NotFound
        if (type.isSystem) {
            throw DomainError.Blocked("Tipos predefinidos podem ser desativados, não excluídos.")
        }
        if (dao.countClassifications(id) > 0) {
            throw DomainError.Blocked("Este tipo tem classificações. Desative em vez de excluir.")
        }
        dao.archiveType(id, Instant.now(clock).toEpochMilli())
        Result.success(Unit)
    } catch (error: Throwable) {
        Result.failure(error.asRarityError("Falha ao excluir o tipo de raridade."))
    }

    override suspend fun saveClassification(
        draft: RarityClassificationDraft,
    ): DomainResult<RarityClassification> = try {
        val dao = database.rarityDao()
        val type = dao.findType(draft.typeId)?.toDomain() ?: throw DomainError.NotFound
        RarityRules.requireValidDraft(draft, type)
        val status = RarityRules.settleStatus(draft.status, draft.sources)
        val id = draft.id ?: UUID.randomUUID().toString()
        transactionRunner.inTransaction {
            val now = Instant.now(clock)
            dao.findExemplarVariantOrNull(draft.exemplarId)?.let { owner ->
                if (owner != draft.variantId) {
                    throw DomainError.Validation("O exemplar escolhido não é desta variante.")
                }
            }
            val previous = dao.findClassificationEntity(id)
            if (previous == null) {
                val exemplarId = draft.exemplarId
                val repeated = if (exemplarId == null) {
                    dao.findVariantClassification(draft.variantId, draft.typeId)
                } else {
                    dao.findExemplarClassification(exemplarId, draft.typeId)
                }
                if (repeated != null) throw DomainError.Duplicate
                dao.insertClassification(
                    RarityClassificationEntity(
                        id = id,
                        rarityTypeId = draft.typeId,
                        variantId = draft.variantId,
                        exemplarId = draft.exemplarId,
                        status = status.name,
                        editionName = draft.editionName.cleanOrNull(),
                        seriesId = draft.seriesId,
                        year = draft.year,
                        manufacturerId = draft.manufacturerId,
                        editionCode = draft.editionCode.cleanOrNull(),
                        productionQuantity = draft.productionQuantity,
                        region = draft.region.cleanOrNull(),
                        eventName = draft.eventName.cleanOrNull(),
                        storeName = draft.storeName.cleanOrNull(),
                        specialFeatures = draft.specialFeatures.cleanOrNull(),
                        notes = draft.notes.cleanOrNull(),
                        createdAt = now.toEpochMilli(),
                        updatedAt = now.toEpochMilli(),
                    ),
                )
                auditLogWriter.record("rarity_classification", id, "created", null, type.name, "rarity")
            } else {
                dao.updateClassification(
                    previous.copy(
                        status = status.name,
                        editionName = draft.editionName.cleanOrNull(),
                        seriesId = draft.seriesId,
                        year = draft.year,
                        manufacturerId = draft.manufacturerId,
                        editionCode = draft.editionCode.cleanOrNull(),
                        productionQuantity = draft.productionQuantity,
                        region = draft.region.cleanOrNull(),
                        eventName = draft.eventName.cleanOrNull(),
                        storeName = draft.storeName.cleanOrNull(),
                        specialFeatures = draft.specialFeatures.cleanOrNull(),
                        notes = draft.notes.cleanOrNull(),
                        updatedAt = now.toEpochMilli(),
                    ),
                )
                if (previous.status != status.name) {
                    auditLogWriter.record(
                        "rarity_classification",
                        id,
                        "status",
                        previous.status,
                        status.name,
                        "rarity",
                    )
                } else {
                    auditLogWriter.record(
                        "rarity_classification",
                        id,
                        "updated",
                        previous.notes,
                        draft.notes.cleanOrNull(),
                        "rarity",
                    )
                }
                dao.deleteSources(id)
            }
            draft.sources.forEach { source ->
                dao.insertSource(
                    RaritySourceEntity(
                        id = UUID.randomUUID().toString(),
                        classificationId = id,
                        category = source.category.name,
                        title = source.title.trim(),
                        reference = source.reference.cleanOrNull(),
                        consultedAt = source.consultedAt?.toEpochMilli(),
                        notes = source.notes.cleanOrNull(),
                        createdAt = now.toEpochMilli(),
                    ),
                )
            }
            if (draft.sources.isNotEmpty()) {
                auditLogWriter.record(
                    "rarity_classification",
                    id,
                    "source",
                    null,
                    draft.sources.joinToString("; ") { it.title.trim() },
                    "rarity",
                )
            }
            dao.deletePhotoLinks(id)
            draft.photos.distinctBy { it.photoId }.forEachIndexed { index, evidence ->
                // A foto pertence ao exemplar: id inexistente não pode quebrar a FK nem
                // derrubar a classificação; o vínculo é descartado e fica na auditoria.
                if (dao.photoExists(evidence.photoId)) {
                    dao.insertPhotoLink(
                        RarityClassificationPhotoEntity(
                            classificationId = id,
                            photoId = evidence.photoId,
                            caption = evidence.caption?.trim()?.takeIf { it.isNotEmpty() },
                            sortOrder = index,
                        ),
                    )
                } else {
                    auditLogWriter.record(
                        "rarity_classification",
                        id,
                        "photo",
                        evidence.photoId,
                        null,
                        "rarity",
                    )
                }
            }
        }
        val saved = findClassification(id) ?: throw DomainError.NotFound
        Result.success(saved)
    } catch (error: Throwable) {
        Result.failure(error.asRarityError("Falha ao salvar a classificação."))
    }

    override suspend fun removeClassification(id: String): DomainResult<Unit> = try {
        transactionRunner.inTransaction {
            val dao = database.rarityDao()
            val current = dao.findClassificationEntity(id) ?: return@inTransaction
            dao.deleteClassification(id)
            auditLogWriter.record(
                "rarity_classification",
                id,
                "deleted",
                current.status,
                null,
                "rarity",
            )
        }
        Result.success(Unit)
    } catch (error: Throwable) {
        Result.failure(error.asRarityError("Falha ao remover a classificação."))
    }

    override suspend fun report(): RarityReport {
        val dao = database.rarityDao()
        return RarityReport(
            counts = dao.reportCounts().map { row ->
                RarityCount(
                    typeId = row.typeId,
                    typeName = row.typeName,
                    family = RarityFamily.valueOf(row.family),
                    variantCount = row.variantCount,
                    exemplarCount = row.exemplarCount,
                )
            },
            pending = dao.reportPending().map { row ->
                RarityPendingRow(
                    variantId = row.variantId,
                    variantLabel = row.variantLabel,
                    typeId = row.typeId,
                    typeName = row.typeName,
                    status = parseStatus(row.status),
                    eventName = row.eventName,
                    storeName = row.storeName,
                    region = row.region,
                    editionName = row.editionName,
                    editionCode = row.editionCode,
                    productionQuantity = row.productionQuantity,
                    specialFeatures = row.specialFeatures,
                    notes = row.notes,
                )
            },
            variantTotal = dao.distinctVariantTotal(),
            exemplarTotal = dao.distinctExemplarTotal(),
        )
    }

    private suspend fun toDomain(row: RarityClassificationRow): RarityClassification {
        val dao = database.rarityDao()
        val entity = row.classification
        val sources = dao.sourcesOf(entity.id).map { it.toDomain() }
        return RarityClassification(
            id = entity.id,
            typeId = entity.rarityTypeId,
            typeName = row.typeName,
            typeCode = row.typeCode,
            family = parseFamily(row.family),
            variantId = entity.variantId,
            exemplarId = entity.exemplarId,
            status = parseStatus(entity.status),
            editionName = entity.editionName,
            seriesId = entity.seriesId,
            year = entity.year,
            manufacturerId = entity.manufacturerId,
            editionCode = entity.editionCode,
            productionQuantity = entity.productionQuantity,
            region = entity.region,
            eventName = entity.eventName,
            storeName = entity.storeName,
            specialFeatures = entity.specialFeatures,
            notes = entity.notes,
            sources = sources,
            photos = dao.photoLinksOf(entity.id).map { link ->
                RarityPhotoEvidence(photoId = link.photoId, caption = link.caption)
            },
            createdAt = Instant.ofEpochMilli(entity.createdAt),
            updatedAt = Instant.ofEpochMilli(entity.updatedAt),
        )
    }

    private fun List<RarityBadgeRow>.toSummaries(): Map<String, RaritySummary> =
        groupBy { it.variantId }.mapValues { (variantId, rows) ->
            val badges = rows.map { row ->
                RarityBadge(
                    typeId = row.typeId,
                    typeName = row.typeName,
                    typeCode = row.typeCode,
                    family = parseFamily(row.family),
                    status = parseStatus(row.status),
                )
            }
            RaritySummary(
                variantId = variantId,
                badges = badges,
                strongestStatus = RarityRules.strongest(badges.map { it.status }),
            )
        }
}

/** Variante do exemplar, com `NULL` quando o exemplar não existe. */
private suspend fun br.com.diecastcollector.data.db.dao.RarityDao.findExemplarVariantOrNull(
    exemplarId: String?,
): String? {
    if (exemplarId == null) return null
    return findExemplarVariant(exemplarId)
        ?: throw DomainError.Validation("O exemplar escolhido não existe.")
}

private fun String?.cleanOrNull(): String? = this?.trim()?.takeIf { it.isNotEmpty() }

private fun parseStatus(value: String): RarityStatus =
    runCatching { RarityStatus.valueOf(value) }.getOrDefault(RarityStatus.PENDING)

private fun parseFamily(value: String): RarityFamily =
    runCatching { RarityFamily.valueOf(value) }.getOrDefault(RarityFamily.OTHER)

private fun parseScope(value: String): RarityTargetScope =
    runCatching { RarityTargetScope.valueOf(value) }.getOrDefault(RarityTargetScope.VARIANT)

private fun parseCategory(value: String): RaritySourceCategory =
    runCatching { RaritySourceCategory.valueOf(value) }.getOrDefault(RaritySourceCategory.OTHER)

private fun RaritySourceEntity.toDomain(): RaritySource = RaritySource(
    id = id,
    classificationId = classificationId,
    category = parseCategory(category),
    title = title,
    reference = reference,
    consultedAt = consultedAt?.let(Instant::ofEpochMilli),
    notes = notes,
    createdAt = Instant.ofEpochMilli(createdAt),
)

private fun RarityTypeEntity.toDomain(): RarityType = RarityType(
    id = id,
    code = code,
    name = name,
    family = parseFamily(family),
    targetScope = parseScope(targetScope),
    description = description,
    identifyingFeatures = identifyingFeatures,
    isSystem = isSystem,
    isActive = isActive,
    sortOrder = sortOrder,
    archivedAt = archivedAt?.let(Instant::ofEpochMilli),
)

private fun Throwable.asRarityError(fallback: String): DomainError =
    this as? DomainError ?: DomainError.Storage(message ?: fallback)
