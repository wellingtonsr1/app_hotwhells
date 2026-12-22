package br.com.diecastcollector.data.db

import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.test.platform.app.InstrumentationRegistry
import br.com.diecastcollector.data.repository.ExemplarRepositoryImpl
import br.com.diecastcollector.data.repository.ReportRepositoryImpl
import br.com.diecastcollector.data.repository.SearchRepositoryImpl
import br.com.diecastcollector.data.repository.VariantRepositoryImpl
import br.com.diecastcollector.domain.model.SearchFilters
import com.google.common.truth.Truth.assertThat
import java.time.Clock
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * A-01 — paginação das listas e relatórios.
 *
 * Cobre ordem estável, páginas sem sobreposição, `hasMore`, atualização reativa e massa de
 * 10.000 variantes (com tempo medido no `system-out`).
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class PaginationTest {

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
    fun `paginas de variantes cobrem 10000 com ordem estavel e medem tempo`() = runBlocking<Unit> {
        val db = database.openHelper.writableDatabase
        seedCatalog(db, variantCount = 10_000)
        val repository = variantRepository()

        val firstStart = System.nanoTime()
        val first = repository.observeSummariesPage(100, 0).first()
        val firstMs = (System.nanoTime() - firstStart) / 1_000_000

        assertThat(first.items).hasSize(100)
        assertThat(first.hasMore).isTrue()

        val fullStart = System.nanoTime()
        val seen = LinkedHashSet<String>()
        var offset = 0
        var hasMore = true
        var lastHasMore = true
        while (hasMore) {
            val page = repository.observeSummariesPage(500, offset).first()
            assertThat(page.items.size).isAtMost(500)
            seen += page.items.map { it.variantId }
            offset += page.items.size
            hasMore = page.hasMore
            lastHasMore = page.hasMore
        }
        val fullMs = (System.nanoTime() - fullStart) / 1_000_000

        assertThat(seen).hasSize(10_000)
        assertThat(lastHasMore).isFalse()
        println(
            "A-01: 10000 variantes — primeira pagina de 100 em ${firstMs} ms; " +
                "varredura completa em ${fullMs} ms",
        )
        assertThat(firstMs).isLessThan(5_000L)
    }

    @Test
    fun `pagina de variantes reemite quando o acervo muda`() = runBlocking<Unit> {
        val db = database.openHelper.writableDatabase
        seedCatalog(db, variantCount = 3)
        val repository = variantRepository()

        val flow = repository.observeSummariesPage(10, 0)
        assertThat(flow.first().items.map { it.variantId }).hasSize(3)
        assertThat(flow.first().hasMore).isFalse()

        db.execSQL(
            "INSERT INTO variant (id, model_id, fingerprint, created_at, updated_at) " +
                "VALUES ('v-new', 'cm', 'fp-new', 0, 0)",
        )

        val after = flow.first()
        assertThat(after.items.map { it.variantId }).contains("v-new")
        assertThat(after.items).hasSize(4)
    }

    @Test
    fun `paginas de exemplares possuidos nao sobrepoem e ignoram nao possuidos`() =
        runBlocking<Unit> {
            val db = database.openHelper.writableDatabase
            seedCatalog(db, variantCount = 1, exemplarCount = 5, soldCount = 2)
            val repository = exemplarRepository()

            val first = repository.observeOwnedPage(2, 0).first()
            val second = repository.observeOwnedPage(2, 2).first()
            val third = repository.observeOwnedPage(2, 4).first()

            assertThat(first.items).hasSize(2)
            assertThat(first.hasMore).isTrue()
            assertThat(second.items).hasSize(2)
            assertThat(second.hasMore).isTrue()
            assertThat(third.items).hasSize(1)
            assertThat(third.hasMore).isFalse()

            val ids = (first.items + second.items + third.items).map { it.id }
            assertThat(ids).containsExactlyElementsIn(ids.toSet())
            assertThat(ids).hasSize(5)
        }

    @Test
    fun `paginas da busca e da populacao dos relatorios tem ordem estavel e hasMore`() =
        runBlocking<Unit> {
            val db = database.openHelper.writableDatabase
            seedCatalog(db, variantCount = 1, exemplarCount = 25)
            val search = SearchRepositoryImpl(database)
            val reports = ReportRepositoryImpl(database)

            val allSearch = search.observeResults(SearchFilters()).first()
                .map { it.exemplarId }
            val firstSearch = search.observeResultsPage(SearchFilters(), 10, 0).first()
            val secondSearch = search.observeResultsPage(SearchFilters(), 10, 10).first()
            val thirdSearch = search.observeResultsPage(SearchFilters(), 10, 20).first()
            assertThat(firstSearch.items.map { it.exemplarId })
                .containsExactlyElementsIn(allSearch.take(10)).inOrder()
            assertThat(secondSearch.items.map { it.exemplarId })
                .containsExactlyElementsIn(allSearch.drop(10).take(10)).inOrder()
            assertThat(thirdSearch.items.map { it.exemplarId })
                .containsExactlyElementsIn(allSearch.drop(20)).inOrder()
            assertThat(firstSearch.hasMore).isTrue()
            assertThat(secondSearch.hasMore).isTrue()
            assertThat(thirdSearch.hasMore).isFalse()

            val allPopulation = reports.observePopulation().first().exemplars
                .map { it.exemplarId }
            val firstPopulation = reports.observePopulationPage(10, 0).first()
            val secondPopulation = reports.observePopulationPage(10, 10).first()
            val thirdPopulation = reports.observePopulationPage(10, 20).first()
            assertThat(firstPopulation.items.map { it.exemplarId })
                .containsExactlyElementsIn(allPopulation.take(10)).inOrder()
            assertThat(secondPopulation.items.map { it.exemplarId })
                .containsExactlyElementsIn(allPopulation.drop(10).take(10)).inOrder()
            assertThat(thirdPopulation.items.map { it.exemplarId })
                .containsExactlyElementsIn(allPopulation.drop(20)).inOrder()
            assertThat(firstPopulation.hasMore).isTrue()
            assertThat(secondPopulation.hasMore).isTrue()
            assertThat(thirdPopulation.hasMore).isFalse()

            db.execSQL(
                "INSERT INTO exemplar (id, variant_id, internal_code, condition, " +
                    "packaging_condition, location_id, status, notes, row_version, " +
                    "created_at, updated_at) " +
                    "VALUES ('e-extra', 'v1', 'HW-099', 'SEALED', NULL, NULL, 'OWNED', " +
                    "NULL, 0, 0, 0)",
            )
            val afterInsert = search.observeResultsPage(SearchFilters(), 30, 0).first()
            assertThat(afterInsert.items.map { it.exemplarId }).contains("e-extra")
            assertThat(afterInsert.items).hasSize(26)
        }

    private fun variantRepository(): VariantRepositoryImpl = VariantRepositoryImpl(
        database = database,
        transactionRunner = TransactionRunner(database),
        auditLogWriter = AuditLogWriter(database.historyDao()),
        clock = Clock.systemUTC(),
    )

    private fun exemplarRepository(): ExemplarRepositoryImpl = ExemplarRepositoryImpl(
        database = database,
        transactionRunner = TransactionRunner(database),
        auditLogWriter = AuditLogWriter(database.historyDao()),
        clock = Clock.systemUTC(),
    )

    private fun seedCatalog(
        db: SupportSQLiteDatabase,
        variantCount: Int,
        exemplarCount: Int = 0,
        soldCount: Int = 0,
    ) {
        db.execSQL(
            "INSERT INTO manufacturer (id, name, created_at, updated_at) " +
                "VALUES ('mf', 'Hot Wheels', 0, 0)",
        )
        db.execSQL(
            "INSERT INTO car_model (id, manufacturer_id, name, scale, created_at, updated_at) " +
                "VALUES ('cm', 'mf', 'Twin Mill', '1:64', 0, 0)",
        )
        if (variantCount == 1) {
            db.execSQL(
                "INSERT INTO variant (id, model_id, fingerprint, created_at, updated_at) " +
                    "VALUES ('v1', 'cm', 'fp-1', 0, 0)",
            )
        } else {
            db.execSQL(
                "WITH RECURSIVE n(x) AS (SELECT 1 UNION ALL SELECT x + 1 FROM n WHERE x < $variantCount) " +
                    "INSERT INTO variant (id, model_id, fingerprint, created_at, updated_at) " +
                    "SELECT 'v' || x, 'cm', 'fp-' || x, 0, 0 FROM n",
            )
        }
        if (exemplarCount > 0) {
            db.execSQL(
                "WITH RECURSIVE n(x) AS (SELECT 1 UNION ALL SELECT x + 1 FROM n WHERE x < $exemplarCount) " +
                    "INSERT INTO exemplar (id, variant_id, internal_code, condition, " +
                    "packaging_condition, location_id, status, notes, row_version, created_at, updated_at) " +
                    "SELECT 'e' || x, 'v1', 'HW-' || x, 'SEALED', NULL, NULL, 'OWNED', NULL, 0, x, x FROM n",
            )
        }
        if (soldCount > 0) {
            db.execSQL(
                "WITH RECURSIVE n(x) AS (SELECT 1 UNION ALL SELECT x + 1 FROM n WHERE x < $soldCount) " +
                    "INSERT INTO exemplar (id, variant_id, internal_code, condition, " +
                    "packaging_condition, location_id, status, notes, row_version, created_at, updated_at) " +
                    "SELECT 's' || x, 'v1', 'SOLD-' || x, 'SEALED', NULL, NULL, 'SOLD', NULL, 0, x, x FROM n",
            )
        }
    }
}
