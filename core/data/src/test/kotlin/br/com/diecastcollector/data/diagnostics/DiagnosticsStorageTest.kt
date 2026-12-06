package br.com.diecastcollector.data.diagnostics

import com.google.common.truth.Truth.assertThat
import java.io.File
import java.time.Instant
import java.time.temporal.ChronoUnit
import java.util.UUID
import kotlinx.coroutines.launch
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class DiagnosticsStorageTest {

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
    fun rotacionaERespeitaOTetoDeDoisMegabytes() {
        repeat(8_000) { index ->
            store.append(entry(index))
        }

        val files = directory.listFiles().orEmpty().filter { it.isFile }
        assertThat(files.size).isAtMost(DiagnosticsStore.MAX_FILES)
        assertThat(files.sumOf { it.length() }).isAtMost(DiagnosticsStore.MAX_TOTAL_BYTES)
        assertThat(files.maxOfOrNull { it.length() } ?: 0)
            .isAtMost(DiagnosticsStore.MAX_FILE_BYTES + 500)
    }

    @Test
    fun removeArquivoMaisAntigoForaDaRetencao() {
        store.append(entry(1))
        val file = directory.listFiles()!!.single()
        file.setLastModified(
            Instant.now().minus(15, ChronoUnit.DAYS).toEpochMilli(),
        )

        store.prune()

        assertThat(file.exists()).isFalse()
    }

    @Test
    fun linhaTruncadaEhIgnoradaSemExcecao() {
        store.append(entry(1))
        directory.listFiles()!!.single().appendText("""{"schemaVersion":1,"eventId":""")

        val entries = store.readValidEntries().toList()

        assertThat(entries).hasSize(1)
        assertThat(store.summary().eventCount).isEqualTo(1)
    }

    @Test
    fun recriaDiretorioAusente() {
        directory.deleteRecursively()
        assertThat(store.append(entry(1))).isTrue()
        assertThat(directory.exists()).isTrue()
    }

    @Test
    fun appendSyncEscreveMesmoSemFila() {
        assertThat(store.appendSync(entry(1))).isTrue()
        assertThat(store.readValidEntries().toList()).hasSize(1)
    }

    @Test
    fun escritasConcorrentesNaoSePerdemNemCorrompemLinhas() = kotlinx.coroutines.runBlocking {
        kotlinx.coroutines.coroutineScope {
            repeat(4) { worker ->
                launch(kotlinx.coroutines.Dispatchers.IO) {
                    repeat(100) { index -> store.append(entry(worker * 100 + index)) }
                }
            }
        }

        assertThat(store.readValidEntries().toList()).hasSize(400)
    }

    @Test
    fun arquivoCorrompidoNaoImpedeNovoAppend() {
        directory.mkdirs()
        File(directory, "diagnostics-1.jsonl").writeText("lixo\n{quebrado")

        assertThat(store.append(entry(1))).isTrue()
        assertThat(store.readValidEntries().toList()).hasSize(1)
    }

    private fun entry(index: Int): DiagnosticEntry = DiagnosticEntry(
        eventId = UUID.randomUUID().toString(),
        timestamp = Instant.now().toString(),
        level = DiagnosticLevel.INFO,
        category = DiagnosticCategory.APP,
        origin = DiagnosticOrigin.APP,
        event = DiagnosticEvent.OPERATION_STARTED,
        correlationId = UUID.randomUUID().toString(),
        fields = mapOf(
            DiagnosticField.ROW_COUNT to index.toString(),
            DiagnosticField.OPERATION to "storage-test",
        ),
    )
}
