package br.com.diecastcollector.feature.receipts

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.lifecycle.SavedStateHandle
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import br.com.diecastcollector.data.receipt.ReceiptPdfPngRenderer
import br.com.diecastcollector.data.storage.ReceiptFileStore
import br.com.diecastcollector.domain.model.NegotiationType
import br.com.diecastcollector.domain.model.ReceiptBlock
import br.com.diecastcollector.ui.theme.DiecastTheme
import com.google.common.truth.Truth.assertThat
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** T039 — troca: oferta, pré-visualização com entregues/recebidas e valor informado. */
@RunWith(AndroidJUnit4::class)
public class ReceiptTradeFlowTest {

    @get:Rule
    public val compose = createComposeRule()

    private lateinit var context: android.content.Context
    private lateinit var fileStore: ReceiptFileStore
    private lateinit var repository: InstrumentedReceiptRepository
    private lateinit var renderer: ReceiptPdfPngRenderer

    @Before
    public fun setUp() {
        context = InstrumentationRegistry.getInstrumentation().targetContext
        fileStore = ReceiptFileStore(context)
        repository = InstrumentedReceiptRepository(negotiateType = NegotiationType.TRADE)
        renderer = ReceiptPdfPngRenderer(fileStore)
    }

    @After
    public fun tearDown() {
        fileStore.deleteAll()
    }

    private fun viewModel() = ReceiptPreviewViewModel(
        SavedStateHandle(mapOf("negotiationId" to "n-trade")),
        repository,
        renderer,
        fileStore,
        context,
    )

    @Test
    fun ofertaDeTrocaAceitarAbrePreviaSemEmitir() {
        var emit = 0
        var decline = 0
        compose.setContent {
            DiecastTheme { ReceiptOfferDialog(onEmit = { emit++ }, onDecline = { decline++ }) }
        }
        compose.onNodeWithText("Emitir comprovante").performClick()
        compose.onNodeWithText("Concluir sem comprovante").performClick()
        assertThat(emit).isEqualTo(1)
        assertThat(decline).isEqualTo(1)
    }

    @Test
    fun previaDeTrocaTemSecoesDeEntreguesERecebidasSemPagamento() {
        val vm = viewModel()
        compose.setContent {
            DiecastTheme { ReceiptPreviewScreen(onBack = {}, viewModel = vm) }
        }
        compose.waitUntil(8_000) { vm.state.value.ready }

        val document = vm.state.value.document!!
        assertThat(document.subtitle).isEqualTo("Troca de miniaturas")
        val headings = document.blocks.filterIsInstance<ReceiptBlock.Heading>().map { it.text }
        assertThat(headings).containsAtLeast("Miniaturas entregues", "Miniaturas recebidas")
        val summary = vm.accessibleSummary()
        assertThat(summary).doesNotContain("pago")
        assertThat(summary).doesNotContain("PIX")
        assertThat(repository.emitRequests).isEmpty()
    }
}
