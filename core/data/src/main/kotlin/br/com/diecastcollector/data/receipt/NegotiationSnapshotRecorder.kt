package br.com.diecastcollector.data.receipt

import br.com.diecastcollector.data.db.AppDatabase
import br.com.diecastcollector.data.db.dao.SnapshotExemplarRow
import br.com.diecastcollector.data.db.entity.NegotiationEntity
import br.com.diecastcollector.data.db.entity.NegotiationReceiptRevisionEntity
import br.com.diecastcollector.data.db.entity.NegotiationSnapshotEntity
import br.com.diecastcollector.data.db.entity.NegotiationSnapshotItemEntity
import br.com.diecastcollector.data.storage.ReceiptFileStore
import br.com.diecastcollector.domain.model.Condition
import br.com.diecastcollector.domain.model.MoneyCents
import br.com.diecastcollector.domain.model.NegotiationSnapshot
import br.com.diecastcollector.domain.model.NegotiationSnapshotItem
import br.com.diecastcollector.domain.model.NegotiationStatus
import br.com.diecastcollector.domain.model.NegotiationType
import br.com.diecastcollector.domain.model.IsoDate
import br.com.diecastcollector.domain.model.ReceiptFormat
import br.com.diecastcollector.domain.model.ReceiptIdentity
import br.com.diecastcollector.domain.model.ReceiptItemRole
import br.com.diecastcollector.domain.model.ReceiptOptions
import br.com.diecastcollector.domain.model.ReceiptRevision
import br.com.diecastcollector.domain.model.ReceiptSnapshotSource
import java.io.File
import java.time.Clock
import java.time.Instant
import java.time.ZoneId
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

/** Conversões entre entidades e modelos de domínio do comprovante. */
internal object ReceiptMappers {

    fun snapshotEntityToDomain(
        entity: NegotiationSnapshotEntity,
        items: List<NegotiationSnapshotItemEntity>,
    ): NegotiationSnapshot = NegotiationSnapshot(
        negotiationId = entity.negotiationId,
        source = runCatching { ReceiptSnapshotSource.valueOf(entity.source) }
            .getOrDefault(ReceiptSnapshotSource.NEGOTIATION_CLOSE),
        capturedAt = Instant.ofEpochMilli(entity.capturedAt),
        negotiationType = NegotiationType.valueOf(entity.negotiationType),
        negotiationStatus = NegotiationStatus.valueOf(entity.negotiationStatus),
        startedAt = Instant.ofEpochMilli(entity.startedAt),
        closedAt = Instant.ofEpochMilli(entity.closedAt),
        counterparty = entity.counterparty,
        channel = entity.channel,
        amount = entity.amountCents?.let { runCatching { MoneyCents(it) }.getOrNull() },
        currency = entity.currency,
        notes = entity.notes,
        deliveredExemplarId = entity.deliveredExemplarId,
        receivedExemplarId = entity.receivedExemplarId,
        items = items.map { itemEntityToDomain(it) },
    )

    fun itemEntityToDomain(entity: NegotiationSnapshotItemEntity): NegotiationSnapshotItem {
        val value = entity.estimatedValueCents?.let { runCatching { MoneyCents(it) }.getOrNull() }
        val date = entity.estimatedValueDate?.let { IsoDate.parseIsoOrNull(it) }
        val validEstimate = value != null && date != null
        return NegotiationSnapshotItem(
            id = entity.id,
            negotiationId = entity.negotiationId,
            role = ReceiptItemRole.valueOf(entity.role),
            sortOrder = entity.sortOrder,
            exemplarId = entity.exemplarId,
            internalCode = entity.internalCode,
            modelName = entity.modelName,
            manufacturerName = entity.manufacturerName,
            seriesName = entity.seriesName,
            scale = entity.scale,
            manufacturerCode = entity.manufacturerCode,
            colorName = entity.colorName,
            variantName = entity.variantName,
            condition = entity.condition?.let { runCatching { Condition.valueOf(it) }.getOrNull() },
            quantity = entity.quantity,
            estimatedValue = if (validEstimate) value else null,
            estimatedValueDate = if (validEstimate) date else null,
            notes = entity.notes,
            photoSnapshotPath = entity.photoSnapshotPath,
            photoSha256 = entity.photoSha256,
            photoUnavailable = entity.photoUnavailable,
        )
    }

    fun revisionEntityToDomain(entity: NegotiationReceiptRevisionEntity): ReceiptRevision =
        ReceiptRevision(
            id = entity.id,
            requestId = entity.requestId,
            receiptId = entity.receiptId,
            revisionNumber = entity.revisionNumber,
            issuedAt = Instant.ofEpochMilli(entity.issuedAt),
            format = runCatching { ReceiptFormat.valueOf(entity.format) }.getOrDefault(ReceiptFormat.PDF),
            snapshotSource = runCatching { ReceiptSnapshotSource.valueOf(entity.snapshotSource) }
                .getOrDefault(ReceiptSnapshotSource.NEGOTIATION_CLOSE),
            options = ReceiptOptions(
                includePhotos = entity.includePhotos,
                includeValues = entity.includeValues,
                includeParticipants = entity.includeParticipants,
                includeNotes = entity.includeNotes,
                includeManufacturerCode = entity.includeManufacturerCode,
                includeSeries = entity.includeSeries,
                includeScale = entity.includeScale,
                includeColor = entity.includeColor,
                includeVariant = entity.includeVariant,
                includeCondition = entity.includeCondition,
                includeAppBranding = entity.includeAppBranding,
            ),
            identity = ReceiptIdentity(
                displayName = entity.displayName,
                collectionName = entity.collectionName,
                alias = entity.alias,
            ),
            logoSnapshotPath = entity.logoSnapshotPath,
            logoSha256 = entity.logoSha256,
            contentHash = entity.contentHash,
        )
}

/**
 * Grava o snapshot imutável de uma negociação concluída (SPEC 040).
 *
 * Roda dentro da transação de `closeSale`/`closeTrade` (origem `NEGOTIATION_CLOSE`) ou,
 * na primeira emissão confirmada de legado, dentro da transação da emissão
 * (`LEGACY_AT_EMISSION`). Nenhuma regra de anúncio participa.
 *
 * A cópia da foto é feita em arquivo temporário privado e promovida com `rename`; falha de
 * cópia **não** derruba a conclusão: marca `photo_unavailable = 1`. Os arquivos promovidos
 * são devolvidos para que o chamador os remova se a transação do banco falhar.
 */
@Singleton
public class NegotiationSnapshotRecorder @Inject constructor(
    private val database: AppDatabase,
    private val fileStore: ReceiptFileStore,
    private val clock: Clock,
) {

    /**
     * Grava snapshot + itens da negociação, se ainda não existir.
     * Devolve a lista de arquivos promovidos (para rollback pelo chamador).
     */
    public suspend fun record(
        negotiationId: String,
        source: ReceiptSnapshotSource = ReceiptSnapshotSource.NEGOTIATION_CLOSE,
    ): List<File> {
        val dao = database.receiptDao()
        if (dao.findSnapshot(negotiationId) != null) return emptyList()
        val negotiation = database.negotiationDao().findById(negotiationId)
            ?: error("Negociação não encontrada para snapshot.")
        val promoted = mutableListOf<File>()
        val snapshot = readSnapshot(negotiation, source, copyPhoto = true, promoted = promoted)
            ?: error("Negociação concluída precisa de data de fechamento.")
        val entity = NegotiationSnapshotEntity(
            negotiationId = snapshot.negotiationId,
            source = snapshot.source.name,
            capturedAt = snapshot.capturedAt.toEpochMilli(),
            negotiationType = snapshot.negotiationType.name,
            negotiationStatus = snapshot.negotiationStatus.name,
            startedAt = snapshot.startedAt.toEpochMilli(),
            closedAt = snapshot.closedAt.toEpochMilli(),
            counterparty = snapshot.counterparty,
            channel = snapshot.channel,
            amountCents = snapshot.amount?.cents,
            currency = snapshot.currency,
            notes = snapshot.notes,
            deliveredExemplarId = snapshot.deliveredExemplarId,
            receivedExemplarId = snapshot.receivedExemplarId,
            rowVersion = 0L,
        )
        val items = snapshot.items.map { item ->
            NegotiationSnapshotItemEntity(
                id = item.id,
                negotiationId = item.negotiationId,
                role = item.role.name,
                sortOrder = item.sortOrder,
                exemplarId = item.exemplarId,
                internalCode = item.internalCode,
                modelName = item.modelName,
                manufacturerName = item.manufacturerName,
                seriesName = item.seriesName,
                scale = item.scale,
                manufacturerCode = item.manufacturerCode,
                colorName = item.colorName,
                variantName = item.variantName,
                condition = item.condition?.name,
                quantity = item.quantity,
                estimatedValueCents = item.estimatedValue?.cents,
                estimatedValueDate = item.estimatedValueDate?.toIsoString(),
                notes = item.notes,
                photoSnapshotPath = item.photoSnapshotPath,
                photoSha256 = item.photoSha256,
                photoUnavailable = item.photoUnavailable,
            )
        }
        try {
            dao.insertSnapshot(entity)
            dao.insertSnapshotItems(items)
        } catch (error: Throwable) {
            promoted.forEach { runCatching { it.delete() } }
            throw error
        }
        return promoted
    }

    /**
     * Monta o snapshot em memória com os dados atuais, sem persistir nem copiar foto.
     * Usado pela pré-visualização de legado (somente leitura).
     */
    public suspend fun buildTransientSnapshot(
        negotiationId: String,
        source: ReceiptSnapshotSource = ReceiptSnapshotSource.LEGACY_AT_EMISSION,
    ): NegotiationSnapshot? {
        val negotiation = database.negotiationDao().findById(negotiationId) ?: return null
        return readSnapshot(negotiation, source, copyPhoto = false, promoted = null)
    }

    private suspend fun readSnapshot(
        negotiation: NegotiationEntity,
        source: ReceiptSnapshotSource,
        copyPhoto: Boolean,
        promoted: MutableList<File>?,
    ): NegotiationSnapshot? {
        val closedAt = negotiation.closedAt ?: return null
        val type = runCatching { NegotiationType.valueOf(negotiation.type) }.getOrNull() ?: return null
        val status = runCatching { NegotiationStatus.valueOf(negotiation.status) }.getOrNull() ?: return null
        if (status != NegotiationStatus.CLOSED) return null
        val isoDate = Instant.ofEpochMilli(closedAt).atZone(ZoneId.systemDefault())
            .toLocalDate().toString()
        val items = mutableListOf<NegotiationSnapshotItem>()
        items += readItem(negotiation, negotiation.exemplarId, ReceiptItemRole.DELIVERED, 0, isoDate, copyPhoto, promoted)
        if (type == NegotiationType.TRADE) {
            negotiation.receivedExemplarId?.takeIf { it.isNotBlank() }?.let { receivedId ->
                items += readItem(negotiation, receivedId, ReceiptItemRole.RECEIVED, 0, isoDate, copyPhoto, promoted)
            }
        }
        return NegotiationSnapshot(
            negotiationId = negotiation.id,
            source = source,
            capturedAt = Instant.now(clock),
            negotiationType = type,
            negotiationStatus = status,
            startedAt = Instant.ofEpochMilli(negotiation.startedAt),
            closedAt = Instant.ofEpochMilli(closedAt),
            counterparty = negotiation.counterparty,
            channel = negotiation.channel,
            amount = negotiation.amountCents?.let { runCatching { MoneyCents(it) }.getOrNull() },
            currency = negotiation.currency,
            notes = negotiation.notes,
            deliveredExemplarId = negotiation.exemplarId,
            receivedExemplarId = if (type == NegotiationType.TRADE) negotiation.receivedExemplarId else null,
            items = items,
        )
    }

    private suspend fun readItem(
        negotiation: NegotiationEntity,
        exemplarId: String,
        role: ReceiptItemRole,
        sortOrder: Int,
        isoDate: String,
        copyPhoto: Boolean,
        promoted: MutableList<File>?,
    ): NegotiationSnapshotItem {
        val dao = database.receiptDao()
        val row: SnapshotExemplarRow? = dao.findSnapshotExemplarRow(exemplarId)
        val valuation = dao.findLastValuationUntil(exemplarId, isoDate)
        val photoPath = dao.findPrimaryPhotoPath(exemplarId)
        var storedPath: String? = null
        var storedSha: String? = null
        var photoUnavailable = true
        if (photoPath != null) {
            if (copyPhoto) {
                val sourceFile = fileStore.resolvePhotoSource(photoPath)
                if (sourceFile != null) {
                    val stored = fileStore.storePhoto(negotiation.id, exemplarId, sourceFile)
                    if (stored != null) {
                        storedPath = stored.relativePath
                        storedSha = stored.sha256
                        photoUnavailable = false
                        fileStore.resolve(stored.relativePath)?.let { promoted?.add(it) }
                    }
                }
            } else {
                storedPath = photoPath
                photoUnavailable = false
            }
        }
        val condition = row?.condition?.let { runCatching { Condition.valueOf(it) }.getOrNull() }
        val estimateValue = valuation?.valueCents?.let { runCatching { MoneyCents(it) }.getOrNull() }
        val estimateDate = valuation?.date?.let { IsoDate.parseIsoOrNull(it) }
        val validEstimate = estimateValue != null && estimateDate != null
        return NegotiationSnapshotItem(
            id = UUID.randomUUID().toString(),
            negotiationId = negotiation.id,
            role = role,
            sortOrder = sortOrder,
            exemplarId = exemplarId,
            internalCode = row?.internalCode,
            modelName = row?.modelName,
            manufacturerName = row?.manufacturerName,
            seriesName = row?.seriesName,
            scale = row?.scale,
            manufacturerCode = row?.manufacturerCode,
            colorName = row?.colorName,
            variantName = row?.variantName,
            condition = condition,
            quantity = 1,
            estimatedValue = if (validEstimate) estimateValue else null,
            estimatedValueDate = if (validEstimate) estimateDate else null,
            notes = row?.notes,
            photoSnapshotPath = storedPath,
            photoSha256 = storedSha,
            photoUnavailable = photoUnavailable,
        )
    }
}
