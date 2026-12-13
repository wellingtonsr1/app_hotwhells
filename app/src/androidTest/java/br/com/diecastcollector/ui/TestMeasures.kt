package br.com.diecastcollector.ui

import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import br.com.diecastcollector.ContrastAssert
import org.junit.Assert.assertTrue

/**
 * Medidas compartilhadas dos testes de acessibilidade (SPEC 022, T005).
 *
 * Extraídas de `RarityThemeTest` e `RarityResponsiveTest`: a medição de alvo de toque e a
 * conferência de contraste passam a ter uma só implementação, usada por todos os testes de
 * ação (FR-4019, FR-4020, FR-4022).
 */
public object TestMeasures {

    /** Altura e largura mínimas de um alvo de toque. */
    public val MinimumTouchTarget: Dp = 48.dp

    /** Largura e altura do nó, em dp, sem recorte da janela. */
    public fun sizeInDp(node: SemanticsNodeInteraction): Pair<Float, Float> {
        val bounds = node.getUnclippedBoundsInRoot()
        return (bounds.right - bounds.left).value to (bounds.bottom - bounds.top).value
    }

    /** Falha quando o alvo de [node] fica abaixo de [minimum] em algum dos eixos. */
    public fun assertTouchTarget(
        label: String,
        node: SemanticsNodeInteraction,
        minimum: Dp = MinimumTouchTarget,
    ) {
        val (width, height) = sizeInDp(node)
        val minimumDp = minimum.value
        assertTrue(
            "$label com alvo de ${width}dp × ${height}dp, mínimo ${minimumDp}dp",
            width >= minimumDp && height >= minimumDp,
        )
    }

    /** Contraste do rótulo contra o fundo, pelos papéis de cor do tema (FR-4022). */
    public fun assertContrast(
        label: String,
        foreground: androidx.compose.ui.graphics.Color,
        background: androidx.compose.ui.graphics.Color,
        minimum: Double = ContrastAssert.NORMAL_TEXT,
    ) {
        ContrastAssert.assertContrast(label, foreground, background, minimum)
    }
}
