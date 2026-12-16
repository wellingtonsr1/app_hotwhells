package br.com.diecastcollector.feature.catalog

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.dp
import br.com.diecastcollector.domain.model.Acquisition
import br.com.diecastcollector.domain.model.Condition
import br.com.diecastcollector.domain.model.ExemplarStatus
import br.com.diecastcollector.domain.model.IsoDate
import br.com.diecastcollector.domain.model.MoneyCents
import br.com.diecastcollector.domain.model.PackagingCondition
import br.com.diecastcollector.domain.model.Valuation
import br.com.diecastcollector.domain.model.VariantSummary
import br.com.diecastcollector.ui.theme.DiecastTheme
import java.time.Instant
import java.time.LocalDate
import org.junit.Rule
import org.junit.Test

/**
 * Ficha somente leitura do exemplar (spec 024, FR-5001–FR-5008).
 *
 * O que o teste protege: a ficha mostra os dados (inclusive custo e avaliação), o resumo da
 * variante e os vazios, mas não expõe campo, chip ou botão de salvar; a edição fica no lápis.
 */
class ExemplarDetailScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun mostraCustoDaAquisicaoEValorEstimadoComRotulo() {
        val now = Instant.parse("2026-11-18T12:00:00Z")
        composeRule.setContent {
            DiecastTheme {
                ExemplarDetailContent(
                    state = ExemplarDetailUiState(
                        exemplarId = "e1",
                        internalCode = "HW-000001",
                        status = ExemplarStatus.OWNED,
                        condition = Condition.SEALED,
                        acquisition = Acquisition(
                            id = "a1",
                            exemplarId = "e1",
                            date = IsoDate(LocalDate.of(2026, 11, 2)),
                            price = MoneyCents(5900),
                            shipping = MoneyCents(1200),
                            store = "Loja do shopping",
                            createdAt = now,
                            updatedAt = now,
                        ),
                        valuations = listOf(
                            Valuation(
                                id = "val1",
                                exemplarId = "e1",
                                date = IsoDate(LocalDate.of(2026, 11, 10)),
                                value = MoneyCents(8500),
                                source = "Colecionador",
                                createdAt = now,
                            ),
                        ),
                        loading = false,
                    ),
                    contentPadding = PaddingValues(0.dp),
                )
            }
        }

        composeRule.onNodeWithText("Custo total: R$ 71,00").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Estimativa do colecionador — não é preço de mercado.")
            .performScrollTo()
            .assertIsDisplayed()
        composeRule.onNodeWithText("Valor estimado atual: R$ 85,00")
            .performScrollTo()
            .assertIsDisplayed()
    }

    @Test
    fun fichaESomenteLeituraESemCamposOuSalvar() {
        exemplar()
        // Nenhum campo/chip da edição e nenhum botão de salvar.
        composeRule.onNodeWithText("Salvar alterações").assertDoesNotExist()
        composeRule.onNodeWithText("Lacrado").assertDoesNotExist()
        composeRule.onNodeWithText("Lacrada").assertDoesNotExist()
        // Valores de leitura.
        composeRule.onNodeWithText("Solto").assertExists()
        composeRule.onNodeWithText("Não informada").assertExists()
        composeRule.onNodeWithText("Não informado").assertExists()
        // Ação de edição (lápis) com rótulo acessível.
        composeRule.onNodeWithContentDescription("Editar exemplar").assertHasClickAction()
        composeRule.onNodeWithTag("exemplar_edit").assertHasClickAction()
        composeRule.onNodeWithText("Etiqueta").assertExists()
    }

    @Test
    fun mostraResumoDaVarianteESemFotos() {
        composeRule.setContent {
            DiecastTheme {
                ExemplarDetailContent(
                    state = ExemplarDetailUiState(
                        exemplarId = "e1",
                        internalCode = "HW-000001",
                        status = ExemplarStatus.OWNED,
                        condition = Condition.LOOSE,
                        loading = false,
                        variantSummary = VariantSummary(
                            variantId = "v1",
                            modelName = "Camaro",
                            manufacturerName = "Hot Wheels",
                            colorName = "Vermelho",
                            releaseYear = 2024,
                            exemplarCount = 1,
                            primaryPhotoPath = null,
                        ),
                    ),
                    contentPadding = PaddingValues(0.dp),
                )
            }
        }

        composeRule.onNodeWithText("Camaro").assertExists()
        composeRule.onNodeWithText("Vermelho · 2024").assertExists()
        composeRule.onNodeWithTag("photos_empty").performScrollTo().assertExists()
        composeRule.onNodeWithText("Sem fotos").assertExists()
    }

    private fun exemplar() {
        composeRule.setContent {
            DiecastTheme {
                ExemplarDetailContent(
                    state = ExemplarDetailUiState(
                        exemplarId = "e1",
                        internalCode = "HW-000001",
                        status = ExemplarStatus.OWNED,
                        condition = Condition.LOOSE,
                        packagingCondition = null,
                        notes = "",
                        loading = false,
                    ),
                    contentPadding = PaddingValues(0.dp),
                )
            }
        }
    }
}
