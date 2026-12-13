package br.com.diecastcollector.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.test.platform.app.InstrumentationRegistry
import br.com.diecastcollector.R
import br.com.diecastcollector.testing.WindowSizeFrame
import br.com.diecastcollector.ui.components.ActionEmphasis
import br.com.diecastcollector.ui.components.ActionPresentation
import br.com.diecastcollector.ui.components.AdaptableCardActions
import br.com.diecastcollector.ui.components.AppActionButton
import br.com.diecastcollector.ui.components.AppActionDefaults
import br.com.diecastcollector.ui.components.CardAction
import br.com.diecastcollector.ui.theme.DiecastTheme
import br.com.diecastcollector.ui.theme.ThemeMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import kotlin.math.abs

/**
 * Compactação e proporção dos botões (SPEC 022, seção 16 — T19 a T24).
 *
 * Largura pelo conteúdo, padding do padrão, rótulo em uma linha sem dividir palavra, altura
 * uniforme, 8 dp entre vizinhos e área de toque de 48 dp.
 */
class ActionCompactionTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val strings: android.content.res.Resources
        get() = InstrumentationRegistry.getInstrumentation().targetContext.resources

    /** Rótulo de uma palavra: é o caso que aparecia dividido como «Exclu/ir». */
    private val umaPalavra: String
        get() = strings.getString(R.string.variant_archive_confirm)

    private fun renderizaBotaoUnico(
        rotulo: String,
        presentation: ActionPresentation,
        largura: Int = 360,
        fonte: Float = 1f,
    ) {
        composeRule.setContent {
            DiecastTheme(mode = ThemeMode.LIGHT) {
                WindowSizeFrame(width = largura.dp, fontScale = fonte) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        AppActionButton(
                            label = rotulo,
                            emphasis = ActionEmphasis.SECONDARY,
                            onClick = {},
                            presentation = presentation,
                        )
                    }
                }
            }
        }
        composeRule.waitForIdle()
    }

    /** Soma dos paddings horizontais: espaço entre a borda do botão e o rótulo. */
    private fun paddingHorizontal(rotulo: String): Float {
        val botao = composeRule
            .onNode(hasText(rotulo) and hasClickAction())
            .getUnclippedBoundsInRoot()
        val texto = composeRule
            .onNodeWithText(rotulo, useUnmergedTree = true)
            .getUnclippedBoundsInRoot()
        return (texto.left - botao.left).value + (botao.right - texto.right).value
    }

    @Test
    fun compactoUsaPaddingDe12DpECresceComORotulo() {
        renderizaBotaoUnico(umaPalavra, ActionPresentation.COMPACT)

        // Dois lados de 12 dp: largura = rótulo + 24 dp, e não a largura da tela.
        assertEquals(24f, paddingHorizontal(umaPalavra), 1.5f)
        val botao = composeRule
            .onNode(hasText(umaPalavra) and hasClickAction())
            .getUnclippedBoundsInRoot()
        assertTrue(
            "Botão compacto esticou até a borda: ${botao.right - botao.left}",
            (botao.right - botao.left).value < 300f,
        )
    }

    @Test
    fun convencionalUsaPaddingDe24Dp() {
        renderizaBotaoUnico(umaPalavra, ActionPresentation.CONVENTIONAL)

        assertEquals(48f, paddingHorizontal(umaPalavra), 1.5f)
    }

    @Test
    fun palavraNaoEDivididaMesmoEmEspacoEstreito() {
        // Dois botões com o mesmo rótulo: um num bloco de 200 dp, outro solto. Com fonte
        // dobrada, o estreito não pode amassar o texto; a largura do rótulo tem de ser a
        // mesma, porque a palavra fica inteira em uma linha (FR-4045).
        composeRule.setContent {
            DiecastTheme(mode = ThemeMode.LIGHT) {
                WindowSizeFrame(width = 360.dp, fontScale = 2f) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.width(200.dp).testTag("estreito")) {
                            AppActionButton(
                                label = umaPalavra,
                                emphasis = ActionEmphasis.SECONDARY,
                                onClick = {},
                                presentation = ActionPresentation.COMPACT,
                            )
                        }
                        AppActionButton(
                            label = umaPalavra,
                            emphasis = ActionEmphasis.SECONDARY,
                            onClick = {},
                            presentation = ActionPresentation.COMPACT,
                            modifier = Modifier.testTag("solto"),
                        )
                    }
                }
            }
        }
        composeRule.waitForIdle()

        val estreito = composeRule
            .onNode(
                hasText(umaPalavra) and
                    hasAnyAncestor(hasTestTag("estreito")) and
                    !hasClickAction(),
                useUnmergedTree = true,
            )
            .getUnclippedBoundsInRoot()
        val solto = composeRule
            .onNode(
                hasText(umaPalavra) and
                    hasAnyAncestor(hasTestTag("solto")) and
                    !hasClickAction(),
                useUnmergedTree = true,
            )
            .getUnclippedBoundsInRoot()

        // Uma linha só: a altura do rótulo não dobra e a largura não encolhe.
        assertEquals(
            "Rótulo dividido em duas linhas no espaço estreito",
            (solto.bottom - solto.top).value,
            (estreito.bottom - estreito.top).value,
            1f,
        )
        assertTrue(
            "Rótulo amassado no espaço estreito",
            abs((solto.right - solto.left).value - (estreito.right - estreito.left).value) < 1f,
        )
    }

    @Test
    fun grupoNaoEsticaNemApertaOsBotoes() {
        val rotulos = listOf(
            strings.getString(R.string.wishlist_buy),
            strings.getString(R.string.wishlist_open_link),
            strings.getString(R.string.wishlist_dismiss),
        )
        composeRule.setContent {
            DiecastTheme(mode = ThemeMode.LIGHT) {
                WindowSizeFrame(width = 700.dp) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(AppActionDefaults.Spacing),
                    ) {
                        rotulos.forEach { rotulo ->
                            AppActionButton(
                                label = rotulo,
                                emphasis = ActionEmphasis.SECONDARY,
                                onClick = {},
                                presentation = ActionPresentation.COMPACT,
                            )
                        }
                    }
                }
            }
        }
        composeRule.waitForIdle()

        val botoes = rotulos.map { rotulo ->
            composeRule.onNode(hasText(rotulo) and hasClickAction()).getUnclippedBoundsInRoot()
        }

        // Altura uniforme no grupo (FR-4047).
        val alturas = botoes.map { (it.bottom - it.top).value }
        alturas.forEach { altura ->
            assertEquals("Altura diferente no grupo", alturas.first(), altura, 0.5f)
            assertTrue("Altura abaixo de 48 dp: $altura", altura >= 48f)
        }

        // Largura pelo conteúdo: rótulos diferentes não viram colunas iguais (FR-4041).
        assertNotEquals(
            "Botões esticados para a mesma largura",
            (botoes[0].right - botoes[0].left).value,
            (botoes[1].right - botoes[1].left).value,
        )

        // 8 dp entre áreas vizinhas (FR-4046).
        botoes.zipWithNext().forEach { (esquerda, direita) ->
            assertEquals(
                "Espaçamento diferente de 8 dp",
                8f,
                (direita.left - esquerda.right).value,
                1f,
            )
        }
    }

    @Test
    fun capsulaMenorComAreaDeToqueDe48Dp() {
        renderizaBotaoUnico(umaPalavra, ActionPresentation.COMPACT)

        val botao = composeRule
            .onNode(hasText(umaPalavra) and hasClickAction())
            .getUnclippedBoundsInRoot()
        val texto = composeRule
            .onNodeWithText(umaPalavra, useUnmergedTree = true)
            .getUnclippedBoundsInRoot()

        // Toque de 48 dp (FR-4019), sem a cápsula crescer junto (FR-4053).
        assertTrue(
            "Altura de toque abaixo de 48 dp: ${botao.bottom - botao.top}",
            (botao.bottom - botao.top).value >= 48f,
        )
        assertTrue(
            "Largura de toque abaixo de 48 dp: ${botao.right - botao.left}",
            (botao.right - botao.left).value >= 48f,
        )
        assertTrue(
            "Cápsula com a altura da área de toque: ${texto.bottom - texto.top}",
            (texto.bottom - texto.top).value < (botao.bottom - botao.top).value,
        )
    }

    @Test
    fun grupoLongoDemaisVaiParaOMenuComRotuloInteiro() {
        val longos = listOf("Registrar disponibilidade", "Abrir negociação")
        composeRule.setContent {
            DiecastTheme(mode = ThemeMode.LIGHT) {
                // Fonte dobrada: os dois rótulos inteiros não cabem numa linha de 360 dp.
                WindowSizeFrame(width = 360.dp, fontScale = 2f) {
                    AdaptableCardActions(
                        actions = longos.map { CardAction(label = it, onClick = {}) },
                    )
                }
            }
        }
        composeRule.waitForIdle()

        // Não cabe na linha: menu de três pontos, sem apertar os rótulos (FR-4048).
        composeRule
            .onNodeWithContentDescription(strings.getString(R.string.common_more_actions))
            .assertExists()
            .performClick()
        longos.forEach { composeRule.onNodeWithText(it).assertIsDisplayed() }
    }
}
