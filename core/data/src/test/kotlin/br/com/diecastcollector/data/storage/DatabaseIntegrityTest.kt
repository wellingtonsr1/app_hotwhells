package br.com.diecastcollector.data.storage

import android.content.Context
import androidx.room.Room
import androidx.test.platform.app.InstrumentationRegistry
import br.com.diecastcollector.data.db.AppDatabase
import br.com.diecastcollector.data.db.DatabaseSchema
import br.com.diecastcollector.data.db.entity.BrandEntity
import br.com.diecastcollector.data.db.entity.ManufacturerEntity
import br.com.diecastcollector.domain.model.IntegrityCheckKind
import br.com.diecastcollector.domain.model.IntegrityState
import br.com.diecastcollector.domain.model.PhotoIntegrity
import br.com.diecastcollector.domain.repository.PhotoIntegrityRepository
import com.google.common.truth.Truth.assertThat
import java.util.concurrent.atomic.AtomicInteger
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Verificação de integridade em banco isolado (Spec 033, T013, FR-006–FR-008).
 * Nunca usa o banco real do usuário.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class DatabaseIntegrityTest {

    private lateinit var context: Context
    private lateinit var database: AppDatabase
    private lateinit var photos: FakePhotoIntegrityRepository
    private lateinit var repository: DatabaseIntegrityRepositoryImpl

    @Before
    fun setUp() {
        context = InstrumentationRegistry.getInstrumentation().targetContext
        context.deleteDatabase(DB_NAME)
        database = openDatabase()
        photos = FakePhotoIntegrityRepository()
        repository = DatabaseIntegrityRepositoryImpl(database, photos)
    }

    @After
    fun tearDown() {
        runCatching { database.close() }
        context.deleteDatabase(DB_NAME)
    }

    @Test
    fun `banco integro devolve INTACT com todos os itens verificados`() = runBlocking<Unit> {
        val result = repository.check()

        assertThat(result.state).isEqualTo(IntegrityState.INTACT)
        assertThat(result.schemaVersion).isEqualTo(AppDatabase.VERSION)
        assertThat(result.expectedSchemaVersion).isEqualTo(AppDatabase.VERSION)
        assertThat(result.issueCount).isEqualTo(0)
        assertThat(result.violationCount).isEqualTo(0)
        assertThat(result.items.map { it.kind }).containsExactly(
            IntegrityCheckKind.STRUCTURAL,
            IntegrityCheckKind.FOREIGN_KEYS,
            IntegrityCheckKind.SCHEMA_VERSION,
            IntegrityCheckKind.REQUIRED_STRUCTURES,
            IntegrityCheckKind.PHOTOS,
        )
        assertThat(result.items.all { it.passed }).isTrue()
        assertThat(result.issues).isEmpty()
        assertThat(database.openHelper.readableDatabase.query(
            "SELECT COUNT(*) FROM sqlite_master WHERE type = 'table' AND name = 'advertisement_closure'",
        ).use { cursor -> cursor.moveToFirst(); cursor.getInt(0) }).isEqualTo(1)
        assertThat(result.checkedAt).isNotNull()
        assertThat(result.durationMs).isAtLeast(0)
    }

    @Test
    fun `tabela obrigatoria ausente devolve FAILED`() = runBlocking<Unit> {
        val db = database.openHelper.writableDatabase
        db.execSQL("PRAGMA foreign_keys=OFF")
        db.execSQL("DROP TABLE duplicate_offer")

        val result = repository.check()

        assertThat(result.state).isEqualTo(IntegrityState.FAILED)
        val structure = result.items.first { it.kind == IntegrityCheckKind.REQUIRED_STRUCTURES }
        assertThat(structure.passed).isFalse()
        assertThat(result.issues.any { it.kind == IntegrityCheckKind.REQUIRED_STRUCTURES }).isTrue()
    }

    @Test
    fun `versao de esquema diferente devolve FAILED`() = runBlocking<Unit> {
        val db = database.openHelper.writableDatabase
        db.version = 4

        val result = repository.check()

        assertThat(result.state).isEqualTo(IntegrityState.FAILED)
        assertThat(result.schemaVersion).isEqualTo(4)
        assertThat(result.expectedSchemaVersion).isEqualTo(AppDatabase.VERSION)
        val schema = result.items.first { it.kind == IntegrityCheckKind.SCHEMA_VERSION }
        assertThat(schema.passed).isFalse()
    }

    @Test
    fun `chave estrangeira violada devolve FAILED`() = runBlocking<Unit> {
        val db = database.openHelper.writableDatabase
        db.execSQL("PRAGMA foreign_keys=OFF")
        db.execSQL(
            "INSERT INTO brand (id, manufacturer_id, name, archived_at) " +
                "VALUES ('b-orfa', 'nao-existe', 'Marca', NULL)",
        )

        val result = repository.check()

        assertThat(result.state).isEqualTo(IntegrityState.FAILED)
        assertThat(result.violationCount).isAtLeast(1)
        val fk = result.items.first { it.kind == IntegrityCheckKind.FOREIGN_KEYS }
        assertThat(fk.passed).isFalse()
        assertThat(result.issues.any { it.kind == IntegrityCheckKind.FOREIGN_KEYS }).isTrue()
    }

    @Test
    fun `banco integro com fotos ausentes ou orfas devolve ATTENTION`() = runBlocking<Unit> {
        photos.integrity = PhotoIntegrity(photos = 3, missing = 1, orphans = 2)

        val result = repository.check()

        assertThat(result.state).isEqualTo(IntegrityState.ATTENTION)
        assertThat(result.missingPhotos).isEqualTo(1)
        assertThat(result.orphanPhotos).isEqualTo(2)
        val photoItem = result.items.first { it.kind == IntegrityCheckKind.PHOTOS }
        assertThat(photoItem.passed).isFalse()
        assertThat(result.issues.map { it.message }).containsAtLeast(
            "fotos ausentes=1",
            "fotos orfas=2",
        )
    }

    @Test
    fun `falha durante a verificacao devolve NOT_COMPLETED sem excecao`() = runBlocking<Unit> {
        photos.failure = IllegalStateException("banco indisponivel")

        val result = repository.check()

        assertThat(result.state).isEqualTo(IntegrityState.NOT_COMPLETED)
        assertThat(result.issues.any { it.message.contains("banco indisponivel") }).isTrue()
    }

    @Test
    fun `verificacao e somente leitura e nao altera os dados`() = runBlocking<Unit> {
        database.manufacturerDao().insert(ManufacturerEntity("m1", "Hot Wheels", "EUA", null, 0, 0))
        database.brandDao().insert(BrandEntity("b1", "m1", "Hot Wheels", null))
        val before = snapshot()

        val result = repository.check()

        assertThat(result.state).isEqualTo(IntegrityState.INTACT)
        assertThat(snapshot()).isEqualTo(before)
    }

    @Test
    fun `execucoes simultaneas sao serializadas pelo mutex`() = runBlocking<Unit> {
        photos.delayMs = 60

        val results = listOf(
            async(Dispatchers.Default) { repository.check() },
            async(Dispatchers.Default) { repository.check() },
        ).awaitAll()

        assertThat(results.map { it.state }).containsExactly(IntegrityState.INTACT, IntegrityState.INTACT)
        assertThat(photos.auditCalls.get()).isEqualTo(2)
        assertThat(photos.maxConcurrent.get()).isEqualTo(1)
    }

    private fun openDatabase(): AppDatabase = Room
        .databaseBuilder(context, AppDatabase::class.java, DB_NAME)
        .addCallback(AppDatabase.CALLBACK)
        .addMigrations(
            AppDatabase.MIGRATION_1_2,
            AppDatabase.MIGRATION_2_3,
            AppDatabase.MIGRATION_3_4,
            AppDatabase.MIGRATION_4_5,
        )
        .build()

    private fun snapshot(): List<Int> {
        val db = database.openHelper.readableDatabase
        return DatabaseSchema.TABLES.map { table ->
            db.query("SELECT COUNT(*) FROM \"$table\"").use { cursor ->
                if (cursor.moveToFirst()) cursor.getInt(0) else 0
            }
        }
    }

    private class FakePhotoIntegrityRepository : PhotoIntegrityRepository {
        var integrity = PhotoIntegrity()
        var failure: Throwable? = null
        var delayMs: Long = 0
        val auditCalls = AtomicInteger(0)
        val maxConcurrent = AtomicInteger(0)
        private val active = AtomicInteger(0)

        override suspend fun audit(): PhotoIntegrity {
            auditCalls.incrementAndGet()
            val now = active.incrementAndGet()
            maxConcurrent.accumulateAndGet(now, ::maxOf)
            try {
                if (delayMs > 0) delay(delayMs)
                failure?.let { throw it }
                return integrity
            } finally {
                active.decrementAndGet()
            }
        }
    }

    private companion object {
        const val DB_NAME = "integrity-test.db"
    }

    @Test
    fun `vinculo de comprovante invalido e reportado sem apagar dados`() = runBlocking<Unit> {
        val db = database.openHelper.writableDatabase
        db.execSQL("PRAGMA foreign_keys=OFF")
        db.execSQL(
            "INSERT INTO negotiation_snapshot (negotiation_id, source, captured_at, negotiation_type, " +
                "negotiation_status, started_at, closed_at, row_version) " +
                "VALUES ('neg-orfa', 'LEGACY_AT_EMISSION', 1, 'SALE', 'CLOSED', 0, 1, 0)",
        )

        val result = repository.check()

        assertThat(result.state).isEqualTo(IntegrityState.FAILED)
        val fk = result.items.first { it.kind == IntegrityCheckKind.FOREIGN_KEYS }
        assertThat(fk.passed).isFalse()
        assertThat(result.issues.any { it.message.contains("comprovantes_vinculos_invalidos") }).isTrue()
        // Nenhum dado foi apagado pela verificação.
        val count = db.query("SELECT COUNT(*) FROM negotiation_snapshot WHERE negotiation_id = 'neg-orfa'")
            .use { cursor -> cursor.moveToFirst(); cursor.getInt(0) }
        assertThat(count).isEqualTo(1)
    }
}
