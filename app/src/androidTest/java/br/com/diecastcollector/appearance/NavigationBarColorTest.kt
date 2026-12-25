package br.com.diecastcollector.appearance

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import java.util.concurrent.atomic.AtomicReference
import br.com.diecastcollector.ui.components.selectionNavigationBarItemColors
import br.com.diecastcollector.ui.components.selectionNavigationRailItemColors
import br.com.diecastcollector.ui.theme.DiecastTheme
import br.com.diecastcollector.ui.theme.ThemeMode
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * O indicador da aba ativa usa a mesma cor de opção selecionada do resto do app: o mesmo
 * laranja (#F26B21) nos dois temas, com ícone/rótulo escuros. Vale para a barra inferior e
 * para o trilho, que compartilham os helpers de cor com o shell real.
 */
@RunWith(AndroidJUnit4::class)
class NavigationBarColorTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun barraNoTemaClaroUsaLaranja() {
        assertIndicatorColor(ThemeMode.LIGHT, 0xFFF26B21.toInt(), useRail = false)
    }

    @Test
    fun barraNoTemaEscuroUsaLaranja() {
        assertIndicatorColor(ThemeMode.DARK, 0xFFF26B21.toInt(), useRail = false)
    }

    @Test
    fun trilhoNoTemaClaroUsaLaranja() {
        assertIndicatorColor(ThemeMode.LIGHT, 0xFFF26B21.toInt(), useRail = true)
    }

    @Test
    fun trilhoNoTemaEscuroUsaLaranja() {
        assertIndicatorColor(ThemeMode.DARK, 0xFFF26B21.toInt(), useRail = true)
    }

    private fun assertIndicatorColor(mode: ThemeMode, expected: Int, useRail: Boolean) {
        val selectedTextColor = AtomicReference<Int?>(null)
        composeRule.setContent {
            DiecastTheme(mode = mode) {
                if (useRail) {
                    selectedTextColor.set(selectionNavigationRailItemColors().selectedTextColor.toArgb())
                } else {
                    selectedTextColor.set(selectionNavigationBarItemColors().selectedTextColor.toArgb())
                }
                if (useRail) {
                    NavigationRail(modifier = Modifier.testTag(TAG)) {
                        NavigationRailItem(
                            selected = true,
                            onClick = {},
                            icon = { Icon(Icons.Filled.Home, contentDescription = "Painel") },
                            label = { Text("Painel") },
                            colors = selectionNavigationRailItemColors(),
                        )
                    }
                } else {
                    NavigationBar(modifier = Modifier.testTag(TAG)) {
                        NavigationBarItem(
                            selected = true,
                            onClick = {},
                            icon = { Icon(Icons.Filled.Home, contentDescription = "Painel") },
                            label = { Text("Painel") },
                            colors = selectionNavigationBarItemColors(),
                        )
                    }
                }
            }
        }
        composeRule.waitForIdle()

        val bitmap = composeRule.onNodeWithTag(TAG).captureToImage().asAndroidBitmap()
        var found = false
        for (y in 0 until bitmap.height) {
            for (x in 0 until bitmap.width) {
                if (bitmap.getPixel(x, y) == expected) {
                    found = true
                    break
                }
            }
            if (found) break
        }
        assertTrue(
            "${if (useRail) "trilho" else "barra"} no tema $mode: esperava o indicador #" +
                "%08X".format(expected),
            found,
        )
        composeRule.runOnIdle {
            assertTrue(
                "${if (useRail) "trilho" else "barra"} no tema $mode: o rótulo selecionado " +
                    "precisa usar o acento #%08X, e não o conteúdo escuro".format(expected),
                selectedTextColor.get() == expected,
            )
        }
    }

    private companion object {
        const val TAG = "shell-navigation-test"
    }
}
