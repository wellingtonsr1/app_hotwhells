package br.com.diecastcollector.feature.ads

import android.content.Context
import androidx.lifecycle.SavedStateHandle
import br.com.diecastcollector.R
import br.com.diecastcollector.data.ads.AdsRenderer
import br.com.diecastcollector.domain.error.DomainResult
import br.com.diecastcollector.domain.model.AdAvailableExemplar
import br.com.diecastcollector.domain.model.AdDraft
import br.com.diecastcollector.domain.model.AdDraftItem
import br.com.diecastcollector.domain.model.AdPaymentMethod
import br.com.diecastcollector.domain.model.AdPickupPhrase
import br.com.diecastcollector.domain.model.AdPreferences
import br.com.diecastcollector.domain.model.AdPriceMode
import br.com.diecastcollector.domain.model.AdValidationError
import br.com.diecastcollector.domain.model.AdsFormat
import br.com.diecastcollector.domain.model.AdsTemplate
import br.com.diecastcollector.domain.model.Advertisement
import br.com.diecastcollector.domain.model.AdvertisementContent
import br.com.diecastcollector.domain.model.AdvertisementKind
import br.com.diecastcollector.domain.model.AdvertisementStatus
import br.com.diecastcollector.domain.model.AdItemContent
import br.com.diecastcollector.domain.model.AdPhotoRef
import br.com.diecastcollector.domain.model.DuplicateAvailability
import br.com.diecastcollector.domain.model.MoneyCents
import br.com.diecastcollector.domain.repository.AdvertisementRepository
import br.com.diecastcollector.domain.usecase.AdvertisementRules
import br.com.diecastcollector.navigation.RouteArgs
import br.com.diecastcollector.ui.UiMessage
import com.google.common.truth.Truth.assertThat
import java.io.File
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/** Editor do anúncio (spec 038, US1–US4/US6): gravação só em Salvar/Compartilhar. */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28])
public class AdEditorViewModelTest {

    private val dispatcher = Dispatchers.Unconfined
    private val context: Context = RuntimeEnvironment.getApplication()
    private val clock: Clock = Clock.fixed(Instant.parse("2026-12-26T12:00:00Z"), ZoneOffset.UTC)
    private val repository = FakeAdvertisementRepository()
    private val renderer = FakeAdsRenderer()
    private val adsDir: File get() = File(context.cacheDir, "anuncios")

    @Before
    public fun setUp() {
        Dispatchers.setMain(dispatcher)
        adsDir.deleteRecursively()
        repository.reset(exemplar())
    }

    @After
    public fun tearDown() {
        adsDir.deleteRecursively()
        Dispatchers.resetMain()
    }

    private fun exemplar(
        id: String = EXEMPLAR_ID,
        photos: List<AdPhotoRef> = listOf(AdPhotoRef("p1", "images/e1/p1.jpg", isPrimary = true)),
        availability: DuplicateAvailability? = DuplicateAvailability.BOTH,
        modelName: String = "Camaro",
    ): AdAvailableExemplar = AdAvailableExemplar(
        exemplarId = id,
        internalCode = "HW-0001",
        modelName = modelName,
        manufacturerName = "Hot Wheels",
        scale = "1:64",
        photos = photos,
        availability = availability,
    )

    private fun viewModel(vararg args: Pair<String, Any?>): AdEditorViewModel =
        viewModelWithHandle(SavedStateHandle(mapOf(*args)))

    private fun viewModelWithHandle(handle: SavedStateHandle): AdEditorViewModel =
        AdEditorViewModel(
            savedStateHandle = handle,
            repository = repository,
            renderer = renderer,
            clock = clock,
            context = context,
        )

    @Test
    public fun `rascunho e etapa sobrevivem a recriacao da tela`(): Unit = runBlocking {
        val handle = SavedStateHandle(mapOf(RouteArgs.EXEMPLAR_ID to EXEMPLAR_ID))
        val vm = viewModelWithHandle(handle)
        withTimeout(5_000) { vm.state.first { !it.loading } }
        vm.updateDraft { draft ->
            draft.copy(
                priceInput = "680,00",
                priceMode = AdPriceMode.NEGOTIABLE,
                paymentMethods = setOf(AdPaymentMethod.PIX),
                format = AdsFormat.SQUARE,
            )
        }
        vm.setStep(1)
        vm.setStep(2)

        // Nova instância com o mesmo SavedStateHandle simula recriação/process death.
        val restored = viewModelWithHandle(handle)
        val state = withTimeout(5_000) {
            restored.state.first { !it.loading && it.draft.priceInput == "680,00" }
        }
        assertThat(state.step).isEqualTo(2)
        assertThat(state.draft.priceMode).isEqualTo(AdPriceMode.NEGOTIABLE)
        assertThat(state.draft.format).isEqualTo(AdsFormat.SQUARE)
        assertThat(state.draft.paymentMethods).containsExactly(AdPaymentMethod.PIX)
        assertThat(state.draft.items.map { it.exemplarId }).containsExactly(EXEMPLAR_ID)
        assertThat(state.dirty).isTrue()
    }

    @Test
    public fun `alteracoes marcadas como pendentes e limpas ao salvar`(): Unit = runBlocking {
        val vm = viewModel(RouteArgs.EXEMPLAR_ID to EXEMPLAR_ID)
        withTimeout(5_000) { vm.state.first { !it.loading } }
        assertThat(vm.state.value.dirty).isFalse()

        vm.updateDraft { draft ->
            draft.copy(
                priceInput = "120,00",
                priceMode = AdPriceMode.FIXED,
                paymentMethods = setOf(AdPaymentMethod.PIX),
            )
        }
        assertThat(vm.state.value.dirty).isTrue()

        vm.onSave()
        val saved = withTimeout(5_000) { vm.state.first { it.saved } }
        assertThat(saved.dirty).isFalse()
    }

    @Test
    public fun `abrir exemplar disponivel aplica preferencias e nao salva nada`(): Unit = runBlocking {
        repository.preferences = AdPreferences(
            paymentMethods = setOf(AdPaymentMethod.PIX),
            contact = "Falar com João",
        )
        val vm = viewModel(RouteArgs.EXEMPLAR_ID to EXEMPLAR_ID)
        val state = withTimeout(5_000) { vm.state.first { !it.loading } }

        assertThat(state.unavailable).isFalse()
        assertThat(state.kind).isEqualTo(AdvertisementKind.INDIVIDUAL)
        assertThat(state.draft.paymentMethods).containsExactly(AdPaymentMethod.PIX)
        assertThat(state.draft.contactText).isEqualTo("Falar com João")
        assertThat(repository.savedDrafts).isEmpty()
    }

    @Test
    public fun `exemplar indisponivel fica marcado como indisponivel`(): Unit = runBlocking {
        repository.reset(exemplar(availability = DuplicateAvailability.UNAVAILABLE))
        repository.available = emptyList()
        val vm = viewModel(RouteArgs.EXEMPLAR_ID to EXEMPLAR_ID)
        val state = withTimeout(5_000) { vm.state.first { !it.loading } }
        assertThat(state.unavailable).isTrue()
        assertThat(repository.savedDrafts).isEmpty()
    }

    @Test
    public fun `anuncio individual aberto sem exemplar deixa escolher um disponivel`(): Unit = runBlocking {
        repository.reset(exemplar())
        val vm = viewModel(RouteArgs.KIND to AdvertisementKind.INDIVIDUAL.name)
        val initial = withTimeout(5_000) { vm.state.first { !it.loading } }
        assertThat(initial.exemplar).isNull()
        assertThat(initial.availableExemplars.map { it.exemplarId }).containsExactly(EXEMPLAR_ID)

        vm.selectExemplar(EXEMPLAR_ID)
        val state = vm.state.value
        assertThat(state.exemplar?.exemplarId).isEqualTo(EXEMPLAR_ID)
        assertThat(state.draft.items.map { it.exemplarId }).containsExactly(EXEMPLAR_ID)
        assertThat(state.unavailable).isFalse()
    }

    @Test
    public fun `sem foto liga o aviso e pode ser reconhecido`(): Unit = runBlocking {
        repository.reset(exemplar(photos = emptyList()))
        val vm = viewModel(RouteArgs.EXEMPLAR_ID to EXEMPLAR_ID)
        val state = withTimeout(5_000) { vm.state.first { !it.loading } }
        assertThat(state.noPhotoWarning).isTrue()
        vm.acknowledgeNoPhoto()
        assertThat(vm.state.first { !it.noPhotoWarning }.noPhotoWarning).isFalse()
    }

    @Test
    public fun `avancar etapa exige campos obrigatorios`(): Unit = runBlocking {
        val vm = viewModel(RouteArgs.EXEMPLAR_ID to EXEMPLAR_ID)
        withTimeout(5_000) { vm.state.first { !it.loading } }

        vm.nextStep()
        assertThat(vm.state.value.step).isEqualTo(1)

        // Etapa 2 (preço e pagamento) exige preço e ao menos uma forma de pagamento.
        vm.nextStep()
        assertThat(vm.state.value.step).isEqualTo(1)
        // P-10: erros da etapa aparecem junto aos campos, sem Snackbar sobre os botões.
        assertThat(vm.state.value.validationShown).isTrue()
        assertThat(vm.state.value.stepErrors).contains(AdValidationError.PRICE_REQUIRED)
        assertThat(vm.state.value.message).isNull()

        vm.updateDraft { draft ->
            draft.copy(
                priceInput = "120,00",
                priceMode = AdPriceMode.FIXED,
                paymentMethods = setOf(AdPaymentMethod.PIX),
            )
        }
        vm.nextStep()
        assertThat(vm.state.value.step).isEqualTo(2)
    }

    @Test
    public fun `anuncio so de troca avanca e salva sem preco`(): Unit = runBlocking {
        repository.reset(exemplar(availability = DuplicateAvailability.TRADE))
        val vm = viewModel(RouteArgs.EXEMPLAR_ID to EXEMPLAR_ID)
        withTimeout(5_000) { vm.state.first { !it.loading } }
        assertThat(AdvertisementRules.isTradeOnly(vm.state.value.draft)).isTrue()
        assertThat(AdvertisementRules.requiresPrice(vm.state.value.draft)).isFalse()

        // Sem preço, sem condição do preço e sem forma de pagamento.
        vm.nextStep()
        vm.nextStep()
        assertThat(vm.state.value.step).isEqualTo(2)
        assertThat(vm.state.value.errors).doesNotContain(AdValidationError.PRICE_REQUIRED)
        assertThat(vm.state.value.errors).doesNotContain(AdValidationError.PRICE_MODE_REQUIRED)
        assertThat(vm.state.value.errors).doesNotContain(AdValidationError.PAYMENT_REQUIRED)

        vm.onSave()
        val saved = withTimeout(5_000) { vm.state.first { it.saved || it.error != null } }
        assertThat(saved.error).isNull()
        assertThat(saved.existing?.items?.single()?.unitPrice).isNull()
        assertThat(saved.existing?.priceMode).isNull()
        assertThat(saved.existing?.paymentMethods).isEmpty()
    }

    @Test
    public fun `trocar disponibilidade para troca pura atualiza a regra de preco`(): Unit = runBlocking {
        repository.reset(exemplar(availability = DuplicateAvailability.BOTH))
        val vm = viewModel(RouteArgs.EXEMPLAR_ID to EXEMPLAR_ID)
        withTimeout(5_000) { vm.state.first { !it.loading } }
        assertThat(AdvertisementRules.requiresPrice(vm.state.value.draft)).isTrue()

        repository.catalog = listOf(exemplar(availability = DuplicateAvailability.TRADE))
        repository.setAvailable(setOf(EXEMPLAR_ID))
        val updated = withTimeout(5_000) {
            vm.state.first {
                it.draft.items.singleOrNull()?.availability == DuplicateAvailability.TRADE
            }
        }
        assertThat(AdvertisementRules.isTradeOnly(updated.draft)).isTrue()
        assertThat(updated.errors).doesNotContain(AdValidationError.PRICE_REQUIRED)
        assertThat(updated.errors).doesNotContain(AdValidationError.PRICE_MODE_REQUIRED)
    }

    @Test
    public fun `salvar so acontece no clique e grava anuncio e imagem`(): Unit = runBlocking {
        val vm = viewModel(RouteArgs.EXEMPLAR_ID to EXEMPLAR_ID)
        withTimeout(5_000) { vm.state.first { !it.loading } }
        assertThat(repository.savedDrafts).isEmpty()

        vm.updateDraft { draft ->
            draft.copy(
                priceInput = "120,00",
                priceMode = AdPriceMode.FIXED,
                paymentMethods = setOf(AdPaymentMethod.PIX),
                template = AdsTemplate.PREMIUM,
                format = AdsFormat.SQUARE,
            )
        }
        withTimeout(5_000) { vm.state.first { it.previewBytes != null } }
        assertThat(repository.savedDrafts).isEmpty()

        vm.onSave()
        val saved = withTimeout(5_000) { vm.state.first { it.saved || it.error != null } }
        assertThat(saved.error).isNull()

        assertThat(repository.savedDrafts).hasSize(1)
        assertThat(repository.savedDrafts.single().template).isEqualTo(AdsTemplate.PREMIUM)
        assertThat(repository.savedDrafts.single().format).isEqualTo(AdsFormat.SQUARE)
        assertThat(saved.message?.resId).isEqualTo(R.string.ad_saved)
        assertThat(saved.adId).isNotNull()
        assertThat(saved.existing?.status).isEqualTo(AdvertisementStatus.AVAILABLE)
    }

    @Test
    public fun `trocar entre os nove modelos preserva os dados e nao salva`(): Unit = runBlocking {
        val vm = viewModel(RouteArgs.EXEMPLAR_ID to EXEMPLAR_ID)
        withTimeout(5_000) { vm.state.first { !it.loading } }
        vm.updateDraft { draft ->
            draft.copy(
                priceInput = "120,00",
                priceMode = AdPriceMode.FIXED,
                paymentMethods = setOf(AdPaymentMethod.PIX),
                promoText = "Oferta",
                format = AdsFormat.SQUARE,
            )
        }
        withTimeout(5_000) { vm.state.first { it.previewBytes != null } }
        val templates = AdvertisementRules.availableTemplates(AdvertisementKind.INDIVIDUAL)
        assertThat(templates).hasSize(9)
        templates.forEach { template ->
            vm.updateDraft { it.copy(template = template) }
            val state = withTimeout(5_000) {
                vm.state.first { it.draft.template == template }
            }
            assertThat(state.draft.priceInput).isEqualTo("120,00")
            assertThat(state.draft.priceMode).isEqualTo(AdPriceMode.FIXED)
            assertThat(state.draft.paymentMethods).containsExactly(AdPaymentMethod.PIX)
            assertThat(state.draft.promoText).isEqualTo("Oferta")
            assertThat(state.draft.format).isEqualTo(AdsFormat.SQUARE)
            assertThat(state.draft.items).hasSize(1)
        }
        assertThat(repository.savedDrafts).isEmpty()
    }

    @Test
    public fun `compartilhar grava anuncio e cria arquivo no cache`(): Unit = runBlocking {
        val vm = viewModel(RouteArgs.EXEMPLAR_ID to EXEMPLAR_ID)
        withTimeout(5_000) { vm.state.first { !it.loading } }
        vm.updateDraft { draft ->
            draft.copy(
                priceInput = "120,00",
                priceMode = AdPriceMode.FIXED,
                paymentMethods = setOf(AdPaymentMethod.PIX),
            )
        }
        vm.onShare()
        val state = withTimeout(5_000) { vm.state.first { it.shareEvent != null } }

        assertThat(repository.savedDrafts).hasSize(1)
        val file = state.shareEvent!!.file
        assertThat(file.exists()).isTrue()
        assertThat(file.parentFile).isEqualTo(adsDir)
        assertThat(file.name).startsWith("anuncio-")
        assertThat(file.name).endsWith(".jpg")
    }

    @Test
    public fun `compartilhar revalida exemplares e bloqueia fora do acervo`(): Unit = runBlocking {
        val ad = AdvertisementRules.buildAdvertisement(
            draft = AdDraft(
                kind = AdvertisementKind.INDIVIDUAL,
                template = AdsTemplate.SPORT,
                format = AdsFormat.VERTICAL,
                priceInput = "120,00",
                priceMode = AdPriceMode.FIXED,
                paymentMethods = setOf(AdPaymentMethod.PIX),
                items = listOf(AdDraftItem(exemplarId = EXEMPLAR_ID)),
            ),
            id = "ad-out",
            createdAt = Instant.parse("2026-12-26T12:00:00Z"),
            status = AdvertisementStatus.AVAILABLE,
        )
        repository.saved = ad
        repository.validateShareFailure =
            br.com.diecastcollector.domain.error.DomainError.Validation(
                "Não é possível compartilhar: o exemplar HW-1 está fora do acervo.",
                tag = br.com.diecastcollector.domain.error.ValidationTag.AD_SHARE_BLOCKED_NOT_OWNED,
                detail = "HW-1",
            )
        val vm = viewModel(RouteArgs.AD_ID to ad.id)
        withTimeout(5_000) { vm.state.first { !it.loading } }

        vm.onShare()
        val state = withTimeout(5_000) { vm.state.first { it.message != null } }

        assertThat(state.message?.resId)
            .isEqualTo(R.string.ads_share_blocked_out_of_collection_code)
        assertThat(state.message?.args).containsExactly("HW-1")
        assertThat(state.shareEvent).isNull()
        assertThat(repository.savedDrafts).isEmpty()
    }

    @Test
    public fun `P-006 reativa anuncio encerrado pelo editor`(): Unit = runBlocking {
        val ad = AdvertisementRules.buildAdvertisement(
            draft = AdDraft(
                kind = AdvertisementKind.INDIVIDUAL,
                template = AdsTemplate.SPORT,
                format = AdsFormat.VERTICAL,
                priceInput = "120,00",
                priceMode = AdPriceMode.FIXED,
                paymentMethods = setOf(AdPaymentMethod.PIX),
                items = listOf(AdDraftItem(exemplarId = EXEMPLAR_ID)),
            ),
            id = "ad-closed",
            createdAt = Instant.parse("2026-12-26T12:00:00Z"),
            status = AdvertisementStatus.CLOSED,
        ).copy(closureReason = br.com.diecastcollector.domain.model.AdClosureReason.GAVE_UP)
        repository.saved = ad
        val vm = viewModel(RouteArgs.AD_ID to ad.id)
        withTimeout(5_000) { vm.state.first { !it.loading } }

        vm.onReactivate()
        val state = withTimeout(5_000) {
            vm.state.first { it.existing?.status == AdvertisementStatus.AVAILABLE }
        }

        assertThat(state.message?.resId).isEqualTo(R.string.ads_status_updated)
        assertThat(state.existing?.status).isEqualTo(AdvertisementStatus.AVAILABLE)
    }

    @Test
    public fun `anuncio encerrado nao compartilha pelo editor`(): Unit = runBlocking {
        val ad = AdvertisementRules.buildAdvertisement(
            draft = AdDraft(
                kind = AdvertisementKind.INDIVIDUAL,
                template = AdsTemplate.SPORT,
                format = AdsFormat.VERTICAL,
                priceInput = "120,00",
                priceMode = AdPriceMode.FIXED,
                paymentMethods = setOf(AdPaymentMethod.PIX),
                items = listOf(AdDraftItem(exemplarId = EXEMPLAR_ID)),
            ),
            id = "ad-closed",
            createdAt = Instant.parse("2026-12-26T12:00:00Z"),
            status = AdvertisementStatus.CLOSED,
        )
        repository.saved = ad
        val vm = viewModel(RouteArgs.AD_ID to ad.id)
        withTimeout(5_000) { vm.state.first { !it.loading } }

        vm.onShare()
        val state = withTimeout(5_000) { vm.state.first { it.message != null } }

        assertThat(state.message?.resId).isEqualTo(R.string.ads_share_blocked_closed)
        assertThat(state.shareEvent).isNull()
        assertThat(repository.savedDrafts).isEmpty()
    }

    @Test
    public fun `anuncio retirado nao compartilha pelo editor`(): Unit = runBlocking {
        val ad = AdvertisementRules.buildAdvertisement(
            draft = AdDraft(
                kind = AdvertisementKind.INDIVIDUAL,
                template = AdsTemplate.SPORT,
                format = AdsFormat.VERTICAL,
                priceInput = "120,00",
                priceMode = AdPriceMode.FIXED,
                paymentMethods = setOf(AdPaymentMethod.PIX),
                items = listOf(AdDraftItem(exemplarId = EXEMPLAR_ID)),
            ),
            id = "ad-withdrawn",
            createdAt = Instant.parse("2026-12-26T12:00:00Z"),
            status = AdvertisementStatus.WITHDRAWN,
        )
        repository.saved = ad
        val vm = viewModel(RouteArgs.AD_ID to ad.id)
        val loaded = withTimeout(5_000) { vm.state.first { !it.loading } }
        assertThat(loaded.existing?.status).isEqualTo(AdvertisementStatus.WITHDRAWN)

        vm.onShare()
        val state = withTimeout(5_000) { vm.state.first { it.message != null } }

        assertThat(state.message?.resId).isEqualTo(R.string.ads_withdrawn_block_text)
        assertThat(state.shareEvent).isNull()
        assertThat(repository.savedDrafts).isEmpty()
    }

    @Test
    public fun `rascunho invalido nao grava e mostra erro de validacao`(): Unit = runBlocking {
        val vm = viewModel(RouteArgs.EXEMPLAR_ID to EXEMPLAR_ID)
        withTimeout(5_000) { vm.state.first { !it.loading } }
        vm.onSave()
        val state = vm.state.value

        assertThat(repository.savedDrafts).isEmpty()
        assertThat(state.errors).contains(AdValidationError.PRICE_REQUIRED)
        assertThat(state.message?.resId).isEqualTo(R.string.ad_error_validation)
    }

    @Test
    public fun `falha ao renderizar guarda erro e tentar de novo repete`(): Unit = runBlocking {
        renderer.fail = true
        val vm = viewModel(RouteArgs.EXEMPLAR_ID to EXEMPLAR_ID)
        withTimeout(5_000) { vm.state.first { !it.loading } }
        vm.updateDraft { draft ->
            draft.copy(
                priceInput = "120,00",
                priceMode = AdPriceMode.FIXED,
                paymentMethods = setOf(AdPaymentMethod.PIX),
            )
        }
        vm.onShare()
        val failed = withTimeout(5_000) { vm.state.first { it.error != null } }
        assertThat(failed.error?.resId).isEqualTo(R.string.ad_error_render)
        assertThat(failed.shareEvent).isNull()

        renderer.fail = false
        vm.retry()
        val retried = withTimeout(5_000) { vm.state.first { it.shareEvent != null } }
        assertThat(retried.error).isNull()
    }

    @Test
    public fun `preferencias salvam dados atuais e limpam`(): Unit = runBlocking {
        val vm = viewModel(RouteArgs.EXEMPLAR_ID to EXEMPLAR_ID)
        withTimeout(5_000) { vm.state.first { !it.loading } }
        vm.updateDraft { draft ->
            draft.copy(
                paymentMethods = setOf(AdPaymentMethod.PIX, AdPaymentMethod.CASH),
                pickupEnabled = true,
                pickupPhrase = AdPickupPhrase.AGREED_LOCATION,
                pickupCity = "Curitiba",
                pickupState = "PR",
                contactEnabled = true,
                contactText = "Falar com João",
            )
        }
        vm.saveCurrentPreferences()
        withTimeout(5_000) {
            vm.state.first { it.message?.resId == R.string.ad_prefs_saved }
        }
        assertThat(repository.preferences.paymentMethods).containsExactly(
            AdPaymentMethod.PIX,
            AdPaymentMethod.CASH,
        )
        assertThat(repository.preferences.pickupCity).isEqualTo("Curitiba")
        assertThat(repository.preferences.contact).isEqualTo("Falar com João")
        // P-14: a frase de retirada também é persistida nas preferências.
        assertThat(repository.preferences.pickupPhrase).isEqualTo(AdPickupPhrase.AGREED_LOCATION)

        vm.clearPreferences()
        withTimeout(5_000) {
            vm.state.first { it.message?.resId == R.string.ad_prefs_cleared }
        }
        assertThat(repository.preferences.isEmpty).isTrue()
        assertThat(repository.savedDrafts).isEmpty()
    }

    @Test
    public fun `lote por ids carrega itens e usa modelo lote`(): Unit = runBlocking {
        repository.reset(exemplar(id = "e1"), exemplar(id = "e2"))
        val vm = viewModel(
            RouteArgs.KIND to AdvertisementKind.BATCH.name,
            RouteArgs.EXEMPLAR_IDS to "e1,e2",
        )
        val state = withTimeout(5_000) { vm.state.first { !it.loading } }

        assertThat(state.kind).isEqualTo(AdvertisementKind.BATCH)
        assertThat(state.draft.template).isEqualTo(AdsTemplate.BATCH)
        assertThat(state.draft.items.map { it.exemplarId }).containsExactly("e1", "e2").inOrder()
        assertThat(state.availableExemplars.map { it.exemplarId }).containsExactly("e1", "e2")
    }

    @Test
    public fun `lote exige ao menos dois exemplares`(): Unit = runBlocking {
        repository.reset(exemplar(id = "e1"))
        val vm = viewModel(
            RouteArgs.KIND to AdvertisementKind.BATCH.name,
            RouteArgs.EXEMPLAR_IDS to "e1",
        )
        val state = withTimeout(5_000) { vm.state.first { !it.loading } }
        assertThat(state.unavailable).isTrue()
    }

    // ---- P-27 / FR-004: disponibilidade reconferida na geração ----

    private fun fillIndividual(vm: AdEditorViewModel) {
        vm.updateDraft { draft ->
            draft.copy(
                priceInput = "120,00",
                priceMode = AdPriceMode.FIXED,
                paymentMethods = setOf(AdPaymentMethod.PIX),
            )
        }
    }

    private suspend fun openBatch(vararg ids: String): AdEditorViewModel {
        val vm = viewModel(
            RouteArgs.KIND to AdvertisementKind.BATCH.name,
            RouteArgs.EXEMPLAR_IDS to ids.joinToString(","),
        )
        withTimeout(5_000) { vm.state.first { !it.loading } }
        vm.updateDraft { draft ->
            draft.copy(
                batchPriceInput = "300,00",
                priceMode = AdPriceMode.FIXED,
                paymentMethods = setOf(AdPaymentMethod.PIX),
            )
        }
        return vm
    }

    private suspend fun awaitFinal(vm: AdEditorViewModel): AdEditorUiState =
        withTimeout(5_000) {
            vm.state.first { it.availabilityNotice != null || it.saved || it.error != null }
        }

    @Test
    public fun `T01 individual disponivel gera sem confirmacao extra`(): Unit = runBlocking {
        val vm = viewModel(RouteArgs.EXEMPLAR_ID to EXEMPLAR_ID)
        withTimeout(5_000) { vm.state.first { !it.loading } }
        fillIndividual(vm)
        vm.onSave()
        val state = awaitFinal(vm)

        assertThat(state.availabilityNotice).isNull()
        assertThat(state.saved).isTrue()
        assertThat(repository.savedDrafts).hasSize(1)
        assertThat(repository.savedDrafts.single().items.map { it.exemplarId })
            .containsExactly(EXEMPLAR_ID)
    }

    @Test
    public fun `T02 individual indisponivel impede a geracao e informa`(): Unit = runBlocking {
        val vm = viewModel(RouteArgs.EXEMPLAR_ID to EXEMPLAR_ID)
        withTimeout(5_000) { vm.state.first { !it.loading } }
        fillIndividual(vm)
        repository.setAvailable(emptySet())
        vm.onSave()
        val state = awaitFinal(vm)

        val notice = state.availabilityNotice
        assertThat(notice).isNotNull()
        assertThat(notice!!.kind).isEqualTo(AdvertisementKind.INDIVIDUAL)
        assertThat(notice.unavailableIds).containsExactly(EXEMPLAR_ID)
        assertThat(notice.unavailableNames).containsExactly("Camaro")
        assertThat(notice.canContinueWithout).isFalse()
        assertThat(state.saved).isFalse()
        assertThat(repository.savedDrafts).isEmpty()
        assertThat(repository.saved).isNull()

        vm.onAvailabilityReturnToSelection()
        val returned = vm.state.first { it.availabilityNotice == null }
        assertThat(returned.step).isEqualTo(0)
        assertThat(returned.draft.items.map { it.exemplarId }).containsExactly(EXEMPLAR_ID)
        assertThat(repository.savedDrafts).isEmpty()
    }

    @Test
    public fun `T03 lote com todos disponiveis gera normalmente`(): Unit = runBlocking {
        repository.reset(
            exemplar(id = "e1", modelName = "Camaro"),
            exemplar(id = "e2", modelName = "Fusca"),
            exemplar(id = "e3", modelName = "Gol"),
        )
        val vm = openBatch("e1", "e2", "e3")
        vm.onSave()
        val state = awaitFinal(vm)

        assertThat(state.availabilityNotice).isNull()
        assertThat(state.saved).isTrue()
        assertThat(repository.savedDrafts).hasSize(1)
        assertThat(repository.savedDrafts.single().items.map { it.exemplarId })
            .containsExactly("e1", "e2", "e3").inOrder()
    }

    @Test
    public fun `T04 lote com um indisponivel pede confirmacao e nao salva antes`(): Unit = runBlocking {
        repository.reset(
            exemplar(id = "e1", modelName = "Camaro"),
            exemplar(id = "e2", modelName = "Fusca"),
            exemplar(id = "e3", modelName = "Gol"),
        )
        val vm = openBatch("e1", "e2", "e3")
        repository.setAvailable(setOf("e1", "e3"))
        vm.onSave()
        val state = awaitFinal(vm)

        val notice = state.availabilityNotice
        assertThat(notice).isNotNull()
        assertThat(notice!!.unavailableIds).containsExactly("e2")
        assertThat(notice.unavailableNames).containsExactly("Fusca")
        assertThat(notice.canContinueWithout).isTrue()
        assertThat(notice.remainingItems).isEqualTo(2)
        assertThat(repository.savedDrafts).isEmpty()
        assertThat(state.saved).isFalse()
        // Rascunho intacto até a decisão do usuário.
        assertThat(state.draft.items.map { it.exemplarId })
            .containsExactly("e1", "e2", "e3").inOrder()
    }

    @Test
    public fun `T05 lote com varios indisponiveis informa todos`(): Unit = runBlocking {
        repository.reset(
            exemplar(id = "e1", modelName = "Camaro"),
            exemplar(id = "e2", modelName = "Fusca"),
            exemplar(id = "e3", modelName = "Gol"),
            exemplar(id = "e4", modelName = "Uno"),
        )
        val vm = openBatch("e1", "e2", "e3", "e4")
        repository.setAvailable(setOf("e1", "e3"))
        vm.onSave()
        val state = awaitFinal(vm)

        val notice = state.availabilityNotice
        assertThat(notice).isNotNull()
        assertThat(notice!!.unavailableIds).containsExactly("e2", "e4").inOrder()
        assertThat(notice.unavailableNames).containsExactly("Fusca", "Uno").inOrder()
        assertThat(notice.remainingItems).isEqualTo(2)
        assertThat(notice.canContinueWithout).isTrue()
        assertThat(repository.savedDrafts).isEmpty()
    }

    @Test
    public fun `T06 lote com menos de dois validos bloqueia`(): Unit = runBlocking {
        repository.reset(
            exemplar(id = "e1"),
            exemplar(id = "e2"),
            exemplar(id = "e3"),
        )
        val vm = openBatch("e1", "e2", "e3")
        repository.setAvailable(setOf("e1"))
        vm.onSave()
        val state = awaitFinal(vm)

        val notice = state.availabilityNotice
        assertThat(notice).isNotNull()
        assertThat(notice!!.remainingItems).isEqualTo(1)
        assertThat(notice.canContinueWithout).isFalse()
        assertThat(repository.savedDrafts).isEmpty()

        // Sem confirmação possível, continuar não gera nem persiste nada.
        vm.onAvailabilityContinue()
        assertThat(repository.savedDrafts).isEmpty()
        assertThat(vm.state.value.saved).isFalse()
    }

    @Test
    public fun `T07 lote com todos indisponiveis nao cria anuncio vazio`(): Unit = runBlocking {
        repository.reset(exemplar(id = "e1"), exemplar(id = "e2"))
        val vm = openBatch("e1", "e2")
        repository.setAvailable(emptySet())
        vm.onSave()
        val state = awaitFinal(vm)

        val notice = state.availabilityNotice
        assertThat(notice).isNotNull()
        assertThat(notice!!.unavailableIds).containsExactly("e1", "e2").inOrder()
        assertThat(notice.remainingItems).isEqualTo(0)
        assertThat(notice.canContinueWithout).isFalse()
        assertThat(repository.savedDrafts).isEmpty()
        assertThat(repository.saved).isNull()
        assertThat(state.draft.items).hasSize(2)

        vm.onAvailabilityReturnToSelection()
        assertThat(vm.state.first { it.availabilityNotice == null }.step).isEqualTo(0)
        assertThat(repository.savedDrafts).isEmpty()
    }

    @Test
    public fun `T08 cancelar a confirmacao volta a selecao e preserva o rascunho`(): Unit = runBlocking {
        repository.reset(exemplar(id = "e1"), exemplar(id = "e2"), exemplar(id = "e3"))
        val vm = openBatch("e1", "e2", "e3")
        repository.setAvailable(setOf("e1", "e3"))
        vm.onSave()
        assertThat(awaitFinal(vm).availabilityNotice).isNotNull()

        vm.onAvailabilityReturnToSelection()
        val state = vm.state.first { it.availabilityNotice == null }
        assertThat(state.step).isEqualTo(0)
        assertThat(state.draft.items.map { it.exemplarId })
            .containsExactly("e1", "e2", "e3").inOrder()
        assertThat(repository.savedDrafts).isEmpty()
        assertThat(state.saved).isFalse()
        assertThat(adsDir.listFiles().orEmpty()).isEmpty()
    }

    @Test
    public fun `T09 confirmar remove so os indisponiveis e gera com os validos`(): Unit = runBlocking {
        repository.reset(
            exemplar(id = "e1", modelName = "Camaro"),
            exemplar(id = "e2", modelName = "Fusca"),
            exemplar(id = "e3", modelName = "Gol"),
        )
        val vm = openBatch("e1", "e2", "e3")
        repository.setAvailable(setOf("e1", "e3"))
        vm.onSave()
        assertThat(awaitFinal(vm).availabilityNotice).isNotNull()

        vm.onAvailabilityContinue()
        val state = awaitFinal(vm)
        assertThat(state.availabilityNotice).isNull()
        assertThat(state.saved).isTrue()
        assertThat(repository.savedDrafts).hasSize(1)
        val savedItems = repository.savedDrafts.single().items
        assertThat(savedItems.map { it.exemplarId }).containsExactly("e1", "e3").inOrder()
        assertThat(savedItems.map { it.sortOrder }).containsExactly(0, 1).inOrder()
        assertThat(repository.saved!!.items.map { it.exemplarId })
            .containsExactly("e1", "e3").inOrder()
    }

    @Test
    public fun `T09b confirmar preserva o compartilhamento`(): Unit = runBlocking {
        repository.reset(exemplar(id = "e1"), exemplar(id = "e2"), exemplar(id = "e3"))
        val vm = openBatch("e1", "e2", "e3")
        repository.setAvailable(setOf("e1", "e3"))
        vm.onShare()
        assertThat(awaitFinal(vm).availabilityNotice).isNotNull()

        vm.onAvailabilityContinue()
        val state = withTimeout(5_000) { vm.state.first { it.shareEvent != null || it.error != null } }
        assertThat(state.error).isNull()
        assertThat(state.shareEvent).isNotNull()
        assertThat(state.shareEvent!!.file.exists()).isTrue()
        assertThat(repository.savedDrafts.single().items.map { it.exemplarId })
            .containsExactly("e1", "e3").inOrder()
    }

    @Test
    public fun `T10 alteracao apos a previa impede a geracao`(): Unit = runBlocking {
        val vm = viewModel(RouteArgs.EXEMPLAR_ID to EXEMPLAR_ID)
        withTimeout(5_000) { vm.state.first { !it.loading } }
        fillIndividual(vm)
        withTimeout(5_000) { vm.state.first { it.previewBytes != null } }
        assertThat(repository.savedDrafts).isEmpty()

        repository.setAvailable(emptySet())
        vm.onShare()
        val state = awaitFinal(vm)

        assertThat(state.availabilityNotice).isNotNull()
        assertThat(state.availabilityNotice!!.unavailableIds).containsExactly(EXEMPLAR_ID)
        assertThat(state.shareEvent).isNull()
        assertThat(repository.savedDrafts).isEmpty()
    }

    @Test
    public fun `T11 confirmacao preserva precos, fotos e ordem dos demais`(): Unit = runBlocking {
        repository.reset(
            exemplar(id = "e1", modelName = "Camaro"),
            exemplar(id = "e2", modelName = "Fusca"),
            exemplar(id = "e3", modelName = "Gol"),
            exemplar(id = "e4", modelName = "Uno"),
        )
        val vm = openBatch("e1", "e2", "e3", "e4")
        vm.updateDraft { draft ->
            draft.copy(
                items = draft.items.mapIndexed { index, item ->
                    item.copy(unitPriceInput = "${10 + index},00")
                },
            )
        }
        repository.setAvailable(setOf("e1", "e3"))
        vm.onSave()
        assertThat(awaitFinal(vm).availabilityNotice).isNotNull()

        vm.onAvailabilityContinue()
        val state = awaitFinal(vm)
        assertThat(state.saved).isTrue()
        val items = repository.savedDrafts.single().items
        assertThat(items.map { it.exemplarId }).containsExactly("e1", "e3").inOrder()
        assertThat(items.map { it.unitPriceInput }).containsExactly("10,00", "12,00").inOrder()
        assertThat(items.map { it.photoId }).containsExactly("p1", "p1").inOrder()
        assertThat(items.map { it.sortOrder }).containsExactly(0, 1).inOrder()
    }

    @Test
    public fun `T12 nenhum anuncio invalido fica persistido`(): Unit = runBlocking {
        val individual = viewModel(RouteArgs.EXEMPLAR_ID to EXEMPLAR_ID)
        withTimeout(5_000) { individual.state.first { !it.loading } }
        fillIndividual(individual)
        repository.setAvailable(emptySet())
        individual.onShare()
        assertThat(awaitFinal(individual).availabilityNotice).isNotNull()
        assertThat(repository.savedDrafts).isEmpty()
        assertThat(repository.saved).isNull()
        assertThat(individual.state.value.shareEvent).isNull()
        assertThat(adsDir.listFiles().orEmpty()).isEmpty()
    }

    @Test
    public fun `T13 acervo e disponibilidade nao mudam com a revalidacao`(): Unit = runBlocking {
        repository.reset(
            exemplar(id = "e1", modelName = "Camaro"),
            exemplar(id = "e2", modelName = "Fusca"),
            exemplar(id = "e3", modelName = "Gol"),
        )
        val vm = openBatch("e1", "e2", "e3")
        repository.setAvailable(setOf("e1", "e3"))
        vm.onSave()
        assertThat(awaitFinal(vm).availabilityNotice).isNotNull()

        vm.onAvailabilityContinue()
        awaitFinal(vm)

        // O app não altera o acervo: todos os exemplares continuam cadastrados.
        assertThat(repository.catalog.map { it.exemplarId })
            .containsExactly("e1", "e2", "e3").inOrder()
        // E a disponibilidade atual (alterada por fora) permanece como estava.
        assertThat(repository.available.map { it.exemplarId })
            .containsExactly("e1", "e3").inOrder()
    }

    @Test
    public fun `T14 nova tentativa apos a disponibilidade voltar gera o anuncio`(): Unit = runBlocking {
        val vm = viewModel(RouteArgs.EXEMPLAR_ID to EXEMPLAR_ID)
        withTimeout(5_000) { vm.state.first { !it.loading } }
        fillIndividual(vm)
        repository.setAvailable(emptySet())
        vm.onSave()
        assertThat(awaitFinal(vm).availabilityNotice).isNotNull()
        assertThat(repository.savedDrafts).isEmpty()

        vm.onAvailabilityReturnToSelection()
        vm.state.first { it.availabilityNotice == null }
        repository.setAvailable(setOf(EXEMPLAR_ID))
        vm.onSave()
        val state = awaitFinal(vm)

        assertThat(state.availabilityNotice).isNull()
        assertThat(state.saved).isTrue()
        assertThat(repository.savedDrafts).hasSize(1)
        assertThat(repository.savedDrafts.single().items.map { it.exemplarId })
            .containsExactly(EXEMPLAR_ID)
    }

    @Test
    public fun `B04 falha ao salvar guarda erro, preserva dados e tentar de novo repete`(): Unit = runBlocking {
        val vm = viewModel(RouteArgs.EXEMPLAR_ID to EXEMPLAR_ID)
        withTimeout(5_000) { vm.state.first { !it.loading } }
        fillIndividual(vm)
        repository.failNextSave = true
        vm.onSave()
        val failed = withTimeout(5_000) { vm.state.first { it.error != null || it.saved } }

        assertThat(failed.saved).isFalse()
        assertThat(failed.error?.resId).isEqualTo(R.string.ad_error_render)
        assertThat(failed.busy).isFalse()
        assertThat(repository.savedDrafts).isEmpty()
        assertThat(repository.saved).isNull()
        // Rascunho e etapa permanecem para nova tentativa.
        assertThat(failed.draft.priceInput).isEqualTo("120,00")
        assertThat(failed.draft.items.map { it.exemplarId }).containsExactly(EXEMPLAR_ID)

        vm.retry()
        val retried = withTimeout(5_000) { vm.state.first { it.saved || it.error != null } }
        assertThat(retried.error).isNull()
        assertThat(retried.saved).isTrue()
        assertThat(repository.savedDrafts).hasSize(1)
        assertThat(retried.message?.resId).isEqualTo(R.string.ad_saved)
    }

    // ---- Navegação Wizard: salvar, compartilhar, descartar e voltar ----

    private suspend fun advanceToPreview(vm: AdEditorViewModel) {
        withTimeout(5_000) { vm.state.first { !it.loading } }
        fillIndividual(vm)
        vm.setStep(1)
        vm.setStep(2)
        vm.setStep(3)
        assertThat(vm.state.value.step).isEqualTo(3)
    }

    @Test
    public fun `salvar com sucesso sinaliza retorno a origem com confirmacao`(): Unit = runBlocking {
        val vm = viewModel(RouteArgs.EXEMPLAR_ID to EXEMPLAR_ID)
        advanceToPreview(vm)

        vm.onSave()
        val state = withTimeout(5_000) { vm.state.first { it.finished || it.error != null } }

        assertThat(state.error).isNull()
        assertThat(state.saved).isTrue()
        assertThat(state.finished).isTrue()
        assertThat(state.message?.resId).isEqualTo(R.string.ad_saved)
        assertThat(state.draft.priceInput).isEqualTo("120,00")
        assertThat(repository.savedDrafts).hasSize(1)
    }

    @Test
    public fun `falha ao salvar permanece na etapa 4 e preserva os dados`(): Unit = runBlocking {
        val vm = viewModel(RouteArgs.EXEMPLAR_ID to EXEMPLAR_ID)
        advanceToPreview(vm)
        repository.failNextSave = true

        vm.onSave()
        val state = withTimeout(5_000) { vm.state.first { it.error != null || it.finished } }

        assertThat(state.saved).isFalse()
        assertThat(state.finished).isFalse()
        assertThat(state.step).isEqualTo(3)
        assertThat(state.error?.resId).isEqualTo(R.string.ad_error_render)
        assertThat(state.draft.priceInput).isEqualTo("120,00")
        assertThat(state.draft.items.map { it.exemplarId }).containsExactly(EXEMPLAR_ID)
        assertThat(repository.savedDrafts).isEmpty()
    }

    @Test
    public fun `toques repetidos em salvar gravam um unico anuncio`(): Unit = runBlocking {
        val vm = viewModel(RouteArgs.EXEMPLAR_ID to EXEMPLAR_ID)
        advanceToPreview(vm)

        vm.onSave()
        vm.onSave()
        val state = withTimeout(5_000) { vm.state.first { it.finished || it.error != null } }

        assertThat(state.error).isNull()
        assertThat(state.finished).isTrue()
        assertThat(repository.savedDrafts).hasSize(1)
    }

    @Test
    public fun `compartilhar mantem na etapa 4 sem sinalizar saida`(): Unit = runBlocking {
        val vm = viewModel(RouteArgs.EXEMPLAR_ID to EXEMPLAR_ID)
        advanceToPreview(vm)

        vm.onShare()
        val state = withTimeout(5_000) { vm.state.first { it.shareEvent != null || it.error != null } }

        assertThat(state.error).isNull()
        assertThat(state.shareEvent).isNotNull()
        assertThat(state.finished).isFalse()
        assertThat(state.step).isEqualTo(3)
        assertThat(state.draft.priceInput).isEqualTo("120,00")
        assertThat(repository.savedDrafts).hasSize(1)

        // Cancelar o seletor (evento consumido sem retorno) preserva a etapa e os dados.
        vm.onShareHandled()
        val afterCancel = vm.state.value
        assertThat(afterCancel.shareEvent).isNull()
        assertThat(afterCancel.finished).isFalse()
        assertThat(afterCancel.step).isEqualTo(3)
        assertThat(afterCancel.draft.priceInput).isEqualTo("120,00")
    }

    @Test
    public fun `falha ao compartilhar permanece na etapa 4 e permite nova tentativa`(): Unit = runBlocking {
        val vm = viewModel(RouteArgs.EXEMPLAR_ID to EXEMPLAR_ID)
        advanceToPreview(vm)
        renderer.fail = true

        vm.onShare()
        val failed = withTimeout(5_000) { vm.state.first { it.error != null || it.finished } }

        assertThat(failed.error?.resId).isEqualTo(R.string.ad_error_render)
        assertThat(failed.finished).isFalse()
        assertThat(failed.shareEvent).isNull()
        assertThat(failed.step).isEqualTo(3)
        assertThat(failed.draft.priceInput).isEqualTo("120,00")
        assertThat(repository.savedDrafts).hasSize(1)

        renderer.fail = false
        vm.retry()
        val retried = withTimeout(5_000) { vm.state.first { it.shareEvent != null || it.error != null } }
        assertThat(retried.error).isNull()
        assertThat(retried.finished).isFalse()
        assertThat(retried.step).isEqualTo(3)
    }

    @Test
    public fun `toques repetidos em compartilhar geram um unico evento`(): Unit = runBlocking {
        val vm = viewModel(RouteArgs.EXEMPLAR_ID to EXEMPLAR_ID)
        advanceToPreview(vm)

        vm.onShare()
        vm.onShare()
        val state = withTimeout(5_000) { vm.state.first { it.shareEvent != null || it.error != null } }

        assertThat(state.error).isNull()
        assertThat(state.shareEvent).isNotNull()
        assertThat(repository.savedDrafts).hasSize(1)
    }

    @Test
    public fun `descartar limpa o rascunho temporario sem alterar anuncio salvo`(): Unit = runBlocking {
        val ad = AdvertisementRules.buildAdvertisement(
            draft = AdDraft(
                kind = AdvertisementKind.INDIVIDUAL,
                template = AdsTemplate.SPORT,
                format = AdsFormat.VERTICAL,
                priceInput = "120,00",
                priceMode = AdPriceMode.FIXED,
                paymentMethods = setOf(AdPaymentMethod.PIX),
                items = listOf(AdDraftItem(exemplarId = EXEMPLAR_ID)),
            ),
            id = "ad-salvo",
            createdAt = Instant.parse("2026-12-26T12:00:00Z"),
        )
        repository.saved = ad
        val handle = SavedStateHandle(mapOf(RouteArgs.AD_ID to ad.id))
        val vm = viewModelWithHandle(handle)
        withTimeout(5_000) { vm.state.first { !it.loading && it.existing != null } }

        vm.updateDraft { draft -> draft.copy(promoText = "texto temporário") }
        vm.setStep(1)
        assertThat(vm.state.value.dirty).isTrue()

        vm.discardDraft()
        val state = vm.state.value

        assertThat(state.dirty).isFalse()
        assertThat(state.finished).isFalse()
        assertThat(state.saved).isFalse()
        assertThat(state.step).isEqualTo(0)
        assertThat(state.draft.promoText).isEmpty()
        assertThat(state.previewBytes).isNull()
        assertThat(handle.get<Any?>("draft")).isNull()
        assertThat(handle.get<Int>("step")).isNull()
        assertThat(repository.savedDrafts).isEmpty()
        assertThat(repository.saved?.id).isEqualTo(ad.id)
        assertThat(repository.saved?.promoText).isEqualTo(ad.promoText)
    }

    @Test
    public fun `descartar rascunho novo nao cria anuncio`(): Unit = runBlocking {
        val vm = viewModel(RouteArgs.EXEMPLAR_ID to EXEMPLAR_ID)
        advanceToPreview(vm)

        vm.discardDraft()

        assertThat(vm.state.value.dirty).isFalse()
        assertThat(vm.state.value.saved).isFalse()
        assertThat(vm.state.value.finished).isFalse()
        assertThat(repository.savedDrafts).isEmpty()
        assertThat(repository.saved).isNull()
    }

    @Test
    public fun `voltar e avancar preservam os dados entre etapas`(): Unit = runBlocking {
        val vm = viewModel(RouteArgs.EXEMPLAR_ID to EXEMPLAR_ID)
        withTimeout(5_000) { vm.state.first { !it.loading } }
        vm.updateDraft { draft ->
            draft.copy(
                priceInput = "120,00",
                priceMode = AdPriceMode.FIXED,
                paymentMethods = setOf(AdPaymentMethod.PIX),
                promoText = "Promoção",
            )
        }

        vm.nextStep()
        assertThat(vm.state.value.step).isEqualTo(1)
        vm.nextStep()
        assertThat(vm.state.value.step).isEqualTo(2)
        assertThat(vm.state.value.draft.priceInput).isEqualTo("120,00")
        assertThat(vm.state.value.draft.promoText).isEqualTo("Promoção")

        vm.backStep()
        assertThat(vm.state.value.step).isEqualTo(1)
        assertThat(vm.state.value.draft.priceInput).isEqualTo("120,00")
        assertThat(vm.state.value.draft.promoText).isEqualTo("Promoção")

        vm.backStep()
        assertThat(vm.state.value.step).isEqualTo(0)
        vm.backStep()
        assertThat(vm.state.value.step).isEqualTo(0)
        assertThat(vm.state.value.draft.priceInput).isEqualTo("120,00")
    }

    private companion object {
        const val EXEMPLAR_ID = "11111111-1111-1111-1111-111111111111"
    }

    private class FakeAdsRenderer : AdsRenderer {
        var fail: Boolean = false
        override fun render(
            content: AdvertisementContent,
            template: AdsTemplate,
            format: AdsFormat,
        ): ByteArray {
            if (fail) error("falha simulada")
            return byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0x01, 0x02, 0xFF.toByte(), 0xD9.toByte())
        }
    }

    private class FakeAdvertisementRepository : AdvertisementRepository {
        val savedDrafts = mutableListOf<AdDraft>()
        private val ads = MutableStateFlow<List<Advertisement>>(emptyList())
        private val availableFlow = MutableStateFlow<List<AdAvailableExemplar>>(emptyList())
        var catalog: List<AdAvailableExemplar> = emptyList()
        var available: List<AdAvailableExemplar> = emptyList()
        var preferences: AdPreferences = AdPreferences()
        var saved: Advertisement? = null
        var failNextSave: Boolean = false
        var validateShareFailure: Throwable? = null

        fun reset(vararg exemplars: AdAvailableExemplar) {
            savedDrafts.clear()
            ads.value = emptyList()
            saved = null
            failNextSave = false
            preferences = AdPreferences()
            catalog = exemplars.toList()
            available = exemplars.toList()
            availableFlow.value = available
        }

        /** Simula alteração de disponibilidade no acervo (oferta UNAVAILABLE): o exemplar sai da lista atual. */
        fun setAvailable(ids: Set<String>) {
            available = catalog.filter { it.exemplarId in ids }
            availableFlow.value = available
        }

        override fun observeAll(): Flow<List<Advertisement>> = ads
        override fun observeById(id: String): Flow<Advertisement?> = ads.map { list ->
            list.firstOrNull { it.id == id }
        }
        override suspend fun getById(id: String): Advertisement? = saved?.takeIf { it.id == id }
            ?: ads.value.firstOrNull { it.id == id }
        override fun observeAvailableExemplars(): Flow<List<AdAvailableExemplar>> = availableFlow
        override suspend fun getAvailableExemplars(ids: List<String>): List<AdAvailableExemplar> =
            available.filter { it.exemplarId in ids }
        override suspend fun getExemplar(exemplarId: String): AdAvailableExemplar? =
            catalog.firstOrNull { it.exemplarId == exemplarId }
                ?: available.firstOrNull { it.exemplarId == exemplarId }
        override suspend fun save(draft: AdDraft, existing: Advertisement?): DomainResult<Advertisement> {
            if (failNextSave) {
                failNextSave = false
                return Result.failure(IllegalStateException("falha simulada de gravação"))
            }
            savedDrafts += draft
            val now = Instant.parse("2026-12-26T12:00:00Z")
            val ad = AdvertisementRules.buildAdvertisement(
                draft = draft,
                id = existing?.id ?: "ad-1",
                createdAt = existing?.createdAt ?: now,
                updatedAt = now,
                status = existing?.status ?: AdvertisementStatus.AVAILABLE,
                rowVersion = existing?.rowVersion ?: 0L,
            )
            saved = ad
            ads.value = ads.value.filterNot { it.id == ad.id } + ad
            return Result.success(ad)
        }
        override suspend fun updateStatus(
            id: String,
            status: AdvertisementStatus,
            expectedRowVersion: Long,
        ): DomainResult<Advertisement> {
            val current = getById(id)
                ?: return Result.failure(IllegalStateException("não encontrado"))
            val updated = current.copy(status = status, rowVersion = current.rowVersion + 1)
            if (saved?.id == id) saved = updated
            ads.value = ads.value.map { if (it.id == id) updated else it }
            return Result.success(updated)
        }
        override suspend fun closeAd(
            adId: String,
            reason: br.com.diecastcollector.domain.model.AdClosureReason,
            description: String?,
            expectedRowVersion: Long,
        ): DomainResult<Advertisement> = Result.failure(IllegalStateException("não usado"))

        override suspend fun closuresFor(
            adId: String,
        ): List<br.com.diecastcollector.domain.model.AdvertisementClosure> = emptyList()

        override suspend fun validateShare(adId: String): DomainResult<Unit> {
            validateShareFailure?.let { return Result.failure(it) }
            val ad = getById(adId) ?: return Result.failure(
                br.com.diecastcollector.domain.error.DomainError.NotFound,
            )
            return when (ad.status) {
                AdvertisementStatus.WITHDRAWN -> Result.failure(
                    br.com.diecastcollector.domain.error.DomainError.Validation(
                        "Este anúncio está retirado de circulação. Reative antes de compartilhar.",
                        tag = br.com.diecastcollector.domain.error.ValidationTag.AD_SHARE_BLOCKED_WITHDRAWN,
                    ),
                )
                AdvertisementStatus.CLOSED -> Result.failure(
                    br.com.diecastcollector.domain.error.DomainError.Validation(
                        "Este anúncio está encerrado. Reative antes de compartilhar.",
                        tag = br.com.diecastcollector.domain.error.ValidationTag.AD_SHARE_BLOCKED_CLOSED,
                    ),
                )
                else -> Result.success(Unit)
            }
        }

        override suspend fun closureTargets(
            adId: String,
        ): DomainResult<List<br.com.diecastcollector.domain.model.AdClosureTarget>> =
            Result.success(emptyList())

        override suspend fun loadPreferences(): AdPreferences = preferences
        override suspend fun savePreferences(preferences: AdPreferences) {
            this.preferences = preferences
        }
        override suspend fun clearPreferences() {
            preferences = AdPreferences()
        }
        override suspend fun hasAdForExemplar(exemplarId: String): Boolean =
            ads.value.any { ad -> ad.items.any { it.exemplarId == exemplarId } }
        override suspend fun buildContent(ad: Advertisement): AdvertisementContent {
            val items = ad.items.sortedBy { it.sortOrder }.map { item ->
                val exemplar = catalog.firstOrNull { it.exemplarId == item.exemplarId }
                    ?: available.firstOrNull { it.exemplarId == item.exemplarId }
                AdItemContent(
                    exemplarId = item.exemplarId,
                    modelName = exemplar?.modelName ?: "Exemplar",
                    manufacturerName = exemplar?.manufacturerName ?: "",
                    scale = exemplar?.scale ?: "",
                    unitPrice = item.unitPrice,
                    quantity = item.quantity,
                )
            }
            return AdvertisementContent(
                kind = ad.kind,
                template = ad.template,
                format = ad.format,
                promoText = ad.promoText,
                priceMode = ad.priceMode,
                items = items,
                batchPrice = ad.batchPrice,
                paymentMethods = ad.paymentMethods.toList(),
                generatedAt = ad.updatedAt,
            )
        }
    }
}
