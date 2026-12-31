package br.com.diecastcollector.feature.receipts

import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.dp
import androidx.lifecycle.SavedStateHandle
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import br.com.diecastcollector.data.receipt.ReceiptPdfPngRenderer
import br.com.diecastcollector.data.storage.ReceiptFileStore
import br.com.diecastcollector.ui.theme.DiecastTheme
import com.google.common.truth.Truth.assertThat
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** T080 — rótulos, resumo textual acessível e alvos visíveis na pré-visualização. */
@RunWith(AndroidJUnit4::class)
public class ReceiptAccessibilityTest {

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

    @Test
    fun telaTemRotulosEDescricaoTextualDoDocumento() {
        val vm = ReceiptPreviewViewModel(
            SavedStateHandle(mapOf("negotiationId" to "n1")),
            repository, renderer, fileStore, context,
        )
        compose.setContent {
            DiecastTheme { ReceiptPreviewScreen(onBack = {}, viewModel = vm) }
        }
        compose.waitUntil(8_000) { vm.state.value.ready }

        compose.onNodeWithTag(ReceiptTags.ACTION_BACK).assertExists()
        compose.onNodeWithTag(ReceiptTags.ACTION_SAVE).assertExists()
        compose.onNodeWithTag(ReceiptTags.ACTION_SHARE).assertExists()
        compose.onNodeWithText("Fotos").assertExists()

        val summary = vm.accessibleSummary()
        assertThat(summary).contains("Comprovante particular de negociação")
        assertThat(summary).contains("CP-A1B2C3D4E5F6")
        assertThat(summary).contains("Não substitui documento fiscal")
    }

    @Test
    fun acoesDaPreviaTemAlvoDeToqueMinimoDe48Dp() {
        val vm = ReceiptPreviewViewModel(
            SavedStateHandle(mapOf("negotiationId" to "n1")),
            repository, renderer, fileStore, context,
        )
        compose.setContent {
            DiecastTheme { ReceiptPreviewScreen(onBack = {}, viewModel = vm) }
        }
        compose.waitUntil(8_000) { vm.state.value.ready }

        compose.onNodeWithTag(ReceiptTags.ACTION_SAVE).assertHeightIsAtLeast(48.dp)
        compose.onNodeWithTag(ReceiptTags.ACTION_SHARE).assertHeightIsAtLeast(48.dp)
        compose.onNodeWithTag(ReceiptTags.FORMAT_PDF).assertHeightIsAtLeast(48.dp)
        compose.onNodeWithTag(ReceiptTags.FORMAT_PNG).assertHeightIsAtLeast(48.dp)
        compose.onNodeWithTag(ReceiptTags.OPTION_PHOTOS).assertHeightIsAtLeast(48.dp)
    }

    @Test
    fun ofertaTemTituloEDuasAcoesRotuladas() {
        compose.setContent {
            DiecastTheme { ReceiptOfferDialog(onEmit = {}, onDecline = {}) }
        }
        compose.onNodeWithText("Negociação concluída").assertExists()
        compose.onNodeWithTag(ReceiptTags.OFFER_EMIT).assertExists()
        compose.onNodeWithTag(ReceiptTags.OFFER_DECLINE).assertExists()
    }

    @Test
    fun erroDeCarregamentoViraEstadoVivoAnunciado() {
        repository.previewFailure = br.com.diecastcollector.domain.error.DomainError.Blocked(
            "Negociação não encontrada.",
        )
        val vm = ReceiptPreviewViewModel(
            SavedStateHandle(mapOf("negotiationId" to "n1")),
            repository, renderer, fileStore, context,
        )
        compose.setContent {
            DiecastTheme { ReceiptPreviewScreen(onBack = {}, viewModel = vm) }
        }
        compose.waitUntil(8_000) { !vm.state.value.loading }

        compose.onNodeWithTag(ReceiptTags.ERROR)
            .assertExists()
            .assert(
                SemanticsMatcher.expectValue(
                    SemanticsProperties.LiveRegion,
                    LiveRegionMode.Polite,
                ),
            )
    }

    @Test
    fun ofertaTemAlvosDeToqueMinimosDe48Dp() {
        compose.setContent {
            DiecastTheme { ReceiptOfferDialog(onEmit = {}, onDecline = {}) }
        }
        compose.onNodeWithTag(ReceiptTags.OFFER_EMIT).assertHeightIsAtLeast(48.dp)
        compose.onNodeWithTag(ReceiptTags.OFFER_DECLINE).assertHeightIsAtLeast(48.dp)
    }

    @Test
    fun ofertaTemTextosERotulos() {
        compose.setContent {
            DiecastTheme { ReceiptOfferDialog(onEmit = {}, onDecline = {}) }
        }
        compose.onNodeWithText("Negociação concluída").assertExists()
        compose.onNodeWithTag(ReceiptTags.OFFER_EMIT).assertExists()
        compose.onNodeWithTag(ReceiptTags.OFFER_DECLINE).assertExists()
    }
}
