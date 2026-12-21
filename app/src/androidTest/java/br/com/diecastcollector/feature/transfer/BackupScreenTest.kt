package br.com.diecastcollector.feature.transfer

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import br.com.diecastcollector.domain.backup.BackupFailure
import br.com.diecastcollector.domain.backup.BackupSummary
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
}
