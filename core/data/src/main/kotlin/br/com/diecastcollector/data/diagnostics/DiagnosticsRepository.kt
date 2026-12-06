package br.com.diecastcollector.data.diagnostics

import java.io.OutputStream
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Borda que a tela de Ajustes usa; não expõe `DiagnosticEntry`. */
public interface DiagnosticsRepository {
    public suspend fun summary(): DiagnosticsSummary
    public suspend fun exportTo(output: OutputStream): ExportResult
}

@Singleton
public class DefaultDiagnosticsRepository @Inject constructor(
    private val store: DiagnosticsStore,
    private val logger: DiagnosticsLogger,
) : DiagnosticsRepository {

    override suspend fun summary(): DiagnosticsSummary =
        withContext(Dispatchers.IO) { store.summary() }

    override suspend fun exportTo(output: OutputStream): ExportResult =
        withContext(Dispatchers.IO) {
            val correlation = CorrelationId.new()
            logger.info(
                event = DiagnosticEvent.EXPORT_STARTED,
                correlationId = correlation,
                origin = DiagnosticOrigin.CORE_DATA,
                fields = mapOf(DiagnosticField.OPERATION to "export"),
            )
            val result = store.exportTo(output)
            when (result) {
                is ExportResult.Success -> logger.info(
                    event = DiagnosticEvent.EXPORT_SUCCEEDED,
                    correlationId = correlation,
                    origin = DiagnosticOrigin.CORE_DATA,
                    fields = mapOf(
                        DiagnosticField.EVENT_COUNT to result.eventCount.toString(),
                        DiagnosticField.EXPORT_BYTES to result.bytes.toString(),
                    ),
                )

                is ExportResult.Empty -> logger.info(
                    event = DiagnosticEvent.EXPORT_SUCCEEDED,
                    correlationId = correlation,
                    origin = DiagnosticOrigin.CORE_DATA,
                    fields = mapOf(DiagnosticField.EVENT_COUNT to "0"),
                )

                is ExportResult.Failure -> logger.warn(
                    event = DiagnosticEvent.EXPORT_FAILED,
                    correlationId = correlation,
                    origin = DiagnosticOrigin.CORE_DATA,
                    fields = mapOf(DiagnosticField.ERROR_CODE to result.reason.name),
                )
            }
            result
        }
}
