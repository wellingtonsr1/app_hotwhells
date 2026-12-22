package br.com.diecastcollector.data.db

import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.test.platform.app.InstrumentationRegistry
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * A-02 — instalação do índice de busca com marcador de versão.
 *
 * Com o marcador atual, reabrir o banco não reinstala gatilhos, não conta linhas e não
 * reconstrói o índice. Índice corrompido é reparado quando o marcador fica desatualizado
 * ou por [SearchIndexSync.repair]. Massa de 10.000 variantes mede a primeira instalação e
 * a abertura seguinte.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class SearchIndexInstallTest {

    private lateinit var database: AppDatabase

    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext

    @Before
    fun setUp() {
        database = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun aberturaPeloCallbackInstalaGatilhosEGravaMarcador() = runBlocking<Unit> {
        val opened = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .addCallback(AppDatabase.CALLBACK)
            .allowMainThreadQueries()
            .build()
        try {
            val db = opened.openHelper.writableDatabase

            assertThat(marker(db)).isEqualTo(SearchIndexSync.VERSION)
            assertThat(triggerCount(db, "search_variant_ai")).isEqualTo(1)
        } finally {
            opened.close()
        }
    }

    @Test
    fun indiceInstaladoNaoEVerificadoNemReconstruidoNaAberturaSeguinte() {
        val db = database.openHelper.writableDatabase
        seedOneVariant(db)
        SearchIndexSync.install(db)
        assertThat(count(db, "search_index")).isEqualTo(1)
        assertThat(marker(db)).isEqualTo(SearchIndexSync.VERSION)

        // Com o marcador atual, nem DDL nem conferência de contagem acontecem: o gatilho
        // removido e o índice apagado de propósito continuam como estão.
        db.execSQL("DROP TRIGGER search_variant_ai")
        db.execSQL("DELETE FROM search_index")

        SearchIndexSync.install(db)

        assertThat(triggerCount(db, "search_variant_ai")).isEqualTo(0)
        assertThat(count(db, "search_index")).isEqualTo(0)
        assertThat(marker(db)).isEqualTo(SearchIndexSync.VERSION)
    }

    @Test
    fun indiceCorrompidoEReconstruidoQuandoAMarcadorFicaDesatualizado() {
        val db = database.openHelper.writableDatabase
        seedOneVariant(db)
        SearchIndexSync.install(db)
        db.execSQL("DELETE FROM search_index")
        db.execSQL("UPDATE app_setting SET value = '0' WHERE key = ?", arrayOf<Any?>(SearchIndexSync.MARKER_KEY))

        SearchIndexSync.install(db)

        assertThat(count(db, "search_index")).isEqualTo(1)
        assertThat(marker(db)).isEqualTo(SearchIndexSync.VERSION)
        assertThat(triggerCount(db, "search_variant_ai")).isEqualTo(1)
    }

    @Test
    fun indiceCorrompidoEReparadoPorRepair() {
        val db = database.openHelper.writableDatabase
        seedOneVariant(db)
        SearchIndexSync.install(db)
        db.execSQL("DROP TRIGGER search_variant_ai")
        db.execSQL("DELETE FROM search_index")

        SearchIndexSync.repair(db)

        assertThat(count(db, "search_index")).isEqualTo(1)
        assertThat(triggerCount(db, "search_variant_ai")).isEqualTo(1)
        assertThat(marker(db)).isEqualTo(SearchIndexSync.VERSION)
    }

    @Test
    fun massaDe10000VariantesMedeAInstalacaoEAberturaSeguinte() = runBlocking<Unit> {
        val db = database.openHelper.writableDatabase
        seedTenThousandVariants(db)

        val firstStart = System.nanoTime()
        SearchIndexSync.install(db)
        val firstMs = (System.nanoTime() - firstStart) / 1_000_000
        assertThat(count(db, "search_index")).isEqualTo(10_000)
        assertThat(database.searchIndexDao().searchVariantIds("twin", 10)).hasSize(10)

        val reopenStart = System.nanoTime()
        SearchIndexSync.install(db)
        val reopenMs = (System.nanoTime() - reopenStart) / 1_000_000
        assertThat(count(db, "search_index")).isEqualTo(10_000)

        println(
            "A-02: 10000 variantes — instalacao ${firstMs} ms; abertura seguinte ${reopenMs} ms",
        )
        assertThat(firstMs).isLessThan(10_000L)
        assertThat(reopenMs).isLessThan(1_000L)
    }

    private fun seedOneVariant(db: SupportSQLiteDatabase) {
        db.execSQL("INSERT INTO manufacturer (id, name, created_at, updated_at) VALUES ('m1', 'Mattel', 0, 0)")
        db.execSQL(
            "INSERT INTO car_model (id, manufacturer_id, name, scale, created_at, updated_at) " +
                "VALUES ('model1', 'm1', 'Twin Mill', '1:64', 0, 0)",
        )
        db.execSQL(
            "INSERT INTO variant (id, model_id, fingerprint, created_at, updated_at) " +
                "VALUES ('variant1', 'model1', 'fp-1', 0, 0)",
        )
    }

    private fun seedTenThousandVariants(db: SupportSQLiteDatabase) {
        db.execSQL("INSERT INTO manufacturer (id, name, created_at, updated_at) VALUES ('m1', 'Mattel', 0, 0)")
        db.execSQL(
            "INSERT INTO car_model (id, manufacturer_id, name, scale, created_at, updated_at) " +
                "VALUES ('model1', 'm1', 'Twin Mill', '1:64', 0, 0)",
        )
        db.execSQL(
            "WITH RECURSIVE n(x) AS (SELECT 1 UNION ALL SELECT x + 1 FROM n WHERE x < 10000) " +
                "INSERT INTO variant (id, model_id, fingerprint, created_at, updated_at) " +
                "SELECT 'v' || x, 'model1', 'fp-' || x, 0, 0 FROM n",
        )
    }

    private fun marker(db: SupportSQLiteDatabase): String? =
        db.query(
            "SELECT value FROM app_setting WHERE key = ?",
            arrayOf<Any?>(SearchIndexSync.MARKER_KEY),
        ).use { cursor ->
            if (cursor.moveToFirst()) cursor.getString(0) else null
        }

    private fun count(db: SupportSQLiteDatabase, table: String): Int =
        db.query("SELECT COUNT(*) FROM $table").use { cursor ->
            if (cursor.moveToFirst()) cursor.getInt(0) else 0
        }

    private fun triggerCount(db: SupportSQLiteDatabase, name: String): Int =
        db.query(
            "SELECT COUNT(*) FROM sqlite_master WHERE type = 'trigger' AND name = ?",
            arrayOf<Any?>(name),
        ).use { cursor ->
            if (cursor.moveToFirst()) cursor.getInt(0) else 0
        }
}
