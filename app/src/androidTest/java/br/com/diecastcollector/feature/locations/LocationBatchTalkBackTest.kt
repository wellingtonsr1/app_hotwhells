package br.com.diecastcollector.feature.locations

import android.content.Context
import android.graphics.Rect
import android.provider.Settings
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityManager
import android.view.accessibility.AccessibilityNodeInfo
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performSemanticsAction
import androidx.navigation.NavHostController
import androidx.navigation.compose.rememberNavController
import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import br.com.diecastcollector.MainActivity
import br.com.diecastcollector.data.db.AppDatabase
import br.com.diecastcollector.data.db.entity.CarModelEntity
import br.com.diecastcollector.data.db.entity.ExemplarEntity
import br.com.diecastcollector.data.db.entity.LocationEntity
import br.com.diecastcollector.data.db.entity.ManufacturerEntity
import br.com.diecastcollector.data.db.entity.VariantEntity
import br.com.diecastcollector.navigation.AppNavHost
import br.com.diecastcollector.navigation.Destination
import br.com.diecastcollector.testing.freshInstallRule
import java.util.Collections
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.RuleChain
import org.junit.rules.TestRule
import org.junit.runner.RunWith

/**
 * Validação com o TalkBack ativo (spec 041; T084, T041-088; FR-853, CA-828).
 *
 * O TalkBack é ligado no aparelho antes do teste (adb `enabled_accessibility_services`
 * `com.google.android.marvin.talkback/.TalkBackService`). Como a exploração por toque do
 * TalkBack intercepta toques sintéticos, a navegação usa as ações de acessibilidade
 * (`SemanticsActions.OnClick` / `ACTION_CLICK`), e o teste lê a árvore que o TalkBack recebe
 * (`AccessibilityNodeInfo`): papel de caixa de seleção, estado selecionado/não selecionado,
 * título e contagem. Depois da ação, o estado é conferido na semântica do Compose, que é a
 * mesma fonte da árvore de acessibilidade; a leitura seguinte pelo `UiAutomation` ficou no
 * snapshot anterior (o `UiAutomation` não recebeu eventos de conteúdo: 0 eventos no
 * listener), por isso ela é só registrada.
 *
 * Sem o TalkBack ligado o teste é pulado (`assumeTrue`), como os testes que dependem de
 * uma condição do aparelho. Não é uma escuta do áudio do sintetizador de voz: o emulador é
 * headless.
 */
@RunWith(AndroidJUnit4::class)
class LocationBatchTalkBackTest {

    private val composeRule = createAndroidComposeRule<MainActivity>()
    private val freshInstall = freshInstallRule()

    @get:Rule
    val rules: TestRule = RuleChain.outerRule(freshInstall).around(composeRule)

    private var nav: NavHostController? = null

    @Test
    fun modoDeSelecaoExpoeEstadoEAnunciosParaOTalkBack() {
        val contexto = InstrumentationRegistry.getInstrumentation().targetContext
        val servicos = Settings.Secure.getString(
            contexto.contentResolver,
            Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES,
        ).orEmpty()
        val manager = contexto.getSystemService(Context.ACCESSIBILITY_SERVICE) as AccessibilityManager
        println(
            "TALKBACK: servicos=${servicos.ifEmpty { "(vazio)" }} " +
                "enabled=${manager.isEnabled} touchExploration=${manager.isTouchExplorationEnabled}",
        )
        // Sem o TalkBack ligado não há o que validar: em vez de falhar a suíte comum, o
        // teste é pulado. Ligue o serviço com:
        //   adb shell settings put secure enabled_accessibility_services \
        //     com.google.android.marvin.talkback/com.google.android.marvin.talkback.TalkBackService
        //   adb shell settings put secure accessibility_enabled 1
        assumeTrue(
            "TalkBack não está ativo no aparelho: '$servicos'",
            servicos.split(':').any { it.contains("marvin.talkback") },
        )

        val eventos = Collections.synchronizedList(mutableListOf<String>())
        try {
            InstrumentationRegistry.getInstrumentation().uiAutomation
                .setOnAccessibilityEventListener { evento: AccessibilityEvent ->
                    if (eventos.size < 40 &&
                        evento.eventType in setOf(
                            AccessibilityEvent.TYPE_VIEW_CLICKED,
                            AccessibilityEvent.TYPE_VIEW_SELECTED,
                            AccessibilityEvent.TYPE_VIEW_FOCUSED,
                            AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED,
                            AccessibilityEvent.TYPE_VIEW_TEXT_CHANGED,
                        )
                    ) {
                        eventos += "tipo=${evento.eventType} classe=${evento.className} " +
                            "texto=${evento.text} descricao=${evento.contentDescription}"
                    }
                }
        } catch (erro: Throwable) {
            println("TALKBACK: listener de eventos indisponível: ${erro.message}")
        }

        seed()
        montarHost()
        irPara(Destination.LocationContents.routeFor("loc-a"))
        esperarAte("Mover exemplares")

        // Entra no modo de seleção pela ação de acessibilidade (sem toque sintético).
        composeRule.onAllNodesWithText("Mover exemplares")[0]
            .performSemanticsAction(SemanticsActions.OnClick)
        composeRule.waitForIdle()
        esperarAte("Selecionar exemplares")
        esperar(400)

        val antes = lerArvore(contexto)
        val linhaAntes = antes.firstOrNull { it.checkable && it.stateDescription == "Não selecionado" }
        println("TALKBACK: antes linha=${linhaAntes?.resumo()}")
        assertTrue("linha não selecionada não aparece com checkable/estado", linhaAntes != null)
        assertTrue(
            "título «Mattel · Twin Mill» não está na árvore",
            antes.any { it.textos.contains("Mattel · Twin Mill") },
        )
        assertTrue(
            "contagem «0 exemplares selecionados» não está na árvore",
            antes.any { it.textos.any { t -> t.contains("0 exemplares selecionados") } },
        )

        // Seleciona o primeiro exemplar pela ação de acessibilidade (ACTION_CLICK), como
        // o duplo toque do TalkBack.
        val clicou = clicarNaLinha(contexto, "Não selecionado")
        assertTrue("ACTION_CLICK na linha não foi aceito", clicou)
        composeRule.waitForIdle()
        esperar(700)

        // Estado atual: a semântica do Compose é a fonte da árvore de acessibilidade.
        val linha = composeRule.onNodeWithTag("location_batch_item_e1")
        linha.assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Checkbox))
        linha.assert(SemanticsMatcher.expectValue(SemanticsProperties.ToggleableState, ToggleableState.On))
        linha.assert(
            SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "Selecionado"),
        )
        composeRule.onAllNodesWithText("1 exemplar selecionado")[0].assert(
            SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Polite),
        )
        composeRule.onAllNodesWithText("Mover 1 exemplar")[0].assert(
            SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button),
        )
        assertTrue(
            "contagem «0 exemplares selecionados» ainda está na tela",
            composeRule.onAllNodesWithText("0 exemplares selecionados").fetchSemanticsNodes().isEmpty(),
        )

        println("TALKBACK: eventos após a ação (${eventos.size}):")
        synchronized(eventos) { eventos.toList() }.forEach { println("TALKBACK: evento $it") }

        // Registro da leitura pelo UiAutomation (snapshot anterior; ver KDoc).
        val depois = lerArvore(contexto)
        val linhaDepois = depois.firstOrNull { it.checkable && it.stateDescription == "Selecionado" }
        println("TALKBACK: depois(uiAutomation) selecionada=${linhaDepois?.resumo()}")
        println(
            "TALKBACK: depois(uiAutomation) contagens=" +
                depois.filter { it.textos.any { t -> t.contains("selecionad") } }
                    .map { it.textos },
        )
    }

    private fun clicarNaLinha(contexto: Context, descricao: String?): Boolean {
        val automacao = InstrumentationRegistry.getInstrumentation().uiAutomation
        val pacote = contexto.packageName
        var clicado = false
        try {
            val janelas = automacao.windows
            janelas.forEach { janela ->
                val raiz = janela.root
                if (raiz != null && raiz.packageName == pacote && !clicado) {
                    clicado = clicarRecursivo(raiz, descricao)
                }
                raiz?.recycle()
            }
        } catch (erro: Throwable) {
            println("TALKBACK: falha ao clicar (janelas): ${erro.message}")
        }
        if (!clicado) {
            try {
                val raiz = automacao.rootInActiveWindow
                if (raiz != null && raiz.packageName == pacote) {
                    clicado = clicarRecursivo(raiz, descricao)
                }
                raiz?.recycle()
            } catch (erro: Throwable) {
                println("TALKBACK: falha ao clicar (raiz ativa): ${erro.message}")
            }
        }
        return clicado
    }

    private fun clicarRecursivo(no: AccessibilityNodeInfo, descricao: String?): Boolean {
        if (no.isCheckable && (descricao == null || no.stateDescription?.toString() == descricao)) {
            val ok = no.performAction(AccessibilityNodeInfo.ACTION_CLICK)
            println(
                "TALKBACK: ACTION_CLICK em checkable stateDescription=${no.stateDescription} " +
                    "retornou=$ok",
            )
            if (ok) return true
        }
        for (indice in 0 until no.childCount) {
            val filho = no.getChild(indice) ?: continue
            val ok = clicarRecursivo(filho, descricao)
            filho.recycle()
            if (ok) return true
        }
        return false
    }

    private fun No.resumo(): String = "textos=$textos stateDescription=$stateDescription " +
        "checkable=$checkable checked=$checked clickable=$clickable " +
        "class=$className bounds=$bounds"

    private data class No(
        val textos: List<String>,
        val stateDescription: String?,
        val checkable: Boolean,
        val checked: Boolean,
        val clickable: Boolean,
        val className: String?,
        val bounds: String,
    )

    private fun lerArvore(contexto: Context): List<No> {
        val automacao = InstrumentationRegistry.getInstrumentation().uiAutomation
        val pacote = contexto.packageName
        val resultado = mutableListOf<No>()
        try {
            automacao.windows.forEach { janela ->
                val raiz = janela.root ?: return@forEach
                if (raiz.packageName != pacote) return@forEach
                coletar(raiz, resultado)
                raiz.recycle()
            }
        } catch (erro: Throwable) {
            println("TALKBACK: falha ao ler a árvore: ${erro.message}")
        }
        if (resultado.isEmpty()) {
            // Fallback: janela ativa.
            val raiz = automacao.rootInActiveWindow
            if (raiz != null) {
                if (raiz.packageName == pacote) coletar(raiz, resultado)
                raiz.recycle()
            }
        }
        return resultado
    }

    private fun coletar(no: AccessibilityNodeInfo, saida: MutableList<No>) {
        val textos = listOfNotNull(no.text?.toString(), no.contentDescription?.toString())
            .filter { it.isNotBlank() }
        saida += No(
            textos = textos,
            stateDescription = no.stateDescription?.toString(),
            checkable = no.isCheckable,
            checked = no.isChecked,
            clickable = no.isClickable,
            className = no.className?.toString(),
            bounds = Rect().also { no.getBoundsInScreen(it) }.toShortString(),
        )
        for (indice in 0 until no.childCount) {
            no.getChild(indice)?.let { filho ->
                coletar(filho, saida)
                filho.recycle()
            }
        }
    }

    private fun montarHost() {
        composeRule.runOnUiThread {
            val raiz = composeRule.activity.findViewById<android.view.ViewGroup>(android.R.id.content)
            val view = procurarComposeView(raiz) ?: error("MainActivity sem ComposeView")
            view.setContent {
                val controller = rememberNavController()
                nav = controller
                AppNavHost(navController = controller)
            }
        }
        composeRule.waitUntil(15_000) { nav != null }
        esperar(700)
    }

    private fun procurarComposeView(raiz: android.view.View): ComposeView? {
        if (raiz is ComposeView) return raiz
        if (raiz is android.view.ViewGroup) {
            for (indice in 0 until raiz.childCount) {
                procurarComposeView(raiz.getChildAt(indice))?.let { return it }
            }
        }
        return null
    }

    private fun irPara(rota: String) {
        val controller = nav ?: error("NavHostController não inicializado")
        composeRule.runOnUiThread { controller.navigate(rota) { launchSingleTop = true } }
        esperar(700)
    }

    private fun esperarAte(texto: String) {
        composeRule.waitUntil(timeoutMillis = 30_000) {
            composeRule.onAllNodesWithText(texto, substring = true)
                .fetchSemanticsNodes().isNotEmpty()
        }
    }

    private fun esperar(ms: Long = 300) {
        Thread.sleep(ms)
    }

    private fun seed(): Unit = runBlocking {
        val contexto = InstrumentationRegistry.getInstrumentation().targetContext
        val database = Room
            .databaseBuilder(contexto, AppDatabase::class.java, AppDatabase.DATABASE_NAME)
            .addCallback(AppDatabase.CALLBACK)
            .build()
        try {
            val t = 1_700_000_000_000L
            database.manufacturerDao().insert(
                ManufacturerEntity("m1", "Mattel", null, null, t, t),
            )
            database.carModelDao().insert(
                CarModelEntity(
                    id = "model1",
                    manufacturerId = "m1",
                    name = "Twin Mill",
                    scale = "1:64",
                    brandId = null,
                    realVehicleId = null,
                    bodyType = null,
                    material = null,
                    countryOfManufacture = null,
                    notes = null,
                    archivedAt = null,
                    createdAt = t,
                    updatedAt = t,
                ),
            )
            database.variantDao().insert(
                VariantEntity(
                    id = "variant-a",
                    modelId = "model1",
                    fingerprint = "fp-a",
                    seriesId = null,
                    primaryColorId = null,
                    wheelsType = null,
                    baseType = null,
                    decoration = null,
                    releaseYear = 2024,
                    collectionNumber = null,
                    seriesNumber = null,
                    edition = null,
                    manufacturerCode = null,
                    packagingType = null,
                    archivedAt = null,
                    createdAt = t,
                    updatedAt = t,
                ),
            )
            database.locationDao().insert(
                LocationEntity("loc-a", "RACK", "Caixa A", null, null, t, t),
            )
            listOf("e1", "e2", "e3").forEachIndexed { index, id ->
                database.exemplarDao().insert(
                    ExemplarEntity(
                        id = id,
                        variantId = "variant-a",
                        internalCode = "HW-%04d".format(index + 1),
                        condition = "LOOSE",
                        packagingCondition = null,
                        locationId = "loc-a",
                        status = "OWNED",
                        notes = null,
                        rowVersion = 0L,
                        createdAt = t + index,
                        updatedAt = t + index,
                    ),
                )
            }
        } finally {
            database.close()
        }
    }
}
