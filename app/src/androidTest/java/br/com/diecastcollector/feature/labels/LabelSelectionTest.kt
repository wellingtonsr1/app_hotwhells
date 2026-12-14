package br.com.diecastcollector.feature.labels

import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import br.com.diecastcollector.domain.label.LabelItem
import br.com.diecastcollector.domain.label.LabelType
import com.google.common.truth.Truth.assertThat
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Seleção para o lote de etiquetas (T031, T02, T07, T15).
 *
 * A tela é sem estado: recebe a lista, a seleção e as cópias, e devolve intenções. Assim o
 * teste cobre o que o usuário vê e toca sem depender de banco nem de Hilt.
 */
@RunWith(AndroidJUnit4::class)
public class LabelSelectionTest {

    @get:Rule
    public val compose = createComposeRule()

    private fun itens(quantidade: Int): List<LabelItem> = (1..quantidade).map { indice ->
        LabelItem(
            type = LabelType.EXEMPLAR,
            entityId = "00000000-0000-4000-8000-%012d".format(indice),
            code = "HW-%06d".format(indice),
            name = "Porsche 911 $indice",
            manufacturer = "Bburago",
        )
    }

    private fun estado(
        itens: List<LabelItem> = itens(30),
        selecionados: List<String> = itens.map { it.entityId },
        copias: Map<String, Int> = emptyMap(),
        preset: List<String> = emptyList(),
    ): LabelsUiState = LabelsUiState(
        available = itens,
        selectedIds = selecionados,
        copiesById = copias,
        presetIds = preset,
    )

    private fun mostra(state: LabelsUiState, onPreview: () -> Unit = {}) {
        compose.setContent {
            LabelSelectionContent(
                state = state,
                onToggle = {},
                onCopiesChange = { _, _ -> },
                onPreview = onPreview,
                onBack = {},
            )
        }
    }

    @Test
    public fun trintaItensSelecionadosDaoTrintaEtiquetas() {
        mostra(estado())

        compose.onNodeWithTag("labels_total").assertTextEquals("30 etiquetas")
        compose.onNodeWithTag("labels_preview").assertIsEnabled()
    }

    @Test
    public fun copiasDoMesmoItemSomamNoTotal() {
        val itens = itens(3)
        mostra(
            LabelsUiState(
                available = itens,
                selectedIds = itens.map { it.entityId },
                copiesById = mapOf(itens[0].entityId to 3),
            ),
        )

        compose.onNodeWithTag("labels_total").assertTextEquals("5 etiquetas")
    }

    @Test
    public fun repeticaoDoMesmoRegistroEAvisada() {
        val itens = itens(2)
        mostra(
            LabelsUiState(
                available = itens,
                selectedIds = itens.map { it.entityId },
                presetIds = listOf(itens[0].entityId),
            ),
        )

        compose.onNodeWithTag("labels_repeat_warning").assertExists()
    }

    @Test
    public fun removerItemNaoSaiDaTela() {
        val itens = itens(3)
        var selecionados = itens.map { it.entityId }
        val acoes = mutableListOf<String>()

        compose.setContent {
            LabelSelectionContent(
                state = LabelsUiState(available = itens, selectedIds = selecionados),
                onToggle = { id ->
                    acoes += id
                    selecionados = selecionados - id
                },
                onCopiesChange = { _, _ -> },
                onPreview = {},
                onBack = {},
            )
        }

        compose.onNodeWithText("Porsche 911 1").performClick()

        assertThat(acoes).containsExactly(itens[0].entityId)
        // A tela continua aberta: o título e o total seguem visíveis.
        compose.onNodeWithText("Etiquetas").assertExists()
        compose.onNodeWithTag("labels_total").assertExists()
    }

    @Test
    public fun selecaoVaziaDesabilitaAPrevia() {
        mostra(LabelsUiState(available = itens(3), selectedIds = emptyList()))

        compose.onNodeWithTag("labels_total").assertTextEquals("0 etiquetas")
        compose.onNodeWithTag("labels_preview").assertIsNotEnabled()
    }

    @Test
    public fun botaoDePreviaDisparaAAcao() {
        var pediu = false
        mostra(estado(itens(1)), onPreview = { pediu = true })

        compose.onNodeWithTag("labels_preview").performClick()

        assertThat(pediu).isTrue()
    }
}
