package br.com.diecastcollector.data.repository

import android.content.Context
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
import br.com.diecastcollector.domain.error.DomainError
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
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Harness DESCARTÁVEL da AFTC 041 — Etapa 4 (fechamento de lacunas da Etapa 2 no
 * repositório, banco fictício em memória). Removido depois da execução; log e fonte
 * ficam em `docs/testes/auditorias/041-movimentacao-lote-exemplares/evidencias/`.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
public class Aftc041Etapa4TempTest {

    private val context: Context = InstrumentationRegistry.getInstrumentation().targetContext
    private val clock: Clock = Clock.fixed(Instant.parse("2027-01-01T12:00:00Z"), ZoneOffset.UTC)
    private var database: AppDatabase? = null

    @After
    public fun tearDown() {
        runCatching { database?.close() }
        database = null
    }

    @Test
    public fun `individual para sem localizacao`(): Unit = runBlocking {
        val db = memoryDb()
        seed(db)
        insertExemplar(db, "b1", "loc1")
        val repo = repo(db)

        val result = repo.move("b1", null, 0L, null)

        assertThat(result.isSuccess).isTrue()
        val b1 = db.exemplarDao().findById("b1")!!
        assertThat(b1.locationId).isNull()
        assertThat(b1.status).isEqualTo(ExemplarStatus.OWNED.name)
        val mov = db.movementDao().observeByExemplar("b1").first().single()
        assertThat(mov.fromLocationId).isEqualTo("loc1")
        assertThat(mov.toLocationId).isNull()
        assertThat(mov.note).isNull()
    }

    @Test
    public fun `individual sem observacao`(): Unit = runBlocking {
        val db = memoryDb()
        seed(db)
        insertExemplar(db, "b1", "loc1")
        insertExemplar(db, "b2", "loc1")
        val repo = repo(db)

        assertThat(repo.move("b1", "loc2", 0L, null).isSuccess).isTrue()
        // O VM do sheet converte observação vazia em null antes de chamar o repositório.
        assertThat(repo.move("b2", "loc2", 0L, null).isSuccess).isTrue()

        listOf("b1", "b2").forEach { id ->
            val mov = db.movementDao().observeByExemplar(id).first().single()
            assertThat(mov.toLocationId).isEqualTo("loc2")
            assertThat(mov.note).isNull()
        }
    }

    @Test
    public fun `individual apos lote`(): Unit = runBlocking {
        val db = memoryDb()
        seed(db)
        insertLocation(db, "loc3", "Caixa Azul", null)
        insertExemplar(db, "b1", "loc1")
        insertExemplar(db, "b2", "loc1")
        val repo = repo(db)

        assertThat(
            repo.moveMany(
                listOf(ExemplarMoveRequest("b1", 0L), ExemplarMoveRequest("b2", 0L)),
                "loc2",
                null,
            ).getOrThrow(),
        ).isEqualTo(2)
        assertThat(repo.move("b1", "loc3", 1L, "Pela ficha").isSuccess).isTrue()

        val b1 = db.exemplarDao().findById("b1")!!
        assertThat(b1.locationId).isEqualTo("loc3")
        assertThat(b1.rowVersion).isEqualTo(2L)
        val movimentos = db.movementDao().observeByExemplar("b1").first()
            .map { it.fromLocationId to it.toLocationId }
        assertThat(movimentos).containsExactly("loc1" to "loc2", "loc2" to "loc3")
        val b2 = db.exemplarDao().findById("b2")!!
        assertThat(b2.locationId).isEqualTo("loc2")
    }

    @Test
    public fun `selecao aceita condicoes diferentes`(): Unit = runBlocking {
        val db = memoryDb()
        seed(db)
        insertExemplar(db, "b1", "loc1", condition = "LOOSE")
        insertExemplar(db, "b2", "loc1", condition = "SEALED")
        insertExemplar(db, "b3", "loc1", condition = "DAMAGED")

        val linhas = db.locationDao().observeContents("loc1").first()
        assertThat(linhas).hasSize(3)
        assertThat(linhas.map { it.condition }).containsExactly("LOOSE", "SEALED", "DAMAGED")

        val repo = repo(db)
        val result = repo.moveMany(
            linhas.map { ExemplarMoveRequest(it.exemplarId, it.rowVersion) },
            "loc2",
            null,
        )
        assertThat(result.getOrThrow()).isEqualTo(3)
        assertThat(db.locationDao().observeContents("loc2").first()).hasSize(3)
    }

    @Test
    public fun `movimentacoes sucessivas a b c`(): Unit = runBlocking {
        val db = memoryDb()
        seed(db)
        insertLocation(db, "loc3", "Caixa Azul", null)
        insertExemplar(db, "b1", "loc1")
        val repo = repo(db)

        assertThat(repo.move("b1", "loc2", 0L, null).isSuccess).isTrue()
        assertThat(repo.move("b1", "loc3", 1L, null).isSuccess).isTrue()

        val b1 = db.exemplarDao().findById("b1")!!
        assertThat(b1.locationId).isEqualTo("loc3")
        assertThat(b1.rowVersion).isEqualTo(2L)
        val movimentos = db.movementDao().observeByExemplar("b1").first()
            .map { it.fromLocationId to it.toLocationId }
        assertThat(movimentos).containsExactly("loc1" to "loc2", "loc2" to "loc3")
        val trilha = db.historyDao().observeFor("exemplar", "b1").first()
            .filter { it.field == "location_id" }
        assertThat(trilha).hasSize(2)
    }

    @Test
    public fun `exemplar originalmente sem localizacao`(): Unit = runBlocking {
        val db = memoryDb()
        seed(db)
        insertExemplar(db, "b1", null)
        val repo = repo(db)

        val result = repo.move("b1", "loc2", 0L, null)

        assertThat(result.isSuccess).isTrue()
        assertThat(db.exemplarDao().findById("b1")!!.locationId).isEqualTo("loc2")
        val mov = db.movementDao().observeByExemplar("b1").first().single()
        assertThat(mov.fromLocationId).isNull()
        assertThat(mov.toLocationId).isEqualTo("loc2")
        val trilha = db.historyDao().observeFor("exemplar", "b1").first()
            .single { it.field == "location_id" }
        assertThat(trilha.oldValue).isNull()
        assertThat(trilha.newValue).isEqualTo("loc2")
    }

    @Test
    public fun `repetir lote movendo de volta`(): Unit = runBlocking {
        val db = memoryDb()
        seed(db)
        insertExemplar(db, "b1", "loc1")
        insertExemplar(db, "b2", "loc1")
        val repo = repo(db)

        assertThat(
            repo.moveMany(
                listOf(ExemplarMoveRequest("b1", 0L), ExemplarMoveRequest("b2", 0L)),
                "loc2",
                "Ida",
            ).getOrThrow(),
        ).isEqualTo(2)
        assertThat(
            repo.moveMany(
                listOf(ExemplarMoveRequest("b1", 1L), ExemplarMoveRequest("b2", 1L)),
                "loc1",
                "Volta",
            ).getOrThrow(),
        ).isEqualTo(2)

        listOf("b1", "b2").forEach { id ->
            val exemplar = db.exemplarDao().findById(id)!!
            assertThat(exemplar.locationId).isEqualTo("loc1")
            assertThat(exemplar.rowVersion).isEqualTo(2L)
            val movimentos = db.movementDao().observeByExemplar(id).first()
                .map { Triple(it.fromLocationId, it.toLocationId, it.note) }
            assertThat(movimentos).containsExactly(
                Triple("loc1", "loc2", "Ida"),
                Triple("loc2", "loc1", "Volta"),
            )
            val trilha = db.historyDao().observeFor("exemplar", id).first()
                .filter { it.field == "location_id" }
            assertThat(trilha).hasSize(2)
        }
    }

    @Test
    public fun `lote apos movimentacao individual`(): Unit = runBlocking {
        val db = memoryDb()
        seed(db)
        insertLocation(db, "loc3", "Caixa Azul", null)
        insertExemplar(db, "b1", "loc1")
        insertExemplar(db, "b2", "loc1")
        val repo = repo(db)

        assertThat(repo.move("b1", "loc2", 0L, null).isSuccess).isTrue()
        val result = repo.moveMany(
            listOf(ExemplarMoveRequest("b1", 1L), ExemplarMoveRequest("b2", 0L)),
            "loc3",
            "Lote",
        )

        assertThat(result.getOrThrow()).isEqualTo(2)
        listOf("b1", "b2").forEach { id ->
            assertThat(db.exemplarDao().findById(id)!!.locationId).isEqualTo("loc3")
        }
        assertThat(db.movementDao().observeByExemplar("b1").first()).hasSize(2)
        assertThat(db.movementDao().observeByExemplar("b2").first()).hasSize(1)
    }

    @Test
    public fun `localizacao aberta arquivada`(): Unit = runBlocking {
        val db = memoryDb()
        seed(db)
        insertLocation(db, "locArq", "Caixa Antiga", null, archivedAt = 1L)
        insertExemplar(db, "b1", "locArq")
        insertExemplar(db, "b2", "locArq")
        val repo = repo(db)

        // Origem arquivada continua visível e pode ser movida para destino ativo.
        assertThat(db.locationDao().observeContents("locArq").first()).hasSize(2)
        assertThat(
            repo.moveMany(listOf(ExemplarMoveRequest("b1", 0L)), "loc2", null).getOrThrow(),
        ).isEqualTo(1)
        assertThat(db.exemplarDao().findById("b1")!!.locationId).isEqualTo("loc2")
        // Origem arquivada → Sem localização também é permitido (individual).
        assertThat(repo.move("b2", null, 0L, null).isSuccess).isTrue()
        assertThat(db.exemplarDao().findById("b2")!!.locationId).isNull()

        // Destino arquivado é bloqueado sem gravar nada.
        val recusa = repo.moveMany(listOf(ExemplarMoveRequest("b1", 1L)), "locArq", null)
        assertThat(recusa.exceptionOrNull()).isInstanceOf(DomainError.Validation::class.java)
        assertThat(db.exemplarDao().findById("b1")!!.locationId).isEqualTo("loc2")
        assertThat(db.movementDao().observeByExemplar("b1").first()).hasSize(1)
    }

    private fun memoryDb(): AppDatabase = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
        .addCallback(AppDatabase.CALLBACK)
        .allowMainThreadQueries()
        .build()
        .also { database = it }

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

    private suspend fun insertLocation(
        db: AppDatabase,
        id: String,
        name: String,
        parentId: String?,
        archivedAt: Long? = null,
    ) {
        db.locationDao().insert(
            LocationEntity(
                id = id,
                type = LocationType.RACK.name,
                name = name,
                parentId = parentId,
                archivedAt = archivedAt,
                createdAt = 0L,
                updatedAt = 0L,
            ),
        )
    }

    private suspend fun insertExemplar(
        db: AppDatabase,
        id: String,
        locationId: String?,
        condition: String = "SEALED",
    ) {
        db.exemplarDao().insert(
            ExemplarEntity(
                id = id,
                variantId = VARIANT_ID,
                internalCode = "HW-B-$id",
                condition = condition,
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

    private companion object {
        const val VARIANT_ID = "variant1"
    }
}
