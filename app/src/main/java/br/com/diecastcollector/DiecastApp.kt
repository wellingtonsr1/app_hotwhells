package br.com.diecastcollector

import android.app.Activity
import android.app.Application
import android.os.Bundle
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import br.com.diecastcollector.data.storage.ReceiptTempCleaner
import br.com.diecastcollector.diagnostic.CrashHandler
import br.com.diecastcollector.diagnostic.DiagnosticsSession
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject

/**
 * Ponto de entrada do processo. O grafo de dependências é montado em tempo de compilação
 * (Hilt), sem reflexão em runtime — decisão D4 do research.md.
 *
 * Também fornece a fábrica de workers ao WorkManager, para que backup, restauração e
 * importação recebam os serviços do grafo (T134). A inicialização padrão do WorkManager é
 * removida no manifesto para que esta configuração seja a única.
 */
@HiltAndroidApp
class DiecastApp : Application(), Configuration.Provider {

    @Inject
    lateinit var workerFactory: HiltWorkerFactory

    @Inject
    lateinit var crashHandler: CrashHandler

    @Inject
    lateinit var diagnosticsSession: DiagnosticsSession

    @Inject
    lateinit var receiptTempCleaner: ReceiptTempCleaner

    private var startedActivities: Int = 0

    override fun onCreate() {
        super.onCreate()
        // O handler é instalado antes de qualquer trabalho que possa falhar (Spec 015, T027).
        crashHandler.install()
        diagnosticsSession.onStart()
        // SPEC 040: temporários de comprovante de uma sessão anterior nunca ficam no cache.
        receiptTempCleaner.cleanOnStartup()
        registerActivityLifecycleCallbacks(LifecycleStopReporter())
    }

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder()
            .setWorkerFactory(workerFactory)
            .build()

    /**
     * `APP_STOP` só quando a activity realmente termina (voltar/sair), não em rotação.
     * Morte em segundo plano não grava `APP_STOP`; a próxima abertura marca a sessão como
     * não limpa e o `ApplicationExitInfo` explica o motivo.
     */
    private inner class LifecycleStopReporter : ActivityLifecycleCallbacks {
        override fun onActivityStarted(activity: Activity) {
            startedActivities++
        }

        override fun onActivityStopped(activity: Activity) {
            startedActivities = (startedActivities - 1).coerceAtLeast(0)
        }

        override fun onActivityDestroyed(activity: Activity) {
            if (activity.isFinishing && startedActivities == 0) {
                diagnosticsSession.onStop()
            }
        }

        override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) = Unit
        override fun onActivityResumed(activity: Activity) = Unit
        override fun onActivityPaused(activity: Activity) = Unit
        override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) = Unit
    }
}
