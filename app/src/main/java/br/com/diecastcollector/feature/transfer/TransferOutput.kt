package br.com.diecastcollector.feature.transfer

import androidx.work.Data
import br.com.diecastcollector.data.importexport.ImportApplyResult
import br.com.diecastcollector.domain.backup.BackupException
import br.com.diecastcollector.domain.backup.BackupFailure
import br.com.diecastcollector.domain.backup.BackupCheckStatus
import br.com.diecastcollector.domain.backup.BackupSummary
import br.com.diecastcollector.domain.backup.RestoreReport
import br.com.diecastcollector.domain.backup.RestoreMode
import br.com.diecastcollector.domain.backup.BackupValidation
import br.com.diecastcollector.domain.backup.BackupValidationItem
import java.time.Instant

/**
 * Contrato de dados entre `TransferWorker` e os ViewModels (T134).
 *
 * O resultado atravessa processo e reinício dentro do WorkManager, então só trafegam
 * primitivos. O resumo é remontado do outro lado por [readSummary].
 */
internal object TransferOutput {

    const val ACTION = "action"
    const val ACTION_BACKUP = "backup"
    const val ACTION_INSPECT = "inspect"
    const val ACTION_RESTORE = "restore"
    const val ACTION_IMPORT = "import"

    const val URI = "uri"
    const val FILE = "file"
    const val MODE = "mode"
    const val STAGE = "stage"

    const val KIND = "kind"
    const val KIND_SUMMARY = "summary"
    const val KIND_IMPORT = "import"
    const val KIND_RESTORE_REPORT = "restore_report"

    const val FAILURE = "failure"
    const val DETAIL = "detail"

    const val CREATED_AT = "created_at"
    const val SCHEMA_VERSION = "schema_version"
    const val APP_VERSION = "app_version"
    const val DEVICE = "device"
    const val IMAGE_COUNT = "image_count"
    const val TOTAL_BYTES = "total_bytes"
    const val MISSING_IMAGES = "missing_images"
    const val COUNTS = "counts"
    const val VALIDATION_CHECKS = "validation_checks"
    const val WARNING_COUNT = "warning_count"
    const val RESTORED_PHOTOS = "restored_photos"
    const val RESULT_STATE = "result_state"
    const val PRESERVED = "preserved"
    const val INTERRUPTED = "interrupted"
    const val BACKUP_SCHEMA_VERSION = "backup_schema_version"
    const val APP_SCHEMA_VERSION = "app_schema_version"
    const val BEFORE_COUNTS = "before_counts"
    const val AFTER_COUNTS = "after_counts"
    const val WARNINGS = "warnings"
    const val RESTORED_AT = "restored_at"

    const val IMPORTED = "imported"
    const val SKIPPED = "skipped"
    const val INVALID = "invalid"
    const val CREATED_MANUFACTURERS = "created_manufacturers"
    const val CREATED_MODELS = "created_models"
    const val CREATED_VARIANTS = "created_variants"
    const val CREATED_COLORS = "created_colors"
    const val CREATED_SERIES = "created_series"
    const val CREATED_COLLECTIONS = "created_collections"
    const val CREATED_BRANDS = "created_brands"
    const val CREATED_REAL_VEHICLES = "created_real_vehicles"
    const val CREATED_LOCATIONS = "created_locations"
    const val CREATED_ACQUISITIONS = "created_acquisitions"

    fun summary(summary: BackupSummary): Data = Data.Builder()
        .putString(KIND, KIND_SUMMARY)
        .putLong(CREATED_AT, summary.createdAt.toEpochMilli())
        .putInt(SCHEMA_VERSION, summary.schemaVersion)
        .putString(APP_VERSION, summary.appVersion)
        .putString(DEVICE, summary.device)
        .putInt(IMAGE_COUNT, summary.imageCount)
        .putLong(TOTAL_BYTES, summary.totalBytes)
        .putInt(MISSING_IMAGES, summary.missingImages)
        .putString(COUNTS, encodeCounts(summary.counts))
        .putString(VALIDATION_CHECKS, encodeValidation(summary.validation))
        .build()

    fun readSummary(data: Data): BackupSummary? {
        if (data.getString(KIND) != KIND_SUMMARY) return null
        val createdAt = data.getLong(CREATED_AT, -1)
        val appVersion = data.getString(APP_VERSION) ?: return null
        if (createdAt < 0) return null
        return BackupSummary(
            createdAt = Instant.ofEpochMilli(createdAt),
            schemaVersion = data.getInt(SCHEMA_VERSION, 0),
            appVersion = appVersion,
            device = data.getString(DEVICE),
            counts = decodeCounts(data.getString(COUNTS)),
            imageCount = data.getInt(IMAGE_COUNT, 0),
            totalBytes = data.getLong(TOTAL_BYTES, 0),
            missingImages = data.getInt(MISSING_IMAGES, 0),
            validation = decodeValidation(data.getString(VALIDATION_CHECKS), data.getInt(MISSING_IMAGES, 0)),
        )
    }

    fun restoreReport(report: RestoreReport): Data = Data.Builder()
        .putString(KIND, KIND_RESTORE_REPORT)
        .putString(MODE, report.mode.name)
        .putLong(RESTORED_AT, report.restoredAt.toEpochMilli())
        .putInt(BACKUP_SCHEMA_VERSION, report.backupSchemaVersion)
        .putInt(APP_SCHEMA_VERSION, report.appSchemaVersion)
        .putString(BEFORE_COUNTS, encodeCounts(report.beforeCounts))
        .putString(AFTER_COUNTS, encodeCounts(report.afterCounts))
        .putInt(RESTORED_PHOTOS, report.restoredPhotos)
        .putInt(WARNING_COUNT, report.warningCount)
        .putString(WARNINGS, report.warnings.joinToString(";"))
        .putString(RESULT_STATE, report.resultState)
        .putBoolean(PRESERVED, report.preserved)
        .putBoolean(INTERRUPTED, report.interrupted)
        .build()

    fun readRestoreReport(data: Data): RestoreReport? {
        if (data.getString(KIND) != KIND_RESTORE_REPORT) return null
        val modeName = data.getString(MODE) ?: return null
        val mode = RestoreMode.entries.firstOrNull { it.name == modeName } ?: return null
        val restoredAt = data.getLong(RESTORED_AT, -1)
        if (restoredAt < 0) return null
        return RestoreReport(
            mode = mode,
            restoredAt = Instant.ofEpochMilli(restoredAt),
            backupSchemaVersion = data.getInt(BACKUP_SCHEMA_VERSION, 0),
            appSchemaVersion = data.getInt(APP_SCHEMA_VERSION, 0),
            beforeCounts = decodeCounts(data.getString(BEFORE_COUNTS)),
            afterCounts = decodeCounts(data.getString(AFTER_COUNTS)),
            restoredPhotos = data.getInt(RESTORED_PHOTOS, 0),
            warningCount = data.getInt(WARNING_COUNT, 0),
            warnings = data.getString(WARNINGS)?.split(";")?.filter { it.isNotBlank() } ?: emptyList(),
            resultState = data.getString(RESULT_STATE) ?: "OK",
            preserved = data.getBoolean(PRESERVED, true),
            interrupted = data.getBoolean(INTERRUPTED, false),
        )
    }

    fun imported(result: ImportApplyResult): Data = Data.Builder()
        .putString(KIND, KIND_IMPORT)
        .putInt(IMPORTED, result.importedExemplars)
        .putInt(SKIPPED, result.skippedDuplicates)
        .putInt(INVALID, result.invalidRows)
        .putInt(CREATED_MANUFACTURERS, result.createdManufacturers)
        .putInt(CREATED_MODELS, result.createdModels)
        .putInt(CREATED_VARIANTS, result.createdVariants)
        .putInt(CREATED_COLORS, result.createdColors)
        .putInt(CREATED_SERIES, result.createdSeries)
        .putInt(CREATED_COLLECTIONS, result.createdCollections)
        .putInt(CREATED_BRANDS, result.createdBrands)
        .putInt(CREATED_REAL_VEHICLES, result.createdRealVehicles)
        .putInt(CREATED_LOCATIONS, result.createdLocations)
        .putInt(CREATED_ACQUISITIONS, result.createdAcquisitions)
        .build()

    fun readImported(data: Data): ImportApplyResult? {
        if (data.getString(KIND) != KIND_IMPORT) return null
        return ImportApplyResult(
            importedExemplars = data.getInt(IMPORTED, 0),
            skippedDuplicates = data.getInt(SKIPPED, 0),
            invalidRows = data.getInt(INVALID, 0),
            createdManufacturers = data.getInt(CREATED_MANUFACTURERS, 0),
            createdModels = data.getInt(CREATED_MODELS, 0),
            createdVariants = data.getInt(CREATED_VARIANTS, 0),
            createdColors = data.getInt(CREATED_COLORS, 0),
            createdSeries = data.getInt(CREATED_SERIES, 0),
            createdCollections = data.getInt(CREATED_COLLECTIONS, 0),
            createdBrands = data.getInt(CREATED_BRANDS, 0),
            createdRealVehicles = data.getInt(CREATED_REAL_VEHICLES, 0),
            createdLocations = data.getInt(CREATED_LOCATIONS, 0),
            createdAcquisitions = data.getInt(CREATED_ACQUISITIONS, 0),
        )
    }

    fun failure(error: Throwable): Data = Data.Builder()
        .putString(FAILURE, (error as? BackupException)?.failure?.name)
        .putString(DETAIL, error.message)
        .apply {
            (error as? BackupException)?.preserved?.let { putBoolean(PRESERVED, it) }
        }
        .build()

    fun readFailure(data: Data): BackupFailure? =
        data.getString(FAILURE)?.let { name -> BackupFailure.entries.firstOrNull { it.name == name } }

    fun readDetail(data: Data): String? = data.getString(DETAIL)

    fun readPreserved(data: Data): Boolean? =
        if (data.hasKeyWithValueOfType(PRESERVED, Boolean::class.java)) data.getBoolean(PRESERVED, true) else null

    private fun encodeValidation(validation: BackupValidation?): String =
        validation?.items?.joinToString(" ") { "${it.check}:${it.status.name}" }.orEmpty()

    private fun decodeValidation(raw: String?, missingImages: Int): BackupValidation? {
        if (raw.isNullOrBlank()) return null
        val items = raw.split(Regex("\\s+")).mapNotNull { entry ->
            val separator = entry.indexOf(':')
            if (separator <= 0) return@mapNotNull null
            val status = runCatching { BackupCheckStatus.valueOf(entry.substring(separator + 1)) }.getOrNull()
                ?: return@mapNotNull null
            BackupValidationItem(entry.substring(0, separator), status)
        }
        if (items.isEmpty()) return null
        return BackupValidation(
            items = items,
            validated = items.none { it.status == BackupCheckStatus.FAIL },
            warningCount = items.count { it.status == BackupCheckStatus.WARN },
            missingCount = missingImages,
        )
    }

    private fun encodeCounts(counts: Map<String, Int>): String =
        counts.entries.joinToString(";") { (key, value) -> "$key=$value" }

    private fun decodeCounts(raw: String?): Map<String, Int> {
        if (raw.isNullOrBlank()) return emptyMap()
        return raw.split(";").mapNotNull { entry ->
            val separator = entry.indexOf('=')
            if (separator <= 0) return@mapNotNull null
            val value = entry.substring(separator + 1).toIntOrNull() ?: return@mapNotNull null
            entry.substring(0, separator) to value
        }.toMap()
    }
}
