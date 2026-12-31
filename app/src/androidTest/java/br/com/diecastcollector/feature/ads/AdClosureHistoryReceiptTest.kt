package br.com.diecastcollector.feature.ads

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import br.com.diecastcollector.domain.model.AdClosureReason
import br.com.diecastcollector.domain.model.AdvertisementClosure
import br.com.diecastcollector.feature.receipts.ReceiptTags
import br.com.diecastcollector.ui.theme.DiecastTheme
import com.google.common.truth.Truth.assertThat
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * 040-A — ação contextual de comprovante no Histórico de encerramentos (FR-746a).
 *
 * Só aparece com vínculo de negociação concluída de venda/troca. Emitir abre a rota
 * existente com o negotiationId; ver acontece quando já há comprovante; vínculo nulo ou
 * inelegível não mostra ação.
 */
@RunWith(AndroidJUnit4::class)
public class AdClosureHistoryReceiptTest {

    @get:Rule
    public val compose = createComposeRule()

    @Test
    fun encerramentoElegivelSemComprovanteMostraEmitirENavega() {
        var opened: String? = null
        val closure = AdvertisementClosure(
            id = "c1",
            adId = "a1",
            reason = AdClosureReason.SOLD,
            negotiationId = "n1",
            receiptEligible = true,
        )
        compose.setContent {
            DiecastTheme {
                AdClosureHistoryDialog(
                    closures = listOf(closure),
                    onDismiss = {},
                    onOpenReceipt = { opened = it },
                )
            }
        }

        compose.onNodeWithText("Emitir comprovante").assertExists()
        compose.onNodeWithTag(ReceiptTags.closureAction("c1")).performClick()
        assertThat(opened).isEqualTo("n1")
    }

    @Test
    fun encerramentoElegivelComComprovanteMostraVer() {
        val closure = AdvertisementClosure(
            id = "c2",
            adId = "a1",
            reason = AdClosureReason.TRADED,
            negotiationId = "n2",
            receiptEligible = true,
            hasReceipt = true,
        )
        compose.setContent {
            DiecastTheme {
                AdClosureHistoryDialog(
                    closures = listOf(closure),
                    onDismiss = {},
                    onOpenReceipt = {},
                )
            }
        }

        compose.onNodeWithText("Ver comprovante").assertExists()
        compose.onNodeWithText("Emitir comprovante").assertDoesNotExist()
        compose.onNodeWithTag(ReceiptTags.closureAction("c2")).assertExists()
    }

    @Test
    fun encerramentoInelegivelOuSemVinculoNaoMostraAcao() {
        val closures = listOf(
            AdvertisementClosure(id = "c-null", adId = "a1", reason = AdClosureReason.SOLD),
            AdvertisementClosure(
                id = "c-ineligible",
                adId = "a1",
                reason = AdClosureReason.SOLD,
                negotiationId = "n-open",
                receiptEligible = false,
            ),
        )
        compose.setContent {
            DiecastTheme {
                AdClosureHistoryDialog(
                    closures = closures,
                    onDismiss = {},
                    onOpenReceipt = {},
                )
            }
        }

        compose.onNodeWithTag(ReceiptTags.closureAction("c-null")).assertDoesNotExist()
        compose.onNodeWithTag(ReceiptTags.closureAction("c-ineligible")).assertDoesNotExist()
        compose.onNodeWithText("Emitir comprovante").assertDoesNotExist()
        compose.onNodeWithText("Ver comprovante").assertDoesNotExist()
    }
}
