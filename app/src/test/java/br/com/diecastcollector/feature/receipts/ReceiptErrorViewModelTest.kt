package br.com.diecastcollector.feature.receipts

import android.content.Context
import androidx.lifecycle.SavedStateHandle
import androidx.test.platform.app.InstrumentationRegistry
import br.com.diecastcollector.data.receipt.ReceiptPdfPngRenderer
import br.com.diecastcollector.data.storage.ReceiptFileStore
import br.com.diecastcollector.domain.error.DomainError
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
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

/** T077 (interface) — estados de erro da pré-visualização, mensagens e nova tentativa. */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
public class ReceiptErrorViewModelTest {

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

    private fun viewModel() = ReceiptPreviewViewModel(
        SavedStateHandle(mapOf("negotiationId" to "n1")),
        repository,
        renderer,
        fileStore,
        context,
    )

    private suspend fun waitUntil(condition: () -> Boolean) {
        val deadline = System.currentTimeMillis() + 4_000
        while (!condition() && System.currentTimeMillis() < deadline) Thread.sleep(25)
        assertThat(condition()).isTrue()
    }

    @Test
    public fun `negociacao inelegivel bloqueia com mensagem e sem acoes`(): Unit = runTest {
        repository.previewFailure = DomainError.Blocked("Negociação cancelada não gera comprovante.")

        val vm = viewModel()
        waitUntil { !vm.state.value.loading }

        assertThat(vm.state.value.eligible).isFalse()
        assertThat(vm.state.value.ready).isFalse()
        assertThat(vm.state.value.blockedMessage).isNotNull()
        vm.onAction(ReceiptAction.SAVE)
        assertThat(repository.emitRequests).isEmpty()
    }

    @Test
    public fun `erro de geracao oferece tentar de novo`(): Unit = runTest {
        repository.previewFailure = DomainError.Storage("falha")

        val vm = viewModel()
        waitUntil { !vm.state.value.loading }
        assertThat(vm.state.value.ready).isFalse()
        assertThat(vm.state.value.error).isNotNull()
        assertThat(vm.state.value.eligible).isTrue()

        repository.previewFailure = null
        vm.onRetry()
        waitUntil { vm.state.value.ready }
        assertThat(vm.state.value.error).isNull()
        assertThat(repository.emitRequests).isEmpty()
    }

    @Test
    public fun `mensagem exibida e limpa pelo onMessageShown`(): Unit = runTest {
        val vm = viewModel()
        waitUntil { vm.state.value.ready }
        vm.onLogoSelected(br.com.diecastcollector.domain.model.ReceiptLogo(ByteArray(1), "image/gif", 1, 1))
        assertThat(vm.state.value.error).isNotNull()
        vm.onMessageShown()
        assertThat(vm.state.value.error).isNull()
    }
}
