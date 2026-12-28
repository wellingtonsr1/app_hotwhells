package br.com.diecastcollector.data.repository

import androidx.room.Room
import androidx.test.platform.app.InstrumentationRegistry
import br.com.diecastcollector.data.db.AppDatabase
import br.com.diecastcollector.data.db.TransactionRunner
import br.com.diecastcollector.data.db.entity.CarModelEntity
import br.com.diecastcollector.data.db.entity.ColorEntity
import br.com.diecastcollector.data.db.entity.DuplicateOfferEntity
import br.com.diecastcollector.data.db.entity.ExemplarEntity
import br.com.diecastcollector.data.db.entity.ManufacturerEntity
import br.com.diecastcollector.data.db.entity.PhotoEntity
import br.com.diecastcollector.data.db.entity.VariantEntity
import br.com.diecastcollector.domain.model.AdDraft
import br.com.diecastcollector.domain.model.AdDraftItem
import br.com.diecastcollector.domain.model.AdPaymentCondition
import br.com.diecastcollector.domain.model.AdPaymentMethod
import br.com.diecastcollector.domain.model.AdPhotoRef
import br.com.diecastcollector.domain.model.AdPriceMode
import br.com.diecastcollector.domain.model.AdValidationError
import br.com.diecastcollector.domain.model.AdsFormat
import br.com.diecastcollector.domain.model.AdsTemplate
import br.com.diecastcollector.domain.model.AdvertisementKind
import br.com.diecastcollector.domain.model.AdvertisementStatus
import br.com.diecastcollector.domain.model.DuplicateAvailability
import br.com.diecastcollector.domain.model.ExemplarStatus
import br.com.diecastcollector.domain.model.MoneyCents
import com.google.common.truth.Truth.assertThat
import java.io.File
import java.time.Clock
import java.time.Instant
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
 * Anúncios no banco real em memória (spec 038, R-003/R-004).
 *
 * Prova persistência, disponibilidade vinda de `duplicate_offer`, estado independente do
 * acervo, preferências em `app_setting`, bloqueio de exclusão de exemplar e conteúdo sem
 * campos proibidos.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
public class AdvertisementRepositoryImplTest {

    private lateinit var database: AppDatabase
    private lateinit var repository: AdvertisementRepositoryImpl
    private lateinit var context: android.content.Context
    private val clock: Clock = Clock.fixed(Instant.parse("2026-12-26T12:00:00Z"), ZoneOffset.UTC)

    @Before
    public fun setUp() {
        context = InstrumentationRegistry.getInstrumentation().targetContext
        database = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .addCallback(AppDatabase.CALLBACK)
            .allowMainThreadQueries()
            .build()
        repository = AdvertisementRepositoryImpl(
            database = database,
            transactionRunner = TransactionRunner(database),
            clock = clock,
            context = context,
        )
    }

    @After
    public fun tearDown() {
        database.close()
    }

    @Test
    public fun `salvar individual persiste itens, pagamentos e estado disponivel`(): Unit = runBlocking {
        seedCatalog()
        val result = repository.save(individualDraft("e1", "120,00"))
        val ad = result.getOrThrow()

        assertThat(ad.status).isEqualTo(AdvertisementStatus.AVAILABLE)
        assertThat(ad.items.single().unitPrice).isEqualTo(MoneyCents(12_000))
        assertThat(ad.paymentMethods).containsExactly(AdPaymentMethod.PIX)
        assertThat(ad.priceMode).isEqualTo(AdPriceMode.FIXED)
        assertThat(ad.contactText).isEqualTo("Falar com João")

        val loaded = repository.getById(ad.id)
        assertThat(loaded).isEqualTo(ad)
        assertThat(repository.observeAll().first()).containsExactly(ad)
        assertThat(repository.hasAdForExemplar("e1")).isTrue()
        assertThat(repository.hasAdForExemplar("e2")).isFalse()
    }

    @Test
    public fun `rascunho invalido nao e salvo`(): Unit = runBlocking {
        val result = repository.save(individualDraft("e1", "", payment = false))
        assertThat(result.isFailure).isTrue()
        assertThat(repository.observeAll().first()).isEmpty()
    }

    @Test
    public fun `mudar estado nao altera exemplar nem oferta`(): Unit = runBlocking {
        seedCatalog()
        val ad = repository.save(individualDraft("e1", "120,00")).getOrThrow()
        val exemplarBefore = database.exemplarDao().findById("e1")
        val offerBefore = database.duplicateDao().findOffer("e1")

        val closed = repository.updateStatus(
            id = ad.id,
            status = AdvertisementStatus.CLOSED,
            expectedRowVersion = ad.rowVersion,
        ).getOrThrow()

        assertThat(closed.status).isEqualTo(AdvertisementStatus.CLOSED)
        assertThat(closed.rowVersion).isEqualTo(ad.rowVersion + 1)
        assertThat(database.exemplarDao().findById("e1")).isEqualTo(exemplarBefore)
        assertThat(database.duplicateDao().findOffer("e1")).isEqualTo(offerBefore)

        val stale = repository.updateStatus(
            id = ad.id,
            status = AdvertisementStatus.AVAILABLE,
            expectedRowVersion = ad.rowVersion,
        )
        assertThat(stale.isFailure).isTrue()
        assertThat(repository.getById(ad.id)?.status).isEqualTo(AdvertisementStatus.CLOSED)
    }

    @Test
    public fun `retirado continua salvo e pode ser reativado`(): Unit = runBlocking {
        seedCatalog()
        val ad = repository.save(individualDraft("e1", "120,00")).getOrThrow()
        val withdrawn = repository.updateStatus(
            ad.id,
            AdvertisementStatus.WITHDRAWN,
            ad.rowVersion,
        ).getOrThrow()
        assertThat(withdrawn.status).isEqualTo(AdvertisementStatus.WITHDRAWN)
        assertThat(repository.observeAll().first()).hasSize(1)
        val reactivated = repository.updateStatus(
            ad.id,
            AdvertisementStatus.AVAILABLE,
            withdrawn.rowVersion,
        ).getOrThrow()
        assertThat(reactivated.status).isEqualTo(AdvertisementStatus.AVAILABLE)
    }

    @Test
    public fun `editar mantem identificador, estado, criacao e incrementa versao`(): Unit = runBlocking {
        seedCatalog()
        val ad = repository.save(individualDraft("e1", "120,00")).getOrThrow()
        val reserved = repository.updateStatus(
            ad.id,
            AdvertisementStatus.RESERVED,
            ad.rowVersion,
        ).getOrThrow()

        val edited = repository.save(
            draft = individualDraft("e1", "150,00").copy(
                format = AdsFormat.SQUARE,
                promoText = "Novo texto",
            ),
            existing = reserved,
        ).getOrThrow()

        assertThat(edited.id).isEqualTo(ad.id)
        assertThat(edited.status).isEqualTo(AdvertisementStatus.RESERVED)
        assertThat(edited.createdAt).isEqualTo(ad.createdAt)
        assertThat(edited.rowVersion).isEqualTo(reserved.rowVersion + 1)
        assertThat(edited.items.single().unitPrice).isEqualTo(MoneyCents(15_000))
        assertThat(repository.observeAll().first()).hasSize(1)
    }

    @Test
    public fun `disponiveis sao somente exemplares proprios com oferta de venda ou troca`(): Unit = runBlocking {
        seedCatalog()
        val available = repository.observeAvailableExemplars().first()

        assertThat(available.map { it.exemplarId }).containsExactly("e1", "e3")
        assertThat(available.first { it.exemplarId == "e1" }.availability)
            .isEqualTo(DuplicateAvailability.BOTH)
        assertThat(available.first { it.exemplarId == "e1" }.photos.map { it.photoId })
            .containsExactly("p1").inOrder()
        assertThat(repository.getExemplar("nao-existe")).isNull()
        assertThat(repository.getAvailableExemplars(listOf("e1", "e2")).map { it.exemplarId })
            .containsExactly("e1")
    }

    @Test
    public fun `preferencias sao salvas, lidas e limpas sem tocar anuncios`(): Unit = runBlocking {
        seedCatalog()
        repository.save(individualDraft("e1", "120,00")).getOrThrow()
        val preferences = br.com.diecastcollector.domain.model.AdPreferences(
            paymentMethods = setOf(AdPaymentMethod.PIX, AdPaymentMethod.CASH),
            paymentCondition = AdPaymentCondition.ON_PICKUP,
            pickupPhrase = br.com.diecastcollector.domain.model.AdPickupPhrase.AGREED_LOCATION,
            pickupCity = "Curitiba",
            pickupState = "pr",
            contact = "Falar com João",
        )
        repository.savePreferences(preferences)

        val loaded = repository.loadPreferences()
        assertThat(loaded.paymentMethods).containsExactly(
            AdPaymentMethod.PIX,
            AdPaymentMethod.CASH,
        )
        assertThat(loaded.paymentCondition).isEqualTo(AdPaymentCondition.ON_PICKUP)
        assertThat(loaded.pickupCity).isEqualTo("Curitiba")
        assertThat(loaded.pickupState).isEqualTo("PR")
        assertThat(loaded.contact).isEqualTo("Falar com João")
        // P-14: pickupPhrase persistido e recuperado do mesmo JSON.
        assertThat(loaded.pickupPhrase)
            .isEqualTo(br.com.diecastcollector.domain.model.AdPickupPhrase.AGREED_LOCATION)

        repository.clearPreferences()
        assertThat(repository.loadPreferences().isEmpty).isTrue()
        assertThat(repository.observeAll().first()).hasSize(1)
        assertThat(database.appSettingDao().findValue("ads.preferences")).isNull()
    }

    @Test
    public fun `conteudo monta fotos a partir do armazenamento privado e nao expoe proibidos`(): Unit = runBlocking {
        seedCatalog()
        val file = File(context.filesDir, "images/e1/p1.jpg")
        file.parentFile?.mkdirs()
        file.writeBytes(byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0x01, 0x02, 0xFF.toByte(), 0xD9.toByte()))
        val ad = repository.save(individualDraft("e1", "120,00")).getOrThrow()
        val content = repository.buildContent(ad)

        assertThat(content.items.single().modelName).isEqualTo("Camaro")
        assertThat(content.items.single().manufacturerName).isEqualTo("Hot Wheels")
        assertThat(content.items.single().scale).isEqualTo("1:64")
        assertThat(content.items.single().photoBytes).isEqualTo(file.readBytes())
        assertThat(content.items.single().unitPrice).isEqualTo(MoneyCents(12_000))
        assertThat(content.paymentMethods).containsExactly(AdPaymentMethod.PIX)
        assertThat(content.contactText).isEqualTo("Falar com João")
        assertThat(content.pickup).isNotNull()
        assertThat(content.promoText).isEqualTo("Ótimo estado")
    }

    @Test
    public fun `exclusao de exemplar com anuncio e bloqueada pela chave estrangeira`(): Unit = runBlocking {
        seedCatalog()
        repository.save(individualDraft("e1", "120,00")).getOrThrow()
        val failed = runCatching { database.exemplarDao().deleteById("e1") }.isFailure
        assertThat(failed).isTrue()
        assertThat(database.exemplarDao().findById("e1")).isNotNull()
    }

    @Test
    public fun `modelos de lote e validacao de lote`(): Unit = runBlocking {
        seedCatalog()
        val draft = AdDraft(
            kind = AdvertisementKind.BATCH,
            template = AdsTemplate.BATCH,
            priceMode = AdPriceMode.NEGOTIABLE,
            batchPriceInput = "300,00",
            paymentMethods = setOf(AdPaymentMethod.PIX),
            items = listOf(
                AdDraftItem(exemplarId = "e1", unitPriceInput = "100,00"),
                AdDraftItem(exemplarId = "e3", unitPriceInput = "100,00", quantityInput = "2"),
            ),
        )
        assertThat(br.com.diecastcollector.domain.usecase.AdvertisementRules.validate(draft)).isEmpty()
        val ad = repository.save(draft).getOrThrow()
        assertThat(ad.kind).isEqualTo(AdvertisementKind.BATCH)
        assertThat(ad.template).isEqualTo(AdsTemplate.BATCH)
        assertThat(ad.items).hasSize(2)
        assertThat(ad.items.last().quantity).isEqualTo(2)

        val broken = draft.copy(items = draft.items.take(1))
        assertThat(br.com.diecastcollector.domain.usecase.AdvertisementRules.validate(broken))
            .contains(AdValidationError.BATCH_MIN_ITEMS)
    }

    private fun individualDraft(exemplarId: String, price: String, payment: Boolean = true): AdDraft =
        AdDraft(
            kind = AdvertisementKind.INDIVIDUAL,
            template = AdsTemplate.SPORT,
            format = AdsFormat.VERTICAL,
            promoText = "Ótimo estado",
            priceInput = price,
            priceMode = AdPriceMode.FIXED,
            paymentMethods = if (payment) setOf(AdPaymentMethod.PIX) else emptySet(),
            pickupEnabled = true,
            pickupCity = "Curitiba",
            pickupState = "PR",
            contactEnabled = true,
            contactText = "Falar com João",
            items = listOf(AdDraftItem(exemplarId = exemplarId)),
        )

    private suspend fun seedCatalog() {
        database.manufacturerDao().insert(
            ManufacturerEntity(
                id = "m1",
                name = "Hot Wheels",
                country = null,
                archivedAt = null,
                createdAt = 1,
                updatedAt = 1,
            ),
        )
        database.colorDao().insert(ColorEntity(id = "c1", name = "Vermelho", hex = null))
        database.carModelDao().insert(
            CarModelEntity(
                id = "cm1",
                manufacturerId = "m1",
                name = "Camaro",
                scale = "1:64",
                brandId = null,
                realVehicleId = null,
                bodyType = null,
                material = null,
                countryOfManufacture = null,
                notes = null,
                archivedAt = null,
                createdAt = 1,
                updatedAt = 1,
            ),
        )
        database.variantDao().insert(
            VariantEntity(
                id = "v1",
                modelId = "cm1",
                fingerprint = "fp-1",
                seriesId = null,
                primaryColorId = "c1",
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
                createdAt = 1,
                updatedAt = 1,
            ),
        )
        listOf(
            Triple("e1", "OWNED", "BOTH"),
            Triple("e2", "OWNED", "UNAVAILABLE"),
            Triple("e3", "OWNED", "SALE"),
            Triple("e4", "SOLD", "BOTH"),
        ).forEach { (id, status, availability) ->
            database.exemplarDao().insert(
                ExemplarEntity(
                    id = id,
                    variantId = "v1",
                    internalCode = "HW-$id",
                    condition = "LOOSE",
                    packagingCondition = null,
                    locationId = null,
                    status = status,
                    notes = "Nota privada",
                    createdAt = 1,
                    updatedAt = 1,
                ),
            )
            database.duplicateDao().insertOffer(
                DuplicateOfferEntity(
                    id = "o-$id",
                    exemplarId = id,
                    availability = availability,
                    condition = null,
                    askingPriceCents = 9_999L,
                    notes = "Oferta privada",
                    createdAt = 1,
                    updatedAt = 1,
                ),
            )
        }
        database.photoDao().insert(
            PhotoEntity(
                id = "p1",
                exemplarId = "e1",
                angle = "FRONT",
                path = "images/e1/p1.jpg",
                checksum = "c-p1",
                isPrimary = true,
                sortOrder = 0,
                width = 800,
                height = 600,
                bytes = 1000,
                capturedAt = 1,
            ),
        )
    }
}
