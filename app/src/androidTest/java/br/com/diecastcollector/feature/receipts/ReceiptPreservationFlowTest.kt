package br.com.diecastcollector.feature.receipts

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.lifecycle.SavedStateHandle
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import br.com.diecastcollector.data.receipt.ReceiptPdfPngRenderer
import br.com.diecastcollector.data.storage.ReceiptFileStore
import br.com.diecastcollector.domain.error.DomainError
import br.com.diecastcollector.ui.theme.DiecastTheme
import com.google.common.truth.Truth.assertThat
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** T070 — aviso de legado e bloqueio por dados insuficientes sem botões de entrega. */
@RunWith(AndroidJUnit4::class)
public class ReceiptPreservationFlowTest {

    @get:Rule
    public val compose = createComposeRule()

    private lateinit var context: android.content.Context
    private lateinit var fileStore: ReceiptFileStore
    private lateinit var renderer: ReceiptPdfPngRenderer
    private lateinit var repository: InstrumentedReceiptRepository

    @Before
    public fun setUp() {
        context = InstrumentationRegistry.getInstrumentation().targetContext
        fileStore = ReceiptFileStore(context)
        renderer = ReceiptPdfPngRenderer(fileStore)
        repository = InstrumentedReceiptRepository()
    }

    @After
    public fun tearDown() {
        fileStore.deleteAll()
    }

    private fun viewModel() = ReceiptPreviewViewModel(
        SavedStateHandle(mapOf("negotiationId" to "n1")),
        repository,
        renderer,
        fileStore,
        context,
    )

    @Test
    fun previaDeLegadoMostraAvisoEMantemAcoesDisponiveis() {
        val vm = viewModel()
        compose.setContent {
            DiecastTheme { ReceiptPreviewScreen(onBack = {}, viewModel = vm) }
        }
        compose.waitUntil(8_000) { vm.state.value.ready }

        assertThat(vm.state.value.legacy).isTrue()
        compose.onNodeWithTag(ReceiptTags.LEGACY_NOTICE).assertExists()
        compose.onNodeWithTag(ReceiptTags.ACTION_SAVE).assertExists()
        assertThat(repository.emitRequests).isEmpty()
    }

    @Test
    fun dadosInsuficientesBloqueiamSemBotoesDeEntrega() {
        repository.previewFailure = DomainError.Blocked("Esta negociação não tem dados suficientes para um comprovante.")
        val vm = viewModel()
        compose.setContent {
            DiecastTheme { ReceiptPreviewScreen(onBack = {}, viewModel = vm) }
        }
        compose.waitUntil(8_000) { !vm.state.value.loading }

        assertThat(vm.state.value.eligible).isFalse()
        compose.onNodeWithText("Esta negociação não tem dados suficientes para um comprovante.").assertExists()
        compose.onNodeWithTag(ReceiptTags.ACTION_SAVE).assertDoesNotExist()
        compose.onNodeWithTag(ReceiptTags.ACTION_SHARE).assertDoesNotExist()
        compose.onNodeWithTag(ReceiptTags.ACTION_PRINT).assertDoesNotExist()
    }
}
