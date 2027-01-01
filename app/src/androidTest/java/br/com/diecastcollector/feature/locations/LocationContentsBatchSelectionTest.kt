package br.com.diecastcollector.feature.locations

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.test.ext.junit.runners.AndroidJUnit4
import br.com.diecastcollector.domain.model.Condition
import br.com.diecastcollector.domain.model.InventoryItem
import br.com.diecastcollector.testing.WindowSizeFrame
import br.com.diecastcollector.testing.WindowSizeFrameTags
import br.com.diecastcollector.ui.theme.DiecastTheme
import br.com.diecastcollector.ui.theme.ThemeMode
import com.google.common.truth.Truth.assertThat
import com.google.common.truth.Truth.assertWithMessage
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Movimentação em lote: UI do modo de seleção, ações de pesquisa, destino, confirmação e
 * avisos (spec 041; T025, T026, T033, T034, T042, T046, T058, T064). O estado vem do
 * `LocationContentsUiState` e os callbacks são registrados para conferir a intenção da tela.
 */
@RunWith(AndroidJUnit4::class)
public class LocationContentsBatchSelectionTest {

    @get:Rule
    public val compose = createComposeRule()

    private val items = listOf(
        item("e1", "Porsche 911", "loc1"),
        item("e2", "Twin Mill", "loc1"),
        item("e3", "Deora", "loc2"),
    )

    private fun setContent(
        state: LocationContentsUiState,
        actions: BatchActions = BatchActions(),
        onOpenExemplar: (String) -> Unit = {},
    ) {
        compose.setContent {
            DiecastTheme {
                LocationContentsContent(
                    state = state,
                    onBack = {},
                    onOpenExemplar = onOpenExemplar,
                    actions = actions,
                )
            }
        }
    }

    private fun baseState(
        selectionMode: Boolean = false,
        step: BatchStep = BatchStep.SELECTING,
        query: String = "",
        visible: List<InventoryItem> = items,
        all: List<InventoryItem> = items,
        selected: Map<String, SelectedItem> = emptyMap(),
        validation: BatchValidation? = null,
        destinationChosen: Boolean = false,
        destinationId: String? = null,
        note: String = "",
        executing: Boolean = false,
        invalid: Set<String> = emptySet(),
        atDestination: Int = 0,
        origins: List<BatchOrigin> = emptyList(),
        pending: Boolean = selected.isNotEmpty() || note.isNotBlank(),
        confirmSelectAll: Boolean = false,
        destinationOptions: List<LocationOption>? = null,
        locationLabels: Map<String, String>? = null,
    ): LocationContentsUiState = LocationContentsUiState(
        loading = false,
        locationId = "loc1",
        name = "Caixa 01",
        items = all,
        selectionMode = selectionMode,
        step = step,
        query = query,
        visibleItems = visible,
        selected = selected,
        invalidSelected = invalid,
        destinationOptions = destinationOptions ?: listOf(
            LocationOption("loc1", "Caixa 01"),
            LocationOption("loc2", "Estante / Prateleira 1"),
        ),
        locationLabels = locationLabels
            ?: mapOf("loc1" to "Caixa 01", "loc2" to "Estante / Prateleira 1"),
        destinationChosen = destinationChosen,
        destinationId = destinationId,
        note = note,
        executing = executing,
        validation = validation,
        confirmSelectAllOpen = confirmSelectAll,
        selectedAtDestinationCount = atDestination,
        origins = origins,
        hasPendingInput = pending,
    )

    @Test
    public fun modoNormalAbreSelecaoPeloBotaoEToqueAbreFicha() {
        var started = 0
        var opened: String? = null
        setContent(
            state = baseState(),
            actions = BatchActions(onStartSelection = { started++ }),
            onOpenExemplar = { opened = it },
        )

        compose.onNodeWithText("Mover exemplares").assertIsDisplayed().performClick()
        assertThat(started).isEqualTo(1)

        compose.onNodeWithText("Porsche 911").performClick()
        compose.waitForIdle()
        assertThat(opened).isEqualTo("e1")
    }

    @Test
    public fun localizacaoVaziaNaoMostraMoverExemplares() {
        setContent(
            state = baseState(visible = emptyList()).copy(items = emptyList(), visibleItems = emptyList()),
        )
        compose.onNodeWithText("Mover exemplares").assertDoesNotExist()
    }

    @Test
    public fun toqueNaLinhaNoModoDeSelecaoAlternaSoOExemplarENaoAbreFicha() {
        val toggled = mutableListOf<String>()
        var opened: String? = null
        setContent(
            state = baseState(
                selectionMode = true,
                selected = mapOf("e1" to SelectedItem("e1", "loc1", 0L)),
            ),
            actions = BatchActions(onToggleSelection = { toggled += it }),
            onOpenExemplar = { opened = it },
        )

        compose.onNodeWithTag("location_batch_item_e2").performClick()
        compose.onNodeWithText("Porsche 911").performClick()
        compose.waitForIdle()

        assertThat(toggled).containsExactly("e2", "e1").inOrder()
        assertThat(opened).isNull()
    }

    @Test
    public fun barraInferiorMostraContagemEConfirmaMovimentacao() {
        var moveClicks = 0
        setContent(
            state = baseState(
                selectionMode = true,
                selected = mapOf(
                    "e1" to SelectedItem("e1", "loc1", 0L),
                    "e2" to SelectedItem("e2", "loc1", 0L),
                ),
            ),
            actions = BatchActions(onMoveClick = { moveClicks++ }),
        )

        compose.onNodeWithText("2 exemplares selecionados").assertIsDisplayed()
        compose.onNodeWithText("Mover 2 exemplares").assertIsEnabled().performClick()
        assertThat(moveClicks).isEqualTo(1)
    }

    @Test
    public fun barraInferiorDesabilitaBotaoSemSelecao() {
        setContent(state = baseState(selectionMode = true))

        compose.onNodeWithText("0 exemplares selecionados").assertIsDisplayed()
        compose.onNodeWithText("Mover 0 exemplares").assertIsNotEnabled()
    }

    @Test
    public fun pesquisaMostraAcaoSoDosResultadosEOcultaSelecionarTodos() {
        var results = 0
        var clearResults = 0
        var all = 0
        var state by mutableStateOf(
            baseState(
                selectionMode = true,
                query = "por",
                visible = listOf(items.first()),
                selected = mapOf("e3" to SelectedItem("e3", "loc2", 0L)),
            ),
        )
        val actions = BatchActions(
            onSelectResults = { results++ },
            onClearResults = { clearResults++ },
            onSelectAllClick = { all++ },
        )
        compose.setContent {
            DiecastTheme {
                LocationContentsContent(
                    state = state,
                    onBack = {},
                    onOpenExemplar = {},
                    actions = actions,
                )
            }
        }

        // Sob pesquisa o escopo é só o resultado visível; «Selecionar todos» global some.
        compose.onNodeWithText("Selecionar resultados (1)").assertIsDisplayed().performClick()
        compose.onNodeWithText("Selecionar todos (3)").assertDoesNotExist()
        compose.onNodeWithText("Desmarcar todos").assertDoesNotExist()
        compose.waitForIdle()
        assertThat(results).isEqualTo(1)

        compose.runOnUiThread {
            state = state.copy(
                selected = mapOf(
                    "e1" to SelectedItem("e1", "loc1", 0L),
                    "e3" to SelectedItem("e3", "loc2", 0L),
                ),
            )
        }
        compose.waitForIdle()

        // Todos os resultados visíveis marcados: a ação vira «Desmarcar resultados»,
        // mesmo com itens fora do filtro ainda desmarcados.
        compose.onNodeWithText("Selecionar resultados (1)").assertDoesNotExist()
        compose.onNodeWithText("Selecionar todos (3)").assertDoesNotExist()
        compose.onNodeWithText("Desmarcar resultados (1)").assertIsDisplayed().performClick()
        compose.waitForIdle()
        assertThat(clearResults).isEqualTo(1)
        assertThat(all).isEqualTo(0)
    }

    @Test
    public fun semResultadoMantemSelecaoEBotaoPrincipal() {
        setContent(
            state = baseState(
                selectionMode = true,
                query = "zzz",
                visible = emptyList(),
                selected = mapOf("e1" to SelectedItem("e1", "loc1", 0L)),
            ),
        )

        compose.onNodeWithText("Nenhum exemplar encontrado").assertIsDisplayed()
        compose.onNodeWithText("Selecionar resultados (0)").assertDoesNotExist()
        compose.onNodeWithText("Selecionar resultados (1)").assertDoesNotExist()
        compose.onNodeWithText("Selecionar todos (3)").assertDoesNotExist()
        compose.onNodeWithText("Desmarcar resultados (1)").assertDoesNotExist()
        compose.onNodeWithText("Desmarcar resultados (0)").assertDoesNotExist()
        compose.onNodeWithText("1 exemplar selecionado").assertIsDisplayed()
        compose.onNodeWithText("Mover 1 exemplar").assertIsEnabled()
    }

    @Test
    public fun dialogoDeSelecionarTodosComPesquisaMostraItensFora() {
        var confirmed = 0
        setContent(
            state = baseState(
                selectionMode = true,
                query = "por",
                visible = listOf(items.first()),
                confirmSelectAll = true,
            ),
            actions = BatchActions(onConfirmSelectAll = { confirmed++ }),
        )

        compose.onNodeWithText("Inclui 2 exemplares fora da pesquisa. Deseja selecionar todos os 3 exemplares da localização?")
            .assertIsDisplayed()
        compose.onNodeWithText("Selecionar todos").performClick()
        compose.waitForIdle()
        assertThat(confirmed).isEqualTo(1)
    }

    @Test
    public fun destinoExigeEscolhaEAvisaMesmaOrigemComAcaoDesmarcar() {
        var continued = 0
        var unselect = 0
        setContent(
            state = baseState(
                selectionMode = true,
                step = BatchStep.DESTINATION,
                selected = mapOf("e1" to SelectedItem("e1", "loc1", 0L)),
                validation = BatchValidation.DESTINATION_REQUIRED,
            ),
            actions = BatchActions(onContinueToConfirm = { continued++ }),
        )

        compose.onNodeWithText("Escolha o destino antes de continuar.").assertIsDisplayed()
        compose.onNodeWithText("Continuar").performClick()
        compose.waitForIdle()
        assertThat(continued).isEqualTo(1)
    }

    @Test
    public fun destinoComMesmaOrigemMostraAcaoObrigatoria() {
        var unselect = 0
        setContent(
            state = baseState(
                selectionMode = true,
                step = BatchStep.DESTINATION,
                selected = mapOf("e1" to SelectedItem("e1", "loc1", 0L)),
                destinationChosen = true,
                destinationId = "loc1",
                validation = BatchValidation.SAME_ORIGIN,
                atDestination = 1,
            ),
            actions = BatchActions(onUnselectAtDestination = { unselect++ }),
        )

        compose.onNodeWithText(
            "1 exemplar selecionado já está nesta localização. Desmarque-o ou escolha outro destino.",
        ).assertIsDisplayed()
        compose.onNodeWithText("Desmarcar exemplares já no destino").performClick()
        compose.waitForIdle()
        assertThat(unselect).isEqualTo(1)
    }

    @Test
    public fun confirmacaoDeOrigemUnicaMostraResumoEConfirma() {
        var confirmed = 0
        setContent(
            state = baseState(
                selectionMode = true,
                step = BatchStep.CONFIRMING,
                selected = mapOf("e1" to SelectedItem("e1", "loc1", 0L)),
                destinationChosen = true,
                destinationId = "loc2",
                note = "Reorganização da coleção",
                origins = listOf(BatchOrigin("loc1", "Caixa 01", 1)),
            ),
            actions = BatchActions(onConfirm = { confirmed++ }),
        )

        compose.onNodeWithText("Origem: Caixa 01").assertIsDisplayed()
        compose.onNodeWithText("Destino: Estante / Prateleira 1").assertIsDisplayed()
        compose.onNodeWithText("Exemplares selecionados: 1").assertIsDisplayed()
        compose.onNodeWithText("Observação: Reorganização da coleção").assertIsDisplayed()
        compose.onNodeWithTag("location_batch_confirm").assertIsEnabled().performClick()
        compose.waitForIdle()
        assertThat(confirmed).isEqualTo(1)
    }

    @Test
    public fun confirmacaoComMultiplasOrigensAgrupaCadaOrigem() {
        setContent(
            state = baseState(
                selectionMode = true,
                step = BatchStep.CONFIRMING,
                selected = mapOf(
                    "e1" to SelectedItem("e1", "loc1", 0L),
                    "e2" to SelectedItem("e2", "loc1", 0L),
                    "e3" to SelectedItem("e3", "loc2", 0L),
                ),
                destinationChosen = true,
                destinationId = null,
                origins = listOf(
                    BatchOrigin("loc1", "Caixa 01", 2),
                    BatchOrigin("loc2", "Estante / Prateleira 1", 1),
                ),
            ),
        )

        compose.onNodeWithText("Origens:").assertIsDisplayed()
        compose.onNodeWithText("Caixa 01: 2 exemplares").assertIsDisplayed()
        compose.onNodeWithText("Estante / Prateleira 1: 1 exemplar").assertIsDisplayed()
        compose.onNodeWithText("Localizações de origem: 2").assertIsDisplayed()
        compose.onNodeWithText("Destino: Sem localização").assertIsDisplayed()
    }

    @Test
    public fun confirmacaoEmAndamentoBloqueiaNovoToque() {
        setContent(
            state = baseState(
                selectionMode = true,
                step = BatchStep.CONFIRMING,
                selected = mapOf("e1" to SelectedItem("e1", "loc1", 0L)),
                destinationChosen = true,
                destinationId = "loc2",
                executing = true,
                origins = listOf(BatchOrigin("loc1", "Caixa 01", 1)),
            ),
        )

        compose.onNodeWithText("Movendo exemplares…").assertIsDisplayed()
        compose.onNodeWithTag("location_batch_confirm").assertIsNotEnabled()
    }

    @Test
    public fun voltarNoModoComSelecaoPedeDescarte() {
        var cancelled = 0
        setContent(
            state = baseState(
                selectionMode = true,
                selected = mapOf("e1" to SelectedItem("e1", "loc1", 0L)),
            ),
            actions = BatchActions(onCancelMode = { cancelled++ }),
        )

        compose.onNodeWithContentDescription("Cancelar").performClick()
        compose.onNodeWithText("Descartar seleção?").assertIsDisplayed()
        compose.onNodeWithText("Descartar").performClick()
        compose.waitForIdle()

        assertThat(cancelled).isEqualTo(1)
    }

    @Test
    public fun voltaSemSelecaoEncerraModoSemPedirDescarte() {
        var cancelled = 0
        setContent(
            state = baseState(selectionMode = true),
            actions = BatchActions(onCancelMode = { cancelled++ }),
        )

        compose.onNodeWithContentDescription("Cancelar").performClick()
        compose.waitForIdle()

        assertThat(cancelled).isEqualTo(1)
        compose.onNodeWithText("Descartar seleção?").assertDoesNotExist()
    }

    @Test
    public fun origemEEstadoVemDoServidorDeTextos() {
        // Garante que os textos novos existem e são usados no modo de seleção.
        setContent(state = baseState(selectionMode = true))
        compose.onNodeWithText("Selecionar exemplares").assertIsDisplayed()
        compose.onNodeWithText("Selecionar todos (3)").assertIsDisplayed()
    }

    @Test
    public fun destinoComNomesSemelhantesUsaCaminhoHierarquico() {
        var escolhido: String? = "unset"
        setContent(
            state = baseState(
                selectionMode = true,
                step = BatchStep.DESTINATION,
                selected = mapOf("e1" to SelectedItem("e1", "locRaiz", 0L)),
                destinationChosen = false,
                destinationOptions = listOf(
                    LocationOption("locA", "Estante A / Caixa 01"),
                    LocationOption("locB", "Estante B / Caixa 01"),
                ),
                locationLabels = mapOf(
                    "locA" to "Estante A / Caixa 01",
                    "locB" to "Estante B / Caixa 01",
                ),
            ),
            actions = BatchActions(onDestinationSelected = { escolhido = it }),
        )

        compose.onNodeWithTag("location_batch_destination").performClick()
        compose.waitForIdle()
        // O caminho hierárquico desambigua os dois destinos com o mesmo nome.
        compose.onNodeWithText("Estante A / Caixa 01").assertIsDisplayed()
        compose.onNodeWithText("Estante B / Caixa 01").assertIsDisplayed().performClick()
        compose.waitForIdle()

        assertThat(escolhido).isEqualTo("locB")
    }

    @Test
    public fun sublocalizacoesVaziasMostramSoOsExemplaresQueExistemEAceitamDestino() {
        var escolhido: String? = "unset"
        var step by mutableStateOf(BatchStep.SELECTING)
        val daRaiz = item("e1", "Porsche 911", "locRaiz")
        val labels = mapOf(
            "locRaiz" to "Estante A",
            "locVazia" to "Estante A / Gaveta Vazia",
            "locOutra" to "Estante B",
        )
        val opcoes = listOf(
            LocationOption("locRaiz", "Estante A"),
            LocationOption("locVazia", "Estante A / Gaveta Vazia"),
            LocationOption("locOutra", "Estante B"),
        )
        compose.setContent {
            DiecastTheme {
                LocationContentsContent(
                    state = baseState(
                        selectionMode = true,
                        step = step,
                        all = listOf(daRaiz),
                        visible = listOf(daRaiz),
                        selected = mapOf("e1" to SelectedItem("e1", "locRaiz", 0L)),
                        locationLabels = labels,
                        destinationOptions = opcoes,
                    ),
                    onBack = {},
                    onOpenExemplar = {},
                    actions = BatchActions(onDestinationSelected = { escolhido = it }),
                )
            }
        }

        // Só o exemplar que existe é listado e contado; a sublocalização vazia não cria linha.
        compose.onNodeWithText("1 exemplar · Inclui as sublocalizações").assertIsDisplayed()
        compose.onNodeWithText("Desmarcar todos").assertIsDisplayed()
        compose.onNodeWithTag("location_batch_item_e1").assertIsDisplayed()

        compose.runOnUiThread { step = BatchStep.DESTINATION }
        compose.waitForIdle()
        compose.onNodeWithTag("location_batch_destination").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Estante A / Gaveta Vazia").assertIsDisplayed().performClick()
        compose.waitForIdle()

        assertThat(escolhido).isEqualTo("locVazia")
    }

    @Test
    public fun rotacaoDuranteSelecaoEProcessamentoMantemEstadoEBotoes() {
        var janela by mutableStateOf(Janela("retrato compacta", 360.dp, 800.dp))
        var state by mutableStateOf(
            baseState(
                selectionMode = true,
                selected = mapOf(
                    "e1" to SelectedItem("e1", "loc1", 0L),
                    "e2" to SelectedItem("e2", "loc1", 0L),
                ),
            ),
        )
        compose.setContent {
            DiecastTheme {
                WindowSizeFrame(width = janela.width, height = janela.height, fontScale = janela.fontScale) {
                    LocationContentsContent(
                        state = state,
                        onBack = {},
                        onOpenExemplar = {},
                        actions = BatchActions(),
                    )
                }
            }
        }

        // Rotação (retrato → paisagem) no meio da seleção: contagem e ação continuam iguais.
        compose.onNodeWithText("2 exemplares selecionados").assertIsDisplayed()
        compose.runOnUiThread { janela = Janela("paisagem compacta", 640.dp, 360.dp) }
        compose.waitForIdle()
        compose.onNodeWithText("2 exemplares selecionados").assertExists()
        compose.onNodeWithTag("location_batch_bottom_bar").assertIsDisplayed()
        compose.onNodeWithTag("location_batch_move_button").assertIsDisplayed().assertIsEnabled()

        // Rotação durante o processamento (executando): o diálogo de confirmação continua
        // visível e o botão fica desabilitado, sem segundo envio.
        compose.runOnUiThread {
            state = baseState(
                selectionMode = true,
                step = BatchStep.CONFIRMING,
                selected = mapOf(
                    "e1" to SelectedItem("e1", "loc1", 0L),
                    "e2" to SelectedItem("e2", "loc1", 0L),
                ),
                destinationChosen = true,
                destinationId = "loc2",
                executing = true,
                origins = listOf(BatchOrigin("loc1", "Caixa 01", 2)),
            )
        }
        compose.waitForIdle()
        compose.onNodeWithText("Movendo exemplares…").performScrollTo().assertIsDisplayed()
        compose.onNodeWithTag("location_batch_confirm").assertIsNotEnabled()
        compose.runOnUiThread { janela = Janela("retrato compacta", 360.dp, 800.dp) }
        compose.waitForIdle()
        compose.onNodeWithText("Movendo exemplares…").performScrollTo().assertIsDisplayed()
        compose.onNodeWithTag("location_batch_confirm").assertIsNotEnabled()
    }

    private data class Janela(
        val nome: String,
        val width: Dp,
        val height: Dp = 800.dp,
        val fontScale: Float = 1f,
    )

    @Test
    public fun classesDeJanelaMantemColunasEBarraFixaNoModoDeSelecao() {
        val quatro = listOf(
            item("e1", "Porsche 911", "loc1"),
            item("e2", "Twin Mill", "loc1"),
            item("e3", "Deora", "loc1"),
            item("e4", "Camaro", "loc1"),
        )
        var janela by mutableStateOf(Janela("compacta 360 dp", 360.dp))
        val state = baseState(selectionMode = true, all = quatro, visible = quatro)
        compose.setContent {
            DiecastTheme {
                WindowSizeFrame(width = janela.width, height = janela.height, fontScale = janela.fontScale) {
                    LocationContentsContent(
                        state = state,
                        onBack = {},
                        onOpenExemplar = {},
                        actions = BatchActions(),
                    )
                }
            }
        }

        listOf(
            Janela("compacta 360 dp", 360.dp) to 1,
            Janela("média 700 dp", 700.dp) to 2,
            Janela("expandida 1.000 dp", 1000.dp) to 3,
            Janela("paisagem compacta 640 × 360 dp", 640.dp, height = 360.dp) to 2,
        ).forEach { (alvo, colunas) ->
            compose.runOnUiThread { janela = alvo }
            compose.waitForIdle()
            val topos = listOf("e1", "e2", "e3", "e4").mapNotNull { id ->
                compose.onAllNodes(hasTestTag("location_batch_item_$id"))
                    .fetchSemanticsNodes()
                    .firstOrNull()
                    ?.boundsInRoot
                    ?.top
            }
            assertWithMessage("${alvo.nome}: itens visíveis").that(topos).isNotEmpty()
            val primeiraLinha = topos.count { kotlin.math.abs(it - topos.first()) <= 2f }
            assertWithMessage("${alvo.nome}: colunas").that(primeiraLinha).isEqualTo(colunas)

            compose.onNodeWithTag("location_contents_grid")
                .performScrollToNode(hasTestTag("location_batch_item_e4"))
            // Rola até o fim: em paisagem compacta o item entra parcial no viewport.
            compose.onNodeWithTag("location_contents_grid")
                .performSemanticsAction(SemanticsActions.ScrollBy) { it(0f, 10_000f) }
            compose.waitForIdle()
            val ultimo = compose.onNodeWithTag("location_batch_item_e4")
                .assertIsDisplayed()
                .getUnclippedBoundsInRoot()
            val barra = compose.onNodeWithTag("location_batch_bottom_bar").getUnclippedBoundsInRoot()
            assertTrue(
                "${alvo.nome}: último item (fim ${ultimo.bottom}) atrás da barra (início ${barra.top})",
                ultimo.bottom.value <= barra.top.value + 1f,
            )
            // Em janelas simuladas maiores que a tela, o frame fica centrado e a borda
            // esquerda pode cair fora do viewport; conferir os limites dentro da barra.
            val botao = compose.onNodeWithTag("location_batch_move_button")
                .assertExists()
                .getUnclippedBoundsInRoot()
            assertWithMessage("${alvo.nome}: botão fora da barra")
                .that(
                    botao.left.value >= barra.left.value - 1f &&
                        botao.right.value <= barra.right.value + 1f,
                )
                .isTrue()
            assertWithMessage("${alvo.nome}: altura do botão")
                .that(botao.height.value >= 48f)
                .isTrue()
        }
    }

    @Test
    public fun rolagemAlcancaOUltimoItemSemCobrirABarraFixa() {
        val trinta = (0 until 30).map { item("e$it", "Modelo $it", "loc1") }
        setContent(state = baseState(selectionMode = true, all = trinta, visible = trinta))

        compose.onNodeWithTag("location_contents_grid")
            .performScrollToNode(hasTestTag("location_batch_item_e29"))
        compose.waitForIdle()

        val ultimo = compose.onNodeWithTag("location_batch_item_e29")
            .assertIsDisplayed()
            .getUnclippedBoundsInRoot()
        val barra = compose.onNodeWithTag("location_batch_bottom_bar").getUnclippedBoundsInRoot()
        assertTrue(
            "último item (fim ${ultimo.bottom}) atrás da barra (início ${barra.top})",
            ultimo.bottom.value <= barra.top.value + 1f,
        )
    }

    @Test
    public fun temaEscuroMantemSelecaoEConfirmacaoAcessiveis() {
        var state by mutableStateOf(
            baseState(
                selectionMode = true,
                selected = mapOf("e1" to SelectedItem("e1", "loc1", 0L)),
            ),
        )
        compose.setContent {
            DiecastTheme(mode = ThemeMode.DARK) {
                LocationContentsContent(
                    state = state,
                    onBack = {},
                    onOpenExemplar = {},
                    actions = BatchActions(),
                )
            }
        }

        compose.onNodeWithTag("location_batch_item_e1").assert(
            SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "Selecionado"),
        )
        compose.onNodeWithText("1 exemplar selecionado").assertIsDisplayed()

        compose.runOnUiThread {
            state = state.copy(
                step = BatchStep.CONFIRMING,
                destinationChosen = true,
                destinationId = "loc2",
                origins = listOf(BatchOrigin("loc1", "Caixa 01", 1)),
            )
        }
        compose.waitForIdle()
        compose.onNodeWithTag("location_batch_confirm").assertIsDisplayed().assertIsEnabled()
        compose.onNodeWithText("Exemplares selecionados: 1").assertIsDisplayed()
    }

    @Test
    public fun fonteDuzentosPorCentoNaoTruncaContagemAcoesELinhaEResumo() {
        val longo = item(
            "e1",
            "Fabricante Muito Comprido · Modelo Com Nome Muito Comprido Para Teste",
            "loc1",
        )
        var state by mutableStateOf(
            baseState(
                selectionMode = true,
                all = listOf(longo),
                visible = listOf(longo),
                selected = mapOf("e1" to SelectedItem("e1", "loc1", 0L)),
            ),
        )
        compose.setContent {
            DiecastTheme {
                WindowSizeFrame(width = 360.dp, height = 800.dp, fontScale = 2f) {
                    LocationContentsContent(
                        state = state,
                        onBack = {},
                        onOpenExemplar = {},
                        actions = BatchActions(),
                    )
                }
            }
        }

        val frame = compose.onNodeWithTag(WindowSizeFrameTags.FRAME).getUnclippedBoundsInRoot()
        compose.onNodeWithText("1 exemplar selecionado").assertIsDisplayed()
        val botao = compose.onNodeWithTag("location_batch_move_button")
            .assertIsDisplayed()
            .getUnclippedBoundsInRoot()
        assertTrue(
            "botão passa da janela: ${botao.right} > ${frame.right}",
            botao.right.value <= frame.right.value + 1f,
        )
        val linha = compose.onNodeWithTag("location_batch_item_e1")
            .assertIsDisplayed()
            .getUnclippedBoundsInRoot()
        assertTrue(
            "linha passa da janela: ${linha.right} > ${frame.right}",
            linha.right.value <= frame.right.value + 1f,
        )
        val titulo = compose.onNodeWithText(longo.title)
            .assertIsDisplayed()
            .getUnclippedBoundsInRoot()
        assertTrue(
            "título passa da janela: ${titulo.right} > ${frame.right}",
            titulo.right.value <= frame.right.value + 1f,
        )
        assertTrue(
            "título não quebrou em linhas: altura ${titulo.height}",
            titulo.height.value > 60f,
        )

        compose.runOnUiThread {
            state = state.copy(
                step = BatchStep.CONFIRMING,
                destinationChosen = true,
                destinationId = "loc2",
                origins = listOf(BatchOrigin("loc1", "Caixa 01", 1)),
                note = "Observação longa para conferir a quebra de linha no resumo do diálogo de confirmação.",
            )
        }
        compose.waitForIdle()
        compose.onNodeWithTag("location_batch_confirm").assertIsDisplayed().assertIsEnabled()
        compose.onNodeWithText("Cancelar").assertIsDisplayed()
        compose.onNodeWithText("Exemplares selecionados: 1")
            .performScrollTo()
            .assertIsDisplayed()
    }

    @Test
    public fun linhaContagemEBotaoExpoemSemanticaEAlvosMinimos() {
        setContent(
            state = baseState(
                selectionMode = true,
                selected = mapOf("e1" to SelectedItem("e1", "loc1", 0L)),
            ),
        )

        val linha = compose.onNodeWithTag("location_batch_item_e1")
        linha.assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Checkbox))
        linha.assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "Selecionado"))
        compose.onNodeWithTag("location_batch_item_e2").assert(
            SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "Não selecionado"),
        )
        compose.onNodeWithText("1 exemplar selecionado").assert(
            SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Polite),
        )

        val alturaLinha = linha.getUnclippedBoundsInRoot().height.value
        val botao = compose.onNodeWithTag("location_batch_move_button").assertIsEnabled()
        botao.assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button))
        val alturaBotao = botao.getUnclippedBoundsInRoot().height.value
        assertTrue("linha com altura $alturaLinha dp (< 48)", alturaLinha >= 48f)
        assertTrue("botão com altura $alturaBotao dp (< 48)", alturaBotao >= 48f)
    }

    @Test
    public fun volumeDeCemQuinhentosEMilMantemContagemERolagem() {
        var state by mutableStateOf(baseState(selectionMode = true))
        compose.setContent {
            DiecastTheme {
                LocationContentsContent(
                    state = state,
                    onBack = {},
                    onOpenExemplar = {},
                    actions = BatchActions(),
                )
            }
        }

        listOf(100, 500, 1000).forEach { total ->
            val itens = (0 until total).map { item("v$it", "Modelo $it", "loc1") }
            val selecionados = itens.associate {
                it.exemplarId to SelectedItem(it.exemplarId, "loc1", 0L)
            }
            compose.runOnUiThread {
                state = baseState(
                    selectionMode = true,
                    all = itens,
                    visible = itens,
                    selected = selecionados,
                    origins = listOf(BatchOrigin("loc1", "Caixa 01", total)),
                )
            }
            compose.waitForIdle()
            compose.onNodeWithText("$total exemplares selecionados").assertIsDisplayed()
            compose.onNodeWithText("Mover $total exemplares").assertIsDisplayed()
            compose.onNodeWithTag("location_contents_grid")
                .performScrollToNode(hasTestTag("location_batch_item_v${total - 1}"))
            compose.waitForIdle()
            compose.onNodeWithTag("location_batch_item_v${total - 1}").assertIsDisplayed()
        }
    }

    private fun item(
        id: String,
        title: String,
        locationId: String?,
    ): InventoryItem = InventoryItem(
        exemplarId = id,
        variantId = "v-$id",
        title = title,
        internalCode = "HW-$id",
        condition = Condition.LOOSE,
        locationName = locationId,
        locationId = locationId,
        rowVersion = 0L,
    )
}
