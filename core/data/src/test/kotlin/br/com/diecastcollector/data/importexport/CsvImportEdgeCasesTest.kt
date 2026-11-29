package br.com.diecastcollector.data.importexport

import com.google.common.truth.Truth.assertThat
import org.junit.Test

/** T612/T613 — regras E009 (aquisição parcial) e E010 (veículo real incompleto). */
class CsvImportEdgeCasesTest {

    private val header = "fabricante,modelo,data_aquisicao,preco,loja,moeda," +
        "veiculo_real,ano_veiculo_real"

    private fun row(
        date: String = "",
        price: String = "",
        store: String = "",
        currency: String = "",
        vehicle: String = "",
        year: String = "",
    ): String = "Hot Wheels,Skyline,$date,$price,$store,$currency,$vehicle,$year\n"

    @Test
    fun `aquisicao com preco sem data e recusada com E009`() {
        val preview = CsvImportPipeline.preview(header + "\n" + row(price = "19,90"))

        val problem = preview.rows.single().problems.single()
        assertThat(problem.code).isEqualTo(ImportErrorCode.INCOMPLETE_ACQUISITION)
        assertThat(problem.field).isEqualTo("data_aquisicao")
        assertThat(preview.validRows).isEqualTo(0)
    }

    @Test
    fun `loja ou moeda isoladas tambem exigem data`() {
        listOf(row(store = "Loja"), row(currency = "USD")).forEach { line ->
            val preview = CsvImportPipeline.preview(header + "\n" + line)
            assertThat(preview.rows.single().problems.map { it.code })
                .contains(ImportErrorCode.INCOMPLETE_ACQUISITION)
        }
    }

    @Test
    fun `data de aquisicao sozinha e valida e nao inventa valores`() {
        val preview = CsvImportPipeline.preview(header + "\n" + row(date = "18/05/2024"))

        assertThat(preview.rows.single().problems).isEmpty()
        assertThat(preview.validRows).isEqualTo(1)
    }

    @Test
    fun `data com preco e valida`() {
        val preview = CsvImportPipeline.preview(
            header + "\n" + row(date = "2024-05-18", price = "19,90"),
        )

        assertThat(preview.rows.single().problems).isEmpty()
    }

    @Test
    fun `data invalida com preco continua E003 e nao E009`() {
        val preview = CsvImportPipeline.preview(
            header + "\n" + row(date = "31/02/2024", price = "10"),
        )

        assertThat(preview.rows.single().problems.map { it.code })
            .containsExactly(ImportErrorCode.INVALID_DATE)
    }

    @Test
    fun `veiculo real com uma palavra e recusado com E010`() {
        val preview = CsvImportPipeline.preview(header + "\n" + row(vehicle = "Skyline"))

        val problem = preview.rows.single().problems.single()
        assertThat(problem.code).isEqualTo(ImportErrorCode.INCOMPLETE_REAL_VEHICLE)
        assertThat(problem.field).isEqualTo("veiculo_real")
    }

    @Test
    fun `ano de veiculo real sem veiculo e recusado com E010`() {
        val preview = CsvImportPipeline.preview(header + "\n" + row(year = "1999"))

        assertThat(preview.rows.single().problems.map { it.code })
            .contains(ImportErrorCode.INCOMPLETE_REAL_VEHICLE)
    }

    @Test
    fun `veiculo real com marca e modelo e ano e aceito`() {
        val preview = CsvImportPipeline.preview(
            header + "\n" + row(vehicle = "Nissan Skyline GT-R", year = "1999"),
        )

        assertThat(preview.rows.single().problems).isEmpty()
    }
}
