package br.com.diecastcollector.feature.receipts

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.SavedStateHandle
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import br.com.diecastcollector.data.receipt.ReceiptPdfPngRenderer
import br.com.diecastcollector.data.storage.ReceiptFileStore
import br.com.diecastcollector.testing.WindowSizeFrame
import br.com.diecastcollector.ui.theme.DiecastTheme
import com.google.common.truth.Truth.assertThat
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** T079 — pré-visualização/ações nas classes compacta, média e expandida (sem corte de ações). */
@RunWith(AndroidJUnit4::class)
public class ReceiptWindowClassTest {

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
    fun acoesFicamDisponiveisNasTresClassesDeJanela() {
        val vm = ReceiptPreviewViewModel(
            SavedStateHandle(mapOf("negotiationId" to "n1")),
            repository, renderer, fileStore, context,
        )
        var width by mutableStateOf(360.dp)
        compose.setContent {
            DiecastTheme {
                WindowSizeFrame(width = width) {
                    ReceiptPreviewScreen(onBack = {}, viewModel = vm)
                }
            }
        }
        compose.waitUntil(8_000) { vm.state.value.ready }

        listOf(360.dp, 700.dp, 1000.dp).forEach { target ->
            compose.runOnUiThread { width = target }
            compose.waitForIdle()
            compose.onNodeWithTag(ReceiptTags.ACTION_SAVE).assertExists()
            compose.onNodeWithTag(ReceiptTags.ACTION_SHARE).assertExists()
            assertThat(vm.state.value.ready).isTrue()
        }
    }
}
