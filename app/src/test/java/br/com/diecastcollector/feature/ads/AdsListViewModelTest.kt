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
    public fun `reservar muda direto e encerrar direto e bloqueado pelo caminho legado`(): Unit = runBlocking {
        repository.ads.value = listOf(ad())
        val vm = viewModel()
        val current = withTimeout(5_000) { vm.state.first { it.ads.isNotEmpty() } }.ads.single()

        vm.onRequestStatus(current, AdvertisementStatus.RESERVED)
        val reserved = withTimeout(5_000) { vm.state.first { it.ads.single().status == AdvertisementStatus.RESERVED } }

        // P-001: a UI não pode fechar anúncio por updateStatus; só por Encerrar anúncio.
        vm.onRequestStatus(reserved.ads.single(), AdvertisementStatus.CLOSED)
        val blocked = withTimeout(5_000) { vm.state.first { it.message != null } }
        assertThat(blocked.message?.resId).isEqualTo(R.string.ads_close_use_action)
        assertThat(blocked.ads.single().status).isEqualTo(AdvertisementStatus.RESERVED)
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

    // ---- SPEC 039: encerramento, bloqueios e histórico ----

    @Test
    public fun `desisti de vender grava so o anuncio e mostra sucesso`(): Unit = runBlocking {
        repository.ads.value = listOf(ad())
        val vm = viewModel()
        val current = withTimeout(5_000) { vm.state.first { it.ads.isNotEmpty() } }.ads.single()

        vm.onCloseAd(current, br.com.diecastcollector.domain.model.AdClosureReason.GAVE_UP)
        val state = withTimeout(5_000) { vm.state.first { it.message != null } }

        assertThat(repository.closed.size).isEqualTo(1)
        assertThat(repository.closed.single().first).isEqualTo("ad-1")
        assertThat(state.message?.resId).isEqualTo(R.string.ads_close_withdrawn_success)
        assertThat(state.ads.single().status).isEqualTo(AdvertisementStatus.WITHDRAWN)
    }

    @Test
    public fun `outro motivo valida descricao vazia e longa`(): Unit = runBlocking {
        repository.ads.value = listOf(ad())
        val vm = viewModel()
        val current = withTimeout(5_000) { vm.state.first { it.ads.isNotEmpty() } }.ads.single()

        vm.onCloseAd(current, br.com.diecastcollector.domain.model.AdClosureReason.OTHER, "  ")
        val empty = withTimeout(5_000) { vm.state.first { it.message != null } }
        assertThat(empty.message?.resId).isEqualTo(R.string.ads_close_description_required)
        assertThat(repository.closed).isEmpty()

        vm.onMessageShown()
        vm.onCloseAd(current, br.com.diecastcollector.domain.model.AdClosureReason.OTHER, "x".repeat(201))
        val tooLong = withTimeout(5_000) { vm.state.first { it.message != null } }
        assertThat(tooLong.message?.resId).isEqualTo(R.string.ads_close_description_too_long)
        assertThat(repository.closed).isEmpty()

        vm.onMessageShown()
        vm.onCloseAd(current, br.com.diecastcollector.domain.model.AdClosureReason.OTHER, "Guardei")
        val ok = withTimeout(5_000) { vm.state.first { it.message != null } }
        assertThat(ok.message?.resId).isEqualTo(R.string.ads_close_withdrawn_success)
        assertThat(repository.closed.single().second).isEqualTo("Guardei")
    }

    @Test
    public fun `compartilhar valida exemplares e bloqueia encerrado`(): Unit = runBlocking {
        repository.ads.value = listOf(ad(status = AdvertisementStatus.CLOSED))
        val vm = viewModel()
        val current = withTimeout(5_000) { vm.state.first { it.ads.isNotEmpty() } }.ads.single()

        vm.onShare(current)
        val closedState = withTimeout(5_000) { vm.state.first { it.message != null } }
        assertThat(closedState.message?.resId).isEqualTo(R.string.ads_share_blocked_closed)
        assertThat(closedState.shareEvent).isNull()

        repository.ads.value = listOf(ad())
        val active = withTimeout(5_000) {
            vm.state.first { it.ads.single().status == AdvertisementStatus.AVAILABLE }
        }.ads.single()
        repository.validateShareFailure = br.com.diecastcollector.domain.error.DomainError.Validation(
            "Não é possível compartilhar: o exemplar HW-1 está fora do acervo.",
            tag = br.com.diecastcollector.domain.error.ValidationTag.AD_SHARE_BLOCKED_NOT_OWNED,
            detail = "HW-1",
        )
        vm.onMessageShown()
        vm.onShare(active)
        val blocked = withTimeout(5_000) { vm.state.first { it.message != null } }
        // P-004/P-007: classificação por código tipado e mensagem com o exemplar ofensor.
        assertThat(blocked.message?.resId)
            .isEqualTo(R.string.ads_share_blocked_out_of_collection_code)
        assertThat(blocked.message?.args).containsExactly("HW-1")
        assertThat(blocked.shareEvent).isNull()
    }

    @Test
    public fun `reativar bloqueado mostra impedimento e nao altera`(): Unit = runBlocking {
        repository.ads.value = listOf(ad(status = AdvertisementStatus.WITHDRAWN))
        repository.updateStatusFailure = br.com.diecastcollector.domain.error.DomainError.Validation(
            "Não é possível reativar: o exemplar HW-1 está fora do acervo.",
            tag = br.com.diecastcollector.domain.error.ValidationTag.AD_REACTIVATE_BLOCKED_NOT_OWNED,
            detail = "HW-1",
        )
        val vm = viewModel()
        val current = withTimeout(5_000) { vm.state.first { it.ads.isNotEmpty() } }.ads.single()

        vm.onRequestStatus(current, AdvertisementStatus.AVAILABLE)
        val state = withTimeout(5_000) { vm.state.first { it.message != null } }

        assertThat(state.message?.resId)
            .isEqualTo(R.string.ads_reactivate_blocked_not_owned_code)
        assertThat(state.message?.args).containsExactly("HW-1")
        assertThat(state.ads.single().status).isEqualTo(AdvertisementStatus.WITHDRAWN)
    }

    @Test
    public fun `lote carrega itens e bloqueia sem exemplar owned`(): Unit = runBlocking {
        repository.ads.value = listOf(
            Advertisement(
                id = "lote-1",
                kind = AdvertisementKind.BATCH,
                status = AdvertisementStatus.AVAILABLE,
                template = AdsTemplate.BATCH,
                format = AdsFormat.VERTICAL,
                priceMode = AdPriceMode.FIXED,
                paymentMethods = setOf(br.com.diecastcollector.domain.model.AdPaymentMethod.PIX),
                items = listOf(
                    AdvertisementItem(exemplarId = "e1", unitPrice = br.com.diecastcollector.domain.model.MoneyCents(1_000)),
                    AdvertisementItem(exemplarId = "e2", unitPrice = br.com.diecastcollector.domain.model.MoneyCents(1_000)),
                ),
                createdAt = java.time.Instant.parse("2026-12-26T12:00:00Z"),
                updatedAt = java.time.Instant.parse("2026-12-26T12:00:00Z"),
            ),
        )
        repository.targets = listOf(
            br.com.diecastcollector.domain.model.AdClosureTarget(
                exemplarId = "e1",
                internalCode = "HW-1",
                modelName = "Camaro",
                status = br.com.diecastcollector.domain.model.ExemplarStatus.OWNED,
            ),
            br.com.diecastcollector.domain.model.AdClosureTarget(
                exemplarId = "e2",
                internalCode = "HW-2",
                modelName = "Fusca",
                status = br.com.diecastcollector.domain.model.ExemplarStatus.SOLD,
            ),
        )
        val vm = viewModel()
        val current = withTimeout(5_000) { vm.state.first { it.ads.isNotEmpty() } }.ads.single()

        vm.onLoadCloseTargets(current)
        val loaded = withTimeout(5_000) { vm.state.first { it.closeTargetsAdId == "lote-1" } }
        assertThat(loaded.closeTargets.map { it.exemplarId }).containsExactly("e1", "e2").inOrder()
        assertThat(loaded.closeTargets.map { it.selectable }).containsExactly(true, false).inOrder()

        vm.onCloseTargetsConsumed()
        repository.targetsFailure = br.com.diecastcollector.domain.error.DomainError.Validation(
            "Nenhum exemplar do lote está disponível no acervo.",
            tag = br.com.diecastcollector.domain.error.ValidationTag.AD_CLOSE_BATCH_EMPTY,
        )
        vm.onLoadCloseTargets(current)
        val blocked = withTimeout(5_000) { vm.state.first { it.message != null } }
        assertThat(blocked.message?.resId).isEqualTo(R.string.ads_close_batch_empty)
        assertThat(blocked.closeTargets).isEmpty()
    }

    @Test
    public fun `historico carrega encerramentos do anuncio`(): Unit = runBlocking {
        repository.ads.value = listOf(ad(status = AdvertisementStatus.CLOSED))
        repository.closures = listOf(
            br.com.diecastcollector.domain.model.AdvertisementClosure(
                id = "c1",
                adId = "ad-1",
                reason = br.com.diecastcollector.domain.model.AdClosureReason.SOLD,
                closedAt = java.time.Instant.parse("2026-12-26T12:00:00Z"),
                negotiationId = "n1",
            ),
        )
        val vm = viewModel()
        val current = withTimeout(5_000) { vm.state.first { it.ads.isNotEmpty() } }.ads.single()

        vm.onLoadClosures(current)
        val state = withTimeout(5_000) { vm.state.first { it.closures["ad-1"] != null } }

        assertThat(state.closures["ad-1"]).hasSize(1)
        assertThat(state.closures["ad-1"]!!.single().reason)
            .isEqualTo(br.com.diecastcollector.domain.model.AdClosureReason.SOLD)
    }

    @Test
    public fun `toques repetidos em encerrar gravam uma vez`(): Unit = runBlocking {
        repository.ads.value = listOf(ad())
        val vm = viewModel()
        val current = withTimeout(5_000) { vm.state.first { it.ads.isNotEmpty() } }.ads.single()

        vm.onCloseAd(current, br.com.diecastcollector.domain.model.AdClosureReason.GAVE_UP)
        vm.onCloseAd(current, br.com.diecastcollector.domain.model.AdClosureReason.GAVE_UP)
        withTimeout(5_000) { vm.state.first { it.message != null } }

        assertThat(repository.closed).hasSize(1)
    }

    private class FakeRepository : AdvertisementRepository {
        val ads = MutableStateFlow<List<Advertisement>>(emptyList())
        var exemplar: AdAvailableExemplar? = null
        val closed = mutableListOf<Triple<String, String?, Long>>()
        var validateShareFailure: Throwable? = null
        var updateStatusFailure: Throwable? = null
        var targets: List<br.com.diecastcollector.domain.model.AdClosureTarget> = emptyList()
        var targetsFailure: Throwable? = null
        var closures: List<br.com.diecastcollector.domain.model.AdvertisementClosure> = emptyList()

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
            updateStatusFailure?.let { return Result.failure(it) }
            val current = ads.value.firstOrNull { it.id == id }
                ?: return Result.failure(IllegalStateException("não encontrado"))
            if (current.rowVersion != expectedRowVersion) {
                return Result.failure(IllegalStateException("versão"))
            }
            val updated = current.copy(status = status, rowVersion = current.rowVersion + 1)
            ads.value = ads.value.map { if (it.id == id) updated else it }
            return Result.success(updated)
        }
        override suspend fun closeAd(
            adId: String,
            reason: br.com.diecastcollector.domain.model.AdClosureReason,
            description: String?,
            expectedRowVersion: Long,
        ): DomainResult<Advertisement> {
            if (reason == br.com.diecastcollector.domain.model.AdClosureReason.OTHER) {
                if (description.isNullOrBlank()) {
                    return Result.failure(
                        br.com.diecastcollector.domain.error.DomainError.Validation(
                            "Informe a descrição do motivo.",
                            tag = br.com.diecastcollector.domain.error.ValidationTag.AD_CLOSE_DESCRIPTION_REQUIRED,
                        ),
                    )
                }
                if (description.length > 200) {
                    return Result.failure(
                        br.com.diecastcollector.domain.error.DomainError.Validation(
                            "A descrição deve ter até 200 caracteres.",
                            tag = br.com.diecastcollector.domain.error.ValidationTag.AD_CLOSE_DESCRIPTION_TOO_LONG,
                        ),
                    )
                }
            }
            val current = ads.value.firstOrNull { it.id == adId }
                ?: return Result.failure(IllegalStateException("não encontrado"))
            if (current.status != AdvertisementStatus.AVAILABLE &&
                current.status != AdvertisementStatus.RESERVED
            ) {
                return Result.failure(IllegalStateException("já encerrado"))
            }
            closed += Triple(adId, description, expectedRowVersion)
            val updated = current.copy(
                status = AdvertisementStatus.WITHDRAWN,
                rowVersion = current.rowVersion + 1,
                closureReason = reason,
                closureDescription = description,
                closedAt = java.time.Instant.parse("2026-12-26T12:00:00Z"),
            )
            ads.value = ads.value.map { if (it.id == adId) updated else it }
            return Result.success(updated)
        }

        override suspend fun closuresFor(
            adId: String,
        ): List<br.com.diecastcollector.domain.model.AdvertisementClosure> = closures

        override suspend fun validateShare(adId: String): DomainResult<Unit> {
            validateShareFailure?.let { return Result.failure(it) }
            return when (ads.value.firstOrNull { it.id == adId }?.status) {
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
            targetsFailure?.let { Result.failure(it) } ?: Result.success(targets)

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
