package br.com.diecastcollector.feature.organization

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import br.com.diecastcollector.domain.model.CollectionItemStatus
import br.com.diecastcollector.domain.model.CollectionProgress
import br.com.diecastcollector.testing.WindowSizeFrame
import br.com.diecastcollector.testing.WindowSizeFrameTags
import br.com.diecastcollector.ui.theme.DiecastTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Tela de coleção (T066, FR-052–FR-055).
 *
 * O estado vem pronto do ViewModel — o que está em teste aqui é a apresentação: o
 * percentual, a contagem de faltantes e o comando certo saindo do toque certo. O cálculo
 * em si é coberto por `CollectionProgressTest` e `CollectionRepositoryTest`.
 */
@RunWith(AndroidJUnit4::class)
public class CollectionDetailTest {

    @get:Rule
    public val compose: androidx.compose.ui.test.junit4.ComposeContentTestRule =
        createComposeRule()

    @Test
    public fun mostraPercentualContagemEFaltantes() {
        compose.setContent {
            DiecastTheme {
                CollectionDetailContent(
                    state = state(missing = listOf(missingItem("i7"), missingItem("i8"))),
                    onBack = {},
                    onEdit = {},
                    onAdd = {},
                    onToggleNonCollectible = {},
                    onRemoveItem = {},
                    onArchive = {},
                    onMessageShown = {},
                )
            }
        }

        compose.onNodeWithText("60%").assertIsDisplayed()
        compose.onNodeWithText("6 de 10 unidades possuídas").assertExists()
        compose.onNodeWithText("2 de 10 itens faltando").assertExists()
        compose.onNodeWithText("Faltando (2)").assertExists()
        // O item faltante aparece duas vezes de propósito: na lista de faltantes e na
        // lista completa, onde pode ser marcado como não colecionável ou removido.
        compose.onAllNodesWithText("Mattel · Modelo i7").assertCountEquals(2)
        compose.onAllNodesWithText("Mattel · Modelo i8").assertCountEquals(2)
    }

    @Test
    public fun colecaoCompletaAvisaQueNaoFaltaNada() {
        compose.setContent {
            DiecastTheme {
                CollectionDetailContent(
                    state = state(
                        owned = 10,
                        missing = emptyList(),
                    ),
                    onBack = {},
                    onEdit = {},
                    onAdd = {},
                    onToggleNonCollectible = {},
                    onRemoveItem = {},
                    onArchive = {},
                    onMessageShown = {},
                )
            }
        }

        compose.onNodeWithText("100%").assertExists()
        compose.onNodeWithText("Nada faltando: todos os itens estão na estante.").assertExists()
    }

    /**
     * Coleção sem itens: o cabeçalho diz que ainda não há itens, em vez de «0%», e não
     * aparece barra de progresso nem «Nada faltando».
     */
    @Test
    public fun colecaoVaziaMostraSemItensAinda() {
        compose.setContent {
            DiecastTheme {
                CollectionDetailContent(
                    state = state(
                        owned = 0,
                        known = 0,
                        itemCount = 0,
                        missing = emptyList(),
                        items = emptyList(),
                    ),
                    onBack = {},
                    onEdit = {},
                    onAdd = {},
                    onToggleNonCollectible = {},
                    onRemoveItem = {},
                    onArchive = {},
                    onMessageShown = {},
                )
            }
        }

        compose.onNodeWithText("Sem itens ainda").assertIsDisplayed()
        compose.onNodeWithText("0%").assertDoesNotExist()
        compose.onNodeWithText("Nada faltando: todos os itens estão na estante.").assertDoesNotExist()
        compose.onNodeWithText("Faltando (0)").assertDoesNotExist()
        compose.onNodeWithText(
            "Nenhum item ainda. Toque em + Item para adicionar uma variante ou um modelo.",
        ).assertExists()
    }

    /**
     * O item mostra o status como texto neutro (leitura, não botão). As duas ações —
     * alternar o progresso e remover — ficam escondidas no menu de três pontos.
     */
    @Test
    public fun itemEmTelaCompactaMostraStatusNeutroEEscondeAcoesNoMenu() {
        compose.setContent {
            DiecastTheme {
                WindowSizeFrame(width = 360.dp) {
                    CollectionDetailContent(
                        state = state(missing = emptyList(), items = listOf(ownedItem(1))),
                        onBack = {},
                        onEdit = {},
                        onAdd = {},
                        onToggleNonCollectible = {},
                        onRemoveItem = {},
                        onArchive = {},
                        onMessageShown = {},
                    )
                }
            }
        }

        compose.onNodeWithText("No progresso").assertIsDisplayed()
        assertEquals(
            "«Tirar do progresso» não deveria aparecer antes de abrir o menu",
            0,
            compose.onAllNodesWithText("Tirar do progresso").fetchSemanticsNodes().size,
        )
        assertEquals(
            "«Remover» não deveria aparecer antes de abrir o menu",
            0,
            compose.onAllNodesWithText("Remover").fetchSemanticsNodes().size,
        )

        abrirMenuDoItem()

        compose.onNodeWithText("Tirar do progresso").assertIsDisplayed()
        compose.onNodeWithText("Remover").assertIsDisplayed()
    }

    /** Item fora do progresso mostra «Ignorado» e o menu oferece voltar ao progresso. */
    @Test
    public fun itemIgnoradoMostraStatusEOfertaIncluirNoProgresso() {
        var toggled: CollectionItemStatus? = null
        val ignorado = ownedItem(1).copy(nonCollectible = true)

        compose.setContent {
            DiecastTheme {
                CollectionDetailContent(
                    state = state(missing = emptyList(), items = listOf(ignorado)),
                    onBack = {},
                    onEdit = {},
                    onAdd = {},
                    onToggleNonCollectible = { toggled = it },
                    onRemoveItem = {},
                    onArchive = {},
                    onMessageShown = {},
                )
            }
        }

        compose.onNodeWithText("Ignorado").assertIsDisplayed()

        abrirMenuDoItem()
        compose.onNodeWithText("Incluir no progresso").performClick()

        assertEquals("i1", toggled?.itemId)
    }

    @Test
    public fun marcarNaoColecionavelAvisaOItemTocado() {
        var toggled: CollectionItemStatus? = null
        val owned = CollectionItemStatus(
            itemId = "i1",
            collectionId = "c1",
            variantId = "v1",
            label = "Mattel · Twin Mill · Vermelho",
            ownedExemplars = 1,
        )

        compose.setContent {
            DiecastTheme {
                CollectionDetailContent(
                    state = state(missing = emptyList(), items = listOf(owned)),
                    onBack = {},
                    onEdit = {},
                    onAdd = {},
                    onToggleNonCollectible = { toggled = it },
                    onRemoveItem = {},
                    onArchive = {},
                    onMessageShown = {},
                )
            }
        }

        compose.onNodeWithText("No progresso").assertIsDisplayed()

        abrirMenuDoItem()
        compose.onNodeWithText("Tirar do progresso").performClick()

        assertEquals("i1", toggled?.itemId)
    }

    /**
     * «Remover» apaga a linha do item na coleção e não tem desfazer: pede confirmação,
     * como o «Arquivar» do cabeçalho. O toque não pode executar nada antes disso.
     */
    @Test
    public fun removerPedeConfirmacaoAntesDeApagar() {
        val removed = mutableListOf<String>()
        renderItems(onRemoveItem = { removed += it.itemId })

        abrirMenuDoItem()
        compose.onNodeWithText("Remover").performClick()

        compose.onNodeWithText("Remover este item da coleção?").assertIsDisplayed()
        assertTrue("O item saiu antes da confirmação", removed.isEmpty())
    }

    @Test
    public fun cancelarRemocaoNaoApagaNada() {
        val removed = mutableListOf<String>()
        renderItems(onRemoveItem = { removed += it.itemId })

        abrirMenuDoItem()
        compose.onNodeWithText("Remover").performClick()
        compose.onNodeWithText("Cancelar").performClick()

        compose.onNodeWithText("Remover este item da coleção?").assertDoesNotExist()
        assertTrue("Cancelar não pode remover", removed.isEmpty())
        compose.onNodeWithText("Item 1").assertExists()
    }

    @Test
    public fun confirmarRemocaoExecutaAOperacaoExistenteUmaUnicaVez() {
        val removed = mutableListOf<String>()
        renderItems(onRemoveItem = { removed += it.itemId })

        abrirMenuDoItem()
        compose.onNodeWithText("Remover").performClick()
        compose.onNodeWithTag(CollectionDetailTags.CONFIRM_REMOVE).performClick()

        compose.onNodeWithText("Remover este item da coleção?").assertDoesNotExist()
        assertEquals(listOf("i1"), removed)
    }

    /**
     * T318: o cabeçalho mostra só Vitrine e Editar, com papéis claros; em 360 dp elas
     * continuam na linha e inteiras. «Arquivar» fica no menu ⋮ do topo.
     */
    @Test
    public fun cabecalhoEm360MantemVitrineEEditarInteirasETocaveis() {
        var editados = 0
        renderAt(width = 360.dp, onEdit = { editados++ })

        listOf("Vitrine", "Editar").forEach { label ->
            compose.onNodeWithText(label).assertIsDisplayed()
        }
        assertEquals(
            "«Arquivar» não deveria aparecer antes de abrir o menu",
            0,
            compose.onAllNodesWithText("Arquivar").fetchSemanticsNodes().size,
        )

        compose.onNodeWithText("Editar").performClick()
        assertEquals(1, editados)
    }

    /**
     * Em 700 dp a moldura é maior que a janela do emulador (411 dp), então as ações da
     * direita não são clicáveis a partir da raiz do teste. O que se verifica aqui é que as
     * duas continuam na linha e inteiras dentro da largura pedida; o toque é provado em
     * 360 dp.
     */
    @Test
    public fun cabecalhoEm700MantemVitrineEEditarNaLinha() {
        renderAt(width = 700.dp)

        // A moldura de 700 dp é maior que a tela e fica deslocada; medir relativo a ela.
        val frame = compose.onNodeWithTag(WindowSizeFrameTags.FRAME).getUnclippedBoundsInRoot()
        listOf("Vitrine", "Editar").forEach { label ->
            val bounds = compose.onNodeWithText(label).getUnclippedBoundsInRoot()
            val esquerda = bounds.left.value - frame.left.value
            val direita = bounds.right.value - frame.left.value
            assertTrue("$label saiu da moldura: $esquerda..$direita", esquerda >= -1f)
            assertTrue("$label saiu da moldura: $esquerda..$direita", direita <= 700f)
        }
    }

    /**
     * FR-309/FR-327: com fonte em 200% os rótulos continuam inteiros e tocáveis em 360 dp.
     */
    @Test
    public fun cabecalhoEmFonteDobradaMantemVitrineEEditarInteiras() {
        var editados = 0
        renderAt(width = 360.dp, fontScale = 2f, onEdit = { editados++ })

        val frame = compose.onNodeWithTag(WindowSizeFrameTags.FRAME).getUnclippedBoundsInRoot()
        listOf("Vitrine", "Editar").forEach { label ->
            compose.onNodeWithText(label).assertIsDisplayed()
            val bounds = compose.onNodeWithText(label).getUnclippedBoundsInRoot()
            assertTrue("$label saiu da moldura", bounds.right.value - frame.left.value <= 360f)
        }

        compose.onNodeWithText("Editar").performClick()
        assertEquals(1, editados)
    }

    /**
     * «Arquivar» sai do cabeçalho e vai para o menu ⋮ do topo direito. A ação continua
     * pedindo confirmação antes de arquivar.
     */
    @Test
    public fun arquivarFicaNoMenuDoTopoEPedeConfirmacao() {
        var arquivadas = 0
        renderAt(width = 360.dp, onArchive = { arquivadas++ })

        compose.onNodeWithTag(CollectionDetailTags.HEADER_MENU).performClick()
        compose.onNodeWithText("Arquivar").assertIsDisplayed()
        compose.onNodeWithText("Arquivar").performClick()

        compose.onNodeWithText("Arquivar coleção?").assertIsDisplayed()
        assertEquals("Arquivar não pode executar antes da confirmação", 0, arquivadas)

        compose.onNodeWithText("Arquivar").performClick()
        assertEquals(1, arquivadas)
    }

    /**
     * FR-304/T323: a posição da grade sobrevive ao redimensionamento (compacta → média) e
     * à recriação da activity (giro). O estado da grade é o único que esta tela guarda em
     * `rememberSaveable`; o nome da coleção e os itens vêm do ViewModel, que o Android
     * mantém na rotação.
     */
    @Test
    public fun rolagemDaColecaoSobreviveAoRedimensionarEAoGirar() {
        var width by mutableStateOf(360.dp)
        val restoration = StateRestorationTester(compose)
        restoration.setContent {
            DiecastTheme {
                WindowSizeFrame(width = width) {
                    CollectionDetailContent(
                        state = state(
                            missing = emptyList(),
                            items = (1..30).map { ownedItem(it) },
                        ),
                        onBack = {},
                        onEdit = {},
                        onAdd = {},
                        onToggleNonCollectible = {},
                        onRemoveItem = {},
                        onArchive = {},
                        onMessageShown = {},
                    )
                }
            }
        }

        // Cabeçalho, progresso, título de faltantes, aviso de vazio e título de itens
        // ocupam os índices 0–4; o último item é o 34.
        compose.onNode(hasScrollToIndexAction()).performScrollToIndex(34)
        compose.onNodeWithText("Item 30").assertIsDisplayed()

        compose.runOnIdle { width = 700.dp }
        compose.onNodeWithText("Item 30").assertExists()

        restoration.emulateSavedInstanceStateRestore()
        compose.onNodeWithText("Item 30").assertExists()
    }

    /**
     * T344 (FR-316): em paisagem compacta (~360 dp de altura) o seletor ocupa a altura
     * disponível, a lista rola até o último item e o conteúdo não passa da janela.
     */
    @Test
    public fun seletorDeItemRolaDentroDoEspacoEmPaisagemCompacta() {
        compose.setContent {
            DiecastTheme {
                WindowSizeFrame(width = 640.dp, height = 360.dp) {
                    CollectionItemPickerContent(
                        options = (1..30).map { index ->
                            CollectionOption(
                                id = "v$index",
                                label = "Variante $index",
                                kind = CollectionOptionKind.VARIANT,
                            )
                        },
                        onPick = {},
                    )
                }
            }
        }

        val list = compose.onNode(hasScrollToIndexAction())
        val bounds = list.getUnclippedBoundsInRoot()
        assertTrue("Lista passou da janela: ${bounds.bottom}", bounds.bottom.value <= 360f)

        list.performScrollToIndex(29)
        compose.onNodeWithText("Variante 30").assertIsDisplayed()
    }

    private fun renderAt(
        width: Dp,
        fontScale: Float = 1f,
        onBack: () -> Unit = {},
        onEdit: () -> Unit = {},
        onArchive: () -> Unit = {},
    ) {
        compose.setContent {
            DiecastTheme {
                WindowSizeFrame(width = width, fontScale = fontScale) {
                    CollectionDetailContent(
                        state = state(missing = emptyList(), items = listOf(ownedItem(1))),
                        onBack = onBack,
                        onEdit = onEdit,
                        onAdd = {},
                        onToggleNonCollectible = {},
                        onRemoveItem = {},
                        onArchive = onArchive,
                        onMessageShown = {},
                    )
                }
            }
        }
    }

    /** Abre o menu de três pontos do item (a lista de teste tem um item só). */
    private fun abrirMenuDoItem() {
        // Há dois menus de três pontos: o do topo e o do item. O do item vem depois.
        compose.onAllNodesWithContentDescription("Mais ações").onLast().performClick()
    }

    private fun renderItems(onRemoveItem: (CollectionItemStatus) -> Unit) {
        compose.setContent {
            DiecastTheme {
                CollectionDetailContent(
                    state = state(missing = emptyList(), items = listOf(ownedItem(1))),
                    onBack = {},
                    onEdit = {},
                    onAdd = {},
                    onToggleNonCollectible = {},
                    onRemoveItem = onRemoveItem,
                    onArchive = {},
                    onMessageShown = {},
                )
            }
        }
    }

    private fun ownedItem(index: Int): CollectionItemStatus = CollectionItemStatus(
        itemId = "i$index",
        collectionId = "c1",
        variantId = "v$index",
        label = "Item $index",
        ownedExemplars = 1,
    )

    private fun state(
        owned: Int = 6,
        known: Int = 10,
        itemCount: Int = 10,
        missing: List<CollectionItemStatus>,
        items: List<CollectionItemStatus> = missing,
    ): CollectionDetailUiState = CollectionDetailUiState(
        collectionId = "c1",
        loading = false,
        name = "Car Culture",
        progress = CollectionProgress(
            id = "c1",
            name = "Car Culture",
            owned = owned,
            known = known,
            itemCount = itemCount,
            missing = missing,
        ),
        items = items,
        missing = missing,
    )

    private fun missingItem(id: String): CollectionItemStatus = CollectionItemStatus(
        itemId = id,
        collectionId = "c1",
        variantId = id,
        label = "Mattel · Modelo $id",
        ownedExemplars = 0,
    )
}
