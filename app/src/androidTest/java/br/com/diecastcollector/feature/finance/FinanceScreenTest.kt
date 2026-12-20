package br.com.diecastcollector.feature.finance

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.dp
import br.com.diecastcollector.domain.model.FinanceSummary
import br.com.diecastcollector.domain.model.FinancialDisposal
import br.com.diecastcollector.domain.model.FinancialHistory
import br.com.diecastcollector.domain.model.MoneyCents
import br.com.diecastcollector.domain.model.NegotiationType
import br.com.diecastcollector.domain.model.PeriodSpending
import br.com.diecastcollector.domain.model.SpendingSlice
import br.com.diecastcollector.testing.WindowSizeFrame
import br.com.diecastcollector.ui.theme.DiecastTheme
import java.time.Instant
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/**
 * Tela de finanças (T095/T096, FR-077–FR-086) e spec 032.
 *
 * O que a tela não pode errar: estimado sempre rotulado como estimativa do colecionador,
 * custo médio dizendo quantos ficaram fora, a diferença podendo ser negativa, nenhum mês
 * duplicado e todos os agrupamentos acessíveis pelo seletor.
 */
class FinanceScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun baseState(
        summary: FinanceSummary = FinanceSummary(
            investedCents = 100_000,
            estimatedCents = 80_000,
            ownedExemplars = 6,
            exemplarsWithValue = 4,
            exemplarsWithoutValuation = 2,
            latestValuationDate = "2026-11-15",
        ),
        byManufacturer: List<SpendingSlice> = listOf(SpendingSlice("Mattel", 60_000)),
        bySeries: List<SpendingSlice> = listOf(SpendingSlice("Car Culture", 60_000)),
        byCollection: List<SpendingSlice> = listOf(SpendingSlice(null, 40_000)),
        byMonth: List<PeriodSpending> = listOf(PeriodSpending("2026-11", 70_000)),
        history: FinancialHistory = FinancialHistory(
            entries = listOf(
                FinancialDisposal(
                    negotiationId = "n1",
                    exemplarId = "e1",
                    internalCode = "HW-0001",
                    manufacturerName = "Mattel",
                    modelName = "Twin Mill",
                    type = NegotiationType.SALE,
                    closedAt = Instant.parse("2026-11-20T12:00:00Z"),
                    amount = MoneyCents(15_000),
                    counterparty = "Ana",
                ),
            ),
        ),
        fromText: String = "",
        toText: String = "",
    ) = FinanceUiState(
        summary = summary,
        byManufacturer = byManufacturer,
        bySeries = bySeries,
        byCollection = byCollection,
        byMonth = byMonth,
        history = history,
        fromText = fromText,
        toText = toText,
        loading = false,
    )

    @Test
    fun mostraResumoAgrupamentosEPeriodo() {
        composeRule.setContent {
            DiecastTheme {
                FinanceContent(
                    state = baseState(),
                    onFromChange = {},
                    onToChange = {},
                    onApplyPeriod = {},
                    onClearPeriod = {},
                )
            }
        }

        composeRule.onNodeWithText("Financeiro").assertIsDisplayed()
        composeRule.onNodeWithText("Resumo financeiro").assertIsDisplayed()
        composeRule.onNodeWithText("R$ 1.000,00").assertIsDisplayed()
        composeRule.onNodeWithText("-R$ 200,00").assertIsDisplayed()
        composeRule.onNodeWithText("R$ 250,00").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText(
            "Estimativa do colecionador — não é preço de mercado.",
        ).performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Avaliações até 15/11/2026.")
            .performScrollTo()
            .assertIsDisplayed()

        composeRule.onNodeWithText("Gastos por grupo").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Fabricante").assertIsDisplayed()
        composeRule.onNodeWithText("Mattel").performScrollTo().assertIsDisplayed()

        composeRule.onNodeWithTag("finance-group-SERIES").performClick()
        composeRule.onNodeWithText("Car Culture").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("finance-group-COLLECTION").performClick()
        composeRule.onNodeWithText("Sem coleção").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("11/2026").performScrollTo().assertIsDisplayed()

        // T097: vendas ficam fora do investido, em bloco próprio e com o valor recebido.
        composeRule.onNodeWithText("Vendas e trocas").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Total em vendas").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("R$ 150,00").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Contraparte: Ana", substring = true)
            .performScrollTo()
            .assertIsDisplayed()
        composeRule.onNodeWithText("Venda").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText(
            "Vendas e trocas ficam fora do investido; o custo histórico de aquisição não muda.",
        ).performScrollTo().assertIsDisplayed()
    }

    @Test
    fun mesApareceUmaVezSemDuplicidade() {
        composeRule.setContent {
            DiecastTheme {
                FinanceContent(
                    state = baseState(
                        byMonth = listOf(PeriodSpending("2026-11", 70_000)),
                    ),
                    onFromChange = {},
                    onToChange = {},
                    onApplyPeriod = {},
                    onClearPeriod = {},
                )
            }
        }

        composeRule.onAllNodesWithText("11/2026").assertCountEquals(1)
        composeRule.onNodeWithTag("finance-month-2026-11")
            .performScrollTo()
            .assertIsDisplayed()
    }

    @Test
    fun seletorDeGrupoMostraPercentualEBotaoVerTodos() {
        val slices = listOf(
            SpendingSlice("A", 60_000),
            SpendingSlice("B", 40_000),
            SpendingSlice("C", 0),
            SpendingSlice("D", 0),
            SpendingSlice("E", 0),
            SpendingSlice("F", 0),
        )
        composeRule.setContent {
            DiecastTheme {
                FinanceContent(
                    state = baseState(byManufacturer = slices),
                    onFromChange = {},
                    onToChange = {},
                    onApplyPeriod = {},
                    onClearPeriod = {},
                )
            }
        }

        composeRule.onNodeWithText("Gastos por grupo").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("60,0%").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("40,0%").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("finance-see-all-group").performScrollTo().performClick()
        composeRule.onNodeWithText("F").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("finance-see-all-group").performScrollTo().performClick()

        composeRule.onNodeWithTag("finance-group-SERIES").performScrollTo().performClick()
        composeRule.onNodeWithText("Car Culture").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun grupoSemDadosMostraEstadoVazioEspecifico() {
        composeRule.setContent {
            DiecastTheme {
                FinanceContent(
                    state = baseState(byManufacturer = emptyList()),
                    onFromChange = {},
                    onToChange = {},
                    onApplyPeriod = {},
                    onClearPeriod = {},
                )
            }
        }

        composeRule.onNodeWithText("Nenhum gasto por fabricante")
            .performScrollTo()
            .assertIsDisplayed()
        composeRule.onNodeWithText(
            "Nenhuma aquisição com valor foi encontrada para os fabricantes.",
        ).performScrollTo().assertIsDisplayed()
    }

    @Test
    fun percentualComTotalZeroMostraTracoSemBarra() {
        composeRule.setContent {
            DiecastTheme {
                FinanceContent(
                    state = baseState(
                        byManufacturer = listOf(SpendingSlice("Zero", 0)),
                    ),
                    onFromChange = {},
                    onToChange = {},
                    onApplyPeriod = {},
                    onClearPeriod = {},
                )
            }
        }

        composeRule.onNodeWithText("—").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun periodoMostraPresetsDialogoEData() {
        var from = ""
        var to = ""
        var applied = false
        composeRule.setContent {
            DiecastTheme {
                FinanceContent(
                    state = baseState(fromText = "01/12/2026", toText = "20/12/2026"),
                    onFromChange = { from = it },
                    onToChange = { to = it },
                    onApplyPeriod = { applied = true },
                    onClearPeriod = {},
                )
            }
        }

        composeRule.onNodeWithTag("finance-period-card").performScrollTo()
        composeRule.onNodeWithText("Este mês").assertIsDisplayed()
        composeRule.onNodeWithText("Mês passado").assertIsDisplayed()
        composeRule.onNodeWithTag("finance-preset-last3")
            .performScrollTo()
            .assertIsDisplayed()
        composeRule.onNodeWithTag("finance-preset-thisMonth")
            .performScrollTo()
            .performClick()
        composeRule.runOnIdle {
            assertTrue(from.isNotBlank())
            assertTrue(to.isNotBlank())
            assertTrue(applied)
        }

        composeRule.onNodeWithTag("finance-period-card").performScrollTo().performClick()
        composeRule.onNodeWithText("DE").assertIsDisplayed()
        composeRule.onNodeWithText("ATÉ").assertIsDisplayed()
        applied = false
        composeRule.onNodeWithText("Aplicar").performClick()
        composeRule.runOnIdle { assertTrue(applied) }
    }

    @Test
    fun periodoVazioDiferenciaFiltroDeAusenciaDeDados() {
        composeRule.setContent {
            DiecastTheme {
                FinanceContent(
                    state = baseState(
                        byMonth = emptyList(),
                        fromText = "01/12/2026",
                        toText = "20/12/2026",
                    ),
                    onFromChange = {},
                    onToChange = {},
                    onApplyPeriod = {},
                    onClearPeriod = {},
                )
            }
        }

        composeRule.onNodeWithText("Nenhum gasto no período")
            .performScrollTo()
            .assertIsDisplayed()
        composeRule.onNodeWithText(
            "Nenhuma aquisição com valor atende ao período selecionado.",
        ).performScrollTo().assertIsDisplayed()
    }

    @Test
    fun verRelatorioCompletoAcionaNavegacao() {
        var opened = false
        composeRule.setContent {
            DiecastTheme {
                FinanceContent(
                    state = baseState(),
                    onFromChange = {},
                    onToChange = {},
                    onApplyPeriod = {},
                    onClearPeriod = {},
                    onOpenSpendingReport = { opened = true },
                )
            }
        }

        composeRule.onNodeWithTag("finance-open-report")
            .performScrollTo()
            .performClick()
        composeRule.runOnIdle { assertTrue(opened) }
    }

    @Test
    fun historicoComMaisDeCincoItensPermiteVerTodosERecolher() {
        val entries = (1..6).map { index ->
            FinancialDisposal(
                negotiationId = "n$index",
                exemplarId = "e$index",
                internalCode = "HW-000$index",
                manufacturerName = "Mattel",
                modelName = "Twin Mill",
                type = NegotiationType.SALE,
                closedAt = Instant.parse("2026-11-20T12:00:00Z"),
                amount = MoneyCents(10_000),
            )
        }
        composeRule.setContent {
            DiecastTheme {
                FinanceContent(
                    state = baseState(history = FinancialHistory(entries = entries)),
                    onFromChange = {},
                    onToChange = {},
                    onApplyPeriod = {},
                    onClearPeriod = {},
                )
            }
        }

        composeRule.onNodeWithTag("finance-see-all-history")
            .performScrollTo()
            .performClick()
        composeRule.onNodeWithText("HW-0006", substring = true)
            .performScrollTo()
            .assertIsDisplayed()
        composeRule.onNodeWithText("Recolher").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("finance-see-all-history")
            .performScrollTo()
            .performClick()
        composeRule.onNodeWithText("Ver todos (6)").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun historicoVazioMostraMensagemAtual() {
        composeRule.setContent {
            DiecastTheme {
                FinanceContent(
                    state = baseState(history = FinancialHistory()),
                    onFromChange = {},
                    onToChange = {},
                    onApplyPeriod = {},
                    onClearPeriod = {},
                )
            }
        }

        composeRule.onNodeWithText("Nenhuma venda ou troca concluída.")
            .performScrollTo()
            .assertIsDisplayed()
    }

    /**
     * T331 (FR-310): um fabricante de 40 caracteres não pode empurrar o valor para fora
     * da tela em 360 dp com fonte 200%. O rótulo cede largura e trunca em duas linhas.
     */
    @Test
    fun fabricanteLongoNaoEmpurraOValorParaForaEm360ComFonteDobrada() {
        val fabricante = "FabricanteComNomeMuitoLongoParaTeste123"
        composeRule.setContent {
            DiecastTheme {
                WindowSizeFrame(width = 360.dp, fontScale = 2f) {
                    FinanceContent(
                        state = FinanceUiState(
                            summary = FinanceSummary(
                                investedCents = 100_000,
                                estimatedCents = 80_000,
                                ownedExemplars = 6,
                                exemplarsWithValue = 4,
                                exemplarsWithoutValuation = 2,
                                latestValuationDate = "2026-11-15",
                            ),
                            byManufacturer = listOf(SpendingSlice(fabricante, 123_456)),
                            loading = false,
                        ),
                        onFromChange = {},
                        onToChange = {},
                        onApplyPeriod = {},
                        onClearPeriod = {},
                    )
                }
            }
        }

        val valor = composeRule.onNodeWithText("R$ 1.234,56")
            .performScrollTo()
            .assertExists()
            .getUnclippedBoundsInRoot()

        assertTrue(
            "O valor saiu da tela: ${valor.left}..${valor.right}",
            valor.right.value <= 360f,
        )
    }
}
