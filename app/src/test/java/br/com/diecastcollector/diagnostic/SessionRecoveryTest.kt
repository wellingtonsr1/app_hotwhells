package br.com.diecastcollector.diagnostic

import br.com.diecastcollector.data.diagnostics.DiagnosticCategory
import br.com.diecastcollector.data.diagnostics.DiagnosticEntry
import br.com.diecastcollector.data.diagnostics.DiagnosticEvent
import br.com.diecastcollector.data.diagnostics.DiagnosticLevel
import br.com.diecastcollector.data.diagnostics.DiagnosticOrigin
import br.com.diecastcollector.data.diagnostics.DiagnosticsLogger
import br.com.diecastcollector.data.diagnostics.DiagnosticsStore
import com.google.common.truth.Truth.assertThat
import android.content.ContextWrapper
import java.io.File
import java.time.Instant
import java.util.UUID
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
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
class SessionRecoveryTest {

    private val application get() = RuntimeEnvironment.getApplication()
    private lateinit var testFilesDir: File
    private lateinit var store: DiagnosticsStore
    private lateinit var logger: DiagnosticsLogger
    private lateinit var session: DiagnosticsSession

    @Before
    fun setUp() {
        testFilesDir = File(application.cacheDir, "session-${UUID.randomUUID()}").apply { mkdirs() }
        val context = object : ContextWrapper(application) {
            override fun getFilesDir(): File = testFilesDir
        }
        store = DiagnosticsStore(context)
        logger = DiagnosticsLogger(store)
        session = DiagnosticsSession(
            context = context,
            store = store,
            logger = logger,
            applicationScope = CoroutineScope(Dispatchers.Unconfined),
        )
    }

    @After
    fun tearDown() {
        logger.close()
        testFilesDir.deleteRecursively()
    }

    @Test
    fun sessaoSemStopRegistraEncerramentoNaoLimpoEAbreNova() = runBlocking {
        store.appendSync(entry(DiagnosticEvent.APP_START, UUID.randomUUID().toString()))

        session.onStart().join()
        logger.flush()
        val events = store.readValidEntries().map { it.event }.toList()
        assertThat(events).containsAtLeast(
            DiagnosticEvent.APP_UNCLEAN_EXIT,
            DiagnosticEvent.APP_START,
        )
        Unit
    }

    @Test
    fun sessaoEncerradaNormalmenteNaoEMarcadaComoSuja() = runBlocking {
        store.appendSync(entry(DiagnosticEvent.APP_START, UUID.randomUUID().toString()))
        store.appendSync(entry(DiagnosticEvent.APP_STOP, UUID.randomUUID().toString()))

        session.onStart().join()
        logger.flush()
        assertThat(store.readValidEntries().map { it.event }.toList())
            .doesNotContain(DiagnosticEvent.APP_UNCLEAN_EXIT)
        Unit
    }

    @Test
    @Config(sdk = [29])
    fun apiSemApplicationExitInfoNaoQuebraARecuperacao() = runBlocking {
        store.appendSync(entry(DiagnosticEvent.APP_START, UUID.randomUUID().toString()))

        session.onStart().join()
        logger.flush()
        assertThat(store.readValidEntries().map { it.event }.toList())
            .contains(DiagnosticEvent.APP_START)
        Unit
    }

    @Test
    fun stopGravaEventoDeEncerramento() = runBlocking {
        session.onStop()
        logger.flush()

        assertThat(store.readValidEntries().map { it.event }.toList())
            .contains(DiagnosticEvent.APP_STOP)
        Unit
    }

    private fun entry(event: DiagnosticEvent, correlation: String) = DiagnosticEntry(
        eventId = UUID.randomUUID().toString(),
        timestamp = Instant.now().toString(),
        level = DiagnosticLevel.INFO,
        category = DiagnosticCategory.APP,
        origin = DiagnosticOrigin.APP,
        event = event,
        correlationId = correlation,
    )

}
