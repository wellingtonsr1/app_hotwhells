package br.com.diecastcollector.data.repository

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
import br.com.diecastcollector.domain.model.Condition
import br.com.diecastcollector.domain.model.ExemplarStatus
import br.com.diecastcollector.domain.model.IsoDate
import br.com.diecastcollector.domain.model.LocationType
import br.com.diecastcollector.domain.model.MoneyCents
import br.com.diecastcollector.domain.model.PackagingCondition
import br.com.diecastcollector.domain.repository.ExemplarMoveRequest
import br.com.diecastcollector.domain.repository.NewAcquisition
import br.com.diecastcollector.domain.repository.NewExemplar
import com.google.common.truth.Truth.assertThat
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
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
 * Integração do cadastro de exemplar (T030).
 *
 * Verifica a regra 1 de `data-model.md` no banco de verdade: exemplar, aquisição,
 * movimentação inicial e trilha de auditoria nascem juntos. Também confere que uma
 * falha no meio não deixa metade do cadastro gravada.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
public class ExemplarRepositoryTest {

    private lateinit var database: AppDatabase
    private lateinit var repository: ExemplarRepositoryImpl

    private val fixedClock: Clock = Clock.fixed(Instant.parse("2026-11-16T12:00:00Z"), ZoneOffset.UTC)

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
            clock = fixedClock,
        )
    }

    @After
    public fun tearDown() {
        database.close()
    }

    @Test
    public fun `cadastro grava exemplar aquisicao movimentacao e auditoria juntos`(): Unit = runBlocking {
        seedCatalog()

        val result = repository.add(
            NewExemplar(
                variantId = VARIANT_ID,
                condition = Condition.SEALED,
                locationId = LOCATION_ID,
                notes = "Caixa com marca de estoque",
                acquisition = NewAcquisition(
                    date = IsoDate(LocalDate.of(2026, 11, 10)),
                    price = MoneyCents(5900),
                    shipping = MoneyCents(1200),
                ),
            ),
        )

        assertThat(result.isSuccess).isTrue()
        val outcome = result.getOrThrow()
        assertThat(outcome.sameVariantCount).isEqualTo(1)
        assertThat(outcome.exemplar.internalCode).isEqualTo("HW-000001")

        val exemplarId = outcome.exemplar.id
        assertThat(database.exemplarDao().findById(exemplarId)).isNotNull()
        assertThat(database.acquisitionDao().findByExemplar(exemplarId)?.priceCents).isEqualTo(5900L)

        val movements = database.movementDao().observeByExemplar(exemplarId).first()
        assertThat(movements).hasSize(1)
        assertThat(movements.first().toLocationId).isEqualTo(LOCATION_ID)

        val history = database.historyDao().observeFor("exemplar", exemplarId).first()
        assertThat(history.map { it.field }).contains("created")
    }

    @Test
    public fun `segundo exemplar da variante conta dois`(): Unit = runBlocking {
        seedCatalog()

        repository.add(NewExemplar(variantId = VARIANT_ID, condition = Condition.SEALED))
        val second = repository.add(NewExemplar(variantId = VARIANT_ID, condition = Condition.LOOSE))

        assertThat(second.getOrThrow().sameVariantCount).isEqualTo(2)
        assertThat(second.getOrThrow().exemplar.internalCode).isEqualTo("HW-000002")
    }

    @Test
    public fun `exemplar de variante inexistente falha sem gravar nada`(): Unit = runBlocking {
        val before = database.exemplarDao().countAll()

        val result = repository.add(
            NewExemplar(variantId = "variante-inexistente", condition = Condition.SEALED),
        )

        assertThat(result.isFailure).isTrue()
        assertThat(database.exemplarDao().countAll()).isEqualTo(before)
        assertThat(database.historyDao().observeFor("exemplar", "qualquer").first()).isEmpty()
    }

    @Test
    public fun `mover exemplar grava localizacao e movimentacao`(): Unit = runBlocking {
        seedCatalog()
        val outcome = repository.add(
            NewExemplar(variantId = VARIANT_ID, condition = Condition.SEALED),
        ).getOrThrow()

        val moved = repository.move(
            id = outcome.exemplar.id,
            toLocationId = LOCATION_ID,
            expectedRowVersion = outcome.exemplar.rowVersion,
            note = "Guardado na estante",
        )

        assertThat(moved.isSuccess).isTrue()
        assertThat(database.exemplarDao().findById(outcome.exemplar.id)?.locationId)
            .isEqualTo(LOCATION_ID)
        val movements = database.movementDao().observeByExemplar(outcome.exemplar.id).first()
        assertThat(movements).hasSize(1)
        assertThat(movements.first().note).isEqualTo("Guardado na estante")
    }

    @Test
    public fun `mover com versao desatualizada e recusado sem gravar movimentacao`(): Unit =
        runBlocking {
            seedCatalog()
            val outcome = repository.add(
                NewExemplar(
                    variantId = VARIANT_ID,
                    condition = Condition.SEALED,
                    locationId = LOCATION_ID,
                ),
            ).getOrThrow()
            val exemplarId = outcome.exemplar.id
            val before = database.exemplarDao().findById(exemplarId)!!

            val stale = repository.move(
                id = exemplarId,
                toLocationId = null,
                expectedRowVersion = before.rowVersion + 5,
            )

            assertThat(stale.exceptionOrNull()).isEqualTo(DomainError.StaleWrite)
            val after = database.exemplarDao().findById(exemplarId)!!
            assertThat(after.locationId).isEqualTo(before.locationId)
            assertThat(after.rowVersion).isEqualTo(before.rowVersion)
            // A movimentação inicial do cadastro continua sendo a única.
            assertThat(database.movementDao().observeByExemplar(exemplarId).first()).hasSize(1)
        }

    @Test
    public fun `arquivar com versao desatualizada e recusado e exemplar continua ativo`(): Unit =
        runBlocking {
            seedCatalog()
            val outcome = repository.add(
                NewExemplar(variantId = VARIANT_ID, condition = Condition.SEALED),
            ).getOrThrow()
            val exemplarId = outcome.exemplar.id

            val stale = repository.archive(
                id = exemplarId,
                expectedRowVersion = outcome.exemplar.rowVersion + 5,
            )

            assertThat(stale.exceptionOrNull()).isEqualTo(DomainError.StaleWrite)
            val after = database.exemplarDao().findById(exemplarId)!!
            assertThat(after.status).isEqualTo(ExemplarStatus.OWNED.name)
            assertThat(after.rowVersion).isEqualTo(outcome.exemplar.rowVersion)
        }

    @Test
    public fun `escrita com versao desatualizada e recusada`(): Unit = runBlocking {
        seedCatalog()
        val outcome = repository.add(
            NewExemplar(variantId = VARIANT_ID, condition = Condition.SEALED),
        ).getOrThrow()

        val stale = repository.updateDetails(
            id = outcome.exemplar.id,
            condition = Condition.LOOSE,
            packagingCondition = null,
            notes = null,
            expectedRowVersion = 99L,
        )

        assertThat(stale.isFailure).isTrue()
        assertThat(stale.exceptionOrNull()).isEqualTo(DomainError.StaleWrite)
    }

    @Test
    public fun `editar detalhes grava condicao embalagem e observacoes com auditoria`(): Unit = runBlocking {
        seedCatalog()
        val outcome = repository.add(
            NewExemplar(variantId = VARIANT_ID, condition = Condition.SEALED),
        ).getOrThrow()

        val result = repository.updateDetails(
            id = outcome.exemplar.id,
            condition = Condition.LOOSE,
            packagingCondition = PackagingCondition.OPENED,
            notes = "Solto, sem caixa",
            expectedRowVersion = outcome.exemplar.rowVersion,
        )

        assertThat(result.isSuccess).isTrue()
        val updated = result.getOrThrow()
        assertThat(updated.condition).isEqualTo(Condition.LOOSE)
        assertThat(updated.packagingCondition).isEqualTo(PackagingCondition.OPENED)
        assertThat(updated.notes).isEqualTo("Solto, sem caixa")
        assertThat(updated.rowVersion).isEqualTo(outcome.exemplar.rowVersion + 1)

        val audit = database.historyDao().observeFor("exemplar", updated.id).first().map { it.field }
        assertThat(audit).containsAtLeast("condition", "packaging_condition", "notes")
    }

    @Test
    public fun `arquivar retira do acervo e preserva vinculos e historico`(): Unit = runBlocking {
        seedCatalog()
        val outcome = repository.add(
            NewExemplar(
                variantId = VARIANT_ID,
                condition = Condition.SEALED,
                locationId = LOCATION_ID,
                acquisition = NewAcquisition(
                    date = IsoDate(LocalDate.of(2026, 11, 10)),
                    price = MoneyCents(5900),
                ),
            ),
        ).getOrThrow()
        val exemplarId = outcome.exemplar.id

        val archived = repository.archive(
            id = exemplarId,
            expectedRowVersion = outcome.exemplar.rowVersion,
        )

        assertThat(archived.isSuccess).isTrue()
        assertThat(database.exemplarDao().findById(exemplarId)?.status)
            .isEqualTo(ExemplarStatus.ARCHIVED.name)
        // Nada é apagado: aquisição, movimentação e auditoria continuam no banco (Art. I.7).
        assertThat(database.acquisitionDao().findByExemplar(exemplarId)).isNotNull()
        assertThat(database.movementDao().observeByExemplar(exemplarId).first()).hasSize(1)
        assertThat(database.historyDao().observeFor("exemplar", exemplarId).first().map { it.field })
            .contains("status")

        // Some do acervo e das contagens (FR-044).
        assertThat(repository.observeOwned().first()).isEmpty()
        assertThat(repository.countByVariant(VARIANT_ID)).isEqualTo(0)
        assertThat(database.variantDao().observeSummaries().first().first().exemplarCount).isEqualTo(0)
    }

    @Test
    public fun `exclusao e bloqueada quando existem vinculos`(): Unit = runBlocking {
        seedCatalog()
        val outcome = repository.add(
            NewExemplar(
                variantId = VARIANT_ID,
                condition = Condition.SEALED,
                acquisition = NewAcquisition(
                    date = IsoDate(LocalDate.of(2026, 11, 10)),
                    price = MoneyCents(5900),
                ),
            ),
        ).getOrThrow()

        val dependents = repository.dependents(outcome.exemplar.id)
        val deleted = repository.delete(outcome.exemplar.id)

        assertThat(dependents.hasAny).isTrue()
        assertThat(dependents.acquisitions).isEqualTo(1)
        assertThat(deleted.isFailure).isTrue()
        assertThat(deleted.exceptionOrNull()).isInstanceOf(DomainError.Blocked::class.java)
        assertThat((deleted.exceptionOrNull() as DomainError.Blocked).reason)
            .contains("aquisição")
        assertThat(database.exemplarDao().findById(outcome.exemplar.id)).isNotNull()
    }

    @Test
    public fun `exclusao sem vinculos remove o exemplar`(): Unit = runBlocking {
        seedCatalog()
        val outcome = repository.add(
            NewExemplar(variantId = VARIANT_ID, condition = Condition.SEALED),
        ).getOrThrow()

        assertThat(repository.dependents(outcome.exemplar.id).hasAny).isFalse()
        val deleted = repository.delete(outcome.exemplar.id)

        assertThat(deleted.isSuccess).isTrue()
        assertThat(database.exemplarDao().findById(outcome.exemplar.id)).isNull()
        assertThat(database.exemplarDao().countAll()).isEqualTo(0)
    }

    @Test
    public fun `lote move varios exemplares com movimento individual e auditoria em uma transacao`(): Unit = runBlocking {
        seedCatalog()
        insertLocation("loc2", "Caixa Preta - 02")
        insertExemplar("b1", LOCATION_ID)
        insertExemplar("b2", LOCATION_ID)
        insertExemplar("b3", LOCATION_ID)

        val result = repository.moveMany(
            requests = listOf(
                ExemplarMoveRequest("b1", 0L),
                ExemplarMoveRequest("b2", 0L),
                ExemplarMoveRequest("b3", 0L),
            ),
            toLocationId = "loc2",
            note = "  Reorganização da coleção  ",
        )

        assertThat(result.isSuccess).isTrue()
        assertThat(result.getOrThrow()).isEqualTo(3)
        listOf("b1", "b2", "b3").forEach { id ->
            val exemplar = database.exemplarDao().findById(id)!!
            assertThat(exemplar.locationId).isEqualTo("loc2")
            assertThat(exemplar.rowVersion).isEqualTo(1L)
            assertThat(exemplar.status).isEqualTo(ExemplarStatus.OWNED.name)
            val movement = database.movementDao().observeByExemplar(id).first().single()
            assertThat(movement.fromLocationId).isEqualTo(LOCATION_ID)
            assertThat(movement.toLocationId).isEqualTo("loc2")
            assertThat(movement.note).isEqualTo("Reorganização da coleção")
            assertThat(database.historyDao().observeFor("exemplar", id).first().map { it.field })
                .contains("location_id")
        }
    }

    @Test
    public fun `lote para sem localizacao mantem exemplar owned e nao altera observacoes`(): Unit =
        runBlocking {
            seedCatalog()
            insertExemplar("b1", LOCATION_ID, notes = "Observação própria do exemplar")

            val result = repository.moveMany(
                requests = listOf(ExemplarMoveRequest("b1", 0L)),
                toLocationId = null,
                note = "   ",
            )

            assertThat(result.getOrThrow()).isEqualTo(1)
            val exemplar = database.exemplarDao().findById("b1")!!
            assertThat(exemplar.locationId).isNull()
            assertThat(exemplar.status).isEqualTo(ExemplarStatus.OWNED.name)
            assertThat(exemplar.notes).isEqualTo("Observação própria do exemplar")
            val movement = database.movementDao().observeByExemplar("b1").first().single()
            assertThat(movement.fromLocationId).isEqualTo(LOCATION_ID)
            assertThat(movement.toLocationId).isNull()
            assertThat(movement.note).isNull()
        }

    @Test
    public fun `lote com versao desatualizada no meio desfaz tudo`(): Unit = runBlocking {
        seedCatalog()
        insertLocation("loc2", "Caixa Preta - 02")
        insertExemplar("b1", LOCATION_ID)
        insertExemplar("b2", LOCATION_ID)

        val result = repository.moveMany(
            requests = listOf(
                ExemplarMoveRequest("b1", 0L),
                ExemplarMoveRequest("b2", 99L),
            ),
            toLocationId = "loc2",
            note = null,
        )

        assertThat(result.exceptionOrNull()).isEqualTo(DomainError.StaleWrite)
        listOf("b1", "b2").forEach { id ->
            val exemplar = database.exemplarDao().findById(id)!!
            assertThat(exemplar.locationId).isEqualTo(LOCATION_ID)
            assertThat(exemplar.rowVersion).isEqualTo(0L)
            assertThat(database.movementDao().observeByExemplar(id).first()).isEmpty()
        }
    }

    @Test
    public fun `lote recusa exemplar que nao esta owned sem gravar nada`(): Unit = runBlocking {
        seedCatalog()
        insertLocation("loc2", "Caixa Preta - 02")
        insertExemplar("b1", LOCATION_ID)
        insertExemplar("b2", LOCATION_ID, status = ExemplarStatus.SOLD.name)

        val result = repository.moveMany(
            requests = listOf(ExemplarMoveRequest("b1", 0L), ExemplarMoveRequest("b2", 0L)),
            toLocationId = "loc2",
            note = null,
        )

        assertThat(result.exceptionOrNull()).isInstanceOf(DomainError.Validation::class.java)
        assertThat(database.exemplarDao().findById("b1")!!.locationId).isEqualTo(LOCATION_ID)
        assertThat(database.movementDao().observeByExemplar("b1").first()).isEmpty()
    }

    @Test
    public fun `lote recusa destino inexistente arquivado igual a origem duplicados e vazio`(): Unit =
        runBlocking {
            seedCatalog()
            insertLocation("loc2", "Caixa Preta - 02")
            insertLocation("locArq", "Caixa Arquivada", archivedAt = 1L)
            insertExemplar("b1", LOCATION_ID)

            val missing = repository.moveMany(listOf(ExemplarMoveRequest("b1", 0L)), "locX", null)
            val archived = repository.moveMany(listOf(ExemplarMoveRequest("b1", 0L)), "locArq", null)
            val same = repository.moveMany(listOf(ExemplarMoveRequest("b1", 0L)), LOCATION_ID, null)
            val duplicated = repository.moveMany(
                listOf(ExemplarMoveRequest("b1", 0L), ExemplarMoveRequest("b1", 0L)),
                "loc2",
                null,
            )
            val empty = repository.moveMany(emptyList(), "loc2", null)

            assertThat(missing.exceptionOrNull()).isEqualTo(DomainError.NotFound)
            assertThat(archived.exceptionOrNull()).isInstanceOf(DomainError.Validation::class.java)
            assertThat(same.exceptionOrNull()).isInstanceOf(DomainError.Validation::class.java)
            assertThat(duplicated.exceptionOrNull()).isInstanceOf(DomainError.Validation::class.java)
            assertThat(empty.exceptionOrNull()).isInstanceOf(DomainError.Validation::class.java)
            val exemplar = database.exemplarDao().findById("b1")!!
            assertThat(exemplar.locationId).isEqualTo(LOCATION_ID)
            assertThat(exemplar.rowVersion).isEqualTo(0L)
            assertThat(database.movementDao().observeByExemplar("b1").first()).isEmpty()
        }

    @Test
    public fun `lote de 1000 exemplares move todos em uma transacao`(): Unit = runBlocking {
        seedCatalog()
        insertLocation("loc2", "Caixa Preta - 02")
        val ids = (0 until 1000).map { "bulk-$it" }
        ids.forEach { id -> insertExemplar(id, LOCATION_ID) }

        val result = repository.moveMany(
            requests = ids.map { ExemplarMoveRequest(it, 0L) },
            toLocationId = "loc2",
            note = "Carga",
        )

        assertThat(result.getOrThrow()).isEqualTo(1000)
        val moved = database.exemplarDao().observeByVariant(VARIANT_ID).first()
        assertThat(moved).hasSize(1000)
        assertThat(moved.all { it.locationId == "loc2" && it.rowVersion == 1L }).isTrue()
        assertThat(database.movementDao().countByExemplar("bulk-0")).isEqualTo(1)
        assertThat(database.movementDao().countByExemplar("bulk-999")).isEqualTo(1)
    }

    private suspend fun insertLocation(
        id: String,
        name: String,
        archivedAt: Long? = null,
    ) {
        database.locationDao().insert(
            LocationEntity(
                id = id,
                type = LocationType.RACK.name,
                name = name,
                parentId = null,
                archivedAt = archivedAt,
                createdAt = 0L,
                updatedAt = 0L,
            ),
        )
    }

    private suspend fun insertExemplar(
        id: String,
        locationId: String?,
        status: String = ExemplarStatus.OWNED.name,
        notes: String? = null,
    ) {
        database.exemplarDao().insert(
            ExemplarEntity(
                id = id,
                variantId = VARIANT_ID,
                internalCode = "HW-B-$id",
                condition = "SEALED",
                packagingCondition = null,
                locationId = locationId,
                status = status,
                notes = notes,
                rowVersion = 0L,
                createdAt = 0L,
                updatedAt = 0L,
            ),
        )
    }

    private suspend fun seedCatalog() {
        val millis = 0L
        database.manufacturerDao().insert(
            ManufacturerEntity("m1", "Mattel", null, null, millis, millis),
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
                createdAt = millis,
                updatedAt = millis,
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
                createdAt = millis,
                updatedAt = millis,
            ),
        )
        database.locationDao().insert(
            LocationEntity(
                id = LOCATION_ID,
                type = LocationType.RACK.name,
                name = "Estante da sala",
                parentId = null,
                archivedAt = null,
                createdAt = millis,
                updatedAt = millis,
            ),
        )
    }

    private companion object {
        const val VARIANT_ID = "variant1"
        const val LOCATION_ID = "loc1"
    }
}
