package br.com.diecastcollector.feature.catalog

import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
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
 * Ações por linha da tela do modelo (T819, FR-813–FR-815, FR-820, SC-804).
 *
 * Sobe o app de verdade (Hilt, `Room`, navegação) e exercita os três alvos distintos do
 * cartão da variante: «Editar variante», «Adicionar exemplar» e o corpo do cartão. O que
 * precisa ficar provado: cada botão abre o destino certo, tocar numa ação não abre os
 * exemplares por engano, e ao voltar só a linha de origem muda — cor/ano editados e a
 * contagem de exemplares, sem recarga manual.
 *
 * O banco é limpo antes da activity subir; precisa de emulador ou aparelho.
 */
@RunWith(AndroidJUnit4::class)
class ModelDetailActionsTest {

    private val composeRule = createAndroidComposeRule<MainActivity>()

    private val freshInstall = freshInstallRule()

    @get:Rule
    val rules: TestRule = RuleChain.outerRule(freshInstall).around(composeRule)

    @Test
    fun editarVarianteAbreAEdicaoEAoVoltarALinhaRefleteCorEAno() {
        openModelDetail()

        composeRule.onNodeWithText("Editar variante").performScrollTo().performClick()
        waitForText("Salvar alterações")

        composeRule.onAllNodes(hasSetTextAction())[0].apply {
            performClick()
            performTextInput("Vermelho")
        }
        composeRule.onAllNodes(hasSetTextAction())[1].apply {
            performClick()
            performTextInput("2024")
        }
        composeRule.onNodeWithText("Salvar alterações").performScrollTo().performClick()

        // A linha reflete o estado novo sem recarga manual (FR-820) e a contagem não muda.
        waitForText("Vermelho")
        waitForText("2024 · 1 exemplar")
        composeRule.onNodeWithText("1 variante · 1 exemplar").assertExists()
    }

    @Test
    fun adicionarExemplarAbreOCadastroEAoVoltarSoAContagemDaVarianteAumenta() {
        openModelDetail()

        // O rótulo da ação é o mesmo `exemplars_add` das demais telas («+ Exemplar»).
        composeRule.onNodeWithText("+ Exemplar").performScrollTo().performClick()
        // Alvo próprio: o cadastro rápido, não a lista de exemplares (FR-814).
        waitForText("Novo exemplar")
        composeRule.onNodeWithText("Salvar exemplar").performScrollTo().performClick()

        waitForText("2 exemplares", substring = true)
        composeRule.onNodeWithText("1 variante · 2 exemplares").assertExists()
    }

    @Test
    fun toqueNoCorpoDoCartaoAbreOsExemplares() {
        openModelDetail()

        // O corpo do cartão (a linha com a cor) abre as unidades da variante (FR-815).
        composeRule.onNodeWithText("não informado").performScrollTo().performClick()
        waitForText("Exemplares")
    }

    /**
     * FR-812/FR-827: a recriação da janela não perde o modelo nem a variante destacada,
     * porque os dois vivem na rota (`modelId` e `variantId` do `SavedStateHandle`).
     */
    @Test
    fun recriacaoDaJanelaPreservaModeloEVarianteDestacada() {
        openModelDetail()

        composeRule.onNodeWithText("Aberta do acervo").assertExists()

        composeRule.activityRule.scenario.recreate()
        composeRule.waitForIdle()

        waitForText("Aberta do acervo")
        composeRule.onNodeWithText("Twin Mill").assertExists()
        composeRule.onNodeWithText("Aberta do acervo").assertExists()
    }

    /** Catálogo com um modelo, uma variante e um exemplar; abre a tela do modelo. */
    private fun openModelDetail() {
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

        composeRule.onNodeWithText("Twin Mill").performScrollTo().performClick()
        waitForText("Aberta do acervo")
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
