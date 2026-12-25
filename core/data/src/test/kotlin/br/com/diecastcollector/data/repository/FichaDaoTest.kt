package br.com.diecastcollector.data.repository

import androidx.room.Room
import androidx.test.platform.app.InstrumentationRegistry
import br.com.diecastcollector.data.db.AppDatabase
import br.com.diecastcollector.data.db.entity.AcquisitionEntity
import br.com.diecastcollector.data.db.entity.CarModelEntity
import br.com.diecastcollector.data.db.entity.ColorEntity
import br.com.diecastcollector.data.db.entity.ExemplarEntity
import br.com.diecastcollector.data.db.entity.LocationEntity
import br.com.diecastcollector.data.db.entity.ManufacturerEntity
import br.com.diecastcollector.data.db.entity.NegotiationEntity
import br.com.diecastcollector.data.db.entity.PhotoEntity
import br.com.diecastcollector.data.db.entity.SeriesEntity
import br.com.diecastcollector.data.db.entity.ValuationEntity
import br.com.diecastcollector.data.db.entity.VariantEntity
import br.com.diecastcollector.domain.model.Condition
import br.com.diecastcollector.domain.model.ExemplarStatus
import br.com.diecastcollector.domain.model.IsoDate
import br.com.diecastcollector.domain.model.MoneyCents
import br.com.diecastcollector.domain.model.PackagingCondition
import br.com.diecastcollector.domain.model.PhotoAngle
import com.google.common.truth.Truth.assertThat
import java.time.LocalDate
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Leitura da ficha no banco real em memória (spec 037, T006).
 *
 * Prova a junção de exemplar, variante, modelo, fabricante, série, cor, localização,
 * aquisição, última avaliação, fotos na ordem da galeria e negociação aberta.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
public class FichaDaoTest {

    private lateinit var database: AppDatabase

    @Before
    public fun setUp() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        database = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .addCallback(AppDatabase.CALLBACK)
            .allowMainThreadQueries()
            .build()
    }

    @After
    public fun tearDown() {
        database.close()
    }

    @Test
    public fun `exemplar completo devolve todos os dados e fotos na ordem da galeria`(): Unit = runBlocking {
        seedCatalog()
        insertLocation("loc-root", "Estante", null)
        insertLocation("loc-shelf", "Prateleira 2", "loc-root")
        insertExemplar(
            id = "e1",
            variantId = "v1",
            code = "HW-000001",
            status = "OWNED",
            locationId = "loc-shelf",
            condition = "SEALED",
            packaging = "OPENED",
            notes = "Guardado com cuidado",
        )
        database.acquisitionDao().insert(
            AcquisitionEntity(
                id = "a1",
                exemplarId = "e1",
                date = "2026-11-02",
                priceCents = 5900,
                shippingCents = 1200,
                discountCents = 0,
                store = null,
                seller = null,
                method = null,
                notes = null,
                createdAt = 1,
                updatedAt = 1,
            ),
        )
        insertValuation("val-old", "e1", 7000, "2026-10-01", "Antiga", createdAt = 1)
        insertValuation("val-new", "e1", 8500, "2026-11-10", "Colecionador", createdAt = 2)
        insertPhoto("p-sec", "e1", "FRONT", "images/e1/sec.jpg", primary = false, sortOrder = 0)
        insertPhoto("p-main", "e1", "FRONT_RIGHT", "images/e1/main.jpg", primary = true, sortOrder = 5)
        database.negotiationDao().insert(
            NegotiationEntity(
                id = "n1",
                exemplarId = "e1",
                type = "SALE",
                counterparty = null,
                channel = null,
                status = "OPEN",
                startedAt = 10,
                closedAt = null,
                amountCents = null,
                currency = null,
                notes = null,
            ),
        )

        val ficha = FichaRepositoryImpl(database).load("e1")!!

        assertThat(ficha.exemplarId).isEqualTo("e1")
        assertThat(ficha.internalCode).isEqualTo("HW-000001")
        assertThat(ficha.status).isEqualTo(ExemplarStatus.OWNED)
        assertThat(ficha.condition).isEqualTo(Condition.SEALED)
        assertThat(ficha.packagingCondition).isEqualTo(PackagingCondition.OPENED)
        assertThat(ficha.notes).isEqualTo("Guardado com cuidado")
        assertThat(ficha.manufacturerName).isEqualTo("Hot Wheels")
        assertThat(ficha.modelName).isEqualTo("Camaro")
        assertThat(ficha.variantName).isEqualTo("Vermelho")
        assertThat(ficha.releaseYear).isEqualTo(2024)
        assertThat(ficha.seriesName).isEqualTo("Mainline")
        assertThat(ficha.seriesNumber).isEqualTo("S-12")
        assertThat(ficha.collectionNumber).isEqualTo("C-07")
        assertThat(ficha.locationPath).isEqualTo("Estante › Prateleira 2")
        assertThat(ficha.acquisitionDate).isEqualTo(IsoDate(LocalDate.of(2026, 11, 2)))
        assertThat(ficha.purchaseTotal).isEqualTo(MoneyCents(7100))
        assertThat(ficha.estimatedValue).isEqualTo(MoneyCents(8500))
        assertThat(ficha.estimatedDate).isEqualTo(IsoDate(LocalDate.of(2026, 11, 10)))
        assertThat(ficha.estimatedSource).isEqualTo("Colecionador")
        assertThat(ficha.negotiationOpen).isTrue()
        assertThat(ficha.photos.map { it.photoId }).containsExactly("p-main", "p-sec").inOrder()
        assertThat(ficha.photos.first().isPrimary).isTrue()
        assertThat(ficha.photos.first().angle).isEqualTo(PhotoAngle.FRONT_RIGHT)
    }

    @Test
    public fun `exemplar sem serie aquisicao localizacao ou avaliacao devolve nulos`(): Unit = runBlocking {
        seedCatalog(series = false)
        insertExemplar(
            id = "e2",
            variantId = "v1",
            code = "HW-000002",
            status = "SOLD",
            locationId = null,
            condition = "LOOSE",
            packaging = null,
            notes = null,
        )

        val ficha = FichaRepositoryImpl(database).load("e2")!!

        assertThat(ficha.status).isEqualTo(ExemplarStatus.SOLD)
        assertThat(ficha.packagingCondition).isNull()
        assertThat(ficha.notes).isNull()
        assertThat(ficha.seriesName).isNull()
        assertThat(ficha.locationPath).isNull()
        assertThat(ficha.purchaseTotal).isNull()
        assertThat(ficha.acquisitionDate).isNull()
        assertThat(ficha.estimatedValue).isNull()
        assertThat(ficha.estimatedDate).isNull()
        assertThat(ficha.estimatedSource).isNull()
        assertThat(ficha.negotiationOpen).isFalse()
        assertThat(ficha.photos).isEmpty()
    }

    @Test
    public fun `exemplar inexistente devolve nulo`(): Unit = runBlocking {
        seedCatalog()

        assertThat(FichaRepositoryImpl(database).load("nao-existe")).isNull()
    }

    @Test
    public fun `avaliacao mais recente vence mesmo criada antes`(): Unit = runBlocking {
        seedCatalog()
        insertExemplar("e3", "v1", "HW-000003", "OWNED", null, "SEALED", null, null)
        insertValuation("v-new", "e3", 9000, "2026-12-01", "Loja", createdAt = 1)
        insertValuation("v-old", "e3", 5000, "2026-01-01", "Antiga", createdAt = 99)

        val ficha = FichaRepositoryImpl(database).load("e3")!!

        assertThat(ficha.estimatedValue).isEqualTo(MoneyCents(9000))
        assertThat(ficha.estimatedSource).isEqualTo("Loja")
    }

    @Test
    public fun `exemplar arquivado tambem e lido`(): Unit = runBlocking {
        seedCatalog()
        insertExemplar("e4", "v1", "HW-000004", "ARCHIVED", null, "DAMAGED", null, null)

        val ficha = FichaRepositoryImpl(database).load("e4")!!

        assertThat(ficha.status).isEqualTo(ExemplarStatus.ARCHIVED)
        assertThat(ficha.condition).isEqualTo(Condition.DAMAGED)
    }

    private suspend fun seedCatalog(series: Boolean = true) {
        database.manufacturerDao().insert(
            ManufacturerEntity(
                id = "m1",
                name = "Hot Wheels",
                country = null,
                archivedAt = null,
                createdAt = 1,
                updatedAt = 1,
            ),
        )
        database.colorDao().insert(ColorEntity(id = "c1", name = "Vermelho", hex = null))
        database.carModelDao().insert(
            CarModelEntity(
                id = "cm1",
                manufacturerId = "m1",
                name = "Camaro",
                scale = "1:64",
                brandId = null,
                realVehicleId = null,
                bodyType = null,
                material = null,
                countryOfManufacture = null,
                notes = null,
                archivedAt = null,
                createdAt = 1,
                updatedAt = 1,
            ),
        )
        if (series) {
            database.seriesDao().insert(
                SeriesEntity(
                    id = "s1",
                    manufacturerId = "m1",
                    name = "Mainline",
                    parentId = null,
                    kind = null,
                    year = null,
                    archivedAt = null,
                    createdAt = 1,
                    updatedAt = 1,
                ),
            )
        }
        database.variantDao().insert(
            VariantEntity(
                id = "v1",
                modelId = "cm1",
                fingerprint = "fp-1",
                seriesId = if (series) "s1" else null,
                primaryColorId = "c1",
                wheelsType = null,
                baseType = null,
                decoration = null,
                releaseYear = 2024,
                collectionNumber = "C-07",
                seriesNumber = "S-12",
                edition = null,
                manufacturerCode = null,
                packagingType = null,
                archivedAt = null,
                createdAt = 1,
                updatedAt = 1,
            ),
        )
    }

    private suspend fun insertLocation(id: String, name: String, parentId: String?) {
        database.locationDao().insert(
            LocationEntity(
                id = id,
                type = "SHELF",
                name = name,
                parentId = parentId,
                archivedAt = null,
                createdAt = 1,
                updatedAt = 1,
            ),
        )
    }

    private suspend fun insertValuation(
        id: String,
        exemplarId: String,
        valueCents: Long,
        date: String,
        source: String?,
        createdAt: Long,
    ) {
        database.valuationDao().insert(
            ValuationEntity(
                id = id,
                exemplarId = exemplarId,
                valueCents = valueCents,
                currency = "BRL",
                date = date,
                source = source,
                notes = null,
                createdAt = createdAt,
            ),
        )
    }

    private suspend fun insertPhoto(
        id: String,
        exemplarId: String,
        angle: String,
        path: String,
        primary: Boolean,
        sortOrder: Int,
    ) {
        database.photoDao().insert(
            PhotoEntity(
                id = id,
                exemplarId = exemplarId,
                angle = angle,
                path = path,
                checksum = "c-$id",
                isPrimary = primary,
                sortOrder = sortOrder,
                width = 800,
                height = 600,
                bytes = 1000,
                capturedAt = 1,
            ),
        )
    }

    private suspend fun insertExemplar(
        id: String,
        variantId: String,
        code: String,
        status: String,
        locationId: String?,
        condition: String,
        packaging: String?,
        notes: String?,
    ) {
        database.exemplarDao().insert(
            ExemplarEntity(
                id = id,
                variantId = variantId,
                internalCode = code,
                condition = condition,
                packagingCondition = packaging,
                locationId = locationId,
                status = status,
                notes = notes,
                createdAt = 1,
                updatedAt = 1,
            ),
        )
    }
}
