@file:OptIn(ExperimentalLayoutApi::class)

package br.com.diecastcollector.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Text
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import br.com.diecastcollector.R
import br.com.diecastcollector.testing.WindowSizeFrame
import br.com.diecastcollector.testing.assertWindowWidthClass
import br.com.diecastcollector.testing.windowSizeClassOf
import br.com.diecastcollector.ui.theme.DiecastTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

private const val TIMEOUT_REORGANIZACAO_MS = 5_000L

/**
 * Componentes adaptativos por classe de janela (T313).
 *
 * Cada teste mede o comportamento no contêiner de 360/700/1.000 dp — a mesma derivação que
 * a produção usa. Contar colunas pelos limites dos nós evita depender de captura de tela:
 * uma coluna a mais aparece como um `left` distinto.
 */
@RunWith(AndroidJUnit4::class)
class ResponsiveComponentsTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun classesDerivamDaLarguraDoContorno() {
        assertWindowWidthClass(360.dp, WindowWidthSizeClass.Compact)
        assertWindowWidthClass(700.dp, WindowWidthSizeClass.Medium)
        assertWindowWidthClass(1000.dp, WindowWidthSizeClass.Expanded)
        assertEquals(WindowWidthSizeClass.Compact, windowSizeClassOf(411.dp).widthSizeClass)
    }

    @Test
    fun gradeEm360UsaUmaColuna() = assertGridColumns(width = 360.dp, expected = 1)

    @Test
    fun gradeEm700UsaTresColunas() = assertGridColumns(width = 700.dp, expected = 3)

    @Test
    fun gradeEm1000UsaCincoColunas() = assertGridColumns(width = 1000.dp, expected = 5)

    @Test
    fun formularioOcupaLarguraTodaEm360() {
        assertEquals(360f, formChildWidth(360.dp), 1f)
    }

    @Test
    fun formularioLimitaLarguraDeLeituraEm1000() {
        assertEquals(720f, formChildWidth(1000.dp), 1f)
    }

    @Test
    fun chipsQuebramLinhaComFonte200() {
        val labels = listOf("Seminovo", "Lacrado", "Usado", "Custom", "Danificado")
        composeRule.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(
                LocalDensity provides Density(density = density.density, fontScale = 2f),
            ) {
                DiecastTheme {
                    WindowSizeFrame(width = 360.dp) {
                        FlowChipGroup {
                            labels.forEach { label ->
                                FilterChip(
                                    selected = false,
                                    onClick = {},
                                    label = { Text(label) },
                                )
                            }
                        }
                    }
                }
            }
        }

        labels.forEach { label ->
            composeRule.onNodeWithText(label).assertIsDisplayed()
            val bounds = composeRule.onNodeWithText(label).getUnclippedBoundsInRoot()
            assertTrue("$label saiu da tela: ${bounds.right}", bounds.right.value <= 360f)
        }
    }

    /**
     * T365/FR-314: com o teclado aberto a ação primária continua alcançável.
     *
     * O IME entra como inset de 200 dp em uma caixa de 480 dp: o que se prova é que a coluna
     * termina acima do teclado e a rolagem leva o botão até lá. Injetar o inset em vez de
     * abrir o teclado do sistema mantém o teste independente da configuração do emulador —
     * o inset é o mesmo dado que a produção lê.
     */
    @Test
    fun formularioMantemAcaoPrimariaAcimaDoTeclado() {
        composeRule.setContent {
            DiecastTheme {
                Box(modifier = Modifier.size(360.dp, 480.dp)) {
                    FormColumn(
                        scrollable = true,
                        imeInsets = WindowInsets(0.dp, 0.dp, 0.dp, 200.dp),
                    ) {
                        repeat(6) { index ->
                            Box(Modifier.fillMaxWidth().height(72.dp).testTag("field-$index"))
                        }
                        Button(onClick = {}, modifier = Modifier.fillMaxWidth()) {
                            Text("Salvar")
                        }
                    }
                }
            }
        }

        val bounds = composeRule.onNodeWithText("Salvar")
            .performScrollTo()
            .getUnclippedBoundsInRoot()
        assertTrue(
            "Ação primária terminou em ${bounds.bottom}; o teclado começa em 280 dp",
            bounds.bottom.value <= 281f,
        )
    }

    @Test
    fun dialogodeMidiaMostraConteudoEFechar() {
        val closeLabel = InstrumentationRegistry.getInstrumentation()
            .targetContext
            .getString(R.string.common_close)

        composeRule.setContent {
            DiecastTheme {
                MediaDialogScaffold(onDismiss = {}) {
                    Box(Modifier.fillMaxSize().testTag("media-content"))
                }
            }
        }

        composeRule.onNodeWithTag("media-content").assertIsDisplayed()
        composeRule.onNodeWithContentDescription(closeLabel).assertIsDisplayed()
    }

    @Test
    fun acoesViramMenuQuandoNaoCabem() {
        val moreActions = InstrumentationRegistry.getInstrumentation()
            .targetContext
            .getString(R.string.common_more_actions)

        composeRule.setContent {
            DiecastTheme {
                WindowSizeFrame(width = 360.dp) {
                    // A decisão usa a largura medida dos rótulos (FR-4054): quatro rótulos
                    // curtos ainda cabem em 360 dp; o quinto estoura e leva tudo ao menu.
                    AdaptableCardActions(
                        modifier = Modifier.fillMaxWidth(),
                        actions = listOf(
                            CardAction(label = "Comprar", onClick = {}),
                            CardAction(label = "Abrir link", onClick = {}),
                            CardAction(label = "Desistir", onClick = {}),
                            CardAction(label = "Duplicar", onClick = {}),
                            CardAction(label = "Compartilhar", onClick = {}),
                        ),
                    )
                }
            }
        }

        composeRule.onNodeWithContentDescription(moreActions).assertIsDisplayed()
        composeRule.onAllNodesWithText("Comprar").fetchSemanticsNodes().let {
            assertTrue("Rótulo deveria estar no menu, não na linha", it.isEmpty())
        }
    }

    @Test
    fun acoesFicamEmLinhaQuandoCabem() {
        composeRule.setContent {
            DiecastTheme {
                WindowSizeFrame(width = 700.dp) {
                    AdaptableCardActions(
                        modifier = Modifier.fillMaxWidth(),
                        actions = listOf(
                            CardAction(label = "Comprar", onClick = {}),
                            CardAction(label = "Desistir", onClick = {}),
                        ),
                    )
                }
            }
        }

        composeRule.onAllNodesWithText("Comprar").fetchSemanticsNodes().let {
            assertTrue("A ação deveria estar visível na linha", it.isNotEmpty())
        }
    }

    /**
     * NFR-301: mudar a classe de janela precisa reorganizar o layout em menos de 1 s.
     *
     * A medição acompanha a recomposição/medida da grade ao trocar a largura do contêiner
     * de 360 para 1.000 dp, que é o mesmo caminho que um redimensionamento de janela segue
     * depois que a classe é recalculada.
     */
    @Test
    fun reorganizacaoDaGradeAbaixoDeUmSegundo() {
        var width by mutableStateOf(360.dp)
        composeRule.setContent {
            DiecastTheme {
                WindowSizeFrame(width = width) {
                    AdaptiveGrid {
                        items(20) {
                            Box(Modifier.size(40.dp).testTag("grid-item"))
                        }
                    }
                }
            }
        }
        composeRule.waitForIdle()
        assertEquals(1, gridColumns())

        val inicio = System.nanoTime()
        composeRule.runOnUiThread { width = 1000.dp }
        composeRule.waitUntil(TIMEOUT_REORGANIZACAO_MS) { gridColumns() == 5 }
        val gastoMs = (System.nanoTime() - inicio) / 1_000_000
        println("NFR-301: grade de 1 para 5 colunas em ${gastoMs}ms")

        assertTrue(
            "Reorganização levou ${gastoMs}ms (limite ${1_000}ms)",
            gastoMs < 1_000,
        )
    }

    private fun gridColumns(): Int = composeRule.onAllNodesWithTag("grid-item")
        .fetchSemanticsNodes()
        .map { it.boundsInRoot.left }
        .distinct()
        .size

    private fun assertGridColumns(width: Dp, expected: Int) {
        composeRule.setContent {
            DiecastTheme {
                WindowSizeFrame(width = width) {
                    AdaptiveGrid {
                        items(12) {
                            Box(Modifier.size(40.dp).testTag("grid-item"))
                        }
                    }
                }
            }
        }

        val lefts = composeRule.onAllNodesWithTag("grid-item")
            .fetchSemanticsNodes()
            .map { it.boundsInRoot.left }
            .distinct()

        assertEquals("Colunas em $width", expected, lefts.size)
    }

    private fun formChildWidth(width: Dp): Float {
        composeRule.setContent {
            DiecastTheme {
                WindowSizeFrame(width = width) {
                    FormColumn {
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .testTag("form-child"),
                        )
                    }
                }
            }
        }
        val bounds = composeRule.onNodeWithTag("form-child").getUnclippedBoundsInRoot()
        return (bounds.right - bounds.left).value
    }
}
