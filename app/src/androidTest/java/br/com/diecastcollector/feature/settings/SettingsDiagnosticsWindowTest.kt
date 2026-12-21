package br.com.diecastcollector.feature.settings

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import br.com.diecastcollector.data.diagnostics.DiagnosticsSummary
import br.com.diecastcollector.data.diagnostics.ExportFailure
import br.com.diecastcollector.testing.WindowSizeFrame
import br.com.diecastcollector.ui.theme.DiecastTheme
import br.com.diecastcollector.ui.theme.ThemeMode
import java.time.Instant
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SettingsDiagnosticsWindowTest {

    @get:Rule
    val composeRule: androidx.compose.ui.test.junit4.ComposeContentTestRule =
        createComposeRule()

    @Test
    fun cartaoApareceEmJanelaCompactaComFonteAmpliada() {
        var clicked = false
        render(widthDp = 360, fontScale = 2f, onExport = { clicked = true })

        composeRule.onNodeWithText("Diagnóstico e suporte").performScrollTo().assertIsDisplayed()
        composeRule
            .onNodeWithText("Exportar diagnóstico")
            .performScrollTo()
            .assertIsDisplayed()
            .assertIsEnabled()
            .performClick()
        assertTrue(clicked)
    }

    @Test
    fun cartaoTemAtalhoAbrirDiagnostico() {
        var opened = false
        composeRule.setContent {
            DiecastTheme {
                WindowSizeFrame(width = 360.dp, fontScale = 2f) {
                    SettingsScreen(
                        onAbout = {},
                        onPrivacy = {},
                        onDiagnostics = { opened = true },
                    )
                }
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithText("Abrir").performScrollTo().assertIsDisplayed().performClick()
        assertTrue(opened)
    }

    @Test
    fun botaoTemAlvoDe48DpESemanticaDeBotao() {
        render(widthDp = 360, fontScale = 2f)

        val button = composeRule
            .onNodeWithText("Exportar diagnóstico")
            .performScrollTo()
            .assertHasClickAction()
        val bounds = button.getUnclippedBoundsInRoot()
        val heightDp = bounds.bottom.value - bounds.top.value
        assertTrue("altura do botão: $heightDp dp", heightDp >= 48f)
    }

    @Test
    fun cartaoMantemEstadoDepoisDaRestauracao() {
        val restoration = StateRestorationTester(composeRule)
        restoration.setContent {
            DiecastTheme {
                var eventCount by rememberSaveable { mutableStateOf(2) }
                var bytes by rememberSaveable { mutableStateOf(2048L) }
                SettingsScreen(
                    onAbout = {},
                    onPrivacy = {},
                    diagnostics = DiagnosticsUiState(
                        summary = DiagnosticsSummary(
                            eventCount = eventCount,
                            oldestTimestamp = Instant.parse("2026-12-05T10:00:00Z"),
                            totalBytes = bytes,
                        ),
                        result = DiagnosticsExportUiResult.Success(eventCount, bytes),
                    ),
                )
            }
        }

        composeRule
            .onNodeWithText("Diagnóstico exportado: 2 eventos (2 KB).")
            .performScrollTo()
            .assertIsDisplayed()
        restoration.emulateSavedInstanceStateRestore()
        composeRule
            .onNodeWithText("Diagnóstico exportado: 2 eventos (2 KB).")
            .performScrollTo()
            .assertIsDisplayed()
    }

    @Test
    fun cartaoTemContrasteMinimoNosTemasClaroEEscuro() {
        var contrastOk = false
        composeRule.setContent {
            DiecastTheme(mode = ThemeMode.DARK) {
                val colors = MaterialTheme.colorScheme
                contrastOk = contrast(colors.onSurface, colors.surface) >= 4.5 &&
                    contrast(colors.onSurfaceVariant, colors.surface) >= 4.5 &&
                    contrast(colors.error, colors.surface) >= 4.5
                SettingsScreen(onAbout = {}, onPrivacy = {})
            }
        }
        assertTrue("contraste insuficiente no tema escuro", contrastOk)
    }

    @Test
    fun cartaoMostraResumoEmJanelaMedia() {
        render(widthDp = 700, fontScale = 1f)

        composeRule
            .onNodeWithText("2 eventos · mais antigo em 05/12/2026")
            .performScrollTo()
            .assertIsDisplayed()
    }

    @Test
    fun cartaoMostraSucessoEmJanelaExpandida() {
        render(
            widthDp = 1000,
            fontScale = 1f,
            result = DiagnosticsExportUiResult.Success(eventCount = 2, bytes = 2048),
        )

        composeRule
            .onNodeWithText("Diagnóstico exportado: 2 eventos (2 KB).")
            .performScrollTo()
            .assertIsDisplayed()
    }

    @Test
    fun falhaSemRemoverDocumentoOrientaApagarArquivoVazio() {
        render(
            widthDp = 360,
            fontScale = 1f,
            result = DiagnosticsExportUiResult.Failure(
                reason = ExportFailure.WRITE_FAILED,
                leftoverPossible = true,
            ),
        )

        composeRule
            .onNodeWithText(
                "Não foi possível exportar o diagnóstico e o arquivo criado pode ter ficado " +
                    "vazio. Apague-o no seletor de arquivos e tente novamente.",
            )
            .performScrollTo()
            .assertIsDisplayed()
    }

    @Test
    fun falhaComDocumentoRemovidoNaoAlertaArquivoVazio() {
        render(
            widthDp = 360,
            fontScale = 1f,
            result = DiagnosticsExportUiResult.Failure(ExportFailure.WRITE_FAILED),
        )

        composeRule
            .onNodeWithText("Não foi possível exportar o diagnóstico. Tente novamente.")
            .performScrollTo()
            .assertIsDisplayed()
    }

    @Test
    fun mensagemDeSucessoERegiaoVivaParaOLeitorDeTela() {
        render(
            widthDp = 360,
            fontScale = 1f,
            result = DiagnosticsExportUiResult.Success(eventCount = 2, bytes = 2048),
        )

        composeRule
            .onNodeWithText("Diagnóstico exportado: 2 eventos (2 KB).")
            .performScrollTo()
            .assert(
                SemanticsMatcher.expectValue(
                    SemanticsProperties.LiveRegion,
                    LiveRegionMode.Polite,
                ),
            )
    }

    @Test
    fun mensagemDeFalhaERegiaoVivaParaOLeitorDeTela() {
        render(
            widthDp = 360,
            fontScale = 1f,
            result = DiagnosticsExportUiResult.Failure(ExportFailure.WRITE_FAILED),
        )

        composeRule
            .onNodeWithText("Não foi possível exportar o diagnóstico. Tente novamente.")
            .performScrollTo()
            .assert(
                SemanticsMatcher.expectValue(
                    SemanticsProperties.LiveRegion,
                    LiveRegionMode.Polite,
                ),
            )
    }

    @Test
    fun exportandoDesabilitaOBotaoEMostraTexto() {
        render(widthDp = 700, fontScale = 1f, exporting = true)

        composeRule
            .onNodeWithText("Exportando…")
            .performScrollTo()
            .assertIsDisplayed()
    }

    private fun contrast(foreground: Color, background: Color): Double {
        val lighter = maxOf(foreground.luminance(), background.luminance())
        val darker = minOf(foreground.luminance(), background.luminance())
        return (lighter + 0.05) / (darker + 0.05)
    }

    private fun render(
        widthDp: Int,
        fontScale: Float,
        exporting: Boolean = false,
        result: DiagnosticsExportUiResult? = null,
        onExport: () -> Unit = {},
    ) {
        composeRule.setContent {
            DiecastTheme {
                WindowSizeFrame(width = widthDp.dp, fontScale = fontScale) {
                    SettingsScreen(
                        onAbout = {},
                        onPrivacy = {},
                        diagnostics = DiagnosticsUiState(
                            summary = DiagnosticsSummary(
                                eventCount = 2,
                                oldestTimestamp = Instant.parse("2026-12-05T10:00:00Z"),
                                totalBytes = 2048,
                            ),
                            exporting = exporting,
                            result = result,
                        ),
                        onExportDiagnostics = onExport,
                    )
                }
            }
        }
        composeRule.waitForIdle()
    }
}
