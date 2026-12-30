package br.com.diecastcollector.data.repository

import androidx.room.Room
import androidx.test.platform.app.InstrumentationRegistry
import br.com.diecastcollector.data.db.AppDatabase
import br.com.diecastcollector.data.db.AuditLogWriter
import br.com.diecastcollector.data.db.TransactionRunner
import br.com.diecastcollector.data.db.entity.AdvertisementEntity
import br.com.diecastcollector.data.db.entity.AdvertisementItemEntity
import br.com.diecastcollector.data.db.entity.AdvertisementPaymentEntity
import br.com.diecastcollector.data.db.entity.CarModelEntity
import br.com.diecastcollector.data.db.entity.DuplicateOfferEntity
import br.com.diecastcollector.data.db.entity.ExemplarEntity
import br.com.diecastcollector.data.db.entity.ManufacturerEntity
import br.com.diecastcollector.data.db.entity.VariantEntity
import br.com.diecastcollector.domain.model.Condition
import br.com.diecastcollector.domain.model.ExemplarStatus
import br.com.diecastcollector.domain.model.IsoDate
import br.com.diecastcollector.domain.model.MoneyCents
import br.com.diecastcollector.domain.model.NegotiationType
import br.com.diecastcollector.domain.repository.NewNegotiation
import com.google.common.truth.Truth.assertThat
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * US3 (SPEC 039): conclusão de venda/troca iniciada sem `adId` (ficha, Duplicados ou outra
 * tela) encerra automaticamente todos os anúncios ativos do exemplar negociado, na mesma
 * transação, sem tocar nos anúncios de outros exemplares nem nos já encerrados.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
public class ExemplarAdAutoCloseTest {

    private lateinit var database: AppDatabase
    private lateinit var repository: NegotiationRepositoryImpl

    private val clock: Clock = Clock.fixed(Instant.parse("2026-05-01T12:00:00Z"), ZoneOffset.UTC)

    @Before
    public fun setUp() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        database = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .addCallback(AppDatabase.CALLBACK)
            .allowMainThreadQueries()
            .build()
        val transactionRunner = TransactionRunner(database)
        repository = NegotiationRepositoryImpl(
            database = database,
            transactionRunner = transactionRunner,
            auditLogWriter = AuditLogWriter(database.historyDao()),
            clock = clock,
        )
    }

    @After
    public fun tearDown() {
        database.close()
    }

    @Test
    public fun `venda pela ficha fecha individual e lote e deixa anuncio alheio intacto`(): Unit =
        runBlocking {
            seed()
            insertAd("ad-ind", "AVAILABLE", "e1")
            insertAd("ad-lote", "AVAILABLE", "e1", "e3")
            insertAd("ad-alheio", "AVAILABLE", "e2")
            val negotiation = repository.open(NewNegotiation("e1", NegotiationType.SALE)).getOrThrow()

            repository.closeSale(negotiation.id, MoneyCents(5_000), IsoDate.parseIsoOrNull("2026-05-02"))
                .getOrThrow()

            listOf("ad-ind", "ad-lote").forEach { id ->
                val ad = database.advertisementDao().findById(id)!!
                assertThat(ad.status).isEqualTo("CLOSED")
                assertThat(ad.closureReason).isEqualTo("SOLD")
                assertThat(ad.closedAt).isNotNull()
                assertThat(ad.closedNegotiationId).isEqualTo(negotiation.id)
                assertThat(database.advertisementDao().closuresFor(id)).hasSize(1)
            }
            assertThat(database.advertisementDao().findById("ad-alheio")!!.status).isEqualTo("AVAILABLE")
            assertThat(database.advertisementDao().findActiveAdsForExemplar("e1")).isEmpty()
            assertThat(statusOf("e3")).isEqualTo(ExemplarStatus.OWNED)
        }

    @Test
    public fun `troca pela ficha fecha anuncios ativos com motivo trocado sem financeiro`(): Unit =
        runBlocking {
            seed()
            insertAd("ad-ind", "RESERVED", "e1")
            insertAd("ad-lote", "AVAILABLE", "e1", "e3")
            val negotiation = repository.open(NewNegotiation("e1", NegotiationType.TRADE)).getOrThrow()

            repository.closeTrade(negotiation.id, null, null).getOrThrow()

            listOf("ad-ind", "ad-lote").forEach { id ->
                val ad = database.advertisementDao().findById(id)!!
                assertThat(ad.status).isEqualTo("CLOSED")
                assertThat(ad.closureReason).isEqualTo("TRADED")
                assertThat(ad.closedNegotiationId).isEqualTo(negotiation.id)
            }
            assertThat(database.advertisementDao().findActiveAdsForExemplar("e1")).isEmpty()
            assertThat(statusOf("e1")).isEqualTo(ExemplarStatus.TRADED)
            assertThat(statusOf("e3")).isEqualTo(ExemplarStatus.OWNED)
        }

    @Test
    public fun `anuncios ja encerrados preservam motivo anterior e historico`(): Unit =
        runBlocking {
            seed()
            insertAd("ad-w", "WITHDRAWN", "e1")
            database.advertisementDao().updateAdvertisement(
                database.advertisementDao().findById("ad-w")!!.copy(
                    closureReason = "GAVE_UP",
                    closedAt = 42L,
                ),
            )
            insertAd("ad-c", "CLOSED", "e1")
            insertAd("ad-a", "AVAILABLE", "e1")
            val negotiation = repository.open(NewNegotiation("e1", NegotiationType.SALE)).getOrThrow()

            repository.closeSale(negotiation.id, MoneyCents(1_000), null).getOrThrow()

            val withdrawn = database.advertisementDao().findById("ad-w")!!
            assertThat(withdrawn.status).isEqualTo("WITHDRAWN")
            assertThat(withdrawn.closureReason).isEqualTo("GAVE_UP")
            assertThat(withdrawn.closedAt).isEqualTo(42L)
            val closed = database.advertisementDao().findById("ad-c")!!
            assertThat(closed.status).isEqualTo("CLOSED")
            assertThat(closed.closureReason).isNull()
            assertThat(closed.closedAt).isNull()
            assertThat(database.advertisementDao().findById("ad-a")!!.closureReason).isEqualTo("SOLD")
        }

    @Test
    public fun `cancelamento nao fecha anuncios e disponibilidade fica inalterada`(): Unit =
        runBlocking {
            seed()
            insertAd("ad-ind", "AVAILABLE", "e1")
            val offerBefore = offerOf("e1")
            val negotiation = repository.open(NewNegotiation("e1", NegotiationType.SALE)).getOrThrow()

            repository.cancel(negotiation.id).getOrThrow()

            assertThat(database.advertisementDao().findById("ad-ind")!!.status).isEqualTo("AVAILABLE")
            assertThat(database.advertisementDao().closuresFor("ad-ind")).isEmpty()
            assertThat(offerOf("e1")).isEqualTo(offerBefore)
        }

    @Test
    public fun `conclusao preserva disponibilidade dos exemplares envolvidos`(): Unit =
        runBlocking {
            seed()
            insertAd("ad-lote", "AVAILABLE", "e1", "e3")
            val offersBefore = mapOf("e1" to offerOf("e1"), "e3" to offerOf("e3"))
            val negotiation = repository.open(NewNegotiation("e1", NegotiationType.SALE)).getOrThrow()

            repository.closeSale(negotiation.id, MoneyCents(1_000), null).getOrThrow()

            assertThat(offerOf("e1")).isEqualTo(offersBefore["e1"])
            assertThat(offerOf("e3")).isEqualTo(offersBefore["e3"])
        }

    private suspend fun statusOf(exemplarId: String): ExemplarStatus =
        ExemplarStatus.valueOf(database.exemplarDao().findById(exemplarId)!!.status)

    private suspend fun offerOf(exemplarId: String): DuplicateOfferEntity? =
        database.duplicateDao().findOffer(exemplarId)

    private suspend fun insertAd(id: String, status: String, vararg exemplarIds: String) {
        database.advertisementDao().insertAdvertisement(
            AdvertisementEntity(
                id = id,
                kind = if (exemplarIds.size > 1) "BATCH" else "INDIVIDUAL",
                status = status,
                template = if (exemplarIds.size > 1) "BATCH" else "SPORT",
                format = "VERTICAL",
                priceMode = "FIXED",
                createdAt = 0L,
                updatedAt = 0L,
            ),
        )
        database.advertisementDao().insertItems(
            exemplarIds.mapIndexed { index, exemplarId ->
                AdvertisementItemEntity(
                    id = "$id-item-$index",
                    adId = id,
                    exemplarId = exemplarId,
                    unitPriceCents = 1_000L,
                    quantity = 1,
                    sortOrder = index,
                )
            },
        )
        database.advertisementDao().insertPayments(
            listOf(AdvertisementPaymentEntity(adId = id, method = "PIX")),
        )
    }

    private suspend fun seed() {
        val t = 0L
        database.manufacturerDao().insert(ManufacturerEntity("m1", "Mattel", null, null, t, t))
        database.carModelDao().insert(
            CarModelEntity(
                id = "model1",
                manufacturerId = "m1",
                name = "Twin Mill",
                scale = "1:64",
                brandId = null,
                realVehicleId = null,
                bodyType = null,
                material = null,
                countryOfManufacture = null,
                notes = null,
                archivedAt = null,
                createdAt = t,
                updatedAt = t,
            ),
        )
        database.variantDao().insert(
            VariantEntity(
                id = "variant1",
                modelId = "model1",
                fingerprint = "fp-variant1",
                seriesId = null,
                primaryColorId = null,
                wheelsType = null,
                baseType = null,
                decoration = null,
                releaseYear = 2024,
                collectionNumber = null,
                seriesNumber = null,
                edition = null,
                manufacturerCode = null,
                packagingType = null,
                archivedAt = null,
                createdAt = t,
                updatedAt = t,
            ),
        )
        listOf("e1", "e2", "e3").forEachIndexed { index, id ->
            database.exemplarDao().insert(
                ExemplarEntity(
                    id = id,
                    variantId = "variant1",
                    internalCode = "HW-%04d".format(index + 1),
                    condition = Condition.LOOSE.name,
                    packagingCondition = null,
                    locationId = null,
                    status = "OWNED",
                    notes = null,
                    rowVersion = 0L,
                    createdAt = index.toLong(),
                    updatedAt = index.toLong(),
                ),
            )
            database.duplicateDao().insertOffer(
                DuplicateOfferEntity(
                    id = "offer-$id",
                    exemplarId = id,
                    availability = "BOTH",
                    condition = null,
                    askingPriceCents = 9_000L,
                    notes = null,
                    createdAt = t,
                    updatedAt = t,
                ),
            )
        }
    }
}
