package br.com.diecastcollector.feature.transfer

import android.content.Context
import androidx.core.content.edit
import br.com.diecastcollector.domain.backup.BackupSummary
import br.com.diecastcollector.domain.backup.BackupValidation
import br.com.diecastcollector.domain.backup.RestoreMode
import br.com.diecastcollector.domain.backup.RestoreReport
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.Instant
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Origem do último backup registrado. */
public enum class BackupSource { MANUAL, AUTOMATIC }

/** Resumo persistido do último backup criado com sucesso. */
public data class RecentBackup(
    val createdAt: Instant,
    val source: BackupSource,
    val fileName: String? = null,
    val folderName: String? = null,
    val schemaVersion: Int = 0,
    val appVersion: String = "",
    val device: String? = null,
    val counts: Map<String, Int> = emptyMap(),
    val imageCount: Int = 0,
    val totalBytes: Long = 0,
    val missingImages: Int = 0,
    val validation: BackupValidation? = null,
)

/** Último backup e última restauração, usados apenas pela tela de backup. */
public data class RecentOperations(
    val lastBackup: RecentBackup? = null,
    val lastRestore: RestoreReport? = null,
)

/**
 * Guarda o resultado resumido das últimas operações em `SharedPreferences`, fora do banco
 * e fora do pacote: restaurar não deve apagar o histórico nem alterar o último backup.
 */
@Singleton
public class RecentOperationsStore @Inject constructor(
    @ApplicationContext context: Context,
) {

    private val preferences =
        context.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)

    private val _operations: MutableStateFlow<RecentOperations> = MutableStateFlow(read())
    public val operations: StateFlow<RecentOperations> = _operations.asStateFlow()

    public fun recordBackup(
        summary: BackupSummary,
        source: BackupSource,
        fileName: String?,
        folderName: String?,
    ) {
        preferences.edit {
            putLong(KEY_BACKUP_AT, summary.createdAt.toEpochMilli())
            putString(KEY_BACKUP_SOURCE, source.name)
            putString(KEY_BACKUP_FILE, fileName)
            putString(KEY_BACKUP_FOLDER, folderName)
            putInt(KEY_BACKUP_SCHEMA, summary.schemaVersion)
            putString(KEY_BACKUP_APP, summary.appVersion)
            putString(KEY_BACKUP_DEVICE, summary.device)
            putInt(KEY_BACKUP_IMAGES, summary.imageCount)
            putLong(KEY_BACKUP_BYTES, summary.totalBytes)
            putInt(KEY_BACKUP_MISSING, summary.missingImages)
            putString(KEY_BACKUP_COUNTS, TransferOutput.encodeCounts(summary.counts))
            putString(KEY_BACKUP_VALIDATION, TransferOutput.encodeValidation(summary.validation))
        }
        _operations.value = read()
    }

    public fun recordRestore(report: RestoreReport) {
        preferences.edit {
            putString(KEY_RESTORE_MODE, report.mode.name)
            putLong(KEY_RESTORE_AT, report.restoredAt.toEpochMilli())
            putInt(KEY_RESTORE_BACKUP_SCHEMA, report.backupSchemaVersion)
            putInt(KEY_RESTORE_APP_SCHEMA, report.appSchemaVersion)
            putString(KEY_RESTORE_BEFORE, TransferOutput.encodeCounts(report.beforeCounts))
            putString(KEY_RESTORE_AFTER, TransferOutput.encodeCounts(report.afterCounts))
            putInt(KEY_RESTORE_PHOTOS, report.restoredPhotos)
            putInt(KEY_RESTORE_WARNINGS, report.warningCount)
            putString(KEY_RESTORE_WARNING_LIST, report.warnings.joinToString("\u001F"))
            putString(KEY_RESTORE_RESULT, report.resultState)
            putBoolean(KEY_RESTORE_PRESERVED, report.preserved)
            putBoolean(KEY_RESTORE_INTERRUPTED, report.interrupted)
        }
        _operations.value = read()
    }

    private fun read(): RecentOperations {
        val backup = if (preferences.contains(KEY_BACKUP_AT)) {
            val source = preferences.getString(KEY_BACKUP_SOURCE, null)
                ?.let { name -> BackupSource.entries.firstOrNull { it.name == name } }
                ?: BackupSource.MANUAL
            RecentBackup(
                createdAt = Instant.ofEpochMilli(preferences.getLong(KEY_BACKUP_AT, 0L)),
                source = source,
                fileName = preferences.getString(KEY_BACKUP_FILE, null),
                folderName = preferences.getString(KEY_BACKUP_FOLDER, null),
                schemaVersion = preferences.getInt(KEY_BACKUP_SCHEMA, 0),
                appVersion = preferences.getString(KEY_BACKUP_APP, "").orEmpty(),
                device = preferences.getString(KEY_BACKUP_DEVICE, null),
                counts = TransferOutput.decodeCounts(preferences.getString(KEY_BACKUP_COUNTS, null)),
                imageCount = preferences.getInt(KEY_BACKUP_IMAGES, 0),
                totalBytes = preferences.getLong(KEY_BACKUP_BYTES, 0L),
                missingImages = preferences.getInt(KEY_BACKUP_MISSING, 0),
                validation = TransferOutput.decodeValidation(
                    preferences.getString(KEY_BACKUP_VALIDATION, null),
                    preferences.getInt(KEY_BACKUP_MISSING, 0),
                ),
            )
        } else {
            null
        }
        val restore = if (preferences.contains(KEY_RESTORE_AT)) {
            val mode = preferences.getString(KEY_RESTORE_MODE, null)
                ?.let { name -> RestoreMode.entries.firstOrNull { it.name == name } }
                ?: RestoreMode.REPLACE
            val warningList = preferences.getString(KEY_RESTORE_WARNING_LIST, null)
            RestoreReport(
                mode = mode,
                restoredAt = Instant.ofEpochMilli(preferences.getLong(KEY_RESTORE_AT, 0L)),
                backupSchemaVersion = preferences.getInt(KEY_RESTORE_BACKUP_SCHEMA, 0),
                appSchemaVersion = preferences.getInt(KEY_RESTORE_APP_SCHEMA, 0),
                beforeCounts = TransferOutput.decodeCounts(preferences.getString(KEY_RESTORE_BEFORE, null)),
                afterCounts = TransferOutput.decodeCounts(preferences.getString(KEY_RESTORE_AFTER, null)),
                restoredPhotos = preferences.getInt(KEY_RESTORE_PHOTOS, 0),
                warningCount = preferences.getInt(KEY_RESTORE_WARNINGS, 0),
                warnings = warningList?.takeIf { it.isNotEmpty() }?.split("\u001F").orEmpty(),
                resultState = preferences.getString(KEY_RESTORE_RESULT, "success").orEmpty(),
                preserved = preferences.getBoolean(KEY_RESTORE_PRESERVED, true),
                interrupted = preferences.getBoolean(KEY_RESTORE_INTERRUPTED, false),
            )
        } else {
            null
        }
        return RecentOperations(lastBackup = backup, lastRestore = restore)
    }

    private companion object {
        const val PREFERENCES_NAME = "recent_operations"
        const val KEY_BACKUP_AT = "backup_at"
        const val KEY_BACKUP_SOURCE = "backup_source"
        const val KEY_BACKUP_FILE = "backup_file"
        const val KEY_BACKUP_FOLDER = "backup_folder"
        const val KEY_BACKUP_SCHEMA = "backup_schema"
        const val KEY_BACKUP_APP = "backup_app"
        const val KEY_BACKUP_DEVICE = "backup_device"
        const val KEY_BACKUP_IMAGES = "backup_images"
        const val KEY_BACKUP_BYTES = "backup_bytes"
        const val KEY_BACKUP_MISSING = "backup_missing"
        const val KEY_BACKUP_COUNTS = "backup_counts"
        const val KEY_BACKUP_VALIDATION = "backup_validation"
        const val KEY_RESTORE_MODE = "restore_mode"
        const val KEY_RESTORE_AT = "restore_at"
        const val KEY_RESTORE_BACKUP_SCHEMA = "restore_backup_schema"
        const val KEY_RESTORE_APP_SCHEMA = "restore_app_schema"
        const val KEY_RESTORE_BEFORE = "restore_before"
        const val KEY_RESTORE_AFTER = "restore_after"
        const val KEY_RESTORE_PHOTOS = "restore_photos"
        const val KEY_RESTORE_WARNINGS = "restore_warnings"
        const val KEY_RESTORE_WARNING_LIST = "restore_warning_list"
        const val KEY_RESTORE_RESULT = "restore_result"
        const val KEY_RESTORE_PRESERVED = "restore_preserved"
        const val KEY_RESTORE_INTERRUPTED = "restore_interrupted"
    }
}
