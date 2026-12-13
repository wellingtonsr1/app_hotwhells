package br.com.diecastcollector.feature.catalog

import android.os.Build
import android.os.SystemClock
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import br.com.diecastcollector.MainActivity
import br.com.diecastcollector.data.db.AppDatabase
import br.com.diecastcollector.data.db.entity.CarModelEntity
import br.com.diecastcollector.data.db.entity.ManufacturerEntity
import br.com.diecastcollector.data.db.entity.VariantEntity
import br.com.diecastcollector.data.repository.SearchRepositoryImpl
import br.com.diecastcollector.testing.freshInstallRule
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.RuleChain
import org.junit.rules.TestRule
import org.junit.runner.RunWith

/**
 * Desempenho da pesquisa integrada ao Catálogo (T923, NFR-901, SC-909, R.7).
 *
 * Semeia o volume de referência — **10.000 exemplares** distribuídos em 200 variantes — e mede
 * duas coisas, com o relógio monotônico do aparelho:
 *
 * 1. a consulta `SearchRepository.variantIds` (a mesma da pesquisa do Catálogo);
 * 2. a atualização da lista do Catálogo depois de digitar um termo, do ponto de vista do
 *    usuário: inclui o `debounce` de 150 ms, a consulta e a recomposição.
 *
 * Os números saem no logcat com a marca `NFR-901`, seguidos de **CUMPRIDA/NAO CUMPRIDA**. A
 * meta medida em emulador por software não é silenciada nem forçada a passar; o limite de
 * sanidade abaixo só pega degradação grosseira (ex.: consulta por linha).
 */
@RunWith(AndroidJUnit4::class)
class CatalogSearchPerformanceTest {

    private val composeRule = createAndroidComposeRule<MainActivity>()

    private val freshInstall = freshInstallRule()

    @get:Rule
    val rules: TestRule = RuleChain.outerRule(freshInstall).around(composeRule)

    @Test
    fun pesquisaRespondeDentroDaMetaComDezMilExemplares() {
        val database = openDatabase()
        val queryMs: Long
        val listaMs: Long
        try {
            seed(database)

            val repository = SearchRepositoryImpl(database)

            // Aquecimento: o primeiro disparo paga a abertura do índice e o plano da consulta.
            runBlocking { repository.variantIds(TERM, SEARCH_LIMIT) }

            // Mediana de três execuções: uma amostra isolada pode pegar um GC.
            val amostras = (1..3).map {
                val start = SystemClock.uptimeMillis()
                val ids = runBlocking { repository.variantIds(TERM, SEARCH_LIMIT) }
                val elapsed = SystemClock.uptimeMillis() - start
                assertEquals("A consulta precisa achar a variante semeada", LAST_MODEL_ID, ids.single())
                elapsed
            }.sorted()
            queryMs = amostras[1]

            // Atualização da lista como o usuário percebe: digitar até o resultado aparecer.
            composeRule.onNodeWithText(CATALOG_TAB).performClick()
            awaitListaCompleta()
            composeRule.onNodeWithContentDescription(OPEN_SEARCH).performClick()
            composeRule.waitUntil(timeoutMillis = TIMEOUT_MS) {
                composeRule.onAllNodes(hasSetTextAction()).fetchSemanticsNodes().isNotEmpty()
            }

            // Aquecimento do caminho de interface (primeiro toque paga composição/IME).
            digitarEAguardar(LAST_MODEL)
            limparEAguardarListaCompleta()

            // Mediana de três rodadas: uma amostra isolada pode pegar GC ou o primeiro IME.
            listaMs = listOf("Modelo 198", "Modelo 197", "Modelo 196")
                .map { term ->
                    val start = SystemClock.uptimeMillis()
                    digitarEAguardar(term)
                    val elapsed = SystemClock.uptimeMillis() - start
                    limparEAguardarListaCompleta()
                    elapsed
                }
                .sorted()[1]
        } finally {
            database.close()
        }

        val consultaDentroDaMeta = queryMs < META_MS
        val listaDentroDaMeta = listaMs < META_MS
        val aparelho = "${Build.MANUFACTURER} ${Build.MODEL} (API ${Build.VERSION.SDK_INT})"
        val data = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(Date())
        println(
            "NFR-901: consulta variantIds com ${VOLUME} exemplares em ${queryMs}ms " +
                "(meta < ${META_MS}ms) — " +
                if (consultaDentroDaMeta) "CUMPRIDA" else "NAO CUMPRIDA",
        )
        println(
            "NFR-901: lista do Catálogo atualizada em ${listaMs}ms (mediana de 3, aquecida) " +
                "— inclui o debounce do pipeline e a recomposição " +
                "(meta < ${META_MS}ms) — " +
                if (listaDentroDaMeta) "CUMPRIDA" else "NAO CUMPRIDA",
        )
        println("NFR-901: medido em $aparelho, $data")

        // A meta é registrada, não transformada em falha de regressão funcional no emulador
        // por software; o limite abaixo só pega degradação grosseira.
        assertTrue("Consulta em ${queryMs}ms — degradação grosseira", queryMs < LIMITE_SANIDADE_MS)
        assertTrue("Lista em ${listaMs}ms — degradação grosseira", listaMs < LIMITE_SANIDADE_MS)
    }

    private fun openDatabase(): AppDatabase {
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

    /**
     * 200 variantes (`Modelo 000`…`Modelo 199`) com 50 exemplares cada: 10.000 exemplares.
     *
     * As variantes passam pelo DAO (e pelos gatilhos) para que o índice FTS fique com o mesmo
     * volume; os exemplares vão por _statement_ compilado dentro de uma transação, porque
     * 10.000 inserções individuais mediriam o repositório, não a pesquisa.
     */
    private fun seed(database: AppDatabase): Unit = runBlocking {
        database.manufacturerDao().insert(ManufacturerEntity("m1", "Mattel", null, null, 0L, 0L))
        repeat(VARIANTS) { index ->
            val modelId = "model-$index"
            database.carModelDao().insert(
                CarModelEntity(
                    id = modelId,
                    manufacturerId = "m1",
                    name = "Modelo %03d".format(index),
                    scale = "1:64",
                    brandId = null,
                    realVehicleId = null,
                    bodyType = null,
                    material = null,
                    countryOfManufacture = null,
                    notes = null,
                    archivedAt = null,
                    createdAt = 0L,
                    updatedAt = 0L,
                ),
            )
            database.variantDao().insert(
                VariantEntity(
                    id = variantId(index),
                    modelId = modelId,
                    fingerprint = "fp-$index",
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
                    createdAt = 0L,
                    updatedAt = 0L,
                ),
            )
        }

        val sqlite = database.openHelper.writableDatabase
        sqlite.beginTransaction()
        try {
            val statement = sqlite.compileStatement(INSERT_EXEMPLAR)
            repeat(VARIANTS) { variantIndex ->
                repeat(EXEMPLARS_PER_VARIANT) { exemplarIndex ->
                    val code = variantIndex * EXEMPLARS_PER_VARIANT + exemplarIndex
                    statement.bindString(1, "e$code")
                    statement.bindString(2, variantId(variantIndex))
                    statement.bindString(3, "HW-%05d".format(code))
                    statement.bindString(4, "LOOSE")
                    statement.bindString(5, "OWNED")
                    statement.bindLong(6, 0L)
                    statement.bindLong(7, code.toLong())
                    statement.bindLong(8, code.toLong())
                    statement.executeInsert()
                }
            }
            sqlite.setTransactionSuccessful()
        } finally {
            sqlite.endTransaction()
        }
    }

    private fun variantId(index: Int): String = "variant-$index"

    /** Digita [term] e espera o Catálogo trocar a lista antiga por esse resultado único. */
    private fun digitarEAguardar(term: String) {
        composeRule.onNode(hasSetTextAction()).performTextInput(term)
        composeRule.waitUntil(timeoutMillis = TIMEOUT_MS) {
            val resultadoNaTela = composeRule
                .onAllNodesWithText(term)
                .fetchSemanticsNodes()
                .isNotEmpty()
            // O termo corresponde a uma variante só: a grade passa de várias para um cartão.
            val umCartaoSo = cartoesVisiveis() == 1
            resultadoNaTela && umCartaoSo
        }
    }

    private fun limparEAguardarListaCompleta() {
        composeRule.onNodeWithContentDescription(CLEAR_SEARCH).performClick()
        awaitListaCompleta()
    }

    /**
     * Lista normal de volta: mais de um cartão na grade.
     *
     * A grade é preguiçosa e ancorada pela chave do item, então procurar um modelo específico
     * não serve como sinal — só a contagem de cartões compostos distingue a lista filtrada.
     */
    private fun awaitListaCompleta() {
        composeRule.waitUntil(timeoutMillis = TIMEOUT_MS) { cartoesVisiveis() > 1 }
    }

    private fun cartoesVisiveis(): Int = composeRule
        .onAllNodesWithTag(CatalogTags.CARD)
        .fetchSemanticsNodes()
        .size

    private companion object {
        const val VARIANTS = 200
        const val EXEMPLARS_PER_VARIANT = 50
        const val VOLUME = VARIANTS * EXEMPLARS_PER_VARIANT
        const val TERM = "Modelo 199"
        const val LAST_MODEL = "Modelo 199"
        const val LAST_MODEL_ID = "variant-199"
        const val SEARCH_LIMIT = 20_000
        const val CATALOG_TAB = "Catálogo"
        const val OPEN_SEARCH = "Buscar no acervo"
        const val CLEAR_SEARCH = "Limpar pesquisa"

        // NFR-901 / R.7: meta provisória de 300 ms para a pesquisa.
        const val META_MS = 300L
        const val TIMEOUT_MS = 60_000L
        const val LIMITE_SANIDADE_MS = 5_000L

        const val INSERT_EXEMPLAR =
            "INSERT INTO exemplar " +
                "(id, variant_id, internal_code, condition, packaging_condition, location_id, " +
                "status, notes, row_version, created_at, updated_at) " +
                "VALUES (?, ?, ?, ?, NULL, NULL, ?, NULL, ?, ?, ?)"
    }
}
