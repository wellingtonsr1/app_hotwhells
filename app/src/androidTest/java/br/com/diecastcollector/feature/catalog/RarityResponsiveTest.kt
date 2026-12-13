package br.com.diecastcollector.feature.catalog

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.dp
import br.com.diecastcollector.domain.model.HistoryEntry
import br.com.diecastcollector.domain.model.RarityClassification
import br.com.diecastcollector.domain.model.RarityFamily
import br.com.diecastcollector.domain.model.RarityStatus
import br.com.diecastcollector.testing.WindowSizeFrame
import br.com.diecastcollector.testing.assertWindowWidthClass
import br.com.diecastcollector.ui.theme.DiecastTheme
import java.time.Instant
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import org.junit.Rule
import org.junit.Test

/**
 * Tamanhos de tela e fonte das peças de raridade (T084).
 *
 * Usa o [WindowSizeFrame] de produção de testes: a caixa tem a largura pedida mesmo dentro
 * da tela do emulador e recebe a classe de janela calculada dessa largura. Assim o bloco de
 * classificações é exercitado em compacto (360 dp), tablet/dobrável (700 dp), paisagem
 * (1.000 × 600 dp) e com a fonte do sistema em 200%.
 *
 * Folhas e diálogos (`RarityEditorSheet`, `RarityFilterSheet`) abrem em janela própria do
 * sistema e não herdam a caixa — a cobertura deles por tema fica em `RarityThemeTest`.
 */
class RarityResponsiveTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun compactoDe360DpMostraSecaoENaoCortaAcoes() {
        assertWindowWidthClass(360.dp, WindowWidthSizeClass.Compact)

        show(width = 360, height = 800)

        composeRule.onNodeWithText("Classificações").assertIsDisplayed()
        composeRule.onNodeWithText("Chase").assertIsDisplayed()
        composeRule.onNodeWithText("Adicionar classificação").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun tabletOuDobravelDe700DpMostraSecaoCompleta() {
        assertWindowWidthClass(700.dp, WindowWidthSizeClass.Medium)

        show(width = 700, height = 900)

        // A caixa de 700 dp ultrapassa a tela do emulador (411 dp); o que fica além da
        // borda direita existe, mas `assertIsDisplayed` o considera fora. Aqui interessa que
        // a seção componha inteira na classe média, sem coluna fixa de celular.
        composeRule.onNodeWithText("Classificações").assertExists()
        composeRule.onNodeWithText("Informada pelo colecionador").assertExists()
        composeRule.onNodeWithText("Adicionar classificação").assertExists()
    }

    @Test
    fun paisagemDe1000DpMantemSecaoLegivel() {
        assertWindowWidthClass(1000.dp, WindowWidthSizeClass.Expanded)

        show(width = 1000, height = 600)

        composeRule.onNodeWithText("Classificações").assertExists()
        composeRule.onNodeWithText("Chase").assertExists()
        composeRule.onNodeWithText("Adicionar classificação").assertExists()
    }

    @Test
    fun fonteEm200PorCentoNaoEscondeRotulos() {
        composeRule.setContent {
            DiecastTheme {
                WindowSizeFrame(width = 360.dp, height = 800.dp, fontScale = 2f) {
                    Conteudo()
                }
            }
        }

        composeRule.onNodeWithText("Classificações").assertIsDisplayed()
        composeRule.onNodeWithText("Chase").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Adicionar classificação").performScrollTo().assertIsDisplayed()
    }

    private fun show(width: Int, height: Int) {
        composeRule.setContent {
            DiecastTheme {
                WindowSizeFrame(width = width.dp, height = height.dp) {
                    Conteudo()
                }
            }
        }
    }

    @androidx.compose.runtime.Composable
    private fun Conteudo() {
        // Rolagem explícita: é o que a ficha da variante tem em produção. Sem ela, em
        // 360 dp ou com fonte 200% o botão final ficaria fora da caixa e o teste mediria
        // a raiz do emulador em vez do conteúdo.
        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .padding(12.dp),
        ) {
            RaritySection(
                classifications = listOf(classification()),
                exemplarClassifications = emptyList(),
                exemplars = emptyList(),
                itemsEnabled = true,
                onAdd = {},
                onEdit = {},
                onRemove = {},
                onAddErrorCar = {},
                historySource = FakeHistorySource(),
            )
        }
    }

    private fun classification() = RarityClassification(
        id = "c1",
        typeId = "rarity-chase",
        typeName = "Chase",
        typeCode = "CHASE",
        family = RarityFamily.CHASE_SPECIAL,
        variantId = "v1",
        status = RarityStatus.REPORTED,
        createdAt = Instant.EPOCH,
        updatedAt = Instant.EPOCH,
    )

    private class FakeHistorySource : RarityHistorySource {
        override val entries: StateFlow<List<HistoryEntry>> = MutableStateFlow(emptyList())

        override fun load(classificationId: String) = Unit

        override fun clear() = Unit
    }
}
