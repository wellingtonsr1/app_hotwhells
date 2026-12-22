package br.com.diecastcollector.feature.transfer

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.dp
import br.com.diecastcollector.domain.backup.BackupCheckStatus
import br.com.diecastcollector.domain.backup.BackupFailure
import br.com.diecastcollector.domain.backup.BackupSummary
import br.com.diecastcollector.domain.backup.BackupValidation
import br.com.diecastcollector.domain.backup.BackupValidationItem
import br.com.diecastcollector.testing.WindowSizeFrame
import br.com.diecastcollector.domain.backup.RestoreMode
import br.com.diecastcollector.domain.backup.RestoreReport
import br.com.diecastcollector.domain.backup.ValidatedBackup
import br.com.diecastcollector.ui.theme.DiecastTheme
import java.io.File
import java.time.Instant
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/**
 * Tela de backup (T120): o resumo aparece **antes** da substituição, e a restauração só
 * acontece no segundo toque — nunca ao escolher o arquivo.
 */
class BackupScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val summary = BackupSummary(
        createdAt = Instant.parse("2026-11-19T12:00:00Z"),
        schemaVersion = 2,
        appVersion = "0.1.0 (1)",
        device = "samsung SM-A546E",
        counts = mapOf("exemplar" to 3, "photo" to 2),
        imageCount = 2,
        totalBytes = 2_500_000,
    )

    private val report = RestoreReport(
        mode = RestoreMode.MERGE,
        restoredAt = Instant.parse("2026-11-19T12:00:00Z"),
        backupSchemaVersion = 2,
        appSchemaVersion = 2,
        beforeCounts = mapOf("exemplar" to 1),
        afterCounts = mapOf("exemplar" to 3, "photo" to 2),
        restoredPhotos = 2,
        warningCount = 0,
        resultState = "OK",
        preserved = true,
    )

    @Test
    fun mostraResumoEExigeConfirmacao() {
        var confirmed = false
        composeRule.setContent {
            DiecastTheme {
                BackupContent(
                    state = BackupViewModel.State(
                        pending = ValidatedBackup(File("backup.zip"), summary, emptyList()),
                    ),
                    onBack = {},
                    onCreate = {},
                    onPick = {},
                    onConfirmRestore = { confirmed = true },
                    onConfirmMerge = {},
                    onDismissPending = {},
                    onDismissMessage = {},
                    onRestart = {},
                )
            }
        }

        composeRule.onNodeWithText("Como aplicar este backup?").assertIsDisplayed()
        composeRule.onNodeWithText("Criado em", substring = true).assertIsDisplayed()
        composeRule.onNodeWithText("Aparelho de origem: samsung SM-A546E").assertIsDisplayed()
        composeRule.onNodeWithText("3 exemplares · 2 fotos").assertIsDisplayed()
        composeRule.onNodeWithText("Tamanho: 2,4 MB").assertIsDisplayed()
        assertTrue(!confirmed)

        composeRule.onNodeWithText("Substituir").performClick()
        assertTrue(confirmed)
    }

    @Test
    fun mesclagemSoOfereceReiniciarApp() {
        var restarted = false
        composeRule.setContent {
            DiecastTheme {
                BackupContent(
                    state = BackupViewModel.State(merged = report),
                    onBack = {},
                    onCreate = {},
                    onPick = {},
                    onConfirmRestore = {},
                    onConfirmMerge = {},
                    onDismissPending = {},
                    onDismissMessage = {},
                    onRestart = { restarted = true },
                )
            }
        }

        composeRule.onNodeWithText("Os dados mesclados aparecem depois de reiniciar o aplicativo.")
            .assertIsDisplayed()
        assertTrue(
            "A mesclagem não pode oferecer caminho para continuar na sessão",
            composeRule.onAllNodesWithText("Fechar").fetchSemanticsNodes().isEmpty(),
        )
        composeRule.onNodeWithText("Reabrir o app").performClick()
        assertTrue(restarted)
    }

    @Test
    fun explicaPacoteCorrompido() {
        composeRule.setContent {
            DiecastTheme {
                BackupContent(
                    state = BackupViewModel.State(
                        failure = BackupFailure.CHECKSUM_MISMATCH,
                        failureDetail = "O arquivo images/e1/front.jpg está corrompido.",
                    ),
                    onBack = {},
                    onCreate = {},
                    onPick = {},
                    onConfirmRestore = {},
                    onConfirmMerge = {},
                    onDismissPending = {},
                    onDismissMessage = {},
                    onRestart = {},
                )
            }
        }

        composeRule.onNodeWithText("Não foi possível concluir").assertIsDisplayed()
        composeRule
            .onNodeWithText("Um arquivo do pacote está corrompido (hash diferente do manifesto).")
            .assertIsDisplayed()
    }

    @Test
    fun mostraTabelaDeValidacaoEBackupValidado() {
        val created = summary.copy(
            validation = BackupValidation(
                items = listOf(
                    BackupValidationItem("FORMAT", BackupCheckStatus.OK),
                    BackupValidationItem("SCHEMA", BackupCheckStatus.OK),
                    BackupValidationItem("STRUCTURE", BackupCheckStatus.OK),
                    BackupValidationItem("DATABASE", BackupCheckStatus.OK),
                    BackupValidationItem("FOREIGN_KEYS", BackupCheckStatus.OK),
                    BackupValidationItem("COUNTS", BackupCheckStatus.OK),
                    BackupValidationItem("PHOTOS", BackupCheckStatus.WARN),
                ),
                warningCount = 1,
            ),
        )
        render(BackupViewModel.State(created = created))

        composeRule.onNodeWithText("Backup criado").assertIsDisplayed()
        composeRule.onNodeWithText("Backup validado").assertIsDisplayed()
        composeRule.onNodeWithText("6 de 7").assertIsDisplayed()
        assertTrue(
            "As verificações ficam recolhidas até expandir",
            composeRule.onAllNodesWithText("Integridade do banco").fetchSemanticsNodes().isEmpty(),
        )

        composeRule.onNodeWithText("Ver verificações").performClick()
        composeRule.onNodeWithText("Formato").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Esquema").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Integridade do banco").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Chaves estrangeiras").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Contagem de registros").performScrollTo().assertIsDisplayed()
        assertTrue(
            "Fotografias aparece no resumo e na verificação",
            composeRule.onAllNodesWithText("Fotografias").fetchSemanticsNodes().size == 2,
        )
        assertTrue(
            "Seis verificações devem aparecer como OK",
            composeRule.onAllNodesWithText("OK").fetchSemanticsNodes().size == 6,
        )
        assertTrue(
            "Uma verificação deve aparecer como Aviso",
            composeRule.onAllNodesWithText("Aviso").fetchSemanticsNodes().size == 1,
        )
    }

    @Test
    fun validacaoComFalhaNaoMostraBackupValidado() {
        val created = summary.copy(
            validation = BackupValidation(
                items = listOf(
                    BackupValidationItem("FORMAT", BackupCheckStatus.OK),
                    BackupValidationItem("COUNTS", BackupCheckStatus.FAIL),
                ),
            ),
        )
        render(BackupViewModel.State(created = created))

        composeRule.onNodeWithText("Falha na validação").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("1 de 2").assertIsDisplayed()
        assertTrue(
            composeRule.onAllNodesWithText("Backup validado").fetchSemanticsNodes().isEmpty(),
        )
        composeRule.onNodeWithText("Ver verificações").performClick()
        composeRule.onNodeWithText("Contagem de registros").performScrollTo().assertIsDisplayed()
        assertTrue(
            composeRule.onAllNodesWithText("Falha").fetchSemanticsNodes().isNotEmpty(),
        )
    }

    @Test
    fun relatorioDeSubstituicaoMostraModoVersoesETabelaAntesDepois() {
        render(
            BackupViewModel.State(
                restored = report.copy(
                    mode = RestoreMode.REPLACE,
                    beforeCounts = mapOf("exemplar" to 1),
                    afterCounts = mapOf("exemplar" to 3, "photo" to 2),
                    restoredPhotos = 2,
                    warningCount = 0,
                ),
            ),
        )

        composeRule.onNodeWithText("Restauração concluída").assertIsDisplayed()
        composeRule.onNodeWithText("Modo").assertIsDisplayed()
        composeRule.onNodeWithText("Substituição").assertIsDisplayed()
        composeRule.onNodeWithText("Resumo da restauração").assertIsDisplayed()
        composeRule.onNodeWithText("Exemplares").assertIsDisplayed()
        composeRule.onNodeWithText("Fotografias restauradas").assertIsDisplayed()
        composeRule.onNodeWithText("Variantes").assertIsDisplayed()
        composeRule.onNodeWithText("Aquisições").assertIsDisplayed()
        composeRule.onNodeWithText("Detalhes da restauração").assertIsDisplayed()
        composeRule.onNodeWithText("Reabrir o app").assertIsDisplayed()
        assertTrue(
            "Substituição não pode ser rotulada como inclusão",
            composeRule.onAllNodesWithText("Inclusão").fetchSemanticsNodes().isEmpty(),
        )

        composeRule.onNodeWithText("Detalhes da restauração").performClick()
        composeRule.onNodeWithText("Versão do backup: 2").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Versão do esquema: 2").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Entidade").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Fotografias").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun relatorioDeMesclagemUsaRotuloDeInclusao() {
        render(BackupViewModel.State(merged = report))

        composeRule.onNodeWithText("Backups mesclados").assertIsDisplayed()
        composeRule.onNodeWithText("Modo").assertIsDisplayed()
        composeRule.onNodeWithText("Inclusão").assertIsDisplayed()
        composeRule.onNodeWithText("Exemplares").assertIsDisplayed()
        assertTrue(
            "Inclusão não pode ser rotulada como substituição",
            composeRule.onAllNodesWithText("Substituição").fetchSemanticsNodes().isEmpty(),
        )
    }

    @Test
    fun restauracaoCanceladaMostraPreservacaoSemSucesso() {
        render(
            BackupViewModel.State(
                restored = report.copy(
                    mode = RestoreMode.REPLACE,
                    resultState = "cancelled",
                    preserved = true,
                ),
            ),
        )

        composeRule.onNodeWithText("Cancelada").assertIsDisplayed()
        composeRule.onNodeWithText("Reabrir o app").assertIsDisplayed()
        composeRule.onNodeWithText("Restauração concluída").assertIsDisplayed()
    }

    @Test
    fun falhaDeRestauracaoPreservadaNaoMostraSucesso() {
        render(
            BackupViewModel.State(
                failure = BackupFailure.WRITE_FAILED,
                failureDetail = "Falha ao gravar a restauração.",
                failurePreserved = true,
            ),
        )

        composeRule.onNodeWithText("Não foi possível concluir").assertIsDisplayed()
        composeRule.onNodeWithText("Os dados anteriores foram preservados.")
            .performScrollTo()
            .assertIsDisplayed()
        assertTrue(
            composeRule.onAllNodesWithText("Restauração concluída").fetchSemanticsNodes().isEmpty(),
        )
    }

    @Test
    fun falhaSemPreservacaoInformaClaramente() {
        render(
            BackupViewModel.State(
                failure = BackupFailure.WRITE_FAILED,
                failurePreserved = false,
            ),
        )

        composeRule.onNodeWithText("Não foi possível preservar os dados anteriores.")
            .performScrollTo()
            .assertIsDisplayed()
    }

    @Test
    fun relatorioDeRestauracaoEm360ComFonte200NaoCortaConteudo() {
        composeRule.setContent {
            DiecastTheme {
                WindowSizeFrame(width = 360.dp, fontScale = 2f) {
                    BackupContent(
                        state = BackupViewModel.State(
                            restored = report.copy(
                                mode = RestoreMode.REPLACE,
                                warningCount = 1,
                                warnings = listOf("HW-0001"),
                            ),
                        ),
                        onBack = {},
                        onCreate = {},
                        onPick = {},
                        onConfirmRestore = {},
                        onConfirmMerge = {},
                        onDismissPending = {},
                        onDismissMessage = {},
                        onRestart = {},
                    )
                }
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithText("Exemplares").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Reabrir o app").assertIsDisplayed()
    }

    @Test
    fun backupAutomaticoMostraPastaEFrequenciaEAlteraOpcoes() {
        var chosenFolder = false
        var interval: Int? = null
        var keep: Int? = null
        composeRule.setContent {
            DiecastTheme {
                BackupContent(
                    state = BackupViewModel.State(),
                    onBack = {},
                    onCreate = {},
                    onPick = {},
                    onConfirmRestore = {},
                    onConfirmMerge = {},
                    onDismissPending = {},
                    onDismissMessage = {},
                    onRestart = {},
                    scheduled = ScheduledBackupConfig(
                        enabled = true,
                        folderUri = "content://tree/backups",
                        folderName = "Backups",
                        intervalDays = 7,
                        keepCopies = 5,
                    ),
                    onChooseScheduledFolder = { chosenFolder = true },
                    onScheduledIntervalChange = { interval = it },
                    onScheduledKeepChange = { keep = it },
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithText("Backup automático").performScrollTo().assertExists()
        composeRule.onNodeWithText("Backups").performScrollTo().assertExists()
        composeRule.onNodeWithText("Frequência").performScrollTo().assertExists()
        composeRule.onNodeWithText("A cada 7 dias").performScrollTo().assertExists()
        composeRule.onNodeWithText("Cópias armazenadas").performScrollTo().assertExists()
        composeRule.onNodeWithText("Últimas 5 cópias").performScrollTo().assertExists()

        composeRule.onNodeWithText("Backups").performScrollTo().performClick()
        assertTrue(chosenFolder)

        composeRule.onNodeWithText("A cada 7 dias").performScrollTo().performClick()
        composeRule.onNodeWithText("A cada 14 dias").performClick()
        assertTrue(interval == 14)

        composeRule.onNodeWithText("Últimas 5 cópias").performScrollTo().performClick()
        composeRule.onNodeWithText("Últimas 10 cópias").performClick()
        assertTrue(keep == 10)
    }

    @Test
    fun ultimasOperacoesMostramEstadosVaziosSemDadosFicticios() {
        render(BackupViewModel.State())

        composeRule.onNodeWithText("Últimas operações").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Nenhum backup registrado.").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Nenhuma restauração registrada.").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun ultimoBackupAbreDetalhesComQualidadeEValidacao() {
        val recent = RecentOperations(
            lastBackup = RecentBackup(
                createdAt = Instant.parse("2026-12-21T22:09:00Z"),
                source = BackupSource.MANUAL,
                fileName = "colecao-backup.zip",
                schemaVersion = 5,
                appVersion = "0.1.0",
                counts = mapOf("exemplar" to 285),
                imageCount = 1296,
                totalBytes = 255_300_000,
                validation = BackupValidation(
                    items = listOf(
                        BackupValidationItem("FORMAT", BackupCheckStatus.OK),
                        BackupValidationItem("COUNTS", BackupCheckStatus.OK),
                    ),
                ),
            ),
            lastRestore = report,
        )
        render(BackupViewModel.State(recent = recent))

        composeRule.onNodeWithText("Último backup").performScrollTo().assertIsDisplayed()
        assertTrue(
            "Os dois cartões devem oferecer acesso aos detalhes",
            composeRule.onAllNodesWithText("Ver detalhes").fetchSemanticsNodes().size == 2,
        )
        composeRule.onNodeWithText("Último backup").performScrollTo().performClick()
        composeRule.onNodeWithText("Detalhes do backup").assertIsDisplayed()
        composeRule.onNodeWithText("Informações gerais").assertIsDisplayed()
        composeRule.onNodeWithText("colecao-backup.zip").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Conteúdo do backup").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Validação").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Informações técnicas").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun ultimaRestauracaoAbreDetalhesComComparacao() {
        val recent = RecentOperations(lastRestore = report)
        render(BackupViewModel.State(recent = recent))

        composeRule.onNodeWithText("Última restauração").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Última restauração").performScrollTo().performClick()
        composeRule.onNodeWithText("Detalhes da restauração").assertIsDisplayed()
        composeRule.onNodeWithText("Versão do backup: 2").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Entidade").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun backupAutomaticoDesligadoPedePasta() {
        render(BackupViewModel.State())

        composeRule.onNodeWithText("Backup automático").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Inativo").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Nenhuma pasta escolhida").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Escolha uma pasta para ativar.").performScrollTo().assertIsDisplayed()
    }

    private fun render(state: BackupViewModel.State) {
        composeRule.setContent {
            DiecastTheme {
                BackupContent(
                    state = state,
                    onBack = {},
                    onCreate = {},
                    onPick = {},
                    onConfirmRestore = {},
                    onConfirmMerge = {},
                    onDismissPending = {},
                    onDismissMessage = {},
                    onRestart = {},
                )
            }
        }
        composeRule.waitForIdle()
    }
}
