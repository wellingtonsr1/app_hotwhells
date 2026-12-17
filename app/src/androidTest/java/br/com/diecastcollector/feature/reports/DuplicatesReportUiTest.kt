package br.com.diecastcollector.feature.reports

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import br.com.diecastcollector.testing.WindowSizeFrame
import br.com.diecastcollector.domain.model.CompositionOptionsBuilder
import br.com.diecastcollector.domain.model.DuplicatesFilter
import br.com.diecastcollector.domain.model.DuplicatesReportCalculator
import br.com.diecastcollector.domain.model.ReportExemplar
import br.com.diecastcollector.ui.theme.DiecastTheme
import com.google.common.truth.Truth.assertThat
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** RF04 Duplicatas disponíveis: estado vazio, grupo sem disponíveis e ficha (T026). */
@RunWith(AndroidJUnit4::class)
public class DuplicatesReportUiTest {

    @get:Rule
    public val composeRule = createComposeRule()

    @Test
    public fun estadoVazioSemDuplicatas() {
        val exemplars = listOf(
            exemplar("e1", "HW-1", "v1", offerAvailability = "SALE"),
            exemplar("e2", "HW-2", "v2", offerAvailability = null),
        )
        composeRule.setContent {
            DiecastTheme { StatefulDuplicates(exemplars = exemplars) }
        }

        scrollToText("Nenhum duplicado")
        composeRule.onNodeWithText("Nenhum duplicado").assertIsDisplayed()
        scrollToText("Quando você tiver mais de um exemplar da mesma variante, os repetidos aparecem aqui.")
        composeRule.onNodeWithText(
            "Quando você tiver mais de um exemplar da mesma variante, os repetidos aparecem aqui.",
        ).assertIsDisplayed()
        composeRule.onNodeWithTag(DuplicatesTags.metric("groups")).assertDoesNotExist()
        composeRule.onNodeWithTag(DuplicatesTags.group("v1")).assertDoesNotExist()
    }

    @Test
    public fun grupoComZeroDisponiveisMostraAvisoEExemplares() {
        val exemplars = listOf(
            exemplar("e1", "HW-1", "v1", offerAvailability = "UNAVAILABLE"),
            exemplar("e2", "HW-2", "v1", offerAvailability = null, status = "SOLD"),
        )
        composeRule.setContent {
            DiecastTheme { StatefulDuplicates(exemplars = exemplars) }
        }

        scrollToTag(DuplicatesTags.group("v1"))
        composeRule.onNodeWithTag(DuplicatesTags.group("v1")).assertIsDisplayed()
        composeRule.onNodeWithTag(DuplicatesTags.metric("groups")).assertIsDisplayed()
        composeRule.onNodeWithTag(DuplicatesTags.metric("available")).assertIsDisplayed()
        composeRule.onNodeWithText("Com exemplar disponível").assertExists()
        composeRule.onNodeWithText("Nenhum exemplar disponível").assertIsDisplayed()
        composeRule.onNodeWithText("Troca/Venda: Não disponível").assertExists()
        composeRule.onNodeWithText("Troca/Venda: Sem oferta").assertExists()
        composeRule.onNodeWithText("HW-1 · Lacrado").assertExists()
    }

    @Test
    public fun grupoDisponivelMostraPrecoPedidoNegociacaoEAbreFicha() {
        var opened: String? = null
        val exemplars = listOf(
            exemplar(
                "e1",
                "HW-1",
                "v1",
                offerAvailability = "SALE",
                askingPriceCents = 7000,
                negotiationType = "SALE",
                negotiationStatus = "OPEN",
            ),
            exemplar("e2", "HW-2", "v1", offerAvailability = "TRADE"),
        )
        composeRule.setContent {
            DiecastTheme {
                StatefulDuplicates(exemplars = exemplars, onOpenExemplar = { opened = it })
            }
        }

        scrollToTag(DuplicatesTags.group("v1"))
        composeRule.onNodeWithTag(DuplicatesTags.metric("groups")).assertIsDisplayed()
        composeRule.onNodeWithText("Preço pedido na oferta: R$ 70,00").assertExists()
        composeRule.onNodeWithText("Negociação ativa: Venda").assertExists()
        scrollToTag(DuplicatesTags.exemplar("e1"))
        composeRule.onNodeWithTag(DuplicatesTags.exemplar("e1")).performClick()

        assertThat(opened).isEqualTo("e1")
    }

    @Test
    public fun exportacaoVisivelCompactaComFonte200EExpandida() {
        val width = mutableStateOf(360.dp)
        val fontScale = mutableStateOf(2f)
        val exemplars = listOf(
            exemplar("e1", "HW-1", "v1", offerAvailability = "SALE"),
            exemplar("e2", "HW-2", "v1", offerAvailability = null),
        )
        composeRule.setContent {
            DiecastTheme {
                WindowSizeFrame(width = width.value, height = 600.dp, fontScale = fontScale.value) {
                    StatefulDuplicates(exemplars = exemplars)
                }
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag(DuplicatesTags.LIST)
            .performScrollToNode(hasTestTag(DuplicatesTags.EXPORT))
        composeRule.onNodeWithTag(DuplicatesTags.EXPORT)
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)

        width.value = 1000.dp
        fontScale.value = 1f
        composeRule.waitForIdle()
        composeRule.onNodeWithTag(DuplicatesTags.LIST)
            .performScrollToNode(hasTestTag(DuplicatesTags.EXPORT))
        composeRule.onNodeWithTag(DuplicatesTags.EXPORT).assertIsDisplayed()
    }

    private fun scrollToTag(tag: String) {
        composeRule.onNodeWithTag(DuplicatesTags.LIST).performScrollToNode(hasTestTag(tag))
    }

    private fun scrollToText(text: String) {
        composeRule.onNodeWithTag(DuplicatesTags.LIST).performScrollToNode(hasText(text))
    }

    @Composable
    private fun StatefulDuplicates(
        exemplars: List<ReportExemplar>,
        onOpenExemplar: (String) -> Unit = {},
    ) {
        var filter by remember { mutableStateOf(DuplicatesFilter()) }
        val report = remember(exemplars, filter) {
            DuplicatesReportCalculator.build(exemplars, filter)
        }
        val options = remember(exemplars) { CompositionOptionsBuilder.from(exemplars, emptyList()) }
        DuplicatesContent(
            state = DuplicatesUiState(
                loading = false,
                baseIsEmpty = false,
                filter = filter,
                options = options,
                report = report,
            ),
            onBack = {},
            onFilterChange = { filter = it },
            onClearFilters = { filter = DuplicatesFilter() },
            onOpenExemplar = onOpenExemplar,
        )
    }

    private fun exemplar(
        id: String,
        code: String,
        variantId: String,
        offerAvailability: String?,
        askingPriceCents: Long? = null,
        negotiationType: String? = null,
        negotiationStatus: String? = null,
        status: String = "OWNED",
    ): ReportExemplar = ReportExemplar(
        exemplarId = id,
        internalCode = code,
        modelId = "cm1",
        modelName = "Twin Mill",
        manufacturerId = "mf1",
        manufacturerName = "Hot Wheels",
        seriesId = "s1",
        seriesName = "Mainline",
        scale = "1:64",
        variantId = variantId,
        colorName = "Vermelho",
        releaseYear = 2024,
        condition = if (id == "e1") "SEALED" else "LOOSE",
        status = status,
        offerAvailability = offerAvailability,
        offerAskingPriceCents = askingPriceCents,
        activeNegotiationType = negotiationType,
        activeNegotiationStatus = negotiationStatus,
    )
}
