package br.com.diecastcollector.feature.ads

import android.graphics.Bitmap
import androidx.activity.ComponentActivity
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasAnyDescendant
import androidx.compose.ui.test.hasProgressBarRangeInfo
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import br.com.diecastcollector.domain.model.AdAvailableExemplar
import br.com.diecastcollector.domain.model.AdDraft
import br.com.diecastcollector.domain.model.AdDraftItem
import br.com.diecastcollector.domain.model.AdPaymentMethod
import br.com.diecastcollector.domain.model.AdPriceMode
import br.com.diecastcollector.domain.model.AdsFormat
import br.com.diecastcollector.domain.model.AdsTemplate
import br.com.diecastcollector.domain.model.AdvertisementKind
import br.com.diecastcollector.testing.WindowSizeFrame
import br.com.diecastcollector.testing.assertWindowWidthClass
import br.com.diecastcollector.ui.theme.DiecastTheme
import br.com.diecastcollector.ui.theme.ThemeMode
import java.io.ByteArrayOutputStream
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Navegação Wizard do Gerador de Anúncios (spec 038): sem X no cabeçalho, Cancelar nas quatro
 * etapas, confirmação de descarte só com dados preenchidos, continuar editando, descartar e
 * sair, seta e Voltar do Android, área de toque, acessibilidade e classes de janela.
 */
@RunWith(AndroidJUnit4::class)
class AdEditorNavigationTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private fun state(step: Int, dirty: Boolean): AdEditorUiState = AdEditorUiState(
        loading = false,
        adId = null,
        kind = AdvertisementKind.INDIVIDUAL,
        draft = AdDraft(
            kind = AdvertisementKind.INDIVIDUAL,
            template = AdsTemplate.SPORT,
            format = AdsFormat.VERTICAL,
            priceInput = "120,00",
            priceMode = AdPriceMode.FIXED,
            paymentMethods = setOf(AdPaymentMethod.PIX),
            items = listOf(AdDraftItem(exemplarId = "e1", sortOrder = 0)),
        ),
        step = step,
        dirty = dirty,
        previewing = false,
    )

    private fun show(
        initialState: AdEditorUiState,
        width: androidx.compose.ui.unit.Dp = 360.dp,
        height: androidx.compose.ui.unit.Dp = 640.dp,
        fontScale: Float = 1f,
        onExit: () -> Unit = {},
        onDiscard: () -> Unit = {},
        onBackStep: () -> Unit = {},
    ) {
        composeRule.setContent {
            DiecastTheme {
                WindowSizeFrame(width = width, height = height, fontScale = fontScale) {
                    AdEditorContent(
                        state = initialState,
                        onBack = onExit,
                        onDiscard = onDiscard,
                        onNext = {},
                        onBackStep = onBackStep,
                        onUpdateDraft = {},
                        onSelectPhoto = { _, _ -> },
                        onToggleExemplar = {},
                        onRetry = {},
                        onSave = {},
                        onShare = {},
                        onOpenPreferences = {},
                        onAcknowledgeNoPhoto = {},
                    )
                }
            }
        }
    }

    private fun assertTouchTargetAtLeast48Dp(tag: String, label: String) {
        composeRule.onNodeWithTag(tag).assertExists()
        val bounds = composeRule.onNodeWithTag(tag).getUnclippedBoundsInRoot()
        // Margem de 0,5 dp cobre o arredondamento de pixels em densidades como a do API 26.
        val tolerance = 0.5.dp
        assertTrue(
            "$label menor que 48 dp de largura (${bounds.right - bounds.left})",
            bounds.right - bounds.left >= 48.dp - tolerance,
        )
        assertTrue(
            "$label menor que 48 dp de altura (${bounds.bottom - bounds.top})",
            bounds.bottom - bounds.top >= 48.dp - tolerance,
        )
    }

    @Test
    fun semXECancelarNasQuatroEtapasComAreaDeToque() {
        var state by mutableStateOf(state(step = 0, dirty = false))
        composeRule.setContent {
            DiecastTheme {
                WindowSizeFrame(width = 360.dp, height = 640.dp) {
                    AdEditorContent(
                        state = state,
                        onBack = {},
                        onNext = {},
                        onBackStep = {},
                        onUpdateDraft = {},
                        onSelectPhoto = { _, _ -> },
                        onToggleExemplar = {},
                        onRetry = {},
                        onSave = {},
                        onShare = {},
                        onOpenPreferences = {},
                        onAcknowledgeNoPhoto = {},
                    )
                }
            }
        }

        (0..3).forEach { step ->
            composeRule.runOnIdle { state = state(step = step, dirty = false) }
            // Sem X e sem descrição acessível de fechamento no cabeçalho.
            composeRule.onNodeWithContentDescription("Fechar gerador de anúncios")
                .assertDoesNotExist()
            composeRule.onNodeWithTag("ad_close").assertDoesNotExist()
            // Cabeçalho com seta, título e indicador de etapa.
            composeRule.onNodeWithContentDescription("Voltar").assertIsDisplayed()
            composeRule.onNodeWithText("Gerar anúncio").assertIsDisplayed()
            composeRule.onNodeWithText("Etapa ${step + 1} de 4").assertIsDisplayed()
            // Cancelar disponível nas quatro etapas, com alvo de toque adequado.
            composeRule.onNodeWithTag(AdTags.CANCEL).assertExists()
            composeRule.onNodeWithText("Cancelar").assertExists()
            assertTouchTargetAtLeast48Dp(AdTags.CANCEL, "Cancelar")
            if (step < 3) {
                composeRule.onNodeWithTag(AdTags.NEXT).assertExists()
                composeRule.onNodeWithText("Continuar").assertExists()
                assertTouchTargetAtLeast48Dp(AdTags.NEXT, "Continuar")
            } else {
                composeRule.onNodeWithTag(AdTags.SAVE).assertExists()
                composeRule.onNodeWithText("Salvar").assertExists()
                assertTouchTargetAtLeast48Dp(AdTags.SAVE, "Salvar")
                composeRule.onNodeWithTag(AdTags.SHARE).assertExists()
                composeRule.onNodeWithContentDescription("Compartilhar").assertExists()
                assertTouchTargetAtLeast48Dp(AdTags.SHARE, "Compartilhar")
            }
            // A confirmação não aparece quando não há dados preenchidos.
            composeRule.onNodeWithText("Descartar alterações?").assertDoesNotExist()
        }
    }

    @Test
    fun cartaoDoExemplarMostraInformacoesSemSomenteLeitura() {
        show(
            initialState = state(step = 0, dirty = false).copy(
                exemplar = AdAvailableExemplar(
                    exemplarId = "e1",
                    internalCode = "HW-001",
                    modelName = "Atalassian Williams Racing",
                    manufacturerName = "Hot Wheels",
                    scale = "1:64",
                ),
            ),
        )

        composeRule.onNodeWithText("Informações do exemplar").assertIsDisplayed()
        composeRule.onNodeWithText("Modelo").assertExists()
        composeRule.onNodeWithText("Atalassian Williams Racing").assertExists()
        composeRule.onNodeWithText("Fabricante").assertExists()
        composeRule.onNodeWithText("Hot Wheels").assertExists()
        composeRule.onNodeWithText("Escala").assertExists()
        composeRule.onNodeWithText("1:64").assertExists()
        composeRule.onNodeWithText("Item vinculado", substring = true, ignoreCase = true)
            .assertDoesNotExist()
        composeRule.onNodeWithText("Somente leitura", substring = true, ignoreCase = true)
            .assertDoesNotExist()
    }

    @Test
    fun cancelarComDadosPedeConfirmacaoEContinuarPreservaEdicao() {
        var exits = 0
        var discards = 0
        show(
            initialState = state(step = 2, dirty = true),
            onExit = { exits++ },
            onDiscard = { discards++ },
        )

        composeRule.onNodeWithTag(AdTags.CANCEL).performClick()
        composeRule.onAllNodesWithText("Descartar alterações?").assertCountEquals(1)
        composeRule.onNodeWithText(
            "As alterações não salvas serão descartadas. Deseja realmente sair?",
        ).assertIsDisplayed()
        composeRule.onNodeWithText("Continuar editando").assertIsDisplayed()
        composeRule.onNodeWithText("Descartar e sair").assertIsDisplayed()

        composeRule.onNodeWithText("Continuar editando").performClick()
        composeRule.onNodeWithText("Descartar alterações?").assertDoesNotExist()
        composeRule.onNodeWithText("Etapa 3 de 4").assertExists()
        assertEquals(0, exits)
        assertEquals(0, discards)

        composeRule.onNodeWithTag(AdTags.CANCEL).performClick()
        composeRule.onNodeWithText("Descartar e sair").performClick()
        composeRule.onNodeWithText("Descartar alterações?").assertDoesNotExist()
        // Confirmar descarte descarta o rascunho e retorna direto à origem.
        assertEquals(0, exits)
        assertEquals(1, discards)
    }

    @Test
    fun cancelarNaEtapa4ComDadosPedeConfirmacaoEDescarta() {
        var discards = 0
        show(
            initialState = state(step = 3, dirty = true),
            onDiscard = { discards++ },
        )

        composeRule.onNodeWithTag(AdTags.CANCEL).performClick()
        composeRule.onNodeWithText("Descartar alterações?").assertIsDisplayed()
        composeRule.onNodeWithText("Descartar e sair").performClick()
        composeRule.onNodeWithText("Descartar alterações?").assertDoesNotExist()
        assertEquals(1, discards)
    }

    @Test
    fun cancelarSemDadosRetornaDiretoParaOrigem() {
        var exits = 0
        var discards = 0
        show(
            initialState = state(step = 0, dirty = false),
            onExit = { exits++ },
            onDiscard = { discards++ },
        )

        composeRule.onNodeWithTag(AdTags.CANCEL).performClick()

        composeRule.onNodeWithText("Descartar alterações?").assertDoesNotExist()
        assertEquals(1, exits)
        assertEquals(0, discards)
    }

    @Test
    fun setaVoltaEtapaEPreservaDadosSemPedirDescarte() {
        var exits = 0
        var backSteps = 0
        show(
            initialState = state(step = 1, dirty = true),
            onExit = { exits++ },
            onBackStep = { backSteps++ },
        )

        composeRule.onNodeWithContentDescription("Voltar").performClick()

        composeRule.onNodeWithText("Descartar alterações?").assertDoesNotExist()
        assertEquals(0, exits)
        assertEquals(1, backSteps)
    }

    @Test
    fun primeiraEtapaComDadosPedeConfirmacaoPelaSetaEPeloVoltarDoAndroid() {
        var exits = 0
        show(
            initialState = state(step = 0, dirty = true),
            onExit = { exits++ },
        )

        composeRule.onNodeWithContentDescription("Voltar").performClick()
        composeRule.onNodeWithText("Descartar alterações?").assertIsDisplayed()
        composeRule.onNodeWithText("Continuar editando").performClick()
        composeRule.onNodeWithText("Descartar alterações?").assertDoesNotExist()

        composeRule.runOnUiThread {
            composeRule.activity.onBackPressedDispatcher.onBackPressed()
        }
        composeRule.onNodeWithText("Descartar alterações?").assertIsDisplayed()
        assertEquals(0, exits)
    }

    @Test
    fun voltarDoAndroidRetornaEtapaEPreservaDados() {
        var exits = 0
        var backSteps = 0
        show(
            initialState = state(step = 2, dirty = true),
            onExit = { exits++ },
            onBackStep = { backSteps++ },
        )

        composeRule.runOnUiThread {
            composeRule.activity.onBackPressedDispatcher.onBackPressed()
        }

        composeRule.onNodeWithText("Descartar alterações?").assertDoesNotExist()
        assertEquals(0, exits)
        assertEquals(1, backSteps)
    }

    @Test
    fun semDadosOVoltarDoAndroidNaPrimeiraEtapaSaiDireto() {
        var exits = 0
        show(
            initialState = state(step = 0, dirty = false),
            onExit = { exits++ },
        )

        composeRule.runOnUiThread {
            composeRule.activity.onBackPressedDispatcher.onBackPressed()
        }

        composeRule.onNodeWithText("Descartar alterações?").assertDoesNotExist()
        assertEquals(1, exits)
    }

    @Test
    fun cabecalhoFicaVisivelEmTemaClaroEEscuroSemSobreposicao() {
        var dark by mutableStateOf(false)
        composeRule.setContent {
            DiecastTheme(mode = if (dark) ThemeMode.DARK else ThemeMode.LIGHT) {
                WindowSizeFrame(width = 360.dp, height = 640.dp) {
                    AdEditorContent(
                        state = state(step = 0, dirty = false),
                        onBack = {},
                        onNext = {},
                        onBackStep = {},
                        onUpdateDraft = {},
                        onSelectPhoto = { _, _ -> },
                        onToggleExemplar = {},
                        onRetry = {},
                        onSave = {},
                        onShare = {},
                        onOpenPreferences = {},
                        onAcknowledgeNoPhoto = {},
                    )
                }
            }
        }

        listOf(false, true).forEach { isDark ->
            composeRule.runOnIdle { dark = isDark }
            composeRule.onNodeWithContentDescription("Voltar").assertIsDisplayed()
            composeRule.onNodeWithText("Gerar anúncio").assertIsDisplayed()
            composeRule.onNodeWithContentDescription("Fechar gerador de anúncios")
                .assertDoesNotExist()
            composeRule.onNodeWithTag("ad_close").assertDoesNotExist()
            val back = composeRule.onNodeWithContentDescription("Voltar")
                .getUnclippedBoundsInRoot()
            val title = composeRule.onNodeWithText("Gerar anúncio")
                .getUnclippedBoundsInRoot()
            assertTrue("Título sobrepõe Voltar (tema escuro=$isDark)", title.left >= back.right)
            assertTrue("Título fora da largura (tema escuro=$isDark)", title.right <= 360.dp)
        }
    }

    @Test
    fun cabecalhoFuncionaEmSmartphoneTabletEPaisagem() {
        assertWindowWidthClass(360.dp, WindowWidthSizeClass.Compact)
        assertWindowWidthClass(700.dp, WindowWidthSizeClass.Medium)
        assertWindowWidthClass(1000.dp, WindowWidthSizeClass.Expanded)

        val configs = listOf(
            Triple(360.dp, 640.dp, 1f),
            Triple(700.dp, 640.dp, 1f),
            Triple(1000.dp, 640.dp, 1f),
            Triple(640.dp, 360.dp, 1f),
            Triple(360.dp, 640.dp, 2f),
        )
        var config by mutableStateOf(configs.first())
        composeRule.setContent {
            DiecastTheme {
                val (width, height, fontScale) = config
                WindowSizeFrame(width = width, height = height, fontScale = fontScale) {
                    AdEditorContent(
                        state = state(step = 0, dirty = false),
                        onBack = {},
                        onNext = {},
                        onBackStep = {},
                        onUpdateDraft = {},
                        onSelectPhoto = { _, _ -> },
                        onToggleExemplar = {},
                        onRetry = {},
                        onSave = {},
                        onShare = {},
                        onOpenPreferences = {},
                        onAcknowledgeNoPhoto = {},
                    )
                }
            }
        }

        configs.forEach { target ->
            composeRule.runOnIdle { config = target }
            composeRule.onNodeWithContentDescription("Fechar gerador de anúncios")
                .assertDoesNotExist()
            composeRule.onNodeWithText("Gerar anúncio", substring = true).assertExists()
            composeRule.onNodeWithContentDescription("Voltar").assertExists()
            composeRule.onNodeWithTag(AdTags.CANCEL).assertExists()
        }
    }

    @Test
    fun noveModelosDisponiveisNaEtapa4EMantemDadosAoTrocar() {
        var current by mutableStateOf(state(step = 3, dirty = true))
        composeRule.setContent {
            DiecastTheme {
                WindowSizeFrame(width = 360.dp, height = 640.dp) {
                    AdEditorContent(
                        state = current,
                        onBack = {},
                        onNext = {},
                        onBackStep = {},
                        onUpdateDraft = { transform ->
                            current = current.copy(draft = transform(current.draft), dirty = true)
                        },
                        onSelectPhoto = { _, _ -> },
                        onToggleExemplar = {},
                        onRetry = {},
                        onSave = {},
                        onShare = {},
                        onOpenPreferences = {},
                        onAcknowledgeNoPhoto = {},
                    )
                }
            }
        }

        val labels = listOf(
            "Esportivo", "Premium", "Promocional", "Minimalista", "Futurista",
            "Racing", "Vintage", "Luxo", "Catálogo",
        )
        composeRule.onAllNodesWithTag(AdTags.TEMPLATE).assertCountEquals(9)
        labels.forEach { label ->
            composeRule.onNodeWithText(label).performScrollTo().assertIsDisplayed()
        }
        composeRule.onNodeWithText("Esportivo").assertIsSelected()

        val expected = listOf(
            AdsTemplate.SPORT to "Esportivo",
            AdsTemplate.PREMIUM to "Premium",
            AdsTemplate.PROMO to "Promocional",
            AdsTemplate.MINIMAL to "Minimalista",
            AdsTemplate.FUTURISTIC to "Futurista",
            AdsTemplate.RACING to "Racing",
            AdsTemplate.VINTAGE to "Vintage",
            AdsTemplate.LUXURY to "Luxo",
            AdsTemplate.CATALOG to "Catálogo",
        )
        expected.forEach { (template, label) ->
            composeRule.onNodeWithText(label).performScrollTo().performClick()
            composeRule.waitForIdle()
            assertEquals(template, current.draft.template)
            assertEquals("120,00", current.draft.priceInput)
            assertEquals(setOf(AdPaymentMethod.PIX), current.draft.paymentMethods)
            assertEquals(AdsFormat.VERTICAL, current.draft.format)
            assertEquals(1, current.draft.items.size)
            composeRule.onNodeWithText(label).performScrollTo().assertIsSelected()
        }
        // Trocar o modelo não volta de etapa e mantém as ações da etapa 4.
        composeRule.onNodeWithText("Etapa 4 de 4").assertExists()
        composeRule.onNodeWithTag(AdTags.SAVE).assertExists()
        composeRule.onNodeWithTag(AdTags.SHARE).assertExists()
    }

    @Test
    fun noveModelosCaberEmCelularTabletPaisagemEFonte200() {
        val configs = listOf(
            Triple(360.dp, 640.dp, 1f),
            Triple(700.dp, 640.dp, 1f),
            Triple(1000.dp, 640.dp, 1f),
            Triple(640.dp, 360.dp, 1f),
            Triple(360.dp, 640.dp, 2f),
        )
        var config by mutableStateOf(configs.first())
        var current by mutableStateOf(state(step = 3, dirty = false))
        composeRule.setContent {
            DiecastTheme {
                val (width, height, fontScale) = config
                WindowSizeFrame(width = width, height = height, fontScale = fontScale) {
                    AdEditorContent(
                        state = current,
                        onBack = {},
                        onNext = {},
                        onBackStep = {},
                        onUpdateDraft = { transform ->
                            current = current.copy(draft = transform(current.draft))
                        },
                        onSelectPhoto = { _, _ -> },
                        onToggleExemplar = {},
                        onRetry = {},
                        onSave = {},
                        onShare = {},
                        onOpenPreferences = {},
                        onAcknowledgeNoPhoto = {},
                    )
                }
            }
        }

        val labels = listOf(
            "Minimalista" to AdsTemplate.MINIMAL,
            "Futurista" to AdsTemplate.FUTURISTIC,
            "Racing" to AdsTemplate.RACING,
            "Vintage" to AdsTemplate.VINTAGE,
            "Luxo" to AdsTemplate.LUXURY,
            "Catálogo" to AdsTemplate.CATALOG,
            "Esportivo" to AdsTemplate.SPORT,
        )
        configs.forEach { target ->
            composeRule.runOnIdle { config = target }
            composeRule.onAllNodesWithTag(AdTags.TEMPLATE).assertCountEquals(9)
            labels.forEach { (label, template) ->
                composeRule.onNodeWithText(label).performScrollTo().performClick()
                composeRule.waitForIdle()
                assertEquals(template, current.draft.template)
            }
            composeRule.onNodeWithText("Etapa 4 de 4").assertExists()
            composeRule.onNodeWithTag(AdTags.SAVE).assertExists()
            composeRule.onNodeWithTag(AdTags.SHARE).assertExists()
        }
    }

    @Test
    fun previaVemAntesDasAcoesNaEtapa4() {
        show(initialState = state(step = 3, dirty = false))

        composeRule.onNodeWithText(
            "A pré-visualização aparece quando os dados obrigatórios estiverem preenchidos.",
        ).performScrollTo().assertIsDisplayed()
        val previewTitle = composeRule.onNodeWithText("Pré-visualização")
            .getUnclippedBoundsInRoot()
        val cancel = composeRule.onNodeWithTag(AdTags.CANCEL).getUnclippedBoundsInRoot()
        val save = composeRule.onNodeWithTag(AdTags.SAVE).getUnclippedBoundsInRoot()
        val share = composeRule.onNodeWithTag(AdTags.SHARE).getUnclippedBoundsInRoot()
        val emptyHint = composeRule.onNodeWithText(
            "A pré-visualização aparece quando os dados obrigatórios estiverem preenchidos.",
        ).getUnclippedBoundsInRoot()

        assertTrue(
            "Título da pré-visualização deve ficar acima de Cancelar",
            previewTitle.bottom <= cancel.top,
        )
        assertTrue(
            "Mensagem da pré-visualização deve ficar acima de Cancelar",
            emptyHint.bottom <= cancel.top,
        )
        assertTrue("Salvar deve ficar ao lado de Cancelar", save.left >= cancel.right)
        assertTrue("Compartilhar deve ficar ao lado de Salvar", share.left >= save.right)
    }

    @Test
    fun degradeDoRodapeApareceQuandoHaRolagem() {
        var state by mutableStateOf(state(step = 0, dirty = false))
        composeRule.setContent {
            DiecastTheme {
                WindowSizeFrame(width = 360.dp, height = 560.dp) {
                    AdEditorContent(
                        state = state,
                        onBack = {},
                        onNext = {},
                        onBackStep = {},
                        onUpdateDraft = {},
                        onSelectPhoto = { _, _ -> },
                        onToggleExemplar = {},
                        onRetry = {},
                        onSave = {},
                        onShare = {},
                        onOpenPreferences = {},
                        onAcknowledgeNoPhoto = {},
                    )
                }
            }
        }

        // Etapa 1 sem rolagem não precisa de degradê; etapa 4 com prévia (9:16) e rolagem exibe o degradê.
        composeRule.onNodeWithTag(AdTags.FOOTER_FADE).assertDoesNotExist()
        val previewBytes = ByteArrayOutputStream().use { out ->
            Bitmap.createBitmap(1, 1, Bitmap.Config.ARGB_8888)
                .compress(Bitmap.CompressFormat.PNG, 100, out)
            out.toByteArray()
        }
        state = state.copy(step = 3, previewBytes = previewBytes)
        composeRule.waitForIdle()
        composeRule.onNodeWithTag(AdTags.FOOTER_FADE).assertExists()
    }

    @Test
    fun acoesDasEtapas1A3FicamFixasNoRodape() {
        show(initialState = state(step = 2, dirty = false), height = 400.dp)

        composeRule.onNodeWithTag(AdTags.CANCEL).assertIsDisplayed()
        composeRule.onNodeWithTag(AdTags.NEXT).assertIsDisplayed()
    }

    @Test
    fun acoesDaEtapa4FicamFixasNoRodape() {
        show(initialState = state(step = 3, dirty = false), height = 400.dp)

        composeRule.onNodeWithTag(AdTags.CANCEL).assertIsDisplayed()
        composeRule.onNodeWithTag(AdTags.SAVE).assertIsDisplayed()
        composeRule.onNodeWithTag(AdTags.SHARE).assertIsDisplayed()
    }

    @Test
    fun salvarMostraIndicadorSoNoBotaoTocado() {
        var state by mutableStateOf(state(step = 3, dirty = false))
        composeRule.setContent {
            DiecastTheme {
                WindowSizeFrame(width = 360.dp, height = 640.dp) {
                    AdEditorContent(
                        state = state,
                        onBack = {},
                        onNext = {},
                        onBackStep = {},
                        onUpdateDraft = {},
                        onSelectPhoto = { _, _ -> },
                        onToggleExemplar = {},
                        onRetry = {},
                        onSave = { state = state.copy(busy = true) },
                        onShare = { state = state.copy(busy = true) },
                        onOpenPreferences = {},
                        onAcknowledgeNoPhoto = {},
                    )
                }
            }
        }

        composeRule.onNodeWithTag(AdTags.SAVE).performClick()
        composeRule.waitForIdle()

        composeRule.onNode(
            hasTestTag(AdTags.SAVE) and
                hasAnyDescendant(hasProgressBarRangeInfo(ProgressBarRangeInfo.Indeterminate)),
        ).assertExists()
        composeRule.onNode(
            hasTestTag(AdTags.SHARE) and
                hasAnyDescendant(hasProgressBarRangeInfo(ProgressBarRangeInfo.Indeterminate)),
        ).assertDoesNotExist()
    }

    @Test
    fun compartilharMostraIndicadorSoNoBotaoTocado() {
        var state by mutableStateOf(state(step = 3, dirty = false))
        composeRule.setContent {
            DiecastTheme {
                WindowSizeFrame(width = 360.dp, height = 640.dp) {
                    AdEditorContent(
                        state = state,
                        onBack = {},
                        onNext = {},
                        onBackStep = {},
                        onUpdateDraft = {},
                        onSelectPhoto = { _, _ -> },
                        onToggleExemplar = {},
                        onRetry = {},
                        onSave = { state = state.copy(busy = true) },
                        onShare = { state = state.copy(busy = true) },
                        onOpenPreferences = {},
                        onAcknowledgeNoPhoto = {},
                    )
                }
            }
        }

        composeRule.onNodeWithTag(AdTags.SHARE).performClick()
        composeRule.waitForIdle()

        composeRule.onNode(
            hasTestTag(AdTags.SHARE) and
                hasAnyDescendant(hasProgressBarRangeInfo(ProgressBarRangeInfo.Indeterminate)),
        ).assertExists()
        composeRule.onNode(
            hasTestTag(AdTags.SAVE) and
                hasAnyDescendant(hasProgressBarRangeInfo(ProgressBarRangeInfo.Indeterminate)),
        ).assertDoesNotExist()
    }

    @Test
    fun trocaPuraOcultaPrecoECondicaoEExibeAviso() {
        val sale = state(step = 1, dirty = false)
        val trade = sale.copy(
            draft = sale.draft.copy(
                priceInput = "",
                priceMode = null,
                items = listOf(
                    AdDraftItem(
                        exemplarId = "e1",
                        sortOrder = 0,
                        availability = br.com.diecastcollector.domain.model.DuplicateAvailability.TRADE,
                    ),
                ),
            ),
        )
        var current by mutableStateOf(trade)
        composeRule.setContent {
            DiecastTheme {
                WindowSizeFrame(width = 360.dp, height = 640.dp) {
                    AdEditorContent(
                        state = current,
                        onBack = {},
                        onNext = {},
                        onBackStep = {},
                        onUpdateDraft = {},
                        onSelectPhoto = { _, _ -> },
                        onToggleExemplar = {},
                        onRetry = {},
                        onSave = {},
                        onShare = {},
                        onOpenPreferences = {},
                        onAcknowledgeNoPhoto = {},
                    )
                }
            }
        }
        composeRule.onNodeWithTag(AdTags.PRICE).assertDoesNotExist()
        composeRule.onNodeWithTag(AdTags.PRICE_MODE).assertDoesNotExist()
        composeRule.onNodeWithTag(AdTags.PAYMENT_CHIPS).assertDoesNotExist()
        composeRule.onNodeWithText("Preço fixo").assertDoesNotExist()
        composeRule.onNodeWithText("Preço negociável").assertDoesNotExist()
        composeRule.onNodeWithText("Formas de pagamento").assertDoesNotExist()
        composeRule.onNodeWithText("Anúncio para troca: sem preço nem pagamento.").assertExists()

        composeRule.runOnIdle { current = sale }
        composeRule.onNodeWithTag(AdTags.PRICE).assertExists()
        composeRule.onNodeWithTag(AdTags.PRICE_MODE).assertExists()
        composeRule.onNodeWithTag(AdTags.PAYMENT_CHIPS).assertExists()
        composeRule.onNodeWithText("Preço fixo").assertExists()
        composeRule.onNodeWithText("Anúncio para troca: sem preço nem pagamento.").assertDoesNotExist()
    }
}
