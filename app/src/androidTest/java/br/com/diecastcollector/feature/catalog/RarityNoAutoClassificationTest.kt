package br.com.diecastcollector.feature.catalog

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import br.com.diecastcollector.domain.model.HistoryEntry
import br.com.diecastcollector.domain.model.Manufacturer
import br.com.diecastcollector.domain.model.Photo
import br.com.diecastcollector.domain.model.RarityClassification
import br.com.diecastcollector.domain.model.RarityFamily
import br.com.diecastcollector.domain.model.RarityStatus
import br.com.diecastcollector.domain.model.RarityTargetScope
import br.com.diecastcollector.domain.model.RarityType
import br.com.diecastcollector.domain.model.Series
import br.com.diecastcollector.domain.model.VariantSummary
import br.com.diecastcollector.ui.theme.DiecastTheme
import java.time.Instant
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/**
 * Ausência de classificação automática (spec 021, T075, FR-3076/SC-3028).
 *
 * O editor abre sem tipo escolhido, o acervo não sugere raridade por cor/preço e a seção
 * nunca exibe «rara» sozinho: o tipo aparece junto da situação.
 */
class RarityNoAutoClassificationTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun editorAbreSemTipoSelecionadoESemSugestao() {
        composeRule.setContent {
            DiecastTheme {
                RarityEditorSheet(
                    types = listOf(sth(), chase()),
                    initial = null,
                    onDismiss = {},
                    onSave = {},
                    options = FakeEditorOptions(),
                )
            }
        }

        composeRule.onNodeWithText("Nova classificação").assertIsDisplayed()
        composeRule.onNodeWithText("Super Treasure Hunt (STH)").assertIsNotSelected()
        composeRule.onNodeWithText("Chase").assertIsNotSelected()
        // Sem tipo escolhido não há como salvar: nada foi inferido pela aparência.
        composeRule.onNodeWithText("Salvar").assertIsNotEnabled()
        assertNoIsolatedRarityWord()
    }

    @Test
    fun catalogoNaoSugereRaridadePorCorOuPreco() {
        val variants = listOf(
            VariantSummary(
                variantId = "v1",
                modelName = "Twin Mill",
                manufacturerName = "Mattel",
                colorName = "Vermelho",
                releaseYear = 2024,
                exemplarCount = 1,
                modelId = "m1",
            ),
        )
        composeRule.setContent {
            DiecastTheme {
                CatalogContent(
                    state = CatalogUiState(
                        variants = variants,
                        loading = false,
                        badges = emptyMap(),
                    ),
                    onVariantClick = {},
                    onOpenExemplars = {},
                    onCreateEntry = {},
                )
            }
        }

        composeRule.onNodeWithText("Twin Mill").assertIsDisplayed()
        // Nenhum selo aparece só porque a miniatura tem cor ou preço.
        val badges = composeRule
            .onAllNodesWithContentDescription("classificações", substring = true)
            .fetchSemanticsNodes()
        assertTrue(badges.isEmpty())
        assertNoIsolatedRarityWord()
    }

    @Test
    fun secaoMostraSituacaoJuntoComTipo() {
        composeRule.setContent {
            DiecastTheme {
                RaritySection(
                    classifications = listOf(classification()),
                    exemplarClassifications = emptyList(),
                    exemplars = emptyList(),
                    itemsEnabled = true,
                    onAdd = {},
                    onEdit = {},
                    onRemove = {},
                    onAddErrorCar = {},
                    historySource = FakeHistorySource(),
                )
            }
        }

        composeRule.onNodeWithText("Super Treasure Hunt (STH)").assertIsDisplayed()
        composeRule.onNodeWithText("Informada pelo colecionador").assertIsDisplayed()
        assertNoIsolatedRarityWord()
    }

    /** SC-3021: «rara» nunca é situação nem rótulo isolado. */
    private fun assertNoIsolatedRarityWord() {
        val nodes = composeRule.onAllNodesWithText("rara", ignoreCase = true, useUnmergedTree = true)
            .fetchSemanticsNodes()
        assertTrue("Nenhuma tela deve exibir «rara» isolado", nodes.isEmpty())
    }

    private fun sth(): RarityType = RarityType(
        id = "rarity-sth",
        code = "STH",
        name = "Super Treasure Hunt (STH)",
        family = RarityFamily.TREASURE_HUNT,
        targetScope = RarityTargetScope.VARIANT,
    )

    private fun chase(): RarityType = RarityType(
        id = "rarity-chase",
        code = "CHASE",
        name = "Chase",
        family = RarityFamily.CHASE_SPECIAL,
        targetScope = RarityTargetScope.VARIANT,
    )

    private fun classification(): RarityClassification = RarityClassification(
        id = "c1",
        typeId = "rarity-sth",
        typeName = "Super Treasure Hunt (STH)",
        typeCode = "STH",
        family = RarityFamily.TREASURE_HUNT,
        variantId = "v1",
        status = RarityStatus.REPORTED,
        createdAt = Instant.EPOCH,
        updatedAt = Instant.EPOCH,
    )

    private class FakeEditorOptions : RarityEditorOptions {
        override val manufacturers: StateFlow<List<Manufacturer>> =
            MutableStateFlow(emptyList())
        override val series: StateFlow<List<Series>> = MutableStateFlow(emptyList())
        override val photos: StateFlow<List<Photo>> = MutableStateFlow(emptyList())

        override fun onManufacturerSelected(id: String?) = Unit

        override fun loadPhotos(variantId: String?, exemplarId: String?) = Unit
    }

    private class FakeHistorySource : RarityHistorySource {
        override val entries: StateFlow<List<HistoryEntry>> = MutableStateFlow(emptyList())

        override fun load(classificationId: String) = Unit

        override fun clear() = Unit
    }
}
