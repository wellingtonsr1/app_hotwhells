package br.com.diecastcollector.diagnostic

import android.content.ContextWrapper
import br.com.diecastcollector.data.diagnostics.CrashReportWriter
import br.com.diecastcollector.data.diagnostics.DiagnosticEvent
import br.com.diecastcollector.data.diagnostics.DiagnosticLevel
import br.com.diecastcollector.data.diagnostics.DiagnosticsStore
import com.google.common.truth.Truth.assertThat
import java.io.File
import java.util.UUID
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class CrashHandlerTest {

    private val application get() = RuntimeEnvironment.getApplication()
    private lateinit var testFilesDir: File
    private lateinit var context: ContextWrapper
    private lateinit var store: DiagnosticsStore
    private lateinit var handler: CrashHandler
    private val delegated = mutableListOf<Thread>()

    @Before
    fun setUp() {
        // Diretório próprio por teste: não compartilha `filesDir/diagnostics` com os demais
        // testes do processo, que podem limpar ou escrever no mesmo caminho.
        testFilesDir = File(application.cacheDir, "crash-handler-${UUID.randomUUID()}").apply { mkdirs() }
        context = object : ContextWrapper(application) {
            override fun getFilesDir(): File = testFilesDir
        }
        cleanup()
        store = DiagnosticsStore(context)
        handler = CrashHandler(CrashReportWriter(store))
        handler.installForTest { thread, _ -> delegated += thread }
    }

    @After
    fun tearDown() {
        cleanup()
        testFilesDir.deleteRecursively()
    }

    @Test
    fun instalacaoEhIdempotenteEPreservaOHandlerAnterior() {
        val original = Thread.getDefaultUncaughtExceptionHandler()
        val previous = Thread.UncaughtExceptionHandler { _, _ -> }
        val fresh = CrashHandler(CrashReportWriter(store))
        try {
            Thread.setDefaultUncaughtExceptionHandler(previous)
            fresh.install()
            fresh.install()
            assertThat(Thread.getDefaultUncaughtExceptionHandler()).isSameInstanceAs(fresh)
        } finally {
            Thread.setDefaultUncaughtExceptionHandler(original)
        }
    }

    @Test
    fun registraFatalComCorrelacaoEDelegaUmaVez() {
        val error = IllegalStateException("senha=SENTINELA-SENHA")
        val thread = Thread("main-crash-test")

        handler.uncaughtException(thread, error)

        val entry = store.readValidEntries().first { it.event == DiagnosticEvent.APP_CRASH }
        assertThat(entry.level).isEqualTo(DiagnosticLevel.FATAL)
        assertThat(entry.event).isEqualTo(DiagnosticEvent.APP_CRASH)
        assertThat(entry.occurrenceId).isNotNull()
        assertThat(entry.correlationId).isNotEmpty()
        assertThat(entry.fields.keys.map { it.key }).contains("thread")
        assertThat(entry.message).doesNotContain("SENTINELA-SENHA")
        assertThat(delegated).containsExactly(thread)
    }

    @Test
    fun reentranciaNaoDuplicaRegistroMasDelega() {
        val thread = Thread("reentrant")
        handler.uncaughtException(thread, IllegalStateException("primeira"))
        handler.uncaughtException(thread, IllegalStateException("segunda"))

        assertThat(store.readValidEntries().filter { it.event == DiagnosticEvent.APP_CRASH }.toList())
            .hasSize(1)
        assertThat(delegated).hasSize(2)
    }

    @Test
    fun falhaDeEscritaAindaDelegaEContinuaVivo() {
        // Diretório de diagnóstico é um arquivo, então a escrita falha.
        val root = File(context.filesDir, DiagnosticsStore.DIRECTORY)
        root.deleteRecursively()
        root.parentFile?.mkdirs()
        root.writeText("bloqueado")
        val thread = Thread("write-fail")

        handler.uncaughtException(thread, IllegalStateException("falha"))

        assertThat(delegated).containsExactly(thread)
        root.delete()
    }

    private fun cleanup() {
        File(context.filesDir, DiagnosticsStore.DIRECTORY).deleteRecursively()
    }
}
