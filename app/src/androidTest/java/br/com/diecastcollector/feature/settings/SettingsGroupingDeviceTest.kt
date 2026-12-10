package br.com.diecastcollector.feature.settings

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertHasNoClickAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import br.com.diecastcollector.R
import br.com.diecastcollector.domain.model.PhotoIntegrity
import br.com.diecastcollector.ui.theme.DiecastTheme
import java.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Spec 018, T006 (FR-002–FR-005, FR-009, FR-011–FR-013).
 *
 * Prova, na tela real, que o grupo "Dados e backup" tem os três cartões na ordem, os avisos
 * condicionais depois deles e o texto informativo ao final; e que Aparência continua isolada
 * no topo. Também confere que nenhum título ou descrição de cartão foi reescrito.
 */
@RunWith(AndroidJUnit4::class)
public class SettingsGroupingDeviceTest {

    @get:Rule
    public val composeRule = createComposeRule()

    private val context = InstrumentationRegistry.getInstrumentation().targetContext

    @Test
    public fun grupoDadosEBackupNaOrdemComAvisosETexto() {
        val agora = Instant.parse("2026-12-08T12:00:00Z")
        composeRule.setContent {
            DiecastTheme {
                SettingsScreen(
                    onAbout = {},
                    onPrivacy = {},
                    reminder = BackupReminder(lastBackupAt = null, intervalDays = 30),
                    photoIntegrity = PhotoIntegrity(photos = 4, missing = 1),
                    now = agora,
                )
            }
        }

        val esperado = listOf(
            texto(R.string.settings_appearance),
            texto(R.string.settings_group_data_backup),
            texto(R.string.settings_backup),
            texto(R.string.settings_backup_reminder),
            texto(R.string.settings_data_control),
            texto(R.string.settings_backup_warning_title),
            texto(R.string.photo_restore_missing_title),
            texto(R.string.backup_promise_shared),
        )

        assertEquals(esperado, textosNaOrdem(esperado))
        // Aparência é o primeiro item e não ganhou um segundo título de seção.
        assertEquals(1, textosNaOrdem(listOf(texto(R.string.settings_appearance))).size)
        composeRule
            .onNodeWithText(texto(R.string.backup_promise_shared))
            .assertHasNoClickAction()
    }

    @Test
    public fun titulosEDescricoesDosCartoesContinuamOsMesmos() {
        composeRule.setContent {
            DiecastTheme {
                SettingsScreen(
                    onAbout = {},
                    onPrivacy = {},
                    reminder = BackupReminder(
                        lastBackupAt = Instant.parse("2026-12-07T12:00:00Z"),
                        intervalDays = 30,
                    ),
                    now = Instant.parse("2026-12-08T12:00:00Z"),
                )
            }
        }

        val aCada30 = context.resources.getQuantityString(
            R.plurals.settings_backup_reminder_every,
            30,
            30,
        )
        val emDia = texto(R.string.settings_backup_reminder_status_ok)

        listOf(
            texto(R.string.settings_appearance) to texto(R.string.settings_appearance_subtitle),
            texto(R.string.settings_diagnostics_title) to texto(R.string.settings_diagnostics_subtitle),
            texto(R.string.help_entry_title) to texto(R.string.help_entry_subtitle),
            texto(R.string.settings_backup) to texto(R.string.settings_backup_subtitle),
            texto(R.string.settings_backup_reminder) to "$aCada30 · $emDia",
            texto(R.string.locations_open) to texto(R.string.locations_open_subtitle),
            texto(R.string.reports_open) to texto(R.string.reports_open_subtitle),
            texto(R.string.import_open) to texto(R.string.import_open_subtitle),
            texto(R.string.settings_data_control) to texto(R.string.settings_data_control_subtitle),
            texto(R.string.settings_privacy) to texto(R.string.settings_privacy_subtitle),
            texto(R.string.settings_about) to texto(R.string.settings_about_subtitle),
        ).forEach { (titulo, descricao) ->
            composeRule.onNodeWithText(titulo).assertExists()
            composeRule.onNodeWithText(descricao).assertExists()
        }
    }

    @Test
    public fun ordemDosGruposDoMeioEAjuda() {
        composeRule.setContent {
            DiecastTheme {
                SettingsScreen(
                    onAbout = {},
                    onPrivacy = {},
                    now = Instant.parse("2026-12-08T12:00:00Z"),
                )
            }
        }

        val esperado = listOf(
            texto(R.string.settings_group_data_backup),
            texto(R.string.settings_backup),
            texto(R.string.settings_data_control),
            texto(R.string.backup_promise_shared),
            texto(R.string.settings_group_collection),
            texto(R.string.locations_open),
            texto(R.string.settings_group_import_reports),
            texto(R.string.import_open),
            texto(R.string.reports_open),
            texto(R.string.settings_group_tools_support),
            texto(R.string.settings_diagnostics_title),
            texto(R.string.settings_group_help_privacy),
            texto(R.string.help_entry_title),
            texto(R.string.settings_privacy),
            texto(R.string.settings_about),
        )

        assertEquals(esperado, textosNaOrdem(esperado))
    }

    @Test
    public fun cadaCartaoDisparaSeuProprioCallback() {
        var locations = 0
        var imports = 0
        var reports = 0
        var help = 0
        var privacy = 0
        var about = 0
        var exports = 0

        composeRule.setContent {
            DiecastTheme {
                SettingsScreen(
                    onLocations = { locations++ },
                    onImport = { imports++ },
                    onReports = { reports++ },
                    onHelp = { help++ },
                    onPrivacy = { privacy++ },
                    onAbout = { about++ },
                    onExportDiagnostics = { exports++ },
                    now = Instant.parse("2026-12-08T12:00:00Z"),
                )
            }
        }

        // FR-008/FR-010: Diagnóstico exporta e não navega; o botão dispara só a exportação.
        composeRule.onNodeWithText(texto(R.string.settings_diagnostics_export))
            .performScrollTo()
            .performClick()
        composeRule.onNodeWithText(texto(R.string.help_entry_title))
            .performScrollTo()
            .performClick()
        composeRule.onNodeWithText(texto(R.string.settings_privacy))
            .performScrollTo()
            .performClick()
        composeRule.onNodeWithText(texto(R.string.settings_about))
            .performScrollTo()
            .performClick()
        composeRule.onNodeWithText(texto(R.string.locations_open))
            .performScrollTo()
            .performClick()
        composeRule.onNodeWithText(texto(R.string.import_open))
            .performScrollTo()
            .performClick()
        composeRule.onNodeWithText(texto(R.string.reports_open))
            .performScrollTo()
            .performClick()

        assertEquals(1, locations)
        assertEquals(1, imports)
        assertEquals(1, reports)
        assertEquals(1, help)
        assertEquals(1, privacy)
        assertEquals(1, about)
        assertEquals(1, exports)
    }

    @Test
    public fun titulosSaoCabecalhosSemAcaoNaOrdemVisual() {
        composeRule.setContent {
            DiecastTheme {
                SettingsScreen(
                    onAbout = {},
                    onPrivacy = {},
                    now = Instant.parse("2026-12-08T12:00:00Z"),
                )
            }
        }

        val titulos = listOf(
            texto(R.string.settings_group_data_backup),
            texto(R.string.settings_group_collection),
            texto(R.string.settings_group_import_reports),
            texto(R.string.settings_group_tools_support),
            texto(R.string.settings_group_help_privacy),
        )

        titulos.forEach { titulo ->
            composeRule.onNodeWithText(titulo)
                .assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading))
                .assertHasNoClickAction()
        }
        assertEquals(titulos, textosNaOrdem(titulos))
    }

    /** Todos os nós de texto pedidos, na ordem de composição (mesma ordem de leitura). */
    private fun textosNaOrdem(alvos: List<String>): List<String> {
        val matcher = SemanticsMatcher("textos da tela Ajustes") { node ->
            val textos = node.config.getOrNull(SemanticsProperties.Text)
            textos != null && textos.any { it.text in alvos }
        }
        return composeRule
            .onAllNodes(matcher, useUnmergedTree = true)
            .fetchSemanticsNodes()
            .flatMap { node ->
                node.config.getOrNull(SemanticsProperties.Text)?.map { it.text } ?: emptyList()
            }
            .filter { it in alvos }
    }

    private fun texto(id: Int): String = context.getString(id)
}
