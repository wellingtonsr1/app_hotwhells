package br.com.diecastcollector.feature.settings

import android.view.KeyEvent
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import br.com.diecastcollector.MainActivity
import br.com.diecastcollector.R
import br.com.diecastcollector.testing.freshInstallRule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.RuleChain
import org.junit.rules.TestRule
import org.junit.runner.RunWith

/**
 * Spec 018, T017 (FR-019, SC-011, IV.6), no app de verdade.
 *
 * A janela da atividade real recebe foco de entrada (ao contrário do host sintético do
 * `createComposeRule`), então Tab percorre os cartões. Confere a ordem visual, títulos fora
 * do percurso e o retorno do foco ao cartão do lembrete quando o diálogo fecha.
 */
@RunWith(AndroidJUnit4::class)
public class SettingsKeyboardFocusDeviceTest {

    private val composeRule = createAndroidComposeRule<MainActivity>()

    @get:Rule
    public val rules: TestRule = RuleChain.outerRule(freshInstallRule()).around(composeRule)

    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val instrumentation = InstrumentationRegistry.getInstrumentation()

    @Test
    public fun tabPercorreOsCartoesNaOrdemVisual() {
        abrirAjustes()

        // O primeiro Tab sai do estado "sem foco" e entra em Aparência.
        tab()
        val focados = buildList {
            repeat(24) {
                focoAtual()?.let(::add)
                tab()
            }
        }

        val ordem = listOf(
            R.string.settings_backup,
            R.string.settings_backup_reminder,
            R.string.settings_data_control,
            R.string.locations_open,
            R.string.import_open,
            R.string.reports_open,
            R.string.settings_diagnostics_export,
            R.string.help_entry_title,
            R.string.settings_privacy,
            R.string.settings_about,
        ).map { texto(it) }

        // O foco dá a volta ao fim da tela; a comparação cobre só a primeira passagem.
        assertEquals(ordem, focados.filter { it in ordem }.take(ordem.size))

        val titulos = listOf(
            R.string.settings_group_data_backup,
            R.string.settings_group_collection,
            R.string.settings_group_import_reports,
            R.string.settings_group_tools_support,
            R.string.settings_group_help_privacy,
        ).map { texto(it) }
        assertTrue("Título de seção recebeu foco: $focados", focados.none { it in titulos })
    }

    @Test
    public fun fecharOLembreteDevolveOFocoAoCartao() {
        abrirAjustes()

        // Aparência (3 opções) → Backup → Lembrete.
        repeat(5) { tab() }
        val lembrete = texto(R.string.settings_backup_reminder)
        assertEquals(lembrete, focoAtual())

        instrumentation.sendKeyDownUpSync(KeyEvent.KEYCODE_ENTER)
        composeRule.waitForIdle()
        composeRule.onNodeWithText(texto(R.string.settings_backup_reminder_close))
            .performClick()
        composeRule.waitForIdle()

        assertEquals(lembrete, focoAtual())
    }

    private fun abrirAjustes() {
        composeRule.onNodeWithText(texto(R.string.settings_tab)).performClick()
        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodesWithText(texto(R.string.settings_backup))
                .fetchSemanticsNodes()
                .isNotEmpty()
        }
    }

    private fun tab() {
        instrumentation.sendKeyDownUpSync(KeyEvent.KEYCODE_TAB)
        composeRule.waitForIdle()
    }

    private fun focoAtual(): String? = composeRule.onAllNodes(
        SemanticsMatcher.expectValue(SemanticsProperties.Focused, true),
        useUnmergedTree = true,
    ).fetchSemanticsNodes().firstOrNull()?.let { textosDoSubarbore(it).firstOrNull() }

    private fun textosDoSubarbore(node: SemanticsNode): List<String> =
        (node.config.getOrNull(SemanticsProperties.Text)?.map { it.text } ?: emptyList()) +
            node.children.flatMap { textosDoSubarbore(it) }

    private fun texto(id: Int): String = context.getString(id)
}
