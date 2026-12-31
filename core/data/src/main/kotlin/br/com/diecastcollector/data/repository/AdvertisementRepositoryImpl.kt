package br.com.diecastcollector.data.repository

import android.content.Context
import br.com.diecastcollector.data.db.AppDatabase
import br.com.diecastcollector.data.db.TransactionRunner
import br.com.diecastcollector.data.db.dao.AdAvailableRow
import br.com.diecastcollector.data.db.entity.AdvertisementClosureEntity
import br.com.diecastcollector.data.db.entity.AdvertisementEntity
import br.com.diecastcollector.data.db.entity.AdvertisementItemEntity
import br.com.diecastcollector.data.db.entity.AdvertisementPaymentEntity
import br.com.diecastcollector.data.db.entity.AppSettingEntity
import br.com.diecastcollector.data.db.entity.HistoryEntryEntity
import br.com.diecastcollector.domain.error.DomainError
import br.com.diecastcollector.domain.error.DomainResult
import br.com.diecastcollector.domain.error.ValidationTag
import br.com.diecastcollector.domain.model.AdAvailableExemplar
import br.com.diecastcollector.domain.model.AdClosureReason
import br.com.diecastcollector.domain.model.AdClosureTarget
import br.com.diecastcollector.domain.model.AdDraft
import br.com.diecastcollector.domain.model.AdPaymentCondition
import br.com.diecastcollector.domain.model.AdPaymentMethod
import br.com.diecastcollector.domain.model.AdPhotoRef
import br.com.diecastcollector.domain.model.AdPickupPhrase
import br.com.diecastcollector.domain.model.AdPreferences
import br.com.diecastcollector.domain.model.AdPriceMode
import br.com.diecastcollector.domain.model.AdsFormat
import br.com.diecastcollector.domain.model.AdsTemplate
import br.com.diecastcollector.domain.model.AdExemplarBlock
import br.com.diecastcollector.domain.model.AdShareBlock
import br.com.diecastcollector.domain.model.Advertisement
import br.com.diecastcollector.domain.model.AdvertisementClosure
import br.com.diecastcollector.domain.model.AdvertisementContent
import br.com.diecastcollector.domain.model.AdvertisementItem
import br.com.diecastcollector.domain.model.AdvertisementKind
import br.com.diecastcollector.domain.model.AdvertisementStatus
import br.com.diecastcollector.domain.model.ExemplarStatus
import br.com.diecastcollector.domain.model.MoneyCents
import br.com.diecastcollector.domain.model.NegotiationStatus
import br.com.diecastcollector.domain.model.NegotiationType
import br.com.diecastcollector.domain.repository.AdvertisementRepository
import br.com.diecastcollector.domain.usecase.ReceiptRules
import br.com.diecastcollector.domain.usecase.AdvertisementRules
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.time.Clock
import java.time.Instant
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

/**
 * Anúncios em armazenamento local (spec 038).
 *
 * Grava apenas `advertisement`, `advertisement_item` e `advertisement_payment`; preferências
 * em `app_setting` chave `ads.preferences`. Nunca escreve em exemplar, oferta, negociação ou
 * foto. Leitura de exemplares disponíveis vem de `duplicate_offer` (fonte única).
 */
@Singleton
public class AdvertisementRepositoryImpl @Inject constructor(
    private val database: AppDatabase,
    private val transactionRunner: TransactionRunner,
    private val clock: Clock,
    @ApplicationContext private val context: Context,
) : AdvertisementRepository {

    override fun observeAll(): Flow<List<Advertisement>> = combine(
        database.advertisementDao().observeAll(),
        database.advertisementDao().observeAllItems(),
        database.advertisementDao().observeAllPayments(),
    ) { ads, items, payments ->
        val itemsByAd = items.groupBy { it.adId }
        val paymentsByAd = payments.groupBy { it.adId }
        ads.mapNotNull { entity ->
            runCatching {
                entity.toDomain(
                    items = itemsByAd[entity.id].orEmpty(),
                    payments = paymentsByAd[entity.id].orEmpty(),
                )
            }.getOrNull()
        }
    }

    override fun observeById(id: String): Flow<Advertisement?> =
        database.advertisementDao().observeById(id).map { entity ->
            entity?.let { loadDomain(it) }
        }

    override suspend fun getById(id: String): Advertisement? =
        database.advertisementDao().findById(id)?.let { loadDomain(it) }

    override fun observeAvailableExemplars(): Flow<List<AdAvailableExemplar>> =
        database.advertisementDao().observeAvailableExemplars().map { rows ->
            rows.toExemplars()
        }

    override suspend fun getAvailableExemplars(ids: List<String>): List<AdAvailableExemplar> {
        if (ids.isEmpty()) return emptyList()
        val rows = database.advertisementDao().availableExemplarsByIds(ids)
        val available = rows.toExemplars()
        // Só exemplares ainda disponíveis hoje (oferta atual SALE/TRADE/BOTH e OWNED).
        val stillAvailable = ids.mapNotNull { id ->
            if (database.advertisementDao().findAvailableExemplarId(id) != null) id else null
        }.toSet()
        return available.filter { it.exemplarId in stillAvailable }
    }

    override suspend fun getExemplar(exemplarId: String): AdAvailableExemplar? =
        database.advertisementDao().exemplarRow(exemplarId).toExemplars().firstOrNull()

    override suspend fun save(draft: AdDraft, existing: Advertisement?): DomainResult<Advertisement> =
        try {
            val errors = AdvertisementRules.validate(draft)
            if (errors.isNotEmpty()) {
                throw DomainError.Validation("Anúncio inválido: ${errors.joinToString()}")
            }
            val now = Instant.ofEpochMilli(clock.millis())
            val id = existing?.id ?: UUID.randomUUID().toString()
            val domain = AdvertisementRules.buildAdvertisement(
                draft = draft,
                id = id,
                createdAt = existing?.createdAt ?: now,
                updatedAt = now,
                status = existing?.status ?: AdvertisementStatus.AVAILABLE,
                rowVersion = existing?.rowVersion ?: 0L,
            ).copy(
                closureReason = existing?.closureReason,
                closureDescription = existing?.closureDescription,
                closedAt = existing?.closedAt,
                closedNegotiationId = existing?.closedNegotiationId,
            )
            val saved = transactionRunner.inTransaction {
                val dao = database.advertisementDao()
                val entity = domain.toEntity()
                if (existing == null) {
                    dao.insertAdvertisement(entity)
                } else {
                    dao.deleteItems(id)
                    dao.deletePayments(id)
                    dao.updateAdvertisement(entity.copy(rowVersion = existing.rowVersion + 1))
                }
                dao.insertItems(
                    domain.items.map { item ->
                        AdvertisementItemEntity(
                            id = UUID.randomUUID().toString(),
                            adId = id,
                            exemplarId = item.exemplarId,
                            photoId = item.photoId,
                            unitPriceCents = item.unitPrice?.cents,
                            quantity = item.quantity,
                            sortOrder = item.sortOrder,
                        )
                    },
                )
                dao.insertPayments(
                    domain.paymentMethods.map { method ->
                        AdvertisementPaymentEntity(adId = id, method = method.name)
                    },
                )
                entity.copy(rowVersion = existing?.rowVersion?.plus(1) ?: 0L)
            }
            Result.success(loadDomain(saved) ?: domain)
        } catch (error: DomainError) {
            Result.failure(error)
        } catch (error: Exception) {
            Result.failure(DomainError.Storage(error.message ?: "Falha ao salvar anúncio."))
        }

    override suspend fun updateStatus(
        id: String,
        status: AdvertisementStatus,
        expectedRowVersion: Long,
    ): DomainResult<Advertisement> = try {
        val now = clock.millis()
        val rows = transactionRunner.inTransaction {
            val dao = database.advertisementDao()
            val current = dao.findById(id) ?: throw DomainError.NotFound
            val reactivating = status == AdvertisementStatus.AVAILABLE &&
                current.status in setOf(
                    AdvertisementStatus.CLOSED.name,
                    AdvertisementStatus.WITHDRAWN.name,
                )
            if (reactivating) {
                val targets = dao.itemsWithExemplar(id).map { it.toClosureTarget() }
                val block = AdvertisementRules.canReactivate(targets)
                if (block != null) {
                    val offending = targets.firstOrNull { it.status != ExemplarStatus.OWNED }
                        ?.internalCode?.takeIf { it.isNotBlank() }
                    val tag = when (block) {
                        AdExemplarBlock.MISSING -> ValidationTag.AD_REACTIVATE_BLOCKED_MISSING
                        AdExemplarBlock.NOT_OWNED -> ValidationTag.AD_REACTIVATE_BLOCKED_NOT_OWNED
                    }
                    throw DomainError.Validation(
                        reactivationMessage(block, targets),
                        tag = tag,
                        detail = offending,
                    )
                }
                dao.reactivate(id = id, now = now, expected = expectedRowVersion)
            } else {
                dao.updateStatus(
                    id = id,
                    status = status.name,
                    now = now,
                    expected = expectedRowVersion,
                )
            }
        }
        if (rows == 0) {
            Result.failure(DomainError.StaleWrite)
        } else {
            val updated = getById(id) ?: throw DomainError.NotFound
            Result.success(updated)
        }
    } catch (error: DomainError) {
        Result.failure(error)
    } catch (error: Exception) {
        Result.failure(DomainError.Storage(error.message ?: "Falha ao mudar o estado."))
    }

    override suspend fun closeAd(
        adId: String,
        reason: AdClosureReason,
        description: String?,
        expectedRowVersion: Long,
    ): DomainResult<Advertisement> = try {
        val errors = AdvertisementRules.validateClosure(reason, description)
        if (errors.isNotEmpty()) {
            throw DomainError.Validation(
                closureValidationMessage(reason, description),
                tag = closureValidationTag(reason, description),
            )
        }
        val now = clock.millis()
        val cleanDescription = description?.trim()?.takeIf { it.isNotEmpty() }
        transactionRunner.inTransaction {
            val dao = database.advertisementDao()
            val current = dao.findById(adId) ?: throw DomainError.NotFound
            if (current.status != AdvertisementStatus.AVAILABLE.name &&
                current.status != AdvertisementStatus.RESERVED.name
            ) {
                throw DomainError.Validation(
                    "Este anúncio já está encerrado.",
                    tag = ValidationTag.AD_CLOSE_ALREADY_CLOSED,
                )
            }
            val rows = dao.updateClosure(
                id = adId,
                status = AdvertisementStatus.WITHDRAWN.name,
                reason = reason.name,
                description = if (reason == AdClosureReason.OTHER) cleanDescription else null,
                closedAt = now,
                negotiationId = null,
                now = now,
                expected = expectedRowVersion,
            )
            if (rows == 0) throw DomainError.StaleWrite
            dao.insertClosure(
                AdvertisementClosureEntity(
                    id = UUID.randomUUID().toString(),
                    adId = adId,
                    reason = reason.name,
                    description = if (reason == AdClosureReason.OTHER) cleanDescription else null,
                    closedAt = now,
                    negotiationId = null,
                ),
            )
            audit(adId, "status", current.status, AdvertisementStatus.WITHDRAWN.name, now)
            audit(adId, "closure_reason", null, reason.name, now)
        }
        val updated = getById(adId) ?: throw DomainError.NotFound
        Result.success(updated)
    } catch (error: DomainError) {
        Result.failure(error)
    } catch (error: Exception) {
        Result.failure(DomainError.Storage(error.message ?: "Falha ao encerrar o anúncio."))
    }

    override suspend fun closuresFor(adId: String): List<AdvertisementClosure> =
        database.advertisementDao().closuresFor(adId).map { entity ->
            val negotiation = entity.negotiationId?.let {
                runCatching { database.negotiationDao().findById(it) }.getOrNull()
            }
            val negotiationType = negotiation?.type?.let { value ->
                runCatching { NegotiationType.valueOf(value) }.getOrNull()
            }
            val negotiationStatus = negotiation?.status?.let { value ->
                runCatching { NegotiationStatus.valueOf(value) }.getOrNull()
            }
            val eligible = entity.negotiationId != null &&
                ReceiptRules.eligibility(
                    negotiationExists = negotiation != null,
                    type = negotiationType,
                    status = negotiationStatus,
                ) == null
            val hasReceipt = entity.negotiationId != null && runCatching {
                database.receiptDao().findReceiptForNegotiation(entity.negotiationId) != null
            }.getOrDefault(false)
            AdvertisementClosure(
                id = entity.id,
                adId = entity.adId,
                reason = entity.reason?.let { value ->
                    runCatching { AdClosureReason.valueOf(value) }.getOrNull()
                },
                description = entity.description,
                closedAt = entity.closedAt?.let { Instant.ofEpochMilli(it) },
                negotiationId = entity.negotiationId,
                linkedAmountCents = negotiation?.amountCents,
                receiptEligible = eligible,
                hasReceipt = hasReceipt,
            )
        }

    override suspend fun validateShare(adId: String): DomainResult<Unit> = try {
        val dao = database.advertisementDao()
        val entity = dao.findById(adId) ?: throw DomainError.NotFound
        val status = runCatching { AdvertisementStatus.valueOf(entity.status) }
            .getOrDefault(AdvertisementStatus.AVAILABLE)
        val targets = dao.itemsWithExemplar(adId).map { it.toClosureTarget() }
        val block = AdvertisementRules.canShare(status, targets)
        if (block != null) {
            val offending = targets.firstOrNull { it.status != ExemplarStatus.OWNED }
                ?.internalCode?.takeIf { it.isNotBlank() }
            val tag = when (block) {
                AdShareBlock.NOT_ACTIVE -> if (status == AdvertisementStatus.WITHDRAWN) {
                    ValidationTag.AD_SHARE_BLOCKED_WITHDRAWN
                } else {
                    ValidationTag.AD_SHARE_BLOCKED_CLOSED
                }
                AdShareBlock.MISSING -> ValidationTag.AD_SHARE_BLOCKED_MISSING
                AdShareBlock.NOT_OWNED -> ValidationTag.AD_SHARE_BLOCKED_NOT_OWNED
            }
            throw DomainError.Validation(
                shareMessage(block, status, targets),
                tag = tag,
                detail = offending,
            )
        }
        Result.success(Unit)
    } catch (error: DomainError) {
        Result.failure(error)
    } catch (error: Exception) {
        Result.failure(DomainError.Storage(error.message ?: "Falha ao validar o compartilhamento."))
    }

    override suspend fun closureTargets(adId: String): DomainResult<List<AdClosureTarget>> = try {
        val dao = database.advertisementDao()
        dao.findById(adId) ?: throw DomainError.NotFound
        val targets = dao.itemsWithExemplar(adId).map { it.toClosureTarget() }
        if (AdvertisementRules.closureTargets(targets).isEmpty()) {
            Result.failure(
                DomainError.Validation(
                    "Nenhum exemplar do lote está disponível no acervo.",
                    tag = ValidationTag.AD_CLOSE_BATCH_EMPTY,
                ),
            )
        } else {
            Result.success(targets)
        }
    } catch (error: DomainError) {
        Result.failure(error)
    } catch (error: Exception) {
        Result.failure(DomainError.Storage(error.message ?: "Falha ao carregar os itens do anúncio."))
    }

    override suspend fun loadPreferences(): AdPreferences {
        val raw = database.appSettingDao().findValue(PREFERENCES_KEY) ?: return AdPreferences()
        return decodePreferences(raw)
    }

    override suspend fun savePreferences(preferences: AdPreferences) {
        val trimmed = preferences.copy(
            paymentOtherText = preferences.paymentOtherText?.trim()?.takeIf { it.isNotEmpty() },
            paymentConditionText = preferences.paymentConditionText?.trim()?.takeIf { it.isNotEmpty() },
            pickupCity = preferences.pickupCity?.trim()?.takeIf { it.isNotEmpty() },
            pickupState = preferences.pickupState?.trim()?.uppercase()?.takeIf { it.isNotEmpty() },
            pickupNeighborhood = preferences.pickupNeighborhood?.trim()?.takeIf { it.isNotEmpty() },
            promoText = preferences.promoText?.trim()?.takeIf { it.isNotEmpty() },
            contact = preferences.contact?.trim()?.takeIf { it.isNotEmpty() },
        )
        database.appSettingDao().put(
            AppSettingEntity(key = PREFERENCES_KEY, value = encodePreferences(trimmed)),
        )
    }

    override suspend fun clearPreferences() {
        database.appSettingDao().remove(PREFERENCES_KEY)
    }

    override suspend fun hasAdForExemplar(exemplarId: String): Boolean =
        database.advertisementDao().hasAdForExemplar(exemplarId)

    override suspend fun buildContent(ad: Advertisement): AdvertisementContent {
        val exemplars = ad.items.mapNotNull { item ->
            getExemplar(item.exemplarId)?.let { item.exemplarId to it }
        }.toMap()
        val photoLoader: (String) -> ByteArray? = { path ->
            runCatching {
                File(context.filesDir, path).takeIf { it.isFile }?.readBytes()
            }.getOrNull()
        }
        return AdvertisementRules.buildContent(
            ad = ad,
            exemplars = exemplars,
            photoLoader = photoLoader,
            generatedAt = Instant.ofEpochMilli(clock.millis()),
        )
    }

    private suspend fun loadDomain(entity: AdvertisementEntity): Advertisement? = runCatching {
        val dao = database.advertisementDao()
        entity.toDomain(
            items = dao.itemsFor(entity.id),
            payments = dao.paymentsFor(entity.id),
        )
    }.getOrNull()

    private fun List<AdAvailableRow>.toExemplars(): List<AdAvailableExemplar> {
        val grouped = LinkedHashMap<String, MutableList<AdAvailableRow>>()
        forEach { row -> grouped.getOrPut(row.exemplarId) { mutableListOf() }.add(row) }
        return grouped.values.map { rows ->
            val first = rows.first()
            AdAvailableExemplar(
                exemplarId = first.exemplarId,
                internalCode = first.internalCode,
                status = runCatching { ExemplarStatus.valueOf(first.status) }
                    .getOrDefault(ExemplarStatus.OWNED),
                modelName = first.modelName,
                manufacturerName = first.manufacturerName,
                scale = first.scale,
                availability = first.availability?.let {
                    runCatching { br.com.diecastcollector.domain.model.DuplicateAvailability.valueOf(it) }.getOrNull()
                },
                photos = rows.mapNotNull { row ->
                    val photoId = row.photoId ?: return@mapNotNull null
                    val path = row.photoPath ?: return@mapNotNull null
                    if (path.isBlank()) return@mapNotNull null
                    AdPhotoRef(
                        photoId = photoId,
                        path = path,
                        isPrimary = row.photoPrimary ?: false,
                        sortOrder = row.photoSort ?: 0,
                    )
                },
            )
        }
    }

    private fun Advertisement.toEntity(): AdvertisementEntity = AdvertisementEntity(
        id = id,
        kind = kind.name,
        status = status.name,
        closureReason = closureReason?.name,
        closureDescription = closureDescription,
        closedAt = closedAt?.toEpochMilli(),
        closedNegotiationId = closedNegotiationId,
        template = template.name,
        format = format.name,
        promoText = promoText,
        priceMode = priceMode?.name,
        batchPriceCents = batchPrice?.cents,
        paymentCondition = paymentCondition?.name,
        paymentConditionText = paymentConditionText,
        paymentOtherText = paymentOtherText,
        pickupPhrase = pickupPhrase?.name,
        pickupCity = pickupCity,
        pickupState = pickupState,
        pickupNeighborhood = pickupNeighborhood,
        pickupReference = pickupReference,
        contactEnabled = contactEnabled,
        contactText = contactText,
        createdAt = createdAt.toEpochMilli(),
        updatedAt = updatedAt.toEpochMilli(),
        rowVersion = rowVersion,
    )

    private fun AdvertisementEntity.toDomain(
        items: List<AdvertisementItemEntity>,
        payments: List<AdvertisementPaymentEntity>,
    ): Advertisement {
        val methods = payments.mapNotNull { entry ->
            runCatching { AdPaymentMethod.valueOf(entry.method) }.getOrNull()
        }.toSet()
        // Anúncio exclusivamente de troca é salvo sem forma de pagamento.
        return Advertisement(
            id = id,
            kind = AdvertisementKind.valueOf(kind),
            status = runCatching { AdvertisementStatus.valueOf(status) }
                .getOrDefault(AdvertisementStatus.AVAILABLE),
            template = AdsTemplate.valueOf(template),
            format = runCatching { AdsFormat.valueOf(format) }.getOrDefault(AdsFormat.VERTICAL),
            promoText = promoText,
            priceMode = priceMode?.let { runCatching { AdPriceMode.valueOf(it) }.getOrNull() },
            batchPrice = batchPriceCents?.let { money(it) },
            paymentMethods = methods,
            paymentOtherText = paymentOtherText,
            paymentCondition = paymentCondition?.let {
                runCatching { AdPaymentCondition.valueOf(it) }.getOrNull()
            },
            paymentConditionText = paymentConditionText,
            pickupPhrase = pickupPhrase?.let {
                runCatching { AdPickupPhrase.valueOf(it) }.getOrNull()
            },
            pickupCity = pickupCity,
            pickupState = pickupState,
            pickupNeighborhood = pickupNeighborhood,
            pickupReference = pickupReference,
            contactEnabled = contactEnabled,
            contactText = contactText,
            items = items
                .sortedWith(compareBy({ it.sortOrder }, { it.id }))
                .map { item ->
                    AdvertisementItem(
                        exemplarId = item.exemplarId,
                        photoId = item.photoId,
                        unitPrice = item.unitPriceCents?.let { money(it) },
                        quantity = item.quantity.coerceIn(1, 99),
                        sortOrder = item.sortOrder,
                    )
                },
            createdAt = Instant.ofEpochMilli(createdAt),
            updatedAt = Instant.ofEpochMilli(updatedAt),
            rowVersion = rowVersion,
            closureReason = closureReason?.let { value ->
                runCatching { AdClosureReason.valueOf(value) }.getOrNull()
            },
            closureDescription = closureDescription,
            closedAt = closedAt?.let { Instant.ofEpochMilli(it) },
            closedNegotiationId = closedNegotiationId,
        )
    }

    private fun br.com.diecastcollector.data.db.dao.AdItemExemplarRow.toClosureTarget() =
        AdClosureTarget(
            exemplarId = exemplarId,
            internalCode = internalCode.orEmpty(),
            modelName = modelName.orEmpty(),
            status = exemplarStatus?.let { value ->
                runCatching { ExemplarStatus.valueOf(value) }.getOrNull()
            },
        )

    private fun reactivationMessage(block: AdExemplarBlock, targets: List<AdClosureTarget>): String =
        when (block) {
            AdExemplarBlock.MISSING -> "Não é possível reativar: um exemplar do anúncio não existe mais."
            AdExemplarBlock.NOT_OWNED -> {
                val first = targets.firstOrNull { it.status != ExemplarStatus.OWNED }
                "Não é possível reativar: o exemplar ${first?.internalCode.orEmpty()} está fora do acervo."
            }
        }

    private fun shareMessage(
        block: AdShareBlock,
        status: AdvertisementStatus,
        targets: List<AdClosureTarget>,
    ): String =
        when (block) {
            AdShareBlock.NOT_ACTIVE -> if (status == AdvertisementStatus.WITHDRAWN) {
                "Este anúncio está retirado de circulação. Reative antes de compartilhar."
            } else {
                "Este anúncio está encerrado. Reative antes de compartilhar."
            }
            AdShareBlock.MISSING -> "Não é possível compartilhar: um exemplar do anúncio não existe mais."
            AdShareBlock.NOT_OWNED -> {
                val first = targets.firstOrNull { it.status != ExemplarStatus.OWNED }
                "Não é possível compartilhar: o exemplar ${first?.internalCode.orEmpty()} está fora do acervo."
            }
        }

    private fun closureValidationTag(
        reason: AdClosureReason,
        description: String?,
    ): ValidationTag? = when {
        reason == AdClosureReason.OTHER && description.isNullOrBlank() ->
            ValidationTag.AD_CLOSE_DESCRIPTION_REQUIRED
        (description?.trim()?.length ?: 0) > AdvertisementRules.MAX_CLOSURE_DESCRIPTION ->
            ValidationTag.AD_CLOSE_DESCRIPTION_TOO_LONG
        else -> null
    }

    private fun closureValidationMessage(reason: AdClosureReason, description: String?): String =
        when {
            reason == AdClosureReason.OTHER && description.isNullOrBlank() ->
                "Informe a descrição do motivo."
            (description?.trim()?.length ?: 0) > AdvertisementRules.MAX_CLOSURE_DESCRIPTION ->
                "A descrição deve ter até ${AdvertisementRules.MAX_CLOSURE_DESCRIPTION} caracteres."
            else -> "Motivo de encerramento inválido."
        }

    private suspend fun audit(
        adId: String,
        field: String,
        oldValue: String?,
        newValue: String?,
        atMillis: Long,
    ) {
        database.historyDao().insert(
            HistoryEntryEntity(
                id = UUID.randomUUID().toString(),
                entityType = "advertisement",
                entityId = adId,
                field = field,
                oldValue = oldValue,
                newValue = newValue,
                at = atMillis,
                source = "app",
            ),
        )
    }

    private fun money(cents: Long): MoneyCents =
        MoneyCents(cents.coerceIn(0L, MoneyCents.MAX_CENTS))

    private fun encodePreferences(preferences: AdPreferences): String = JSONObject().apply {
        put("version", 1)
        put(
            "paymentMethods",
            JSONArray().apply { preferences.paymentMethods.sortedBy { it.ordinal }.forEach { put(it.name) } },
        )
        put("paymentOtherText", preferences.paymentOtherText ?: JSONObject.NULL)
        put("paymentCondition", preferences.paymentCondition?.name ?: JSONObject.NULL)
        put("paymentConditionText", preferences.paymentConditionText ?: JSONObject.NULL)
        put("pickupPhrase", preferences.pickupPhrase?.name ?: JSONObject.NULL)
        put("pickupCity", preferences.pickupCity ?: JSONObject.NULL)
        put("pickupState", preferences.pickupState ?: JSONObject.NULL)
        put("pickupNeighborhood", preferences.pickupNeighborhood ?: JSONObject.NULL)
        put("promoText", preferences.promoText ?: JSONObject.NULL)
        put("contact", preferences.contact ?: JSONObject.NULL)
    }.toString()

    private fun decodePreferences(raw: String): AdPreferences = runCatching {
        val json = JSONObject(raw)
        val methods = mutableSetOf<AdPaymentMethod>()
        json.optJSONArray("paymentMethods")?.let { array ->
            for (index in 0 until array.length()) {
                runCatching { AdPaymentMethod.valueOf(array.getString(index)) }
                    .getOrNull()?.let { methods += it }
            }
        }
        fun nullable(key: String): String? =
            if (json.isNull(key)) null else json.optString(key).takeIf { it.isNotBlank() }
        AdPreferences(
            paymentMethods = methods,
            paymentOtherText = nullable("paymentOtherText"),
            paymentCondition = nullable("paymentCondition")?.let {
                runCatching { AdPaymentCondition.valueOf(it) }.getOrNull()
            },
            paymentConditionText = nullable("paymentConditionText"),
            pickupPhrase = nullable("pickupPhrase")?.let {
                runCatching { AdPickupPhrase.valueOf(it) }.getOrNull()
            },
            pickupCity = nullable("pickupCity"),
            pickupState = nullable("pickupState"),
            pickupNeighborhood = nullable("pickupNeighborhood"),
            promoText = nullable("promoText"),
            contact = nullable("contact"),
        )
    }.getOrDefault(AdPreferences())

    public companion object {
        public const val PREFERENCES_KEY: String = "ads.preferences"
    }
}
