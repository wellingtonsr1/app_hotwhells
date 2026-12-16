package br.com.diecastcollector.feature.catalog

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.remember
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import br.com.diecastcollector.domain.model.Condition
import br.com.diecastcollector.domain.model.ExemplarStatus
import br.com.diecastcollector.domain.model.PackagingCondition
import br.com.diecastcollector.ui.theme.DiecastTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/**
 * Tela «Editar exemplar» (spec 024, FR-5009–FR-5014, FR-5011/FR-5012).
 *
 * O que o teste protege: o título explícito, os campos disponíveis, «Salvar alterações»
 * desabilitado sem alteração pendente e a confirmação de descarte só com pendência.
 */
class ExemplarEditTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun tituloCamposESalvarDesabilitadoSemPendencia() {
        var closed = false
        render(pendente = false, onClose = { closed = true })

        composeRule.onNodeWithText("Editar exemplar HW-000001").assertIsDisplayed()
        composeRule.onNodeWithText("Lacrado").assertExists()
        composeRule.onNodeWithText("Não informada").assertExists()
        composeRule.onNodeWithText("Observações").assertExists()
        composeRule.onNodeWithTag("exemplar_edit_save").assertIsNotEnabled()

        // Sem pendência, «Cancelar» sai direto, sem diálogo.
        composeRule.onNodeWithTag("exemplar_edit_cancel").performClick()
        composeRule.onNodeWithText("Descartar alterações?").assertDoesNotExist()
        assertTrue(closed)
    }

    @Test
    fun comAlteracaoPendenteSalvarHabilitaECancelarPedeConfirmacao() {
        var closed = false
        render(pendente = true, onClose = { closed = true })

        composeRule.onNodeWithTag("exemplar_edit_save").assertIsEnabled()

        composeRule.onNodeWithTag("exemplar_edit_cancel").performClick()
        composeRule.onNodeWithText("Descartar alterações?").assertIsDisplayed()
        composeRule.onNodeWithText("Continuar editando").performClick()
        composeRule.onNodeWithText("Descartar alterações?").assertDoesNotExist()
        assertTrue(!closed)

        composeRule.onNodeWithTag("exemplar_edit_cancel").performClick()
        composeRule.onNodeWithText("Descartar").performClick()
        assertTrue(closed)
    }

    @Test
    fun salvarChamaGravacaoSomenteQuandoPendente() {
        var saved = false
        render(pendente = true, onSave = { saved = true })

        composeRule.onNodeWithTag("exemplar_edit_save").performClick()

        assertTrue(saved)
    }

    private fun render(
        pendente: Boolean,
        onClose: () -> Unit = {},
        onSave: () -> Unit = {},
    ) {
        composeRule.setContent {
            DiecastTheme {
                val snackbar = remember { SnackbarHostState() }
                ExemplarEditContent(
                    state = ExemplarDetailUiState(
                        exemplarId = "e1",
                        internalCode = "HW-000001",
                        status = ExemplarStatus.OWNED,
                        condition = if (pendente) Condition.LOOSE else Condition.SEALED,
                        originalCondition = Condition.SEALED,
                        packagingCondition = if (pendente) PackagingCondition.OPENED else null,
                        originalPackaging = null,
                        notes = "",
                        originalNotes = "",
                        loading = false,
                    ),
                    snackbarHostState = snackbar,
                    onClose = onClose,
                    onSave = onSave,
                )
            }
        }
    }
}
