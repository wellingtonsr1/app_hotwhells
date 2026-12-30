package br.com.diecastcollector

import android.view.inputmethod.InputMethodManager
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import br.com.diecastcollector.feature.catalog.CatalogTags
import br.com.diecastcollector.navigation.AppShellTags
import br.com.diecastcollector.testing.freshInstallRule
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.RuleChain
import org.junit.rules.TestRule
import org.junit.runner.RunWith

/**
 * Pesquisa integrada ao Catálogo no aplicativo de verdade (spec 011, US3 — T915).
 *
 * Sobe o [MainActivity] real — Hilt, `Room` em arquivo, navegação e ViewModels de produção —
 * e conversa com as telas pela semântica. O que só aqui se prova: o resultado abre o **mesmo**
 * detalhe do Catálogo, voltar mantém termo e resultados, a navegação inferior continua
 * visível durante a pesquisa e alternar abas não empilha o Catálogo no histórico.
 */
@RunWith(AndroidJUnit4::class)
class CatalogSearchFlowTest {

    private val composeRule = createAndroidComposeRule<MainActivity>()

    private val freshInstall = freshInstallRule()

    @get:Rule
    val rules: TestRule = RuleChain.outerRule(freshInstall).around(composeRule)

    @Test
    fun resultadoAbreODetalheDoCatalogo() {
        prepararPesquisa()

        composeRule.onNodeWithText(TWIN_MILL).performScrollTo().performClick()

        // Mesmo destino do cartão fora da pesquisa (FR-914): a tela do modelo.
        waitForText(OPEN_VARIANT)
    }

    @Test
    fun voltarPreservaTermoEResultados() {
        prepararPesquisa()

        composeRule.onNodeWithText(TWIN_MILL).performScrollTo().performClick()
        waitForText(OPEN_VARIANT)
        pressBack()

        // O ViewModel do Catálogo continua vivo: termo e resultados voltam como estavam.
        assertEquals("Twin", termoDigitado())
        composeRule.onNodeWithText(TWIN_MILL).assertIsDisplayed()
    }

    @Test
    fun navegacaoInferiorVisivelDuranteAPesquisa() {
        prepararPesquisa()

        // A pesquisa acontece dentro do Catálogo, que é aba de topo: a barra continua lá.
        composeRule.onNodeWithTag(AppShellTags.NAVIGATION_BAR).assertIsDisplayed()
        composeRule.onNodeWithText(CATALOG_TAB).assertIsDisplayed()
    }

    @Test
    fun trocarDeAbaNaoDuplicaEntradasNoHistorico() {
        prepararPesquisa()

        composeRule.onNodeWithText(DASHBOARD_TAB).performClick()
        composeRule.onNodeWithText(CATALOG_TAB).performClick()
        waitForText(TWIN_MILL)

        // Um Catálogo só: o termo sobreviveu à troca de aba e há um cartão, não dois.
        assertEquals("Twin", termoDigitado())
        assertEquals(
            1,
            composeRule.onAllNodesWithTag(CatalogTags.CARD).fetchSemanticsNodes().size,
        )

        // Um único «voltar» sai do Catálogo: abrir/encerrar a pesquisa não criou entrada.
        // O teclado é fechado antes, porque o primeiro «voltar» só o dispensaria.
        hideKeyboard()
        pressBack()
        composeRule.waitUntil(timeoutMillis = TIMEOUT_MS) {
            composeRule.onAllNodes(hasSetTextAction()).fetchSemanticsNodes().isEmpty()
        }
        composeRule.onNode(hasSetTextAction()).assertDoesNotExist()
    }

    @Test
    fun hifenNoNomeEReconhecidoNaBusca() {
        criarMiniatura("F-150")
        abrirPesquisa("F-150")
        waitForText("F-150")

        // Limitação declarada (SC-1908): a forma concatenada não encontra o nome hifenizado.
        composeRule.onNode(hasSetTextAction()).performTextClearance()
        composeRule.onNode(hasSetTextAction()).performTextInput("F150")
        waitForText(EMPTY_SEARCH)
    }

    @Test
    fun termoSemLetrasNemNumerosVoltaAListagemNormal() {
        criarMiniatura("F-150")
        abrirPesquisa("---")

        // Sem nenhuma sequência alfanumérica, a pesquisa não vira estado vazio.
        waitForText("F-150")
    }

    private fun pressBack() {
        composeRule.runOnUiThread {
            composeRule.activity.onBackPressedDispatcher.onBackPressed()
        }
    }

    private fun hideKeyboard() {
        composeRule.runOnUiThread {
            val imm = composeRule.activity.getSystemService(InputMethodManager::class.java)
            imm.hideSoftInputFromWindow(composeRule.activity.window.decorView.windowToken, 0)
        }
    }

    /** Acervo com uma variante e um exemplar, e a pesquisa aberta com «Twin» digitado. */
    private fun prepararPesquisa() {
        criarMiniatura(TWIN_MILL)
        abrirPesquisa("Twin")
    }

    private fun criarMiniatura(nome: String) {
        openCatalogTab()
        composeRule.onNodeWithText("+ Mini").performClick()
        waitForText("Nova miniatura")
        composeRule.onAllNodes(hasSetTextAction())[0].apply {
            performClick()
            performTextInput("Mattel")
        }
        composeRule.onAllNodes(hasSetTextAction())[1].apply {
            performClick()
            performTextInput(nome)
        }
        composeRule.onNodeWithText("Salvar miniatura").performScrollTo().performClick()
        waitForText("Cadastrar variante")
        composeRule.onNodeWithText("Salvar variante e exemplar").performScrollTo().performClick()
        waitForText("1 exemplar", substring = true)
    }

    private fun abrirPesquisa(termo: String) {
        composeRule.onNodeWithContentDescription(OPEN_SEARCH).performClick()
        composeRule.onNode(hasSetTextAction()).performTextInput(termo)
    }

    private fun openCatalogTab() {
        composeRule.onNodeWithText(CATALOG_TAB).performClick()
        waitForText(EMPTY_CATALOG)
    }

    private fun termoDigitado(): String = composeRule
        .onNode(hasSetTextAction())
        .fetchSemanticsNode()
        .config[androidx.compose.ui.semantics.SemanticsProperties.EditableText]
        .text

    private fun waitForText(text: String, substring: Boolean = false) {
        composeRule.waitUntil(timeoutMillis = TIMEOUT_MS) {
            composeRule.onAllNodesWithText(text, substring = substring)
                .fetchSemanticsNodes()
                .isNotEmpty()
        }
    }

    private companion object {
        const val EMPTY_CATALOG = "Nenhuma miniatura ainda"
        const val EMPTY_SEARCH = "Nenhum item encontrado"
        const val TWIN_MILL = "Twin Mill"
        const val OPEN_SEARCH = "Buscar no acervo"
        const val OPEN_VARIANT = "Aberta do acervo"
        const val CATALOG_TAB = "Catálogo"
        const val DASHBOARD_TAB = "Painel"
        const val TIMEOUT_MS = 10_000L
    }
}
