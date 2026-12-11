package br.com.diecastcollector.data.importexport

import androidx.room.Room
import androidx.test.platform.app.InstrumentationRegistry
import br.com.diecastcollector.data.db.AppDatabase
import br.com.diecastcollector.data.db.AuditLogWriter
import br.com.diecastcollector.domain.model.RarityStatus
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Importação das colunas de raridade (spec 021, contrato §2.1 e §6, itens 4–6).
 *
 * Confirma a gravação, a recusa de «confirmada» sem fonte elegível e a ausência de duplicata
 * ao reimportar o mesmo arquivo.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class RarityImportServiceTest {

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

    private fun csv(
        cor: String = "Azul",
        raridades: String = "",
        situacao: String = "",
        fonte: String = "",
        codigo: String = "RAR-1",
    ): String = buildString {
        appendLine("fabricante,modelo,escala,cor_principal,ano_lancamento,codigo_interno," +
            "raridades,raridade_situacao,raridade_fonte")
        append("Fabricante A,Modelo X,1:64,$cor,2024,$codigo,$raridades,$situacao,$fonte\n")
    }

    private suspend fun classification(typeCode: String) =
        database.rarityDao().allTypes().first { it.code == typeCode }

    @Test
    fun `th informada cria classificacao sem fonte`(): Unit = runBlocking {
        val result = service.apply(csv(raridades = "Treasure Hunt (TH)", situacao = "informada"))

        assertThat(result.importedExemplars).isEqualTo(1)
        assertThat(result.invalidRows).isEqualTo(0)

        val variantId = database.exemplarDao().findByInternalCode("RAR-1")!!.variantId
        val th = database.rarityDao().findVariantClassification(variantId, classification("TH").id)
        assertThat(th).isNotNull()
        assertThat(th!!.status).isEqualTo(RarityStatus.REPORTED.name)
        assertThat(database.rarityDao().sourcesOf(th.id)).isEmpty()
    }

    @Test
    fun `sth confirmada grava fonte oficial`(): Unit = runBlocking {
        service.apply(
            csv(
                raridades = "Super Treasure Hunt (STH)",
                situacao = "confirmada",
                fonte = "Catálogo 2024|oficial|https://exemplo/catalogo",
            ),
        )

        val variantId = database.exemplarDao().findByInternalCode("RAR-1")!!.variantId
        val sth = database.rarityDao().findVariantClassification(variantId, classification("STH").id)
        assertThat(sth!!.status).isEqualTo(RarityStatus.CONFIRMED.name)
        val source = database.rarityDao().sourcesOf(sth.id).single()
        assertThat(source.title).isEqualTo("Catálogo 2024")
        assertThat(source.category).isEqualTo("MANUFACTURER_OFFICIAL")
        assertThat(source.reference).isEqualTo("https://exemplo/catalogo")
    }

    @Test
    fun `confirmada com fonte de colecionador recusa a linha sem gravar classificacao`(): Unit = runBlocking {
        val preview = service.preview(
            csv(raridades = "Chase", situacao = "confirmada", fonte = "Blog|colecionador|"),
        )

        assertThat(preview.invalidRows).isEqualTo(1)
        assertThat(preview.problems.map { it.code })
            .contains(ImportErrorCode.RARITY_SOURCE_INELIGIBLE)

        val result = service.apply(
            csv(raridades = "Chase", situacao = "confirmada", fonte = "Blog|colecionador|"),
        )
        assertThat(result.importedExemplars).isEqualTo(0)
        assertThat(result.invalidRows).isEqualTo(1)
        assertThat(database.exemplarDao().countAll()).isEqualTo(0)
        assertThat(database.rarityDao().distinctVariantTotal()).isEqualTo(0)
    }

    @Test
    fun `tipo desconhecido recusa a linha`(): Unit = runBlocking {
        val preview = service.preview(csv(raridades = "Raridade inventada", situacao = "informada"))

        assertThat(preview.invalidRows).isEqualTo(1)
        assertThat(preview.problems.map { it.code }).contains(ImportErrorCode.RARITY_TYPE_UNKNOWN)
    }

    @Test
    fun `error car nao e aceito por csv`(): Unit = runBlocking {
        val preview = service.preview(csv(raridades = "ERROR_CAR", situacao = "informada"))

        assertThat(preview.problems.map { it.code })
            .contains(ImportErrorCode.RARITY_TYPE_EXEMPLAR_ONLY)
    }

    @Test
    fun `varios tipos na mesma linha criam classificacoes independentes`(): Unit = runBlocking {
        service.apply(csv(raridades = "Chase;TH", situacao = "informada"))

        val variantId = database.exemplarDao().findByInternalCode("RAR-1")!!.variantId
        assertThat(
            database.rarityDao().findVariantClassification(variantId, classification("TH").id),
        ).isNotNull()
        assertThat(
            database.rarityDao().findVariantClassification(variantId, classification("CHASE").id),
        ).isNotNull()
    }

    @Test
    fun `reimportar o mesmo csv nao duplica classificacao`(): Unit = runBlocking {
        val text = csv(raridades = "TH", situacao = "informada")
        service.apply(text)
        service.apply(text)

        val variantId = database.exemplarDao().findByInternalCode("RAR-1")!!.variantId
        val th = database.rarityDao().findVariantClassification(variantId, classification("TH").id)
        assertThat(th!!.status).isEqualTo(RarityStatus.REPORTED.name)
        assertThat(database.rarityDao().distinctVariantTotal()).isEqualTo(1)
    }

    @Test
    fun `reimportar sobe a situacao quando a fonte permite`(): Unit = runBlocking {
        service.apply(csv(raridades = "TH", situacao = "informada"))
        service.apply(
            csv(
                raridades = "TH",
                situacao = "confirmada",
                fonte = "Catálogo 2024|oficial|",
            ),
        )

        val variantId = database.exemplarDao().findByInternalCode("RAR-1")!!.variantId
        val th = database.rarityDao().findVariantClassification(variantId, classification("TH").id)
        assertThat(th!!.status).isEqualTo(RarityStatus.CONFIRMED.name)
        assertThat(database.rarityDao().sourcesOf(th.id).single().title).isEqualTo("Catálogo 2024")
    }

    @Test
    fun `contestada sem fonte recusa a linha`(): Unit = runBlocking {
        val preview = service.preview(csv(raridades = "Chase", situacao = "contestada"))

        assertThat(preview.invalidRows).isEqualTo(1)
        assertThat(preview.problems.map { it.code })
            .contains(ImportErrorCode.RARITY_DISPUTE_WITHOUT_SOURCE)
    }

    @Test
    fun `csv sem colunas de raridade mantem o comportamento atual`(): Unit = runBlocking {
        val text = "fabricante,modelo,escala,cor_principal,codigo_interno\n" +
            "Fabricante A,Modelo Y,1:64,Vermelho,PLAIN-1\n"

        val result = service.apply(text)

        assertThat(result.importedExemplars).isEqualTo(1)
        assertThat(database.exemplarDao().findByInternalCode("PLAIN-1")).isNotNull()
        assertThat(database.rarityDao().distinctVariantTotal()).isEqualTo(0)
    }
}
