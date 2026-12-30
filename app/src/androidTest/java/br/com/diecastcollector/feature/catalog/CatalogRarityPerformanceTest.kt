package br.com.diecastcollector.feature.catalog

import android.os.Build
import android.os.SystemClock
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import br.com.diecastcollector.MainActivity
import br.com.diecastcollector.data.db.AppDatabase
import br.com.diecastcollector.data.db.AuditLogWriter
import br.com.diecastcollector.data.db.TransactionRunner
import br.com.diecastcollector.data.db.entity.CarModelEntity
import br.com.diecastcollector.data.db.entity.ManufacturerEntity
import br.com.diecastcollector.data.db.entity.RarityClassificationEntity
import br.com.diecastcollector.data.db.entity.VariantEntity
import br.com.diecastcollector.data.repository.RarityRepositoryImpl
import br.com.diecastcollector.data.repository.VariantRepositoryImpl
import br.com.diecastcollector.domain.model.RarityFilter
import br.com.diecastcollector.domain.model.RarityStatus
import br.com.diecastcollector.testing.freshInstallRule
import java.text.SimpleDateFormat
import java.time.Clock
import java.util.Date
import java.util.Locale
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
 * Desempenho do filtro de raridade (spec 021, T054, NFR-003/SC-3023).
 *
 * Semeia o volume de referência — 200 variantes com 50 exemplares cada (10.000 exemplares),
 * todas classificadas como STH — e mede, com o relógio monotônico do aparelho:
 *
 * 1. a consulta de selos (`RarityRepository.observeBadges`, a mesma do Catálogo);
 * 2. o filtro em memória sobre a lista de variantes já carregada (RN do Catálogo);
 * 3. a aplicação pela interface: abrir «Filtrar», escolher o tipo e «Salvar».
 *
 * Os números saem no logcat com a marca `SC-3023`. A meta é registrada, não imposta como
 * falha no emulador por software; o limite de sanidade só pega degradação grosseira.
 */
@RunWith(AndroidJUnit4::class)
class CatalogRarityPerformanceTest {

    private val composeRule = createAndroidComposeRule<MainActivity>()

    private val freshInstall = freshInstallRule()

    @get:Rule
    val rules: TestRule = RuleChain.outerRule(freshInstall).around(composeRule)

    @Test
    fun filtroDeRaridadeRespondeDentroDaMetaComDezMilExemplares() {
        val database = openDatabase()
        val consultaMs: Long
        val filtroMs: Long
        val interfaceMs: Long
        var filtradas = 0
        try {
            seed(database)

            val rarityRepository = RarityRepositoryImpl(
                database = database,
                transactionRunner = TransactionRunner(database),
                auditLogWriter = AuditLogWriter(database.historyDao()),
                clock = Clock.systemUTC(),
            )
            val variantRepository = VariantRepositoryImpl(
                database = database,
                transactionRunner = TransactionRunner(database),
                auditLogWriter = AuditLogWriter(database.historyDao()),
                clock = Clock.systemUTC(),
            )

            // Aquecimento: a primeira coleta paga a abertura do cursor e o plano do JOIN.
            runBlocking { rarityRepository.observeBadges().first() }

            val selos = runBlocking { rarityRepository.observeBadges().first() }
            assertEquals("Uma classificação por variante", VARIANTS, selos.size)
            consultaMs = medianOfThree {
                runBlocking { rarityRepository.observeBadges().first().size }
            }

            val summaries = runBlocking { variantRepository.observeSummaries().first() }
            val badges = selos
            val filter = RarityFilter(typeIds = setOf(TYPE_ID))

            // Aquecimento do filtro em memória.
            summaries.count { filter.accepts(badges[it.variantId]) }

            filtroMs = medianOfThree {
                summaries.count { filter.accepts(badges[it.variantId]) }
            }
            filtradas = summaries.count { filter.accepts(badges[it.variantId]) }
            assertEquals("O filtro precisa alcançar as 200 variantes", VARIANTS, filtradas)

            interfaceMs = measureFilterOnScreen()
        } finally {
            database.close()
        }

        val dentroDaMeta = consultaMs < META_MS && filtroMs < META_MS && interfaceMs < META_MS
        val aparelho = "${Build.MANUFACTURER} ${Build.MODEL} (API ${Build.VERSION.SDK_INT})"
        val data = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(Date())
        println(
            "SC-3023: selos de $VOLUME exemplares em ${consultaMs}ms; " +
                "filtro em memória de $filtradas variantes em ${filtroMs}ms; " +
                "aplicação pela interface em ${interfaceMs}ms " +
                "(meta < ${META_MS}ms) — " + if (dentroDaMeta) "CUMPRIDA" else "NAO CUMPRIDA",
        )
        println("SC-3023: medido em $aparelho, $data")

        assertTrue("Selos em ${consultaMs}ms — degradação grosseira", consultaMs < LIMITE_MS)
        assertTrue("Filtro em ${filtroMs}ms — degradação grosseira", filtroMs < LIMITE_MS)
        assertTrue("Interface em ${interfaceMs}ms — degradação grosseira", interfaceMs < LIMITE_MS)
    }

    /** Abre o Catálogo, escolhe STH em «Filtrar» e mede até o filtro ativo aparecer. */
    private fun measureFilterOnScreen(): Long {
        composeRule.onNodeWithText(CATALOG_TAB).performClick()
        composeRule.waitUntil(timeoutMillis = TIMEOUT_MS) {
            composeRule.onAllNodesWithTag(CatalogTags.CARD).fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithContentDescription(FILTER).performClick()
        composeRule.onNodeWithText(TYPE_NAME).performScrollTo().performClick()

        val start = SystemClock.uptimeMillis()
        composeRule.onNodeWithText("Aplicar").performClick()
        composeRule.waitUntil(timeoutMillis = TIMEOUT_MS) {
            composeRule.onAllNodesWithContentDescription("Filtros ativos: 1").fetchSemanticsNodes().isNotEmpty()
        }
        return SystemClock.uptimeMillis() - start
    }

    private fun medianOfThree(block: () -> Int): Long =
        (1..3).map {
            val start = SystemClock.uptimeMillis()
            block()
            SystemClock.uptimeMillis() - start
        }.sorted()[1]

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

    /** 200 variantes (`Modelo 000`…`Modelo 199`), 50 exemplares cada, todas STH. */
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

        // O tipo STH já vem do seed do banco (id `rarity-sth`).
        repeat(VARIANTS) { index ->
            database.rarityDao().insertClassification(
                RarityClassificationEntity(
                    id = "rarity-$index",
                    rarityTypeId = TYPE_ID,
                    variantId = variantId(index),
                    status = RarityStatus.REPORTED.name,
                    createdAt = 0L,
                    updatedAt = 0L,
                ),
            )
        }
    }

    private fun variantId(index: Int): String = "variant-$index"


    private companion object {
        const val VARIANTS = 200
        const val EXEMPLARS_PER_VARIANT = 50
        const val VOLUME = VARIANTS * EXEMPLARS_PER_VARIANT
        const val TYPE_ID = "rarity-sth"
        const val TYPE_NAME = "Super Treasure Hunt (STH)"
        const val CATALOG_TAB = "Catálogo"
        const val FILTER = "Filtrar"

        // NFR-003 / SC-3023: filtro por raridade em menos de 1 s.
        const val META_MS = 1_000L
        const val TIMEOUT_MS = 60_000L
        const val LIMITE_MS = 5_000L

        const val INSERT_EXEMPLAR =
            "INSERT INTO exemplar " +
                "(id, variant_id, internal_code, condition, packaging_condition, location_id, " +
                "status, notes, row_version, created_at, updated_at) " +
                "VALUES (?, ?, ?, ?, NULL, NULL, ?, NULL, ?, ?, ?)"
    }
}
