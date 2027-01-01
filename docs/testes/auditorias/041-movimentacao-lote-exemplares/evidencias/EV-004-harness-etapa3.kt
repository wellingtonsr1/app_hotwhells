package br.com.diecastcollector.data.repository

import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.test.platform.app.InstrumentationRegistry
import br.com.diecastcollector.data.db.AppDatabase
import br.com.diecastcollector.data.db.AuditLogWriter
import br.com.diecastcollector.data.db.TransactionRunner
import br.com.diecastcollector.data.db.entity.CarModelEntity
import br.com.diecastcollector.data.db.entity.ExemplarEntity
import br.com.diecastcollector.data.db.entity.LocationEntity
import br.com.diecastcollector.data.db.entity.ManufacturerEntity
import br.com.diecastcollector.data.db.entity.VariantEntity
import br.com.diecastcollector.data.storage.FileBackupService
import br.com.diecastcollector.domain.backup.RestoreMode
import br.com.diecastcollector.domain.error.DomainError
import br.com.diecastcollector.domain.model.ExemplarStatus
import br.com.diecastcollector.domain.model.LocationType
import br.com.diecastcollector.domain.repository.ExemplarMoveRequest
import com.google.common.truth.Truth.assertThat
import java.io.File
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset
import java.util.zip.ZipInputStream
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.json.JSONArray
import org.junit.After
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Harness DESCARTÁVEL da AFTC 041 — Etapa 3 (integridade e integração).
 * Roda em banco fictício (Room em memória / arquivo temporário) e é removido depois
 * da execução; o log fica em `docs/testes/auditorias/041-.../evidencias/`.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
public class Aftc041Etapa3TempTest {

    private val context: Context = InstrumentationRegistry.getInstrumentation().targetContext
    private val clock: Clock = Clock.fixed(Instant.parse("2027-01-01T12:00:00Z"), ZoneOffset.UTC)
    private var database: AppDatabase? = null

    @After
    public fun tearDown() {
        runCatching { database?.close() }
        database = null
        context.deleteDatabase(DB_NAME)
        context.deleteDatabase(DB_BACKUP)
        context.deleteDatabase(DB_INTERRUPT)
    }

    @Test
    public fun `falha no insert do movimento desfaz o lote inteiro`(): Unit = runBlocking {
        val db = memoryDb()
        val repo = repo(db)
        seed(db)
        insertExemplar(db, "b1", "loc1")
        insertExemplar(db, "b2", "loc1")
        val antes = snapshot(db)

        db.openHelper.writableDatabase.execSQL(
            "CREATE TRIGGER fail_movement BEFORE INSERT ON movement " +
                "WHEN NEW.exemplar_id = 'b2' " +
                "BEGIN SELECT RAISE(ABORT, 'falha simulada'); END;",
        )

        val result = repo.moveMany(
            listOf(ExemplarMoveRequest("b1", 0L), ExemplarMoveRequest("b2", 0L)),
            "loc2",
            "Lote",
        )

        assertThat(result.isFailure).isTrue()
        assertThat(snapshot(db)).isEqualTo(antes)
        assertThat(foreignKeyCheck(db)).isEmpty()
    }

    @Test
    public fun `falha na atualizacao do segundo exemplar desfaz o lote inteiro`(): Unit = runBlocking {
        val db = memoryDb()
        val repo = repo(db)
        seed(db)
        insertExemplar(db, "b1", "loc1")
        insertExemplar(db, "b2", "loc1")
        val antes = snapshot(db)

        db.openHelper.writableDatabase.execSQL(
            "CREATE TRIGGER fail_update BEFORE UPDATE ON exemplar " +
                "WHEN OLD.id = 'b2' " +
                "BEGIN SELECT RAISE(ABORT, 'falha simulada'); END;",
        )

        val result = repo.moveMany(
            listOf(ExemplarMoveRequest("b1", 0L), ExemplarMoveRequest("b2", 0L)),
            "loc2",
            "Lote",
        )

        assertThat(result.isFailure).isTrue()
        assertThat(snapshot(db)).isEqualTo(antes)
    }

    @Test
    public fun `exemplar removido antes da confirmacao falha sem gravar nada`(): Unit = runBlocking {
        val db = memoryDb()
        val repo = repo(db)
        seed(db)
        insertExemplar(db, "b1", "loc1")
        val antes = snapshot(db)

        val result = repo.moveMany(
            listOf(ExemplarMoveRequest("b1", 0L), ExemplarMoveRequest("ghost", 0L)),
            "loc2",
            null,
        )

        assertThat(result.exceptionOrNull()).isEqualTo(DomainError.NotFound)
        assertThat(snapshot(db)).isEqualTo(antes)
    }

    @Test
    public fun `interrupcao com rollback desfaz escritas parciais`(): Unit = runBlocking {
        val db = fileDb(DB_INTERRUPT, deleteFirst = true)
        seed(db)
        insertExemplar(db, "b1", "loc1")
        db.close()
        database = null

        // Escritas parciais de um lote são desfeitas quando a transação não confirma
        // (equivalente SQL ao que o SQLite faz ao reabrir após morte no meio da transação).
        val path = context.getDatabasePath(DB_INTERRUPT).path
        val raw = SQLiteDatabase.openDatabase(path, null, SQLiteDatabase.OPEN_READWRITE)
        raw.execSQL("BEGIN IMMEDIATE")
        raw.execSQL("UPDATE exemplar SET location_id = 'loc2', row_version = row_version + 1 WHERE id = 'b1'")
        raw.execSQL(
            "INSERT INTO movement (id, exemplar_id, at, from_location_id, to_location_id, note) " +
                "VALUES ('m-parcial', 'b1', 0, 'loc1', 'loc2', NULL)",
        )
        raw.execSQL("ROLLBACK")
        raw.close()

        val reaberto = fileDb(DB_INTERRUPT, deleteFirst = false)
        val b1 = reaberto.exemplarDao().findById("b1")!!
        assertThat(b1.locationId).isEqualTo("loc1")
        assertThat(b1.rowVersion).isEqualTo(0L)
        assertThat(reaberto.movementDao().observeByExemplar("b1").first()).isEmpty()
        assertThat(reaberto.historyDao().observeFor("exemplar", "b1").first()).isEmpty()
        assertThat(foreignKeyCheck(reaberto)).isEmpty()
    }

    @Test
    public fun `reabrir banco apos lote mantem localizacao e historico`(): Unit = runBlocking {
        val db = fileDb(DB_NAME, deleteFirst = true)
        val repo = repo(db)
        seed(db)
        insertExemplar(db, "b1", "loc1")
        insertExemplar(db, "b2", "loc1")

        val result = repo.moveMany(
            listOf(ExemplarMoveRequest("b1", 0L), ExemplarMoveRequest("b2", 0L)),
            "loc2",
            "Reorganização",
        )
        assertThat(result.getOrThrow()).isEqualTo(2)
        db.close()
        database = null

        val reaberto = fileDb(DB_NAME, deleteFirst = false)
        listOf("b1", "b2").forEach { id ->
            val exemplar = reaberto.exemplarDao().findById(id)!!
            assertThat(exemplar.locationId).isEqualTo("loc2")
            assertThat(exemplar.rowVersion).isEqualTo(1L)
            val movimento = reaberto.movementDao().observeByExemplar(id).first().single()
            assertThat(movimento.fromLocationId).isEqualTo("loc1")
            assertThat(movimento.toLocationId).isEqualTo("loc2")
            assertThat(movimento.note).isEqualTo("Reorganização")
            val trilha = reaberto.historyDao().observeFor("exemplar", id).first()
            assertThat(trilha.map { it.field }).contains("location_id")
        }
        assertThat(foreignKeyCheck(reaberto)).isEmpty()
    }

    @Test
    public fun `lote preserva anuncio negociacao financeiro e foto existentes`(): Unit = runBlocking {
        val db = memoryDb()
        val repo = repo(db)
        seed(db)
        insertExemplar(db, "b1", "loc1")
        val sql = db.openHelper.writableDatabase
        sql.execSQL(
            "INSERT INTO acquisition (id, exemplar_id, date, currency, created_at, updated_at) " +
                "VALUES ('acq1', 'b1', '2026-01-01', 'BRL', 0, 0)",
        )
        sql.execSQL(
            "INSERT INTO photo (id, exemplar_id, angle, path, checksum, is_primary, sort_order) " +
                "VALUES ('p1', 'b1', 'FRONT', 'images/b1/front.jpg', 'abc', 0, 0)",
        )
        sql.execSQL(
            "INSERT INTO negotiation (id, exemplar_id, type, status, started_at) " +
                "VALUES ('neg1', 'b1', 'SALE', 'OPEN', 0)",
        )
        sql.execSQL(
            "INSERT INTO advertisement (id, kind, status, template, format, contact_enabled, " +
                "created_at, updated_at, row_version) " +
                "VALUES ('ad1', 'SALE', 'AVAILABLE', 'T1', 'VERTICAL', 0, 0, 0, 0)",
        )
        sql.execSQL(
            "INSERT INTO advertisement_item (id, ad_id, exemplar_id, quantity, sort_order) " +
                "VALUES ('ai1', 'ad1', 'b1', 1, 0)",
        )
        val antes = snapshot(db)

        val result = repo.moveMany(listOf(ExemplarMoveRequest("b1", 0L)), "loc2", "Lote")
        assertThat(result.getOrThrow()).isEqualTo(1)

        val depois = snapshot(db)
        val alteradas = depois.filter { (tabela, linhas) -> antes[tabela] != linhas }.keys
        assertThat(alteradas).containsExactly("exemplar", "movement", "history_entry")
        listOf(
            "advertisement",
            "advertisement_item",
            "negotiation",
            "acquisition",
            "photo",
        ).forEach { tabela ->
            assertThat(depois[tabela]).isEqualTo(antes[tabela])
            assertThat(depois[tabela]).isNotEmpty()
        }
    }

    @Test
    public fun `backup e restauracao preservam localizacao movimento e historico`(): Unit = runBlocking {
        val db = fileDb(DB_BACKUP, deleteFirst = true)
        val repo = repo(db)
        seed(db)
        insertExemplar(db, "b1", "loc1")
        insertExemplar(db, "b2", "loc1")
        assertThat(
            repo.moveMany(
                listOf(ExemplarMoveRequest("b1", 0L), ExemplarMoveRequest("b2", 0L)),
                "loc2",
                "Lote",
            ).getOrThrow(),
        ).isEqualTo(2)

        val service = FileBackupService(context, db, clock)
        val zipFile = File(context.cacheDir, "aftc041-e3-temp-backup.zip")
        zipFile.outputStream().use { output ->
            service.create(output, "0.1.0 (1)", "Teste")
        }
        val entries = readEntries(zipFile)
        assertThat(entries.keys).containsAtLeast(
            "data/exemplar.json",
            "data/movement.json",
            "data/history_entry.json",
        )

        val exemplares = JSONArray(String(entries.getValue("data/exemplar.json"), Charsets.UTF_8))
        val linhaB1 = (0 until exemplares.length()).map { exemplares.getJSONObject(it) }
            .single { it.getString("id") == "b1" }
        assertThat(linhaB1.getString("location_id")).isEqualTo("loc2")

        val movimentos = JSONArray(String(entries.getValue("data/movement.json"), Charsets.UTF_8))
        val movB1 = (0 until movimentos.length()).map { movimentos.getJSONObject(it) }
            .single { it.getString("exemplar_id") == "b1" }
        assertThat(movB1.getString("from_location_id")).isEqualTo("loc1")
        assertThat(movB1.getString("to_location_id")).isEqualTo("loc2")
        assertThat(movB1.getString("note")).isEqualTo("Lote")

        val historico = JSONArray(String(entries.getValue("data/history_entry.json"), Charsets.UTF_8))
        val trilha = (0 until historico.length()).map { historico.getJSONObject(it) }
            .filter { it.getString("entity_id") == "b1" && it.getString("field") == "location_id" }
        assertThat(trilha).isNotEmpty()

        // Depois do backup, o estado atual muda; a restauração devolve vínculos e histórico.
        db.openHelper.writableDatabase.execSQL("DELETE FROM movement")
        db.openHelper.writableDatabase.execSQL("DELETE FROM history_entry")
        db.openHelper.writableDatabase.execSQL(
            "UPDATE exemplar SET location_id = 'loc1', row_version = 0 WHERE id IN ('b1', 'b2')",
        )

        service.restore(zipFile, RestoreMode.REPLACE)
        database = null
        val restaurado = fileDb(DB_BACKUP, deleteFirst = false)
        listOf("b1", "b2").forEach { id ->
            assertThat(restaurado.exemplarDao().findById(id)!!.locationId).isEqualTo("loc2")
            val mov = restaurado.movementDao().observeByExemplar(id).first().single()
            assertThat(mov.fromLocationId).isEqualTo("loc1")
            assertThat(mov.toLocationId).isEqualTo("loc2")
            assertThat(mov.note).isEqualTo("Lote")
            assertThat(
                restaurado.historyDao().observeFor("exemplar", id).first().map { it.field },
            ).contains("location_id")
        }
        zipFile.delete()
    }

    private fun memoryDb(): AppDatabase = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
        .addCallback(AppDatabase.CALLBACK)
        .allowMainThreadQueries()
        .build()
        .also { database = it }

    private fun fileDb(name: String, deleteFirst: Boolean): AppDatabase {
        if (deleteFirst) context.deleteDatabase(name)
        return Room.databaseBuilder(context, AppDatabase::class.java, name)
            .addCallback(AppDatabase.CALLBACK)
            .allowMainThreadQueries()
            .build()
            .also { database = it }
    }

    private fun repo(db: AppDatabase): ExemplarRepositoryImpl = ExemplarRepositoryImpl(
        database = db,
        transactionRunner = TransactionRunner(db),
        auditLogWriter = AuditLogWriter(db.historyDao()),
        clock = clock,
    )

    private suspend fun seed(db: AppDatabase) {
        db.manufacturerDao().insert(ManufacturerEntity("m1", "Mattel", null, null, 0L, 0L))
        db.carModelDao().insert(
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
                createdAt = 0L,
                updatedAt = 0L,
            ),
        )
        db.variantDao().insert(
            VariantEntity(
                id = VARIANT_ID,
                modelId = "model1",
                fingerprint = "fp-twin-mill-red",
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
        insertLocation(db, "loc1", "Estante da sala", null)
        insertLocation(db, "loc2", "Caixa Preta", null)
    }

    private suspend fun insertLocation(db: AppDatabase, id: String, name: String, parentId: String?) {
        db.locationDao().insert(
            LocationEntity(
                id = id,
                type = LocationType.RACK.name,
                name = name,
                parentId = parentId,
                archivedAt = null,
                createdAt = 0L,
                updatedAt = 0L,
            ),
        )
    }

    private suspend fun insertExemplar(db: AppDatabase, id: String, locationId: String?) {
        db.exemplarDao().insert(
            ExemplarEntity(
                id = id,
                variantId = VARIANT_ID,
                internalCode = "HW-B-$id",
                condition = "SEALED",
                packagingCondition = null,
                locationId = locationId,
                status = ExemplarStatus.OWNED.name,
                notes = null,
                rowVersion = 0L,
                createdAt = 0L,
                updatedAt = 0L,
            ),
        )
    }

    private fun snapshot(db: AppDatabase): Map<String, List<String>> {
        val sql = db.openHelper.writableDatabase
        val tabelas = mutableListOf<String>()
        sql.query(
            "SELECT name FROM sqlite_master WHERE type='table' " +
                "AND name NOT LIKE 'sqlite_%' " +
                "AND name NOT IN ('android_metadata', 'room_master_table') ORDER BY name",
        ).use { cursor ->
            while (cursor.moveToNext()) tabelas += cursor.getString(0)
        }
        return tabelas.associateWith { tabela ->
            val linhas = mutableListOf<String>()
            sql.query("SELECT * FROM \"$tabela\" ORDER BY rowid").use { cursor ->
                while (cursor.moveToNext()) {
                    linhas += (0 until cursor.columnCount).joinToString("|") { i ->
                        when (cursor.getType(i)) {
                            Cursor.FIELD_TYPE_NULL -> "<null>"
                            Cursor.FIELD_TYPE_BLOB -> {
                                val blob = cursor.getBlob(i)
                                "blob:${blob.size}:${blob.contentHashCode()}"
                            }
                            else -> cursor.getString(i) ?: "<null>"
                        }
                    }
                }
            }
            linhas
        }
    }

    private fun foreignKeyCheck(db: AppDatabase): List<String> {
        val out = mutableListOf<String>()
        db.openHelper.writableDatabase.query("PRAGMA foreign_key_check").use { cursor ->
            while (cursor.moveToNext()) {
                out += (0 until cursor.columnCount).joinToString("|") { i ->
                    cursor.getString(i) ?: "<null>"
                }
            }
        }
        return out
    }

    private fun readEntries(file: File): Map<String, ByteArray> {
        val map = mutableMapOf<String, ByteArray>()
        ZipInputStream(file.inputStream()).use { zip ->
            while (true) {
                val entry = zip.nextEntry ?: break
                if (!entry.isDirectory) map[entry.name] = zip.readBytes()
            }
        }
        return map
    }

    private companion object {
        const val VARIANT_ID = "variant1"
        const val DB_NAME = "aftc041-e3-reopen.db"
        const val DB_BACKUP = "aftc041-e3-backup.db"
        const val DB_INTERRUPT = "aftc041-e3-interrupt.db"
    }
}
