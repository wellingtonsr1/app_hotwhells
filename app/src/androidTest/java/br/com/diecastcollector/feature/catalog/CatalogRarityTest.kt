package br.com.diecastcollector.feature.catalog

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import br.com.diecastcollector.domain.model.RarityBadge
import br.com.diecastcollector.domain.model.RarityFamily
import br.com.diecastcollector.domain.model.RarityFilter
import br.com.diecastcollector.domain.model.RarityStatus
import br.com.diecastcollector.domain.model.RaritySummary
import br.com.diecastcollector.domain.model.RarityTargetScope
import br.com.diecastcollector.domain.model.RarityType
import br.com.diecastcollector.domain.model.VariantSummary
import br.com.diecastcollector.ui.theme.DiecastTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/**
 * Raridade no Catálogo (spec 021, T047, FR-3080–FR-3085).
 *
 * O selo no cartão resume tipo e situação; o filtro combina família, tipo e situação; a
 * contagem aparece no chip e o estado vazio oferece limpar os filtros.
 */
class CatalogRarityTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun seloNoCartaoMostraCodigosEContagem() {
        showCatalog(
            state = state().copy(
                variants = listOf(variant()),
                badges = mapOf("v1" to summary()),
            ),
        )

        composeRule.onNodeWithText("STH · TH").assertIsDisplayed()
        composeRule.onNodeWithContentDescription(
            "2 classificações, situação mais forte: Confirmada",
        ).assertIsDisplayed()
    }

    @Test
    fun cartaoSemClassificacaoNaoMostraSelo() {
        showCatalog(state = state().copy(variants = listOf(variant())))

        composeRule.onNodeWithText("Twin Mill").assertIsDisplayed()
        val badges = composeRule
            .onAllNodesWithContentDescription("classificações", substring = true)
            .fetchSemanticsNodes()
        assertTrue("Variante sem classificação não tem selo", badges.isEmpty())
    }

    @Test
    fun filtroCombinaFamiliaTipoESituacao() {
        var applied: RarityFilter? = null
        composeRule.setContent {
            DiecastTheme {
                RarityFilterSheet(
                    types = types(),
                    initial = RarityFilter(),
                    onDismiss = {},
                    onApply = { applied = it },
                )
            }
        }

        tap("Busca de tesouro")
        tap("Super Treasure Hunt (STH)")
        tap("Confirmada")
        tap("Aplicar")

        val filter = applied
        assertEquals(setOf(RarityFamily.TREASURE_HUNT), filter?.families)
        assertEquals(setOf("rarity-sth"), filter?.typeIds)
        assertEquals(setOf(RarityStatus.CONFIRMED), filter?.statuses)
    }

    @Test
    fun limparFiltrosEntregaFiltroVazio() {
        var applied: RarityFilter? = null
        composeRule.setContent {
            DiecastTheme {
                RarityFilterSheet(
                    types = types(),
                    initial = RarityFilter(typeIds = setOf("rarity-sth")),
                    onDismiss = {},
                    onApply = { applied = it },
                )
            }
        }

        tap("Limpar filtros")

        assertEquals(RarityFilter(), applied)
    }

    @Test
    fun chipDoFiltroMostraContagemAtiva() {
        showCatalog(
            state = state().copy(
                variants = listOf(variant()),
                badges = mapOf("v1" to summary()),
                rarityFilter = RarityFilter(typeIds = setOf("rarity-sth")),
            ),
        )

        composeRule.onNodeWithContentDescription("Filtros ativos: 1").assertIsDisplayed()
    }

    @Test
    fun estadoVazioDoFiltroOfereceLimpar() {
        var cleared = false
        showCatalog(
            state = state().copy(
                variants = emptyList(),
                loading = false,
                rarityFilter = RarityFilter(typeIds = setOf("rarity-sth")),
            ),
            onClearRarityFilter = { cleared = true },
        )

        composeRule.onNodeWithText("Nenhuma variante atende à raridade e ao termo escolhidos.")
            .assertIsDisplayed()
        // Há dois botões: o do cabeçalho e o do estado vazio.
        composeRule.onAllNodesWithText("Limpar filtros")[1].assertIsDisplayed()
        composeRule.onAllNodesWithText("Limpar filtros")[1].performClick()

        assertTrue(cleared)
    }

    private fun showCatalog(
        state: CatalogUiState,
        onClearRarityFilter: () -> Unit = {},
    ) {
        composeRule.setContent {
            DiecastTheme {
                CatalogContent(
                    state = state,
                    onVariantClick = {},
                    onOpenExemplars = {},
                    onCreateEntry = {},
                    onClearRarityFilter = onClearRarityFilter,
                )
            }
        }
    }

    /** Rola quando o nó está num contêiner rolável; clica direto quando já está visível. */
    private fun tap(text: String) {
        val node = composeRule.onNodeWithText(text)
        runCatching { node.performScrollTo() }
        node.performClick()
    }

    private fun state() = CatalogUiState(
        variants = emptyList(),
        loading = false,
        rarityTypes = types(),
    )

    private fun variant() = VariantSummary(
        variantId = "v1",
        modelName = "Twin Mill",
        manufacturerName = "Mattel",
        colorName = "Vermelho",
        releaseYear = 2024,
        exemplarCount = 1,
        modelId = "m1",
    )

    private fun summary() = RaritySummary(
        variantId = "v1",
        badges = listOf(
            RarityBadge(
                typeId = "rarity-sth",
                typeName = "Super Treasure Hunt (STH)",
                typeCode = "STH",
                family = RarityFamily.TREASURE_HUNT,
                status = RarityStatus.CONFIRMED,
            ),
            RarityBadge(
                typeId = "rarity-th",
                typeName = "Treasure Hunt (TH)",
                typeCode = "TH",
                family = RarityFamily.TREASURE_HUNT,
                status = RarityStatus.REPORTED,
            ),
        ),
        strongestStatus = RarityStatus.CONFIRMED,
    )

    private fun types() = listOf(
        RarityType(
            id = "rarity-sth",
            code = "STH",
            name = "Super Treasure Hunt (STH)",
            family = RarityFamily.TREASURE_HUNT,
            targetScope = RarityTargetScope.VARIANT,
        ),
        RarityType(
            id = "rarity-chase",
            code = "CHASE",
            name = "Chase",
            family = RarityFamily.CHASE_SPECIAL,
            targetScope = RarityTargetScope.VARIANT,
        ),
    )
}
