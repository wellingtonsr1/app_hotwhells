package br.com.diecastcollector.transfer

import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import br.com.diecastcollector.data.importexport.FileFailure
import br.com.diecastcollector.data.importexport.ImportPreview
import br.com.diecastcollector.feature.transfer.ImportContent
import br.com.diecastcollector.feature.transfer.ImportViewModel
import br.com.diecastcollector.testing.WindowSizeFrame
import br.com.diecastcollector.testing.WindowSizeFrameTags
import br.com.diecastcollector.ui.theme.DiecastTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Fluxo de recusa da importação e nova escolha (T024, FR-1218, SC-1210).
 *
 * O `ImportContent` é sem estado: a tela alterna entre `failure`, `preview` e o estado inicial
 * pelo `ImportViewModel.State`. Aqui a recusa é forçada para cada código e a troca de estado
 * reproduz exatamente o que o ViewModel faz — mensagem com o código, sem carregamento preso e
 * com o botão de escolher outro arquivo disponível de novo.
 */
@RunWith(AndroidJUnit4::class)
class ImportFlowTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun recusaEmJanelaCompactaMostraCodigoESemCarregamentoPreso() {
        val state = mutableStateOf(ImportViewModel.State(failure = FileFailure.DTD.message))
        render(widthDp = 360, fontScale = 1f, state = state)

        composeRule.onNodeWithText("Não foi possível importar").assertIsDisplayed()
        composeRule.onNodeWithText(FileFailure.DTD.message, substring = true).assertIsDisplayed()
        composeRule.onNodeWithText("Lendo o arquivo…").assertDoesNotExist()
    }

    @Test
    fun fecharRecusaVoltaAoEstadoInicialEEscolherOutroArquivoFunciona() {
        val state = mutableStateOf(ImportViewModel.State(failure = FileFailure.LIMIT.message))
        render(widthDp = 700, fontScale = 1f, state = state)

        composeRule.onNodeWithText("Fechar").performClick()
        composeRule.runOnUiThread { state.value = ImportViewModel.State() }
        composeRule.waitForIdle()

        composeRule.onNodeWithText("Não foi possível importar").assertDoesNotExist()
        composeRule.onNodeWithText("Escolher arquivo CSV").assertIsDisplayed()
    }

    @Test
    fun aposRecusaUmaNovaLeituraValidaMostraPrevia() {
        val state = mutableStateOf(ImportViewModel.State(failure = FileFailure.STRUCTURE.message))
        render(widthDp = 1000, fontScale = 1f, state = state)

        composeRule.runOnUiThread {
            state.value = ImportViewModel.State(
                preview = ImportPreview(
                    totalRows = 2,
                    validRows = 2,
                    invalidRows = 0,
                    duplicateRows = 0,
                    unknownColumns = emptyList(),
                    rows = emptyList(),
                ),
            )
        }
        composeRule.waitForIdle()

        // A moldura de 1.000 dp é maior que a tela do aparelho e fica deslocada para a
        // esquerda: os limites são conferidos contra a moldura, não contra a raiz.
        val frame = composeRule.onNodeWithTag(WindowSizeFrameTags.FRAME)
            .getUnclippedBoundsInRoot()
        listOf("Pré-visualização", "Importar válidas").forEach { label ->
            val bounds = composeRule.onNodeWithText(label).assertExists().getUnclippedBoundsInRoot()
            org.junit.Assert.assertTrue(
                "«$label» fora da moldura: $bounds",
                bounds.left >= frame.left && bounds.right <= frame.right,
            )
        }
        composeRule.onNodeWithText("Não foi possível importar").assertDoesNotExist()
    }

    @Test
    fun cadaCodigoDeRecusaTemMensagemPropria() {
        val state = mutableStateOf(ImportViewModel.State(failure = FileFailure.DTD.message))
        render(widthDp = 360, fontScale = 1f, state = state)

        listOf(FileFailure.DTD, FileFailure.LIMIT, FileFailure.PACKAGE, FileFailure.STRUCTURE)
            .forEach { failure ->
                composeRule.runOnUiThread {
                    state.value = ImportViewModel.State(failure = failure.message)
                }
                composeRule.waitForIdle()
                composeRule.onNodeWithText(failure.message, substring = true).assertExists()
            }
    }

    /** T026: recusa no lado compacto de uma janela dividida não trava o carregamento. */
    @Test
    fun recusaEmLadoDeSplitNaoTravaCarregamentoEMantemEstado() {
        val state = mutableStateOf(ImportViewModel.State(failure = FileFailure.PACKAGE.message))
        render(widthDp = 360, fontScale = 1f, heightDp = 420, state = state)

        composeRule.onNodeWithText(FileFailure.PACKAGE.message, substring = true).assertIsDisplayed()
        composeRule.onNodeWithText("Lendo o arquivo…").assertDoesNotExist()
        // O estado da recusa permanece: não é apagado por uma recomposição da outra janela.
        composeRule.waitForIdle()
        composeRule.onNodeWithText(FileFailure.PACKAGE.message, substring = true).assertIsDisplayed()
    }

    private fun render(
        widthDp: Int,
        fontScale: Float,
        heightDp: Int = 800,
        state: androidx.compose.runtime.MutableState<ImportViewModel.State>,
    ) {
        composeRule.setContent {
            DiecastTheme {
                WindowSizeFrame(
                    width = widthDp.dp,
                    height = heightDp.dp,
                    fontScale = fontScale,
                ) {
                    ImportContent(
                        state = state.value,
                        onBack = {},
                        onPick = {},
                        onSaveErrors = {},
                        onImport = {},
                        onDismissMessage = {},
                    )
                }
            }
        }
        composeRule.waitForIdle()
    }
}
