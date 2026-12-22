package br.com.diecastcollector.feature.transfer

import br.com.diecastcollector.domain.backup.BackupCheckStatus
import br.com.diecastcollector.domain.backup.BackupSummary
import br.com.diecastcollector.domain.backup.BackupValidation
import br.com.diecastcollector.domain.backup.BackupValidationItem
import br.com.diecastcollector.domain.backup.RestoreMode
import br.com.diecastcollector.domain.backup.RestoreReport
import com.google.common.truth.Truth.assertThat
import java.time.Instant
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class RecentOperationsStoreTest {

    @Test
    fun guardaUltimoBackupERestauracaoForaDoBanco() {
        val context = RuntimeEnvironment.getApplication()
        val store = RecentOperationsStore(context)
        assertThat(store.operations.value).isEqualTo(RecentOperations())

        val summary = BackupSummary(
            createdAt = Instant.parse("2026-12-21T22:09:00Z"),
            schemaVersion = 5,
            appVersion = "0.1.0",
            device = "samsung SM-A175F",
            counts = mapOf("exemplar" to 285, "photo" to 1296),
            imageCount = 1296,
            totalBytes = 255_300_000,
            missingImages = 0,
            validation = BackupValidation(
                items = listOf(
                    BackupValidationItem("FORMAT", BackupCheckStatus.OK),
                    BackupValidationItem("PHOTOS", BackupCheckStatus.WARN),
                ),
                warningCount = 1,
            ),
        )
        store.recordBackup(summary, BackupSource.AUTOMATIC, "colecao-backup-auto.zip", "Documentos")

        val restored = RecentOperationsStore(context).operations.value
        val backup = restored.lastBackup
        assertThat(backup).isNotNull()
        assertThat(backup!!.source).isEqualTo(BackupSource.AUTOMATIC)
        assertThat(backup.fileName).isEqualTo("colecao-backup-auto.zip")
        assertThat(backup.folderName).isEqualTo("Documentos")
        assertThat(backup.counts).containsEntry("exemplar", 285)
        assertThat(backup.imageCount).isEqualTo(1296)
        assertThat(backup.validation?.warningCount).isEqualTo(1)
        assertThat(backup.validation?.items).hasSize(2)

        val report = RestoreReport(
            mode = RestoreMode.REPLACE,
            restoredAt = Instant.parse("2026-12-21T13:15:00Z"),
            backupSchemaVersion = 5,
            appSchemaVersion = 5,
            beforeCounts = mapOf("exemplar" to 1),
            afterCounts = mapOf("exemplar" to 285),
            restoredPhotos = 1296,
            warningCount = 1,
            warnings = listOf("Foto ausente no pacote"),
            resultState = "success",
            preserved = true,
        )
        store.recordRestore(report)

        val last = RecentOperationsStore(context).operations.value.lastRestore
        assertThat(last).isEqualTo(report)
    }
}
