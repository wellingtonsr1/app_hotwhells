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

        composeRule.onNodeWithText("Backup validado").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Formato: OK").assertIsDisplayed()
        composeRule.onNodeWithText("Esquema: OK").assertIsDisplayed()
        composeRule.onNodeWithText("Integridade do banco: OK").assertIsDisplayed()
        composeRule.onNodeWithText("Chaves estrangeiras: OK").assertIsDisplayed()
        composeRule.onNodeWithText("Contagem de registros: OK").assertIsDisplayed()
        composeRule.onNodeWithText("Fotografias: Aviso").assertIsDisplayed()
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
        assertTrue(
            composeRule.onAllNodesWithText("Backup validado").fetchSemanticsNodes().isEmpty(),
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
        composeRule.onNodeWithText("Modo: Substituição").assertIsDisplayed()
        composeRule.onNodeWithText("Versão do backup: 2").assertIsDisplayed()
        composeRule.onNodeWithText("Versão do esquema: 2").assertIsDisplayed()
        composeRule.onNodeWithText("Entidade | Antes | Depois").assertIsDisplayed()
        composeRule.onNodeWithText("Exemplares | 1 | 3").assertIsDisplayed()
        composeRule.onNodeWithText("Fotografias | 0 | 2").assertIsDisplayed()
        composeRule.onNodeWithText("Fotografias restauradas: 2").assertIsDisplayed()
        composeRule.onNodeWithText("Resultado final: Concluída").assertIsDisplayed()
        composeRule.onNodeWithText("Reabrir o app").performScrollTo().assertIsDisplayed()
        assertTrue(
            "Substituição não pode ser rotulada como inclusão",
            composeRule.onAllNodesWithText("Inclusão").fetchSemanticsNodes().isEmpty(),
        )
    }

    @Test
    fun relatorioDeMesclagemUsaRotuloDeInclusao() {
        render(BackupViewModel.State(merged = report))

        composeRule.onNodeWithText("Backups mesclados").assertIsDisplayed()
        composeRule.onNodeWithText("Modo: Inclusão").assertIsDisplayed()
        composeRule.onNodeWithText("Exemplares | 1 | 3").assertIsDisplayed()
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

        composeRule.onNodeWithText("Resultado final: Cancelada").assertIsDisplayed()
        composeRule.onNodeWithText("Reabrir o app").performScrollTo().assertIsDisplayed()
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

        composeRule.onNodeWithText("Exemplares | 1 | 3").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Reabrir o app").performScrollTo().assertIsDisplayed()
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
