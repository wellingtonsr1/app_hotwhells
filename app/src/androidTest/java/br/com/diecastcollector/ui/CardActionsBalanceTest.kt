package br.com.diecastcollector.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.test.platform.app.InstrumentationRegistry
import br.com.diecastcollector.R
import br.com.diecastcollector.testing.WindowSizeFrame
import br.com.diecastcollector.testing.WindowSizeFrameTags
import br.com.diecastcollector.ui.components.ActionEmphasis
import br.com.diecastcollector.ui.components.AdaptableCardActions
import br.com.diecastcollector.ui.components.CardAction
import br.com.diecastcollector.ui.theme.DiecastTheme
import br.com.diecastcollector.ui.theme.ThemeMode
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/**
 * Distribuição das ações no cartão (SPEC 022, seção 15 — T15).
 *
 * Com uma, duas e três ações, cada rótulo fica inteiro dentro do próprio botão, os botões
 * ficam dentro da largura do cartão e sobra pelo menos 8 dp entre áreas vizinhas. Quando a
 * largura não comporta, as ações vão para o menu com o rótulo inteiro.
 */
class CardActionsBalanceTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val strings: android.content.res.Resources
        get() = InstrumentationRegistry.getInstrumentation().targetContext.resources

    private fun acoes(quantidade: Int): List<CardAction> {
        val todas = listOf(
            CardAction(
                label = strings.getString(R.string.wishlist_buy),
                onClick = {},
                emphasis = ActionEmphasis.CONTEXTUAL,
            ),
            CardAction(
                label = strings.getString(R.string.wishlist_open_link),
                onClick = {},
                emphasis = ActionEmphasis.SECONDARY,
            ),
            CardAction(
                label = strings.getString(R.string.wishlist_dismiss),
                onClick = {},
                emphasis = ActionEmphasis.DESTRUCTIVE,
            ),
        )
        return todas.take(quantidade)
    }

    private fun renderiza(quantidade: Int, largura: Int, fonte: Float = 1f) {
        composeRule.setContent {
            DiecastTheme(mode = ThemeMode.LIGHT) {
                WindowSizeFrame(width = largura.dp, fontScale = fonte) {
                    AdaptableCardActions(actions = acoes(quantidade))
                }
            }
        }
        composeRule.waitForIdle()
    }

    private fun confereLinha(rotulos: List<String>, largura: Int) {
        // A moldura maior que a tela fica deslocada; os limites são relativos a ela.
        val frame = composeRule.onNodeWithTag(WindowSizeFrameTags.FRAME)
            .getUnclippedBoundsInRoot()
        val botoes = rotulos.map { rotulo ->
            composeRule.onNode(hasText(rotulo) and hasClickAction()).getUnclippedBoundsInRoot()
        }

        botoes.forEachIndexed { indice, botao ->
            val esquerda = botao.left.value - frame.left.value
            val direita = botao.right.value - frame.left.value
            assertTrue(
                "Botão ${rotulos[indice]} passou da borda direita",
                direita <= largura + 1f,
            )
            assertTrue(
                "Botão ${rotulos[indice]} saiu à esquerda",
                esquerda >= -1f,
            )
            if (indice == 0) {
                assertTrue(
                    "Botão ${rotulos[indice]} não está alinhado ao início do bloco: $esquerda",
                    kotlin.math.abs(esquerda) <= 1f,
                )
            }
            assertTrue(
                "Botão ${rotulos[indice]} abaixo de 48 dp",
                (botao.bottom - botao.top).value >= 48f,
            )
        }

        // Separação mínima entre áreas vizinhas (FR-4020).
        botoes.zipWithNext().forEachIndexed { indice, (esquerda, direita) ->
            assertTrue(
                "Separação menor que 8 dp entre ${rotulos[indice]} e ${rotulos[indice + 1]}",
                (direita.left - esquerda.right).value >= 8f,
            )
        }

        // Nenhuma sobreposição entre botões vizinhos.
        botoes.zipWithNext().forEach { (esquerda, direita) ->
            assertTrue("Botões sobrepostos", direita.left >= esquerda.right)
        }
    }

    @Test
    fun duasAcoesFicamLadoALadoEm360Dp() {
        val rotulos = listOf(
            strings.getString(R.string.wishlist_buy),
            strings.getString(R.string.wishlist_open_link),
        )
        renderiza(rotulos.size, 360)

        rotulos.forEach { composeRule.onNodeWithText(it).assertExists() }
        confereLinha(rotulos, 360)
        // Padrão compacto do cartão (seção 16): 12 dp de cada lado do rótulo, sem esticar.
        conferePaddingCompacto(rotulos)
    }

    /** Cada botão do cartão carrega o padding do padrão compacto, não o de tela (FR-4043). */
    private fun conferePaddingCompacto(rotulos: List<String>) {
        rotulos.forEach { rotulo ->
            val botao = composeRule
                .onNode(hasText(rotulo) and hasClickAction())
                .getUnclippedBoundsInRoot()
            val texto = composeRule
                .onNodeWithText(rotulo, useUnmergedTree = true)
                .getUnclippedBoundsInRoot()
            val padding = (texto.left - botao.left).value + (botao.right - texto.right).value
            assertTrue(
                "Padding compacto diferente de 24 dp em $rotulo: $padding",
                kotlin.math.abs(padding - 24f) <= 1.5f,
            )
        }
    }

    @Test
    fun tresAcoesFicamLadoALadoEm700Dp() {
        val rotulos = listOf(
            strings.getString(R.string.wishlist_buy),
            strings.getString(R.string.wishlist_open_link),
            strings.getString(R.string.wishlist_dismiss),
        )
        renderiza(rotulos.size, 700)

        // A caixa de 700 dp é maior que a tela do emulador: o nó existe e é medido,
        // mesmo quando fica fora da janela visível.
        rotulos.forEach { composeRule.onNodeWithText(it).assertExists() }
        confereLinha(rotulos, 700)
    }

    @Test
    fun quandoNaoCabeAsAcoesVaoParaOMenuComRotuloInteiro() {
        val rotulos = listOf(
            strings.getString(R.string.wishlist_buy),
            strings.getString(R.string.wishlist_open_link),
            strings.getString(R.string.wishlist_dismiss),
        )
        // Fonte 200% em 360 dp: três rótulos inteiros não cabem na linha.
        renderiza(rotulos.size, 360, fonte = 2f)

        composeRule
            .onNodeWithContentDescription(strings.getString(R.string.common_more_actions))
            .assertIsDisplayed()
            .performClick()
        rotulos.forEach { composeRule.onNodeWithText(it).assertIsDisplayed() }
    }
}
