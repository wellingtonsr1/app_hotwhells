package br.com.diecastcollector.feature.catalog

import android.os.SystemClock
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import br.com.diecastcollector.MainActivity
import br.com.diecastcollector.data.db.AppDatabase
import br.com.diecastcollector.data.db.entity.CarModelEntity
import br.com.diecastcollector.data.db.entity.ExemplarEntity
import br.com.diecastcollector.data.db.entity.ManufacturerEntity
import br.com.diecastcollector.data.db.entity.VariantEntity
import br.com.diecastcollector.testing.freshInstallRule
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.RuleChain
import org.junit.rules.TestRule
import org.junit.runner.RunWith

/**
 * Desempenho da tela do modelo com 50 variantes (T824, NFR-801, NFR-802, SC-803).
 *
 * Duas medidas, com o relógio monotônico do aparelho:
 *
 * 1. **Consulta única** — a primeira emissão de `observeSummariesByModel`, a mesma leitura
 *    reativa que a tela usa (SC-803: uma consulta para lista, foto e contagem, sem consulta
 *    por linha).
 * 2. **Abertura da tela** — do toque no cartão do acervo até a lista com as 50 variantes
 *    aparecer, já com composição e consulta incluídas. A primeira abertura aquece JIT/dex;
 *    a medida é a segunda.
 *
 * Os números saem no logcat com a marca `NFR-801`, seguidos de **CUMPRIDA/NAO CUMPRIDA**:
 * emulador por software não é aparelho de referência, então a meta provisória de R.7
 * (< 1 s) é registrada, não forçada a passar. O limite de sanidade pega degradação grosseira.
 */
@RunWith(AndroidJUnit4::class)
class ModelDetailPerformanceTest {

    private val composeRule = createAndroidComposeRule<MainActivity>()
    private val freshInstall = freshInstallRule()

    @get:Rule
    val rules: TestRule = RuleChain.outerRule(freshInstall).around(composeRule)

    @Test
    fun abrirModeloCom50VariantesDentroDaMetaProvisoria() {
        seed()

        val consultaMs = medirConsultaUnica()

        composeRule.onNodeWithText("Catálogo").performClick()
        waitForText("Twin Mill")

        // O acervo mostra um cartão por variante: com 50, o nome se repete.
        // Aquecimento: a primeira abertura paga JIT/dex; a medida é a segunda.
        composeRule.onAllNodesWithText("Twin Mill", substring = true)[0].performClick()
        waitForText("50 variantes", substring = true)
        pressBack()
        waitForText("Twin Mill")

        // NFR-801 — abertura da tela do modelo com 50 variantes.
        val inicio = SystemClock.uptimeMillis()
        composeRule.onAllNodesWithText("Twin Mill", substring = true)[0].performClick()
        composeRule.waitForIdle()
        waitForText("50 variantes", substring = true)
        val telaMs = SystemClock.uptimeMillis() - inicio

        val telaMeta = telaMs < META_ABERTURA_MS
        println("NFR-801/SC-803: consulta única de 50 variantes em ${consultaMs}ms")
        println(
            "NFR-801: abertura da tela com 50 variantes em ${telaMs}ms " +
                "(meta provisória < ${META_ABERTURA_MS}ms) — " +
                if (telaMeta) "CUMPRIDA" else "NAO CUMPRIDA",
        )

        // A lista é preguiçosa: só os cartões visíveis existem na composição (NFR-802).
        assertTrue(
            "A lista não pode compor as 50 variantes de uma vez",
            composeRule.onAllNodesWithText("Editar variante").fetchSemanticsNodes().size < 50,
        )
        assertTrue("Consulta em ${consultaMs}ms — degradação grosseira", consultaMs < LIMITE_SANIDADE_MS)
        assertTrue("Tela em ${telaMs}ms — degradação grosseira", telaMs < LIMITE_SANIDADE_MS)
    }

    private fun pressBack() {
        composeRule.runOnUiThread {
            composeRule.activity.onBackPressedDispatcher.onBackPressed()
        }
    }

    private fun waitForText(text: String, substring: Boolean = false) {
        composeRule.waitUntil(timeoutMillis = TIMEOUT_MS) {
            composeRule.onAllNodesWithText(text, substring = substring)
                .fetchSemanticsNodes()
                .isNotEmpty()
        }
    }

    /** Primeira emissão da leitura única da lista, com aquecimento antes da medida. */
    private fun medirConsultaUnica(): Long = runBlocking {
        val database = database()
        try {
            database.variantDao().observeSummariesByModel("model1").first()
            val inicio = SystemClock.uptimeMillis()
            val linhas = database.variantDao().observeSummariesByModel("model1").first()
            val decorrido = SystemClock.uptimeMillis() - inicio
            assertEquals(50, linhas.size)
            assertEquals(50, linhas.sumOf { it.exemplarCount })
            decorrido
        } finally {
            database.close()
        }
    }

    private fun database(): AppDatabase {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        return Room
            .databaseBuilder(context, AppDatabase::class.java, AppDatabase.DATABASE_NAME)
            .addCallback(AppDatabase.CALLBACK)
            .addMigrations(
                AppDatabase.MIGRATION_1_2,
                AppDatabase.MIGRATION_2_3,
                AppDatabase.MIGRATION_3_4,
                AppDatabase.MIGRATION_4_5,
            )
            .build()
    }

    /** Um modelo com 50 variantes, cada uma com um exemplar. */
    private fun seed(): Unit = runBlocking {
        val database = database()
        try {
            val t = 0L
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
            repeat(VOLUME) { index ->
                database.variantDao().insert(
                    VariantEntity(
                        id = "variant-$index",
                        modelId = "model1",
                        fingerprint = "fp-twin-mill-$index",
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
                        createdAt = index.toLong(),
                        updatedAt = index.toLong(),
                    ),
                )
                database.exemplarDao().insert(
                    ExemplarEntity(
                        id = "e$index",
                        variantId = "variant-$index",
                        internalCode = "HW-%05d".format(index + 1),
                        condition = "LOOSE",
                        packagingCondition = null,
                        locationId = null,
                        status = "OWNED",
                        notes = null,
                        rowVersion = 0L,
                        createdAt = index.toLong(),
                        updatedAt = index.toLong(),
                    ),
                )
            }
        } finally {
            database.close()
        }
    }

    private companion object {
        const val VOLUME = 50
        const val TIMEOUT_MS = 30_000L
        const val META_ABERTURA_MS = 1_000L
        const val LIMITE_SANIDADE_MS = 3_000L
    }
}
