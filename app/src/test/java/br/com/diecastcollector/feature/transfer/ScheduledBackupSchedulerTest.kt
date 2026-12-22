package br.com.diecastcollector.feature.transfer

import androidx.work.ExistingPeriodicWorkPolicy
import com.google.common.truth.Truth.assertThat
import java.time.Clock
import java.util.concurrent.TimeUnit
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/**
 * A-07 — agendamento do backup automático.
 *
 * Confere o nome único, a política de atualização, o intervalo e as constraints que o
 * worker recebe: tomada e espaço livre, sem exigir aparelho ocioso (A-05).
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class ScheduledBackupSchedulerTest {

    private fun newStore(): ScheduledBackupStore =
        ScheduledBackupStore(RuntimeEnvironment.getApplication(), Clock.systemUTC())

    @Test
    fun desligadoCancelaOAgendamentoUnicoSemCriarRequisicao() {
        val workManager = FakeWorkManager()
        val scheduler = ScheduledBackupScheduler(workManager, newStore())

        scheduler.sync()

        assertThat(workManager.cancelledUniqueWork)
            .containsExactly(ScheduledBackupScheduler.UNIQUE_WORK_NAME)
        assertThat(workManager.periodicEnqueued).isEmpty()
    }

    @Test
    fun semPastaEscolhidaContinuaDesligadoECancela() {
        val store = newStore()
        store.setEnabled(true)
        assertThat(store.config.value.enabled).isFalse()

        val workManager = FakeWorkManager()
        ScheduledBackupScheduler(workManager, store).sync()

        assertThat(workManager.cancelledUniqueWork)
            .containsExactly(ScheduledBackupScheduler.UNIQUE_WORK_NAME)
        assertThat(workManager.periodicEnqueued).isEmpty()
    }

    @Test
    fun ativoAgendaTrabalhoPeriodicoComTomadaEEspacoLivreSemExigirOcioso() {
        val store = newStore()
        store.setFolder("content://br.com.diecastcollector.test.documents/tree/primary%3ABackups", "Backups")
        store.setEnabled(true)
        store.setIntervalDays(14)
        store.setKeepCopies(3)

        val workManager = FakeWorkManager()
        ScheduledBackupScheduler(workManager, store).sync()

        assertThat(workManager.cancelledUniqueWork).isEmpty()
        assertThat(workManager.periodicUniqueNames)
            .containsExactly(ScheduledBackupScheduler.UNIQUE_WORK_NAME)
        assertThat(workManager.periodicPolicies)
            .containsExactly(ExistingPeriodicWorkPolicy.UPDATE)

        val request = workManager.periodicEnqueued.single()
        val spec = request.workSpec
        assertThat(spec.isPeriodic).isTrue()
        assertThat(spec.workerClassName).isEqualTo(ScheduledBackupWorker::class.java.name)
        assertThat(spec.intervalDuration)
            .isEqualTo(TimeUnit.DAYS.toMillis(14))
        assertThat(request.tags).contains(ScheduledBackupScheduler.TAG)

        val constraints = spec.constraints
        assertThat(constraints.requiresCharging()).isTrue()
        assertThat(constraints.requiresStorageNotLow()).isTrue()
        assertThat(constraints.requiresDeviceIdle()).isFalse()
        assertThat(constraints.requiresBatteryNotLow()).isFalse()
    }
}
