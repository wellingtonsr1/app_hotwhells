package br.com.diecastcollector.feature.wishlist

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import br.com.diecastcollector.domain.model.MoneyCents
import br.com.diecastcollector.domain.model.WishlistItem
import br.com.diecastcollector.domain.model.WishlistStatus
import br.com.diecastcollector.domain.repository.WishlistEntry
import br.com.diecastcollector.testing.WindowSizeFrame
import br.com.diecastcollector.testing.WindowSizeFrameTags
import br.com.diecastcollector.ui.theme.DiecastTheme
import br.com.diecastcollector.ui.theme.ThemeMode
import java.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

public class WishlistScreenTest {

    @get:Rule
    public val composeRule: androidx.compose.ui.test.junit4.ComposeContentTestRule =
        createComposeRule()

    @Test
    public fun cartaoMostraPrioridadeValoresEAcaoDeCompra() {
        val entry = WishlistEntry(
            item = WishlistItem(
                id = "w1",
                priority = 1,
                variantId = "variant1",
                maxPrice = MoneyCents(5_000),
                foundPrice = MoneyCents(4_500),
                store = "Loja do centro",
                referenceUrl = "https://exemplo.com/anuncio",
                createdAt = Instant.EPOCH,
                updatedAt = Instant.EPOCH,
            ),
            title = "Mattel · Twin Mill",
        )
        var bought: WishlistEntry? = null

        composeRule.setContent {
            DiecastTheme {
                WindowSizeFrame(width = 360.dp) {
                    WishlistContent(
                        state = WishlistUiState(items = listOf(entry), loading = false),
                        onAdd = {},
                        onEdit = {},
                        onBuy = { bought = it },
                        onDismiss = {},
                    )
                }
            }
        }

        composeRule.onNodeWithText("Mattel · Twin Mill").assertIsDisplayed()
        composeRule.onNodeWithText("Alta").assertIsDisplayed()
        composeRule.onNodeWithText("Máximo R$ 50,00 · encontrado R$ 45,00").assertIsDisplayed()
        composeRule.onNodeWithText("Loja: Loja do centro").assertIsDisplayed()

        // Em 360 dp as três ações não cabem inteiras e viram menu (T342, FR-309).
        composeRule.onNodeWithContentDescription("Mais ações").performClick()
        composeRule.onNodeWithText("Abrir link").assertIsDisplayed()
        // "Comprei" só abre a confirmação; nada é executado aqui.
        composeRule.onNodeWithText("Comprei").performClick()
        assertEquals(null, bought)
    }

    @Test
    public fun compreiAbreDialogoDeConfirmacao() {
        setBuyContent {}

        composeRule.onNodeWithContentDescription("Mais ações").performClick()
        composeRule.onNodeWithText("Comprei").performClick()

        composeRule.onNodeWithText("Marcar como comprado?").assertIsDisplayed()
        composeRule.onAllNodesWithText("Marcar como comprado?").assertCountEquals(1)
        composeRule.onNodeWithText("Cancelar").assertIsDisplayed()
        composeRule.onNodeWithText("Confirmar compra").assertIsDisplayed()
    }

    @Test
    public fun abrirDialogoDeCompraNaoAlteraODesejo() {
        var bought: WishlistEntry? = null
        setBuyContent { bought = it }

        composeRule.onNodeWithContentDescription("Mais ações").performClick()
        composeRule.onNodeWithText("Comprei").performClick()

        composeRule.onNodeWithText("Marcar como comprado?").assertIsDisplayed()
        assertEquals(null, bought)
        composeRule.onNodeWithText("Em aberto").assertIsDisplayed()
    }

    @Test
    public fun cancelarCompraNaoAlteraNenhumDado() {
        var bought: WishlistEntry? = null
        setBuyContent { bought = it }

        composeRule.onNodeWithContentDescription("Mais ações").performClick()
        composeRule.onNodeWithText("Comprei").performClick()
        composeRule.onNodeWithText("Cancelar").performClick()

        composeRule.onNodeWithText("Marcar como comprado?").assertDoesNotExist()
        assertEquals(null, bought)
        composeRule.onNodeWithText("Em aberto").assertIsDisplayed()
    }

    @Test
    public fun confirmarCompraExecutaAOperacaoExistenteUmaUnicaVez() {
        val compras = mutableListOf<WishlistEntry>()
        setBuyContent { compras.add(it) }

        composeRule.onNodeWithContentDescription("Mais ações").performClick()
        composeRule.onNodeWithText("Comprei").performClick()
        composeRule.onNodeWithText("Confirmar compra").performClick()

        composeRule.onNodeWithText("Marcar como comprado?").assertDoesNotExist()
        assertEquals(listOf("w1"), compras.map { it.item.id })
    }

    @Test
    public fun desistirAbreDialogoDeConfirmacao() {
        setDismissContent {}

        composeRule.onNodeWithContentDescription("Mais ações").performClick()
        composeRule.onNodeWithText("Desistir").performClick()

        composeRule.onNodeWithText("Desistir deste desejo?").assertIsDisplayed()
        composeRule.onAllNodesWithText("Desistir deste desejo?").assertCountEquals(1)
        composeRule.onNodeWithText("Cancelar").assertIsDisplayed()
        composeRule.onNodeWithText("Confirmar desistência").assertIsDisplayed()
    }

    @Test
    public fun abrirDialogoDeDesistenciaNaoAlteraODesejo() {
        var desistidos = 0
        setDismissContent { desistidos++ }

        composeRule.onNodeWithContentDescription("Mais ações").performClick()
        composeRule.onNodeWithText("Desistir").performClick()

        composeRule.onNodeWithText("Desistir deste desejo?").assertIsDisplayed()
        assertEquals(0, desistidos)
        composeRule.onNodeWithText("Em aberto").assertIsDisplayed()
    }

    @Test
    public fun cancelarDesistenciaNaoAlteraNenhumDado() {
        var desistidos = 0
        setDismissContent { desistidos++ }

        composeRule.onNodeWithContentDescription("Mais ações").performClick()
        composeRule.onNodeWithText("Desistir").performClick()
        composeRule.onNodeWithText("Cancelar").performClick()

        composeRule.onNodeWithText("Desistir deste desejo?").assertDoesNotExist()
        assertEquals(0, desistidos)
        composeRule.onNodeWithText("Em aberto").assertIsDisplayed()
    }

    @Test
    public fun confirmarDesistenciaExecutaAOperacaoExistenteUmaUnicaVez() {
        val desistidos = mutableListOf<String>()
        setDismissContent { desistidos.add(it) }

        composeRule.onNodeWithContentDescription("Mais ações").performClick()
        composeRule.onNodeWithText("Desistir").performClick()
        composeRule.onNodeWithText("Confirmar desistência").performClick()

        composeRule.onNodeWithText("Desistir deste desejo?").assertDoesNotExist()
        assertEquals(listOf("w1"), desistidos)
    }

    /**
     * O diálogo segue o mesmo conteúdo no tema escuro e em 360 dp com fonte 200%, sem
     * cortar os textos nem as ações.
     */
    @Test
    public fun dialogoDeCompraPermaneceLegivelNoTemaEscuroComFonteDobrada() {
        setBuyContent(darkTheme = true, fontScale = 2f) {}

        composeRule.onNodeWithContentDescription("Mais ações").performClick()
        composeRule.onNodeWithText("Comprei").performClick()

        composeRule.onNodeWithText("Marcar como comprado?").assertIsDisplayed()
        val botao = composeRule.onNodeWithText("Confirmar compra").getUnclippedBoundsInRoot()
        assertTrue("Ação saiu da tela: ${botao.right}", botao.right.value <= 360f)
    }

    private fun openEntry(): WishlistEntry = WishlistEntry(
        item = WishlistItem(
            id = "w1",
            priority = 2,
            variantId = "variant1",
            // Com o link, as três ações não cabem em 360 dp e viram o menu «Mais ações».
            referenceUrl = "https://exemplo.com/anuncio",
            createdAt = Instant.EPOCH,
            updatedAt = Instant.EPOCH,
        ),
        title = "Mattel · Twin Mill",
    )

    private fun setBuyContent(
        darkTheme: Boolean = false,
        fontScale: Float = 1f,
        onBuy: (WishlistEntry) -> Unit,
    ) {
        composeRule.setContent {
            DiecastTheme(mode = if (darkTheme) ThemeMode.DARK else ThemeMode.LIGHT) {
                WindowSizeFrame(width = 360.dp, fontScale = fontScale) {
                    WishlistContent(
                        state = WishlistUiState(items = listOf(openEntry()), loading = false),
                        onAdd = {},
                        onEdit = {},
                        onBuy = onBuy,
                        onDismiss = {},
                    )
                }
            }
        }
    }

    private fun setDismissContent(onDismiss: (String) -> Unit) {
        composeRule.setContent {
            DiecastTheme(mode = ThemeMode.LIGHT) {
                WindowSizeFrame(width = 360.dp) {
                    WishlistContent(
                        state = WishlistUiState(items = listOf(openEntry()), loading = false),
                        onAdd = {},
                        onEdit = {},
                        onBuy = {},
                        onDismiss = onDismiss,
                    )
                }
            }
        }
    }

    /**
     * T341/T343 (FR-309): em 360 dp com fonte 200% o título não é cortado a uma letra
     * e a ação "Novo desejo" (FAB estendido, como o «+ Mini») continua inteira na tela.
     */
    @Test
    public fun cabecalhoMantemTituloEAcaoInteirosEm360ComFonteDobrada() {
        composeRule.setContent {
            DiecastTheme {
                WindowSizeFrame(width = 360.dp, fontScale = 2f) {
                    WishlistContent(
                        state = WishlistUiState(loading = false),
                        onAdd = {},
                        onEdit = {},
                        onBuy = {},
                        onDismiss = {},
                    )
                }
            }
        }

        composeRule.onNodeWithText("Novo desejo").assertIsDisplayed()
        val titulo = composeRule.onNodeWithText("Lista de desejos").getUnclippedBoundsInRoot()
        val acao = composeRule.onNodeWithText("Novo desejo").getUnclippedBoundsInRoot()
        assertTrue(
            "Ação (${acao.top}) invade o título (${titulo.bottom})",
            titulo.bottom.value <= acao.top.value,
        )
        assertTrue("Título saiu da tela: ${titulo.right}", titulo.right.value <= 360f)
        assertTrue("Ação saiu da tela: ${acao.right}", acao.right.value <= 360f)
    }

    /**
     * T336/T343 (FR-311, SC-306): em 1.000 dp o formulário de desejo fica na coluna de
     * 720 dp centrada, não em um campo de 1.000 dp.
     */
    @Test
    public fun formularioRespeitaLarguraDeLeituraEmJanelaExpandida() {
        composeRule.setContent {
            DiecastTheme {
                WindowSizeFrame(width = 1000.dp, height = 900.dp) {
                    WishlistFormContent(
                        state = WishlistFormUiState(),
                        actions = WishlistFormActions(),
                    )
                }
            }
        }

        val moldura = composeRule.onNodeWithTag(WindowSizeFrameTags.FRAME)
            .getUnclippedBoundsInRoot()
        val campo = composeRule.onAllNodes(hasSetTextAction())[0]
            .getUnclippedBoundsInRoot()

        assertTrue("Campo com ${campo.right - campo.left} dp", (campo.right - campo.left).value <= 720f)
        val esquerda = campo.left.value - moldura.left.value
        val direita = moldura.right.value - campo.right.value
        assertTrue("Coluna não centralizada: $esquerda x $direita", kotlin.math.abs(esquerda - direita) <= 1f)
    }

    @Test
    public fun desejoAdquiridoNaoOfereceNovaCompra() {
        val entry = WishlistEntry(
            item = WishlistItem(
                id = "w2",
                freeText = "Camaro preto",
                status = WishlistStatus.ACQUIRED,
                createdAt = Instant.EPOCH,
                updatedAt = Instant.EPOCH,
            ),
            title = "Camaro preto",
        )

        composeRule.setContent {
            DiecastTheme {
                WishlistContent(
                    state = WishlistUiState(items = listOf(entry), loading = false),
                    onAdd = {},
                    onEdit = {},
                    onBuy = {},
                    onDismiss = {},
                )
            }
        }

        composeRule.onNodeWithText("Adquirido").assertIsDisplayed()
        composeRule.onNodeWithText("Comprei").assertDoesNotExist()
    }

    @Test
    public fun listaVaziaOrientaOCadastro() {
        composeRule.setContent {
            DiecastTheme {
                WishlistContent(
                    state = WishlistUiState(loading = false),
                    onAdd = {},
                    onEdit = {},
                    onBuy = {},
                    onDismiss = {},
                )
            }
        }

        composeRule.onNodeWithText("Nada na lista de desejos").assertIsDisplayed()
        composeRule.onNodeWithText("Novo desejo").assertIsDisplayed()
    }
}
