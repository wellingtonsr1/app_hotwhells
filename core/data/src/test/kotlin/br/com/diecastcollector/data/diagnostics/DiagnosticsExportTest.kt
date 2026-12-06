package br.com.diecastcollector.data.diagnostics

import com.google.common.truth.Truth.assertThat
import java.io.ByteArrayOutputStream
import java.io.File
import java.time.Instant
import java.util.UUID
import org.json.JSONObject
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class DiagnosticsExportTest {

    private lateinit var store: DiagnosticsStore
    private val directory: File
        get() = File(RuntimeEnvironment.getApplication().filesDir, DiagnosticsStore.DIRECTORY)

    @Before
    fun setUp() {
        directory.deleteRecursively()
        store = DiagnosticsStore(RuntimeEnvironment.getApplication())
    }

    @After
    fun tearDown() {
        directory.deleteRecursively()
    }

    @Test
    fun exportaMetadadosEEventosPreservandoCorrelacao() {
        val correlation = UUID.randomUUID().toString()
        store.append(entry(DiagnosticEvent.APP_START, correlation))
        store.append(entry(DiagnosticEvent.APP_CRASH, correlation, level = DiagnosticLevel.FATAL))
        val output = ByteArrayOutputStream()

        val result = store.exportTo(output)
        val lines = output.toString(Charsets.UTF_8.name()).trim().lines()

        assertThat(result).isInstanceOf(ExportResult.Success::class.java)
        assertThat((result as ExportResult.Success).eventCount).isEqualTo(2)
        val header = JSONObject(lines.first())
        assertThat(header.getString("type")).isEqualTo("export")
        assertThat(header.getInt("schemaVersion")).isEqualTo(1)
        assertThat(lines).hasSize(3)
        assertThat(lines.drop(1).map { JSONObject(it).getString("correlationId") })
            .containsExactly(correlation, correlation)
    }

    @Test
    fun arquivoAdulteradoNaoExportaPrecoNemNota() {
        store.append(entry(DiagnosticEvent.APP_START, UUID.randomUUID().toString()))
        val file = directory.listFiles()!!.single()
        file.appendText(
            """{"schemaVersion":1,"eventId":"${UUID.randomUUID()}","timestamp":"${Instant.now()}","level":"INFO","category":"APP","origin":"APP","event":"APP_START","correlationId":"${UUID.randomUUID()}","fields":{"preco":"999999","nota":"SENTINELA-NOTA","rowCount":"1"}}""" + "\n",
        )
        val output = ByteArrayOutputStream()

        store.exportTo(output)
        val text = output.toString(Charsets.UTF_8.name())

        assertThat(text).doesNotContain("999999")
        assertThat(text).doesNotContain("SENTINELA-NOTA")
        assertThat(text).contains("rowCount")
    }

    @Test
    fun falhaDeEscritaRetornaFailureSemExcecao() {
        store.append(entry(DiagnosticEvent.APP_START, UUID.randomUUID().toString()))
        val failing = object : java.io.OutputStream() {
            override fun write(b: Int) {
                throw java.io.IOException("sem espaço")
            }
        }

        val result = store.exportTo(failing)

        assertThat(result).isEqualTo(ExportResult.Failure(ExportFailure.WRITE_FAILED))
    }

    @Test
    fun repositorioRegistraInicioEFimDaExportacao() = kotlinx.coroutines.runBlocking {
        store.append(entry(DiagnosticEvent.APP_START, UUID.randomUUID().toString()))
        val logger = DiagnosticsLogger(store)
        val repository = DefaultDiagnosticsRepository(store, logger)

        val result = repository.exportTo(ByteArrayOutputStream())
        logger.flush()

        assertThat(result).isInstanceOf(ExportResult.Success::class.java)
        assertThat(store.readValidEntries().map { it.event }.toList())
            .containsAtLeast(DiagnosticEvent.EXPORT_STARTED, DiagnosticEvent.EXPORT_SUCCEEDED)
        logger.close()
        Unit
    }

    @Test
    fun exportacaoSemEventosAindaGeraCabecalho() {
        val output = ByteArrayOutputStream()

        val result = store.exportTo(output)

        assertThat(result).isEqualTo(ExportResult.Empty)
        assertThat(output.toString(Charsets.UTF_8.name()).trim().lines()).hasSize(1)
        assertThat(JSONObject(output.toString(Charsets.UTF_8.name())).getString("type"))
            .isEqualTo("export")
    }

    private fun entry(
        event: DiagnosticEvent,
        correlation: String,
        level: DiagnosticLevel = DiagnosticLevel.INFO,
    ): DiagnosticEntry = DiagnosticEntry(
        eventId = UUID.randomUUID().toString(),
        timestamp = Instant.now().toString(),
        level = level,
        category = DiagnosticCategory.APP,
        origin = DiagnosticOrigin.APP,
        event = event,
        correlationId = correlation,
        fields = mapOf(
            DiagnosticField.APP_VERSION to "0.1.0",
            DiagnosticField.API_LEVEL to "33",
        ),
    )
}
