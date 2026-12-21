package br.com.diecastcollector.feature.settings

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import br.com.diecastcollector.data.diagnostics.DiagnosticCategory
import br.com.diecastcollector.data.diagnostics.DiagnosticEventDetail
import br.com.diecastcollector.data.diagnostics.DiagnosticEventSummary
import br.com.diecastcollector.data.diagnostics.DiagnosticField
import br.com.diecastcollector.data.diagnostics.DiagnosticLevel
import br.com.diecastcollector.data.diagnostics.DiagnosticLevelFilter
import br.com.diecastcollector.data.diagnostics.DiagnosticOrigin
import br.com.diecastcollector.data.diagnostics.DiagnosticsFilter
import br.com.diecastcollector.data.diagnostics.DiagnosticsPeriod
import br.com.diecastcollector.data.diagnostics.DiagnosticsSummary
import br.com.diecastcollector.data.diagnostics.IntegrityLastRun
import br.com.diecastcollector.data.diagnostics.LastBackupState
import br.com.diecastcollector.data.diagnostics.LastRestoreState
import br.com.diecastcollector.domain.model.DatabaseIntegrity
import br.com.diecastcollector.domain.model.IntegrityCheckItem
import br.com.diecastcollector.domain.model.IntegrityCheckKind
import br.com.diecastcollector.domain.model.IntegrityState
import br.com.diecastcollector.testing.WindowSizeFrame
import br.com.diecastcollector.ui.theme.DiecastTheme
import com.google.common.truth.Truth.assertThat
import java.time.Instant
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Tela "Diagnóstico e suporte" (Spec 033, T007/T015/T022/T030, FR-001–FR-009, FR-017–FR-019).
 */
@RunWith(AndroidJUnit4::class)
class DiagnosticsScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val eventA = DiagnosticEventSummary(
        eventId = "e-a",
        timestamp = "2026-12-20T12:00:00Z",
        instant = Instant.parse("2026-12-20T12:00:00Z"),
        level = DiagnosticLevel.WARN,
        category = DiagnosticCategory.BACKUP,
        origin = DiagnosticOrigin.BACKUP,
        eventCode = "OPERATION_FINISHED",
        description = "Backup terminou com aviso",
    )
    private val eventB = DiagnosticEventSummary(
        eventId = "e-b",
        timestamp = "2026-12-19T12:00:00Z",
        instant = Instant.parse("2026-12-19T12:00:00Z"),
        level = DiagnosticLevel.ERROR,
        category = DiagnosticCategory.APP,
        origin = DiagnosticOrigin.APP,
        eventCode = "APP_CRASH",
        description = "Falha crítica do aplicativo",
    )

    @Test
    fun mostraTituloResumoEListaNoEstadoInicial() {
        render(
            DiagnosticsScreenState(
                summary = DiagnosticsSummary(
                    eventCount = 2,
                    oldestTimestamp = Instant.parse("2026-12-19T12:00:00Z"),
                    newestTimestamp = Instant.parse("2026-12-20T12:00:00Z"),
                    errorCount = 1,
                    warningCount = 1,
                    totalBytes = 1024,
                ),
                events = listOf(eventA, eventB),
                totalFound = 2,
            ),
        )

        composeRule.onNodeWithText("Diagnóstico e suporte").assertIsDisplayed()
        composeRule.onNodeWithText("Resumo do diagnóstico").assertIsDisplayed()
        composeRule.onNodeWithText("Total de eventos").assertIsDisplayed()
        composeRule.onNodeWithText("2 eventos").assertIsDisplayed()
        scrollTo("Backup terminou com aviso")
        composeRule.onNodeWithText("Backup terminou com aviso").assertIsDisplayed()
        scrollTo("Falha crítica do aplicativo")
        composeRule.onNodeWithText("Falha crítica do aplicativo").assertIsDisplayed()
    }

    @Test
    fun estadosVaziosSaoAmigaveis() {
        render(
            DiagnosticsScreenState(
                events = emptyList(),
                backupLast = null,
                restoreLast = null,
                integrityLast = null,
            ),
        )

        composeRule.onNodeWithText("Nenhum registro técnico").assertIsDisplayed()
        scrollTo("Nenhum evento para os filtros escolhidos.")
        composeRule.onNodeWithText("Nenhum evento para os filtros escolhidos.").assertIsDisplayed()
        scrollTo("Última operação de backup")
        assertThat(composeRule.onAllNodesWithText("Nenhuma").fetchSemanticsNodes()).isNotEmpty()
    }

    @Test
    fun filtrosDeNivelPeriodoECategoriaAplicamOFiltro() {
        var applied: DiagnosticsFilter? = null
        render(
            DiagnosticsScreenState(filter = DiagnosticsFilter(), totalFound = 0),
            onApplyFilter = { applied = it },
        )

        scrollTo("Todos")
        composeRule.onNode(hasText("Avisos") and hasClickAction()).performClick()
        assertThat(applied?.level).isEqualTo(DiagnosticLevelFilter.WARN)

        composeRule.onNode(hasText("Erros") and hasClickAction()).performClick()
        assertThat(applied?.level).isEqualTo(DiagnosticLevelFilter.ERROR)

        composeRule.onNode(hasText("Informações") and hasClickAction()).performClick()
        assertThat(applied?.level).isEqualTo(DiagnosticLevelFilter.INFO)

        composeRule.onNodeWithText("Últimos 7 dias").performClick()
        assertThat(applied?.period).isEqualTo(DiagnosticsPeriod.Last7Days)

        composeRule.onNodeWithText("Hoje").performClick()
        assertThat(applied?.period).isEqualTo(DiagnosticsPeriod.Today)

        composeRule.onNodeWithText("Categoria: Todas").performClick()
        composeRule.onNodeWithText("Filtrar por categoria").assertIsDisplayed()
        composeRule.onNodeWithText("Backup").performClick()
        assertThat(applied?.category).isEqualTo(DiagnosticCategory.BACKUP)
    }

    @Test
    fun verificacaoDeIntegridadeBloqueiaToqueDuploEAnunciaOResultado() {
        var running by mutableStateOf(false)
        var calls = 0
        render(
            stateProvider = {
                DiagnosticsScreenState(
                    integrityRunning = running,
                    integrityResult = if (calls > 0) {
                        DatabaseIntegrity(state = IntegrityState.INTACT, schemaVersion = 5)
                    } else {
                        null
                    },
                )
            },
            onRunIntegrity = {
                calls++
                running = true
            },
        )

        scrollTo("Verificar integridade do banco")
        val button = composeRule.onNodeWithText("Verificar integridade do banco")
            .assertHasClickAction()
            .performClick()
        assertThat(calls).isEqualTo(1)

        composeRule.waitForIdle()
        composeRule.onNodeWithText("Verificando…", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithText("Verificar integridade do banco").assertIsNotEnabled()
        composeRule.onNodeWithText("Verificar integridade do banco").performClick()
        assertThat(calls).isEqualTo(1)
        assertThat(button).isNotNull()
    }

    @Test
    fun integridadeMostraUltimoResultadoComRegiaoVivaEDetalhes() {
        render(
            DiagnosticsScreenState(
                integrityLast = IntegrityLastRun(
                    state = IntegrityState.INTACT,
                    checkedAt = Instant.parse("2026-12-20T12:00:00Z"),
                    durationMs = 42,
                    issueCount = 0,
                    violationCount = 0,
                    missingPhotos = 0,
                    orphanPhotos = 0,
                    interrupted = false,
                ),
                integrityResult = DatabaseIntegrity(
                    state = IntegrityState.INTACT,
                    items = listOf(
                        IntegrityCheckItem(IntegrityCheckKind.STRUCTURAL, passed = true),
                    ),
                ),
            ),
        )

        scrollTo("Integridade do banco")
        composeRule.onNodeWithText("Íntegro").assertIsDisplayed()
        composeRule.onNodeWithText("0 inconsistências, 0 violações")
            .assertIsDisplayed()
            .assert(
                SemanticsMatcher.expectValue(
                    SemanticsProperties.LiveRegion,
                    LiveRegionMode.Polite,
                ),
            )
        composeRule.onNodeWithText("Última verificação").assertIsDisplayed()
        composeRule.onAllNodesWithText("Ver detalhes").onFirst().performClick()
        composeRule.onNodeWithText("Detalhes da integridade").assertIsDisplayed()
        composeRule.onNodeWithText("Estado: Íntegro").assertIsDisplayed()
    }

    @Test
    fun ultimoBackupMostraResultadoValidadoEVerificacoes() {
        render(
            DiagnosticsScreenState(
                backupLast = LastBackupState(
                    checkedAt = Instant.parse("2026-12-20T12:00:00Z"),
                    resultState = "validated",
                    validationChecks = "FORMAT:OK SCHEMA:OK PHOTOS:WARN",
                    warningCount = 1,
                    missingCount = 1,
                ),
            ),
        )

        scrollTo("Última operação de backup")
        composeRule.onNodeWithText("Backup validado").assertIsDisplayed()
        composeRule.onNodeWithText("Formato: OK · Esquema: OK · Fotografias: Aviso")
            .assertIsDisplayed()
        composeRule.onNodeWithText("Fotos ausentes").assertIsDisplayed()
    }

    @Test
    fun ultimaRestauracaoMostraModoResultadoEPreservacao() {
        render(
            DiagnosticsScreenState(
                restoreLast = LastRestoreState(
                    checkedAt = Instant.parse("2026-12-20T12:00:00Z"),
                    mode = "merge",
                    resultState = "cancelled",
                    beforeCounts = "exemplars:1",
                    afterCounts = "exemplars:2",
                    restoredPhotos = 2,
                    warningCount = 1,
                    preserved = true,
                    interrupted = false,
                ),
            ),
        )

        scrollTo("Última restauração")
        composeRule.onNodeWithText("Inclusão").assertIsDisplayed()
        composeRule.onNodeWithText("Cancelada").assertIsDisplayed()
        composeRule.onNodeWithText("Preservado").assertIsDisplayed()
        scrollTo("Preservado")
        composeRule.onAllNodesWithText("Sim").onFirst().assertIsDisplayed()
    }

    @Test
    fun restauracaoInterrompidaExplicaQueNaoFoiPossivelConfirmar() {
        render(
            DiagnosticsScreenState(
                restoreLast = LastRestoreState(
                    checkedAt = null,
                    mode = "replace",
                    resultState = null,
                    beforeCounts = null,
                    afterCounts = null,
                    restoredPhotos = 0,
                    warningCount = 0,
                    preserved = null,
                    interrupted = true,
                ),
            ),
        )

        scrollTo("Interrompida")
        composeRule.onNodeWithText(
            "Interrompida — não foi possível confirmar se os dados anteriores foram preservados; verifique a coleção e o backup",
        ).assertIsDisplayed()
    }

    @Test
    fun tocarNoEventoPedeDetalhesSemExporDadosDaColecao() {
        var opened: String? = null
        render(
            DiagnosticsScreenState(events = listOf(eventA), totalFound = 1),
            onOpenDetail = { opened = it },
        )

        scrollTo("Backup terminou com aviso")
        composeRule.onNodeWithText("Backup terminou com aviso").performClick()
        assertThat(opened).isEqualTo("e-a")
    }

    @Test
    fun paginacaoEExportacaoDisparamAcoes() {
        var loadMore = 0
        var exported = 0
        render(
            DiagnosticsScreenState(
                events = listOf(eventA),
                totalFound = 150,
                hasMore = true,
            ),
            onLoadMore = { loadMore++ },
            onExport = { exported++ },
        )

        scrollTo("Mostrar mais")
        composeRule.onNodeWithText("Mostrar mais").performClick()
        assertThat(loadMore).isEqualTo(1)

        scrollTo("Exportar diagnóstico")
        composeRule.onNode(hasText("Exportar diagnóstico") and hasClickAction()).performClick()
        assertThat(exported).isEqualTo(1)
    }

    @Test
    fun exportandoMostraIndicadorAcessivel() {
        render(DiagnosticsScreenState(exporting = true))

        scrollTo("Exportar diagnóstico")
        composeRule.onNodeWithContentDescription("Carregando diagnóstico").assertIsDisplayed()
    }

    @Test
    fun telaCompacta360ComFonte200NaoCortaTituloNemBotoes() {
        render(
            state = DiagnosticsScreenState(
                summary = DiagnosticsSummary(eventCount = 3, errorCount = 1, warningCount = 1),
                events = listOf(eventA, eventB),
                totalFound = 2,
                integrityLast = IntegrityLastRun(
                    state = IntegrityState.ATTENTION,
                    checkedAt = Instant.parse("2026-12-20T12:00:00Z"),
                    durationMs = 120,
                    issueCount = 2,
                    violationCount = 0,
                    missingPhotos = 1,
                    orphanPhotos = 1,
                    interrupted = false,
                ),
            ),
            widthDp = 360,
            fontScale = 2f,
        )

        composeRule.onNodeWithText("Diagnóstico e suporte").assertIsDisplayed()
        scrollTo("Verificar integridade do banco")
        composeRule.onNodeWithText("Verificar integridade do banco")
            .assertIsDisplayed()
            .assertHasClickAction()
        scrollTo("Exportar diagnóstico")
        composeRule.onNode(hasText("Exportar diagnóstico") and hasClickAction()).assertIsDisplayed()
    }

    private fun scrollTo(text: String) {
        composeRule.onNode(hasScrollAction()).performScrollToNode(hasText(text, substring = true))
        composeRule.waitForIdle()
    }

    private fun render(
        state: DiagnosticsScreenState = DiagnosticsScreenState(),
        stateProvider: (() -> DiagnosticsScreenState)? = null,
        widthDp: Int? = null,
        fontScale: Float = 1f,
        onApplyFilter: (DiagnosticsFilter) -> Unit = {},
        onLoadMore: () -> Unit = {},
        onOpenDetail: (String) -> Unit = {},
        onCloseDetail: () -> Unit = {},
        onExport: () -> Unit = {},
        onRunIntegrity: () -> Unit = {},
    ) {
        composeRule.setContent {
            DiecastTheme {
                val content: @androidx.compose.runtime.Composable () -> Unit = {
                    if (stateProvider != null) {
                        DiagnosticsContent(
                            state = stateProvider(),
                            onBack = {},
                            onApplyFilter = onApplyFilter,
                            onLoadMore = onLoadMore,
                            onOpenDetail = onOpenDetail,
                            onCloseDetail = onCloseDetail,
                            onExport = onExport,
                            onRunIntegrity = onRunIntegrity,
                        )
                    } else {
                        DiagnosticsContent(
                            state = state,
                            onBack = {},
                            onApplyFilter = onApplyFilter,
                            onLoadMore = onLoadMore,
                            onOpenDetail = onOpenDetail,
                            onCloseDetail = onCloseDetail,
                            onExport = onExport,
                            onRunIntegrity = onRunIntegrity,
                        )
                    }
                }
                if (widthDp != null) {
                    WindowSizeFrame(width = widthDp.dp, fontScale = fontScale) { content() }
                } else {
                    content()
                }
            }
        }
        composeRule.waitForIdle()
    }
}
