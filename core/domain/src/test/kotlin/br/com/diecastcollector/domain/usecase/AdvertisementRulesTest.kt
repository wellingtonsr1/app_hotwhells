package br.com.diecastcollector.domain.usecase

import br.com.diecastcollector.domain.model.AdAvailableExemplar
import br.com.diecastcollector.domain.model.AdDraft
import br.com.diecastcollector.domain.model.AdDraftItem
import br.com.diecastcollector.domain.model.AdPaymentCondition
import br.com.diecastcollector.domain.model.AdPaymentMethod
import br.com.diecastcollector.domain.model.AdPhotoRef
import br.com.diecastcollector.domain.model.AdPickupPhrase
import br.com.diecastcollector.domain.model.AdPreferences
import br.com.diecastcollector.domain.model.AdPriceMode
import br.com.diecastcollector.domain.model.AdValidationError
import br.com.diecastcollector.domain.model.AdsFormat
import br.com.diecastcollector.domain.model.AdsTemplate
import br.com.diecastcollector.domain.model.AdvertisementKind
import br.com.diecastcollector.domain.model.DuplicateAvailability
import br.com.diecastcollector.domain.model.MoneyCents
import com.google.common.truth.Truth.assertThat
import java.time.Instant
import org.junit.Test

/** Regras puras do anúncio (spec 038, R-005/R-006). */
public class AdvertisementRulesTest {

    private fun individual(
        price: String = "120,00",
        priceMode: AdPriceMode? = AdPriceMode.FIXED,
    ): AdDraft = AdDraft(
        kind = AdvertisementKind.INDIVIDUAL,
        template = AdsTemplate.SPORT,
        priceInput = price,
        priceMode = priceMode,
        paymentMethods = setOf(AdPaymentMethod.PIX),
        items = listOf(AdDraftItem(exemplarId = "e1")),
    )

    private fun batch(
        batchPrice: String = "",
        unitPrice: String = "",
        quantity: String = "1",
    ): AdDraft = AdDraft(
        kind = AdvertisementKind.BATCH,
        template = AdsTemplate.BATCH,
        priceMode = AdPriceMode.FIXED,
        batchPriceInput = batchPrice,
        paymentMethods = setOf(AdPaymentMethod.PIX),
        items = listOf(
            AdDraftItem(exemplarId = "e1", unitPriceInput = unitPrice, quantityInput = quantity),
            AdDraftItem(exemplarId = "e2", unitPriceInput = unitPrice, quantityInput = quantity),
        ),
    )

    @Test
    public fun `preco aceita valores positivos ate o limite e recusa zero e acima`(): Unit {
        assertThat(AdvertisementRules.parsePrice("0,01")?.cents).isEqualTo(1L)
        assertThat(AdvertisementRules.parsePrice("1.000.000,00")?.cents).isEqualTo(100_000_000L)
        assertThat(AdvertisementRules.parsePrice("0,00")).isNull()
        assertThat(AdvertisementRules.parsePrice("1.000.000,01")).isNull()
        assertThat(AdvertisementRules.parsePrice("abc")).isNull()
        assertThat(AdvertisementRules.parsePrice("-5,00")).isNull()
    }

    @Test
    public fun `quantidade fica entre 1 e 99`(): Unit {
        assertThat(AdvertisementRules.parseQuantity("1")).isEqualTo(1)
        assertThat(AdvertisementRules.parseQuantity("99")).isEqualTo(99)
        assertThat(AdvertisementRules.parseQuantity("0")).isNull()
        assertThat(AdvertisementRules.parseQuantity("100")).isNull()
    }

    @Test
    public fun `individual valido nao gera erros`(): Unit {
        assertThat(AdvertisementRules.validate(individual())).isEmpty()
    }

    @Test
    public fun `individual exige preco, condicao e pagamento`(): Unit {
        val errors = AdvertisementRules.validate(
            AdDraft(
                items = listOf(AdDraftItem(exemplarId = "e1")),
            ),
        )
        assertThat(errors).containsExactly(
            AdValidationError.PRICE_REQUIRED,
            AdValidationError.PRICE_MODE_REQUIRED,
            AdValidationError.PAYMENT_REQUIRED,
        )
    }

    private fun tradeDraft(
        price: String = "",
        priceMode: AdPriceMode? = null,
    ): AdDraft = individual(price = price, priceMode = priceMode).let { draft ->
        draft.copy(
            paymentMethods = emptySet(),
            items = draft.items.map { it.copy(availability = DuplicateAvailability.TRADE) },
        )
    }

    private fun exemplar(availability: DuplicateAvailability): AdAvailableExemplar =
        AdAvailableExemplar(
            exemplarId = "e1",
            internalCode = "HW-0001",
            modelName = "Fusca",
            manufacturerName = "Hot Wheels",
            scale = "1:64",
            availability = availability,
        )

    @Test
    public fun `troca pura dispensa preco, condicao e nao exibe valor na arte`(): Unit {
        // Sem preço e sem tipo de preço; tentativa de informar preço é ignorada.
        val draft = tradeDraft(price = "120,00", priceMode = AdPriceMode.NEGOTIABLE)
        assertThat(AdvertisementRules.isTradeOnly(draft)).isTrue()
        assertThat(AdvertisementRules.requiresPrice(draft)).isFalse()
        assertThat(AdvertisementRules.validate(tradeDraft())).isEmpty()
        assertThat(AdvertisementRules.validate(draft)).isEmpty()
        val ad = AdvertisementRules.buildAdvertisement(
            draft = tradeDraft(price = "120,00", priceMode = AdPriceMode.NEGOTIABLE).copy(
                paymentCondition = AdPaymentCondition.OTHER,
                paymentConditionText = "",
                paymentMethods = setOf(AdPaymentMethod.PIX),
            ),
            id = "ad-1",
            createdAt = Instant.parse("2026-12-26T12:00:00Z"),
        )
        assertThat(ad.items.single().unitPrice).isNull()
        assertThat(ad.priceMode).isNull()
        assertThat(ad.paymentMethods).isEmpty()
        assertThat(ad.paymentCondition).isNull()
        val content = AdvertisementRules.buildContent(
            ad = ad,
            exemplars = mapOf("e1" to exemplar(DuplicateAvailability.TRADE)),
            photoLoader = { null },
            generatedAt = Instant.parse("2026-12-26T13:00:00Z"),
        )
        assertThat(content.items.single().unitPrice).isNull()
        assertThat(content.priceMode).isNull()
        assertThat(content.promoText).isEqualTo("Disponível para troca")
    }

    @Test
    public fun `troca pura mantem os dados de retirada na arte`(): Unit {
        val draft = tradeDraft().copy(
            pickupEnabled = true,
            pickupCity = "Bayeux/João Pessoa",
            pickupState = "PB",
            pickupPhrase = AdPickupPhrase.AGREED_LOCATION,
        )
        assertThat(AdvertisementRules.validate(draft)).isEmpty()
        val ad = AdvertisementRules.buildAdvertisement(
            draft = draft,
            id = "ad-1",
            createdAt = Instant.parse("2026-12-26T12:00:00Z"),
        )
        val content = AdvertisementRules.buildContent(
            ad = ad,
            exemplars = mapOf("e1" to exemplar(DuplicateAvailability.TRADE)),
            photoLoader = { null },
            generatedAt = Instant.parse("2026-12-26T13:00:00Z"),
        )
        assertThat(content.pickup).isNotNull()
        assertThat(content.pickup!!.phrase).isEqualTo(AdPickupPhrase.AGREED_LOCATION)
        assertThat(content.pickup!!.city).isEqualTo("Bayeux/João Pessoa")
        assertThat(content.pickup!!.state).isEqualTo("PB")
    }

    @Test
    public fun `venda e venda ou troca continuam exigindo preco`(): Unit {
        fun withAvailability(availability: DuplicateAvailability?): AdDraft =
            individual(price = "", priceMode = null).let { draft ->
                draft.copy(items = draft.items.map { it.copy(availability = availability) })
            }
        assertThat(AdvertisementRules.validate(withAvailability(DuplicateAvailability.SALE)))
            .contains(AdValidationError.PRICE_REQUIRED)
        assertThat(AdvertisementRules.validate(withAvailability(DuplicateAvailability.SALE)))
            .contains(AdValidationError.PRICE_MODE_REQUIRED)
        assertThat(AdvertisementRules.validate(withAvailability(DuplicateAvailability.BOTH)))
            .contains(AdValidationError.PRICE_REQUIRED)
        assertThat(AdvertisementRules.validate(withAvailability(DuplicateAvailability.BOTH)))
            .contains(AdValidationError.PRICE_MODE_REQUIRED)
        assertThat(AdvertisementRules.validate(withAvailability(null)))
            .contains(AdValidationError.PRICE_REQUIRED)

        val both = withAvailability(DuplicateAvailability.BOTH).copy(
            priceInput = "120,00",
            priceMode = AdPriceMode.FIXED,
        )
        val ad = AdvertisementRules.buildAdvertisement(
            draft = both,
            id = "ad-1",
            createdAt = Instant.parse("2026-12-26T12:00:00Z"),
        )
        val content = AdvertisementRules.buildContent(
            ad = ad,
            exemplars = mapOf("e1" to exemplar(DuplicateAvailability.BOTH)),
            photoLoader = { null },
            generatedAt = Instant.parse("2026-12-26T13:00:00Z"),
        )
        assertThat(content.items.single().unitPrice).isEqualTo(MoneyCents(12_000))
        assertThat(content.promoText).isEqualTo("Aceito propostas de troca!")
    }

    @Test
    public fun `lote so de troca dispensa preco e condicao`(): Unit {
        val draft = batch().copy(priceMode = null, paymentMethods = emptySet()).let { current ->
            current.copy(
                items = current.items.map { it.copy(availability = DuplicateAvailability.TRADE) },
            )
        }
        assertThat(AdvertisementRules.isTradeOnly(draft)).isTrue()
        assertThat(AdvertisementRules.validate(draft)).isEmpty()
        val ad = AdvertisementRules.buildAdvertisement(
            draft = draft,
            id = "ad-1",
            createdAt = Instant.parse("2026-12-26T12:00:00Z"),
        )
        assertThat(ad.batchPrice).isNull()
        assertThat(ad.priceMode).isNull()
        assertThat(ad.paymentMethods).isEmpty()
        assertThat(ad.items.all { it.unitPrice == null }).isTrue()
    }

    @Test
    public fun `lote misto exige preco so para itens de venda e troca`(): Unit {
        val draft = batch(unitPrice = "50,00").copy(
            items = listOf(
                AdDraftItem(
                    exemplarId = "e1",
                    unitPriceInput = "50,00",
                    availability = DuplicateAvailability.SALE,
                ),
                AdDraftItem(
                    exemplarId = "e2",
                    unitPriceInput = "80,00",
                    availability = DuplicateAvailability.TRADE,
                ),
            ),
        )
        assertThat(AdvertisementRules.isTradeOnly(draft)).isFalse()
        assertThat(AdvertisementRules.validate(draft)).isEmpty()
        val ad = AdvertisementRules.buildAdvertisement(
            draft = draft,
            id = "ad-1",
            createdAt = Instant.parse("2026-12-26T12:00:00Z"),
        )
        assertThat(ad.items.first { it.exemplarId == "e1" }.unitPrice)
            .isEqualTo(MoneyCents(5_000))
        assertThat(ad.items.first { it.exemplarId == "e2" }.unitPrice).isNull()
        assertThat(ad.priceMode).isEqualTo(AdPriceMode.FIXED)
    }

    @Test
    public fun `lote misto sem preco do item de venda e bloqueado`(): Unit {
        val draft = batch().copy(
            items = listOf(
                AdDraftItem(exemplarId = "e1", availability = DuplicateAvailability.TRADE),
                AdDraftItem(exemplarId = "e2", availability = DuplicateAvailability.SALE),
            ),
        )
        assertThat(AdvertisementRules.validate(draft))
            .contains(AdValidationError.BATCH_PRICE_REQUIRED)
    }

    @Test
    public fun `texto promocional padrao segue a disponibilidade`(): Unit {
        assertThat(AdvertisementRules.defaultPromoLabel(listOf(DuplicateAvailability.BOTH)))
            .isEqualTo("Aceito propostas de troca!")
        assertThat(AdvertisementRules.defaultPromoLabel(listOf(DuplicateAvailability.TRADE)))
            .isEqualTo("Disponível para troca")
        assertThat(AdvertisementRules.defaultPromoLabel(listOf(DuplicateAvailability.SALE))).isNull()
        assertThat(AdvertisementRules.defaultPromoLabel(listOf(null))).isNull()
        assertThat(AdvertisementRules.defaultPromoLabel(emptyList())).isNull()
        assertThat(
            AdvertisementRules.defaultPromoLabel(
                listOf(DuplicateAvailability.SALE, DuplicateAvailability.TRADE),
            ),
        ).isEqualTo("Aceito propostas de troca!")
    }

    @Test
    public fun `individual recusa modelo de lote e valor acima do limite`(): Unit {
        val errors = AdvertisementRules.validate(
            individual(price = "1.000.000,01").copy(template = AdsTemplate.BATCH),
        )
        assertThat(errors).contains(AdValidationError.PRICE_INVALID)
        assertThat(errors).contains(AdValidationError.TEMPLATE_INVALID)
    }

    @Test
    public fun `textos opcionais respeitam os limites`(): Unit {
        val errors = AdvertisementRules.validate(
            individual().copy(
                promoText = "x".repeat(81),
                contactEnabled = true,
                contactText = "y".repeat(81),
                pickupEnabled = true,
                pickupCity = "São Paulo",
                pickupState = "SP",
                pickupReference = "z".repeat(61),
                paymentMethods = setOf(AdPaymentMethod.OTHER),
                paymentOtherText = "p".repeat(41),
                paymentCondition = AdPaymentCondition.OTHER,
                paymentConditionText = "c".repeat(61),
            ),
        )
        assertThat(errors).containsExactly(
            AdValidationError.PROMO_TOO_LONG,
            AdValidationError.PAYMENT_OTHER_TOO_LONG,
            AdValidationError.PAYMENT_CONDITION_TOO_LONG,
            AdValidationError.PICKUP_TEXT_TOO_LONG,
            AdValidationError.CONTACT_TOO_LONG,
        )
    }

    @Test
    public fun `retirada ligada exige cidade e UF valida`(): Unit {
        val errors = AdvertisementRules.validate(
            individual().copy(
                pickupEnabled = true,
                pickupCity = "",
                pickupState = "S",
            ),
        )
        assertThat(errors).containsExactly(
            AdValidationError.PICKUP_CITY_REQUIRED,
            AdValidationError.PICKUP_STATE_REQUIRED,
        )
    }

    @Test
    public fun `contato ligado exige texto`(): Unit {
        val errors = AdvertisementRules.validate(
            individual().copy(contactEnabled = true, contactText = "  "),
        )
        assertThat(errors).containsExactly(AdValidationError.CONTACT_REQUIRED)
    }

    @Test
    public fun `lote exige dois itens e ao menos um preco`(): Unit {
        val single = batch().copy(items = batch().items.take(1))
        assertThat(AdvertisementRules.validate(single)).contains(AdValidationError.BATCH_MIN_ITEMS)

        assertThat(AdvertisementRules.validate(batch()))
            .contains(AdValidationError.BATCH_PRICE_REQUIRED)

        assertThat(AdvertisementRules.validate(batch(batchPrice = "200,00"))).isEmpty()
        assertThat(AdvertisementRules.validate(batch(unitPrice = "50,00"))).isEmpty()
        assertThat(AdvertisementRules.validate(batch(unitPrice = "50,00", quantity = "100")))
            .contains(AdValidationError.ITEM_QUANTITY_INVALID)
        assertThat(AdvertisementRules.validate(batch(unitPrice = "0,00")))
            .contains(AdValidationError.ITEM_PRICE_INVALID)
    }

    @Test
    public fun `modelos disponiveis por tipo`(): Unit {
        assertThat(AdvertisementRules.availableTemplates(AdvertisementKind.INDIVIDUAL))
            .containsExactly(
                AdsTemplate.SPORT,
                AdsTemplate.PREMIUM,
                AdsTemplate.PROMO,
                AdsTemplate.MINIMAL,
                AdsTemplate.FUTURISTIC,
                AdsTemplate.RACING,
                AdsTemplate.VINTAGE,
                AdsTemplate.LUXURY,
                AdsTemplate.CATALOG,
            )
        assertThat(AdvertisementRules.availableTemplates(AdvertisementKind.BATCH))
            .containsExactly(AdsTemplate.BATCH)
    }

    @Test
    public fun `sugestoes de texto seguem disponibilidade`(): Unit {
        assertThat(AdvertisementRules.suggestions(hasSale = true, hasTrade = false))
            .contains("Disponível para venda!")
        assertThat(AdvertisementRules.suggestions(hasSale = true, hasTrade = false))
            .doesNotContain("Aceito propostas de troca!")
        assertThat(AdvertisementRules.suggestions(hasSale = false, hasTrade = true))
            .contains("Aceito propostas de troca!")
    }

    @Test
    public fun `sugestoes usam somente a disponibilidade dos itens selecionados`(): Unit {
        // Lote exclusivamente à venda: não sugere troca (FR-021 / P-06).
        val saleOnly = AdvertisementRules.suggestionsFor(
            listOf(DuplicateAvailability.SALE, DuplicateAvailability.SALE),
        )
        assertThat(saleOnly).contains("Disponível para venda!")
        assertThat(saleOnly).doesNotContain("Aceito propostas de troca!")

        // Modalidades misturadas: venda e troca.
        val mixed = AdvertisementRules.suggestionsFor(
            listOf(DuplicateAvailability.SALE, DuplicateAvailability.TRADE),
        )
        assertThat(mixed).contains("Disponível para venda!")
        assertThat(mixed).contains("Aceito propostas de troca!")

        // Sem disponibilidade conhecida, não restringe.
        val unknown = AdvertisementRules.suggestionsFor(listOf(null))
        assertThat(unknown).contains("Aceito propostas de troca!")

        // Troca pura não sugere frases de compra e identifica a modalidade.
        val tradeOnly = AdvertisementRules.suggestionsFor(listOf(DuplicateAvailability.TRADE))
        assertThat(tradeOnly).contains("Disponível para troca")
        assertThat(tradeOnly).contains("Aceito propostas de troca!")
        assertThat(tradeOnly).doesNotContain("Garanta já o seu!")
        assertThat(tradeOnly).doesNotContain("Disponível para venda!")
    }

    @Test
    public fun `frase de retirada sugerida conforme os campos`(): Unit {
        assertThat(
            AdvertisementRules.suggestPickupPhrase(hasCity = true, hasReference = false),
        ).isEqualTo(AdPickupPhrase.INFORMED_CITY)
        assertThat(
            AdvertisementRules.suggestPickupPhrase(hasCity = true, hasReference = true),
        ).isEqualTo(AdPickupPhrase.AGREED_LOCATION)
        assertThat(
            AdvertisementRules.suggestPickupPhrase(hasCity = false, hasReference = false),
        ).isEqualTo(AdPickupPhrase.HANDS_ON)
    }

    @Test
    public fun `montar anuncio aplica preco e condicao unica do lote`(): Unit {
        val ad = AdvertisementRules.buildAdvertisement(
            draft = batch(batchPrice = "450,00"),
            id = "ad-1",
            createdAt = Instant.parse("2026-12-26T12:00:00Z"),
        )
        assertThat(ad.status.name).isEqualTo("AVAILABLE")
        assertThat(ad.batchPrice).isEqualTo(MoneyCents(45_000))
        assertThat(ad.priceMode).isEqualTo(AdPriceMode.FIXED)
        assertThat(ad.items).hasSize(2)
    }

    @Test
    public fun `nunca inclui campos proibidos no conteudo`(): Unit {
        val exemplar = AdAvailableExemplar(
            exemplarId = "e1",
            internalCode = "HW-0001",
            modelName = "Fusca",
            manufacturerName = "Hot Wheels",
            scale = "1:64",
            photos = listOf(AdPhotoRef("p1", "images/p1.jpg", isPrimary = true)),
            availability = DuplicateAvailability.BOTH,
        )
        val ad = AdvertisementRules.buildAdvertisement(
            draft = individual().copy(
                priceInput = "120,00",
                promoText = "Oferta!",
            ),
            id = "ad-1",
            createdAt = Instant.parse("2026-12-26T12:00:00Z"),
            status = br.com.diecastcollector.domain.model.AdvertisementStatus.RESERVED,
        )
        val content = AdvertisementRules.buildContent(
            ad = ad,
            exemplars = mapOf("e1" to exemplar),
            photoLoader = { "foto".toByteArray() },
            generatedAt = Instant.parse("2026-12-26T13:00:00Z"),
        )
        assertThat(content.items.single().modelName).isEqualTo("Fusca")
        assertThat(content.items.single().printableFields().joinToString())
            .doesNotContain("HW-0001")
        assertThat(content.items.single().printableFields().joinToString())
            .doesNotContain("Oferta")
        assertThat(content.pickup).isNull()
        assertThat(content.contactText).isNull()
        assertThat(content.format).isEqualTo(AdsFormat.VERTICAL)
    }

    @Test
    public fun `preferencias preenchem pagamento, retirada e contato`(): Unit {
        val prefs = AdPreferences(
            paymentMethods = setOf(AdPaymentMethod.PIX, AdPaymentMethod.CASH),
            paymentCondition = AdPaymentCondition.ON_PICKUP,
            pickupPhrase = AdPickupPhrase.AGREED_LOCATION,
            pickupCity = "Curitiba",
            pickupState = "PR",
            contact = "Falar com João",
        )
        val draft = AdvertisementRules.applyPreferences(
            individual().copy(paymentMethods = emptySet()),
            prefs,
        )
        assertThat(draft.paymentMethods).containsExactly(
            AdPaymentMethod.PIX,
            AdPaymentMethod.CASH,
        )
        assertThat(draft.paymentCondition).isEqualTo(AdPaymentCondition.ON_PICKUP)
        assertThat(draft.pickupCity).isEqualTo("Curitiba")
        assertThat(draft.pickupState).isEqualTo("PR")
        assertThat(draft.contactText).isEqualTo("Falar com João")
        // P-14: a frase de retirada também vem das preferências.
        assertThat(draft.pickupPhrase).isEqualTo(AdPickupPhrase.AGREED_LOCATION)
    }

    @Test
    public fun `conteudo usa primeira foto da selecao e limita a seis`(): Unit {
        val exemplar = AdAvailableExemplar(
            exemplarId = "e1",
            internalCode = "HW-0001",
            modelName = "Fusca",
            manufacturerName = "Hot Wheels",
            scale = "1:64",
            photos = (1..8).map { AdPhotoRef("p$it", "images/p$it.jpg", isPrimary = it == 1) },
        )
        val ad = AdvertisementRules.buildAdvertisement(
            draft = individual().copy(priceInput = "100,00"),
            id = "ad-1",
            createdAt = Instant.parse("2026-12-26T12:00:00Z"),
        )
        val content = AdvertisementRules.buildContent(
            ad = ad,
            exemplars = mapOf("e1" to exemplar),
            photoLoader = { it.toByteArray() },
            generatedAt = Instant.parse("2026-12-26T13:00:00Z"),
        )
        assertThat(content.items.single().photoBytes).isEqualTo("images/p1.jpg".toByteArray())
    }

    @Test
    public fun `disponibilidade reconferida lista ids ausentes na ordem do rascunho`(): Unit {
        val draft = batch(batchPrice = "200,00").copy(
            items = listOf(
                AdDraftItem(exemplarId = "e1"),
                AdDraftItem(exemplarId = "e2", sortOrder = 1),
                AdDraftItem(exemplarId = "e3", sortOrder = 2),
            ),
        )
        assertThat(AdvertisementRules.unavailableExemplarIds(draft, setOf("e1", "e2", "e3"))).isEmpty()
        assertThat(AdvertisementRules.unavailableExemplarIds(draft, setOf("e1", "e3")))
            .containsExactly("e2")
        assertThat(AdvertisementRules.unavailableExemplarIds(draft, setOf("e2")))
            .containsExactly("e1", "e3").inOrder()
        assertThat(AdvertisementRules.unavailableExemplarIds(draft, emptySet()))
            .containsExactly("e1", "e2", "e3").inOrder()
    }

    @Test
    public fun `remover indisponiveis preserva os demais e renumera a ordem`(): Unit {
        val draft = batch(unitPrice = "50,00").copy(
            items = listOf(
                AdDraftItem(exemplarId = "e1", photoId = "p1", unitPriceInput = "10,00", sortOrder = 0),
                AdDraftItem(exemplarId = "e2", photoId = "p2", unitPriceInput = "20,00", sortOrder = 1),
                AdDraftItem(exemplarId = "e3", photoId = "p3", unitPriceInput = "30,00", sortOrder = 2),
            ),
        )
        val kept = AdvertisementRules.withoutUnavailableItems(draft, listOf("e2"))
        assertThat(kept.items.map { it.exemplarId }).containsExactly("e1", "e3").inOrder()
        assertThat(kept.items.map { it.unitPriceInput }).containsExactly("10,00", "30,00").inOrder()
        assertThat(kept.items.map { it.photoId }).containsExactly("p1", "p3").inOrder()
        assertThat(kept.items.map { it.sortOrder }).containsExactly(0, 1).inOrder()
        assertThat(kept.batchPriceInput).isEqualTo(draft.batchPriceInput)

        val none = AdvertisementRules.withoutUnavailableItems(draft, listOf("e1", "e2", "e3"))
        assertThat(none.items).isEmpty()
    }

    private fun br.com.diecastcollector.domain.model.AdItemContent.printableFields(): List<String> =
        listOf(
            exemplarId,
            modelName,
            manufacturerName,
            scale,
            photoBytes?.decodeToString().orEmpty(),
        )
}
