package br.com.diecastcollector.diagnostic

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import br.com.diecastcollector.data.diagnostics.CrashReportWriter
import br.com.diecastcollector.data.diagnostics.DiagnosticEvent
import br.com.diecastcollector.data.diagnostics.DiagnosticLevel
import br.com.diecastcollector.data.diagnostics.DiagnosticsStore
import java.io.File
import org.junit.After
import org.junit.Before
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class DiagnosticsCrashDeviceTest {

    private val context
        get() = InstrumentationRegistry.getInstrumentation().targetContext
    private lateinit var store: DiagnosticsStore

    @Before
    fun setUp() {
        cleanup()
        DiagnosticsDataSnapshot.seed(context)
        store = DiagnosticsStore(context)
    }

    @After
    fun tearDown() {
        DiagnosticsDataSnapshot.removeSeed(context)
        cleanup()
    }

    @Test
    fun crashNaThreadPrincipalTambemGravaFatal() {
        val before = DiagnosticsDataSnapshot.capture(context)
        val handler = CrashHandler(CrashReportWriter(store))
        var delegated = false
        handler.installForTest { _, _ -> delegated = true }

        handler.uncaughtException(
            android.os.Looper.getMainLooper().thread,
            IllegalArgumentException("main"),
        )

        val entry = store.readValidEntries().first { it.event == DiagnosticEvent.APP_CRASH }
        assertEquals(DiagnosticLevel.FATAL, entry.level)
        assertTrue(entry.fields.keys.any { it.key == "thread" })
        assertTrue(delegated)
        DiagnosticsDataSnapshot.assertUnchanged(context, before)
    }

    @Test
    fun crashEmThreadDeFundoGravaFatalEDeixaProcessoMorrer() {
        val before = DiagnosticsDataSnapshot.capture(context)
        val handler = CrashHandler(CrashReportWriter(store))
        val delegated = mutableListOf<Thread>()
        handler.installForTest { thread, _ -> delegated += thread }

        handler.uncaughtException(Thread("device-crash"), IllegalStateException("falha real"))

        val entry = store.readValidEntries().first { it.event == DiagnosticEvent.APP_CRASH }
        assertEquals(DiagnosticLevel.FATAL, entry.level)
        assertEquals(DiagnosticEvent.APP_CRASH, entry.event)
        assertTrue(entry.fields.keys.any { it.key == "thread" })
        assertEquals(listOf("device-crash"), delegated.map { it.name })
        DiagnosticsDataSnapshot.assertUnchanged(context, before)
    }

    private fun cleanup() {
        File(context.filesDir, DiagnosticsStore.DIRECTORY).deleteRecursively()
    }
}
