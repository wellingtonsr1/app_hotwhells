package br.com.diecastcollector.benchmark

import android.os.SystemClock
import android.util.Log
import android.widget.EditText
import androidx.benchmark.macro.BaselineProfileMode
import androidx.benchmark.macro.CompilationMode
import androidx.benchmark.macro.FrameTimingMetric
import androidx.benchmark.macro.MacrobenchmarkScope
import androidx.benchmark.macro.junit4.MacrobenchmarkRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.uiautomator.By
import androidx.test.uiautomator.BySelector
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.Until
import org.junit.After
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Medição de SC-1014 / NFR-1001 / NFR-1007 / T1044 (spec 012):
 * - Abertura da central de ajuda (meta <= 300 ms)
 * - Abertura de capítulo (3. Primeiros passos, 8 figuras; meta <= 300 ms)
 * - Pesquisa textual (meta <= 200 ms — inclui debounce configurado de 150 ms de FR-1028)
 * - Abertura da ajuda rápida de campo (meta <= 200 ms)
 * - Fluidez da rolagem do capítulo com mais figuras (`FrameTimingMetric`)
 */
@RunWith(AndroidJUnit4::class)
class HelpBenchmark {

    @get:Rule
    val rule = MacrobenchmarkRule()

    private val hubMs = mutableListOf<Long>()
    private val topicMs = mutableListOf<Long>()
    private val searchMs = mutableListOf<Long>()
    private val quickHelpMs = mutableListOf<Long>()

    @Test
    fun medirTemposDaAjuda() {
        rule.measureRepeated(
            packageName = APP_PACKAGE,
            metrics = listOf(FrameTimingMetric()),
            compilationMode = COMPILED,
            iterations = ITERATIONS,
        ) {
            startFresh()

            // 1. Abertura da central a partir de Ajustes
            val settingsTab = device.wait(Until.findObject(By.text(SETTINGS_TAB)), TIMEOUT)
                ?: error("Aba «$SETTINGS_TAB» não apareceu")
            settingsTab.click()
            val helpEntry = device.wait(Until.findObject(By.text(HELP_ENTRY)), TIMEOUT)
                ?: error("Item «$HELP_ENTRY» não apareceu")

            val t0 = SystemClock.uptimeMillis()
            helpEntry.click()
            check(device.pollFor(By.text(FULL_MANUAL))) { "Índice não exibiu «$FULL_MANUAL»" }
            hubMs += SystemClock.uptimeMillis() - t0

            // 2. Pesquisa incremental ("frete" -> "15. Detalhe do exemplar")
            val searchField = device.wait(Until.findObject(By.clazz(EditText::class.java)), TIMEOUT)
                ?: error("Campo de pesquisa não apareceu")
            val tSearch = SystemClock.uptimeMillis()
            searchField.text = "frete"
            check(device.pollFor(By.textContains("resultado(s)"))) {
                "Pesquisa por 'frete' não exibiu resultado esperado"
            }
            searchMs += SystemClock.uptimeMillis() - tSearch

            // Limpa pesquisa para voltar ao índice
            searchField.text = ""
            check(device.pollFor(By.text(CHAPTER_3))) { "Índice não voltou com «$CHAPTER_3»" }

            // 3. Abertura do capítulo com mais figuras (3. Primeiros passos — 8 figuras)
            check(device.pollFor(By.text(CHAPTER_3))) { "Capítulo «$CHAPTER_3» não apareceu" }
            val tTopic = SystemClock.uptimeMillis()
            clickText(CHAPTER_3)
            check(device.pollFor(By.textContains("Figura 3.1"))) { "Capítulo 3 não exibiu «Figura 3.1»" }
            topicMs += SystemClock.uptimeMillis() - tTopic

            // Volta até a navegação principal para medir ajuda rápida no formulário
            device.pressBack()
            device.wait(Until.hasObject(By.text(HELP_ENTRY)), TIMEOUT)
            device.pressBack()
            val catalogTab = device.wait(Until.findObject(By.text(CATALOG_TAB)), TIMEOUT)
                ?: error("Aba «$CATALOG_TAB» não apareceu")
            catalogTab.click()
            val addBtn = device.wait(Until.findObject(By.text(CATALOG_ADD)), TIMEOUT)
                ?: error("Botão «$CATALOG_ADD» não apareceu")
            addBtn.click()
            check(device.pollFor(By.desc(HELP_FIELD_DESC))) {
                "Botão «$HELP_FIELD_DESC» não apareceu"
            }

            // 4. Abertura da ajuda rápida do campo Fabricante
            var tQuick = SystemClock.uptimeMillis()
            clickDesc(HELP_FIELD_DESC)
            if (!device.pollFor(By.text("Fechar"))) {
                // Toque sem efeito (a lista de campos ainda estava assentando): repete.
                tQuick = SystemClock.uptimeMillis()
                clickDesc(HELP_FIELD_DESC)
                check(device.pollFor(By.text("Fechar"))) { "Folha de ajuda rápida não abriu" }
            }
            quickHelpMs += SystemClock.uptimeMillis() - tQuick
            // Fecha para a próxima iteração não herdar a folha aberta.
            device.findObject(By.text("Fechar"))?.click()
            device.wait(Until.gone(By.text("Fechar")), TIMEOUT)
        }
    }

    @Test
    fun rolarCapituloComMaisFiguras() {
        rule.measureRepeated(
            packageName = APP_PACKAGE,
            metrics = listOf(FrameTimingMetric()),
            compilationMode = COMPILED,
            iterations = SCROLL_ITERATIONS,
            setupBlock = { openChapter3() },
        ) {
            repeat(SWIPES) {
                device.swipe(
                    device.displayWidth / 2,
                    (device.displayHeight * 0.8f).toInt(),
                    device.displayWidth / 2,
                    (device.displayHeight * 0.2f).toInt(),
                    SWIPE_STEPS,
                )
            }
        }
    }

    private fun MacrobenchmarkScope.openChapter3() {
        startFresh()
        val settingsTab = device.wait(Until.findObject(By.text(SETTINGS_TAB)), TIMEOUT)
            ?: error("Aba «$SETTINGS_TAB» não apareceu")
        settingsTab.click()
        val helpEntry = device.wait(Until.findObject(By.text(HELP_ENTRY)), TIMEOUT)
            ?: error("Item «$HELP_ENTRY» não apareceu")
        helpEntry.click()
        val chapterRow = device.wait(Until.findObject(By.text(CHAPTER_3)), TIMEOUT)
            ?: error("Capítulo «$CHAPTER_3» não apareceu")
        chapterRow.click()
        check(device.wait(Until.hasObject(By.textContains("Figura 3.1")), TIMEOUT)) {
            "Capítulo 3 não carregou"
        }
    }

    /**
     * Clica por texto achando o nó na hora: a lista do índice é reconstruída quando a
     * pesquisa é limpa, e um `UiObject2` guardado antes disso fica obsoleto (T1044).
     */
    private fun MacrobenchmarkScope.clickDesc(desc: String) {
        repeat(3) {
            val obj = device.wait(Until.findObject(By.desc(desc)), TIMEOUT)
                ?: error("«$desc» não apareceu")
            try {
                obj.click()
                return
            } catch (_: androidx.test.uiautomator.StaleObjectException) {
                SystemClock.sleep(50)
            }
        }
        error("«$desc» seguiu obsoleto depois de 3 tentativas")
    }

    private fun MacrobenchmarkScope.clickText(text: String) {
        repeat(3) {
            val obj = device.wait(Until.findObject(By.text(text)), TIMEOUT)
                ?: error("«$text» não apareceu")
            try {
                obj.click()
                return
            } catch (_: androidx.test.uiautomator.StaleObjectException) {
                SystemClock.sleep(50)
            }
        }
        error("«$text» seguiu obsoleto depois de 3 tentativas")
    }

    /**
     * Começa sempre do zero: sem isso, uma execução que termina dentro de um capítulo deixa
     * o app sem barra inferior e a próxima iteração não encontra «Ajustes» (T1044).
     */
    private fun MacrobenchmarkScope.startFresh() {
        pressHome()
        device.executeShellCommand("am force-stop $APP_PACKAGE")
        startActivityAndWait()
        dismissWelcomeIfPresent()
    }

    private fun MacrobenchmarkScope.dismissWelcomeIfPresent() {
        val deadline = SystemClock.uptimeMillis() + TIMEOUT
        while (SystemClock.uptimeMillis() < deadline) {
            if (device.hasObject(By.text(SETTINGS_TAB))) return
            device.findObject(By.text(WELCOME_START))?.let { obj ->
                (obj.parent ?: obj).click()
            }
            SystemClock.sleep(150)
        }
    }

    private fun UiDevice.pollFor(selector: BySelector): Boolean {
        val deadline = SystemClock.uptimeMillis() + TIMEOUT
        while (SystemClock.uptimeMillis() < deadline) {
            if (hasObject(selector)) return true
            SystemClock.sleep(POLL_MS)
        }
        return false
    }

    @After
    fun imprimirResumo() {
        logSeries("T1044_HUB", hubMs)
        logSeries("T1044_TOPIC", topicMs)
        logSeries("T1044_SEARCH", searchMs)
        logSeries("T1044_QUICK", quickHelpMs)
    }

    private fun logSeries(label: String, values: List<Long>) {
        if (values.isEmpty()) return
        val sorted = values.sorted()
        fun pct(q: Double): Long = sorted[((sorted.size - 1) * q).toInt()]
        val msg = "$label n=${sorted.size} min=${sorted.first()} ms med=${pct(0.5)} ms p90=${pct(0.9)} ms max=${sorted.last()} ms raw=$values"
        Log.i(LOG_TAG, msg)
        println(msg)
    }

    private companion object {
        const val LOG_TAG = "HelpBenchmark"
        const val APP_PACKAGE = "br.com.diecastcollector"
        const val WELCOME_START = "Começar"
        const val SETTINGS_TAB = "Ajustes"
        const val CATALOG_TAB = "Catálogo"
        const val CATALOG_ADD = "+ Mini"
        const val HELP_ENTRY = "Ajuda e Manual"
        const val FULL_MANUAL = "Manual completo"
        const val CHAPTER_3 = "3. Primeiros passos"
        const val HELP_FIELD_DESC = "Ajuda sobre Fabricante"
        const val TIMEOUT = 10_000L
        const val POLL_MS = 10L
        const val ITERATIONS = 5
        const val SCROLL_ITERATIONS = 5
        const val SWIPES = 8
        const val SWIPE_STEPS = 20
        val COMPILED: CompilationMode =
            CompilationMode.Partial(baselineProfileMode = BaselineProfileMode.UseIfAvailable)
    }
}
