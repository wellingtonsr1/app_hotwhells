package br.com.diecastcollector.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.test.assertIsNotFocused
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.dp
import androidx.test.platform.app.InstrumentationRegistry
import br.com.diecastcollector.R
import br.com.diecastcollector.domain.repository.ExemplarDependents
import br.com.diecastcollector.feature.catalog.DeleteExemplarDialog
import br.com.diecastcollector.ui.components.ActionColorRole
import br.com.diecastcollector.ui.components.ActionComponent
import br.com.diecastcollector.ui.components.ActionEmphasis
import br.com.diecastcollector.ui.components.AppActionButton
import br.com.diecastcollector.ui.components.resolveActionStyle
import br.com.diecastcollector.ui.theme.DiecastTheme
import br.com.diecastcollector.ui.theme.ThemeMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/**
 * Sinal de risco (SPEC 022, T031/T032 — FR-4006/FR-4007/RN-403).
 *
 * A ação destrutiva tem contorno, nunca fundo preenchido, e o rótulo usa a cor de erro do
 * tema. No diálogo de confirmação ela não recebe o foco inicial.
 */
class DestructiveActionTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val strings: android.content.res.Resources
        get() = InstrumentationRegistry.getInstrumentation().targetContext.resources

    private var corErro: Color = Color.Unspecified
    private var corPrincipal: Color = Color.Unspecified

    private fun comTemaClaro(conteudo: @Composable () -> Unit) {
        composeRule.setContent {
            DiecastTheme(mode = ThemeMode.LIGHT) {
                corErro = MaterialTheme.colorScheme.error
                corPrincipal = MaterialTheme.colorScheme.primary
                conteudo()
            }
        }
        composeRule.waitForIdle()
    }

    private fun pixelsDoRotulo(rotulo: String): List<Color> {
        val mapa = composeRule.onNodeWithText(rotulo).captureToImage().toPixelMap()
        val cores = ArrayList<Color>(mapa.width * mapa.height)
        for (x in 0 until mapa.width) {
            for (y in 0 until mapa.height) {
                cores.add(mapa[x, y])
            }
        }
        return cores
    }

    @Test
    fun destrutivaTemContornoERotuloEmErro() {
        val remover = "Remover"

        comTemaClaro {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AppActionButton(
                    label = "Neutra",
                    emphasis = ActionEmphasis.SECONDARY,
                    onClick = {},
                    modifier = Modifier.size(width = 120.dp, height = 48.dp),
                )
                AppActionButton(
                    label = remover,
                    emphasis = ActionEmphasis.DESTRUCTIVE,
                    onClick = {},
                    modifier = Modifier.size(width = 120.dp, height = 48.dp),
                )
            }
        }

        val cores = pixelsDoRotulo(remover)

        // O rótulo usa a cor de erro do tema.
        assertTrue("Rótulo não está em error", cores.contains(corErro))
        // Nenhum fundo preenchido: o botão destrutivo nunca fica cheio (FR-4007).
        val fundoPrincipal = cores.count { it == corPrincipal }.toDouble() / cores.size
        assertFalse("Botão destrutivo preenchido", fundoPrincipal > 0.3)

        val estilo = resolveActionStyle(ActionEmphasis.DESTRUCTIVE)
        assertEquals(ActionComponent.OUTLINED, estilo.component)
        assertEquals(ActionColorRole.ERROR, estilo.labelRole)
    }

    @Test
    fun dialogoDeExclusaoNaoFocaAAcaoDestrutiva() {
        comTemaClaro {
            DeleteExemplarDialog(
                dependents = ExemplarDependents(),
                onConfirm = {},
                onArchive = {},
                onDismiss = {},
            )
        }

        composeRule
            .onNodeWithText(strings.getString(R.string.exemplar_delete_confirm))
            .assertIsNotFocused()
    }
}
