package br.com.diecastcollector.diagnostic

import android.os.Build
import android.os.Process
import android.util.Log
import br.com.diecastcollector.BuildConfig
import br.com.diecastcollector.data.diagnostics.CorrelationId
import br.com.diecastcollector.data.diagnostics.CrashReportWriter
import br.com.diecastcollector.data.diagnostics.DiagnosticField
import br.com.diecastcollector.data.diagnostics.DiagnosticsCorrelation
import java.util.concurrent.atomic.AtomicBoolean
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.system.exitProcess

/**
 * Handler global de falhas (Spec 015, RF-02).
 *
 * Registra o FATAL de forma síncrona e **delega ao handler padrão exatamente uma vez**.
 * Não tenta manter a interface viva, não mostra diálogo e não engole a falha: o Android
 * encerra o processo como encerraria sem este handler.
 */
@Singleton
public class CrashHandler @Inject constructor(
    private val writer: CrashReportWriter,
) : Thread.UncaughtExceptionHandler {

    private val guard = AtomicBoolean(false)
    private var previous: Thread.UncaughtExceptionHandler? = null
    private var installed = false

    @Synchronized
    public fun install() {
        if (installed) return
        previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler(this)
        installed = true
    }

    override fun uncaughtException(thread: Thread, throwable: Throwable) {
        if (!guard.compareAndSet(false, true)) {
            // Reentrância: não registra de novo, mas não engole a falha.
            delegate(thread, throwable)
            return
        }
        try {
            writer.record(
                threadName = thread.name,
                throwable = throwable,
                correlationId = DiagnosticsCorrelation.current() ?: CorrelationId.new(),
                extraFields = mapOf(
                    DiagnosticField.APP_VERSION to BuildConfig.VERSION_NAME,
                    DiagnosticField.API_LEVEL to Build.VERSION.SDK_INT.toString(),
                    DiagnosticField.BUILD_TYPE to if (BuildConfig.DEBUG) "debug" else "release",
                ),
            )
        } catch (error: Throwable) {
            Log.w(TAG, "Falha ao registrar o diagnóstico de crash.")
        } finally {
            delegate(thread, throwable)
        }
    }

    /**
     * Sem handler anterior (situação anormal), ainda encerra o processo: registrar e
     * continuar vivo esconderia a falha do usuário.
     */
    private fun delegate(thread: Thread, throwable: Throwable) {
        val handler = previous
        if (handler != null) {
            handler.uncaughtException(thread, throwable)
        } else {
            Process.killProcess(Process.myPid())
            exitProcess(10)
        }
    }

    /** Ponto de teste: instala sem tocar no handler global do processo. */
    internal fun installForTest(previousHandler: Thread.UncaughtExceptionHandler?) {
        previous = previousHandler
        installed = true
    }

    private companion object {
        private const val TAG = "DiecastDiagnostics"
    }
}
