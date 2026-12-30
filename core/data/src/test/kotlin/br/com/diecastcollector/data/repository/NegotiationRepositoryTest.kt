package br.com.diecastcollector.data.repository

import androidx.room.Room
import androidx.test.platform.app.InstrumentationRegistry
import br.com.diecastcollector.data.db.AppDatabase
import br.com.diecastcollector.data.db.AuditLogWriter
import br.com.diecastcollector.data.db.TransactionRunner
import br.com.diecastcollector.data.db.entity.CarModelEntity
import br.com.diecastcollector.data.db.entity.ExemplarEntity
import br.com.diecastcollector.data.db.entity.ManufacturerEntity
import br.com.diecastcollector.data.db.entity.VariantEntity
import br.com.diecastcollector.domain.model.Condition
import br.com.diecastcollector.domain.model.DuplicateAvailability
import br.com.diecastcollector.domain.model.ExemplarStatus
import br.com.diecastcollector.domain.model.IsoDate
import br.com.diecastcollector.domain.model.MoneyCents
import br.com.diecastcollector.domain.model.NegotiationStatus
import br.com.diecastcollector.domain.model.NegotiationType
import br.com.diecastcollector.domain.repository.NewNegotiation
import com.google.common.truth.Truth.assertThat
import java.time.Clock
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * T081 — uma negociação ativa por exemplar (FR-068), conclusão (FR-070–FR-071) e
 * cancelamento (FR-072), com histórico preservado (FR-073).
 *
 * A unicidade é transacional: o schema não tem o índice parcial único de
 * `OPEN`/`RESERVED`, então o teste é a garantia de que o repositório a cumpre.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
public class NegotiationRepositoryTest {

    private lateinit var database: AppDatabase
    private lateinit var repository: NegotiationRepositoryImpl
    private lateinit var duplicates: DuplicateRepositoryImpl

    private val clock: Clock = Clock.fixed(
        Instant.parse("2026-05-01T12:00:00Z"),
        ZoneOffset.UTC,
    )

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
        duplicates = DuplicateRepositoryImpl(
            database = database,
            transactionRunner = transactionRunner,
            clock = clock,
        )
    }

    @After
    public fun tearDown() {
        database.close()
    }

    @Test
    public fun `segunda negociacao ativa e recusada sem tocar no exemplar`(): Unit = runBlocking {
        seed()

        repository.open(NewNegotiation("e1", NegotiationType.SALE)).getOrThrow()
        val second = repository.open(NewNegotiation("e1", NegotiationType.TRADE))

        assertThat(second.isFailure).isTrue()
        assertThat(second.exceptionOrNull()?.message).contains("negociação ativa")
        assertThat(repository.observeByExemplar("e1").first()).hasSize(1)
        assertThat(statusOf("e1")).isEqualTo(ExemplarStatus.OWNED)
    }

    @Test
    public fun `cancelar libera o exemplar para nova negociacao e mantem o evento`(): Unit =
        runBlocking {
            seed()
            val first = repository.open(
                NewNegotiation("e1", NegotiationType.SALE, counterparty = "Ana"),
            ).getOrThrow()

            repository.cancel(first.id).getOrThrow()

            val cancelled = repository.observeByExemplar("e1").first().single()
            assertThat(cancelled.status).isEqualTo(NegotiationStatus.CANCELLED)
            assertThat(cancelled.closedAt).isNotNull()
            assertThat(statusOf("e1")).isEqualTo(ExemplarStatus.OWNED)
            assertThat(repository.observeEventsForExemplar("e1").first().map { it.description })
                .contains("Negociação cancelada")

            val reopened = repository.open(NewNegotiation("e1", NegotiationType.SALE))
            assertThat(reopened.isSuccess).isTrue()
            assertThat(repository.observeByExemplar("e1").first()).hasSize(2)
        }

    @Test
    public fun `venda concluida grava valor data e evento e marca o exemplar`(): Unit =
        runBlocking {
            seed()
            val negotiation = repository.open(
                NewNegotiation(
                    "e1",
                    NegotiationType.SALE,
                    counterparty = "Ana",
                    channel = "Feira",
                ),
            ).getOrThrow()

            repository.closeSale(
                negotiationId = negotiation.id,
                amount = MoneyCents(4_500),
                date = IsoDate.parseIsoOrNull("2026-05-02"),
            ).getOrThrow()

            val closed = repository.observeByExemplar("e1").first().single()
            val expectedMillis = IsoDate.parseIsoOrNull("2026-05-02")!!.value
                .atStartOfDay(ZoneId.systemDefault())
                .toInstant()
                .toEpochMilli()
            assertThat(closed.status).isEqualTo(NegotiationStatus.CLOSED)
            assertThat(closed.closedAt?.toEpochMilli()).isEqualTo(expectedMillis)
            assertThat(closed.amount).isEqualTo(MoneyCents(4_500))
            assertThat(closed.counterparty).isEqualTo("Ana")
            assertThat(statusOf("e1")).isEqualTo(ExemplarStatus.SOLD)

            val events = repository.observeEventsForExemplar("e1").first()
            assertThat(events.map { it.description }).contains("Venda concluída")
            assertThat(events.mapNotNull { it.amount }).contains(MoneyCents(4_500))
        }

    @Test
    public fun `troca concluida registra a saida e o exemplar recebido`(): Unit = runBlocking {
        seed()
        val negotiation = repository.open(
            NewNegotiation("e1", NegotiationType.TRADE, counterparty = "Bruno"),
        ).getOrThrow()

        repository.closeTrade(
            negotiationId = negotiation.id,
            receivedExemplarId = "e2",
            note = "Camaro azul",
        ).getOrThrow()

        val closed = repository.observeByExemplar("e1").first().single()
        assertThat(closed.status).isEqualTo(NegotiationStatus.CLOSED)
        assertThat(closed.receivedExemplarId).isEqualTo("e2")
        assertThat(statusOf("e1")).isEqualTo(ExemplarStatus.TRADED)
        assertThat(statusOf("e2")).isEqualTo(ExemplarStatus.OWNED)
        assertThat(repository.observeEventsForExemplar("e1").first().map { it.description })
            .contains("Troca concluída · recebido HW-0002 · Camaro azul")
    }

    @Test
    public fun `conclusao recusa estado ja fechado e tipo trocado`(): Unit = runBlocking {
        seed()
        val sale = repository.open(NewNegotiation("e1", NegotiationType.SALE)).getOrThrow()

        val wrongType = repository.closeTrade(sale.id, null, null)
        assertThat(wrongType.isFailure).isTrue()
        assertThat(wrongType.exceptionOrNull()?.message).contains("não uma troca")

        repository.closeSale(sale.id, MoneyCents(1_000), null).getOrThrow()
        val twice = repository.closeSale(sale.id, MoneyCents(2_000), null)
        assertThat(twice.isFailure).isTrue()
        assertThat(twice.exceptionOrNull()?.message).contains("já foi concluída")
    }

    @Test
    public fun `troca recusa receber o proprio exemplar negociado`(): Unit = runBlocking {
        seed()
        val negotiation = repository.open(
            NewNegotiation("e1", NegotiationType.TRADE),
        ).getOrThrow()

        val result = repository.closeTrade(negotiation.id, "e1", null)

        assertThat(result.isFailure).isTrue()
        assertThat(result.exceptionOrNull()?.message).contains("diferente do negociado")
        assertThat(statusOf("e1")).isEqualTo(ExemplarStatus.OWNED)
    }

    @Test
    public fun `indisponivel durante negociacao ativa preserva oferta e negociacao`(): Unit =
        runBlocking {
            seed()
            duplicates.setOffer(
                exemplarId = "e1",
                availability = DuplicateAvailability.SALE,
                condition = Condition.LOOSE,
                askingPrice = MoneyCents(4_500),
                notes = "Com caixa",
            ).getOrThrow()
            val negotiation = repository.open(
                NewNegotiation("e1", NegotiationType.SALE, counterparty = "Ana"),
            ).getOrThrow()

            // FR-510: mudar a disponibilidade não mexe na negociação em andamento.
            duplicates.setOffer(
                exemplarId = "e1",
                availability = DuplicateAvailability.UNAVAILABLE,
                condition = null,
                askingPrice = null,
                notes = null,
            ).getOrThrow()

            val offer = duplicates.observeOffer("e1").first()!!
            assertThat(offer.availability).isEqualTo(DuplicateAvailability.UNAVAILABLE)
            assertThat(offer.askingPrice).isNull()
            val active = repository.observeByExemplar("e1").first().single()
            assertThat(active.id).isEqualTo(negotiation.id)
            assertThat(active.status).isEqualTo(NegotiationStatus.RESERVED)
            assertThat(statusOf("e1")).isEqualTo(ExemplarStatus.OWNED)
        }

    @Test
    public fun `cancelar preserva a oferta registrada no exemplar`(): Unit = runBlocking {
        seed()
        duplicates.setOffer(
            exemplarId = "e1",
            availability = DuplicateAvailability.TRADE,
            condition = Condition.SEALED,
            askingPrice = MoneyCents(8_000),
            notes = "Troca por Camaro",
        ).getOrThrow()
        val negotiation = repository.open(
            NewNegotiation("e1", NegotiationType.TRADE),
        ).getOrThrow()

        repository.cancel(negotiation.id).getOrThrow()

        val offer = duplicates.observeOffer("e1").first()!!
        assertThat(offer.availability).isEqualTo(DuplicateAvailability.TRADE)
        assertThat(offer.condition).isEqualTo(Condition.SEALED)
        assertThat(offer.askingPrice).isEqualTo(MoneyCents(8_000))
        assertThat(offer.notes).isEqualTo("Troca por Camaro")
        assertThat(statusOf("e1")).isEqualTo(ExemplarStatus.OWNED)
        assertThat(repository.observeEventsForExemplar("e1").first().map { it.description })
            .contains("Negociação cancelada")
    }

    @Test
    public fun `conclusao mantem negociacao e evento no historico`(): Unit = runBlocking {
        seed()
        val negotiation = repository.open(
            NewNegotiation("e1", NegotiationType.SALE),
        ).getOrThrow()

        repository.closeSale(negotiation.id, MoneyCents(4_500), null).getOrThrow()

        val history = repository.observeByExemplar("e1").first()
        assertThat(history).hasSize(1)
        assertThat(history.single().id).isEqualTo(negotiation.id)
        assertThat(history.single().status).isEqualTo(NegotiationStatus.CLOSED)
        assertThat(repository.observeEventsForExemplar("e1").first())
            .isNotEmpty()
    }

    @Test
    public fun `venda concluida encerra todos os anuncios ativos do exemplar`(): Unit = runBlocking {
        seed()
        insertAd("ad-ind", "AVAILABLE", "e1")
        insertAd("ad-lote", "RESERVED", "e1", "e2")
        insertAd("ad-outro", "AVAILABLE", "e2")
        val negotiation = repository.open(NewNegotiation("e1", NegotiationType.SALE)).getOrThrow()

        repository.closeSale(negotiation.id, MoneyCents(4_500), null).getOrThrow()

        val ad1 = database.advertisementDao().findById("ad-ind")!!
        val ad2 = database.advertisementDao().findById("ad-lote")!!
        val outro = database.advertisementDao().findById("ad-outro")!!
        assertThat(ad1.status).isEqualTo("CLOSED")
        assertThat(ad1.closureReason).isEqualTo("SOLD")
        assertThat(ad1.closedAt).isNotNull()
        assertThat(ad1.closedNegotiationId).isEqualTo(negotiation.id)
        assertThat(ad2.status).isEqualTo("CLOSED")
        assertThat(ad2.closureReason).isEqualTo("SOLD")
        assertThat(ad2.closedNegotiationId).isEqualTo(negotiation.id)
        assertThat(outro.status).isEqualTo("AVAILABLE")
        assertThat(database.advertisementDao().closuresFor("ad-ind")).hasSize(1)
        assertThat(database.advertisementDao().closuresFor("ad-ind").single().negotiationId)
            .isEqualTo(negotiation.id)
        assertThat(database.advertisementDao().closuresFor("ad-lote")).hasSize(1)
        // Disponibilidade dos exemplares não é alterada pelo encerramento automático.
        assertThat(statusOf("e1")).isEqualTo(ExemplarStatus.SOLD)
    }

    @Test
    public fun `troca concluida encerra anuncios ativos com motivo trocado`(): Unit = runBlocking {
        seed()
        insertAd("ad-1", "AVAILABLE", "e1")
        val negotiation = repository.open(NewNegotiation("e1", NegotiationType.TRADE)).getOrThrow()

        repository.closeTrade(negotiation.id, null, null).getOrThrow()

        val ad = database.advertisementDao().findById("ad-1")!!
        assertThat(ad.status).isEqualTo("CLOSED")
        assertThat(ad.closureReason).isEqualTo("TRADED")
        assertThat(ad.closedAt).isNotNull()
        assertThat(ad.closedNegotiationId).isEqualTo(negotiation.id)
        assertThat(database.advertisementDao().closuresFor("ad-1")).hasSize(1)
        assertThat(statusOf("e2")).isEqualTo(ExemplarStatus.OWNED)
    }

    @Test
    public fun `cancelamento nao altera anuncios ativos`(): Unit = runBlocking {
        seed()
        insertAd("ad-1", "AVAILABLE", "e1")
        val negotiation = repository.open(NewNegotiation("e1", NegotiationType.SALE)).getOrThrow()

        repository.cancel(negotiation.id).getOrThrow()

        val ad = database.advertisementDao().findById("ad-1")!!
        assertThat(ad.status).isEqualTo("AVAILABLE")
        assertThat(ad.closureReason).isNull()
        assertThat(database.advertisementDao().closuresFor("ad-1")).isEmpty()
    }

    @Test
    public fun `conclusao preserva anuncio ja encerrado com motivo anterior`(): Unit = runBlocking {
        seed()
        insertAd("ad-old", "CLOSED", "e1")
        database.advertisementDao().updateAdvertisement(
            database.advertisementDao().findById("ad-old")!!.copy(
                closureReason = "GAVE_UP",
                closedAt = 10L,
            ),
        )
        insertAd("ad-new", "AVAILABLE", "e1")
        val negotiation = repository.open(NewNegotiation("e1", NegotiationType.SALE)).getOrThrow()

        repository.closeSale(negotiation.id, MoneyCents(1_000), null).getOrThrow()

        val old = database.advertisementDao().findById("ad-old")!!
        assertThat(old.status).isEqualTo("CLOSED")
        assertThat(old.closureReason).isEqualTo("GAVE_UP")
        assertThat(old.closedAt).isEqualTo(10L)
        assertThat(old.closedNegotiationId).isNull()
        assertThat(database.advertisementDao().findById("ad-new")!!.closureReason).isEqualTo("SOLD")
    }

    @Test
    public fun `falha no encerramento automatico desfaz a conclusao inteira`(): Unit = runBlocking {
        seed()
        insertAd("ad-1", "AVAILABLE", "e1")
        database.openHelper.writableDatabase.execSQL(
            "CREATE TRIGGER abort_closure BEFORE INSERT ON advertisement_closure " +
                "BEGIN SELECT RAISE(ABORT, 'falha injetada'); END",
        )
        val negotiation = repository.open(NewNegotiation("e1", NegotiationType.SALE)).getOrThrow()

        val result = repository.closeSale(negotiation.id, MoneyCents(4_500), null)

        assertThat(result.isFailure).isTrue()
        assertThat(statusOf("e1")).isEqualTo(ExemplarStatus.OWNED)
        val current = repository.observeByExemplar("e1").first().single()
        assertThat(current.status).isEqualTo(NegotiationStatus.RESERVED)
        assertThat(database.advertisementDao().findById("ad-1")!!.status).isEqualTo("AVAILABLE")
        assertThat(database.advertisementDao().closuresFor("ad-1")).isEmpty()
    }

    @Test
    public fun `venda de item de lote encerra o anuncio inteiro e preserva os demais`(): Unit = runBlocking {
        seed()
        listOf("e3", "e4").forEach { id ->
            database.exemplarDao().insert(
                ExemplarEntity(
                    id = id,
                    variantId = "variant1",
                    internalCode = "HW-$id",
                    condition = Condition.LOOSE.name,
                    packagingCondition = null,
                    locationId = null,
                    status = "OWNED",
                    notes = null,
                    rowVersion = 0L,
                    createdAt = 0L,
                    updatedAt = 0L,
                ),
            )
        }
        insertAd("ad-lote", "AVAILABLE", "e1", "e3", "e4")
        insertAd("ad-ind", "AVAILABLE", "e1")
        val negotiation = repository.open(NewNegotiation("e1", NegotiationType.SALE)).getOrThrow()

        repository.closeSale(negotiation.id, MoneyCents(4_500), null).getOrThrow()

        val lote = database.advertisementDao().findById("ad-lote")!!
        assertThat(lote.status).isEqualTo("CLOSED")
        assertThat(lote.closureReason).isEqualTo("SOLD")
        assertThat(database.advertisementDao().itemsFor("ad-lote")).hasSize(3)
        assertThat(database.advertisementDao().findById("ad-ind")!!.status).isEqualTo("CLOSED")
        assertThat(statusOf("e3")).isEqualTo(ExemplarStatus.OWNED)
        assertThat(statusOf("e4")).isEqualTo(ExemplarStatus.OWNED)
        assertThat(repository.observeByExemplar("e3").first()).isEmpty()
    }

    @Test
    public fun `recusa de segunda negociacao diz como resolver`(): Unit = runBlocking {
        seed()
        repository.open(NewNegotiation("e1", NegotiationType.SALE)).getOrThrow()

        val second = repository.open(NewNegotiation("e1", NegotiationType.TRADE))

        assertThat(second.isFailure).isTrue()
        assertThat(second.exceptionOrNull()?.message)
            .contains("Conclua ou cancele a negociação atual")
    }

    private fun adEntity(
        id: String,
        status: String,
        vararg exemplarIds: String,
    ): br.com.diecastcollector.data.db.entity.AdvertisementEntity =
        br.com.diecastcollector.data.db.entity.AdvertisementEntity(
            id = id,
            kind = if (exemplarIds.size > 1) "BATCH" else "INDIVIDUAL",
            status = status,
            template = if (exemplarIds.size > 1) "BATCH" else "SPORT",
            format = "VERTICAL",
            priceMode = "FIXED",
            createdAt = 0L,
            updatedAt = 0L,
        )

    private suspend fun insertAd(
        id: String,
        status: String,
        vararg exemplarIds: String,
    ) {
        database.advertisementDao().insertAdvertisement(adEntity(id, status, *exemplarIds))
        database.advertisementDao().insertItems(
            exemplarIds.mapIndexed { index, exemplarId ->
                br.com.diecastcollector.data.db.entity.AdvertisementItemEntity(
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
            listOf(
                br.com.diecastcollector.data.db.entity.AdvertisementPaymentEntity(
                    adId = id,
                    method = "PIX",
                ),
            ),
        )
    }

    private suspend fun statusOf(exemplarId: String): ExemplarStatus =
        ExemplarStatus.valueOf(database.exemplarDao().findById(exemplarId)!!.status)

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
        listOf("e1", "e2").forEachIndexed { index, id ->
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
        }
    }
}
