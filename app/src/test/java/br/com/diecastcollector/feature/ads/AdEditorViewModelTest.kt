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
    ): AdAvailableExemplar = AdAvailableExemplar(
        exemplarId = id,
        internalCode = "HW-0001",
        modelName = "Camaro",
        manufacturerName = "Hot Wheels",
        scale = "1:64",
        photos = photos,
        availability = availability,
    )

    private fun viewModel(vararg args: Pair<String, Any?>): AdEditorViewModel =
        AdEditorViewModel(
            savedStateHandle = SavedStateHandle(mapOf(*args)),
            repository = repository,
            renderer = renderer,
            clock = clock,
            context = context,
        )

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
        assertThat(vm.state.value.message?.resId).isEqualTo(R.string.ad_error_step)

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
        var available: List<AdAvailableExemplar> = emptyList()
        var preferences: AdPreferences = AdPreferences()
        var saved: Advertisement? = null

        fun reset(vararg exemplars: AdAvailableExemplar) {
            savedDrafts.clear()
            ads.value = emptyList()
            saved = null
            preferences = AdPreferences()
            available = exemplars.toList()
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
            available.firstOrNull { it.exemplarId == exemplarId }
        override suspend fun save(draft: AdDraft, existing: Advertisement?): DomainResult<Advertisement> {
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
            val current = ads.value.firstOrNull { it.id == id }
                ?: return Result.failure(IllegalStateException("não encontrado"))
            val updated = current.copy(status = status, rowVersion = current.rowVersion + 1)
            ads.value = ads.value.map { if (it.id == id) updated else it }
            return Result.success(updated)
        }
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
                val exemplar = available.firstOrNull { it.exemplarId == item.exemplarId }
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
