package br.com.diecastcollector.feature.catalog

import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import br.com.diecastcollector.MainActivity
import br.com.diecastcollector.testing.freshInstallRule
import org.junit.Rule
import org.junit.Test
import org.junit.rules.RuleChain
import org.junit.rules.TestRule
import org.junit.runner.RunWith

/**
 * Editar o modelo a partir da tela do modelo (T816, FR-804, FR-806, FR-820, cenário 4 da US2).
 *
 * Sobe o app de verdade — Hilt, `Room`, navegação e ViewModels de produção — e percorre o
 * caminho do usuário: acervo → cartão → tela do modelo → «Editar modelo» → alterar o nome →
 * salvar → volta com confirmação, sem recarga manual. O que precisa ficar provado: o nome
 * novo aparece no cabeçalho **e** no acervo, a confirmação é visível uma vez, e a lista de
 * variantes com as contagens não muda (nenhum registro é recriado).
 *
 * O banco é limpo antes da activity subir; precisa de emulador ou aparelho.
 */
@RunWith(AndroidJUnit4::class)
class ModelDetailEditFlowTest {

    private val composeRule = createAndroidComposeRule<MainActivity>()

    private val freshInstall = freshInstallRule()

    @get:Rule
    val rules: TestRule = RuleChain.outerRule(freshInstall).around(composeRule)

    @Test
    fun editarModeloPelaTelaAtualizaCabecalhoEAcervoComConfirmacao() {
        seedCatalog()

        // O cartão do acervo abre o modelo, com a variante de origem destacada (D-07).
        composeRule.onNodeWithText("Twin Mill").performScrollTo().performClick()
        waitForText("Aberta do acervo")
        composeRule.onNodeWithText("1 variante · 1 exemplar").assertExists()

        composeRule.onNodeWithText("Editar modelo").performClick()
        waitForText("Modelo e veículo real")

        composeRule.onAllNodes(hasSetTextAction())[0].apply {
            performTextClearance()
            performTextInput("Twin Mill GT")
        }
        composeRule.onNodeWithText("Salvar").performScrollTo().performClick()

        // A confirmação é da tela que abriu o formulário (D-09) e o cabeçalho reage ao
        // modelo emitido pelo repositório, sem recarga manual (FR-820).
        waitForText("Modelo atualizado.")
        waitForText("Twin Mill GT")
        // A lista e as contagens continuam as mesmas: nada foi recriado (FR-804).
        composeRule.onNodeWithText("1 variante · 1 exemplar").assertExists()

        pressBack()
        waitForText("Twin Mill GT")
        composeRule.onNodeWithText("Twin Mill GT").assertExists()
    }

    /** Catálogo com um modelo, uma variante e um exemplar, criados pelo fluxo real. */
    private fun seedCatalog() {
        composeRule.onNodeWithText("Catálogo").performClick()
        waitForText("Nenhuma miniatura ainda")
        composeRule.onNodeWithText("+ Mini").performClick()
        waitForText("Nova miniatura")

        composeRule.onAllNodes(hasSetTextAction())[0].apply {
            performClick()
            performTextInput("Mattel")
        }
        composeRule.onAllNodes(hasSetTextAction())[1].apply {
            performClick()
            performTextInput("Twin Mill")
        }
        composeRule.onNodeWithText("Salvar miniatura").performScrollTo().performClick()
        waitForText("Cadastrar variante")

        composeRule.onNodeWithText("Salvar variante e exemplar").performScrollTo().performClick()
        waitForText("1 exemplar", substring = true)
    }

    private fun pressBack() {
        composeRule.activityRule.scenario.onActivity { activity ->
            activity.onBackPressedDispatcher.onBackPressed()
        }
    }

    private fun waitForText(text: String, substring: Boolean = false) {
        composeRule.waitUntil(timeoutMillis = TIMEOUT_MS) {
            composeRule.onAllNodesWithText(text, substring = substring)
                .fetchSemanticsNodes()
                .isNotEmpty()
        }
    }

    private companion object {
        const val TIMEOUT_MS = 10_000L
    }
}
