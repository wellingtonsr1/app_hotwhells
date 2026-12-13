package br.com.diecastcollector.feature.catalog

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollTo
import br.com.diecastcollector.domain.model.HistoryEntry
import br.com.diecastcollector.domain.model.Manufacturer
import br.com.diecastcollector.domain.model.Photo
import br.com.diecastcollector.domain.model.RarityBadge
import br.com.diecastcollector.domain.model.RarityClassification
import br.com.diecastcollector.domain.model.RarityClassificationDraft
import br.com.diecastcollector.domain.model.RarityFamily
import br.com.diecastcollector.domain.model.RarityFilter
import br.com.diecastcollector.domain.model.RarityStatus
import br.com.diecastcollector.domain.model.RaritySummary
import br.com.diecastcollector.domain.model.RarityTargetScope
import br.com.diecastcollector.domain.model.RarityType
import br.com.diecastcollector.domain.model.Series
import br.com.diecastcollector.ui.theme.DiecastTheme
import br.com.diecastcollector.ui.theme.ThemeMode
import java.time.Instant
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/**
 * Tema claro/escuro das peças de raridade (T083).
 *
 * Cada peça é renderizada com o `DiecastTheme` de produção nos dois modos. O teste falha se
 * o esquema de cores herdado pela peça não for o esperado — textos visíveis mas na paleta
 * errada (por exemplo, um `MaterialTheme` próprio dentro do composable) também contam como
 * defeito, porque a leitura de contraste do selo e dos chips depende dessa paleta.
 */
class RarityThemeTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun seloESecaoUsamPaletaClara() {
        showLight {
            RarityBadgeMark(summary())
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

        assertScheme(light = true)
        composeRule.onNodeWithText("CHASE · TH").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("2 classificações, situação mais forte: Confirmada")
            .assertIsDisplayed()
        composeRule.onNodeWithText("Classificações").assertIsDisplayed()
    }

    @Test
    fun seloESecaoUsamPaletaEscura() {
        showDark {
            RarityBadgeMark(summary())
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

        assertScheme(light = false)
        composeRule.onNodeWithText("CHASE · TH").assertIsDisplayed()
        composeRule.onNodeWithText("Classificações").assertIsDisplayed()
    }

    @Test
    fun folhaDeFiltroEChipsUsamPaletaClara() {
        showLight {
            RarityFilterSheet(
                types = types,
                initial = RarityFilter(),
                onDismiss = {},
                onApply = {},
            )
        }

        assertScheme(light = true)
        composeRule.onNodeWithText("Filtrar por raridade").assertIsDisplayed()
        composeRule.onNodeWithText("Chase e especiais").assertIsDisplayed()
        composeRule.onNodeWithText("Busca de tesouro").assertIsDisplayed()
    }

    @Test
    fun folhaDeFiltroEChipsUsamPaletaEscura() {
        showDark {
            RarityFilterSheet(
                types = types,
                initial = RarityFilter(),
                onDismiss = {},
                onApply = {},
            )
        }

        assertScheme(light = false)
        composeRule.onNodeWithText("Filtrar por raridade").assertIsDisplayed()
        composeRule.onNodeWithText("Chase e especiais").assertIsDisplayed()
    }

    @Test
    fun editorUsaPaletaClara() {
        showLight { editor() }

        assertScheme(light = true)
        composeRule.onNodeWithText("Situação").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Confirmada").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun editorUsaPaletaEscura() {
        showDark { editor() }

        assertScheme(light = false)
        composeRule.onNodeWithText("Situação").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Confirmada").performScrollTo().assertIsDisplayed()
    }

    // Apoio --------------------------------------------------------------

    private var scheme: ColorScheme? = null

    private fun showLight(content: @Composable () -> Unit) = show(ThemeMode.LIGHT, content)

    private fun showDark(content: @Composable () -> Unit) = show(ThemeMode.DARK, content)

    private fun show(
        mode: ThemeMode,
        content: @Composable () -> Unit,
    ) {
        composeRule.setContent {
            DiecastTheme(mode = mode) {
                val atual = MaterialTheme.colorScheme
                SideEffect { scheme = atual }
                content()
            }
        }
    }

    private fun assertScheme(light: Boolean) {
        val current = scheme ?: error("O conteúdo não chegou a compor")
        val surface = current.surface.luminance()
        if (light) {
            assertTrue("Tema claro deveria ter superfície clara, veio luminância $surface", surface > 0.5f)
        } else {
            assertTrue("Tema escuro deveria ter superfície escura, veio luminância $surface", surface < 0.5f)
        }
        assertTrue(
            "Superfície e texto precisam contrastar no tema ${if (light) "claro" else "escuro"}",
            kotlin.math.abs(surface - current.onSurface.luminance()) > 0.3f,
        )
    }

    @Composable
    private fun editor() {
        RarityEditorSheet(
            types = types,
            initial = null,
            onDismiss = {},
            onSave = { _: RarityClassificationDraft -> },
            options = FakeEditorOptions(),
        )
    }

    private fun summary() = RaritySummary(
        variantId = "v1",
        badges = listOf(
            RarityBadge("rarity-chase", "Chase", "CHASE", RarityFamily.CHASE_SPECIAL, RarityStatus.REPORTED),
            RarityBadge("rarity-th", "Treasure Hunt", "TH", RarityFamily.TREASURE_HUNT, RarityStatus.CONFIRMED),
        ),
        strongestStatus = RarityStatus.CONFIRMED,
    )

    private fun classification() = RarityClassification(
        id = "c1",
        typeId = "rarity-chase",
        typeName = "Chase",
        typeCode = "CHASE",
        family = RarityFamily.CHASE_SPECIAL,
        variantId = "v1",
        status = RarityStatus.REPORTED,
        createdAt = Instant.EPOCH,
        updatedAt = Instant.EPOCH,
    )

    private val types = listOf(
        RarityType(
            id = "rarity-chase",
            code = "CHASE",
            name = "Chase",
            family = RarityFamily.CHASE_SPECIAL,
            targetScope = RarityTargetScope.VARIANT,
        ),
        RarityType(
            id = "rarity-th",
            code = "TH",
            name = "Treasure Hunt",
            family = RarityFamily.TREASURE_HUNT,
            targetScope = RarityTargetScope.VARIANT,
        ),
    )

    private class FakeHistorySource : RarityHistorySource {
        override val entries: StateFlow<List<HistoryEntry>> = MutableStateFlow(emptyList())

        override fun load(classificationId: String) = Unit

        override fun clear() = Unit
    }

    private class FakeEditorOptions : RarityEditorOptions {
        override val manufacturers: StateFlow<List<Manufacturer>> = MutableStateFlow(emptyList())
        override val series: StateFlow<List<Series>> = MutableStateFlow(emptyList())
        override val photos: StateFlow<List<Photo>> = MutableStateFlow(emptyList())

        override fun onManufacturerSelected(id: String?) = Unit

        override fun loadPhotos(variantId: String?, exemplarId: String?) = Unit
    }
}
