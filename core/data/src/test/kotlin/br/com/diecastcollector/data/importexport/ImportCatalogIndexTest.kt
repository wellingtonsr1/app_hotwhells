package br.com.diecastcollector.data.importexport

import androidx.room.Room
import androidx.test.platform.app.InstrumentationRegistry
import br.com.diecastcollector.data.db.AppDatabase
import br.com.diecastcollector.data.db.entity.BrandEntity
import br.com.diecastcollector.data.db.entity.CarModelEntity
import br.com.diecastcollector.data.db.entity.CollectionEntity
import br.com.diecastcollector.data.db.entity.ColorEntity
import br.com.diecastcollector.data.db.entity.LocationEntity
import br.com.diecastcollector.data.db.entity.ManufacturerEntity
import br.com.diecastcollector.data.db.entity.RealVehicleEntity
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Resolução por chave natural, sem N+1 e sem reativar arquivado (T608/T609). */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class ImportCatalogIndexTest {

    private lateinit var database: AppDatabase

    @Before
    fun setUp() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        database = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .addCallback(AppDatabase.CALLBACK)
            .allowMainThreadQueries()
            .build()
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun `reaproveita homonimo ativo sem diferenciar caixa`(): Unit = runBlocking {
        database.manufacturerDao().insert(manufacturer("m1", "Hot Wheels"))
        val index = ImportCatalogIndex.load(database)

        val id = index.manufacturerId("  hot wheels ") { error("não deveria criar") }

        assertThat(id).isEqualTo("m1")
        assertThat(database.manufacturerDao().allActive()).hasSize(1)
    }

    @Test
    fun `nao reutiliza nem reativa marca arquivada`(): Unit = runBlocking {
        database.manufacturerDao().insert(manufacturer("m1", "Hot Wheels"))
        database.brandDao().insert(
            BrandEntity(id = "b1", manufacturerId = "m1", name = "Premium", archivedAt = 7L),
        )
        var created = 0
        val index = ImportCatalogIndex.load(database)

        val id = index.brandId("m1", "premium") {
            created++
            "b2"
        }

        assertThat(id).isEqualTo("b2")
        assertThat(created).isEqualTo(1)
        assertThat(database.brandDao().allActive()).isEmpty()
    }

    @Test
    fun `cria hierarquia de localizacao uma vez por pai`(): Unit = runBlocking {
        database.locationDao().insert(location("l1", "Armário A", null, "CABINET"))
        database.locationDao().insert(location("l2", "Estante 2", "l1", "SHELF"))
        val index = ImportCatalogIndex.load(database)
        val criados = mutableListOf<String>()

        val armario = index.locationId(null, "armário a") { error("deveria reutilizar") }
        val estante = index.locationId(armario, "Estante 2") { error("deveria reutilizar") }
        val caixa = index.locationId(estante, "Caixa 12") {
            "novo-1".also { criados += it }
        }
        val caixaDeNovo = index.locationId(estante, "caixa 12") { error("deveria reutilizar") }

        assertThat(criados).containsExactly("novo-1")
        assertThat(armario).isEqualTo("l1")
        assertThat(estante).isEqualTo("l2")
        assertThat(caixa).isEqualTo(caixaDeNovo)
        // A estante de outro pai não é a mesma: o índice separa por parent_id.
        val outraEstante = index.locationId(caixa, "Estante 2") { "novo-2" }
        assertThat(outraEstante).isEqualTo("novo-2")
    }

    @Test
    fun `identidade do modelo inclui fabricante e escala`(): Unit = runBlocking {
        database.manufacturerDao().insert(manufacturer("m1", "Hot Wheels"))
        database.carModelDao().insert(model("mo1", "m1", "Skyline", "1:64"))
        val index = ImportCatalogIndex.load(database)

        assertThat(index.modelId("m1", "SKYLINE", "1:64") { error("reutiliza") }).isEqualTo("mo1")
        var created = 0
        index.modelId("m1", "Skyline", "1:43") { created++; "mo2" }
        assertThat(created).isEqualTo(1)
    }

    @Test
    fun `veiculo real usa marca modelo e ano como chave`(): Unit = runBlocking {
        database.realVehicleDao().insert(
            RealVehicleEntity(id = "rv1", make = "Nissan", model = "Skyline", year = 1999, country = null),
        )
        val index = ImportCatalogIndex.load(database)

        assertThat(index.realVehicleId("nissan", "SKYLINE", 1999) { error("reutiliza") })
            .isEqualTo("rv1")
        var created = 0
        index.realVehicleId("Nissan", "Skyline", null) { created++; "rv2" }
        assertThat(created).isEqualTo(1)
    }

    @Test
    fun `colecao diferencia fabricante e pai`(): Unit = runBlocking {
        database.manufacturerDao().insert(manufacturer("m1", "Hot Wheels"))
        database.manufacturerDao().insert(manufacturer("m2", "Mini GT"))
        database.collectionDao().insert(
            CollectionEntity(
                id = "c1",
                name = "JDM Favoritos",
                description = null,
                parentId = null,
                manufacturerId = "m1",
                archivedAt = null,
                createdAt = 0,
                updatedAt = 0,
            ),
        )
        val index = ImportCatalogIndex.load(database)

        assertThat(index.collectionId(null, "m1", "jdm favoritos") { error("reutiliza") })
            .isEqualTo("c1")
        var created = 0
        index.collectionId(null, "m2", "JDM Favoritos") { created++; "c2" }
        assertThat(created).isEqualTo(1)
    }

    @Test
    fun `cor reutiliza por nome e cria quando ausente`(): Unit = runBlocking {
        database.colorDao().insert(ColorEntity(id = "co1", name = "Azul", hex = null))
        val index = ImportCatalogIndex.load(database)

        assertThat(index.colorId("azul") { error("reutiliza") }).isEqualTo("co1")
        var created = 0
        index.colorId("Branco") { created++; "co2" }
        assertThat(created).isEqualTo(1)
    }

    private fun manufacturer(id: String, name: String) = ManufacturerEntity(
        id = id,
        name = name,
        country = null,
        archivedAt = null,
        createdAt = 0,
        updatedAt = 0,
    )

    private fun model(id: String, manufacturerId: String, name: String, scale: String) =
        CarModelEntity(
            id = id,
            manufacturerId = manufacturerId,
            name = name,
            scale = scale,
            brandId = null,
            realVehicleId = null,
            bodyType = null,
            material = null,
            countryOfManufacture = null,
            notes = null,
            archivedAt = null,
            createdAt = 0,
            updatedAt = 0,
        )

    private fun location(id: String, name: String, parentId: String?, type: String) =
        LocationEntity(
            id = id,
            type = type,
            name = name,
            parentId = parentId,
            archivedAt = null,
            createdAt = 0,
            updatedAt = 0,
        )
}
