package br.com.diecastcollector.feature.wishlist

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import br.com.diecastcollector.ui.theme.DiecastTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/** Padrão de interação do formulário de desejo (T092): voltar, foto e busca. */
public class WishlistFormScreenTest {

    @get:Rule
    public val composeRule: androidx.compose.ui.test.junit4.ComposeContentTestRule =
        createComposeRule()

    @Test
    public fun setaDeVoltarFechaOFormulario() {
        var voltou = false

        composeRule.setContent {
            DiecastTheme {
                WishlistFormContent(
                    state = WishlistFormUiState(),
                    actions = WishlistFormActions(),
                    onBack = { voltou = true },
                )
            }
        }

        composeRule.onNodeWithContentDescription("Voltar").performClick()
        assertTrue("A seta de voltar não chamou o retorno", voltou)
    }

    @Test
    public fun removerFotoPedeConfirmacaoAntesDeApagar() {
        var remocoes = 0

        composeRule.setContent {
            DiecastTheme {
                WishlistFormContent(
                    state = WishlistFormUiState(photoPath = "foto-do-desejo.jpg"),
                    actions = WishlistFormActions(onRemovePhoto = { remocoes++ }),
                )
            }
        }

        composeRule.onNodeWithText("Remover foto").performClick()
        composeRule.onNodeWithText("Remover esta foto?").assertIsDisplayed()
        assertEquals("A foto saiu sem confirmação", 0, remocoes)

        composeRule.onNodeWithText("Remover").performClick()
        assertEquals("A confirmação não removeu a foto", 1, remocoes)
    }

    @Test
    public fun cancelarMantemAFoto() {
        var remocoes = 0

        composeRule.setContent {
            DiecastTheme {
                WishlistFormContent(
                    state = WishlistFormUiState(photoPath = "foto-do-desejo.jpg"),
                    actions = WishlistFormActions(onRemovePhoto = { remocoes++ }),
                )
            }
        }

        composeRule.onNodeWithText("Remover foto").performClick()
        composeRule.onNodeWithText("Cancelar").performClick()
        assertEquals("Cancelar removeu a foto", 0, remocoes)
    }

    @Test
    public fun buscaDeVariantePodeSerLimpa() {
        var consulta: String? = null

        composeRule.setContent {
            DiecastTheme {
                WishlistFormContent(
                    state = WishlistFormUiState(variantQuery = "fusca"),
                    actions = WishlistFormActions(onVariantQueryChange = { consulta = it }),
                )
            }
        }

        composeRule.onNodeWithContentDescription("Limpar pesquisa").performClick()
        assertEquals("O campo de variante não foi limpo", "", consulta)
    }
}
