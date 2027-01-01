package br.com.diecastcollector.feature.locations

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.dp
import br.com.diecastcollector.domain.model.Condition
import br.com.diecastcollector.domain.model.ExemplarStatus
import br.com.diecastcollector.feature.catalog.ExemplarDetailContent
import br.com.diecastcollector.feature.catalog.ExemplarDetailUiState
import br.com.diecastcollector.ui.theme.DiecastTheme
import com.google.common.truth.Truth.assertThat
import org.junit.Rule
import org.junit.Test

/**
 * Harness DESCARTÁVEL da AFTC 041 — Etapa 4: cancelar o sheet individual (T041-007) e
 * aviso de localização arquivada na tela de conteúdo (T041-092). Removido depois.
 */
class Aftc041Etapa4UiTempTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun cancelarSheetIndividualNaoChamaMovimentacao() {
        var moves = 0
        composeRule.setContent {
            DiecastTheme {
                ExemplarDetailContent(
                    state = ExemplarDetailUiState(
                        exemplarId = "e1",
                        internalCode = "HW-000001",
                        status = ExemplarStatus.OWNED,
                        condition = Condition.LOOSE,
                        loading = false,
                    ),
                    contentPadding = PaddingValues(0.dp),
                    onMove = { moves++ },
                )
            }
        }

        composeRule.onAllNodesWithText("Mover")[0].performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Cancelar").assertIsDisplayed().performClick()
        composeRule.waitForIdle()

        assertThat(moves).isEqualTo(0)
        composeRule.onNodeWithText("Cancelar").assertDoesNotExist()
    }

    @Test
    fun localizacaoArquivadaMostraAvisoNaTelaDeConteudo() {
        composeRule.setContent {
            DiecastTheme {
                LocationContentsContent(
                    state = LocationContentsUiState(
                        loading = false,
                        locationId = "locArq",
                        name = "Caixa Antiga",
                        archived = true,
                        items = emptyList(),
                        visibleItems = emptyList(),
                    ),
                    onBack = {},
                    onOpenExemplar = {},
                    actions = BatchActions(),
                )
            }
        }

        composeRule.onNodeWithTag("inventory_archived").assertIsDisplayed()
        composeRule.onNodeWithText(
            "Esta localização está arquivada. O conteúdo continua visível.",
        ).assertIsDisplayed()
    }
}
