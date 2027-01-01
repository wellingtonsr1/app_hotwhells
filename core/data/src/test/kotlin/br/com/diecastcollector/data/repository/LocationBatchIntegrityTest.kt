package br.com.diecastcollector.data.repository

import android.database.Cursor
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
import br.com.diecastcollector.domain.model.ExemplarStatus
import br.com.diecastcollector.domain.model.LocationType
import br.com.diecastcollector.domain.repository.ExemplarMoveRequest
import com.google.common.truth.Truth.assertThat
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * T009 (FR-844–FR-845, FR-850; BR-803, BR-815; I-041-01…09): integridade e regressão de
 * dados depois da movimentação em lote, no banco de verdade (Room em memória via Robolectric).
 *
 * Confere, antes e depois do lote:
 * - schema v9 e `PRAGMA foreign_key_check` vazio;
 * - snapshot linha a linha de todas as tabelas: só `exemplar`, `movement` e `history_entry`
 *   mudam; as demais (catálogo, localizações, anúncios, negociações, financeiro, fotos…)
 *   ficam iguais;
 * - as consultas que alimentam Localizações (contagem por localização) e a ficha refletem o
 *   destino;
 * - a observação própria do exemplar e a versão são preservadas (a observação da operação
 *   fica só nos movimentos).
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
public class LocationBatchIntegrityTest {

    private lateinit var database: AppDatabase
    private lateinit var repository: ExemplarRepositoryImpl

    private val clock: Clock =
        Clock.fixed(Instant.parse("2026-12-31T12:00:00Z"), ZoneOffset.UTC)

    @Before
    public fun setUp() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        database = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .addCallback(AppDatabase.CALLBACK)
            .allowMainThreadQueries()
            .build()
        repository = ExemplarRepositoryImpl(
            database = database,
            transactionRunner = TransactionRunner(database),
            auditLogWriter = AuditLogWriter(database.historyDao()),
            clock = clock,
        )
    }

    @After
    public fun tearDown() {
        database.close()
    }

    @Test
    public fun `lote mantem schema v9 foreign keys vazias e nao toca as outras tabelas`(): Unit =
        runBlocking {
            seed()
            insertExemplar("b1", "loc1")
            insertExemplar("b2", "loc1")
            val antes = snapshot()
            assertThat(antes.keys).containsAtLeast(
                "exemplar",
                "movement",
                "history_entry",
                "location",
                "car_model",
            )

            val result = repository.moveMany(
                requests = listOf(
                    ExemplarMoveRequest("b1", 0L),
                    ExemplarMoveRequest("b2", 0L),
                ),
                toLocationId = "loc2",
                note = "  Reorganização da coleção  ",
            )

            assertThat(result.getOrThrow()).isEqualTo(2)

            assertThat(versaoDoSchema()).isEqualTo(AppDatabase.VERSION)
            assertThat(versaoDoSchema()).isEqualTo(9)
            assertThat(foreignKeyCheck()).isEmpty()

            val depois = snapshot()
            val alteradas = depois.filter { (tabela, linhas) -> antes[tabela] != linhas }.keys
            assertThat(alteradas).containsExactly("exemplar", "movement", "history_entry")
            // Tabelas de outros módulos continuam vazias e intocadas pelo lote.
            listOf("advertisement", "negotiation", "photo", "acquisition").forEach { tabela ->
                assertThat(depois[tabela]).isEqualTo(antes[tabela])
            }
        }

    @Test
    public fun `lote alimenta contagem por localizacao e ficha e preserva observacao`(): Unit =
        runBlocking {
            seed()
            insertExemplar("b1", "loc1", notes = "Observação própria do exemplar")
            insertExemplar("b2", "loc1")
            insertExemplar("b3", "locSub")

            val antes = database.locationDao().observeOwnedCounts().first()
                .associate { it.locationId to it.total }
            assertThat(antes).containsEntry("loc1", 2)
            assertThat(antes).containsEntry("locSub", 1)

            val result = repository.moveMany(
                requests = listOf(
                    ExemplarMoveRequest("b1", 0L),
                    ExemplarMoveRequest("b2", 0L),
                ),
                toLocationId = "loc2",
                note = "Lote",
            )

            assertThat(result.getOrThrow()).isEqualTo(2)

            val depois = database.locationDao().observeOwnedCounts().first()
                .associate { it.locationId to it.total }
            // A contagem que alimenta a tela de Localizações reflete o destino, sem duplicidade.
            assertThat(depois).containsEntry("loc2", 2)
            assertThat(depois).containsEntry("locSub", 1)
            assertThat(depois).doesNotContainKey("loc1")

            // A ficha (exemplar) mostra o destino; observação própria e versão preservadas.
            val b1 = database.exemplarDao().findById("b1")!!
            assertThat(b1.locationId).isEqualTo("loc2")
            assertThat(b1.notes).isEqualTo("Observação própria do exemplar")
            assertThat(b1.rowVersion).isEqualTo(1L)
            assertThat(b1.status).isEqualTo(ExemplarStatus.OWNED.name)

            // Histórico por exemplar registra a origem real e a observação da operação.
            val movimento = database.movementDao().observeByExemplar("b1").first().single()
            assertThat(movimento.fromLocationId).isEqualTo("loc1")
            assertThat(movimento.toLocationId).isEqualTo("loc2")
            assertThat(movimento.note).isEqualTo("Lote")
            val b3 = database.exemplarDao().findById("b3")!!
            assertThat(b3.locationId).isEqualTo("locSub")
            assertThat(b3.rowVersion).isEqualTo(0L)
        }

    private fun versaoDoSchema(): Int {
        val db = database.openHelper.writableDatabase
        db.query("PRAGMA user_version").use { cursor ->
            cursor.moveToFirst()
            return cursor.getInt(0)
        }
    }

    private fun foreignKeyCheck(): List<String> {
        val db = database.openHelper.writableDatabase
        val saida = mutableListOf<String>()
        db.query("PRAGMA foreign_key_check").use { cursor ->
            while (cursor.moveToNext()) {
                saida += (0 until cursor.columnCount).joinToString("|") { i ->
                    cursor.getString(i) ?: "<null>"
                }
            }
        }
        return saida
    }

    /** Snapshot linha a linha das tabelas do banco (exceto as internas do SQLite/Room). */
    private fun snapshot(): Map<String, List<String>> {
        val db = database.openHelper.writableDatabase
        val tabelas = mutableListOf<String>()
        db.query(
            "SELECT name FROM sqlite_master WHERE type='table' " +
                "AND name NOT LIKE 'sqlite_%' " +
                "AND name NOT IN ('android_metadata', 'room_master_table') ORDER BY name",
        ).use { cursor ->
            while (cursor.moveToNext()) tabelas += cursor.getString(0)
        }
        return tabelas.associateWith { tabela ->
            val linhas = mutableListOf<String>()
            db.query("SELECT * FROM \"$tabela\" ORDER BY rowid").use { cursor ->
                while (cursor.moveToNext()) {
                    linhas += (0 until cursor.columnCount).joinToString("|") { i ->
                        valorDaColuna(cursor, i)
                    }
                }
            }
            linhas
        }
    }

    /** Texto/número como veio; BLOB (ex.: foto) vira tamanho + hash; nulo vira `<null>`. */
    private fun valorDaColuna(cursor: Cursor, indice: Int): String = when (cursor.getType(indice)) {
        Cursor.FIELD_TYPE_NULL -> "<null>"
        Cursor.FIELD_TYPE_BLOB -> {
            val blob = cursor.getBlob(indice)
            "blob:${blob.size}:${blob.contentHashCode()}"
        }
        else -> cursor.getString(indice) ?: "<null>"
    }

    private suspend fun seed() {
        database.manufacturerDao().insert(
            ManufacturerEntity("m1", "Mattel", null, null, 0L, 0L),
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
                createdAt = 0L,
                updatedAt = 0L,
            ),
        )
        database.variantDao().insert(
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
        insertLocation("loc1", "Estante da sala", parentId = null)
        insertLocation("loc2", "Caixa Preta", parentId = null)
        insertLocation("locSub", "Gaveta", parentId = "loc1")
    }

    private suspend fun insertLocation(id: String, name: String, parentId: String?) {
        database.locationDao().insert(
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

    private suspend fun insertExemplar(id: String, locationId: String?, notes: String? = null) {
        database.exemplarDao().insert(
            ExemplarEntity(
                id = id,
                variantId = VARIANT_ID,
                internalCode = "HW-B-$id",
                condition = "SEALED",
                packagingCondition = null,
                locationId = locationId,
                status = ExemplarStatus.OWNED.name,
                notes = notes,
                rowVersion = 0L,
                createdAt = 0L,
                updatedAt = 0L,
            ),
        )
    }

    private companion object {
        const val VARIANT_ID = "variant1"
    }
}
