package br.com.diecastcollector.feature.receipts

import android.content.Context
import androidx.lifecycle.SavedStateHandle
import androidx.test.platform.app.InstrumentationRegistry
import br.com.diecastcollector.data.receipt.ReceiptPdfPngRenderer
import br.com.diecastcollector.data.storage.ReceiptFileStore
import br.com.diecastcollector.domain.error.DomainError
import br.com.diecastcollector.domain.model.ReceiptFormat
import br.com.diecastcollector.domain.model.ReceiptIdentity
import br.com.diecastcollector.domain.model.ReceiptLogo
import br.com.diecastcollector.domain.model.ReceiptOptions
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** T058 — opções, identidade, estado salvo e duplo toque na pré-visualização (SPEC 040, US4). */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
public class ReceiptOptionsViewModelTest {

    private lateinit var context: Context
    private lateinit var fileStore: ReceiptFileStore
    private lateinit var renderer: ReceiptPdfPngRenderer
    private lateinit var repository: FakeReceiptRepository

    @Before
    public fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        context = InstrumentationRegistry.getInstrumentation().targetContext
        fileStore = ReceiptFileStore(context)
        renderer = ReceiptPdfPngRenderer(fileStore)
        repository = FakeReceiptRepository()
    }

    @After
    public fun tearDown() {
        fileStore.deleteAll()
        Dispatchers.resetMain()
    }

    private fun viewModel(handle: SavedStateHandle = SavedStateHandle(mapOf("negotiationId" to "n1"))) =
        ReceiptPreviewViewModel(handle, repository, renderer, fileStore, context)

    private suspend fun waitUntil(timeoutMs: Long = 4_000, condition: () -> Boolean) {
        val deadline = System.currentTimeMillis() + timeoutMs
        while (!condition() && System.currentTimeMillis() < deadline) {
            Thread.sleep(25)
        }
        assertThat(condition()).isTrue()
    }

    @Test
    public fun `carrega previa somente leitura com opcoes padrao`(): Unit = runTest {
        val vm = viewModel()
        waitUntil { vm.state.value.ready }

        val state = vm.state.value
        assertThat(state.eligible).isTrue()
        assertThat(state.hasReceipt).isFalse()
        assertThat(state.legacy).isTrue()
        assertThat(state.document?.legacyNotice).isNotNull()
        assertThat(state.options.includeParticipants).isFalse()
        assertThat(state.previewFiles).isNotEmpty()
        assertThat(repository.emitRequests).isEmpty()
    }

    @Test
    public fun `alterar formato e opcoes atualiza estado e saved state`(): Unit = runTest {
        val handle = SavedStateHandle(mapOf("negotiationId" to "n1"))
        val vm = viewModel(handle)
        waitUntil { vm.state.value.ready }

        vm.onFormatChange(ReceiptFormat.PNG)
        vm.onOptionsChange(ReceiptOptions(includeParticipants = true, includeValues = false))
        vm.onIdentityChange(ReceiptIdentity(displayName = "João"))

        assertThat(vm.state.value.format).isEqualTo(ReceiptFormat.PNG)
        assertThat(vm.state.value.options.includeParticipants).isTrue()
        assertThat(vm.state.value.options.includeValues).isFalse()
        assertThat(handle.get<String>("receipt.format")).isEqualTo("PNG")
        assertThat(handle.get<Boolean>("receipt.option.participants")).isTrue()
        assertThat(handle.get<Boolean>("receipt.option.values")).isFalse()
        assertThat(handle.get<String>("receipt.identity.displayName")).isEqualTo("João")

        // Recriação do ViewModel restaura os mesmos valores do SavedStateHandle.
        val recreated = viewModel(handle)
        assertThat(recreated.state.value.format).isEqualTo(ReceiptFormat.PNG)
        assertThat(recreated.state.value.options.includeParticipants).isTrue()
        assertThat(recreated.state.value.identity.displayName).isEqualTo("João")
    }

    @Test
    public fun `formato de impressao direta nao e aceito como preferencia`(): Unit = runTest {
        val vm = viewModel()
        waitUntil { vm.state.value.ready }
        vm.onFormatChange(ReceiptFormat.PRINT)
        assertThat(vm.state.value.format).isEqualTo(ReceiptFormat.PDF)
    }

    @Test
    public fun `logotipo invalido mostra erro e nao quebra a previa`(): Unit = runTest {
        val vm = viewModel()
        waitUntil { vm.state.value.ready }
        val invalid = ReceiptLogo(ByteArray(256 * 1024 + 1), "image/gif", 900, 900)

        vm.onLogoSelected(invalid)

        assertThat(vm.state.value.error).isNotNull()
        assertThat(vm.state.value.logo).isNull()
        assertThat(vm.state.value.ready).isTrue()
    }

    @Test
    public fun `duplo toque em salvar emite apenas uma revisao`(): Unit = runTest {
        val vm = viewModel()
        waitUntil { vm.state.value.ready }
        vm.onFormatChange(ReceiptFormat.PNG)
        Thread.sleep(400)
        val gate = kotlinx.coroutines.CompletableDeferred<Unit>()
        repository.retainEmit = gate

        vm.onAction(ReceiptAction.SAVE)
        vm.onAction(ReceiptAction.SAVE)
        vm.onAction(ReceiptAction.SHARE)

        assertThat(vm.state.value.working).isTrue()
        assertThat(repository.emitRequests).hasSize(1)
        assertThat(repository.emitRequests.single().format).isEqualTo(ReceiptFormat.PNG)
        gate.complete(Unit)
        waitUntil { !vm.state.value.working }
        assertThat(vm.state.value.hasReceipt).isTrue()
        assertThat(vm.state.value.revisionNumber).isEqualTo(1)
        assertThat(vm.state.value.feedback).isNotNull()
    }

    @Test
    public fun `imprimir emite com formato PRINT`(): Unit = runTest {
        val vm = viewModel()
        waitUntil { vm.state.value.ready }
        repository.retainEmit = kotlinx.coroutines.CompletableDeferred()
        vm.onAction(ReceiptAction.PRINT)
        assertThat(repository.emitRequests.single().format).isEqualTo(ReceiptFormat.PRINT)
    }

    @Test
    public fun `cancelar seletor do pdf mantem comprovante e revisao sem erro`(): Unit = runTest {
        val vm = viewModel()
        waitUntil { vm.state.value.ready }
        vm.onFormatChange(ReceiptFormat.PDF)
        Thread.sleep(400)
        val events = mutableListOf<ReceiptDeliveryEvent>()
        val collector = backgroundScope.launch(UnconfinedTestDispatcher()) {
            vm.events.collect { events += it }
        }
        vm.onAction(ReceiptAction.SAVE)
        waitUntil { events.any { it is ReceiptDeliveryEvent.LaunchPdfSave } }

        val launch = events.filterIsInstance<ReceiptDeliveryEvent.LaunchPdfSave>().single()
        assertThat(launch.suggestedName).endsWith(".pdf")
        assertThat(vm.state.value.working).isTrue()
        assertThat(vm.state.value.hasReceipt).isTrue()
        assertThat(vm.state.value.revisionNumber).isEqualTo(1)
        assertThat(repository.emitRequests).hasSize(1)

        vm.onPdfDestinationSelected(null)

        assertThat(vm.state.value.working).isFalse()
        assertThat(vm.state.value.hasReceipt).isTrue()
        assertThat(vm.state.value.revisionNumber).isEqualTo(1)
        assertThat(vm.state.value.error).isNull()
        assertThat(vm.state.value.feedback).isNotNull()
        assertThat(repository.emitRequests).hasSize(1)
        collector.cancel()
    }

    @Test
    public fun `permissao negada no android 8 a 9 mostra mensagem e libera nova tentativa`(): Unit = runTest {
        val vm = viewModel()
        waitUntil { vm.state.value.ready }

        vm.onPngPermissionDenied()

        assertThat(vm.state.value.working).isFalse()
        assertThat(vm.state.value.error).isNotNull()
        assertThat(vm.state.value.error!!.resId)
            .isEqualTo(br.com.diecastcollector.R.string.receipt_error_permission)
        assertThat(repository.emitRequests).isEmpty()
        vm.onAction(ReceiptAction.SHARE)
        waitUntil { repository.emitRequests.isNotEmpty() }
    }

    @Test
    public fun `falha ao emitir libera nova tentativa com mensagem`(): Unit = runTest {
        val vm = viewModel()
        waitUntil { vm.state.value.ready }
        repository.emitFailure = DomainError.Blocked("Esta negociação ainda não foi concluída.")

        vm.onAction(ReceiptAction.SAVE)
        waitUntil { !vm.state.value.working }

        assertThat(vm.state.value.error).isNotNull()
        assertThat(vm.state.value.hasReceipt).isFalse()

        repository.emitFailure = null
        vm.onAction(ReceiptAction.SAVE)
        waitUntil { vm.state.value.feedback != null }
        assertThat(repository.emitRequests).hasSize(2)
        assertThat(vm.state.value.hasReceipt).isTrue()
    }
}
