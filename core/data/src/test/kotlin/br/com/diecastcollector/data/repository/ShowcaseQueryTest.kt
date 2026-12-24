package br.com.diecastcollector.data.repository

import androidx.room.Room
import androidx.test.platform.app.InstrumentationRegistry
import br.com.diecastcollector.data.db.AppDatabase
import br.com.diecastcollector.data.db.entity.CarModelEntity
import br.com.diecastcollector.data.db.entity.CollectionEntity
import br.com.diecastcollector.data.db.entity.CollectionItemEntity
import br.com.diecastcollector.data.db.entity.ColorEntity
import br.com.diecastcollector.data.db.entity.ExemplarEntity
import br.com.diecastcollector.data.db.entity.ManufacturerEntity
import br.com.diecastcollector.data.db.entity.PhotoEntity
import br.com.diecastcollector.data.db.entity.VariantEntity
import br.com.diecastcollector.domain.model.ShowcaseScope
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Consultas de leitura da vitrine (spec 036, FR-002, FR-003, FR-004).
 *
 * Prova as regras de seleção no banco real em memória: só possuídos, só com foto, foto
 * principal pela prioridade do catálogo, escopo de coleção (variante e modelo, item não
 * colecionável incluído, sem repetição) e ordem estável.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
public class ShowcaseQueryTest {

    private lateinit var database: AppDatabase
    private lateinit var repository: ShowcaseRepositoryImpl

    @Before
    public fun setUp() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        database = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .addCallback(AppDatabase.CALLBACK)
            .allowMainThreadQueries()
            .build()
        repository = ShowcaseRepositoryImpl(database = database)
    }

    @After
    public fun tearDown() {
        database.close()
    }

    @Test
    public fun `acervo inclui so possuidos com foto e escolhe a foto principal`(): Unit = runBlocking {
        seedCatalog()
        // e1: foto principal com sort_order maior vence a secundária de sort_order menor.
        insertExemplar("e1", "v1", "OWNED", createdAt = 1)
        insertPhoto("p1a", "e1", "images/e1/secundaria.jpg", primary = false, sortOrder = 0)
        insertPhoto("p1b", "e1", "images/e1/principal.jpg", primary = true, sortOrder = 5)
        // e2/e3/e4: vendido, trocado e arquivado ficam fora mesmo com foto.
        insertExemplar("e2", "v2", "SOLD", createdAt = 2)
        insertPhoto("p2", "e2", "images/e2/a.jpg")
        insertExemplar("e3", "v2", "TRADED", createdAt = 3)
        insertPhoto("p3", "e3", "images/e3/a.jpg")
        insertExemplar("e4", "v2", "ARCHIVED", createdAt = 4)
        insertPhoto("p4", "e4", "images/e4/a.jpg")
        // e5: possuído sem foto fica fora.
        insertExemplar("e5", "v2", "OWNED", createdAt = 5)
        // e6: sem principal; a de menor sort_order é a escolhida.
        insertExemplar("e6", "v2", "OWNED", createdAt = 6)
        insertPhoto("p6a", "e6", "images/e6/segunda.jpg", primary = false, sortOrder = 1)
        insertPhoto("p6b", "e6", "images/e6/primeira.jpg", primary = false, sortOrder = 0)

        val items = repository.observe(ShowcaseScope.All).first()

        assertThat(items.map { it.exemplarId }).containsExactly("e1", "e6").inOrder()
        assertThat(items.first { it.exemplarId == "e1" }.photoPath)
            .isEqualTo("images/e1/principal.jpg")
        assertThat(items.first { it.exemplarId == "e6" }.photoPath)
            .isEqualTo("images/e6/primeira.jpg")
    }

    @Test
    public fun `acervo ordena por fabricante modelo variante e exemplar`(): Unit = runBlocking {
        seedCatalog()
        // Bone Shaker (Azul) de "Aurora" vem antes de Twin Mill de "Mattel".
        insertExemplar("e-mattel", "v1", "OWNED", createdAt = 1)
        insertPhoto("pm", "e-mattel", "images/e-mattel/a.jpg")
        insertExemplar("e-aurora", "v3", "OWNED", createdAt = 2)
        insertPhoto("pa", "e-aurora", "images/e-aurora/a.jpg")

        val items = repository.observe(ShowcaseScope.All).first()

        assertThat(items.map { it.exemplarId }).containsExactly("e-aurora", "e-mattel").inOrder()
        assertThat(items.first().manufacturerName).isEqualTo("Aurora")
        assertThat(items.last().caption).isEqualTo("Mattel · Twin Mill · Vermelho")
    }

    @Test
    public fun `colecao inclui item de variante e de modelo sem repetir exemplar`(): Unit = runBlocking {
        seedCatalog()
        insertExemplar("e1", "v1", "OWNED", createdAt = 1)
        insertPhoto("p1", "e1", "images/e1/a.jpg")
        // v2 está no item de modelo de m1 e no item não colecionável de v2.
        insertExemplar("e6", "v2", "OWNED", createdAt = 2)
        insertPhoto("p6", "e6", "images/e6/a.jpg")
        // Vendido fora; v3 de outro modelo fora; sem foto fora.
        insertExemplar("e2", "v1", "SOLD", createdAt = 3)
        insertPhoto("p2", "e2", "images/e2/a.jpg")
        insertExemplar("e8", "v3", "OWNED", createdAt = 4)
        insertPhoto("p8", "e8", "images/e8/a.jpg")
        insertExemplar("e9", "v2", "OWNED", createdAt = 5)

        insertCollection("col1", "Temáticos", archivedAt = null)
        insertItem("i1", "col1", variantId = "v1")
        insertItem("i2", "col1", modelId = "m1")
        insertItem("i3", "col1", variantId = "v2", nonCollectible = 1)

        val items = repository.observe(ShowcaseScope.Collection("col1")).first()

        // Ordem alfabética do rótulo: "Azul" antes de "Vermelho".
        assertThat(items.map { it.exemplarId }).containsExactly("e6", "e1").inOrder()
    }

    @Test
    public fun `colecao arquivada nao devolve exemplares`(): Unit = runBlocking {
        seedCatalog()
        insertExemplar("e1", "v1", "OWNED", createdAt = 1)
        insertPhoto("p1", "e1", "images/e1/a.jpg")
        insertCollection("col-arq", "Antiga", archivedAt = 10L)
        insertItem("i1", "col-arq", variantId = "v1")

        val items = repository.observe(ShowcaseScope.Collection("col-arq")).first()

        assertThat(items).isEmpty()
    }

    @Test
    public fun `variante arquivada fica fora da vitrine`(): Unit = runBlocking {
        seedCatalog()
        database.variantDao().insert(variant("v-arq", "m1", "c1", archivedAt = 5L, createdAt = 7))
        insertExemplar("e-arq", "v-arq", "OWNED", createdAt = 1)
        insertPhoto("p-arq", "e-arq", "images/e-arq/a.jpg")

        val items = repository.observe(ShowcaseScope.All).first()

        assertThat(items).isEmpty()
    }

    private suspend fun seedCatalog() {
        database.manufacturerDao().insert(
            ManufacturerEntity(
                id = "mf1",
                name = "Mattel",
                country = null,
                archivedAt = null,
                createdAt = 0L,
                updatedAt = 0L,
            ),
        )
        database.manufacturerDao().insert(
            ManufacturerEntity(
                id = "mf2",
                name = "Aurora",
                country = null,
                archivedAt = null,
                createdAt = 0L,
                updatedAt = 0L,
            ),
        )
        database.colorDao().insert(ColorEntity(id = "c1", name = "Vermelho", hex = null))
        database.colorDao().insert(ColorEntity(id = "c2", name = "Azul", hex = null))
        database.carModelDao().insert(model("m1", "mf1", "Twin Mill"))
        database.carModelDao().insert(model("m2", "mf2", "Bone Shaker"))
        database.variantDao().insert(variant("v1", "m1", "c1", archivedAt = null, createdAt = 0))
        database.variantDao().insert(variant("v2", "m1", "c2", archivedAt = null, createdAt = 1))
        database.variantDao().insert(variant("v3", "m2", "c2", archivedAt = null, createdAt = 2))
    }

    private fun model(id: String, manufacturerId: String, name: String): CarModelEntity =
        CarModelEntity(
            id = id,
            manufacturerId = manufacturerId,
            name = name,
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
        )

    private fun variant(
        id: String,
        modelId: String,
        colorId: String?,
        archivedAt: Long?,
        createdAt: Long,
    ): VariantEntity = VariantEntity(
        id = id,
        modelId = modelId,
        fingerprint = "fp-$id",
        seriesId = null,
        primaryColorId = colorId,
        wheelsType = null,
        baseType = null,
        decoration = null,
        releaseYear = null,
        collectionNumber = null,
        seriesNumber = null,
        edition = null,
        manufacturerCode = null,
        packagingType = null,
        archivedAt = archivedAt,
        createdAt = createdAt,
        updatedAt = 0L,
    )

    private suspend fun insertExemplar(
        id: String,
        variantId: String,
        status: String,
        createdAt: Long,
    ) {
        database.exemplarDao().insert(
            ExemplarEntity(
                id = id,
                variantId = variantId,
                internalCode = "HW-$id",
                condition = "SEALED",
                packagingCondition = null,
                locationId = null,
                status = status,
                notes = null,
                createdAt = createdAt,
                updatedAt = 0L,
            ),
        )
    }

    private suspend fun insertPhoto(
        id: String,
        exemplarId: String,
        path: String,
        primary: Boolean = true,
        sortOrder: Int = 0,
    ) {
        database.photoDao().insert(
            PhotoEntity(
                id = id,
                exemplarId = exemplarId,
                angle = "FRONT",
                path = path,
                checksum = "checksum-$id",
                isPrimary = primary,
                sortOrder = sortOrder,
                width = null,
                height = null,
                bytes = null,
                capturedAt = null,
            ),
        )
    }

    private suspend fun insertCollection(id: String, name: String, archivedAt: Long?) {
        database.collectionDao().insert(
            CollectionEntity(
                id = id,
                name = name,
                description = null,
                parentId = null,
                manufacturerId = null,
                archivedAt = archivedAt,
                createdAt = 0L,
                updatedAt = 0L,
            ),
        )
    }

    private suspend fun insertItem(
        id: String,
        collectionId: String,
        variantId: String? = null,
        modelId: String? = null,
        nonCollectible: Int = 0,
    ) {
        database.collectionItemDao().insert(
            CollectionItemEntity(
                id = id,
                collectionId = collectionId,
                variantId = variantId,
                modelId = modelId,
                expected = 1,
                nonCollectible = nonCollectible,
                notes = null,
            ),
        )
    }
}
