package br.com.diecastcollector.feature.catalog

import android.graphics.Bitmap
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollTo
import androidx.test.platform.app.InstrumentationRegistry
import br.com.diecastcollector.domain.model.VariantSummary
import br.com.diecastcollector.ui.theme.DiecastTheme
import java.io.File
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/**
 * Semântica e alvos de toque da tela do modelo (T821, FR-825, FR-826, VII.10).
 *
 * O que precisa ficar provado: a miniatura tem descrição que distingue duas variantes do
 * mesmo modelo, todo botão tem rótulo lido por leitor de tela e alvo de ao menos 48 × 48 dp,
 * e o estado não depende só de cor — o destaque e o «não informado» são texto.
 */
class ModelDetailAccessibilityTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun miniaturaDescreveModeloCorEAno() {
        val path = "images/modelo/front.jpg"
        writeValidPhoto(path)
        show(
            state().copy(
                variants = listOf(variant("v1", photo = path)),
            ),
        )

        val description = "Foto de Twin Mill · Vermelho · 2024"
        composeRule.waitUntil(IMAGE_TIMEOUT_MS) {
            composeRule.onAllNodesWithContentDescription(description)
                .fetchSemanticsNodes()
                .isNotEmpty()
        }
        composeRule.onNodeWithContentDescription(description).assertExists()
    }

    @Test
    fun varianteSemFotoTemMarcadorComDescricao() {
        show(state())

        composeRule.onNodeWithContentDescription(NO_PHOTO).assertExists()
    }

    @Test
    fun todosOsBotoesTemRotuloEAlvoDe48Dp() {
        show(state())

        // «+ Exemplar» é o rótulo real da ação de adicionar exemplar (`exemplars_add`).
        listOf("Editar modelo", "Editar variante", "+ Exemplar").forEach { rotulo ->
            composeRule.onNodeWithText(rotulo).performScrollTo().assertHasClickAction()
            alvoDeToque(rotulo)
        }
    }

    @Test
    fun estadoVazioTemAlvoMinimoNaCriacaoDeVariante() {
        show(state().copy(variants = emptyList()))

        composeRule.onNodeWithText("Criar variante").performScrollTo().assertHasClickAction()
        alvoDeToque("Criar variante")
    }

    @Test
    fun estadoAusenteTemAlvoMinimoNoVoltar() {
        show(ModelDetailUiState(modelId = "m1", notFound = true, loading = false))

        composeRule.onNodeWithText("Voltar").assertHasClickAction()
        alvoDeToque("Voltar")
    }

    /**
     * Ordem de leitura: o cabeçalho vem antes da lista, e o selo/destaque é texto dentro do
     * cartão — nunca só uma cor (IV.6). A ordem do layout é a ordem que o leitor de tela
     * percorre, então a asserção é geométrica.
     */
    @Test
    fun cabecalhoVemAntesDaListaESeloEDestaqueSaoTexto() {
        show(
            state().copy(
                variants = listOf(variant("v1"), variant("v2")),
                highlightVariantId = "v2",
            ),
        )

        val header = composeRule.onNodeWithText("Twin Mill").getUnclippedBoundsInRoot()
        val badge = composeRule.onNodeWithText("Aberta do acervo")
            .performScrollTo()
            .getUnclippedBoundsInRoot()
        // O destaque está no segundo cartão; a ação comparada é a desse mesmo cartão.
        val actions = composeRule.onAllNodesWithText("Editar variante")[1]
            .performScrollTo()
            .getUnclippedBoundsInRoot()

        assertTrue(
            "O cabeçalho deveria vir antes da lista: ${header.bottom} > ${badge.top}",
            header.bottom.value <= badge.top.value + 1f,
        )
        assertTrue(
            "As ações deveriam vir depois do corpo do cartão: ${actions.top} < ${badge.top}",
            actions.top.value >= badge.top.value - 1f,
        )
        composeRule.onNodeWithText("Fabricante: não informado").assertExists()
    }

    /** Alvo de toque do Material 3: 48 dp, medido em px sobre a densidade do teste. */
    private fun alvoDeToque(texto: String) {
        val alvo = composeRule.onNodeWithText(texto).fetchSemanticsNode().touchBoundsInRoot
        val minimo = 48f * composeRule.density.density
        assertTrue(
            "Alvo de «$texto» tem ${alvo.height} px de altura, esperado ao menos $minimo px",
            alvo.height >= minimo - 1f,
        )
        assertTrue(
            "Alvo de «$texto» tem ${alvo.width} px de largura, esperado ao menos $minimo px",
            alvo.width >= minimo - 1f,
        )
    }

    private fun show(state: ModelDetailUiState) {
        composeRule.setContent {
            DiecastTheme {
                ModelDetailContent(
                    state = state,
                    onBack = {},
                    onEditModel = {},
                    onEditVariant = {},
                    onAddExemplar = {},
                    onOpenExemplars = {},
                    onCreateVariant = {},
                )
            }
        }
    }

    private fun state(): ModelDetailUiState = ModelDetailUiState(
        modelId = "m1",
        modelName = "Twin Mill",
        manufacturerName = null,
        scale = "1:64",
        variants = listOf(variant("v1")),
        loading = false,
    )

    private fun variant(
        id: String,
        photo: String? = null,
    ): VariantSummary = VariantSummary(
        variantId = id,
        modelName = "Twin Mill",
        manufacturerName = "Mattel",
        colorName = "Vermelho",
        releaseYear = 2024,
        exemplarCount = 1,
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
