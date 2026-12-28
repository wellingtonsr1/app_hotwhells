package br.com.diecastcollector.data.repository

import android.content.Context
import br.com.diecastcollector.data.db.AppDatabase
import br.com.diecastcollector.data.db.TransactionRunner
import br.com.diecastcollector.data.db.dao.AdAvailableRow
import br.com.diecastcollector.data.db.entity.AdvertisementEntity
import br.com.diecastcollector.data.db.entity.AdvertisementItemEntity
import br.com.diecastcollector.data.db.entity.AdvertisementPaymentEntity
import br.com.diecastcollector.data.db.entity.AppSettingEntity
import br.com.diecastcollector.domain.error.DomainError
import br.com.diecastcollector.domain.error.DomainResult
import br.com.diecastcollector.domain.model.AdAvailableExemplar
import br.com.diecastcollector.domain.model.AdDraft
import br.com.diecastcollector.domain.model.AdPaymentCondition
import br.com.diecastcollector.domain.model.AdPaymentMethod
import br.com.diecastcollector.domain.model.AdPhotoRef
import br.com.diecastcollector.domain.model.AdPickupPhrase
import br.com.diecastcollector.domain.model.AdPreferences
import br.com.diecastcollector.domain.model.AdPriceMode
import br.com.diecastcollector.domain.model.AdsFormat
import br.com.diecastcollector.domain.model.AdsTemplate
import br.com.diecastcollector.domain.model.Advertisement
import br.com.diecastcollector.domain.model.AdvertisementContent
import br.com.diecastcollector.domain.model.AdvertisementItem
import br.com.diecastcollector.domain.model.AdvertisementKind
import br.com.diecastcollector.domain.model.AdvertisementStatus
import br.com.diecastcollector.domain.model.ExemplarStatus
import br.com.diecastcollector.domain.model.MoneyCents
import br.com.diecastcollector.domain.repository.AdvertisementRepository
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
            database.advertisementDao().updateStatus(
                id = id,
                status = status.name,
                now = now,
                expected = expectedRowVersion,
            )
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
        template = template.name,
        format = format.name,
        promoText = promoText,
        priceMode = priceMode.name,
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
        if (methods.isEmpty()) throw DomainError.Validation("Anúncio sem forma de pagamento.")
        return Advertisement(
            id = id,
            kind = AdvertisementKind.valueOf(kind),
            status = runCatching { AdvertisementStatus.valueOf(status) }
                .getOrDefault(AdvertisementStatus.AVAILABLE),
            template = AdsTemplate.valueOf(template),
            format = runCatching { AdsFormat.valueOf(format) }.getOrDefault(AdsFormat.VERTICAL),
            promoText = promoText,
            priceMode = AdPriceMode.valueOf(priceMode),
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
