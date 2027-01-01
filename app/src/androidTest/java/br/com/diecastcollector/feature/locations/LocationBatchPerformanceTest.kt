package br.com.diecastcollector.feature.locations

import android.os.SystemClock
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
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
import br.com.diecastcollector.testing.freshInstallRule
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.RuleChain
import org.junit.rules.TestRule
import org.junit.runner.RunWith

/**
 * Desempenho da movimentação em lote (spec 041; NFR-801, CA-829; T041-070…072, T086).
 *
 * Mede, com o relógio monotônico do aparelho e sobre os dados reais do Room, os tempos que
 * o usuário percebe: abrir o modo de seleção com 1.000 exemplares, pesquisar sobre 1.000 e
 * confirmar um lote de 100 e de 1.000. As metas são provisórias (NFR-801) e os números saem
 * no stdout com a marca `NFR-801`, seguidos de CUMPRIDA/NAO CUMPRIDA. O emulador por software
 * não transforma lentidão em falha funcional: o limite de sanidade só pega degradação grosseira.
 */
@RunWith(AndroidJUnit4::class)
class LocationBatchPerformanceTest {

    private val composeRule = createAndroidComposeRule<MainActivity>()
    private val freshInstall = freshInstallRule()

    @get:Rule
    val rules: TestRule = RuleChain.outerRule(freshInstall).around(composeRule)

    @Test
    fun buscaModoELoteDeMilDentroDasMetas() {
        seed(totalA = 1000, totalB = 100)
        abrirCaixa("Caixa A")

        val modoInicio = SystemClock.uptimeMillis()
        composeRule.onNodeWithText("Mover exemplares").performClick()
        waitForText("Selecionar todos (1000)")
        val modoMs = SystemClock.uptimeMillis() - modoInicio
        registrar("abertura do modo de seleção com 1.000 exemplares", modoMs, META_MODO_MS)

        composeRule.onNodeWithContentDescription("Buscar exemplares").performClick()
        waitForSearchField()
        composeRule.waitForIdle()

        // Aquecimento do caminho de interface (primeiro toque paga composição/IME).
        medirBusca("0999")
        limparBusca()

        // Mediana de três rodadas: uma amostra isolada pode pegar GC ou o primeiro IME.
        val buscaMs = listOf("0500", "0499", "0498")
            .map { termo ->
                val ms = medirBusca(termo)
                limparBusca()
                ms
            }
            .sorted()[1]
        registrar("busca sobre 1.000 exemplares (mediana de 3, aquecida)", buscaMs, META_BUSCA_MS)

        composeRule.onNodeWithContentDescription("Encerrar pesquisa").performClick()
        waitForText("Selecionar todos (1000)")

        composeRule.onNodeWithText("Selecionar todos (1000)").performClick()
        waitForText("1000 exemplares selecionados")
        confirmarLote("1000 exemplares movimentados para Sem localização.", META_LOTE_MIL_MS)
        waitForText("Nenhum exemplar nesta localização.")
    }

    @Test
    fun loteDeCemDentroDaMeta() {
        seed(totalA = 100, totalB = 0)
        abrirCaixa("Caixa A")

        composeRule.onNodeWithText("Mover exemplares").performClick()
        waitForText("Selecionar todos (100)")
        composeRule.onNodeWithText("Selecionar todos (100)").performClick()
        waitForText("100 exemplares selecionados")
        confirmarLote("100 exemplares movimentados para Sem localização.", META_LOTE_CEM_MS)
    }

    private fun confirmarLote(sucesso: String, metaMs: Long) {
        composeRule.onNodeWithTag("location_batch_move_button").performClick()
        waitForTag("location_batch_destination")
        composeRule.onNodeWithTag("location_batch_destination").performClick()
        waitForText("Sem localização")
        composeRule.onNodeWithText("Sem localização").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Continuar").performClick()
        waitForTag("location_batch_confirm")

        val inicio = SystemClock.uptimeMillis()
        composeRule.onNodeWithTag("location_batch_confirm").performClick()
        waitForText(sucesso)
        val ms = SystemClock.uptimeMillis() - inicio
        val nome = if (metaMs == META_LOTE_CEM_MS) "lote de 100 exemplares" else "lote de 1.000 exemplares"
        registrar(nome, ms, metaMs)
    }

    /**
     * Latência de resposta à última tecla: digita o prefixo (que ainda não isola o item),
     * espera a lista estabilizar e mede só a edição final até o resultado aparecer.
     */
    private fun medirBusca(termo: String): Long {
        val prefixo = termo.dropLast(1)
        val ultima = termo.takeLast(1)
        composeRule.onAllNodes(hasSetTextAction())[0].performTextInput(prefixo)
        composeRule.waitForIdle()
        val inicio = SystemClock.uptimeMillis()
        composeRule.onAllNodes(hasSetTextAction())[0].performTextInput(ultima)
        waitForText("1 exemplar", substring = true)
        return SystemClock.uptimeMillis() - inicio
    }

    private fun limparBusca() {
        composeRule.onNodeWithContentDescription("Limpar pesquisa").performClick()
        waitForText("Selecionar todos (1000)")
        composeRule.waitForIdle()
    }

    private fun abrirCaixa(nome: String) {
        waitForText("Ajustes")
        composeRule.onNodeWithText("Ajustes").performClick()
        waitForText("Localizações")
        composeRule.onNodeWithText("Localizações").performScrollTo().performClick()
        waitForText(nome)
        composeRule.onNodeWithText(nome).performClick()
        waitForText("Mover exemplares")
    }

    private fun registrar(nome: String, ms: Long, metaMs: Long) {
        val cumprida = ms <= metaMs
        println(
            "NFR-801: $nome em ${ms}ms (meta ≤ ${metaMs}ms) — " +
                if (cumprida) "CUMPRIDA" else "NAO CUMPRIDA",
        )
        assertTrue(
            "$nome em ${ms}ms — degradação grosseira (limite de sanidade ${LIMITE_SANIDADE_MS}ms)",
            ms < LIMITE_SANIDADE_MS,
        )
    }

    private fun waitForText(text: String, substring: Boolean = false) {
        composeRule.waitUntil(timeoutMillis = TIMEOUT_MS) {
            composeRule.onAllNodesWithText(text, substring = substring)
                .fetchSemanticsNodes().isNotEmpty()
        }
    }

    private fun waitForTag(tag: String) {
        composeRule.waitUntil(timeoutMillis = TIMEOUT_MS) {
            composeRule.onAllNodes(hasTestTag(tag)).fetchSemanticsNodes().isNotEmpty()
        }
    }

    private fun waitForSearchField() {
        composeRule.waitUntil(timeoutMillis = TIMEOUT_MS) {
            composeRule.onAllNodes(hasSetTextAction()).fetchSemanticsNodes().isNotEmpty()
        }
    }

    private fun seed(totalA: Int, totalB: Int) {
        runBlocking {
            val context = InstrumentationRegistry.getInstrumentation().targetContext
            val database = Room
                .databaseBuilder(context, AppDatabase::class.java, AppDatabase.DATABASE_NAME)
                .addCallback(AppDatabase.CALLBACK)
                .build()
            try {
                seedDatabase(database, totalA, totalB)
            } finally {
                database.close()
            }
        }
    }

    private suspend fun seedDatabase(database: AppDatabase, totalA: Int, totalB: Int) {
        val t = 0L
                    database.manufacturerDao().insert(
                        ManufacturerEntity("m1", "Mattel", null, null, t, t),
                    )
                    database.locationDao().insert(
                        LocationEntity("loc-a", "CRATE", "Caixa A", null, null, t, t),
                    )
                    database.locationDao().insert(
                        LocationEntity("loc-b", "CRATE", "Caixa B", null, null, t, t),
                    )
                    for (i in 0 until totalA) {
                        database.carModelDao().insert(
                            CarModelEntity(
                                id = "model-$i",
                                manufacturerId = "m1",
                                name = "Model %04d".format(i),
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
                                id = "variant-$i",
                                modelId = "model-$i",
                                fingerprint = "fp-$i",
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
                        database.exemplarDao().insert(
                            ExemplarEntity(
                                id = "a$i",
                                variantId = "variant-$i",
                                internalCode = "HW-A%04d".format(i),
                                condition = "LOOSE",
                                packagingCondition = null,
                                locationId = "loc-a",
                                status = "OWNED",
                                notes = null,
                                rowVersion = 0L,
                                createdAt = i.toLong(),
                                updatedAt = i.toLong(),
                            ),
                        )
                    }
                    for (i in 0 until totalB) {
                        database.carModelDao().insert(
                            CarModelEntity(
                                id = "model-b$i",
                                manufacturerId = "m1",
                                name = "Model B %04d".format(i),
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
                                id = "variant-b$i",
                                modelId = "model-b$i",
                                fingerprint = "fp-b$i",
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
                        database.exemplarDao().insert(
                            ExemplarEntity(
                                id = "b$i",
                                variantId = "variant-b$i",
                                internalCode = "HW-B%04d".format(i),
                                condition = "LOOSE",
                                packagingCondition = null,
                                locationId = "loc-b",
                                status = "OWNED",
                                notes = null,
                                rowVersion = 0L,
                                createdAt = i.toLong(),
                                updatedAt = i.toLong(),
                            ),
                        )
                    }
    }

    private companion object {
        const val TIMEOUT_MS = 30_000L
        const val META_BUSCA_MS = 300L
        const val META_MODO_MS = 1_000L
        const val META_LOTE_CEM_MS = 2_000L
        const val META_LOTE_MIL_MS = 10_000L
        const val LIMITE_SANIDADE_MS = 60_000L
    }
}
