package br.com.diecastcollector.diagnostic

import android.app.ActivityManager
import android.content.Context
import android.os.Build
import br.com.diecastcollector.BuildConfig
import br.com.diecastcollector.data.diagnostics.CorrelationId
import br.com.diecastcollector.data.diagnostics.DiagnosticEvent
import br.com.diecastcollector.data.diagnostics.DiagnosticField
import br.com.diecastcollector.data.diagnostics.DiagnosticOrigin
import br.com.diecastcollector.data.diagnostics.DiagnosticsLogger
import br.com.diecastcollector.data.diagnostics.DiagnosticsStore
import br.com.diecastcollector.di.ApplicationScope
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.Instant
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/**
 * Sessão e recuperação de encerramento (Spec 015, D-12).
 *
 * Se a sessão anterior não gravou `APP_STOP`, a abertura registra `APP_UNCLEAN_EXIT`. Em
 * API 30+, `ApplicationExitInfo` acrescenta o motivo do sistema (crash, ANR, memória).
 * A leitura e a limpeza rodam fora da main thread.
 */
@Singleton
public class DiagnosticsSession @Inject constructor(
    @ApplicationContext private val context: Context,
    private val store: DiagnosticsStore,
    private val logger: DiagnosticsLogger,
    @ApplicationScope private val applicationScope: CoroutineScope,
) {

    public fun onStart(): Job = applicationScope.launch(Dispatchers.IO) {
            runCatching {
                val entries = store.readValidEntries().toList()
                val lastBoundary = entries.lastOrNull {
                    it.event == DiagnosticEvent.APP_START || it.event == DiagnosticEvent.APP_STOP
                }
                val lastStartAt = lastBoundary?.takeIf { it.event == DiagnosticEvent.APP_START }
                    ?.let { runCatching { Instant.parse(it.timestamp) }.getOrNull() }

                val correlation = CorrelationId.new()
                if (lastBoundary?.event == DiagnosticEvent.APP_START) {
                    logger.warn(
                        event = DiagnosticEvent.APP_UNCLEAN_EXIT,
                        correlationId = correlation,
                        origin = DiagnosticOrigin.APP,
                        fields = environment(),
                    )
                }
                logExitReasons(correlation, lastStartAt)
                store.prune()
                logger.info(
                    event = DiagnosticEvent.APP_START,
                    correlationId = correlation,
                    origin = DiagnosticOrigin.APP,
                    fields = environment(),
                )
            }
        }

    public fun onStop() {
        logger.info(
            event = DiagnosticEvent.APP_STOP,
            correlationId = CorrelationId.new(),
            origin = DiagnosticOrigin.APP,
            fields = environment(),
        )
    }

    private fun logExitReasons(correlation: CorrelationId, since: Instant?) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return
        val manager = context.getSystemService(ActivityManager::class.java) ?: return
        val sinceMillis = since?.toEpochMilli() ?: (System.currentTimeMillis() - DAY_MILLIS)
        runCatching {
            manager.getHistoricalProcessExitReasons(context.packageName, 0, 10)
                .filter { it.timestamp >= sinceMillis }
                .forEach { info ->
                    logger.warn(
                        event = DiagnosticEvent.APP_EXIT_REASON,
                        correlationId = correlation,
                        origin = DiagnosticOrigin.APP,
                        fields = mapOf(DiagnosticField.EXIT_REASON to info.reason.toString()),
                    )
                }
        }
    }

    private fun environment(): Map<DiagnosticField, String> = mapOf(
        DiagnosticField.APP_VERSION to BuildConfig.VERSION_NAME,
        DiagnosticField.API_LEVEL to Build.VERSION.SDK_INT.toString(),
        DiagnosticField.BUILD_TYPE to if (BuildConfig.DEBUG) "debug" else "release",
    )

    private companion object {
        private const val DAY_MILLIS = 24L * 60 * 60 * 1000
    }
}
