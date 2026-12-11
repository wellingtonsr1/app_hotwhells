package br.com.diecastcollector.data.repository

import androidx.room.Room
import androidx.test.platform.app.InstrumentationRegistry
import br.com.diecastcollector.data.db.AppDatabase
import br.com.diecastcollector.data.db.entity.CarModelEntity
import br.com.diecastcollector.data.db.entity.ExemplarEntity
import br.com.diecastcollector.data.db.entity.ManufacturerEntity
import br.com.diecastcollector.data.db.entity.PhotoEntity
import br.com.diecastcollector.data.db.entity.RarityClassificationEntity
import br.com.diecastcollector.data.db.entity.RaritySourceEntity
import br.com.diecastcollector.data.db.entity.VariantEntity
import br.com.diecastcollector.data.importexport.RarityImportFormat
import br.com.diecastcollector.data.importexport.ReportFormat
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** T118 — inventário lido do banco e PDF gerado com o total correto. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class ReportsRepositoryTest {

    private lateinit var database: AppDatabase
    private lateinit var repository: ReportsRepository

    @Before
    fun setUp() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        database = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .addCallback(AppDatabase.CALLBACK)
            .allowMainThreadQueries()
            .build()
        repository = ReportsRepository(database)
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun `inventario traz modelo condicao e contagem de fotos por exemplar`(): Unit = runBlocking {
        seed()

        val rows = repository.inventoryRows()

        assertThat(rows).hasSize(2)
        val byCode = rows.associateBy { it.internalCode }
        assertThat(byCode.getValue("HW-1").modelName).isEqualTo("Twin Mill")
        assertThat(byCode.getValue("HW-1").condition).isEqualTo("SEALED")
        assertThat(byCode.getValue("HW-1").photoCount).isEqualTo(2)
        // Sem cor principal na variante, o rótulo fica nulo e o relatório usa "não informado".
        assertThat(byCode.getValue("HW-1").variantLabel).isNull()
        assertThat(byCode.getValue("HW-2").photoCount).isEqualTo(0)
    }

    @Test
    fun `gera PDF do inventario com o total do painel`(): Unit = runBlocking {
        seed()

        val result = repository.buildInventoryReport(ReportFormat.PDF)

        assertThat(result.totalExemplares).isEqualTo(2)
        // Inventário + resumo + por variante + pendentes (contrato §4.2).
        assertThat(result.pageCount).isEqualTo(4)
        assertThat(result.bytes).isNotEmpty()
        assertThat(String(result.bytes, 0, 4, Charsets.ISO_8859_1)).isEqualTo("%PDF")
        assertThat(result.fileName).startsWith("colecao-inventario-")
        assertThat(result.fileName).endsWith(".pdf")
    }

    @Test
    fun `gera CSV e XLSX com o inventario e nome datado`(): Unit = runBlocking {
        seed()

        val csv = repository.buildInventoryReport(ReportFormat.CSV)
        val csvText = csv.bytes.toString(Charsets.UTF_8).removePrefix("\uFEFF")
        assertThat(csv.totalExemplares).isEqualTo(2)
        assertThat(csv.fileName).endsWith(".csv")
        assertThat(csvText.lines().first()).isEqualTo(
            "codigo_interno,modelo,fabricante,variante,condicao,raridades," +
                "raridade_situacao,raridade_fonte,error_cars",
        )
        assertThat(csvText).contains("HW-1,Twin Mill,Mattel,não informado,SEALED,,,,")

        val xlsx = repository.buildInventoryReport(ReportFormat.XLSX)
        assertThat(xlsx.totalExemplares).isEqualTo(2)
        assertThat(xlsx.fileName).endsWith(".xlsx")
        assertThat(xlsx.bytes.copyOfRange(0, 2).toString(Charsets.ISO_8859_1)).isEqualTo("PK")
    }

    @Test
    fun `csv do inventario exporta raridades e error cars`(): Unit = runBlocking {
        seed()
        database.rarityDao().insertClassification(
            RarityClassificationEntity(
                id = "rc1",
                rarityTypeId = "rarity-th",
                variantId = "variant1",
                exemplarId = null,
                status = "CONFIRMED",
                createdAt = 0,
                updatedAt = 0,
            ),
        )
        database.rarityDao().insertSource(
            RaritySourceEntity(
                id = "rs1",
                classificationId = "rc1",
                category = "MANUFACTURER_OFFICIAL",
                title = "Catálogo 2024",
                reference = null,
                consultedAt = null,
                notes = null,
                createdAt = 0,
            ),
        )
        database.rarityDao().insertClassification(
            RarityClassificationEntity(
                id = "rc2",
                rarityTypeId = "rarity-error-car",
                variantId = "variant1",
                exemplarId = "e1",
                status = "REPORTED",
                createdAt = 0,
                updatedAt = 0,
            ),
        )

        val rows = repository.inventoryRows().associateBy { it.internalCode }
        assertThat(rows.getValue("HW-1").rarities).isEqualTo("TH")
        assertThat(rows.getValue("HW-1").rarityStatus).isEqualTo("CONFIRMED")
        assertThat(rows.getValue("HW-1").raritySource).isEqualTo("Catálogo 2024|oficial")
        assertThat(rows.getValue("HW-1").errorCars).isEqualTo("ERROR_CAR")
        assertThat(rows.getValue("HW-2").errorCars).isNull()

        val csv = repository.buildInventoryReport(ReportFormat.CSV)
        val text = csv.bytes.toString(Charsets.UTF_8).removePrefix("﻿")
        assertThat(text).contains(
            "HW-1,Twin Mill,Mattel,não informado,SEALED,TH,confirmada," +
                "Catálogo 2024|oficial,ERROR_CAR",
        )
        assertThat(text).contains("HW-2,Twin Mill,Mattel,não informado,SEALED,TH,confirmada,")
    }

    @Test
    fun `fonte exportada volta a ser aceita na importacao`(): Unit = runBlocking {
        seed()
        database.rarityDao().insertClassification(
            RarityClassificationEntity(
                id = "rc1",
                rarityTypeId = "rarity-th",
                variantId = "variant1",
                exemplarId = null,
                status = "CONFIRMED",
                createdAt = 0,
                updatedAt = 0,
            ),
        )
        database.rarityDao().insertSource(
            RaritySourceEntity(
                id = "rs1",
                classificationId = "rc1",
                category = "SPECIALIST_PUBLICATION",
                title = "Guia 2024",
                reference = null,
                consultedAt = null,
                notes = null,
                createdAt = 0,
            ),
        )

        val csv = repository.buildInventoryReport(ReportFormat.CSV)
        val line = csv.bytes.toString(Charsets.UTF_8)
            .removePrefix("\uFEFF").lines().last { it.startsWith("HW-1,") }
        val cells = line.split(',')

        val values = mapOf(
            "fabricante" to "Mattel",
            "modelo" to "Twin Mill",
            "raridades" to cells[5],
            "raridade_situacao" to cells[6],
            "raridade_fonte" to cells[7],
        )
        assertThat(cells[5]).isEqualTo("TH")
        assertThat(cells[6]).isEqualTo("confirmada")
        assertThat(cells[7]).isEqualTo("Guia 2024|publicacao")
        assertThat(RarityImportFormat.source(cells[7])!!.category.isEligible).isTrue()
        assertThat(RarityImportFormat.problems(2, values)).isEmpty()
    }

    @Test
    fun `pdf traz resumo por variante e pendentes e xlsx tem planilha por variante`(): Unit = runBlocking {
        seed()
        database.rarityDao().insertClassification(
            RarityClassificationEntity(
                id = "rc1",
                rarityTypeId = "rarity-th",
                variantId = "variant1",
                exemplarId = null,
                status = "CONFIRMED",
                createdAt = 0,
                updatedAt = 0,
            ),
        )
        database.rarityDao().insertSource(
            RaritySourceEntity(
                id = "rs1",
                classificationId = "rc1",
                category = "MANUFACTURER_OFFICIAL",
                title = "Catálogo 2024",
                reference = null,
                consultedAt = null,
                notes = null,
                createdAt = 0,
            ),
        )
        database.rarityDao().insertClassification(
            RarityClassificationEntity(
                id = "rc2",
                rarityTypeId = "rarity-chase",
                variantId = "variant1",
                exemplarId = null,
                status = "REPORTED",
                createdAt = 0,
                updatedAt = 0,
            ),
        )

        val pdf = repository.buildInventoryReport(ReportFormat.PDF)
        val text = String(pdf.bytes, Charsets.ISO_8859_1)

        assertThat(pdf.totalExemplares).isEqualTo(2)
        assertThat(pdf.pageCount).isEqualTo(4) // inventário + resumo + por variante + pendentes
        assertThat(text).contains("Raridades - resumo")
        assertThat(text).contains("Raridades - por variante")
        assertThat(text).contains("Raridades - pendentes")
        assertThat(text).contains("Cada variante é contada uma vez por tipo")
        assertThat(text).contains("Catálogo 2024")
        assertThat(text).contains("confirmada")
        // Família com o rótulo em pt-BR das telas, não o código interno.
        assertThat(text).contains("Chase e especiais")
        assertThat(text).contains("Busca de tesouro")
        assertThat(text).doesNotContain("CHASE_SPECIAL")
        assertThat(text).doesNotContain("TREASURE_HUNT")
        assertThat(text).contains("CHASE")

        val sheets = sheetNames(repository.buildInventoryReport(ReportFormat.XLSX).bytes)
        assertThat(sheets).containsAtLeast("Inventário", "Raridades", "Por variante", "Pendentes")
    }

    /** Lê os nomes das planilhas direto do `xl/workbook.xml` do pacote XLSX. */
    private fun sheetNames(bytes: ByteArray): List<String> {
        val entry = java.util.zip.ZipInputStream(bytes.inputStream()).use { zip ->
            generateSequence { zip.nextEntry }
                .firstOrNull { it.name == "xl/workbook.xml" }
                ?.let { String(zip.readBytes(), Charsets.UTF_8) }
        }
        checkNotNull(entry) { "workbook.xml ausente" }
        return Regex("<sheet[^>]*name=\\\"([^\\\"]+)\\\"")
            .findAll(entry)
            .map { it.groupValues[1] }
            .toList()
    }

    private suspend fun seed() {
        val now = 0L
        database.manufacturerDao().insert(
            ManufacturerEntity("m1", "Mattel", null, null, now, now),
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
                createdAt = now,
                updatedAt = now,
            ),
        )
        database.variantDao().insert(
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
        database.exemplarDao().insert(exemplar("e1", "HW-1"))
        database.exemplarDao().insert(exemplar("e2", "HW-2"))
        database.photoDao().insert(photo("p1", "e1", primary = true, order = 0))
        database.photoDao().insert(photo("p2", "e1", primary = false, order = 1))
    }

    private fun exemplar(id: String, code: String) = ExemplarEntity(
        id = id,
        variantId = "variant1",
        internalCode = code,
        condition = "SEALED",
        packagingCondition = null,
        locationId = null,
        status = "OWNED",
        notes = null,
        rowVersion = 0,
        createdAt = 0,
        updatedAt = 0,
    )

    private fun photo(id: String, exemplarId: String, primary: Boolean, order: Int) = PhotoEntity(
        id = id,
        exemplarId = exemplarId,
        angle = "FRONT",
        path = "images/$exemplarId/$id.jpg",
        checksum = "checksum-$id",
        isPrimary = primary,
        sortOrder = order,
        width = 100,
        height = 100,
        bytes = 1024,
        capturedAt = 0,
    )
}
