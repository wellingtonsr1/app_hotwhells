package br.com.diecastcollector.feature.transfer

import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Agenda o backup automático no WorkManager.
 *
 * As restrições (tomada e espaço livre) evitam que o pacote de centenas de MB dispute disco
 * e bateria com o uso normal do aparelho. O aparelho ocioso não é exigido: parte dos
 * aparelhos nunca fica ocioso e na tomada ao mesmo tempo, e o backup nunca rodaria (A-05).
 * O trabalho é único: mudar frequência ou desligar atualiza ou cancela o mesmo agendamento,
 * sem duplicar cópias.
 */
@Singleton
public class ScheduledBackupScheduler @Inject constructor(
    private val workManager: WorkManager,
    private val store: ScheduledBackupStore,
) {

    public fun sync() {
        val config = store.config.value
        if (!config.active) {
            workManager.cancelUniqueWork(UNIQUE_WORK_NAME)
            return
        }
        val constraints = Constraints.Builder()
            .setRequiresCharging(true)
            .setRequiresStorageNotLow(true)
            .build()
        val request = PeriodicWorkRequestBuilder<ScheduledBackupWorker>(
            config.intervalDays.toLong(),
            TimeUnit.DAYS,
        )
            .setConstraints(constraints)
            .addTag(TAG)
            .build()
        workManager.enqueueUniquePeriodicWork(
            UNIQUE_WORK_NAME,
            ExistingPeriodicWorkPolicy.UPDATE,
            request,
        )
    }

    internal companion object {
        const val UNIQUE_WORK_NAME = "scheduled-backup"
        const val TAG = "scheduled-backup"
    }
}
