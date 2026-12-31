package br.com.diecastcollector.feature.settings

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import androidx.lifecycle.SavedStateHandle
import androidx.test.ext.junit.runners.AndroidJUnit4
import br.com.diecastcollector.feature.receipts.InstrumentedReceiptRepository
import br.com.diecastcollector.feature.receipts.ReceiptPreferencesScreen
import br.com.diecastcollector.feature.receipts.ReceiptPreferencesViewModel
import br.com.diecastcollector.feature.receipts.ReceiptTags
import br.com.diecastcollector.ui.theme.DiecastTheme
import com.google.common.truth.Truth.assertThat
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** T060 — Ajustes → Comprovantes: campos opcionais, logotipo inválido, salvar com feedback. */
@RunWith(AndroidJUnit4::class)
public class ReceiptPreferencesScreenTest {

    @get:Rule
    public val compose = createComposeRule()

    @Test
    fun camposOpcionaisSalvamComFeedbackEPadroesSaoAplicados() {
        val repository = InstrumentedReceiptRepository()
        val vm = ReceiptPreferencesViewModel(repository, SavedStateHandle())
        compose.setContent {
            DiecastTheme { ReceiptPreferencesScreen(onBack = {}, viewModel = vm) }
        }
        compose.waitUntil(8_000) { !vm.state.value.loading }

        compose.onNodeWithTag(ReceiptTags.IDENTITY_DISPLAY_NAME).performScrollTo()
            .performTextReplacement("João")
        compose.onNodeWithTag(ReceiptTags.FORMAT_PNG).performScrollTo().performClick()
        compose.onNodeWithTag(ReceiptTags.OPTION_PARTICIPANTS).performScrollTo().performClick()
        compose.onNodeWithTag(ReceiptTags.SETTINGS_SAVE).performScrollTo().performClick()

        compose.waitUntil(8_000) { vm.state.value.message != null }
        val saved = repository.preferences.value
        assertThat(saved.preferredFormat.name).isEqualTo("PNG")
        assertThat(saved.identity.displayName).isEqualTo("João")
        assertThat(saved.options.includeParticipants).isTrue()
        compose.onNodeWithText("Preferências de comprovante salvas.").assertExists()
    }

    @Test
    fun logotipoInvalidoMostraErroSemBloquearTela() {
        val repository = InstrumentedReceiptRepository()
        val vm = ReceiptPreferencesViewModel(repository, SavedStateHandle())
        compose.setContent {
            DiecastTheme { ReceiptPreferencesScreen(onBack = {}, viewModel = vm) }
        }
        compose.waitUntil(8_000) { !vm.state.value.loading }

        vm.onLogoSelected(
            br.com.diecastcollector.domain.model.ReceiptLogo(ByteArray(1), "image/gif", 10, 10),
        )
        compose.waitForIdle()
        assertThat(vm.state.value.error).isNotNull()
        assertThat(vm.state.value.logo).isNull()
    }
}
