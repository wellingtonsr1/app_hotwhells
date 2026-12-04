package br.com.diecastcollector.help

import androidx.activity.ComponentActivity
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.DeviceConfigurationOverride
import androidx.compose.ui.test.ForcedSize
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import br.com.diecastcollector.feature.help.HelpBlock
import br.com.diecastcollector.feature.help.HelpGroup
import br.com.diecastcollector.feature.help.HelpSection
import br.com.diecastcollector.feature.help.HelpSectionSummary
import br.com.diecastcollector.feature.help.HelpTestTags
import br.com.diecastcollector.feature.help.HelpTopic
import br.com.diecastcollector.feature.help.HelpTopicContent
import br.com.diecastcollector.feature.help.HelpTopicSummary
import br.com.diecastcollector.feature.help.HelpTopicUiState
import br.com.diecastcollector.feature.help.ManualManifest
import br.com.diecastcollector.feature.help.helpUsesTwoPane
import br.com.diecastcollector.ui.components.LocalWindowSizeClass
import br.com.diecastcollector.ui.components.windowSizeClassFor
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Sumário responsivo no leitor (T041, US5, SC-2010).
 *
 * Na janela compacta o sumário é uma gaveta modal, fechada pela seta do sistema; a partir
 * da média ele vira painel lateral ao lado do capítulo, aberto sob demanda e sem cobrir o
 * texto. A central mantém a lista-detalhe que já existia.
 */
@RunWith(AndroidJUnit4::class)
class HelpResponsiveTocTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun compactaUsaGavetaEASetaDoSistemaFecha() {
        render(width = 360.dp, height = 640.dp)

        // Fechado: a gaveta pode continuar composta, mas fora da tela.
        assertTocHidden()

        composeRule.onNodeWithTag(HelpTestTags.TOC_ACTION).performClick()
        composeRule.onNodeWithTag(HelpTestTags.TOC_PANEL).assertIsDisplayed()

        composeRule.activityRule.scenario.onActivity { activity ->
            activity.onBackPressedDispatcher.onBackPressed()
        }
        composeRule.waitForIdle()
        assertTocHidden()
        // Fechada a gaveta, o capítulo volta a ser o conteúdo visível.
        composeRule.onNodeWithText(PARAGRAPH).assertIsDisplayed()
    }

    @Test
    fun mediaAbrePainelLateralSemCobrirOCapitulo() {
        render(width = 700.dp, height = 900.dp)

        // Sob demanda: nada de painel permanente ao abrir o capítulo.
        composeRule.onAllNodesWithTag(HelpTestTags.TOC_PANEL).fetchSemanticsNodes().let { nodes ->
            assertTrue("o painel lateral não deveria abrir junto com o capítulo", nodes.isEmpty())
        }
        composeRule.onNodeWithText(PARAGRAPH).assertIsDisplayed()

        composeRule.onNodeWithTag(HelpTestTags.TOC_ACTION).performClick()
        composeRule.onNodeWithTag(HelpTestTags.TOC_PANEL).assertIsDisplayed()

        val panel = composeRule.onNodeWithTag(HelpTestTags.TOC_PANEL)
            .fetchSemanticsNode().boundsInRoot
        val article = composeRule.onNodeWithText(PARAGRAPH)
            .fetchSemanticsNode().boundsInRoot
        assertTrue("o painel cobriu o capítulo", panel.right <= article.left + 0.5f)
        composeRule.onNodeWithText(PARAGRAPH).assertIsDisplayed()
    }

    @Test
    fun centralMantemListaDetalheAPartirDaClasseMedia() {
        assertFalse(helpUsesTwoPane(windowSizeClassFor(360.dp, 640.dp)))
        assertTrue(helpUsesTwoPane(windowSizeClassFor(700.dp, 900.dp)))
        assertTrue(helpUsesTwoPane(windowSizeClassFor(900.dp, 800.dp)))
    }

    private fun render(width: Dp, height: Dp) {
        val overrides = DeviceConfigurationOverride.ForcedSize(DpSize(width, height))

        composeRule.setContent {
            DeviceConfigurationOverride(overrides) {
                CompositionLocalProvider(
                    LocalWindowSizeClass provides windowSizeClassFor(width, height),
                ) {
                    HelpTopicContent(
                        state = state(),
                        onBack = {},
                        onOpenTopic = {},
                        onHome = {},
                        onSearch = {},
                        onRetry = {},
                    )
                }
            }
        }
        composeRule.waitForIdle()
    }

    private fun assertTocHidden() {
        val nodes = composeRule.onAllNodesWithTag(HelpTestTags.TOC_PANEL).fetchSemanticsNodes()
        if (nodes.isNotEmpty()) {
            composeRule.onNodeWithTag(HelpTestTags.TOC_PANEL).assertIsNotDisplayed()
        }
    }

    private fun state(): HelpTopicUiState.Ready = HelpTopicUiState.Ready(
        topic = HelpTopic(
            id = "1-teste",
            number = 1,
            title = "Teste",
            anchor = "1-teste",
            groupId = "teste",
            intro = listOf(HelpBlock.Paragraph(id = "1#intro#0", text = PARAGRAPH)),
            sections = listOf(
                HelpSection(
                    id = "um",
                    title = "Primeira",
                    anchor = "um",
                    blocks = listOf(
                        HelpBlock.Paragraph(id = "1#um#0", text = "Texto da primeira seção."),
                    ),
                ),
                HelpSection(
                    id = "dois",
                    title = "Segunda",
                    anchor = "dois",
                    blocks = listOf(
                        HelpBlock.Paragraph(id = "1#dois#0", text = "Texto da segunda seção."),
                    ),
                ),
            ),
            figures = emptyList(),
            faq = emptyList(),
            elements = emptyList(),
        ),
        blockId = null,
        openAtStart = false,
        nextTopicId = null,
        sectionId = null,
        manifest = manifest(),
        previousTopicId = null,
        chapterPosition = 1,
        totalChapters = 1,
        fromRoute = null,
    )

    private fun manifest(): ManualManifest = ManualManifest(
        manualVersion = "0.1.0",
        declaredAt = "2026-12-04",
        sha256 = "0".repeat(64),
        stampCommit = "0000000",
        stampDate = "2026-12-04",
        appVersionName = "0.1.0",
        appVersionCode = 1,
        excludedHistorical = 0,
        groups = listOf(
            HelpGroup(id = "teste", title = "Teste", order = 1, topicIds = listOf("1-teste")),
        ),
        topics = listOf(
            HelpTopicSummary(
                id = "1-teste",
                number = 1,
                title = "Teste",
                groupId = "teste",
                order = 1,
                anchor = "1-teste",
                relation = "capítulo",
                screens = emptyList(),
                covers = emptyList(),
                subject = false,
                blocks = 3,
                figures = emptyList(),
                hasQuickHelp = false,
                sections = listOf(
                    HelpSectionSummary(id = "um", title = "Primeira", anchor = "um"),
                    HelpSectionSummary(id = "dois", title = "Segunda", anchor = "dois"),
                ),
            ),
        ),
    )

    private companion object {
        const val PARAGRAPH = "Parágrafo único do capítulo."
    }
}
