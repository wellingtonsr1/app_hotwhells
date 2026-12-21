package br.com.diecastcollector.data.diagnostics

import java.io.OutputStream
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import br.com.diecastcollector.domain.model.IntegrityState
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

public enum class DiagnosticLevelFilter { ALL, INFO, WARN, ERROR }

public sealed interface DiagnosticsPeriod {
    public data object All : DiagnosticsPeriod
    public data object Today : DiagnosticsPeriod
    public data object Last7Days : DiagnosticsPeriod
    public data object Last30Days : DiagnosticsPeriod
    public data class Custom(
        public val from: LocalDate? = null,
        public val to: LocalDate? = null,
    ) : DiagnosticsPeriod
}

public data class DiagnosticsFilter(
    public val level: DiagnosticLevelFilter = DiagnosticLevelFilter.ALL,
    public val period: DiagnosticsPeriod = DiagnosticsPeriod.All,
    public val category: DiagnosticCategory? = null,
)

public data class DiagnosticEventSummary(
    public val eventId: String,
    public val timestamp: String,
    public val instant: Instant?,
    public val level: DiagnosticLevel,
    public val category: DiagnosticCategory,
    public val origin: DiagnosticOrigin,
    public val eventCode: String,
    public val description: String,
)

public data class DiagnosticEventDetail(
    public val eventId: String,
    public val timestamp: String,
    public val instant: Instant?,
    public val level: DiagnosticLevel,
    public val category: DiagnosticCategory,
    public val origin: DiagnosticOrigin,
    public val eventCode: String,
    public val message: String?,
    public val exceptionType: String?,
    public val fields: Map<DiagnosticField, String>,
)

public data class DiagnosticsPage(
    public val items: List<DiagnosticEventSummary>,
    public val totalFound: Int,
    public val hasMore: Boolean,
)

public data class IntegrityLastRun(
    public val state: IntegrityState,
    public val checkedAt: Instant?,
    public val durationMs: Long?,
    public val issueCount: Int,
    public val violationCount: Int,
    public val missingPhotos: Int,
    public val orphanPhotos: Int,
    public val interrupted: Boolean,
)

public data class LastBackupState(
    public val checkedAt: Instant?,
    public val resultState: String?,
    public val validationChecks: String?,
    public val warningCount: Int,
    public val missingCount: Int,
)

public data class LastRestoreState(
    public val checkedAt: Instant?,
    public val mode: String?,
    public val resultState: String?,
    public val beforeCounts: String?,
    public val afterCounts: String?,
    public val restoredPhotos: Int?,
    public val warningCount: Int,
    public val preserved: Boolean?,
    public val interrupted: Boolean,
)

/** Borda que a tela de Ajustes usa; não expõe `DiagnosticEntry`. */
public interface DiagnosticsRepository {
    public suspend fun summary(): DiagnosticsSummary
    public suspend fun exportTo(output: OutputStream): ExportResult
    public suspend fun page(filter: DiagnosticsFilter, offset: Int, limit: Int): DiagnosticsPage
    public suspend fun detail(eventId: String): DiagnosticEventDetail?
    public suspend fun latestIntegrity(): IntegrityLastRun?
    public suspend fun latestBackup(): LastBackupState? = null
    public suspend fun latestRestore(): LastRestoreState? = null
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

    override suspend fun page(filter: DiagnosticsFilter, offset: Int, limit: Int): DiagnosticsPage =
        withContext(Dispatchers.IO) {
            val entries = store.readValidEntries().toList()
            val indexed = entries.mapIndexed { index, entry -> index to entry }
            val filtered = indexed.filter { (_, entry) -> matchesFilter(entry, filter) }
                .sortedWith(compareByDescending<Pair<Int, DiagnosticEntry>> { (_, entry) ->
                    runCatching { Instant.parse(entry.timestamp) }.getOrNull() ?: Instant.MIN
                }.thenByDescending { (index, _) -> index })
                .map { it.second }
            val total = filtered.size
            val items = filtered.drop(offset.coerceAtLeast(0)).take(limit.coerceAtLeast(1)).map { entry ->
                DiagnosticEventSummary(
                    eventId = entry.eventId,
                    timestamp = entry.timestamp,
                    instant = runCatching { Instant.parse(entry.timestamp) }.getOrNull(),
                    level = entry.level,
                    category = entry.category,
                    origin = entry.origin,
                    eventCode = entry.event.code,
                    description = entry.message ?: entry.event.code,
                )
            }
            DiagnosticsPage(
                items = items,
                totalFound = total,
                hasMore = offset + items.size < total,
            )
        }

    override suspend fun detail(eventId: String): DiagnosticEventDetail? =
        withContext(Dispatchers.IO) {
            store.readValidEntries().firstOrNull { it.eventId == eventId }?.let { entry ->
                DiagnosticEventDetail(
                    eventId = entry.eventId,
                    timestamp = entry.timestamp,
                    instant = runCatching { Instant.parse(entry.timestamp) }.getOrNull(),
                    level = entry.level,
                    category = entry.category,
                    origin = entry.origin,
                    eventCode = entry.event.code,
                    message = entry.message,
                    exceptionType = entry.exceptionType,
                    fields = entry.fields,
                )
            }
        }

    override suspend fun latestIntegrity(): IntegrityLastRun? = withContext(Dispatchers.IO) {
        val entries = store.readValidEntries().toList()
        val relevant = entries.filter { entry ->
            entry.fields[DiagnosticField.OPERATION] == "integrity_check" &&
                (entry.event == DiagnosticEvent.INTEGRITY_CHECK_STARTED ||
                    entry.event == DiagnosticEvent.INTEGRITY_CHECK_FINISHED ||
                    entry.event == DiagnosticEvent.INTEGRITY_CHECK_FAILED)
        }
        if (relevant.isEmpty()) return@withContext null
        val latest = relevant.maxByOrNull { runCatching { Instant.parse(it.timestamp) }.getOrNull() ?: Instant.MIN }!!
        val startedLatest = relevant.filter { it.event == DiagnosticEvent.INTEGRITY_CHECK_STARTED }
            .maxByOrNull { runCatching { Instant.parse(it.timestamp) }.getOrNull() ?: Instant.MIN }
        val finishedLatest = relevant.filter { it.event == DiagnosticEvent.INTEGRITY_CHECK_FINISHED || it.event == DiagnosticEvent.INTEGRITY_CHECK_FAILED }
            .maxByOrNull { runCatching { Instant.parse(it.timestamp) }.getOrNull() ?: Instant.MIN }
        val interrupted = startedLatest != null && (finishedLatest == null ||
            (runCatching { Instant.parse(startedLatest.timestamp) }.getOrNull() ?: Instant.MIN) >
                (runCatching { finishedLatest.timestamp }.getOrNull()?.let { Instant.parse(it) } ?: Instant.MIN))
        val source = if (interrupted) startedLatest!! else finishedLatest ?: latest
        val state = when {
            source.fields[DiagnosticField.RESULT_STATE]?.lowercase() == "intact" -> IntegrityState.INTACT
            source.fields[DiagnosticField.RESULT_STATE]?.lowercase() == "attention" -> IntegrityState.ATTENTION
            source.fields[DiagnosticField.RESULT_STATE]?.lowercase() == "failed" -> IntegrityState.FAILED
            source.fields[DiagnosticField.RESULT_STATE]?.lowercase() == "not_completed" -> IntegrityState.NOT_COMPLETED
            source.event == DiagnosticEvent.INTEGRITY_CHECK_FAILED -> IntegrityState.FAILED
            else -> IntegrityState.NOT_COMPLETED
        }
        IntegrityLastRun(
            state = state,
            checkedAt = runCatching { Instant.parse(source.timestamp) }.getOrNull(),
            durationMs = source.fields[DiagnosticField.DURATION_MS]?.toLongOrNull(),
            issueCount = source.fields[DiagnosticField.ISSUE_COUNT]?.toIntOrNull() ?: 0,
            violationCount = source.fields[DiagnosticField.VIOLATION_COUNT]?.toIntOrNull() ?: 0,
            missingPhotos = source.fields[DiagnosticField.MISSING_COUNT]?.toIntOrNull() ?: 0,
            orphanPhotos = source.fields[DiagnosticField.ORPHAN_COUNT]?.toIntOrNull() ?: 0,
            interrupted = interrupted,
        )
    }

    override suspend fun latestBackup(): LastBackupState? = withContext(Dispatchers.IO) {
        val entries = store.readValidEntries().toList()
        val relevant = entries.filter { it.fields[DiagnosticField.OPERATION] == "backup" }
        if (relevant.isEmpty()) return@withContext null
        val latestFinished = relevant.filter { it.event == DiagnosticEvent.OPERATION_FINISHED || it.event == DiagnosticEvent.BACKUP_FAILED }
            .maxByOrNull { runCatching { Instant.parse(it.timestamp) }.getOrNull() ?: Instant.MIN }
        val source = latestFinished ?: relevant.maxByOrNull { runCatching { Instant.parse(it.timestamp) }.getOrNull() ?: Instant.MIN }!!
        LastBackupState(
            checkedAt = runCatching { Instant.parse(source.timestamp) }.getOrNull(),
            resultState = source.fields[DiagnosticField.RESULT_STATE]
                ?: if (source.event == DiagnosticEvent.BACKUP_FAILED) "failure" else null,
            validationChecks = source.fields[DiagnosticField.VALIDATION_CHECKS],
            warningCount = source.fields[DiagnosticField.WARNING_COUNT]?.toIntOrNull() ?: 0,
            missingCount = source.fields[DiagnosticField.MISSING_COUNT]?.toIntOrNull() ?: 0,
        )
    }

    override suspend fun latestRestore(): LastRestoreState? = withContext(Dispatchers.IO) {
        val entries = store.readValidEntries().toList()
        val relevant = entries.filter { it.fields[DiagnosticField.OPERATION] == "restore" }
        if (relevant.isEmpty()) return@withContext null
        val startedLatest = relevant.filter { it.event == DiagnosticEvent.RESTORE_STARTED }
            .maxByOrNull { runCatching { Instant.parse(it.timestamp) }.getOrNull() ?: Instant.MIN }
        val finishedLatest = relevant.filter { it.event == DiagnosticEvent.OPERATION_FINISHED || it.event == DiagnosticEvent.RESTORE_FAILED }
            .maxByOrNull { runCatching { Instant.parse(it.timestamp) }.getOrNull() ?: Instant.MIN }
        val interrupted = startedLatest != null && (finishedLatest == null ||
            (runCatching { Instant.parse(startedLatest.timestamp) }.getOrNull() ?: Instant.MIN) >
                (runCatching { finishedLatest!!.timestamp }.getOrNull()?.let { Instant.parse(it) } ?: Instant.MIN))
        val source = if (interrupted) startedLatest!! else finishedLatest ?: startedLatest!!
        LastRestoreState(
            checkedAt = runCatching { Instant.parse(source.timestamp) }.getOrNull(),
            mode = source.fields[DiagnosticField.MODE],
            resultState = source.fields[DiagnosticField.RESULT_STATE]
                ?: when (source.event) {
                    DiagnosticEvent.RESTORE_FAILED -> "failure"
                    DiagnosticEvent.OPERATION_FINISHED ->
                        if (source.fields[DiagnosticField.STATUS] == "cancelled") "cancelled" else null
                    else -> null
                },
            beforeCounts = source.fields[DiagnosticField.ENTITY_COUNTS_BEFORE],
            afterCounts = source.fields[DiagnosticField.ENTITY_COUNTS_AFTER],
            restoredPhotos = source.fields[DiagnosticField.PHOTO_COUNT]?.toIntOrNull() ?: 0,
            warningCount = source.fields[DiagnosticField.WARNING_COUNT]?.toIntOrNull() ?: 0,
            preserved = source.fields[DiagnosticField.PRESERVED]?.toBooleanStrictOrNull(),
            interrupted = interrupted,
        )
    }

    private fun matchesFilter(entry: DiagnosticEntry, filter: DiagnosticsFilter): Boolean {
        val levelOk = when (filter.level) {
            DiagnosticLevelFilter.ALL -> true
            DiagnosticLevelFilter.INFO -> entry.level == DiagnosticLevel.DEBUG || entry.level == DiagnosticLevel.INFO
            DiagnosticLevelFilter.WARN -> entry.level == DiagnosticLevel.WARN
            DiagnosticLevelFilter.ERROR -> entry.level == DiagnosticLevel.ERROR || entry.level == DiagnosticLevel.FATAL
        }
        if (!levelOk) return false
        val categoryOk = filter.category == null || entry.category == filter.category
        if (!categoryOk) return false
        val instant = runCatching { Instant.parse(entry.timestamp) }.getOrNull()
        val today = LocalDate.now()
        val periodOk = when (filter.period) {
            DiagnosticsPeriod.All -> true
            DiagnosticsPeriod.Today -> instant?.atZone(ZoneId.systemDefault())?.toLocalDate() == today
            DiagnosticsPeriod.Last7Days -> instant != null && !instant.isBefore(Instant.now().minus(7, ChronoUnit.DAYS))
            DiagnosticsPeriod.Last30Days -> instant != null && !instant.isBefore(Instant.now().minus(30, ChronoUnit.DAYS))
            is DiagnosticsPeriod.Custom -> {
                val date = instant?.atZone(ZoneId.systemDefault())?.toLocalDate()
                val fromOk = filter.period.from == null || (date != null && !date.isBefore(filter.period.from))
                val toOk = filter.period.to == null || (date != null && !date.isAfter(filter.period.to))
                fromOk && toOk
            }
        }
        return periodOk
    }
}
