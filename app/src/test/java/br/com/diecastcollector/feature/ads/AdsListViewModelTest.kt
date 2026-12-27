package br.com.diecastcollector.feature.ads

import android.content.Context
import br.com.diecastcollector.R
import br.com.diecastcollector.data.ads.AdsRenderer
import br.com.diecastcollector.domain.error.DomainResult
import br.com.diecastcollector.domain.model.AdAvailableExemplar
import br.com.diecastcollector.domain.model.AdDraft
import br.com.diecastcollector.domain.model.AdPreferences
import br.com.diecastcollector.domain.model.AdPriceMode
import br.com.diecastcollector.domain.model.AdsFormat
import br.com.diecastcollector.domain.model.AdsTemplate
import br.com.diecastcollector.domain.model.Advertisement
import br.com.diecastcollector.domain.model.AdvertisementContent
import br.com.diecastcollector.domain.model.AdvertisementItem
import br.com.diecastcollector.domain.model.AdvertisementKind
import br.com.diecastcollector.domain.model.AdvertisementStatus
import br.com.diecastcollector.domain.repository.AdvertisementRepository
import br.com.diecastcollector.domain.usecase.AdvertisementRules
import com.google.common.truth.Truth.assertThat
import java.io.File
import java.time.Instant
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

/** Meus anúncios (spec 038, US5): estados, retirada sem compartilhar e lista local. */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
public class AdsListViewModelTest {

    private val dispatcher = Dispatchers.Unconfined
    private val context: Context = RuntimeEnvironment.getApplication()
    private val repository = FakeRepository()
    private val renderer = AdsRenderer { _, _, _ ->
        byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte(), 0xD9.toByte())
    }
    private val adsDir: File get() = File(context.cacheDir, "anuncios")

    @Before
    public fun setUp() {
        Dispatchers.setMain(dispatcher)
        adsDir.deleteRecursively()
    }

    @After
    public fun tearDown() {
        adsDir.deleteRecursively()
        Dispatchers.resetMain()
    }

    private fun viewModel(): AdsListViewModel =
        AdsListViewModel(repository = repository, renderer = renderer, context = context)

    private fun ad(
        id: String = "ad-1",
        status: AdvertisementStatus = AdvertisementStatus.AVAILABLE,
    ): Advertisement = Advertisement(
        id = id,
        kind = AdvertisementKind.INDIVIDUAL,
        status = status,
        template = AdsTemplate.SPORT,
        format = AdsFormat.VERTICAL,
        priceMode = AdPriceMode.FIXED,
        paymentMethods = setOf(br.com.diecastcollector.domain.model.AdPaymentMethod.PIX),
        items = listOf(
            AdvertisementItem(
                exemplarId = "e1",
                unitPrice = br.com.diecastcollector.domain.model.MoneyCents(12_000),
            ),
        ),
        createdAt = Instant.parse("2026-12-26T12:00:00Z"),
        updatedAt = Instant.parse("2026-12-26T12:00:00Z"),
    )

    @Test
    public fun `lista mostra anuncios salvos e titulo do exemplar`(): Unit = runBlocking {
        repository.ads.value = listOf(ad())
        repository.exemplar = AdAvailableExemplar(
            exemplarId = "e1",
            internalCode = "HW-0001",
            modelName = "Camaro",
            manufacturerName = "Hot Wheels",
            scale = "1:64",
        )
        val vm = viewModel()
        val state = withTimeout(5_000) { vm.state.first { it.titles.isNotEmpty() } }
        assertThat(state.loading).isFalse()
        assertThat(state.ads.map { it.id }).containsExactly("ad-1")
        assertThat(state.titles["ad-1"]).isEqualTo("Camaro")
    }

    @Test
    public fun `reservar muda direto e concluir pede confirmacao`(): Unit = runBlocking {
        repository.ads.value = listOf(ad())
        val vm = viewModel()
        val current = withTimeout(5_000) { vm.state.first { it.ads.isNotEmpty() } }.ads.single()

        vm.onRequestStatus(current, AdvertisementStatus.RESERVED)
        val reserved = withTimeout(5_000) { vm.state.first { it.ads.single().status == AdvertisementStatus.RESERVED } }
        assertThat(reserved.confirmClosed).isNull()

        vm.onRequestStatus(reserved.ads.single(), AdvertisementStatus.CLOSED)
        assertThat(vm.state.value.confirmClosed?.id).isEqualTo("ad-1")
        assertThat(vm.state.value.ads.single().status).isEqualTo(AdvertisementStatus.RESERVED)

        vm.onConfirmClosed()
        val closed = withTimeout(5_000) { vm.state.first { it.ads.single().status == AdvertisementStatus.CLOSED } }
        assertThat(closed.confirmClosed).isNull()
    }

    @Test
    public fun `retirado nao compartilha e orienta reativar`(): Unit = runBlocking {
        repository.ads.value = listOf(ad(status = AdvertisementStatus.WITHDRAWN))
        val vm = viewModel()
        val current = withTimeout(5_000) { vm.state.first { it.ads.isNotEmpty() } }.ads.single()

        vm.onShare(current)
        val state = withTimeout(5_000) { vm.state.first { it.message != null } }
        assertThat(state.message?.resId).isEqualTo(R.string.ads_withdrawn_block_text)
        assertThat(state.shareEvent).isNull()
        assertThat(adsDir.listFiles().orEmpty()).isEmpty()
    }

    @Test
    public fun `compartilhar gera cache e visualizar guarda previa`(): Unit = runBlocking {
        repository.ads.value = listOf(ad())
        val vm = viewModel()
        val current = withTimeout(5_000) { vm.state.first { it.ads.isNotEmpty() } }.ads.single()

        vm.onView(current)
        val viewed = withTimeout(5_000) { vm.state.first { it.previews.containsKey("ad-1") } }
        assertThat(viewed.previews["ad-1"]).isNotEmpty()

        vm.onShare(current)
        val shared = withTimeout(5_000) { vm.state.first { it.shareEvent != null } }
        val file = shared.shareEvent!!.file
        assertThat(file.exists()).isTrue()
        assertThat(file.parentFile).isEqualTo(adsDir)
    }

    @Test
    public fun `erro ao renderizar mostra mensagem`(): Unit = runBlocking {
        repository.ads.value = listOf(ad())
        val failing = AdsRenderer { _, _, _ -> error("falha") }
        val vm = AdsListViewModel(repository = repository, renderer = failing, context = context)
        val current = withTimeout(5_000) { vm.state.first { it.ads.isNotEmpty() } }.ads.single()
        vm.onShare(current)
        val state = withTimeout(5_000) { vm.state.first { it.message != null } }
        assertThat(state.message?.resId).isEqualTo(R.string.ad_error_render)
    }

    private class FakeRepository : AdvertisementRepository {
        val ads = MutableStateFlow<List<Advertisement>>(emptyList())
        var exemplar: AdAvailableExemplar? = null

        override fun observeAll(): Flow<List<Advertisement>> = ads
        override fun observeById(id: String): Flow<Advertisement?> =
            ads.map { list -> list.firstOrNull { it.id == id } }
        override suspend fun getById(id: String): Advertisement? =
            ads.value.firstOrNull { it.id == id }
        override fun observeAvailableExemplars(): Flow<List<AdAvailableExemplar>> =
            MutableStateFlow(emptyList())
        override suspend fun getAvailableExemplars(ids: List<String>): List<AdAvailableExemplar> =
            emptyList()
        override suspend fun getExemplar(exemplarId: String): AdAvailableExemplar? =
            exemplar?.takeIf { it.exemplarId == exemplarId }
        override suspend fun save(draft: AdDraft, existing: Advertisement?): DomainResult<Advertisement> =
            Result.failure(IllegalStateException("não usado"))
        override suspend fun updateStatus(
            id: String,
            status: AdvertisementStatus,
            expectedRowVersion: Long,
        ): DomainResult<Advertisement> {
            val current = ads.value.firstOrNull { it.id == id }
                ?: return Result.failure(IllegalStateException("não encontrado"))
            if (current.rowVersion != expectedRowVersion) {
                return Result.failure(IllegalStateException("versão"))
            }
            val updated = current.copy(status = status, rowVersion = current.rowVersion + 1)
            ads.value = ads.value.map { if (it.id == id) updated else it }
            return Result.success(updated)
        }
        override suspend fun loadPreferences(): AdPreferences = AdPreferences()
        override suspend fun savePreferences(preferences: AdPreferences) = Unit
        override suspend fun clearPreferences() = Unit
        override suspend fun hasAdForExemplar(exemplarId: String): Boolean = false
        override suspend fun buildContent(ad: Advertisement): AdvertisementContent {
            val dummy = AdvertisementRules.buildAdvertisement(
                draft = AdDraft(
                    kind = AdvertisementKind.INDIVIDUAL,
                    template = ad.template,
                    format = ad.format,
                    priceInput = "120,00",
                    priceMode = AdPriceMode.FIXED,
                    paymentMethods = setOf(br.com.diecastcollector.domain.model.AdPaymentMethod.PIX),
                    items = listOf(
                        br.com.diecastcollector.domain.model.AdDraftItem(exemplarId = "e1"),
                    ),
                ),
                id = ad.id,
                createdAt = ad.createdAt,
            )
            return AdvertisementContent(
                kind = dummy.kind,
                template = dummy.template,
                format = dummy.format,
                priceMode = dummy.priceMode,
                items = listOf(
                    br.com.diecastcollector.domain.model.AdItemContent(
                        exemplarId = "e1",
                        modelName = "Camaro",
                        manufacturerName = "Hot Wheels",
                        scale = "1:64",
                        unitPrice = br.com.diecastcollector.domain.model.MoneyCents(12_000),
                    ),
                ),
                paymentMethods = dummy.paymentMethods.toList(),
                generatedAt = dummy.updatedAt,
            )
        }
    }
}
