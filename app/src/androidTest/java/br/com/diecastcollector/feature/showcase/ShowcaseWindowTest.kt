package br.com.diecastcollector.feature.showcase

import android.view.WindowManager
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.test.ext.junit.runners.AndroidJUnit4
import br.com.diecastcollector.MainActivity
import com.google.common.truth.Truth.assertThat
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Tela ligada e barras do sistema (spec 036, FR-009, FR-019, R-004).
 *
 * Prova o efeito real na janela: o flag entra ao entrar e é limpo ao sair, e as barras
 * somem e voltam. O ciclo de vida do app (segundo plano/retomada) é coberto pelo
 * `ShowcaseViewModelTest` e pelas chamadas equivalentes em `ShowcaseScreen`.
 */
@RunWith(AndroidJUnit4::class)
public class ShowcaseWindowTest {

    @get:Rule
    public val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    public fun vitrineLigaTelaEFlagELimpaAoFechar() {
        val activity = composeRule.activity
        var flagged = true
        composeRule.runOnUiThread {
            applyShowcaseWindow(activity, active = true)
            flagged = (activity.window.attributes.flags and
                WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON) != 0
        }
        assertThat(flagged).isTrue()

        flagged = true
        composeRule.runOnUiThread {
            applyShowcaseWindow(activity, active = false)
            flagged = (activity.window.attributes.flags and
                WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON) != 0
        }
        assertThat(flagged).isFalse()
    }

    @Test
    public fun barrasSomemComAVitrineEVoltamAoFechar() {
        val activity = composeRule.activity
        composeRule.runOnUiThread { applyShowcaseWindow(activity, active = true) }
        composeRule.waitUntil(timeoutMillis = 3_000) {
            val insets = ViewCompat.getRootWindowInsets(activity.window.decorView)
            insets == null || !insets.isVisible(WindowInsetsCompat.Type.statusBars())
        }

        composeRule.runOnUiThread { applyShowcaseWindow(activity, active = false) }
        composeRule.waitUntil(timeoutMillis = 3_000) {
            val insets = ViewCompat.getRootWindowInsets(activity.window.decorView)
            insets == null || insets.isVisible(WindowInsetsCompat.Type.statusBars())
        }
    }
}
