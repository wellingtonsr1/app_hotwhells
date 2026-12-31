package br.com.diecastcollector.feature.receipts

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import br.com.diecastcollector.domain.model.Condition
import br.com.diecastcollector.domain.model.Exemplar
import br.com.diecastcollector.domain.model.Negotiation
import br.com.diecastcollector.domain.model.NegotiationEvent
import br.com.diecastcollector.domain.model.NegotiationStatus
import br.com.diecastcollector.domain.model.NegotiationType
import br.com.diecastcollector.domain.model.ReceiptSummary
import br.com.diecastcollector.domain.model.ReceiptSnapshotSource
import br.com.diecastcollector.feature.duplicates.NegotiationHistoryScreen
import br.com.diecastcollector.ui.theme.DiecastTheme
import com.google.common.truth.Truth.assertThat
import java.time.Instant
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * T048 — ação contextual no histórico (SPEC 040, US3/CT-707, CT-708, CT-724, CT-725).
 *
 * Concluída sem comprovante mostra «Emitir comprovante»; com comprovante mostra
 * «Ver comprovante» e o código/revisão; aberta, reservada e cancelada não mostram ação.
 */
@RunWith(AndroidJUnit4::class)
public class ReceiptHistoryFlowTest {

    @get:Rule
    public val compose = createComposeRule()

    private val now: Instant = Instant.parse("2026-05-01T12:00:00Z")

    @Test
    fun concluidaSemComprovanteMostraEmitirEAcaoChamaAbertura() {
        val negotiation = negotiation("n-emit", NegotiationStatus.CLOSED)
        var opened: String? = null
        compose.setContent {
            DiecastTheme {
                NegotiationHistoryScreen(
                    negotiations = listOf(negotiation),
                    events = emptyList(),
                    receiptSummaries = emptyMap(),
                    onOpenReceipt = { opened = it },
                )
            }
        }
        compose.onNodeWithText("Emitir comprovante").assertExists()
        compose.onNodeWithTag(ReceiptTags.historyAction("n-emit")).performClick()
        assertThat(opened).isEqualTo("n-emit")
    }

    @Test
    fun concluidaComComprovanteMostraVerCodigoERevisao() {
        val negotiation = negotiation("n-view", NegotiationStatus.CLOSED)
        val summary = ReceiptSummary(
            negotiationId = "n-view",
            exemplarId = "e1",
            displayCode = "CP-A1B2C3D4E5F6",
            currentRevision = 2,
            snapshotSource = ReceiptSnapshotSource.NEGOTIATION_CLOSE,
            updatedAt = now,
        )
        compose.setContent {
            DiecastTheme {
                NegotiationHistoryScreen(
                    negotiations = listOf(negotiation),
                    events = emptyList(),
                    receiptSummaries = mapOf("n-view" to summary),
                    onOpenReceipt = {},
                )
            }
        }
        compose.onNodeWithText("Ver comprovante").assertExists()
        compose.onNodeWithText("CP-A1B2C3D4E5F6 · rev. 2").assertExists()
    }

    @Test
    fun abertaReservadaECanceladaSemAcaoDeComprovante() {
        val statuses = listOf(NegotiationStatus.OPEN, NegotiationStatus.RESERVED, NegotiationStatus.CANCELLED)
        val negotiations = statuses.map { status -> negotiation("n-${status.name}", status) }
        compose.setContent {
            DiecastTheme {
                NegotiationHistoryScreen(
                    negotiations = negotiations,
                    events = emptyList(),
                    receiptSummaries = emptyMap(),
                    onOpenReceipt = {},
                )
            }
        }
        negotiations.forEach { negotiation ->
            compose.onNodeWithTag(ReceiptTags.historyAction(negotiation.id)).assertDoesNotExist()
        }
    }

    private fun negotiation(id: String, status: NegotiationStatus) = Negotiation(
        id = id,
        exemplarId = "e1",
        type = NegotiationType.SALE,
        status = status,
        startedAt = now.minusSeconds(3600),
        closedAt = if (status == NegotiationStatus.CLOSED) now else null,
        counterparty = "Ana",
        amount = null,
        currency = null,
        notes = null,
        receivedExemplarId = null,
    )
}
