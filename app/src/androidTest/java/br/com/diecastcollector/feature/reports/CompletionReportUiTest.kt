package br.com.diecastcollector.feature.reports

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertTextContains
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
import br.com.diecastcollector.domain.model.CollectionItemStatus
import br.com.diecastcollector.domain.model.CollectionReportStatus
import br.com.diecastcollector.domain.model.CompletionCollectionSource
import br.com.diecastcollector.domain.model.CompletionReportCalculator
import br.com.diecastcollector.domain.model.CompletionSeries
import br.com.diecastcollector.domain.model.CompletionSortOrder
import br.com.diecastcollector.domain.model.CompletionSource
import br.com.diecastcollector.ui.theme.DiecastTheme
import com.google.common.truth.Truth.assertThat
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** RF06 Coleção completa versus incompleta: filtro, vazio e abertura da coleção (T034). */
@RunWith(AndroidJUnit4::class)
public class CompletionReportUiTest {

    @get:Rule
    public val composeRule = createComposeRule()

    @Test
    public fun mostraStatusPercentualESeriesSemDefinicao() {
        composeRule.setContent {
            DiecastTheme { StatefulCompletion() }
        }

        scrollToTag(CompletionTags.metric("complete"))
        composeRule.onNodeWithTag(CompletionTags.metric("complete")).assertIsDisplayed()
        composeRule.onNodeWithTag(CompletionTags.metric("incomplete")).assertExists()
        composeRule.onNodeWithTag(CompletionTags.metric("undefined")).assertExists()
        composeRule.onNodeWithTag(CompletionTags.metric("insufficient")).assertExists()
        composeRule.onNodeWithText("Completas").assertExists()
        scrollToTag(CompletionTags.collection("c1"))
        composeRule.onNodeWithTag(CompletionTags.collection("c1")).assertExists()
        composeRule.onNodeWithText("Conclusão: 100%").assertExists()
        scrollToText("Conclusão: 50%")
        composeRule.onNodeWithText("Conclusão: 50%").assertExists()
        scrollToText(
            "Evolução histórica não disponível: o app não registra histórico de completude. Lista de desejos não é item previsto de coleção.",
        )
        composeRule.onNodeWithText(
            "Evolução histórica não disponível: o app não registra histórico de completude. Lista de desejos não é item previsto de coleção.",
        ).assertExists()
        scrollToText("Matchbox · Premium")
        composeRule.onNodeWithText("Matchbox · Premium").assertExists()
    }

    @Test
    public fun filtroPorStatusEAberturaDaColecao() {
        var opened: String? = null
        composeRule.setContent {
            DiecastTheme { StatefulCompletion(onOpenCollection = { opened = it }) }
        }

        scrollToText("Limpar filtros")
        composeRule.onNodeWithText("Limpar filtros").assertIsNotEnabled()
        scrollToTag(CompletionTags.filterHeader("status"))
        composeRule.onNodeWithTag(CompletionTags.filter(CollectionReportStatus.INCOMPLETA))
            .assertDoesNotExist()
        composeRule.onNodeWithTag(CompletionTags.filterHeader("status")).performClick()
        composeRule.onNodeWithTag(CompletionTags.filter(CollectionReportStatus.INCOMPLETA))
            .performClick()
            .assertIsSelected()
        scrollToTag(CompletionTags.collection("c2"))
        composeRule.onNodeWithTag(CompletionTags.collection("c2")).assertExists()
        composeRule.onNodeWithTag(CompletionTags.collection("c1")).assertDoesNotExist()

        scrollToTag(CompletionTags.filter(CollectionReportStatus.DADOS_INSUFICIENTES))
        composeRule.onNodeWithTag(CompletionTags.filter(CollectionReportStatus.DADOS_INSUFICIENTES))
            .performClick()
        scrollToText("Nenhum resultado para os filtros.")
        composeRule.onNodeWithText("Nenhum resultado para os filtros.").assertIsDisplayed()

        scrollToTag(CompletionTags.filter(null))
        composeRule.onNodeWithTag(CompletionTags.filter(null)).performClick()
        scrollToTag(CompletionTags.openCollection("c1"))
        composeRule.onNodeWithTag(CompletionTags.openCollection("c1")).performClick()
        assertThat(opened).isEqualTo("c1")
    }

    @Test
    public fun filtrosRecolhemPreservamSelecaoEClearReinicia() {
        composeRule.setContent {
            DiecastTheme { StatefulCompletion() }
        }

        scrollToTag(CompletionTags.filterHeader("status"))
        composeRule.onNodeWithTag(CompletionTags.filterHeader("status"))
            .assertTextContains("Status da coleção", substring = true)
            .performClick()
        composeRule.onNodeWithTag(CompletionTags.filter(CollectionReportStatus.COMPLETA))
            .performClick()
            .assertIsSelected()
        composeRule.onNodeWithTag(CompletionTags.filterHeader("status"))
            .assertTextContains("Completa", substring = true)
            .assertTextContains("1 selecionado", substring = true)
        composeRule.onNodeWithTag(CompletionTags.filterHeader("status")).performClick()
        composeRule.onNodeWithTag(CompletionTags.filter(CollectionReportStatus.COMPLETA))
            .assertDoesNotExist()

        scrollToText("Limpar filtros")
        composeRule.onNodeWithText("Limpar filtros")
            .assertIsEnabled()
            .performClick()
        scrollToText("Limpar filtros")
        composeRule.onNodeWithText("Limpar filtros").assertIsNotEnabled()
        composeRule.onNodeWithText("1 selecionado").assertDoesNotExist()
        scrollToTag(CompletionTags.collection("c1"))
        composeRule.onNodeWithTag(CompletionTags.collection("c1")).assertExists()
    }

    @Test
    public fun exportacaoVisivelCompactaComFonte200EExpandida() {
        val width = mutableStateOf(360.dp)
        val fontScale = mutableStateOf(2f)
        composeRule.setContent {
            DiecastTheme {
                WindowSizeFrame(width = width.value, height = 600.dp, fontScale = fontScale.value) {
                    StatefulCompletion()
                }
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag(CompletionTags.LIST)
            .performScrollToNode(hasTestTag(CompletionTags.EXPORT))
        composeRule.onNodeWithTag(CompletionTags.EXPORT)
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)

        width.value = 1000.dp
        fontScale.value = 1f
        composeRule.waitForIdle()
        composeRule.onNodeWithTag(CompletionTags.LIST)
            .performScrollToNode(hasTestTag(CompletionTags.EXPORT))
        composeRule.onNodeWithTag(CompletionTags.EXPORT).assertIsDisplayed()
    }

    private fun scrollToTag(tag: String) {
        composeRule.onNodeWithTag(CompletionTags.LIST).performScrollToNode(hasTestTag(tag))
    }

    private fun scrollToText(text: String) {
        composeRule.onNodeWithTag(CompletionTags.LIST).performScrollToNode(hasText(text))
    }

    @Composable
    private fun StatefulCompletion(onOpenCollection: (String) -> Unit = {}) {
        var status by remember { mutableStateOf<CollectionReportStatus?>(null) }
        var order by remember { mutableStateOf(CompletionSortOrder.ALPHABETICAL) }
        val source = remember { sampleSource() }
        val report = remember(status, order) {
            CompletionReportCalculator.build(
                source = source,
                statusFilter = status,
                order = order,
            )
        }
        CompletionContent(
            state = CompletionUiState(
                loading = false,
                sourceIsEmpty = false,
                statusFilter = status,
                order = order,
                report = report,
            ),
            onBack = {},
            onSelectStatus = { status = it },
            onClearFilters = { status = null },
            onSelectOrder = { order = it },
            onOpenCollection = onOpenCollection,
        )
    }

    private fun sampleSource(): CompletionSource = CompletionSource(
        collections = listOf(
            CompletionCollectionSource(
                id = "c1",
                name = "Alfa",
                items = listOf(
                    item("i1", "c1", "v1", expected = 1, owned = 1),
                    item("i2", "c1", "v2", expected = 1, owned = 1),
                ),
                seriesIds = setOf("s1"),
            ),
            CompletionCollectionSource(
                id = "c2",
                name = "Zeta",
                items = listOf(
                    item("i3", "c2", "v3", expected = 2, owned = 1),
                ),
            ),
        ),
        series = listOf(
            CompletionSeries("s1", "Mainline", "Hot Wheels"),
            CompletionSeries("s2", "Premium", "Matchbox"),
        ),
    )

    private fun item(
        id: String,
        collectionId: String,
        variantId: String,
        expected: Int,
        owned: Int,
    ): CollectionItemStatus = CollectionItemStatus(
        itemId = id,
        collectionId = collectionId,
        variantId = variantId,
        label = "Modelo $id",
        expected = expected,
        ownedExemplars = owned,
    )
}
