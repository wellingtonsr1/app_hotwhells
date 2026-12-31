package br.com.diecastcollector.feature.duplicates

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import br.com.diecastcollector.domain.model.Negotiation
import br.com.diecastcollector.domain.model.NegotiationStatus
import br.com.diecastcollector.domain.model.NegotiationType
import br.com.diecastcollector.ui.theme.DiecastTheme
import com.google.common.truth.Truth.assertThat
import java.time.Instant
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** T092 (parte) — histórico de negociação continua mostrando dados sem comprovante (regressão). */
@RunWith(AndroidJUnit4::class)
public class NegotiationRegressionTest {

    @get:Rule
    public val compose = createComposeRule()

    private val now: Instant = Instant.parse("2026-05-01T12:00:00Z")

    @Test
    fun historicoSemComprovantesMantemDadosDaNegociacao() {
        val negotiation = Negotiation(
            id = "n-reg",
            exemplarId = "e1",
            type = NegotiationType.SALE,
            status = NegotiationStatus.OPEN,
            startedAt = now,
            counterparty = "Ana",
        )
        compose.setContent {
            DiecastTheme {
                NegotiationHistoryScreen(
                    negotiations = listOf(negotiation),
                    events = emptyList(),
                )
            }
        }
        compose.onNodeWithText("Ana", substring = true).assertExists()
        compose.onNodeWithTag("receipt_history_action_n-reg").assertDoesNotExist()
        assertThat(receiptHistoryAction(negotiation)).isNull()
    }
}
