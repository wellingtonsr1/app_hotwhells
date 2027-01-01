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
    public fun `novos modelos persistem pelo nome e sao relidos`(): Unit = runBlocking {
        seedCatalog()
        listOf(
            AdsTemplate.MINIMAL,
            AdsTemplate.FUTURISTIC,
            AdsTemplate.RACING,
            AdsTemplate.VINTAGE,
            AdsTemplate.LUXURY,
            AdsTemplate.CATALOG,
        ).forEach { template ->
            val ad = repository.save(individualDraft("e1", "120,00").copy(template = template))
                .getOrThrow()
            assertThat(ad.template).isEqualTo(template)
            assertThat(repository.getById(ad.id)?.template).isEqualTo(template)
        }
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

    // ---- SPEC 039: encerramento por motivo, validacao e bloqueios ----

    @Test
    public fun `closeAd desisti de vender e outro motivo retira so o anuncio`(): Unit = runBlocking {
        seedCatalog()
        val ad = repository.save(individualDraft("e1", "120,00")).getOrThrow()
        val other = repository.save(individualDraft("e3", "200,00")).getOrThrow()
        val exemplarBefore = database.exemplarDao().findById("e1")
        val offerBefore = database.duplicateDao().findOffer("e1")
        val negotiationsBefore = database.negotiationDao().countByExemplar("e1")

        val gaveUp = repository.closeAd(ad.id, br.com.diecastcollector.domain.model.AdClosureReason.GAVE_UP, null, ad.rowVersion)
            .getOrThrow()
        assertThat(gaveUp.status).isEqualTo(AdvertisementStatus.WITHDRAWN)
        assertThat(gaveUp.closureReason).isEqualTo(br.com.diecastcollector.domain.model.AdClosureReason.GAVE_UP)
        assertThat(gaveUp.closureDescription).isNull()
        assertThat(gaveUp.closedAt).isNotNull()
        assertThat(gaveUp.closedNegotiationId).isNull()
        assertThat(database.exemplarDao().findById("e1")
            .let { it!!.status }).isEqualTo(exemplarBefore!!.status)
        assertThat(database.exemplarDao().findById("e1")!!.rowVersion).isEqualTo(exemplarBefore.rowVersion)
        assertThat(database.duplicateDao().findOffer("e1")).isEqualTo(offerBefore)
        assertThat(database.negotiationDao().countByExemplar("e1")).isEqualTo(negotiationsBefore)
        assertThat(database.negotiationDao().countByExemplar("e3")).isEqualTo(0)
        assertThat(repository.getById(other.id)?.status).isEqualTo(AdvertisementStatus.AVAILABLE)

        val adOther = repository.closeAd(
            other.id,
            br.com.diecastcollector.domain.model.AdClosureReason.OTHER,
            "  resolvi guardar  ",
            other.rowVersion,
        ).getOrThrow()
        assertThat(adOther.status).isEqualTo(AdvertisementStatus.WITHDRAWN)
        assertThat(adOther.closureReason).isEqualTo(br.com.diecastcollector.domain.model.AdClosureReason.OTHER)
        assertThat(adOther.closureDescription).isEqualTo("resolvi guardar")
        assertThat(repository.closuresFor(other.id)).hasSize(1)
        assertThat(repository.closuresFor(other.id).single().description).isEqualTo("resolvi guardar")
    }

    @Test
    public fun `closeAd valida descricao e recusa sold traded`(): Unit = runBlocking {
        seedCatalog()
        val ad = repository.save(individualDraft("e1", "120,00")).getOrThrow()
        val empty = repository.closeAd(ad.id, br.com.diecastcollector.domain.model.AdClosureReason.OTHER, "  ", ad.rowVersion)
        assertThat(empty.isFailure).isTrue()
        assertThat(empty.exceptionOrNull()?.message).contains("Informe a descrição")
        val tooLong = repository.closeAd(
            ad.id,
            br.com.diecastcollector.domain.model.AdClosureReason.OTHER,
            "x".repeat(201),
            ad.rowVersion,
        )
        assertThat(tooLong.isFailure).isTrue()
        assertThat(tooLong.exceptionOrNull()?.message).contains("200 caracteres")
        val limit = repository.closeAd(
            ad.id,
            br.com.diecastcollector.domain.model.AdClosureReason.OTHER,
            "x".repeat(200),
            ad.rowVersion,
        )
        assertThat(limit.isSuccess).isTrue()

        val ad2 = repository.save(individualDraft("e3", "200,00")).getOrThrow()
        val sold = repository.closeAd(ad2.id, br.com.diecastcollector.domain.model.AdClosureReason.SOLD, null, ad2.rowVersion)
        assertThat(sold.isFailure).isTrue()
        val traded = repository.closeAd(ad2.id, br.com.diecastcollector.domain.model.AdClosureReason.TRADED, null, ad2.rowVersion)
        assertThat(traded.isFailure).isTrue()
        assertThat(repository.getById(ad2.id)?.status).isEqualTo(AdvertisementStatus.AVAILABLE)
    }

    @Test
    public fun `closeAd recusa estado inativo versao divergente e nao duplica historico`(): Unit = runBlocking {
        seedCatalog()
        val ad = repository.save(individualDraft("e1", "120,00")).getOrThrow()
        val stale = repository.closeAd(ad.id, br.com.diecastcollector.domain.model.AdClosureReason.GAVE_UP, null, ad.rowVersion + 9)
        assertThat(stale.isFailure).isTrue()
        assertThat(stale.exceptionOrNull()).isInstanceOf(br.com.diecastcollector.domain.error.DomainError.StaleWrite::class.java)

        val closed = repository.closeAd(ad.id, br.com.diecastcollector.domain.model.AdClosureReason.GAVE_UP, null, ad.rowVersion)
            .getOrThrow()
        assertThat(closed.status).isEqualTo(AdvertisementStatus.WITHDRAWN)
        val again = repository.closeAd(ad.id, br.com.diecastcollector.domain.model.AdClosureReason.GAVE_UP, null, closed.rowVersion)
        assertThat(again.isFailure).isTrue()
        assertThat(repository.closuresFor(ad.id)).hasSize(1)
    }

    @Test
    public fun `closureTargets lista estado real e bloqueia lote sem item owned`(): Unit = runBlocking {
        seedCatalog()
        val lote = repository.save(
            AdDraft(
                kind = AdvertisementKind.BATCH,
                template = AdsTemplate.BATCH,
                priceMode = AdPriceMode.NEGOTIABLE,
                batchPriceInput = "300,00",
                paymentMethods = setOf(AdPaymentMethod.PIX),
                items = listOf(
                    AdDraftItem(exemplarId = "e1", unitPriceInput = "100,00"),
                    AdDraftItem(exemplarId = "e2", unitPriceInput = "100,00"),
                ),
            ),
        ).getOrThrow()
        val targets = repository.closureTargets(lote.id).getOrThrow()
        assertThat(targets.map { it.exemplarId }).containsExactly("e1", "e2").inOrder()
        assertThat(targets.first { it.exemplarId == "e1" }.selectable).isTrue()

        // e2 sai do acervo: não selecionável, mas ainda listado.
        database.exemplarDao().setStatus("e2", ExemplarStatus.SOLD.name, 1L, 0L)
        val after = repository.closureTargets(lote.id).getOrThrow()
        assertThat(after.first { it.exemplarId == "e2" }.status).isEqualTo(ExemplarStatus.SOLD)
        assertThat(after.first { it.exemplarId == "e2" }.selectable).isFalse()

        // e1 também sai: lote sem OWNED é bloqueado.
        database.exemplarDao().setStatus("e1", ExemplarStatus.SOLD.name, 1L, 0L)
        val blocked = repository.closureTargets(lote.id)
        assertThat(blocked.isFailure).isTrue()
        assertThat(blocked.exceptionOrNull()?.message).contains("Nenhum exemplar do lote")
    }

    @Test
    public fun `validateShare permite ativo owned e bloqueia retirado ou exemplar fora do acervo`(): Unit = runBlocking {
        seedCatalog()
        val ad = repository.save(individualDraft("e1", "120,00")).getOrThrow()
        assertThat(repository.validateShare(ad.id).isSuccess).isTrue()

        val closed = repository.closeAd(ad.id, br.com.diecastcollector.domain.model.AdClosureReason.GAVE_UP, null, ad.rowVersion)
            .getOrThrow()
        val blocked = repository.validateShare(ad.id)
        assertThat(blocked.isFailure).isTrue()
        // P-008: anúncio WITHDRAWN usa texto próprio («retirado de circulação»).
        assertThat(blocked.exceptionOrNull()?.message).contains("retirado de circulação")

        val active = repository.updateStatus(ad.id, AdvertisementStatus.AVAILABLE, closed.rowVersion).getOrThrow()
        database.exemplarDao().setStatus("e1", ExemplarStatus.TRADED.name, 1L, 0L)
        val out = repository.validateShare(active.id)
        assertThat(out.isFailure).isTrue()
        assertThat(out.exceptionOrNull()?.message).contains("fora do acervo")

        // Exemplar ausente: FK desligada só no teste para simular ausência real.
        database.openHelper.writableDatabase.execSQL("PRAGMA foreign_keys=OFF")
        database.openHelper.writableDatabase.execSQL("DELETE FROM advertisement_item WHERE exemplar_id = 'e1'")
        database.openHelper.writableDatabase.execSQL("DELETE FROM exemplar WHERE id = 'e1'")
        database.openHelper.writableDatabase.execSQL(
            "INSERT INTO advertisement_item (id, ad_id, exemplar_id, unit_price_cents, quantity, sort_order) " +
                "VALUES ('it-missing', '${active.id}', 'e1', 12000, 1, 0)",
        )
        val missing = repository.validateShare(active.id)
        assertThat(missing.isFailure).isTrue()
        assertThat(missing.exceptionOrNull()?.message).contains("não existe")
    }

    @Test
    public fun `reativacao valida exemplares limpa campos e preserva historico`(): Unit = runBlocking {
        seedCatalog()
        val ad = repository.save(individualDraft("e1", "120,00")).getOrThrow()
        val closed = repository.closeAd(ad.id, br.com.diecastcollector.domain.model.AdClosureReason.GAVE_UP, null, ad.rowVersion)
            .getOrThrow()
        val reactivated = repository.updateStatus(ad.id, AdvertisementStatus.AVAILABLE, closed.rowVersion).getOrThrow()
        assertThat(reactivated.status).isEqualTo(AdvertisementStatus.AVAILABLE)
        assertThat(reactivated.closureReason).isNull()
        assertThat(reactivated.closureDescription).isNull()
        assertThat(reactivated.closedAt).isNull()
        assertThat(reactivated.closedNegotiationId).isNull()
        assertThat(repository.closuresFor(ad.id)).hasSize(1)

        // Histórico append-only: encerrar de novo cria segunda linha.
        val closedAgain = repository.closeAd(ad.id, br.com.diecastcollector.domain.model.AdClosureReason.OTHER, "motivo", reactivated.rowVersion)
            .getOrThrow()
        assertThat(repository.closuresFor(ad.id)).hasSize(2)

        // Reativação bloqueada com exemplar fora do acervo.
        database.exemplarDao().setStatus("e1", ExemplarStatus.SOLD.name, 1L, 0L)
        val blocked = repository.updateStatus(ad.id, AdvertisementStatus.AVAILABLE, closedAgain.rowVersion)
        assertThat(blocked.isFailure).isTrue()
        assertThat(blocked.exceptionOrNull()?.message).contains("fora do acervo")
        assertThat(repository.getById(ad.id)?.status).isEqualTo(AdvertisementStatus.WITHDRAWN)
    }

    @Test
    public fun `anuncio legado encerrado sem motivo permite reativar e mantem o legado`(): Unit = runBlocking {
        seedCatalog()
        val ad = repository.save(individualDraft("e1", "120,00")).getOrThrow()
        val legacy = repository.updateStatus(ad.id, AdvertisementStatus.CLOSED, ad.rowVersion).getOrThrow()
        assertThat(legacy.closureReason).isNull()
        assertThat(legacy.closedAt).isNull()
        assertThat(repository.closuresFor(ad.id)).isEmpty()
        val reactivated = repository.updateStatus(ad.id, AdvertisementStatus.AVAILABLE, legacy.rowVersion).getOrThrow()
        assertThat(reactivated.status).isEqualTo(AdvertisementStatus.AVAILABLE)
    }

    @Test
    public fun `P-012 falha no insert do historico faz rollback do closeAd`(): Unit = runBlocking {
        seedCatalog()
        val ad = repository.save(individualDraft("e1", "120,00")).getOrThrow()
        database.openHelper.writableDatabase.execSQL(
            "CREATE TRIGGER fail_closure BEFORE INSERT ON advertisement_closure " +
                "BEGIN SELECT RAISE(ABORT, 'falha simulada'); END",
        )

        val result = repository.closeAd(
            ad.id,
            br.com.diecastcollector.domain.model.AdClosureReason.GAVE_UP,
            null,
            ad.rowVersion,
        )

        assertThat(result.isFailure).isTrue()
        val after = repository.getById(ad.id)
        assertThat(after?.status).isEqualTo(AdvertisementStatus.AVAILABLE)
        assertThat(after?.closureReason).isNull()
        assertThat(database.advertisementDao().closuresFor(ad.id)).isEmpty()
        assertThat(after?.rowVersion).isEqualTo(ad.rowVersion)
    }

    @Test
    public fun `P-012 falha na reativacao mantem anuncio retirado sem estado parcial`(): Unit = runBlocking {
        seedCatalog()
        val ad = repository.save(individualDraft("e1", "120,00")).getOrThrow()
        val withdrawn = repository.closeAd(
            ad.id,
            br.com.diecastcollector.domain.model.AdClosureReason.GAVE_UP,
            null,
            ad.rowVersion,
        ).getOrThrow()
        database.openHelper.writableDatabase.execSQL(
            "CREATE TRIGGER fail_reactivate BEFORE UPDATE ON advertisement " +
                "WHEN NEW.status = 'AVAILABLE' " +
                "BEGIN SELECT RAISE(ABORT, 'falha simulada'); END",
        )

        val result = repository.updateStatus(
            ad.id,
            AdvertisementStatus.AVAILABLE,
            withdrawn.rowVersion,
        )

        assertThat(result.isFailure).isTrue()
        val after = repository.getById(ad.id)
        assertThat(after?.status).isEqualTo(AdvertisementStatus.WITHDRAWN)
        assertThat(after?.closureReason)
            .isEqualTo(br.com.diecastcollector.domain.model.AdClosureReason.GAVE_UP)
        assertThat(after?.rowVersion).isEqualTo(withdrawn.rowVersion)
    }

    @Test
    public fun `P-008 validateShare diferencia retirado de encerrado com tag tipado`(): Unit = runBlocking {
        seedCatalog()
        val ad = repository.save(individualDraft("e1", "120,00")).getOrThrow()
        val withdrawn = repository.updateStatus(
            ad.id,
            AdvertisementStatus.WITHDRAWN,
            ad.rowVersion,
        ).getOrThrow()

        val result = repository.validateShare(ad.id)

        assertThat(result.isFailure).isTrue()
        val error = result.exceptionOrNull()
        assertThat(error).isInstanceOf(br.com.diecastcollector.domain.error.DomainError.Validation::class.java)
        val validation = error as br.com.diecastcollector.domain.error.DomainError.Validation
        assertThat(validation.tag)
            .isEqualTo(br.com.diecastcollector.domain.error.ValidationTag.AD_SHARE_BLOCKED_WITHDRAWN)
        assertThat(validation.reason).contains("retirado de circulação")
    }

    @Test
    public fun `P-009 closuresFor carrega valor da negociacao vinculada`(): Unit = runBlocking {
        seedCatalog()
        val ad = repository.save(individualDraft("e1", "120,00")).getOrThrow()
        database.negotiationDao().insert(
            br.com.diecastcollector.data.db.entity.NegotiationEntity(
                id = "n-1",
                exemplarId = "e1",
                type = "SALE",
                counterparty = null,
                channel = null,
                status = "CLOSED",
                startedAt = 1_000L,
                closedAt = 2_000L,
                amountCents = 12_000L,
                currency = "BRL",
                notes = null,
                receivedExemplarId = null,
            ),
        )
        database.advertisementDao().insertClosure(
            br.com.diecastcollector.data.db.entity.AdvertisementClosureEntity(
                id = "c-1",
                adId = ad.id,
                reason = "SOLD",
                description = null,
                closedAt = 2_000L,
                negotiationId = "n-1",
            ),
        )

        val closures = repository.closuresFor(ad.id)

        assertThat(closures).hasSize(1)
        assertThat(closures.single().negotiationId).isEqualTo("n-1")
        assertThat(closures.single().linkedAmountCents).isEqualTo(12_000L)
    }

    @Test
    public fun `040-A closuresFor projeta comprovante para negociacao concluida e preserva o resto`(): Unit = runBlocking {
        seedCatalog()
        val ad = repository.save(individualDraft("e1", "120,00")).getOrThrow()
        database.negotiationDao().insert(
            br.com.diecastcollector.data.db.entity.NegotiationEntity(
                id = "n-1",
                exemplarId = "e1",
                type = "SALE",
                counterparty = null,
                channel = null,
                status = "CLOSED",
                startedAt = 1_000L,
                closedAt = 2_000L,
                amountCents = 12_000L,
                currency = "BRL",
                notes = null,
                receivedExemplarId = null,
            ),
        )
        database.advertisementDao().insertClosure(
            br.com.diecastcollector.data.db.entity.AdvertisementClosureEntity(
                id = "c-1",
                adId = ad.id,
                reason = "SOLD",
                description = null,
                closedAt = 2_000L,
                negotiationId = "n-1",
            ),
        )

        val before = repository.closuresFor(ad.id).single()
        assertThat(before.receiptEligible).isTrue()
        assertThat(before.hasReceipt).isFalse()

        database.receiptDao().insertReceipt(
            br.com.diecastcollector.data.db.entity.NegotiationReceiptEntity(
                id = "r-1",
                negotiationId = "n-1",
                displayCode = "CP-A1B2C3D4E5F6",
                createdAt = 3_000L,
                updatedAt = 3_000L,
            ),
        )
        val after = repository.closuresFor(ad.id).single()
        assertThat(after.receiptEligible).isTrue()
        assertThat(after.hasReceipt).isTrue()
        // Somente leitura: anúncio, encerramento e exemplar continuam iguais.
        assertThat(repository.closuresFor(ad.id)).hasSize(1)
        assertThat(database.advertisementDao().findById(ad.id)?.status).isEqualTo(ad.status.name)
        assertThat(database.exemplarDao().findById("e1")?.status).isEqualTo("OWNED")
    }

    @Test
    public fun `040-A closuresFor nao projeta comprovante para vinculo nulo ou inelegivel`(): Unit = runBlocking {
        seedCatalog()
        val ad = repository.save(individualDraft("e1", "120,00")).getOrThrow()
        database.advertisementDao().insertClosure(
            br.com.diecastcollector.data.db.entity.AdvertisementClosureEntity(
                id = "c-legado",
                adId = ad.id,
                reason = "SOLD",
                description = null,
                closedAt = 2_000L,
                negotiationId = null,
            ),
        )
        database.negotiationDao().insert(
            br.com.diecastcollector.data.db.entity.NegotiationEntity(
                id = "n-open",
                exemplarId = "e1",
                type = "SALE",
                counterparty = null,
                channel = null,
                status = "OPEN",
                startedAt = 1_000L,
                closedAt = null,
                amountCents = null,
                currency = null,
                notes = null,
                receivedExemplarId = null,
            ),
        )
        database.advertisementDao().insertClosure(
            br.com.diecastcollector.data.db.entity.AdvertisementClosureEntity(
                id = "c-open",
                adId = ad.id,
                reason = "TRADED",
                description = null,
                closedAt = 2_000L,
                negotiationId = "n-open",
            ),
        )

        val closures = repository.closuresFor(ad.id).associateBy { it.id }
        assertThat(closures.getValue("c-legado").receiptEligible).isFalse()
        assertThat(closures.getValue("c-legado").hasReceipt).isFalse()
        assertThat(closures.getValue("c-open").receiptEligible).isFalse()
        assertThat(closures.getValue("c-open").hasReceipt).isFalse()
    }

    @Test
    public fun `P-003 GAVE_UP nao grava descricao mesmo se informada`(): Unit = runBlocking {
        seedCatalog()
        val ad = repository.save(individualDraft("e1", "120,00")).getOrThrow()
        val closed = repository.closeAd(
            ad.id,
            br.com.diecastcollector.domain.model.AdClosureReason.GAVE_UP,
            "texto ignorado",
            ad.rowVersion,
        ).getOrThrow()

        assertThat(closed.closureDescription).isNull()
        assertThat(database.advertisementDao().closuresFor(ad.id).single().description).isNull()
    }

    @Test
    public fun `salvar e reabrir anuncio so de troca persiste sem preco e sem priceMode`(): Unit = runBlocking {
        seedCatalog()
        database.openHelper.writableDatabase.execSQL(
            "UPDATE duplicate_offer SET availability = 'TRADE' WHERE exemplar_id = 'e1'",
        )
        val draft = individualDraft("e1", "").copy(
            priceMode = null,
            items = listOf(AdDraftItem(exemplarId = "e1", availability = DuplicateAvailability.TRADE)),
        )
        val ad = repository.save(draft).getOrThrow()
        assertThat(ad.priceMode).isNull()
        assertThat(ad.items.single().unitPrice).isNull()

        val loaded = repository.getById(ad.id)
        assertThat(loaded).isEqualTo(ad)
        assertThat(loaded?.priceMode).isNull()
        assertThat(loaded?.items?.single()?.unitPrice).isNull()
        val available = repository.getAvailableExemplars(listOf("e1"))
        assertThat(available.single().availability).isEqualTo(DuplicateAvailability.TRADE)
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
