package br.com.diecastcollector.ui

import androidx.compose.foundation.layout.width
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.test.platform.app.InstrumentationRegistry
import br.com.diecastcollector.R
import br.com.diecastcollector.feature.wishlist.wishlistCardActions
import br.com.diecastcollector.ui.components.ActionComponent
import br.com.diecastcollector.ui.components.ActionEmphasis
import br.com.diecastcollector.ui.components.AdaptableCardActions
import br.com.diecastcollector.ui.components.CardAction
import br.com.diecastcollector.ui.components.resolveActionStyle
import br.com.diecastcollector.ui.theme.DiecastTheme
import br.com.diecastcollector.ui.theme.ThemeMode
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

/**
 * Ações de cartão se apresentam como ação (SPEC 022, T01 — T040/T041).
 *
 * «Comprei» tonal, «Abrir link» e «Desistir» com contorno; a destrutiva leva o rótulo em
 * erro. Com fonte 200% as ações passam para o menu e os rótulos continuam inteiros.
 */
class CardAffordanceTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val strings: android.content.res.Resources
        get() = InstrumentationRegistry.getInstrumentation().targetContext.resources

    private fun wishlistActions(withLink: Boolean = true): List<CardAction> {
        var captured: List<CardAction> = emptyList()
        composeRule.setContent {
            DiecastTheme(mode = ThemeMode.LIGHT) {
                captured = wishlistCardActions(
                    referenceUrl = if (withLink) "https://exemplo.test/item" else null,
                    working = false,
                    onBuy = {},
                    onDismiss = {},
                    onOpenLink = {},
                )
            }
        }
        composeRule.waitForIdle()
        return captured
    }

    @Test
    fun compraiEhTonalAbrirLinkEDesistirTemContorno() {
        val acoes = wishlistActions()

        val comprar = acoes.first { it.label == strings.getString(R.string.wishlist_buy) }
        val abrir = acoes.first { it.label == strings.getString(R.string.wishlist_open_link) }
        val desistir = acoes.first { it.label == strings.getString(R.string.wishlist_dismiss) }

        assertEquals(ActionEmphasis.CONTEXTUAL, comprar.emphasis)
        assertEquals(ActionEmphasis.SECONDARY, abrir.emphasis)
        assertEquals(ActionEmphasis.DESTRUCTIVE, desistir.emphasis)
    }

    @Test
    fun destrutivaEhDeContornoComRotuloEmErro() {
        val desistir = wishlistActions()
            .first { it.label == strings.getString(R.string.wishlist_dismiss) }

        val estilo = resolveActionStyle(desistir.emphasis)
        assertEquals(ActionComponent.OUTLINED, estilo.component)
        assertEquals(
            br.com.diecastcollector.ui.components.ActionColorRole.ERROR,
            estilo.labelRole,
        )
    }

    @Test
    fun semLinkOSCartaoMostraDuasAcoes() {
        val acoes = wishlistActions(withLink = false)

        assertEquals(2, acoes.size)
        assertEquals(
            listOf(
                strings.getString(R.string.wishlist_buy),
                strings.getString(R.string.wishlist_dismiss),
            ),
            acoes.map { it.label },
        )
    }

    @Test
    fun comFonteDobradaAsAcoesVaoParaOMenuComRotuloInteiro() {
        val comprar = strings.getString(R.string.wishlist_buy)
        val abrir = strings.getString(R.string.wishlist_open_link)
        val desistir = strings.getString(R.string.wishlist_dismiss)
        val maisAcoes = strings.getString(R.string.common_more_actions)

        // 320 dp com três ações de 192 dp cada: o mesmo caso de fonte 200% em 360 dp.
        composeRule.setContent {
            DiecastTheme(mode = ThemeMode.LIGHT) {
                AdaptableCardActions(
                    actions = listOf(
                        CardAction(comprar, {}, ActionEmphasis.CONTEXTUAL),
                        CardAction(abrir, {}, ActionEmphasis.SECONDARY),
                        CardAction(desistir, {}, ActionEmphasis.DESTRUCTIVE),
                    ),
                    modifier = Modifier.width(320.dp),
                    minActionWidth = 192.dp,
                )
            }
        }

        composeRule.onNodeWithContentDescription(maisAcoes).assertIsDisplayed().performClick()
        listOf(comprar, abrir, desistir).forEach { rotulo ->
            composeRule.onNodeWithText(rotulo).assertIsDisplayed()
        }
    }
}
