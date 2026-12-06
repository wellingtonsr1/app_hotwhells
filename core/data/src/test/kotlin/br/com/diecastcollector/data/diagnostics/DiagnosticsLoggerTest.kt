package br.com.diecastcollector.data.diagnostics

import com.google.common.truth.Truth.assertThat
import java.io.File
import java.time.Instant
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class DiagnosticsLoggerTest {

    private lateinit var store: DiagnosticsStore
    private lateinit var logger: DiagnosticsLogger

    @Before
    fun setUp() {
        cleanup()
        store = DiagnosticsStore(RuntimeEnvironment.getApplication())
        logger = DiagnosticsLogger(store)
    }

    @After
    fun tearDown() {
        logger.close()
        cleanup()
    }

    @Test
    fun gravaCamposObrigatoriosComTimestampUtc() = runBlocking {
        val correlation = CorrelationId.new()
        logger.info(
            DiagnosticEvent.APP_START,
            correlation,
            fields = mapOf(
                DiagnosticField.APP_VERSION to "0.1.0",
                DiagnosticField.API_LEVEL to "33",
            ),
        )
        logger.flush()

        val entry = store.readValidEntries().last()
        assertThat(entry.level).isEqualTo(DiagnosticLevel.INFO)
        assertThat(entry.category).isEqualTo(DiagnosticCategory.APP)
        assertThat(entry.event).isEqualTo(DiagnosticEvent.APP_START)
        assertThat(entry.correlationId).isEqualTo(correlation.value)
        assertThat(entry.eventId).isNotEmpty()
        assertThat(Instant.parse(entry.timestamp)).isNotNull()
        assertThat(entry.fields[DiagnosticField.APP_VERSION]).isEqualTo("0.1.0")
    }

    @Test
    fun todosOsNiveisSaoAceitos() = runBlocking {
        val correlation = CorrelationId.new()
        DiagnosticLevel.entries.forEach { level ->
            logger.log(level, DiagnosticCategory.APP, DiagnosticEvent.OPERATION_STARTED, correlation)
        }
        logger.flush()

        assertThat(store.readValidEntries().map { it.level }.toList())
            .containsExactlyElementsIn(DiagnosticLevel.entries.toList())
        Unit
    }

    @Test
    fun eventIdEhUnicoPorEvento() = runBlocking {
        val correlation = CorrelationId.new()
        repeat(20) {
            logger.info(DiagnosticEvent.OPERATION_STARTED, correlation)
        }
        logger.flush()

        assertThat(store.readValidEntries().map { it.eventId }.toList())
            .containsNoDuplicates()
    }

    @Test
    fun campoForaDaAllowlistEhDescartadoComEventoDeRejeicao() = runBlocking {
        val correlation = CorrelationId.new()
        logger.info(
            DiagnosticEvent.IMPORT_STARTED,
            correlation,
            fields = mapOf(DiagnosticField.OPERATION to "preco=999999"),
        )
        logger.flush()

        val entries = store.readValidEntries().toList()
        assertThat(entries.map { it.event })
            .contains(DiagnosticEvent.DIAGNOSTICS_FIELD_REJECTED)
        assertThat(entries.flatMap { it.fields.values }).doesNotContain("preco=999999")
    }

    @Test
    fun excecaoNaoLevaSegredoParaOMensagemNemStack() = runBlocking {
        val correlation = CorrelationId.new()
        logger.error(
            DiagnosticEvent.OPERATION_FAILED,
            correlation,
            cause = IllegalStateException("senha=SENTINELA-SENHA token=SENTINELA-TOKEN"),
        )
        logger.flush()

        val entry = store.readValidEntries().last()
        assertThat(entry.level).isEqualTo(DiagnosticLevel.ERROR)
        assertThat(entry.message).doesNotContain("SENTINELA-SENHA")
        assertThat(entry.message).doesNotContain("SENTINELA-TOKEN")
        assertThat(entry.stack).doesNotContain("SENTINELA-SENHA")
        assertThat(entry.exceptionType).isEqualTo("java.lang.IllegalStateException")
    }

    @Test
    fun summaryContaEventosERetornaMaisAntigo() = runBlocking {
        val correlation = CorrelationId.new()
        repeat(3) { logger.info(DiagnosticEvent.APP_START, correlation) }
        logger.flush()

        val summary = store.summary()
        assertThat(summary.eventCount).isEqualTo(3)
        assertThat(summary.oldestTimestamp).isNotNull()
        assertThat(summary.totalBytes).isGreaterThan(0)
    }

    private fun cleanup() {
        File(RuntimeEnvironment.getApplication().filesDir, DiagnosticsStore.DIRECTORY)
            .deleteRecursively()
    }
}
