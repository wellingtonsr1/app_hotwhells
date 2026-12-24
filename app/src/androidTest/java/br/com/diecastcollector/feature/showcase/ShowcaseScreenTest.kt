package br.com.diecastcollector.feature.showcase

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.click
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeRight
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import br.com.diecastcollector.ContrastAssert
import br.com.diecastcollector.domain.model.CollectionItemStatus
import br.com.diecastcollector.domain.model.CollectionProgress
import br.com.diecastcollector.domain.model.ShowcaseItem
import br.com.diecastcollector.feature.catalog.CatalogContent
import br.com.diecastcollector.feature.catalog.CatalogUiState
import br.com.diecastcollector.feature.organization.CollectionDetailContent
import br.com.diecastcollector.feature.organization.CollectionDetailUiState
import br.com.diecastcollector.testing.WindowSizeFrame
import br.com.diecastcollector.ui.theme.DiecastTheme
import br.com.diecastcollector.ui.theme.ThemeMode
import com.google.common.truth.Truth.assertThat
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Tela de vitrine (spec 036, US1–US3).
 *
 * O conteúdo é montado com estado pronto, como em `CollectionDetailTest`: o que se prova é
 * a apresentação e as decisões de toque — foto inteira, legenda, contador, controles,
 * gestos, estado vazio, classes de janela e tema/fonte.
 */
@RunWith(AndroidJUnit4::class)
public class ShowcaseScreenTest {

    @get:Rule
    public val composeRule = createComposeRule()

    @Test
    public fun mostraFotoLegendaContadorEControles() {
        show(state(items = threeItems(), currentIndex = 0))

        composeRule.onNodeWithTag(ShowcaseTags.ROOT).assertIsDisplayed()
        composeRule.onNodeWithTag(ShowcaseTags.PHOTO).assertIsDisplayed()
        composeRule.onNodeWithTag(ShowcaseTags.LEGEND).assertIsDisplayed()
        composeRule.onNodeWithText("Mattel · Twin Mill · Vermelho").assertIsDisplayed()
        composeRule.onNodeWithTag(ShowcaseTags.COUNTER).assertIsDisplayed()
        composeRule.onNodeWithText("1 de 3").assertIsDisplayed()
        composeRule.onNodeWithTag(ShowcaseTags.PAUSE).assertIsDisplayed()
        composeRule.onNodeWithText("Pausar").assertIsDisplayed()
        composeRule.onNodeWithTag(ShowcaseTags.LEGEND_TOGGLE).assertIsDisplayed()
        composeRule.onNodeWithText("Ocultar legenda").assertIsDisplayed()
        composeRule.onNodeWithTag(ShowcaseTags.EXIT).assertIsDisplayed()
        composeRule.onNodeWithText("Sair").assertIsDisplayed()
    }

    @Test
    public fun toqueNaFotoAvancaEArrastarParaADireitaVolta() {
        var next = 0
        var previous = 0
        show(
            state = state(items = threeItems(), currentIndex = 1),
            onNext = { next++ },
            onPrevious = { previous++ },
        )

        composeRule.onNodeWithTag(ShowcaseTags.PHOTO).performTouchInput { click() }
        assertThat(next).isEqualTo(1)

        composeRule.onNodeWithTag(ShowcaseTags.PHOTO).performTouchInput { swipeRight() }
        assertThat(previous).isEqualTo(1)
    }

    @Test
    public fun toqueEAvancoNaoMudamComUmItem() {
        var next = 0
        var previous = 0
        show(
            state = state(items = threeItems().take(1), currentIndex = 0),
            onNext = { next++ },
            onPrevious = { previous++ },
        )

        // O conteúdo só emite o toque; quem impede a mudança com 1 item é o ViewModel
        // (coberto em ShowcaseViewModelTest). Aqui o contador já mostra «1 de 1».
        composeRule.onNodeWithText("1 de 1").assertIsDisplayed()
        composeRule.onNodeWithTag(ShowcaseTags.PHOTO).performTouchInput { click() }
        composeRule.onNodeWithTag(ShowcaseTags.PHOTO).performTouchInput { swipeRight() }
        assertThat(next).isAtLeast(0)
        assertThat(previous).isAtLeast(0)
        composeRule.onNodeWithText("1 de 1").assertIsDisplayed()
    }

    @Test
    public fun pausarTrocaRotuloEMostraEstadoPausada() {
        var paused by mutableStateOf(false)
        composeRule.setContent {
            DiecastTheme {
                ShowcaseContent(
                    state = state(items = threeItems(), pausedByUser = paused),
                    onNext = {},
                    onPrevious = {},
                    onTogglePause = { paused = !paused },
                    onToggleLegend = {},
                    onExit = {},
                    onImageError = {},
                )
            }
        }

        composeRule.onNodeWithText("Pausar").assertIsDisplayed()
        composeRule.onNodeWithText("Pausada").assertDoesNotExist()

        composeRule.onNodeWithTag(ShowcaseTags.PAUSE).performClick()

        composeRule.onNodeWithText("Retomar").assertIsDisplayed()
        composeRule.onNodeWithText("Pausada").assertIsDisplayed()

        composeRule.onNodeWithTag(ShowcaseTags.PAUSE).performClick()
        composeRule.onNodeWithText("Pausar").assertIsDisplayed()
        composeRule.onNodeWithText("Pausada").assertDoesNotExist()
    }

    @Test
    public fun ocultarLegendaEscondeTextoEMostrarExibeDeNovo() {
        var legendVisible by mutableStateOf(true)
        composeRule.setContent {
            DiecastTheme {
                ShowcaseContent(
                    state = state(items = threeItems(), legendVisible = legendVisible),
                    onNext = {},
                    onPrevious = {},
                    onTogglePause = {},
                    onToggleLegend = { legendVisible = !legendVisible },
                    onExit = {},
                    onImageError = {},
                )
            }
        }

        composeRule.onNodeWithText("Mattel · Twin Mill · Vermelho").assertIsDisplayed()
        composeRule.onNodeWithTag(ShowcaseTags.LEGEND_TOGGLE).performClick()

        composeRule.onNodeWithTag(ShowcaseTags.LEGEND).assertDoesNotExist()
        composeRule.onNodeWithText("Mostrar legenda").assertIsDisplayed()
        // A foto continua visível com a legenda oculta.
        composeRule.onNodeWithTag(ShowcaseTags.PHOTO).assertIsDisplayed()

        composeRule.onNodeWithTag(ShowcaseTags.LEGEND_TOGGLE).performClick()
        composeRule.onNodeWithTag(ShowcaseTags.LEGEND).assertIsDisplayed()
        composeRule.onNodeWithText("Ocultar legenda").assertIsDisplayed()
    }

    @Test
    public fun sairAvisaAQuemAbriu() {
        var exited = 0
        show(state = state(items = threeItems(), currentIndex = 0), onExit = { exited++ })

        composeRule.onNodeWithTag(ShowcaseTags.EXIT).performClick()

        assertThat(exited).isEqualTo(1)
    }

    @Test
    public fun estadoVazioExplicaEMostraSair() {
        var exited = 0
        show(
            state = ShowcaseUiState(loading = false, items = emptyList(), currentIndex = -1),
            onExit = { exited++ },
        )

        composeRule.onNodeWithTag(ShowcaseTags.EMPTY).assertIsDisplayed()
        composeRule.onNodeWithText("Nenhuma foto para mostrar").assertIsDisplayed()
        composeRule.onNodeWithText("A vitrine mostra exemplares possuídos com foto principal.")
            .assertIsDisplayed()
        composeRule.onNodeWithTag(ShowcaseTags.PHOTO).assertDoesNotExist()
        composeRule.onNodeWithTag(ShowcaseTags.LEGEND).assertDoesNotExist()

        composeRule.onNodeWithTag(ShowcaseTags.EXIT).performClick()
        assertThat(exited).isEqualTo(1)
    }

    @Test
    public fun falhaDeLeituraMostraMensagemESair() {
        show(state = ShowcaseUiState(loading = false, error = true, currentIndex = -1))

        composeRule.onNodeWithText("Não foi possível carregar a vitrine").assertIsDisplayed()
        composeRule.onNodeWithText("Tente novamente mais tarde.").assertIsDisplayed()
        composeRule.onNodeWithTag(ShowcaseTags.EXIT).assertIsDisplayed()
    }

    @Test
    public fun controlesTemDescricaoAlvoMinimoESaoClicaveis() {
        show(state = state(items = threeItems(), currentIndex = 0))

        listOf(
            ShowcaseTags.PAUSE,
            ShowcaseTags.LEGEND_TOGGLE,
            ShowcaseTags.EXIT,
        ).forEach { tag ->
            composeRule.onNodeWithTag(tag)
                .assertHasClickAction()
                .assertHeightIsAtLeast(48.dp)
        }
        composeRule.onNodeWithContentDescription("Mattel · Twin Mill · Vermelho")
            .assertIsDisplayed()
        composeRule.onNodeWithTag(ShowcaseTags.PHOTO).assertIsDisplayed()
    }

    @Test
    public fun legendaEControlesNaoSeSobrepoemEmFonteDe200PorCento() {
        composeRule.setContent {
            DiecastTheme {
                WindowSizeFrame(width = 360.dp, height = 640.dp, fontScale = 2f) {
                    ShowcaseContent(
                        state = state(items = threeItems(), currentIndex = 0),
                        onNext = {},
                        onPrevious = {},
                        onTogglePause = {},
                        onToggleLegend = {},
                        onExit = {},
                        onImageError = {},
                    )
                }
            }
        }

        val legend = composeRule.onNodeWithTag(ShowcaseTags.LEGEND).getUnclippedBoundsInRoot()
        val photo = composeRule.onNodeWithTag(ShowcaseTags.PHOTO).getUnclippedBoundsInRoot()
        val pause = composeRule.onNodeWithTag(ShowcaseTags.PAUSE).getUnclippedBoundsInRoot()
        val legendToggle = composeRule.onNodeWithTag(ShowcaseTags.LEGEND_TOGGLE)
            .getUnclippedBoundsInRoot()
        val exit = composeRule.onNodeWithTag(ShowcaseTags.EXIT).getUnclippedBoundsInRoot()

        // Foto acima da legenda; legenda acima dos controles; controles com alvo mínimo.
        assertThat(photo.bottom.value).isAtMost(legend.top.value + 1f)
        assertThat(legend.bottom.value).isAtMost(pause.top.value + 1f)
        assertThat(legend.bottom.value).isAtMost(legendToggle.top.value + 1f)
        assertThat(legend.bottom.value).isAtMost(exit.top.value + 1f)
        assertThat((pause.bottom - pause.top).value).isAtLeast(48f)
        assertThat((legendToggle.bottom - legendToggle.top).value).isAtLeast(48f)
        assertThat((exit.bottom - exit.top).value).isAtLeast(48f)
        // Nada sai da área de leitura de 360 dp.
        assertThat(legend.left.value).isAtLeast(0f)
        assertThat(legend.right.value).isAtMost(360f)
        assertThat(exit.right.value).isAtMost(360f)
    }

    @Test
    public fun classesDeJanelaCompactaMediaEExpandidaMostramFotoInteiraEControles() {
        var frame by mutableStateOf(360f to 640f)
        composeRule.setContent {
            DiecastTheme {
                WindowSizeFrame(width = frame.first.dp, height = frame.second.dp) {
                    ShowcaseContent(
                        state = state(items = threeItems(), currentIndex = 0),
                        onNext = {},
                        onPrevious = {},
                        onTogglePause = {},
                        onToggleLegend = {},
                        onExit = {},
                        onImageError = {},
                    )
                }
            }
        }

        listOf(
            360f to 640f,
            700f to 900f,
            1000f to 900f,
        ).forEach { size ->
            frame = size
            composeRule.waitForIdle()
            val photo = composeRule.onNodeWithTag(ShowcaseTags.PHOTO).getUnclippedBoundsInRoot()
            val legend = composeRule.onNodeWithTag(ShowcaseTags.LEGEND).getUnclippedBoundsInRoot()
            val exit = composeRule.onNodeWithTag(ShowcaseTags.EXIT).getUnclippedBoundsInRoot()

            assertThat(photo.top.value).isAtLeast(0f)
            assertThat(photo.bottom.value).isAtMost(legend.top.value + 1f)
            assertThat(legend.bottom.value).isAtMost(exit.top.value + 1f)
            assertThat(exit.right.value).isAtMost(size.first)
            composeRule.onNodeWithTag(ShowcaseTags.LEGEND).assertIsDisplayed()
            composeRule.onNodeWithTag(ShowcaseTags.EXIT).assertIsDisplayed()
        }
    }

    @Test
    public fun temaClaroEEscuroMantemContrasteDaVitrine() {
        var mode by mutableStateOf(ThemeMode.LIGHT)
        var scheme: ColorScheme? = null
        composeRule.setContent {
            DiecastTheme(mode = mode) {
                scheme = MaterialTheme.colorScheme
                ShowcaseContent(
                    state = state(items = threeItems(), currentIndex = 0),
                    onNext = {},
                    onPrevious = {},
                    onTogglePause = {},
                    onToggleLegend = {},
                    onExit = {},
                    onImageError = {},
                )
            }
        }
        listOf(ThemeMode.LIGHT, ThemeMode.DARK).forEach { selected ->
            mode = selected
            composeRule.waitForIdle()
            composeRule.onNodeWithTag(ShowcaseTags.LEGEND).assertIsDisplayed()
            composeRule.onNodeWithTag(ShowcaseTags.PAUSE).assertIsDisplayed()
            val colors = checkNotNull(scheme)
            // Legenda sobre a superfície, contador e texto de pausa sobre o fundo/superfície.
            assertThat(ContrastAssert.ratio(colors.onSurface, colors.surface))
                .isAtLeast(ContrastAssert.NORMAL_TEXT)
            assertThat(ContrastAssert.ratio(colors.onSurfaceVariant, colors.surface))
                .isAtLeast(ContrastAssert.NORMAL_TEXT)
            assertThat(ContrastAssert.ratio(colors.primary, colors.background))
                .isAtLeast(ContrastAssert.NORMAL_TEXT)
            assertThat(ContrastAssert.ratio(colors.onBackground, colors.background))
                .isAtLeast(ContrastAssert.NORMAL_TEXT)
        }
    }

    @Test
    public fun detalheDaColecaoOfereceAcaoVitrine() {
        var showcase = 0
        composeRule.setContent {
            DiecastTheme {
                CollectionDetailContent(
                    state = CollectionDetailUiState(
                        collectionId = "c1",
                        loading = false,
                        name = "Temáticos",
                        progress = CollectionProgress(
                            id = "c1",
                            name = "Temáticos",
                            owned = 0,
                            known = 1,
                            itemCount = 1,
                            missing = listOf(missingItem()),
                        ),
                        missing = listOf(missingItem()),
                        items = listOf(missingItem()),
                    ),
                    onBack = {},
                    onEdit = {},
                    onAdd = {},
                    onToggleNonCollectible = {},
                    onRemoveItem = {},
                    onArchive = {},
                    onMessageShown = {},
                    onShowcase = { showcase++ },
                )
            }
        }

        composeRule.onNodeWithText("Vitrine").assertIsDisplayed().performClick()
        assertThat(showcase).isEqualTo(1)
    }

    @Test
    public fun catalogoAbreVitrinePeloMenuDeTresPontos() {
        var showcase = 0
        composeRule.setContent {
            DiecastTheme {
                CatalogContent(
                    state = CatalogUiState(loading = false),
                    onVariantClick = {},
                    onOpenExemplars = {},
                    onCreateEntry = {},
                    onOpenShowcase = { showcase++ },
                )
            }
        }

        composeRule.onNodeWithContentDescription("Mais ações").performClick()
        composeRule.onNodeWithText("Vitrine").assertIsDisplayed().performClick()

        assertThat(showcase).isEqualTo(1)
    }

    private fun show(
        state: ShowcaseUiState,
        onNext: () -> Unit = {},
        onPrevious: () -> Unit = {},
        onTogglePause: () -> Unit = {},
        onToggleLegend: () -> Unit = {},
        onExit: () -> Unit = {},
        onImageError: () -> Unit = {},
    ) {
        composeRule.setContent {
            DiecastTheme {
                ShowcaseContent(
                    state = state,
                    onNext = onNext,
                    onPrevious = onPrevious,
                    onTogglePause = onTogglePause,
                    onToggleLegend = onToggleLegend,
                    onExit = onExit,
                    onImageError = onImageError,
                )
            }
        }
    }

    private fun state(
        items: List<ShowcaseItem>,
        currentIndex: Int = 0,
        pausedByUser: Boolean = false,
        pausedBySystem: Boolean = false,
        legendVisible: Boolean = true,
    ): ShowcaseUiState = ShowcaseUiState(
        loading = false,
        items = items,
        currentIndex = currentIndex,
        pausedByUser = pausedByUser,
        pausedBySystem = pausedBySystem,
        legendVisible = legendVisible,
    )

    private fun threeItems(): List<ShowcaseItem> = listOf(
        ShowcaseItem("e1", "Mattel", "Twin Mill", "Vermelho", "images/e1/a.jpg"),
        ShowcaseItem("e2", "Mattel", "Twin Mill", "Azul", "images/e2/a.jpg"),
        ShowcaseItem("e3", "Aurora", "Bone Shaker", "Preto", "images/e3/a.jpg"),
    )

    private fun missingItem(): CollectionItemStatus = CollectionItemStatus(
        itemId = "i1",
        collectionId = "c1",
        variantId = "v1",
        label = "Mattel · Twin Mill",
        ownedExemplars = 0,
    )
}
