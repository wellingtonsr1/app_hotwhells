package br.com.diecastcollector.data.importexport

import androidx.room.Room
import androidx.test.platform.app.InstrumentationRegistry
import br.com.diecastcollector.data.db.AppDatabase
import br.com.diecastcollector.data.db.AuditLogWriter
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** T617/T621/T623/T625 — persistência completa da importação e estimativa da prévia. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class CsvImportPersistenceTest {

    private lateinit var database: AppDatabase
    private lateinit var service: CsvImportService

    @Before
    fun setUp() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        database = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .addCallback(AppDatabase.CALLBACK)
            .allowMainThreadQueries()
            .build()
        service = CsvImportService(database, AuditLogWriter(database.historyDao()))
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun `grava aquisicao colecao serie marca veiculo localizacao e cores`(): Unit = runBlocking {
        val result = service.apply(CSV, now = 1000L)

        assertThat(result.importedExemplars).isEqualTo(1)
        assertThat(result.createdManufacturers).isEqualTo(1)
        assertThat(result.createdBrands).isEqualTo(1)
        assertThat(result.createdRealVehicles).isEqualTo(1)
        assertThat(result.createdModels).isEqualTo(1)
        assertThat(result.createdSeries).isEqualTo(1)
        assertThat(result.createdCollections).isEqualTo(2)
        assertThat(result.createdLocations).isEqualTo(3)
        assertThat(result.createdAcquisitions).isEqualTo(1)
        assertThat(result.createdColors).isEqualTo(3)

        val exemplar = database.exemplarDao().findByInternalCode("IMP-1001")!!
        val variant = database.variantDao().findById(exemplar.variantId)!!
        val model = database.carModelDao().findById(variant.modelId)!!

        assertThat(model.scale).isEqualTo("1:64")
        assertThat(model.bodyType).isEqualTo("Coupe")
        assertThat(model.material).isEqualTo("Metal")
        assertThat(model.brandId).isNotNull()
        assertThat(model.realVehicleId).isNotNull()
        assertThat(variant.seriesId).isNotNull()
        assertThat(variant.collectionNumber).isEqualTo("42")
        assertThat(variant.manufacturerCode).isEqualTo("HRY-01")
        assertThat(variant.packagingType).isEqualTo("SEALED")
        assertThat(database.variantSecondaryColorDao().findColorIds(variant.id)).hasSize(2)

        val acquisition = database.acquisitionDao().findByExemplar(exemplar.id)!!
        assertThat(acquisition.date).isEqualTo("2024-05-18")
        assertThat(acquisition.priceCents).isEqualTo(1990)
        assertThat(acquisition.shippingCents).isEqualTo(500)
        assertThat(acquisition.discountCents).isEqualTo(0)
        assertThat(acquisition.currency).isEqualTo("BRL")
        assertThat(acquisition.store).isEqualTo("Loja X")
        assertThat(acquisition.seller).isEqualTo("Joao")

        val location = database.locationDao().findById(exemplar.locationId!!)!!
        val shelf = database.locationDao().findById(location.parentId!!)!!
        val cabinet = database.locationDao().findById(shelf.parentId!!)!!
        assertThat(location.type).isEqualTo("CRATE")
        assertThat(location.name).isEqualTo("Caixa 12")
        assertThat(shelf.type).isEqualTo("SHELF")
        assertThat(cabinet.type).isEqualTo("CABINET")
        assertThat(cabinet.parentId).isNull()

        assertThat(database.exemplarDao().countAll()).isEqualTo(1)
    }

    @Test
    fun `previa estima exatamente o que a aplicacao cria em base limpa`(): Unit = runBlocking {
        val preview = service.preview(CSV)
        val estimate = preview.creationEstimate
        val result = service.apply(CSV, now = 1000L)

        assertThat(estimate.manufacturers).isEqualTo(result.createdManufacturers)
        assertThat(estimate.models).isEqualTo(result.createdModels)
        assertThat(estimate.variants).isEqualTo(result.createdVariants)
        assertThat(estimate.colors).isEqualTo(result.createdColors)
        assertThat(estimate.series).isEqualTo(result.createdSeries)
        assertThat(estimate.collections).isEqualTo(result.createdCollections)
        assertThat(estimate.brands).isEqualTo(result.createdBrands)
        assertThat(estimate.realVehicles).isEqualTo(result.createdRealVehicles)
        assertThat(estimate.locations).isEqualTo(result.createdLocations)
    }

    @Test
    fun `reaproveita serie colecao localizacao e veiculo real em lote`(): Unit = runBlocking {
        val csv = buildString {
            appendLine(HEADER)
            appendLine(ROW_LINE.replace("IMP-1001", "IMP-2001"))
            appendLine(
                ROW_LINE.replace("IMP-1001", "IMP-2002")
                    .replace("Premium,Skyline,", "Premium,Skyline 2000,"),
            )
        }

        val result = service.apply(csv, now = 1000L)

        assertThat(result.importedExemplars).isEqualTo(2)
        assertThat(result.createdManufacturers).isEqualTo(1)
        assertThat(result.createdSeries).isEqualTo(1)
        assertThat(result.createdCollections).isEqualTo(2)
        assertThat(result.createdLocations).isEqualTo(3)
        assertThat(result.createdRealVehicles).isEqualTo(1)
    }

    @Test
    fun `divergencia de numero de colecao preserva o existente e registra auditoria`(): Unit = runBlocking {
        service.apply(CSV, now = 1000L)
        val updated = CSV.replace("IMP-1001", "IMP-1002").replace(",42,", ",43,")

        val result = service.apply(updated, now = 2000L)

        assertThat(result.importedExemplars).isEqualTo(1)
        assertThat(result.createdVariants).isEqualTo(0)
        val exemplar = database.exemplarDao().findByInternalCode("IMP-1002")!!
        val variant = database.variantDao().findById(exemplar.variantId)!!
        assertThat(variant.collectionNumber).isEqualTo("42")
        assertThat(variant.updatedAt).isEqualTo(1000L)

        val exemplarAudit = database.historyDao()
            .observeFor("exemplar", exemplar.id)
            .first()
        assertThat(exemplarAudit.map { it.field })
            .containsAtLeast("created", "variant_id", "condition", "location_id")
        assertThat(exemplarAudit.all { it.source == "import" }).isTrue()

        val variantAudit = database.historyDao()
            .observeFor("variant", variant.id)
            .first()
        assertThat(variantAudit.map { it.field }).contains("collection_number")
    }

    private companion object {
        const val HEADER = "fabricante,marca,modelo,veiculo_real,ano_veiculo_real,escala,serie," +
            "colecao,ano_lancamento,numero_colecao,codigo_fabricante,cor_principal," +
            "cores_secundarias,tipo_carroceria,material,rodas,base,decoracao,condicao," +
            "condicao_embalagem,codigo_interno,data_aquisicao,preco,frete,desconto,moeda," +
            "loja,vendedor,localizacao,observacoes"

        const val ROW_LINE =
            "Hot Wheels,Premium,Skyline,Nissan Skyline,1999,1:64,JDM," +
                "Best of JDM > Favoritos,2024,42,HRY-01,Azul,Branco;Vermelho,Coupe,Metal," +
                "Real Rider,Plastico,Tampografia,lacrado,lacrada,IMP-1001,18/05/2024," +
                "\"19,90\",5,0,brl,Loja X,Joao,Armario A > Estante 2 > Caixa 12,Obs"

        val CSV: String = buildString {
            appendLine(HEADER)
            appendLine(ROW_LINE)
        }
    }
}
