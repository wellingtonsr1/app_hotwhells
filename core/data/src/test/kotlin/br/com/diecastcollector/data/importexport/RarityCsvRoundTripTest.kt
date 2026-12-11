package br.com.diecastcollector.data.importexport

import androidx.room.Room
import androidx.test.platform.app.InstrumentationRegistry
import br.com.diecastcollector.data.db.AppDatabase
import br.com.diecastcollector.data.db.AuditLogWriter
import br.com.diecastcollector.data.db.entity.CarModelEntity
import br.com.diecastcollector.data.db.entity.ExemplarEntity
import br.com.diecastcollector.data.db.entity.ManufacturerEntity
import br.com.diecastcollector.data.db.entity.RarityClassificationEntity
import br.com.diecastcollector.data.db.entity.RaritySourceEntity
import br.com.diecastcollector.data.db.entity.VariantEntity
import br.com.diecastcollector.data.repository.ReportsRepository
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * T18, item 4 (contrato `rarity-import-export.md` §6): exportar o inventário com raridades,
 * importar o CSV em banco limpo e reimportar para confirmar zero duplicatas.
 *
 * Decisão D-10: o arquivo exportado é o próprio arquivo de importação. O teste importa o
 * texto cru, sem nenhuma edição.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class RarityCsvRoundTripTest {

    private lateinit var origem: AppDatabase
    private lateinit var destino: AppDatabase
    private lateinit var importService: CsvImportService
    private lateinit var reports: ReportsRepository

    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext

    @Before
    fun setUp() {
        origem = newDatabase()
        destino = newDatabase()
        importService = CsvImportService(destino, AuditLogWriter(destino.historyDao()))
        reports = ReportsRepository(origem)
    }

    @After
    fun tearDown() {
        origem.close()
        destino.close()
    }

    private fun newDatabase(): AppDatabase = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
        .addCallback(AppDatabase.CALLBACK)
        .allowMainThreadQueries()
        .build()

    @Test
    fun `inventario exportado com raridades volta correto em banco limpo`(): Unit = runBlocking {
        seedOrigem()
        val exportado = exportar()
        val linhas = exportado.lines().filter { it.isNotBlank() }

        // Cabeçalho e célula de raridade como saem do app.
        assertThat(linhas.first()).isEqualTo(
            "codigo_interno,modelo,fabricante,variante,condicao,raridades," +
                "raridade_situacao,raridade_fonte,error_cars",
        )
        val celulas = linhas.last().split(',')
        assertThat(celulas[0]).isEqualTo("HW-1")
        assertThat(celulas[2]).isEqualTo("Mattel")
        assertThat(celulas[5]).isEqualTo("TH")
        assertThat(celulas[6]).isEqualTo("confirmada")
        assertThat(celulas[7]).isEqualTo("Catálogo 2024|oficial")
        assertThat(celulas[8]).isEqualTo("ERROR_CAR")

        // Sem edição: o arquivo exportado é o arquivo importado.
        val primeiro = importService.apply(exportado)

        assertThat(primeiro.importedExemplars).isEqualTo(1)
        assertThat(primeiro.invalidRows).isEqualTo(0)
        assertThat(primeiro.skippedDuplicates).isEqualTo(0)

        val th = destino.rarityDao().findVariantClassification(variantId(), "rarity-th")
        assertThat(th).isNotNull()
        assertThat(th!!.status).isEqualTo("CONFIRMED")
        val fonte = destino.rarityDao().sourcesOf(th.id).single()
        assertThat(fonte.title).isEqualTo("Catálogo 2024")
        assertThat(fonte.category).isEqualTo("MANUFACTURER_OFFICIAL")
        // Error Car não entra por CSV: nada de classificação de escopo exemplar.
        assertThat(destino.rarityDao().distinctExemplarTotal()).isEqualTo(0)

        val segundo = importService.apply(exportado)

        assertThat(segundo.importedExemplars).isEqualTo(0)
        assertThat(segundo.skippedDuplicates).isEqualTo(1)
        assertThat(destino.exemplarDao().countAll()).isEqualTo(1)
        val ainda = destino.rarityDao().findVariantClassification(variantId(), "rarity-th")!!
        assertThat(ainda.status).isEqualTo("CONFIRMED")
        assertThat(destino.rarityDao().sourcesOf(ainda.id)).hasSize(1)
        assertThat(destino.rarityDao().distinctVariantTotal()).isEqualTo(1)
    }

    private suspend fun variantId(): String =
        destino.exemplarDao().findByInternalCode("HW-1")!!.variantId

    private suspend fun exportar(): String =
        reports.buildInventoryReport(ReportFormat.CSV).bytes
            .toString(Charsets.UTF_8)
            .removePrefix("\uFEFF")

    private suspend fun seedOrigem() {
        val now = 0L
        origem.manufacturerDao().insert(ManufacturerEntity("m1", "Mattel", null, null, now, now))
        origem.carModelDao().insert(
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
                createdAt = now,
                updatedAt = now,
            ),
        )
        origem.variantDao().insert(
            VariantEntity(
                id = "variant1",
                modelId = "model1",
                fingerprint = "fp-twin",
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
                createdAt = now,
                updatedAt = now,
            ),
        )
        origem.exemplarDao().insert(
            ExemplarEntity(
                id = "e1",
                variantId = "variant1",
                internalCode = "HW-1",
                condition = "SEALED",
                packagingCondition = null,
                locationId = null,
                status = "OWNED",
                notes = null,
                rowVersion = 0,
                createdAt = now,
                updatedAt = now,
            ),
        )
        origem.rarityDao().insertClassification(
            RarityClassificationEntity(
                id = "rc1",
                rarityTypeId = "rarity-th",
                variantId = "variant1",
                exemplarId = null,
                status = "CONFIRMED",
                createdAt = now,
                updatedAt = now,
            ),
        )
        origem.rarityDao().insertSource(
            RaritySourceEntity(
                id = "rs1",
                classificationId = "rc1",
                category = "MANUFACTURER_OFFICIAL",
                title = "Catálogo 2024",
                reference = "https://exemplo/catalogo",
                consultedAt = now,
                notes = null,
                createdAt = now,
            ),
        )
        origem.rarityDao().insertClassification(
            RarityClassificationEntity(
                id = "rc2",
                rarityTypeId = "rarity-error-car",
                variantId = "variant1",
                exemplarId = "e1",
                status = "REPORTED",
                createdAt = now,
                updatedAt = now,
            ),
        )
    }
}
