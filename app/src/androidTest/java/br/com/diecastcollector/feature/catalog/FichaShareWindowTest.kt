package br.com.diecastcollector.feature.catalog

import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import br.com.diecastcollector.domain.model.Condition
import br.com.diecastcollector.domain.model.ExemplarFicha
import br.com.diecastcollector.domain.model.FichaField
import br.com.diecastcollector.domain.model.FichaPhoto
import br.com.diecastcollector.domain.model.IsoDate
import br.com.diecastcollector.domain.model.MoneyCents
import br.com.diecastcollector.domain.model.PhotoAngle
import br.com.diecastcollector.testing.WindowSizeFrame
import br.com.diecastcollector.testing.WindowSizeFrameTags
import br.com.diecastcollector.testing.assertWindowWidthClass
import br.com.diecastcollector.ui.theme.DiecastTheme
import br.com.diecastcollector.ui.theme.ThemeMode
import java.time.LocalDate
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Folha de confirmação em classes de janela, tema e fonte (spec 037, T028).
 *
 * Renderiza o corpo da folha (o mesmo usado pela `ModalBottomSheet`) dentro do
 * [WindowSizeFrame]: 360, 700 e 1.000 dp, paisagem compacta, fonte 200%, temas claro e
 * escuro. O rodapé com as ações fica visível e dentro da janela; a lista rola por dentro;
 * os alvos de toque têm ao menos 48 dp.
 */
@RunWith(AndroidJUnit4::class)
class FichaShareWindowTest {

    @get:Rule
    val compose = createComposeRule()

    private data class Config(
        val nome: String,
        val width: Dp,
        val height: Dp,
        val fontScale: Float,
    )

    private val configs = listOf(
        // 640 dp de altura cabe na área útil do emulador API 26 (~659 dp); 800 dp era
        // centralizado pela raiz e deixava o topo fora da tela.
        Config("compacta 360 dp", 360.dp, 640.dp, 1f),
        Config("média 700 dp", 700.dp, 640.dp, 1f),
        Config("expandida 1.000 dp", 1000.dp, 640.dp, 1f),
        Config("paisagem compacta 640 × 360 dp", 640.dp, 360.dp, 1f),
        Config("compacta 360 dp com fonte 200%", 360.dp, 640.dp, 2f),
    )

    private fun ficha(): ExemplarFicha = ExemplarFicha(
        exemplarId = "11111111-1111-1111-1111-111111111111",
        internalCode = "HW-0001",
        condition = Condition.LOOSE,
        manufacturerName = "Hot Wheels",
        modelName = "Twin Mill",
        variantName = "Azul",
        releaseYear = 2020,
        locationPath = "Estante › Prateleira 2",
        notes = "Caixa original com desgaste",
        acquisitionDate = IsoDate(LocalDate.of(2026, 5, 10)),
        purchaseTotal = MoneyCents(12345),
        estimatedValue = MoneyCents(20000),
        estimatedDate = IsoDate(LocalDate.of(2026, 11, 1)),
        estimatedSource = "Colecionador",
        photos = listOf(FichaPhoto("p1", PhotoAngle.FRONT, "photos/p1.jpg", isPrimary = true)),
    )

    private fun state() = FichaShareUiState(
        open = true,
        ficha = ficha(),
        availableFields = FichaField.entries.toSet(),
    )

    @Test
    fun folhaEm360MantemConteudoAcoesVisiveis() {
        assertWindowWidthClass(360.dp, WindowWidthSizeClass.Compact)

        compose.setContent {
            DiecastTheme(mode = ThemeMode.LIGHT) {
                WindowSizeFrame(width = 360.dp, height = 640.dp) {
                    FichaShareSheetBody(
                        state = state(),
                        onToggleField = {},
                        onSelectFormat = {},
                        onGenerate = {},
                        onCancel = {},
                        onRetry = {},
                    )
                }
            }
        }

        compose.onNodeWithText("Compartilhar ficha").assertIsDisplayed()
        compose.onNodeWithTag(FichaTags.ALWAYS).assertIsDisplayed()
        compose.onNodeWithTag(FichaTags.GENERATE).assertIsDisplayed()
        compose.onNodeWithTag(FichaTags.CANCEL).assertIsDisplayed()
    }

    @Test
    fun folhaEm700E1000MantemConteudoDentroDaJanela() {
        assertWindowWidthClass(700.dp, WindowWidthSizeClass.Medium)
        assertWindowWidthClass(1000.dp, WindowWidthSizeClass.Expanded)

        var config by mutableStateOf(700.dp to 640.dp)
        compose.setContent {
            val (width, height) = config
            DiecastTheme(mode = ThemeMode.LIGHT) {
                WindowSizeFrame(width = width, height = height) {
                    FichaShareSheetBody(
                        state = state(),
                        onToggleField = {},
                        onSelectFormat = {},
                        onGenerate = {},
                        onCancel = {},
                        onRetry = {},
                    )
                }
            }
        }

        listOf(700.dp to 640.dp, 1000.dp to 640.dp).forEach { alvo ->
            compose.runOnUiThread { config = alvo }
            compose.waitForIdle()
            val (width, height) = alvo

            val frame = compose.onNodeWithTag(WindowSizeFrameTags.FRAME).getUnclippedBoundsInRoot()
            compose.onNodeWithText("Compartilhar ficha").assertExists()
            compose.onNodeWithTag(FichaTags.GENERATE).assertExists()
            compose.onNodeWithTag(FichaTags.CANCEL).assertExists()
            listOf(FichaTags.GENERATE, FichaTags.CANCEL).forEach { tag ->
                val bounds = compose.onNodeWithTag(tag).getUnclippedBoundsInRoot()
                assertTrue(
                    "$tag saiu da janela de ${width.value.toInt()} dp: ${bounds.right} > ${frame.right}",
                    bounds.right.value <= frame.right.value + 1f,
                )
            }
            // Largura máxima de leitura (~560 dp) centralizada.
            val sheet = compose.onNodeWithTag(FichaTags.SHEET).getUnclippedBoundsInRoot()
            assertTrue(
                "Folha excedeu a largura de leitura em ${width.value.toInt()} dp: ${sheet.right - sheet.left}",
                (sheet.right - sheet.left).value <= 561f,
            )
        }
    }

    @Test
    fun paisagemCompactaMantemAcoesVisiveisNoRodape() {
        compose.setContent {
            DiecastTheme(mode = ThemeMode.DARK) {
                WindowSizeFrame(width = 640.dp, height = 360.dp, fontScale = 1f) {
                    FichaShareSheetBody(
                        state = state(),
                        onToggleField = {},
                        onSelectFormat = {},
                        onGenerate = {},
                        onCancel = {},
                        onRetry = {},
                    )
                }
            }
        }

        val frame = compose.onNodeWithTag(WindowSizeFrameTags.FRAME).getUnclippedBoundsInRoot()
        val generate = compose.onNodeWithTag(FichaTags.GENERATE)
        generate.assertIsDisplayed()
        val bounds = generate.getUnclippedBoundsInRoot()
        assertTrue(
            "Botão «Gerar e compartilhar» saiu da janela: ${bounds.bottom} > ${frame.bottom}",
            bounds.bottom.value <= frame.bottom.value + 1f,
        )
        compose.onNodeWithTag(FichaTags.CANCEL).assertIsDisplayed()

        // A lista rola por dentro: os opcionais continuam alcançáveis.
        compose.onNodeWithTag("${FichaTags.OPTIONAL_PREFIX}ESTIMATED_VALUE")
            .performScrollTo()
            .assertIsDisplayed()
    }

    @Test
    fun fonteEm200PorCentoNaoCortaRotulosEAlvosTem48Dp() {
        compose.setContent {
            DiecastTheme(mode = ThemeMode.LIGHT) {
                WindowSizeFrame(width = 360.dp, height = 640.dp, fontScale = 2f) {
                    FichaShareSheetBody(
                        state = state(),
                        onToggleField = {},
                        onSelectFormat = {},
                        onGenerate = {},
                        onCancel = {},
                        onRetry = {},
                    )
                }
            }
        }

        compose.onNodeWithText("Compartilhar ficha").assertIsDisplayed()
        compose.onNodeWithText("Campos opcionais").performScrollTo().assertIsDisplayed()
        listOf(
            FichaTags.GENERATE,
            FichaTags.CANCEL,
        ).forEach { tag ->
            val target = compose.onNodeWithTag(tag).fetchSemanticsNode().touchBoundsInRoot
            val minimo = 48f * compose.density.density
            assertTrue(
                "Alvo de $tag tem ${target.height} px, esperado ao menos $minimo px",
                target.height >= minimo - 1f,
            )
        }
        val option = compose.onNodeWithTag("${FichaTags.OPTIONAL_PREFIX}LOCATION")
            .performScrollTo()
            .fetchSemanticsNode().touchBoundsInRoot
        val minimo = 48f * compose.density.density
        assertTrue(
            "Linha opcional tem ${option.height} px, esperado ao menos $minimo px",
            option.height >= minimo - 1f,
        )
    }
}
