package br.com.diecastcollector.feature.receipts

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import br.com.diecastcollector.ui.theme.DiecastTheme
import com.google.common.truth.Truth.assertThat
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * T027 — oferta de comprovante na venda (SPEC 040, US1/CT-701, CT-702).
 *
 * Verifica a oferta como primeiro passo após a conclusão: emitir só abre a prévia
 * (callback), concluir sem comprovante não cria registro (callback separado). O fluxo de
 * navegação completo depende de emulador e aparelho; os testes de ViewModel cobrem a
 * máquina de estados da conclusão.
 */
@RunWith(AndroidJUnit4::class)
public class ReceiptSaleFlowTest {

    @get:Rule
    public val compose = createComposeRule()

    @Test
    public fun ofertaMostraDuasEscolhasEExigeDecisaoExplicita() {
        var emit = 0
        var decline = 0
        compose.setContent {
            DiecastTheme {
                ReceiptOfferDialog(onEmit = { emit++ }, onDecline = { decline++ })
            }
        }

        compose.onNodeWithText("Negociação concluída").assertIsDisplayed()
        compose.onNodeWithTag(ReceiptTags.OFFER_EMIT).assertIsDisplayed().performClick()
        compose.onNodeWithTag(ReceiptTags.OFFER_DECLINE).assertIsDisplayed().performClick()

        assertThat(emit).isEqualTo(1)
        assertThat(decline).isEqualTo(1)
    }

    @Test
    public fun ofertaUsaTextosPtBrECodigoNulloNaoEAparece() {
        var declined = false
        compose.setContent {
            DiecastTheme {
                ReceiptOfferDialog(onEmit = {}, onDecline = { declined = true })
            }
        }
        compose.onNodeWithText("A negociação foi registrada com sucesso. Deseja emitir um comprovante?").assertExists()
        compose.onNodeWithText("Concluir sem comprovante").performClick()
        assertThat(declined).isTrue()
    }
}
