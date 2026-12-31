package br.com.diecastcollector.feature.receipts

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.lifecycle.SavedStateHandle
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import br.com.diecastcollector.data.receipt.ReceiptPdfPngRenderer
import br.com.diecastcollector.data.storage.ReceiptFileStore
import br.com.diecastcollector.feature.settings.SettingsScreen
import br.com.diecastcollector.ui.theme.DiecastTheme
import com.google.common.truth.Truth.assertThat
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** T059 — formato/opções/identidade na prévia e entrada em Ajustes → Comprovantes. */
@RunWith(AndroidJUnit4::class)
public class ReceiptOptionsFlowTest {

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
    fun alternarOpcoesAtualizaResumoEEmiteComEscolhas() {
        val vm = viewModel()
        compose.setContent {
            DiecastTheme { ReceiptPreviewScreen(onBack = {}, viewModel = vm) }
        }
        compose.waitUntil(8_000) { vm.state.value.ready }

        compose.onNodeWithTag(ReceiptTags.OPTION_PARTICIPANTS).assertExists()
        vm.onOptionsChange(vm.state.value.options.copy(includeParticipants = true))
        vm.onFormatChange(br.com.diecastcollector.domain.model.ReceiptFormat.PNG)
        compose.waitForIdle()
        assertThat(vm.state.value.options.includeParticipants).isTrue()
        compose.onNodeWithText("Inclui participantes").assertExists()
        assertThat(vm.state.value.format.name).isEqualTo("PNG")

        compose.onNodeWithTag(ReceiptTags.ACTION_SHARE).assertExists()
        vm.onAction(ReceiptAction.SHARE)
        compose.waitUntil(8_000) { repository.emitRequests.isNotEmpty() }
        val request = repository.emitRequests.single()
        assertThat(request.format.name).isEqualTo("PNG")
        assertThat(request.options.includeParticipants).isTrue()
    }

    @Test
    fun ajustesTemLinhaDeComprovantesQueAbreORota() {
        var opened = false
        compose.setContent {
            DiecastTheme { SettingsScreen(onAbout = {}, onPrivacy = {}, onReceipts = { opened = true }) }
        }
        compose.onNodeWithTag(ReceiptTags.SETTINGS).performScrollTo().assertExists().performClick()
        assertThat(opened).isTrue()
    }
}
