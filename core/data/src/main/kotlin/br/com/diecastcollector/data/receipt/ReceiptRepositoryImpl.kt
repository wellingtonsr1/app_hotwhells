package br.com.diecastcollector.data.receipt

import br.com.diecastcollector.data.db.AppDatabase
import br.com.diecastcollector.data.db.TransactionRunner
import br.com.diecastcollector.data.db.entity.AppSettingEntity
import br.com.diecastcollector.data.db.entity.NegotiationReceiptEntity
import br.com.diecastcollector.data.db.entity.NegotiationReceiptRevisionEntity
import br.com.diecastcollector.data.storage.ReceiptFileStore
import br.com.diecastcollector.data.storage.ReceiptTempCleaner
import br.com.diecastcollector.domain.error.DomainError
import br.com.diecastcollector.domain.error.DomainResult
import br.com.diecastcollector.domain.model.NegotiationSnapshot
import br.com.diecastcollector.domain.model.NegotiationStatus
import br.com.diecastcollector.domain.model.NegotiationType
import br.com.diecastcollector.domain.model.Receipt
import br.com.diecastcollector.domain.model.ReceiptDocument
import br.com.diecastcollector.domain.model.ReceiptEmitRequest
import br.com.diecastcollector.domain.model.ReceiptEmitResult
import br.com.diecastcollector.domain.model.ReceiptFormat
import br.com.diecastcollector.domain.model.ReceiptIdentity
import br.com.diecastcollector.domain.model.ReceiptLogo
import br.com.diecastcollector.domain.model.ReceiptOptions
import br.com.diecastcollector.domain.model.ReceiptPreferences
import br.com.diecastcollector.domain.model.ReceiptPreview
import br.com.diecastcollector.domain.model.ReceiptRevision
import br.com.diecastcollector.domain.model.ReceiptSnapshotSource
import br.com.diecastcollector.domain.model.ReceiptSummary
import br.com.diecastcollector.domain.repository.ReceiptRepository
import br.com.diecastcollector.domain.usecase.ReceiptContentBuilder
import br.com.diecastcollector.domain.usecase.ReceiptRules
import java.time.Clock
import java.time.Instant
import java.util.Base64
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import org.json.JSONObject

/**
 * Repositório de comprovantes (SPEC 040).
 *
 * - `preparePreview` é somente leitura: não cria snapshot, comprovante nem revisão.
 * - `emit` valida elegibilidade/dados mínimos, monta o documento, renderiza em IO antes de
 *   persistir e grava em transação única snapshot legado (se houver) + comprovante +
 *   revisão + `current_revision`, com retry por `row_version` e `request_id` idempotente.
 * - Preferências ficam em `app_setting` chave `receipts.preferences`.
 * - Nenhuma escrita em negociação, acervo, fotos, ofertas, anúncios ou financeiro.
 */
@Singleton
public class ReceiptRepositoryImpl @Inject constructor(
    private val database: AppDatabase,
    private val transactionRunner: TransactionRunner,
    private val fileStore: ReceiptFileStore,
    private val tempCleaner: ReceiptTempCleaner,
    private val snapshotRecorder: NegotiationSnapshotRecorder,
    private val renderer: ReceiptPdfPngRenderer,
    private val clock: Clock,
) : ReceiptRepository {

    private val dao get() = database.receiptDao()

    override fun observeReceiptForExemplar(exemplarId: String): Flow<List<ReceiptSummary>> =
        dao.observeReceiptsForExemplar(exemplarId).map { rows ->
            rows.map { row ->
                ReceiptSummary(
                    negotiationId = row.negotiationId,
                    exemplarId = row.exemplarId,
                    displayCode = row.displayCode,
                    currentRevision = row.currentRevision,
                    snapshotSource = runCatching { ReceiptSnapshotSource.valueOf(row.snapshotSource) }
                        .getOrDefault(ReceiptSnapshotSource.NEGOTIATION_CLOSE),
                    updatedAt = Instant.ofEpochMilli(row.updatedAt),
                )
            }
        }

    override suspend fun getReceiptForNegotiation(negotiationId: String): Receipt? =
        dao.findReceiptForNegotiation(negotiationId)?.toDomain()

    override suspend fun getRevision(revisionId: String): ReceiptRevision? =
        dao.findRevisionById(revisionId)?.let { ReceiptMappers.revisionEntityToDomain(it) }

    override suspend fun getRevisions(receiptId: String): List<ReceiptRevision> =
        dao.findRevisions(receiptId).map { ReceiptMappers.revisionEntityToDomain(it) }

    override suspend fun preparePreview(
        negotiationId: String,
        options: ReceiptOptions,
        identity: ReceiptIdentity,
    ): DomainResult<ReceiptPreview> = withContext(Dispatchers.IO) {
        try {
            val negotiation = database.negotiationDao().findById(negotiationId)
                ?: return@withContext Result.failure(
                    DomainError.Blocked(br.com.diecastcollector.domain.model.ReceiptBlockReason.NotFound.message),
                )
            val type = runCatching { NegotiationType.valueOf(negotiation.type) }.getOrNull()
            val status = runCatching { NegotiationStatus.valueOf(negotiation.status) }.getOrNull()
            ReceiptRules.eligibility(true, type, status)?.let { reason ->
                return@withContext Result.failure(DomainError.Blocked(reason.message))
            }
            val normalized = ReceiptRules.normalizeIdentity(identity).getOrElse {
                return@withContext Result.failure(it)
            }
            val snapshot = loadSnapshot(negotiationId)
                ?: snapshotRecorder.buildTransientSnapshot(
                    negotiationId,
                    ReceiptSnapshotSource.LEGACY_AT_EMISSION,
                )
                ?: return@withContext Result.failure(
                    DomainError.Blocked(
                        br.com.diecastcollector.domain.model.ReceiptBlockReason.MissingData.message,
                    ),
                )
            ReceiptRules.minimumDataBlock(snapshot)?.let { reason ->
                return@withContext Result.failure(DomainError.Blocked(reason.message))
            }
            val receipt = dao.findReceiptForNegotiation(negotiationId)
            val displayCode = receipt?.displayCode ?: newDisplayCode()
            val revisionNumber = receipt?.currentRevision ?: 1
            val logoPath = receipt?.let { currentRevisionLogo(it.id) }
            val document = ReceiptContentBuilder.build(
                snapshot = snapshot,
                options = options,
                identity = normalized,
                displayCode = displayCode,
                revisionNumber = revisionNumber,
                logoPath = logoPath,
            )
            Result.success(
                ReceiptPreview(
                    document = document,
                    snapshotSource = snapshot.source,
                    displayCode = displayCode,
                    revisionNumber = revisionNumber,
                    hasReceipt = receipt != null,
                ),
            )
        } catch (error: Throwable) {
            Result.failure(mapError(error, "Não foi possível preparar o comprovante."))
        }
    }

    override suspend fun emit(request: ReceiptEmitRequest): DomainResult<ReceiptEmitResult> =
        withContext(Dispatchers.IO) {
            var promotedLogo: java.io.File? = null
            try {
                dao.findRevisionByRequestId(request.requestId)?.let { existing ->
                    val receipt = dao.findReceiptById(existing.receiptId)
                    if (receipt != null) {
                        return@withContext Result.success(
                            ReceiptEmitResult(
                                receipt = receipt.toDomain(),
                                revision = ReceiptMappers.revisionEntityToDomain(existing),
                            ),
                        )
                    }
                }
                val negotiation = database.negotiationDao().findById(request.negotiationId)
                    ?: return@withContext Result.failure(
                        DomainError.Blocked(
                            br.com.diecastcollector.domain.model.ReceiptBlockReason.NotFound.message,
                        ),
                    )
                val type = runCatching { NegotiationType.valueOf(negotiation.type) }.getOrNull()
                val status = runCatching { NegotiationStatus.valueOf(negotiation.status) }.getOrNull()
                ReceiptRules.eligibility(true, type, status)?.let { reason ->
                    return@withContext Result.failure(DomainError.Blocked(reason.message))
                }
                val normalized = ReceiptRules.normalizeIdentity(request.identity).getOrElse {
                    return@withContext Result.failure(it)
                }
                val options = ReceiptRules.validateOptions(request.options).getOrElse {
                    return@withContext Result.failure(it)
                }
                val snapshot = loadSnapshot(request.negotiationId)
                    ?: snapshotRecorder.buildTransientSnapshot(
                        request.negotiationId,
                        ReceiptSnapshotSource.LEGACY_AT_EMISSION,
                    )
                    ?: return@withContext Result.failure(
                        DomainError.Blocked(
                            br.com.diecastcollector.domain.model.ReceiptBlockReason.MissingData.message,
                        ),
                    )
                ReceiptRules.minimumDataBlock(snapshot)?.let { reason ->
                    return@withContext Result.failure(DomainError.Blocked(reason.message))
                }
                // Logotipo inválido nunca impede a emissão: é simplesmente omitido.
                val validLogo: ReceiptLogo? = request.logo?.takeIf {
                    ReceiptRules.validateLogo(it).isSuccess
                }

                var lastError: Throwable? = null
                for (attempt in 1..MAX_ATTEMPTS) {
                    val receiptBefore = dao.findReceiptForNegotiation(request.negotiationId)
                    val receiptId = receiptBefore?.id ?: UUID.randomUUID().toString()
                    val displayCode = receiptBefore?.displayCode
                        ?: ReceiptRules.displayCodeFor(receiptId)
                        ?: return@withContext Result.failure(
                            DomainError.Storage("Não foi possível gerar o código do comprovante."),
                        )
                    val revisionId = UUID.randomUUID().toString()
                    val nextRevision = (receiptBefore?.currentRevision ?: 0) + 1

                    var logoPath: String? = null
                    var logoSha: String? = null
                    if (validLogo != null) {
                        val stored = fileStore.storeLogo(revisionId, validLogo.bytes, validLogo.mimeType)
                        if (stored != null) {
                            logoPath = stored.relativePath
                            logoSha = stored.sha256
                            promotedLogo = fileStore.resolve(stored.relativePath)
                        }
                    }
                    val contentHash = ReceiptRules.contentHash(snapshot, options, normalized, logoSha)
                    val document = ReceiptContentBuilder.build(
                        snapshot = snapshot,
                        options = options,
                        identity = normalized,
                        displayCode = displayCode,
                        revisionNumber = nextRevision,
                        logoPath = logoPath,
                    )
                    // Renderiza antes de persistir: falha de geração não cria registro.
                    val rendered = when (request.format) {
                        ReceiptFormat.PDF, ReceiptFormat.PRINT -> renderer.renderPdf(document)
                        ReceiptFormat.PNG -> renderer.renderPng(document)
                    }
                    rendered.files.forEach { tempCleaner.cleanTemp(it) }

                    try {
                        val result = transactionRunner.inTransaction {
                            dao.findRevisionByRequestId(request.requestId)?.let { existing ->
                                val receipt = dao.findReceiptById(existing.receiptId)
                                if (receipt != null) {
                                    return@inTransaction ReceiptEmitResult(
                                        receipt = receipt.toDomain(),
                                        revision = ReceiptMappers.revisionEntityToDomain(existing),
                                    )
                                }
                            }
                            if (dao.findSnapshot(request.negotiationId) == null) {
                                snapshotRecorder.record(
                                    request.negotiationId,
                                    ReceiptSnapshotSource.LEGACY_AT_EMISSION,
                                )
                            }
                            val receiptNow = dao.findReceiptForNegotiation(request.negotiationId)
                            val now = Instant.now(clock).toEpochMilli()
                            val receiptEntity: NegotiationReceiptEntity
                            val revisionNumber: Int
                            if (receiptNow == null) {
                                if (receiptBefore != null) throw DomainError.StaleWrite
                                receiptEntity = NegotiationReceiptEntity(
                                    id = receiptId,
                                    negotiationId = request.negotiationId,
                                    displayCode = displayCode,
                                    createdAt = now,
                                    updatedAt = now,
                                    currentRevision = 1,
                                    rowVersion = 0L,
                                )
                                dao.insertReceipt(receiptEntity)
                                revisionNumber = 1
                            } else {
                                if (receiptBefore == null ||
                                    receiptNow.id != receiptBefore.id ||
                                    receiptNow.currentRevision != receiptBefore.currentRevision
                                ) {
                                    throw DomainError.StaleWrite
                                }
                                revisionNumber = receiptNow.currentRevision + 1
                                val rows = dao.advanceReceipt(
                                    id = receiptNow.id,
                                    currentRevision = revisionNumber,
                                    updatedAt = now,
                                    expectedVersion = receiptNow.rowVersion,
                                )
                                if (rows == 0) throw DomainError.StaleWrite
                                receiptEntity = receiptNow.copy(
                                    currentRevision = revisionNumber,
                                    updatedAt = now,
                                    rowVersion = receiptNow.rowVersion + 1,
                                )
                            }
                            val revisionEntity = NegotiationReceiptRevisionEntity(
                                id = revisionId,
                                requestId = request.requestId,
                                receiptId = receiptEntity.id,
                                revisionNumber = revisionNumber,
                                issuedAt = now,
                                format = request.format.name,
                                snapshotSource = snapshot.source.name,
                                includePhotos = options.includePhotos,
                                includeValues = options.includeValues,
                                includeParticipants = options.includeParticipants,
                                includeNotes = options.includeNotes,
                                includeManufacturerCode = options.includeManufacturerCode,
                                includeSeries = options.includeSeries,
                                includeScale = options.includeScale,
                                includeColor = options.includeColor,
                                includeVariant = options.includeVariant,
                                includeCondition = options.includeCondition,
                                includeAppBranding = options.includeAppBranding,
                                displayName = normalized.displayName,
                                collectionName = normalized.collectionName,
                                alias = normalized.alias,
                                logoSnapshotPath = logoPath,
                                logoSha256 = logoSha,
                                contentHash = contentHash,
                            )
                            dao.insertRevision(revisionEntity)
                            ReceiptEmitResult(
                                receipt = receiptEntity.toDomain(),
                                revision = ReceiptMappers.revisionEntityToDomain(revisionEntity),
                            )
                        }
                        // Logotipo promovido pertence à revisão persistida; não é temporário.
                        promotedLogo = null
                        return@withContext Result.success(result)
                    } catch (error: Throwable) {
                        tempCleaner.cleanTemp(promotedLogo)
                        promotedLogo = null
                        lastError = error
                        dao.findRevisionByRequestId(request.requestId)?.let { existing ->
                            val receipt = dao.findReceiptById(existing.receiptId)
                            if (receipt != null) {
                                return@withContext Result.success(
                                    ReceiptEmitResult(
                                        receipt = receipt.toDomain(),
                                        revision = ReceiptMappers.revisionEntityToDomain(existing),
                                    ),
                                )
                            }
                        }
                        val retryable = error is DomainError.StaleWrite ||
                            error.message?.contains("UNIQUE", ignoreCase = true) == true ||
                            error.message?.contains("constraint", ignoreCase = true) == true
                        if (!retryable || attempt >= MAX_ATTEMPTS) throw error
                    }
                }
                throw lastError ?: DomainError.Storage("Não foi possível emitir o comprovante.")
            } catch (error: Throwable) {
                tempCleaner.cleanTemp(promotedLogo)
                Result.failure(mapError(error, "Não foi possível emitir o comprovante."))
            }
        }

    override fun observePreferences(): Flow<ReceiptPreferences> =
        database.appSettingDao().observeValue(PREFERENCES_KEY).map { decodePreferences(it) }

    override suspend fun savePreferences(
        preferences: ReceiptPreferences,
    ): DomainResult<ReceiptPreferences> = withContext(Dispatchers.IO) {
        try {
            if (!ReceiptRules.isPreferenceFormat(preferences.preferredFormat)) {
                return@withContext Result.failure(
                    DomainError.Validation("O formato preferido só pode ser PDF ou PNG."),
                )
            }
            val identity = ReceiptRules.normalizeIdentity(preferences.identity).getOrElse {
                return@withContext Result.failure(it)
            }
            preferences.logo?.let { logo ->
                ReceiptRules.validateLogo(logo).getOrElse {
                    return@withContext Result.failure(it)
                }
            }
            val normalized = preferences.copy(identity = identity)
            database.appSettingDao().put(
                AppSettingEntity(key = PREFERENCES_KEY, value = encodePreferences(normalized)),
            )
            Result.success(normalized)
        } catch (error: Throwable) {
            Result.failure(mapError(error, "Não foi possível salvar as preferências de comprovante."))
        }
    }

    override suspend fun clearAllReceiptData(): DomainResult<Unit> = withContext(Dispatchers.IO) {
        try {
            transactionRunner.inTransaction {
                dao.deleteAllRevisions()
                dao.deleteAllReceipts()
                dao.deleteAllSnapshotItems()
                dao.deleteAllSnapshots()
                database.appSettingDao().remove(PREFERENCES_KEY)
            }
            fileStore.deleteAll()
            Result.success(Unit)
        } catch (error: Throwable) {
            Result.failure(mapError(error, "Não foi possível apagar os comprovantes."))
        }
    }

    // ---------------------------------------------------------------- helpers

    private suspend fun loadSnapshot(negotiationId: String): NegotiationSnapshot? {
        val entity = dao.findSnapshot(negotiationId) ?: return null
        val items = dao.findSnapshotItems(negotiationId)
        return ReceiptMappers.snapshotEntityToDomain(entity, items)
    }

    private suspend fun currentRevisionLogo(receiptId: String): String? {
        val receipt = dao.findReceiptById(receiptId) ?: return null
        return dao.findRevisions(receiptId)
            .firstOrNull { it.revisionNumber == receipt.currentRevision }
            ?.logoSnapshotPath
    }

    private fun newDisplayCode(): String {
        repeat(8) {
            val id = UUID.randomUUID().toString()
            ReceiptRules.displayCodeFor(id)?.let { return it }
        }
        return "CP-000000000000"
    }

    private fun NegotiationReceiptEntity.toDomain(): Receipt = Receipt(
        id = id,
        negotiationId = negotiationId,
        displayCode = displayCode,
        createdAt = Instant.ofEpochMilli(createdAt),
        updatedAt = Instant.ofEpochMilli(updatedAt),
        currentRevision = currentRevision,
        rowVersion = rowVersion,
    )

    private fun mapError(error: Throwable, fallback: String): Throwable = when (error) {
        is DomainError -> error
        else -> DomainError.Storage(error.message ?: fallback)
    }

    // ---------------------------------------------------------------- preferências JSON

    private fun encodePreferences(preferences: ReceiptPreferences): String = JSONObject().apply {
        put("version", 1)
        put("preferredFormat", preferences.preferredFormat.name)
        put("displayName", preferences.identity.displayName ?: JSONObject.NULL)
        put("collectionName", preferences.identity.collectionName ?: JSONObject.NULL)
        put("alias", preferences.identity.alias ?: JSONObject.NULL)
        preferences.logo?.let { logo ->
            put("logoBase64", Base64.getEncoder().encodeToString(logo.bytes))
            put("logoMime", logo.mimeType)
            put("logoWidth", logo.width)
            put("logoHeight", logo.height)
        }
        val options = preferences.options
        put("includePhotos", options.includePhotos)
        put("includeValues", options.includeValues)
        put("includeParticipants", options.includeParticipants)
        put("includeNotes", options.includeNotes)
        put("includeManufacturerCode", options.includeManufacturerCode)
        put("includeSeries", options.includeSeries)
        put("includeScale", options.includeScale)
        put("includeColor", options.includeColor)
        put("includeVariant", options.includeVariant)
        put("includeCondition", options.includeCondition)
        put("includeAppBranding", options.includeAppBranding)
    }.toString()

    private fun decodePreferences(raw: String?): ReceiptPreferences {
        if (raw.isNullOrBlank()) return ReceiptPreferences()
        return runCatching {
            val json = JSONObject(raw)
            val defaults = ReceiptOptions()
            val format = runCatching { ReceiptFormat.valueOf(json.optString("preferredFormat")) }
                .getOrNull()
                ?.takeIf { ReceiptRules.isPreferenceFormat(it) } ?: ReceiptFormat.PDF
            val logo = json.optString("logoBase64").takeIf { it.isNotBlank() }?.let { encoded ->
                val bytes = runCatching { Base64.getDecoder().decode(encoded) }.getOrNull()
                if (bytes == null) {
                    null
                } else {
                    ReceiptLogo(
                        bytes = bytes,
                        mimeType = json.optString("logoMime", "image/png"),
                        width = json.optInt("logoWidth", 0),
                        height = json.optInt("logoHeight", 0),
                    ).takeIf { ReceiptRules.validateLogo(it).isSuccess }
                }
            }
            ReceiptPreferences(
                preferredFormat = format,
                identity = ReceiptIdentity(
                    displayName = json.optStringOrNull("displayName"),
                    collectionName = json.optStringOrNull("collectionName"),
                    alias = json.optStringOrNull("alias"),
                ),
                options = ReceiptOptions(
                    includePhotos = json.optBoolean("includePhotos", defaults.includePhotos),
                    includeValues = json.optBoolean("includeValues", defaults.includeValues),
                    includeParticipants = json.optBoolean("includeParticipants", defaults.includeParticipants),
                    includeNotes = json.optBoolean("includeNotes", defaults.includeNotes),
                    includeManufacturerCode = json.optBoolean("includeManufacturerCode", defaults.includeManufacturerCode),
                    includeSeries = json.optBoolean("includeSeries", defaults.includeSeries),
                    includeScale = json.optBoolean("includeScale", defaults.includeScale),
                    includeColor = json.optBoolean("includeColor", defaults.includeColor),
                    includeVariant = json.optBoolean("includeVariant", defaults.includeVariant),
                    includeCondition = json.optBoolean("includeCondition", defaults.includeCondition),
                    includeAppBranding = json.optBoolean("includeAppBranding", defaults.includeAppBranding),
                ),
                logo = logo,
            )
        }.getOrDefault(ReceiptPreferences())
    }

    private fun JSONObject.optStringOrNull(key: String): String? {
        if (!has(key) || isNull(key)) return null
        return optString(key).takeIf { it.isNotBlank() }
    }

    public companion object {
        public const val PREFERENCES_KEY: String = "receipts.preferences"
        private const val MAX_ATTEMPTS: Int = 4
    }
}
