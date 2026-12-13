package br.com.diecastcollector.feature.catalog

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import br.com.diecastcollector.domain.model.HistoryEntry
import br.com.diecastcollector.domain.model.Manufacturer
import br.com.diecastcollector.domain.model.Photo
import br.com.diecastcollector.domain.model.RarityClassificationDraft
import br.com.diecastcollector.domain.model.RarityFamily
import br.com.diecastcollector.domain.model.RarityTargetScope
import br.com.diecastcollector.domain.model.RarityType
import br.com.diecastcollector.domain.model.Series
import br.com.diecastcollector.ui.theme.DiecastTheme
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/**
 * Custo de toques até a classificação salva (spec 021, T078, SC-3020).
 *
 * A partir da ficha da variante: «Adicionar classificação» → escolher o tipo → «Salvar».
 * Três toques, sem etapa intermediária de confirmação.
 */
class RarityTapCountTest {

    @get:Rule
    val composeRule = createComposeRule()

    private var taps = 0

    @Test
    fun classificarVarianteExigeNoMaximoTresToques() {
        var saved: RarityClassificationDraft? = null
        composeRule.setContent {
            DiecastTheme {
                VariantFormContent(
                    state = VariantFormUiState(
                        editing = true,
                        loading = false,
                        variantId = "v1",
                    ),
                    onPrimaryColorChange = {},
                    onSecondaryColorsChange = {},
                    onWheelsTypeChange = {},
                    onBaseTypeChange = {},
                    onDecorationChange = {},
                    onSeriesChange = {},
                    onReleaseYearChange = {},
                    onManufacturerCodeChange = {},
                    onConditionChange = {},
                    onAddPhoto = { _, _ -> },
                    onSetPrimary = {},
                    onRemovePhoto = {},
                    onSave = {},
                    onMessageShown = {},
                    showExemplarSection = false,
                    showActions = true,
                    rarityTypes = listOf(sth(), chase()),
                    onSaveRarity = { draft -> saved = draft },
                    rarityOptions = FakeEditorOptions(),
                    rarityHistory = FakeHistorySource(),
                )
            }
        }

        tap("Adicionar classificação")
        tap("Chase")
        tap("Salvar")

        assertEquals("rarity-chase", saved?.typeId)
        assertEquals(3, taps)
        assertTrue("SC-3020: no máximo 3 toques até salvar", taps <= 3)
    }

    private fun tap(text: String) {
        composeRule.onNodeWithText(text).performScrollTo().performClick()
        taps++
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
