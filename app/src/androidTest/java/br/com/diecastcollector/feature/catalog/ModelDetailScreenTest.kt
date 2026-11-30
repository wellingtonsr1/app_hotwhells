package br.com.diecastcollector.feature.catalog

import android.graphics.Bitmap
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.platform.app.InstrumentationRegistry
import br.com.diecastcollector.domain.model.RealVehicle
import br.com.diecastcollector.domain.model.VariantSummary
import br.com.diecastcollector.ui.theme.DiecastTheme
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/**
 * Tela do modelo (T813, FR-807–FR-810, FR-812, FR-816, FR-817, FR-819).
 *
 * O que precisa ficar provado é o que o usuário enxerga: o cabeçalho com os dados do modelo,
 * «não informado» onde falta campo, a lista com foto e contagem, o selo da variante de
 * origem e os quatro estados de borda. Nenhuma asserção de teste existente é alterada.
 */
class ModelDetailScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun cabecalhoMostraNomeFabricanteEscalaEVeiculoReal() {
        show(
            state().copy(
                bodyType = "Cupê",
                material = "Metal",
                countryOfManufacture = "EUA",
                notes = "Primeira edição",
                realVehicle = RealVehicle("rv1", "Plymouth", "Road Runner", 1970, "EUA"),
            ),
        )

        composeRule.onNodeWithText("Twin Mill").assertIsDisplayed()
        composeRule.onNodeWithText("Fabricante: Mattel").assertIsDisplayed()
        composeRule.onNodeWithText("Escala: 1:64").assertIsDisplayed()
        composeRule.onNodeWithText("Veículo real: Plymouth Road Runner 1970").assertIsDisplayed()
        composeRule.onNodeWithText("Tipo de carroceria: Cupê").assertIsDisplayed()
        composeRule.onNodeWithText("Observações: Primeira edição").assertIsDisplayed()
    }

    @Test
    fun campoVazioApareceComoNaoInformado() {
        show(state().copy(manufacturerName = null, scale = null))

        composeRule.onNodeWithText("Fabricante: não informado").assertIsDisplayed()
        composeRule.onNodeWithText("Escala: não informado").assertIsDisplayed()
        composeRule.onNodeWithText("Veículo real: não informado").assertIsDisplayed()
    }

    @Test
    fun listaMostraFotoPrincipalEContagemDeExemplares() {
        val path = "images/modelo/front.jpg"
        writeValidPhoto(path)
        show(
            state().copy(
                variants = listOf(variant("v1", photo = path, exemplarCount = 2)),
            ),
        )

        composeRule.onNodeWithText("Vermelho").assertIsDisplayed()
        composeRule.onNodeWithText("2024 · 2 exemplares").assertIsDisplayed()
        val description = "Foto de Twin Mill · Vermelho · 2024"
        composeRule.waitUntil(IMAGE_TIMEOUT_MS) {
            composeRule.onAllNodesWithContentDescription(description)
                .fetchSemanticsNodes()
                .isNotEmpty()
        }
        composeRule.onNodeWithContentDescription(description).assertIsDisplayed()
    }

    @Test
    fun varianteSemFotoMostraMarcadorNeutro() {
        show(state().copy(variants = listOf(variant("v1", photo = null))))

        composeRule.onNodeWithContentDescription(NO_PHOTO).assertIsDisplayed()
    }

    @Test
    fun seloMarcaAVarianteDeOrigem() {
        show(
            state().copy(
                variants = listOf(variant("v1"), variant("v2")),
                highlightVariantId = "v2",
            ),
        )

        composeRule.onNodeWithText("Aberta do acervo").assertIsDisplayed()
    }

    @Test
    fun estadoVazioOfereceCriarVariante() {
        var created: String? = null
        show(
            state = state().copy(variants = emptyList()),
            onCreateVariant = { created = it },
        )

        composeRule.onNodeWithText("Nenhuma variante ainda").assertIsDisplayed()
        composeRule.onNodeWithText("Criar variante").performClick()

        assertEquals("m1", created)
    }

    @Test
    fun modeloInexistenteMostraVoltar() {
        var back = false
        show(
            state = ModelDetailUiState(modelId = "m1", notFound = true, loading = false),
            onBack = { back = true },
        )

        composeRule.onNodeWithText("Modelo não encontrado").assertIsDisplayed()
        composeRule.onNodeWithText("Voltar").performClick()

        assertTrue(back)
    }

    @Test
    fun modeloArquivadoNaoOfereceAcoesDeEscrita() {
        show(
            state().copy(
                archived = true,
                variants = listOf(variant("v1")),
            ),
        )

        composeRule.onNodeWithText("Modelo arquivado — somente leitura.").assertIsDisplayed()
        composeRule.onNodeWithText("Editar modelo").assertDoesNotExist()
        composeRule.onNodeWithText("Editar variante").assertDoesNotExist()
        composeRule.onNodeWithText("Adicionar exemplar").assertDoesNotExist()
        composeRule.onNodeWithText("Criar variante").assertDoesNotExist()
    }

    private fun show(
        state: ModelDetailUiState,
        onBack: () -> Unit = {},
        onEditModel: (String) -> Unit = {},
        onEditVariant: (String) -> Unit = {},
        onAddExemplar: (String) -> Unit = {},
        onOpenExemplars: (String) -> Unit = {},
        onCreateVariant: (String) -> Unit = {},
    ) {
        composeRule.setContent {
            DiecastTheme {
                ModelDetailContent(
                    state = state,
                    onBack = onBack,
                    onEditModel = onEditModel,
                    onEditVariant = onEditVariant,
                    onAddExemplar = onAddExemplar,
                    onOpenExemplars = onOpenExemplars,
                    onCreateVariant = onCreateVariant,
                )
            }
        }
    }

    private fun state(): ModelDetailUiState = ModelDetailUiState(
        modelId = "m1",
        modelName = "Twin Mill",
        manufacturerName = "Mattel",
        scale = "1:64",
        variants = listOf(variant("v1")),
        loading = false,
    )

    private fun variant(
        id: String,
        photo: String? = null,
        exemplarCount: Int = 1,
    ): VariantSummary = VariantSummary(
        variantId = id,
        modelName = "Twin Mill",
        manufacturerName = "Mattel",
        colorName = "Vermelho",
        releaseYear = 2024,
        exemplarCount = exemplarCount,
        primaryPhotoPath = photo,
        modelId = "m1",
    )

    private val context
        get() = InstrumentationRegistry.getInstrumentation().targetContext

    private fun writeValidPhoto(path: String) {
        val file = File(context.filesDir, path)
        file.parentFile?.mkdirs()
        val bitmap = Bitmap.createBitmap(4, 4, Bitmap.Config.ARGB_8888)
        file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    private companion object {
        const val NO_PHOTO = "Sem foto do carrinho"
        const val IMAGE_TIMEOUT_MS = 5_000L
    }
}
