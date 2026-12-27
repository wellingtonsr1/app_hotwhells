package br.com.diecastcollector.data.diagnostics

import br.com.diecastcollector.data.db.AppDatabase
import br.com.diecastcollector.domain.model.IntegrityState
import com.google.common.truth.Truth.assertThat
import java.io.ByteArrayOutputStream
import java.io.File
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import java.util.UUID
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/**
 * Listagem, filtros, paginação, detalhe, estado vazio, privacidade e derivação dos
 * últimos resultados (Spec 033, T005/T014/T029, FR-001–FR-005, FR-009).
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class DiagnosticsListingTest {

    private lateinit var store: DiagnosticsStore
    private lateinit var repository: DefaultDiagnosticsRepository
    private lateinit var logger: DiagnosticsLogger
    private val directory: File
        get() = File(RuntimeEnvironment.getApplication().filesDir, DiagnosticsStore.DIRECTORY)

    @Before
    fun setUp() {
        directory.deleteRecursively()
        store = DiagnosticsStore(RuntimeEnvironment.getApplication())
        logger = DiagnosticsLogger(store)
        repository = DefaultDiagnosticsRepository(store, logger)
    }

    @After
    fun tearDown() {
        logger.close()
        directory.deleteRecursively()
    }

    @Test
    fun `lista do mais recente para o mais antigo com os filtros de nivel`() = runBlocking<Unit> {
        val now = Instant.now()
        append("recente", now.minus(10, ChronoUnit.MINUTES), DiagnosticLevel.INFO, DiagnosticCategory.APP)
        append("debug", now.minus(20, ChronoUnit.MINUTES), DiagnosticLevel.DEBUG, DiagnosticCategory.APP)
        append("aviso", now.minus(1, ChronoUnit.HOURS), DiagnosticLevel.WARN, DiagnosticCategory.DATA)
        append("erro", now.minus(2, ChronoUnit.HOURS), DiagnosticLevel.ERROR, DiagnosticCategory.IMPORT)
        append("fatal", now.minus(3, ChronoUnit.HOURS), DiagnosticLevel.FATAL, DiagnosticCategory.UI)
        append("antigo", now.minus(40, ChronoUnit.DAYS), DiagnosticLevel.INFO, DiagnosticCategory.APP)

        val all = repository.page(DiagnosticsFilter(), 0, 100)
        assertThat(all.items.map { it.description }).containsExactly(
            "recente", "debug", "aviso", "erro", "fatal", "antigo",
        ).inOrder()
        assertThat(all.totalFound).isEqualTo(6)

        val info = repository.page(DiagnosticsFilter(level = DiagnosticLevelFilter.INFO), 0, 100)
        assertThat(info.items.map { it.description }).containsExactly("recente", "debug", "antigo")

        val warn = repository.page(DiagnosticsFilter(level = DiagnosticLevelFilter.WARN), 0, 100)
        assertThat(warn.items.map { it.description }).containsExactly("aviso")

        val error = repository.page(DiagnosticsFilter(level = DiagnosticLevelFilter.ERROR), 0, 100)
        assertThat(error.items.map { it.description }).containsExactly("erro", "fatal")
    }

    @Test
    fun `filtra por categoria e por periodo`() = runBlocking<Unit> {
        val now = Instant.now()
        val today = now.atZone(ZoneId.systemDefault()).toLocalDate()
        append("hoje", now, DiagnosticLevel.INFO, DiagnosticCategory.APP)
        append("sete dias", now.minus(3, ChronoUnit.DAYS), DiagnosticLevel.INFO, DiagnosticCategory.APP)
        append("trinta dias", now.minus(10, ChronoUnit.DAYS), DiagnosticLevel.INFO, DiagnosticCategory.DATA)
        append("mais de trinta", now.minus(40, ChronoUnit.DAYS), DiagnosticLevel.INFO, DiagnosticCategory.DATA)

        val category = repository.page(DiagnosticsFilter(category = DiagnosticCategory.DATA), 0, 100)
        assertThat(category.items.map { it.description })
            .containsExactly("trinta dias", "mais de trinta")

        val todayPage = repository.page(DiagnosticsFilter(period = DiagnosticsPeriod.Today), 0, 100)
        assertThat(todayPage.items.map { it.description }).containsExactly("hoje")

        val last7 = repository.page(DiagnosticsFilter(period = DiagnosticsPeriod.Last7Days), 0, 100)
        assertThat(last7.items.map { it.description }).containsExactly("hoje", "sete dias")

        val last30 = repository.page(DiagnosticsFilter(period = DiagnosticsPeriod.Last30Days), 0, 100)
        assertThat(last30.items.map { it.description }).containsExactly("hoje", "sete dias", "trinta dias")

        val custom = repository.page(
            DiagnosticsFilter(
                period = DiagnosticsPeriod.Custom(
                    from = today.minusDays(12),
                    to = today.minusDays(2),
                ),
            ),
            0,
            100,
        )
        assertThat(custom.items.map { it.description }).containsExactly("sete dias", "trinta dias")

        val emptyCustom = repository.page(
            DiagnosticsFilter(
                period = DiagnosticsPeriod.Custom(
                    from = LocalDate.of(2000, 1, 1),
                    to = LocalDate.of(2000, 1, 2),
                ),
            ),
            0,
            100,
        )
        assertThat(emptyCustom.totalFound).isEqualTo(0)
        assertThat(emptyCustom.items).isEmpty()
    }

    @Test
    fun `pagina de cem em cem e informa o total encontrado`() = runBlocking<Unit> {
        val now = Instant.now()
        repeat(105) { index ->
            append("evento-$index", now.minus(index.toLong(), ChronoUnit.MINUTES), DiagnosticLevel.INFO, DiagnosticCategory.APP)
        }

        val first = repository.page(DiagnosticsFilter(), 0, 100)
        val second = repository.page(DiagnosticsFilter(), 100, 100)
        val third = repository.page(DiagnosticsFilter(), 200, 100)

        assertThat(first.items).hasSize(100)
        assertThat(first.totalFound).isEqualTo(105)
        assertThat(first.hasMore).isTrue()
        assertThat(second.items).hasSize(5)
        assertThat(second.totalFound).isEqualTo(105)
        assertThat(second.hasMore).isFalse()
        assertThat(third.items).isEmpty()
        assertThat(third.totalFound).isEqualTo(105)
        assertThat(first.items.map { it.eventId } + second.items.map { it.eventId })
            .containsNoDuplicates()
    }

    @Test
    fun `estado vazio devolve pagina e resumo zerados`() = runBlocking<Unit> {
        val page = repository.page(DiagnosticsFilter(), 0, 100)
        val summary = repository.summary()

        assertThat(page.items).isEmpty()
        assertThat(page.totalFound).isEqualTo(0)
        assertThat(page.hasMore).isFalse()
        assertThat(summary.eventCount).isEqualTo(0)
        assertThat(summary.errorCount).isEqualTo(0)
        assertThat(summary.warningCount).isEqualTo(0)
        assertThat(summary.newestTimestamp).isNull()
        assertThat(summary.oldestTimestamp).isNull()
    }

    @Test
    fun `detalhe mostra apenas campos permitidos e evento expirado devolve nulo`() = runBlocking<Unit> {
        val now = Instant.now()
        val id = append(
            "detalhe",
            now,
            DiagnosticLevel.ERROR,
            DiagnosticCategory.BACKUP,
            fields = mapOf(
                DiagnosticField.OPERATION to "backup",
                DiagnosticField.RESULT_STATE to "failure",
                DiagnosticField.SCHEMA_VERSION to AppDatabase.VERSION.toString(),
            ),
        )

        val detail = repository.detail(id)

        assertThat(detail).isNotNull()
        assertThat(detail!!.eventId).isEqualTo(id)
        assertThat(detail.category).isEqualTo(DiagnosticCategory.BACKUP)
        assertThat(detail.fields[DiagnosticField.OPERATION]).isEqualTo("backup")
        assertThat(detail.fields[DiagnosticField.RESULT_STATE]).isEqualTo("failure")
        assertThat(detail.fields.keys).containsExactly(
            DiagnosticField.OPERATION,
            DiagnosticField.RESULT_STATE,
            DiagnosticField.SCHEMA_VERSION,
        )
        assertThat(repository.detail("evento-que-nao-existe")).isNull()

        // Retenção: o arquivo some e o detalhe passa a devolver nulo, sem erro.
        directory.listFiles()!!.forEach { it.delete() }
        assertThat(repository.detail(id)).isNull()
    }

    @Test
    fun `resumo conta erros incluindo fatais e avisos`() = runBlocking<Unit> {
        val now = Instant.now()
        append("info", now.minus(5, ChronoUnit.MINUTES), DiagnosticLevel.INFO, DiagnosticCategory.APP)
        append("warn", now.minus(4, ChronoUnit.MINUTES), DiagnosticLevel.WARN, DiagnosticCategory.DATA)
        append("error", now.minus(3, ChronoUnit.MINUTES), DiagnosticLevel.ERROR, DiagnosticCategory.DATA)
        append("fatal", now.minus(2, ChronoUnit.MINUTES), DiagnosticLevel.FATAL, DiagnosticCategory.DATA)

        val summary = repository.summary()

        assertThat(summary.eventCount).isEqualTo(4)
        assertThat(summary.errorCount).isEqualTo(2)
        assertThat(summary.warningCount).isEqualTo(1)
        assertThat(summary.newestTimestamp).isEqualTo(now.minus(2, ChronoUnit.MINUTES))
        assertThat(summary.oldestTimestamp).isEqualTo(now.minus(5, ChronoUnit.MINUTES))
    }

    @Test
    fun `exportacao traz os mesmos eventos da listagem e nao vaza dados sensiveis`() = runBlocking<Unit> {
        val now = Instant.now()
        append("visivel", now, DiagnosticLevel.INFO, DiagnosticCategory.APP)
        val output = ByteArrayOutputStream()
        val listedBefore = repository.page(DiagnosticsFilter(), 0, 100).totalFound

        val result = repository.exportTo(output)
        val text = output.toString(Charsets.UTF_8.name())

        assertThat(result).isInstanceOf(ExportResult.Success::class.java)
        val success = result as ExportResult.Success
        // A própria exportação registra EXPORT_STARTED; o arquivo traz os mesmos eventos da fonte.
        val exportedEvents = Regex("\"eventId\"").findAll(text).count()
        assertThat(exportedEvents).isEqualTo(success.eventCount)
        assertThat(success.eventCount).isAtLeast(listedBefore)
        assertThat(text).contains("visivel")
        assertThat(text).doesNotContain("R$")
        assertThat(text).doesNotContain("preco")
        assertThat(text).doesNotContain("observacao")
    }

    @Test
    fun `deriva a ultima verificacao de integridade e marca interrupcao sem fim`() = runBlocking<Unit> {
        assertThat(repository.latestIntegrity()).isNull()

        val now = Instant.now()
        appendIntegrity(DiagnosticEvent.INTEGRITY_CHECK_STARTED, now.minus(10, ChronoUnit.MINUTES), null)
        appendIntegrity(
            DiagnosticEvent.INTEGRITY_CHECK_FINISHED,
            now.minus(9, ChronoUnit.MINUTES),
            mapOf(
                DiagnosticField.RESULT_STATE to "intact",
                DiagnosticField.ISSUE_COUNT to "0",
                DiagnosticField.DURATION_MS to "45",
            ),
        )
        val intact = repository.latestIntegrity()
        assertThat(intact!!.state).isEqualTo(IntegrityState.INTACT)
        assertThat(intact.interrupted).isFalse()
        assertThat(intact.durationMs).isEqualTo(45)

        appendIntegrity(
            DiagnosticEvent.INTEGRITY_CHECK_FINISHED,
            now.minus(8, ChronoUnit.MINUTES),
            mapOf(
                DiagnosticField.RESULT_STATE to "failed",
                DiagnosticField.ISSUE_COUNT to "2",
                DiagnosticField.VIOLATION_COUNT to "1",
                DiagnosticField.MISSING_COUNT to "1",
            ),
        )
        val failed = repository.latestIntegrity()
        assertThat(failed!!.state).isEqualTo(IntegrityState.FAILED)
        assertThat(failed.issueCount).isEqualTo(2)
        assertThat(failed.violationCount).isEqualTo(1)
        assertThat(failed.missingPhotos).isEqualTo(1)

        // Início mais recente sem fim: verificação interrompida, nunca íntegra.
        appendIntegrity(DiagnosticEvent.INTEGRITY_CHECK_STARTED, now.minus(1, ChronoUnit.MINUTES), null)
        val interrupted = repository.latestIntegrity()
        assertThat(interrupted!!.state).isEqualTo(IntegrityState.NOT_COMPLETED)
        assertThat(interrupted.interrupted).isTrue()
    }

    @Test
    fun `deriva o ultimo backup validado e a ultima restauracao`() = runBlocking<Unit> {
        assertThat(repository.latestBackup()).isNull()
        assertThat(repository.latestRestore()).isNull()

        val now = Instant.now()
        append(
            "backup ok",
            now.minus(5, ChronoUnit.MINUTES),
            DiagnosticLevel.INFO,
            DiagnosticCategory.BACKUP,
            event = DiagnosticEvent.OPERATION_FINISHED,
            fields = mapOf(
                DiagnosticField.OPERATION to "backup",
                DiagnosticField.RESULT_STATE to "validated",
                DiagnosticField.VALIDATION_CHECKS to "FORMAT:OK SCHEMA:OK PHOTOS:WARN",
                DiagnosticField.SCHEMA_VERSION to AppDatabase.VERSION.toString(),
                DiagnosticField.WARNING_COUNT to "1",
                DiagnosticField.MISSING_COUNT to "1",
            ),
        )
        val backup = repository.latestBackup()
        assertThat(backup).isNotNull()
        assertThat(backup!!.resultState).isEqualTo("validated")
        assertThat(backup.validationChecks).contains("FORMAT:OK")
        assertThat(backup.warningCount).isEqualTo(1)
        assertThat(backup.missingCount).isEqualTo(1)

        append(
            "restore ok",
            now.minus(4, ChronoUnit.MINUTES),
            DiagnosticLevel.INFO,
            DiagnosticCategory.BACKUP,
            event = DiagnosticEvent.OPERATION_FINISHED,
            fields = mapOf(
                DiagnosticField.OPERATION to "restore",
                DiagnosticField.MODE to "merge",
                DiagnosticField.RESULT_STATE to "success",
                DiagnosticField.ENTITY_COUNTS_BEFORE to "exemplars:1",
                DiagnosticField.ENTITY_COUNTS_AFTER to "exemplars:2",
                DiagnosticField.PHOTO_COUNT to "2",
                DiagnosticField.WARNING_COUNT to "0",
                DiagnosticField.PRESERVED to "true",
            ),
        )
        val restore = repository.latestRestore()
        assertThat(restore!!.mode).isEqualTo("merge")
        assertThat(restore.resultState).isEqualTo("success")
        assertThat(restore.beforeCounts).isEqualTo("exemplars:1")
        assertThat(restore.afterCounts).isEqualTo("exemplars:2")
        assertThat(restore.restoredPhotos).isEqualTo(2)
        assertThat(restore.preserved).isTrue()
        assertThat(restore.interrupted).isFalse()

        append(
            "restore cancelado",
            now.minus(3, ChronoUnit.MINUTES),
            DiagnosticLevel.INFO,
            DiagnosticCategory.BACKUP,
            event = DiagnosticEvent.OPERATION_FINISHED,
            fields = mapOf(
                DiagnosticField.OPERATION to "restore",
                DiagnosticField.MODE to "replace",
                DiagnosticField.STATUS to "cancelled",
                DiagnosticField.RESULT_STATE to "cancelled",
                DiagnosticField.PRESERVED to "true",
            ),
        )
        val cancelled = repository.latestRestore()
        assertThat(cancelled!!.resultState).isEqualTo("cancelled")
        assertThat(cancelled.mode).isEqualTo("replace")
        assertThat(cancelled.preserved).isTrue()

        // Só início, sem conclusão: interrompida.
        append(
            "restore iniciado",
            now.minus(1, ChronoUnit.MINUTES),
            DiagnosticLevel.INFO,
            DiagnosticCategory.BACKUP,
            event = DiagnosticEvent.RESTORE_STARTED,
            fields = mapOf(
                DiagnosticField.OPERATION to "restore",
                DiagnosticField.MODE to "replace",
            ),
        )
        val interrupted = repository.latestRestore()
        assertThat(interrupted!!.interrupted).isTrue()
    }

    private fun append(
        description: String,
        timestamp: Instant,
        level: DiagnosticLevel,
        category: DiagnosticCategory,
        event: DiagnosticEvent = DiagnosticEvent.OPERATION_STARTED,
        fields: Map<DiagnosticField, String> = emptyMap(),
    ): String {
        val id = UUID.randomUUID().toString()
        val entry = DiagnosticEntry(
            eventId = id,
            timestamp = timestamp.toString(),
            level = level,
            category = category,
            origin = DiagnosticOrigin.APP,
            event = event,
            correlationId = UUID.randomUUID().toString(),
            fields = fields,
            message = description,
        )
        check(store.append(entry))
        return id
    }

    private fun appendIntegrity(
        event: DiagnosticEvent,
        timestamp: Instant,
        fields: Map<DiagnosticField, String>?,
    ) {
        append(
            description = event.code,
            timestamp = timestamp,
            level = if (event == DiagnosticEvent.INTEGRITY_CHECK_FAILED) DiagnosticLevel.ERROR else DiagnosticLevel.INFO,
            category = DiagnosticCategory.DATA,
            event = event,
            fields = (fields ?: emptyMap()) + (DiagnosticField.OPERATION to "integrity_check"),
        )
    }
}
