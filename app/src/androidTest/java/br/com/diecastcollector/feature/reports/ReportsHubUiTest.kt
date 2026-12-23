package br.com.diecastcollector.feature.reports

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import br.com.diecastcollector.data.importexport.ReportFormat
import br.com.diecastcollector.data.repository.InventoryReport
import br.com.diecastcollector.ui.theme.DiecastTheme
import com.google.common.truth.Truth.assertThat
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Hub de Relatórios: duas áreas, cinco cartões analíticos e exportação preservada. */
@RunWith(AndroidJUnit4::class)
public class ReportsHubUiTest {

    @get:Rule
    public val composeRule = createComposeRule()

    @Test
    public fun hubMostraAsDuasAreasEOsCincoRelatorios() {
        composeRule.setContent {
            DiecastTheme {
                ReportsHubContent(
                    state = ReportsViewModel.State(),
                    selectedFormat = ReportFormat.PDF,
                    onSelectFormat = {},
                    onBack = {},
                    onOpenReport = {},
                    onGenerate = {},
                    onDismissMessage = {},
                )
            }
        }

        composeRule.onNodeWithText("Relatórios").assertIsDisplayed()
        composeRule.onNodeWithText("Relatórios analíticos").assertIsDisplayed()
        listOf(
            "Composição da coleção",
            "Miniaturas mais caras",
            "Gastos por período",
            "Modelos mais valorizados",
            "Coleção completa versus incompleta",
        ).forEach { title ->
            composeRule.onNodeWithText(title).performScrollTo().assertIsDisplayed()
        }
        composeRule.onNodeWithText("Duplicatas disponíveis").assertDoesNotExist()
        composeRule.onNodeWithText("Inventário").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Exportar inventário").performScrollTo().assertIsDisplayed()
    }

    @Test
    public fun cartaoAbreORelatorioCorrespondente() {
        var opened: ReportKind? = null
        composeRule.setContent {
            DiecastTheme {
                ReportsHubContent(
                    state = ReportsViewModel.State(),
                    selectedFormat = ReportFormat.PDF,
                    onSelectFormat = {},
                    onBack = {},
                    onOpenReport = { kind -> opened = kind },
                    onGenerate = {},
                    onDismissMessage = {},
                )
            }
        }

        composeRule.onNodeWithText("Miniaturas mais caras").performScrollTo().performClick()
        assertThat(opened).isEqualTo(ReportKind.PRICIEST)
    }

    @Test
    public fun geracaoEmAndamentoMostraProgressoPertoDoBotao() {
        composeRule.setContent {
            DiecastTheme {
                ReportsHubContent(
                    state = ReportsViewModel.State(busy = true),
                    selectedFormat = ReportFormat.PDF,
                    onSelectFormat = {},
                    onBack = {},
                    onOpenReport = {},
                    onGenerate = {},
                    onDismissMessage = {},
                )
            }
        }

        composeRule.onNodeWithText("Gerando inventário…").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Exportar inventário").performScrollTo().assertIsNotEnabled()
    }

    @Test
    public fun sucessoMostraDialogoComONomeDoArquivo() {
        val state = ReportsViewModel.State(
            created = InventoryReport(
                bytes = ByteArray(0),
                format = ReportFormat.PDF,
                fileName = "colecao-inventario-20261223-112116.pdf",
                totalExemplares = 289,
            ),
        )
        var dismissed = false
        composeRule.setContent {
            DiecastTheme {
                ReportsHubContent(
                    state = state,
                    selectedFormat = ReportFormat.PDF,
                    onSelectFormat = {},
                    onBack = {},
                    onOpenReport = {},
                    onGenerate = {},
                    onDismissMessage = { dismissed = true },
                )
            }
        }

        composeRule.onNodeWithText("Inventário gerado").assertIsDisplayed()
        composeRule.onNodeWithText("Arquivo: colecao-inventario-20261223-112116.pdf").assertIsDisplayed()
        composeRule.onNodeWithText("Fechar").performClick()
        assertThat(dismissed).isTrue()
    }

    @Test
    public fun falhaMostraDialogoComOMotivo() {
        composeRule.setContent {
            DiecastTheme {
                ReportsHubContent(
                    state = ReportsViewModel.State(failure = "Sem espaço no aparelho."),
                    selectedFormat = ReportFormat.CSV,
                    onSelectFormat = {},
                    onBack = {},
                    onOpenReport = {},
                    onGenerate = {},
                    onDismissMessage = {},
                )
            }
        }

        composeRule.onNodeWithText("Não foi possível gerar o inventário").assertIsDisplayed()
        composeRule.onNodeWithText("Sem espaço no aparelho.").assertIsDisplayed()
        composeRule.onNodeWithText("Fechar").assertIsDisplayed()
    }

    @Test
    public fun cancelamentoDoSeletorMostraDialogoDeAviso() {
        composeRule.setContent {
            DiecastTheme {
                ReportsHubContent(
                    state = ReportsViewModel.State(cancelled = true),
                    selectedFormat = ReportFormat.XLSX,
                    onSelectFormat = {},
                    onBack = {},
                    onOpenReport = {},
                    onGenerate = {},
                    onDismissMessage = {},
                )
            }
        }

        composeRule.onNodeWithText("Geração cancelada").assertIsDisplayed()
        composeRule.onNodeWithText("Fechar").assertIsDisplayed()
    }
}
