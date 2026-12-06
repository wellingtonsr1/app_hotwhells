package br.com.diecastcollector.data.importexport

import androidx.room.Room
import androidx.test.platform.app.InstrumentationRegistry
import br.com.diecastcollector.data.db.AppDatabase
import br.com.diecastcollector.data.db.AuditLogWriter
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** T113 (fase 7) — aplicação transacional da importação e idempotência (FR-136–FR-139). */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class CsvImportServiceTest {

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
    fun `aplica linhas validas e reaproveita variante e fabricante`(): Unit = runBlocking {
        val result = service.apply(CSV)

        assertThat(result.importedExemplars).isEqualTo(2)
        assertThat(result.skippedDuplicates).isEqualTo(1)
        assertThat(result.invalidRows).isEqualTo(2) // linha inválida + duplicata
        assertThat(result.createdManufacturers).isEqualTo(1)
        assertThat(result.createdModels).isEqualTo(1)
        assertThat(result.createdVariants).isEqualTo(1) // as duas linhas caem na mesma variante
        assertThat(result.createdColors).isEqualTo(1)

        assertThat(database.exemplarDao().countAll()).isEqualTo(2)
        assertThat(database.exemplarDao().allInternalCodes().toSet())
            .containsExactly("HW-0001", "HW-0002")
    }

    @Test
    fun `aplica 900 linhas com entidades auxiliares sem N mais 1`(): Unit = runBlocking {
        val csv = buildString {
            appendLine(
                "fabricante,marca,modelo,veiculo_real,ano_veiculo_real,serie,colecao," +
                    "localizacao,cor_principal,cores_secundarias,codigo_interno," +
                    "data_aquisicao,preco",
            )
            repeat(900) { index ->
                appendLine(
                    "Importadora,Marca ${index % 3},Modelo $index,Nissan Skyline,1999," +
                        "Série ${index % 10},Coleção ${index % 10}," +
                        "Armário A > Estante 2 > Caixa 12,Azul,Branco,HW-${index + 1}," +
                        "2024-05-18,\"19,90\"",
                )
            }
        }

        val started = System.nanoTime()
        val result = service.apply(csv)
        val elapsedMs = (System.nanoTime() - started) / 1_000_000

        assertThat(result.importedExemplars).isEqualTo(900)
        assertThat(result.createdModels).isEqualTo(900)
        assertThat(result.createdSeries).isEqualTo(10)
        assertThat(result.createdCollections).isEqualTo(10)
        assertThat(result.createdLocations).isEqualTo(3)
        assertThat(result.createdBrands).isEqualTo(3)
        assertThat(result.createdRealVehicles).isEqualTo(1)
        assertThat(result.createdAcquisitions).isEqualTo(900)
        assertThat(elapsedMs).isLessThan(20_000L)
    }

    @Test
    fun `reimportar nao duplica exemplares`(): Unit = runBlocking {
        service.apply(CSV)

        val again = service.apply(CSV)

        assertThat(again.importedExemplars).isEqualTo(0)
        assertThat(again.skippedDuplicates).isEqualTo(3)
        assertThat(database.exemplarDao().countAll()).isEqualTo(2)
    }

    @Test
    fun `recusa de xlsx hostil nao abre transacao e nao altera o banco`(): Unit = runBlocking {
        val hostile = XlsxTestFixtures.zip(
            XlsxTestFixtures.entry(
                "xl/worksheets/sheet1.xml",
                """<?xml version="1.0"?><!DOCTYPE worksheet [<!ENTITY xxe SYSTEM "file:///data">]>""" +
                    "<worksheet><sheetData/></worksheet>",
            ),
        )
        val exemplarsBefore = database.exemplarDao().countAll()
        val codesBefore = database.exemplarDao().allInternalCodes().toSet()

        val failure = runCatching { XlsxReader.toCsv(hostile) }.exceptionOrNull()

        assertThat(failure).isInstanceOf(CsvFormatException::class.java)
        assertThat((failure as CsvFormatException).message)
            .isEqualTo(FileFailure.DTD.message)
        assertThat(database.exemplarDao().countAll()).isEqualTo(exemplarsBefore)
        assertThat(database.exemplarDao().allInternalCodes().toSet()).isEqualTo(codesBefore)
    }

    private companion object {
        // Duas linhas válidas (mesma variante), uma inválida (fabricante vazio)
        // e uma com código interno repetido no próprio arquivo.
        val CSV: String = buildString {
            appendLine("fabricante,modelo,escala,condicao,codigo_interno,cor_principal,ano_lancamento")
            appendLine("Mattel,Skyline,1:64,lacrado,HW-0001,azul,2024")
            appendLine("Mattel,Skyline,1:64,solto,HW-0002,azul,2024")
            appendLine(",Modelo Sem Fabricante,1:64,solto,HW-0003,azul,2024")
            appendLine("Mattel,Skyline,1:64,lacrado,HW-0001,azul,2024")
        }
    }
}
