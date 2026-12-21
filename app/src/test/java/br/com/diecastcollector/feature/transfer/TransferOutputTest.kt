package br.com.diecastcollector.feature.transfer

import br.com.diecastcollector.data.importexport.ImportApplyResult
import br.com.diecastcollector.domain.backup.BackupException
import br.com.diecastcollector.domain.backup.BackupFailure
import br.com.diecastcollector.domain.backup.BackupSummary
import com.google.common.truth.Truth.assertThat
import java.time.Instant
import org.junit.Test

/** O resultado do worker atravessa processo; o resumo precisa voltar idêntico (T134). */
class TransferOutputTest {

    @Test
    fun `resumo sobrevive a serializacao com contagens e imagens ausentes`() {
        val summary = BackupSummary(
            createdAt = Instant.ofEpochMilli(1_700_000_000_000),
            schemaVersion = 3,
            appVersion = "1.2.0",
            device = "Google Pixel 8",
            counts = mapOf("exemplar" to 42, "variant" to 7),
            imageCount = 39,
            totalBytes = 123_456_789,
            missingImages = 2,
        )

        val restored = TransferOutput.readSummary(TransferOutput.summary(summary))

        assertThat(restored).isEqualTo(summary)
    }

    @Test
    fun `resumo sem contagens continua valido`() {
        val summary = BackupSummary(
            createdAt = Instant.ofEpochMilli(10),
            schemaVersion = 1,
            appVersion = "dev",
            device = null,
            counts = emptyMap(),
            imageCount = 0,
            totalBytes = 0,
        )

        assertThat(TransferOutput.readSummary(TransferOutput.summary(summary))).isEqualTo(summary)
    }

    @Test
    fun `resultado de importacao preserva todas as contagens`() {
        val result = ImportApplyResult(
            importedExemplars = 10,
            skippedDuplicates = 2,
            invalidRows = 1,
            createdManufacturers = 3,
            createdModels = 4,
            createdVariants = 5,
            createdColors = 6,
            createdSeries = 7,
            createdCollections = 8,
            createdBrands = 9,
            createdRealVehicles = 10,
            createdLocations = 11,
            createdAcquisitions = 12,
        )

        assertThat(TransferOutput.readImported(TransferOutput.imported(result))).isEqualTo(result)
    }

    @Test
    fun `resultado antigo sem as chaves novas le zero`() {
        val data = androidx.work.Data.Builder()
            .putString(TransferOutput.KIND, TransferOutput.KIND_IMPORT)
            .putInt(TransferOutput.IMPORTED, 3)
            .putInt(TransferOutput.CREATED_MODELS, 1)
            .build()

        val restored = TransferOutput.readImported(data)!!

        assertThat(restored.importedExemplars).isEqualTo(3)
        assertThat(restored.createdModels).isEqualTo(1)
        assertThat(restored.createdSeries).isEqualTo(0)
        assertThat(restored.createdLocations).isEqualTo(0)
        assertThat(restored.createdAcquisitions).isEqualTo(0)
    }

    @Test
    fun `falha preserva motivo e detalhe`() {
        val data = TransferOutput.failure(
            BackupException(BackupFailure.CHECKSUM_MISMATCH, "pacote corrompido"),
        )

        assertThat(TransferOutput.readFailure(data)).isEqualTo(BackupFailure.CHECKSUM_MISMATCH)
        assertThat(TransferOutput.readDetail(data)).isEqualTo("pacote corrompido")
    }

    @Test
    fun `erro sem motivo conhecido nao inventa codigo de falha`() {
        val data = TransferOutput.failure(IllegalStateException("sem espaço"))

        assertThat(TransferOutput.readFailure(data)).isNull()
        assertThat(TransferOutput.readDetail(data)).isEqualTo("sem espaço")
    }

    @Test
    fun `dados vazios nao viram resumo`() {
        assertThat(TransferOutput.readSummary(androidx.work.Data.EMPTY)).isNull()
        assertThat(TransferOutput.readImported(androidx.work.Data.EMPTY)).isNull()
        assertThat(TransferOutput.readRestoreReport(androidx.work.Data.EMPTY)).isNull()
    }

    @Test
    fun `validacao do backup viaja pelos primitivos com avisos e ausentes`() {
        val summary = BackupSummary(
            createdAt = Instant.ofEpochMilli(1_700_000_000_000),
            schemaVersion = 5,
            appVersion = "0.1.0 (1)",
            device = "Emulador",
            counts = mapOf("exemplar" to 3),
            imageCount = 1,
            totalBytes = 2048,
            missingImages = 1,
            validation = br.com.diecastcollector.domain.backup.BackupValidation(
                items = listOf(
                    br.com.diecastcollector.domain.backup.BackupValidationItem("FORMAT", br.com.diecastcollector.domain.backup.BackupCheckStatus.OK),
                    br.com.diecastcollector.domain.backup.BackupValidationItem("SCHEMA", br.com.diecastcollector.domain.backup.BackupCheckStatus.OK),
                    br.com.diecastcollector.domain.backup.BackupValidationItem("PHOTOS", br.com.diecastcollector.domain.backup.BackupCheckStatus.WARN),
                ),
                missingCount = 1,
            ),
        )

        val restored = TransferOutput.readSummary(TransferOutput.summary(summary))!!
        val validation = restored.validation!!

        assertThat(validation.items.map { it.check }).containsExactly("FORMAT", "SCHEMA", "PHOTOS").inOrder()
        assertThat(validation.validated).isTrue()
        assertThat(validation.warningCount).isEqualTo(1)
        assertThat(validation.missingCount).isEqualTo(1)
        assertThat(restored.missingImages).isEqualTo(1)
    }

    @Test
    fun `validacao com falha nao vira backup validado`() {
        val summary = BackupSummary(
            createdAt = Instant.ofEpochMilli(10),
            schemaVersion = 5,
            appVersion = "dev",
            device = null,
            counts = emptyMap(),
            imageCount = 0,
            totalBytes = 0,
            validation = br.com.diecastcollector.domain.backup.BackupValidation(
                items = listOf(
                    br.com.diecastcollector.domain.backup.BackupValidationItem("FORMAT", br.com.diecastcollector.domain.backup.BackupCheckStatus.OK),
                    br.com.diecastcollector.domain.backup.BackupValidationItem("COUNTS", br.com.diecastcollector.domain.backup.BackupCheckStatus.FAIL),
                ),
            ),
        )

        val restored = TransferOutput.readSummary(TransferOutput.summary(summary))!!

        assertThat(restored.validation!!.validated).isFalse()
    }

    @Test
    fun `relatorio de restauracao chega identico ao outro lado`() {
        val report = br.com.diecastcollector.domain.backup.RestoreReport(
            mode = br.com.diecastcollector.domain.backup.RestoreMode.MERGE,
            restoredAt = Instant.ofEpochMilli(1_700_000_000_000),
            backupSchemaVersion = 4,
            appSchemaVersion = 5,
            beforeCounts = mapOf("exemplar" to 1),
            afterCounts = mapOf("exemplar" to 2, "photo" to 2),
            restoredPhotos = 2,
            warningCount = 1,
            warnings = listOf("HW-0001"),
            resultState = "success",
            preserved = true,
        )

        val restored = TransferOutput.readRestoreReport(TransferOutput.restoreReport(report))

        assertThat(restored).isEqualTo(report)
    }

    @Test
    fun `falha com rollback preserva a marca de dados anteriores`() {
        val preserved = TransferOutput.failure(
            BackupException(BackupFailure.WRITE_FAILED, "falhou", preserved = true),
        )
        val notPreserved = TransferOutput.failure(
            BackupException(BackupFailure.WRITE_FAILED, "falhou", preserved = false),
        )

        assertThat(TransferOutput.readPreserved(preserved)).isTrue()
        assertThat(TransferOutput.readPreserved(notPreserved)).isFalse()
        assertThat(TransferOutput.readPreserved(TransferOutput.failure(IllegalStateException("x")))).isNull()
    }
}
