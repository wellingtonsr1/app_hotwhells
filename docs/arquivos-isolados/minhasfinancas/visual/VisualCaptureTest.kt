package br.com.minhasfinancas.visual

import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.io.FileOutputStream

@RunWith(AndroidJUnit4::class)
class VisualCaptureTest {

    @get:Rule
    val rule = createAndroidComposeRule<br.com.minhasfinancas.MainActivity>()

    private fun shot(name: String) {
        Thread.sleep(2000)
        val image = rule.onRoot().captureToImage()
        val bitmap = image.asAndroidBitmap()
        val dir = File("/sdcard/scratchpad")
        if (!dir.exists()) dir.mkdirs()
        FileOutputStream(File(dir, "$name.png")).use { out ->
            bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, out)
        }
    }

    @Test
    fun captureAll() {
        // Navigate to Contas
        rule.onNodeWithText("Contas").performClick()
        shot("v_list")

        // Open new account form
        rule.onNodeWithTag("fab_new_account").performClick()
        shot("v_form")

        // Fill name
        rule.onNodeWithText("Nome").performTextInput("ContaTeste")
        shot("v_form_filled")

        // Save
        rule.onNodeWithText("Salvar").performClick()
        Thread.sleep(2000)
        shot("v_list_after")

        // Open detail
        rule.onNodeWithText("ContaTeste").performClick()
        shot("v_detail")

        // History
        rule.onNodeWithTag("history_button").performClick()
        shot("v_history")

        // Back to detail, then transfer
        rule.activityRule.scenario.onActivity { /* noop */ }
    }
}
