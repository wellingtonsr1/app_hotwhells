package br.com.diecastcollector.feature.transfer

import android.content.Context
import androidx.core.content.edit
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.Clock
import java.time.Instant
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Preferência local do backup automático, em `SharedPreferences` fora do banco pelo mesmo
 * motivo do lembrete: restaurar um pacote não pode alterar o agendamento.
 */
@Singleton
public class ScheduledBackupStore @Inject constructor(
    @ApplicationContext context: Context,
    private val clock: Clock,
) {

    private val preferences =
        context.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)

    private val _config: MutableStateFlow<ScheduledBackupConfig> = MutableStateFlow(read())
    public val config: StateFlow<ScheduledBackupConfig> = _config.asStateFlow()

    public fun setFolder(uri: String, displayName: String?) {
        preferences.edit {
            putString(KEY_FOLDER_URI, uri)
            putString(KEY_FOLDER_NAME, displayName)
        }
        _config.value = read()
    }

    /** Sem pasta escolhida não liga: o worker não teria onde gravar. */
    public fun setEnabled(enabled: Boolean) {
        if (enabled && read().folderUri == null) return
        preferences.edit { putBoolean(KEY_ENABLED, enabled) }
        _config.value = read()
    }

    public fun setIntervalDays(days: Int) {
        require(days > 0) { "Intervalo de backup automático precisa ser maior que zero." }
        preferences.edit { putInt(KEY_INTERVAL_DAYS, days) }
        _config.value = read()
    }

    public fun setKeepCopies(copies: Int) {
        require(copies >= 1) { "O backup automático precisa manter ao menos uma cópia." }
        preferences.edit { putInt(KEY_KEEP_COPIES, copies) }
        _config.value = read()
    }

    /** Chamado pelo worker no fim de cada execução, com sucesso ou falha. */
    public fun recordRun(succeeded: Boolean, detail: String?) {
        preferences.edit {
            putLong(KEY_LAST_RUN_AT, clock.millis())
            putBoolean(KEY_LAST_RUN_SUCCEEDED, succeeded)
            putString(KEY_LAST_RUN_DETAIL, detail)
        }
        _config.value = read()
    }

    private fun read(): ScheduledBackupConfig {
        val lastRunAt = if (preferences.contains(KEY_LAST_RUN_AT)) {
            Instant.ofEpochMilli(preferences.getLong(KEY_LAST_RUN_AT, 0L))
        } else {
            null
        }
        val lastSucceeded = if (preferences.contains(KEY_LAST_RUN_SUCCEEDED)) {
            preferences.getBoolean(KEY_LAST_RUN_SUCCEEDED, false)
        } else {
            null
        }
        return ScheduledBackupConfig(
            enabled = preferences.getBoolean(KEY_ENABLED, false),
            folderUri = preferences.getString(KEY_FOLDER_URI, null),
            folderName = preferences.getString(KEY_FOLDER_NAME, null),
            intervalDays = preferences.getInt(
                KEY_INTERVAL_DAYS,
                ScheduledBackupConfig.DEFAULT_INTERVAL_DAYS,
            ),
            keepCopies = preferences.getInt(
                KEY_KEEP_COPIES,
                ScheduledBackupConfig.DEFAULT_KEEP_COPIES,
            ),
            lastRunAt = lastRunAt,
            lastRunSucceeded = lastSucceeded,
            lastRunDetail = preferences.getString(KEY_LAST_RUN_DETAIL, null),
        )
    }

    private companion object {
        const val PREFERENCES_NAME = "scheduled_backup"
        const val KEY_ENABLED = "enabled"
        const val KEY_FOLDER_URI = "folder_uri"
        const val KEY_FOLDER_NAME = "folder_name"
        const val KEY_INTERVAL_DAYS = "interval_days"
        const val KEY_KEEP_COPIES = "keep_copies"
        const val KEY_LAST_RUN_AT = "last_run_at"
        const val KEY_LAST_RUN_SUCCEEDED = "last_run_succeeded"
        const val KEY_LAST_RUN_DETAIL = "last_run_detail"
    }
}
