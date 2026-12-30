package br.com.diecastcollector.diagnostic

import android.app.Activity
import android.app.Instrumentation
import android.content.Intent
import android.net.Uri
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.core.content.FileProvider
import androidx.test.espresso.intent.Intents
import androidx.test.espresso.intent.Intents.intending
import androidx.test.espresso.intent.matcher.IntentMatchers.hasAction
import androidx.test.espresso.intent.matcher.IntentMatchers.hasExtra
import androidx.test.espresso.intent.matcher.IntentMatchers.hasType
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import br.com.diecastcollector.MainActivity
import br.com.diecastcollector.data.diagnostics.DiagnosticCategory
import br.com.diecastcollector.data.diagnostics.DiagnosticCodec
import br.com.diecastcollector.data.diagnostics.DiagnosticEntry
import br.com.diecastcollector.data.diagnostics.DiagnosticEvent
import br.com.diecastcollector.data.diagnostics.DiagnosticField
import br.com.diecastcollector.data.diagnostics.DiagnosticLevel
import br.com.diecastcollector.data.diagnostics.DiagnosticOrigin
import br.com.diecastcollector.data.diagnostics.DiagnosticsStore
import br.com.diecastcollector.testing.freshInstallRule
import java.io.File
import java.time.Instant
import java.util.UUID
import org.hamcrest.Matcher
import org.hamcrest.Matchers.allOf
import org.hamcrest.Matchers.endsWith
import org.hamcrest.Matchers.startsWith
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.RuleChain
import org.junit.rules.TestRule
import org.junit.runner.RunWith

/**
 * T035 — fluxo completo do cartão Diagnóstico pelo contrato `ACTION_CREATE_DOCUMENT` no [MainActivity]
 * real (exportar e ler de volta, cancelar sem arquivo e falha em destino não gravável/não removível).
 */
@RunWith(AndroidJUnit4::class)
class SettingsDiagnosticsSafTest {

    private val composeRule = createAndroidComposeRule<MainActivity>()
    private val freshInstall = freshInstallRule()

    @get:Rule
    val rules: TestRule = RuleChain.outerRule(freshInstall).around(composeRule)

    private val targetContext
        get() = InstrumentationRegistry.getInstrumentation().targetContext

    private val tempFiles = mutableListOf<File>()

    @Before
    fun setUp() {
        Intents.init()
    }

    @After
    fun tearDown() {
        Intents.release()
        tempFiles.forEach { it.delete() }
    }

    @Test
    fun exportaPeloCartaoComCreateDocumentELeDeVolta() {
        // Outros testes de diagnóstico limpam `filesDir/diagnostics` no `@After` dentro do mesmo
        // processo; semear um evento garante que a exportação não dependa do `APP_START` inicial.
        DiagnosticsStore(targetContext).append(
            DiagnosticEntry(
                eventId = UUID.randomUUID().toString(),
                timestamp = Instant.now().toString(),
                level = DiagnosticLevel.INFO,
                category = DiagnosticCategory.APP,
                origin = DiagnosticOrigin.APP,
                event = DiagnosticEvent.APP_START,
                correlationId = UUID.randomUUID().toString(),
                fields = mapOf(DiagnosticField.APP_VERSION to "0.1.0"),
            ),
        )
        openSettingsExportButton()
        val outputFile = File(targetContext.cacheDir, "saf-export-${System.nanoTime()}.json")
            .apply { createNewFile() }
            .also { tempFiles += it }
        val outputUri = FileProvider.getUriForFile(
            targetContext,
            "${targetContext.packageName}.fileprovider",
            outputFile,
        )
        intending(hasAction(Intent.ACTION_CREATE_DOCUMENT)).respondWith(
            Instrumentation.ActivityResult(Activity.RESULT_OK, Intent().setData(outputUri)),
        )

        composeRule.onNodeWithText("Exportar diagnóstico").performScrollTo().performClick()

        assertIntended(
            allOf(
                hasAction(Intent.ACTION_CREATE_DOCUMENT),
                hasType("application/x-ndjson"),
                hasExtra(Intent.EXTRA_TITLE, allOf(startsWith("diagnostico-diecast-"), endsWith(".jsonl"))),
            ),
        )
        waitForTextSubstring("Diagnóstico exportado:")

        val lines = outputFile.readText().trim().lines()
        assertTrue("arquivo exportado precisa ter metadados e eventos", lines.size >= 2)
        assertTrue(lines.first().contains("\"type\":\"export\""))
        assertTrue(
            "linha de evento inválida no arquivo exportado",
            lines.drop(1).all { DiagnosticCodec.decode(it) != null },
        )
    }

    @Test
    fun cancelarCreateDocumentNaoGeraArquivoNemExibeErro() {
        openSettingsExportButton()
        intending(hasAction(Intent.ACTION_CREATE_DOCUMENT)).respondWith(
            Instrumentation.ActivityResult(Activity.RESULT_CANCELED, null),
        )

        composeRule.onNodeWithText("Exportar diagnóstico").performScrollTo().performClick()
        composeRule.waitForIdle()

        assertIntended(hasAction(Intent.ACTION_CREATE_DOCUMENT))
        composeRule
            .onNodeWithText("Exportar diagnóstico")
            .performScrollTo()
            .assertIsDisplayed()
            .assertIsEnabled()
        assertEquals(
            0,
            composeRule.onAllNodesWithText("Diagnóstico exportado:", substring = true)
                .fetchSemanticsNodes().size,
        )
        assertEquals(
            0,
            composeRule.onAllNodesWithText("Não foi possível exportar", substring = true)
                .fetchSemanticsNodes().size,
        )
    }

    @Test
    fun destinoInacessivelENaoRemovivelAlertaArquivoVazio() {
        openSettingsExportButton()
        val unwritableUri = Uri.parse(
            "content://com.android.externalstorage.documents/document/somente-leitura-t035",
        )
        intending(hasAction(Intent.ACTION_CREATE_DOCUMENT)).respondWith(
            Instrumentation.ActivityResult(Activity.RESULT_OK, Intent().setData(unwritableUri)),
        )

        composeRule.onNodeWithText("Exportar diagnóstico").performScrollTo().performClick()

        val expectedError = "Não foi possível exportar o diagnóstico e o arquivo criado pode " +
            "ter ficado vazio. Apague-o no seletor de arquivos e tente novamente."
        waitForTextSubstring(expectedError)
        composeRule
            .onNodeWithText(expectedError)
            .performScrollTo()
            .assertIsDisplayed()
    }

    private fun openSettingsExportButton() {
        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule
                .onAllNodes(hasText("Ajustes") and hasClickAction())
                .fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNode(hasText("Ajustes") and hasClickAction()).performClick()
        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule
                .onAllNodesWithText("Exportar diagnóstico")
                .fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Exportar diagnóstico").performScrollTo().assertIsDisplayed()
    }

    private fun assertIntended(matcher: Matcher<Intent>) {
        val matched = Intents.getIntents().any { matcher.matches(it) }
        assertTrue("intent esperado não foi disparado: $matcher", matched)
    }

    private fun waitForTextSubstring(text: String) {
        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule
                .onAllNodesWithText(text, substring = true)
                .fetchSemanticsNodes().isNotEmpty()
        }
    }
}
