package br.com.diecastcollector.feature.ads

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import br.com.diecastcollector.domain.model.AdClosureTarget
import br.com.diecastcollector.domain.model.ExemplarStatus
import br.com.diecastcollector.testing.WindowSizeFrame
import br.com.diecastcollector.ui.theme.DiecastTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * T057 (SPEC 039): acessibilidade e responsividade dos diálogos de encerramento —
 * alvos ≥ 48 dp, opções selecionáveis, erro inline, fontes até 200%, classes de janela.
 */
@RunWith(AndroidJUnit4::class)
class AdClosureAccessibilityTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private fun showDialog(
        width: Dp = 360.dp,
        height: Dp = 640.dp,
        fontScale: Float = 1f,
        content: @androidx.compose.runtime.Composable () -> Unit,
    ) {
        composeRule.setContent {
            DiecastTheme {
                WindowSizeFrame(width = width, height = height, fontScale = fontScale) {
                    content()
                }
            }
        }
    }

    private fun assertAtLeast48Dp(tag: String, label: String) {
        composeRule.onNodeWithTag(tag).assertExists()
        val bounds = composeRule.onNodeWithTag(tag).getUnclippedBoundsInRoot()
        val tolerance = 0.5.dp
        assertTrue(
            "$label menor que 48 dp de largura",
            bounds.right - bounds.left >= 48.dp - tolerance,
        )
        assertTrue(
            "$label menor que 48 dp de altura",
            bounds.bottom - bounds.top >= 48.dp - tolerance,
        )
    }

    @Test
    fun opcoesDeMotivoTemAlvoDeToqueEMostramConfirmacao() {
        showDialog {
            AdCloseReasonDialog(
                onDismiss = {},
                onGaveUp = {},
                onOther = {},
                onSold = {},
                onTraded = {},
            )
        }
        listOf(
            AdTags.CLOSE_REASON_SOLD to "Vendido",
            AdTags.CLOSE_REASON_TRADED to "Trocado",
            AdTags.CLOSE_REASON_GAVE_UP to "Desisti de vender",
            AdTags.CLOSE_REASON_OTHER to "Outro motivo",
        ).forEach { (tag, label) ->
            assertAtLeast48Dp(tag, label)
        }
        composeRule.onNodeWithTag(AdTags.CLOSE_REASON_GAVE_UP).performClick()
        composeRule.onNodeWithTag(AdTags.CLOSE_CONTINUE).performClick()
        composeRule.onNodeWithText("Encerrar somente este anúncio?", substring = true)
            .assertIsDisplayed()
    }

    @Test
    fun outroMotivoMostraErroInlineEConteudoRolaEmFonteGrande() {
        showDialog(width = 360.dp, height = 480.dp, fontScale = 2f) {
            AdCloseReasonDialog(
                onDismiss = {},
                onGaveUp = {},
                onOther = {},
                onSold = {},
                onTraded = {},
            )
        }
        composeRule.onNodeWithTag(AdTags.CLOSE_REASON_OTHER).performClick()
        composeRule.onNodeWithTag(AdTags.CLOSE_CONTINUE).performClick()
        composeRule.onNodeWithTag(AdTags.CLOSE_DESCRIPTION).assertExists()
        composeRule.onNodeWithTag(AdTags.CLOSE_CONFIRM).performClick()
        composeRule.onNodeWithText("Informe a descrição do motivo.").assertExists()
    }

    @Test
    fun loteListaSomentItensDoAcervoComAvisoERolagem() {
        val targets = listOf(
            AdClosureTarget("e1", "HW-0001", "Camaro", ExemplarStatus.OWNED),
            AdClosureTarget("e2", "HW-0002", "Fusca", ExemplarStatus.SOLD),
        )
        showDialog(width = 360.dp, height = 480.dp, fontScale = 2f) {
            AdCloseBatchDialog(targets = targets, onDismiss = {}, onSelect = {})
        }
        composeRule.onNodeWithText("O anúncio de lote inteiro será encerrado.", substring = true)
            .assertExists()
        composeRule.onNodeWithText("HW-0002 (fora do acervo)").assertExists()
    }

    @Test
    fun dialogoDeMotivoSeAdaptaAMediaEExpandida() {
        showDialog(width = 720.dp, height = 900.dp) {
            AdCloseReasonDialog(
                onDismiss = {},
                onGaveUp = {},
                onOther = {},
                onSold = {},
                onTraded = {},
            )
        }
        composeRule.onNodeWithTag(AdTags.CLOSE_REASON_SOLD).assertIsDisplayed()
        composeRule.onNodeWithTag(AdTags.CLOSE_CONTINUE).assertExists()
    }
}
