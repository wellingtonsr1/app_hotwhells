package br.com.diecastcollector.ui.components

import android.content.Context
import android.os.Build
import android.view.WindowManager
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat

/**
 * Insets do sistema para um diálogo de tela cheia.
 *
 * A janela do `Dialog` do Compose nem sempre recebe os insets: em alguns aparelhos o inset
 * inferior chega como 0 e o rodapé fica sob a barra de navegação, sem toque. São três
 * leituras **da própria janela do diálogo**, e vale a maior por lado:
 *
 * 1. `WindowInsets.safeDrawing` da janela do diálogo (`decorFitsSystemWindows = false`);
 * 2. leitura passiva de `ViewCompat.getRootWindowInsets(view)`, repetida uma vez depois do
 *    primeiro frame (antes disso a janela pode ainda não ter recebido o dispatch);
 * 3. `WindowManager.currentWindowMetrics` (API ≥ 30), que independe de dispatch.
 *
 * Nada é instalado na Activity hospedeira: listener, `requestApplyInsets` e leitura do
 * `decorView` dela saíram junto com o fallback por `navigation_bar_height` (FR-635/FR-636).
 * Se as três fontes reportarem zero, o conteúdo continua alcançável pela própria janela —
 * não se inventa altura a partir de recurso interno do sistema (FR-638).
 */
@Composable
internal fun Modifier.dialogInsetsPadding(): Modifier {
    val view = LocalView.current
    val density = LocalDensity.current
    val layoutDirection = LocalLayoutDirection.current
    val windowInsets = WindowInsets.safeDrawing.asPaddingValues()
    var passiveInsets by remember(view) { mutableStateOf(IntArray(4)) }
    val metricsInsets = remember(view) { systemBarInsetsFromWindowMetrics(view.context) }

    LaunchedEffect(view) {
        fun readPassive() {
            val bars = ViewCompat.getRootWindowInsets(view)?.getInsets(
                WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout(),
            ) ?: return
            val next = intArrayOf(bars.left, bars.top, bars.right, bars.bottom)
            if (!next.contentEquals(passiveInsets)) passiveInsets = next
        }
        readPassive()
        // Uma segunda leitura depois do primeiro frame: a janela do diálogo pode receber os
        // insets só depois de ser anexada/medida.
        withFrameNanos { }
        readPassive()
    }

    fun sidePx(index: Int): Int {
        val fromWindow = when (index) {
            0 -> with(density) { windowInsets.calculateLeftPadding(layoutDirection).roundToPx() }
            1 -> with(density) { windowInsets.calculateTopPadding().roundToPx() }
            2 -> with(density) { windowInsets.calculateRightPadding(layoutDirection).roundToPx() }
            else -> with(density) { windowInsets.calculateBottomPadding().roundToPx() }
        }
        return maxOf(fromWindow, passiveInsets[index], metricsInsets[index])
    }

    return padding(
        start = with(density) { sidePx(0).toDp() },
        top = with(density) { sidePx(1).toDp() },
        end = with(density) { sidePx(2).toDp() },
        bottom = with(density) { sidePx(3).toDp() },
    )
}

/**
 * Insets dos system bars pela janela, e não pelo dispatch: `getInsetsIgnoringVisibility`
 * devolve a área reservada mesmo que a barra esteja oculta naquele instante.
 */
private fun systemBarInsetsFromWindowMetrics(context: Context): IntArray {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return IntArray(4)
    val manager = context.getSystemService(WindowManager::class.java) ?: return IntArray(4)
    val insets = manager.currentWindowMetrics.windowInsets.getInsetsIgnoringVisibility(
        android.view.WindowInsets.Type.systemBars() or
            android.view.WindowInsets.Type.displayCutout(),
    )
    return intArrayOf(insets.left, insets.top, insets.right, insets.bottom)
}
