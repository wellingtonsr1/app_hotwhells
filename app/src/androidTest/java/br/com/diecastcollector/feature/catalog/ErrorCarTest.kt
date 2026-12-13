package br.com.diecastcollector.feature.catalog

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import br.com.diecastcollector.domain.model.Condition
import br.com.diecastcollector.domain.model.HistoryEntry
import br.com.diecastcollector.domain.model.RarityClassification
import br.com.diecastcollector.domain.model.RarityFamily
import br.com.diecastcollector.domain.model.RarityStatus
import br.com.diecastcollector.domain.model.RarityTargetScope
import br.com.diecastcollector.domain.model.RarityType
import br.com.diecastcollector.ui.theme.DiecastTheme
import java.time.Instant
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

/**
 * Error Car de um exemplar não contamina a variante nem os irmãos (spec 021, T037, D-01,
 * FR-3064).
 *
 * A classificação de exemplar aparece só em «Por exemplar»; o selo/lista da variante
 * continua com o que era dela, e o outro exemplar segue elegível para registrar erro.
 */
class ErrorCarTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun errorCarDeUmExemplarNaoApareceNaVarianteNemNoOutroExemplar() {
        showSection()

        // A variante mantém a classificação dela.
        composeRule.onNodeWithText("Super Treasure Hunt (STH)").assertIsDisplayed()
        composeRule.onNodeWithText("Informada pelo colecionador").assertIsDisplayed()
        // O Error Car aparece uma única vez, na unidade que o tem.
        composeRule.onAllNodesWithText("Error Car", substring = true).assertCountEquals(1)

        composeRule.onAllNodesWithText("Registrar erro").assertCountEquals(2)
        composeRule.onAllNodesWithText("Registrar erro")[0].assertIsNotEnabled()
        composeRule.onAllNodesWithText("Registrar erro")[1].assertIsEnabled()
    }

    @Test
    fun registrarErroNoOutroExemplarEntregaOExemplarCerto() {
        var errorCarTarget: String? = null
        showSection(onAddErrorCar = { errorCarTarget = it })

        composeRule.onAllNodesWithText("Registrar erro")[1].performClick()

        // O diálogo pede as observações antes de confirmar.
        composeRule.onNodeWithText("Observações").assertIsDisplayed()
        composeRule.onAllNodes(hasText("Registrar erro") and hasClickAction())
            .assertCountEquals(3)
        composeRule.onAllNodes(hasText("Registrar erro") and hasClickAction())[2].performClick()

        assertEquals("e2", errorCarTarget)
        // A variante continua com a classificação dela e só o exemplar e1 tem erro.
        composeRule.onNodeWithText("Super Treasure Hunt (STH)").assertIsDisplayed()
        composeRule.onAllNodesWithText("Error Car", substring = true).assertCountEquals(1)
    }

    private fun showSection(
        onAddErrorCar: (String) -> Unit = {},
    ) {
        composeRule.setContent {
            DiecastTheme {
                RaritySection(
                    classifications = listOf(
                        RarityClassification(
                            id = "c1",
                            typeId = "rarity-sth",
                            typeName = "Super Treasure Hunt (STH)",
                            typeCode = "STH",
                            family = RarityFamily.TREASURE_HUNT,
                            variantId = "v1",
                            status = RarityStatus.REPORTED,
                            createdAt = Instant.EPOCH,
                            updatedAt = Instant.EPOCH,
                        ),
                    ),
                    exemplarClassifications = listOf(
                        RarityClassification(
                            id = "ec1",
                            typeId = "rarity-error-car",
                            typeName = "Error Car",
                            typeCode = "ERROR_CAR",
                            family = RarityFamily.OTHER,
                            variantId = "v1",
                            exemplarId = "e1",
                            status = RarityStatus.REPORTED,
                            createdAt = Instant.EPOCH,
                            updatedAt = Instant.EPOCH,
                        ),
                    ),
                    exemplars = listOf(
                        VariantExemplarOption("e1", "HC-001", Condition.LOOSE),
                        VariantExemplarOption("e2", "HC-002", Condition.LOOSE),
                    ),
                    itemsEnabled = true,
                    onAdd = {},
                    onEdit = {},
                    onRemove = {},
                    onAddErrorCar = onAddErrorCar,
                    historySource = FakeHistorySource(),
                )
            }
        }
    }

    private class FakeHistorySource : RarityHistorySource {
        override val entries: StateFlow<List<HistoryEntry>> = MutableStateFlow(emptyList())

        override fun load(classificationId: String) = Unit

        override fun clear() = Unit
    }
}
