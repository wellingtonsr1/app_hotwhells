package br.com.diecastcollector.feature.reports

import br.com.diecastcollector.data.importexport.ReportFormat
import br.com.diecastcollector.data.importexport.XlsxReader
import com.google.common.truth.Truth.assertThat
import java.io.ByteArrayInputStream
import java.util.Date
import java.util.zip.ZipInputStream
import org.junit.Test

/** Exportação dos relatórios analíticos (T037, FR-6280–FR-6288, FR-6265). */
public class ReportExportTest {

    private val spec = ReportExportSpec(
        title = "Miniaturas mais caras",
        slug = "colecao-mais-caras",
        summaryLines = listOf(
            "Base: 2 exemplares considerados · 0 no ranking · Filtros: Fabricante: Hot Wheels",
            "Estimativa do colecionador — não é preço de mercado.",
        ),
        tables = listOf(
            ExportTable(
                name = "Ranking",
                headers = listOf("Código", "Modelo", "Estimado (R$)"),
                rows = listOf(
                    listOf("HW-1", "Twin Mill", "R$ 130,00"),
                    listOf("=CMD()", "Bone Shaker", "R$ 80,00"),
                ),
                footer = "Ordem: maior para menor",
            ),
        ),
    )
    private val generatedAt = Date(1_700_000_000_000L)

    @Test
    public fun `CSV traz titulo data filtros linhas e neutraliza formulas`() {
        val bytes = buildReportExportBytes(spec, ReportFormat.CSV, generatedAt)

        assertThat(bytes.copyOfRange(0, 3))
            .isEqualTo(byteArrayOf(0xEF.toByte(), 0xBB.toByte(), 0xBF.toByte()))
        val text = bytes.toString(Charsets.UTF_8).removePrefix("\uFEFF")
        assertThat(text).contains("Código,Modelo,Estimado (R\$)")
        assertThat(text).contains("Relatório: Miniaturas mais caras")
        assertThat(text).contains("Gerado em: ")
        assertThat(text).contains("Filtros: Fabricante: Hot Wheels")
        assertThat(text).contains("HW-1,Twin Mill,\"R\$ 130,00\"")
        assertThat(text).contains("'=CMD(),Bone Shaker,\"R\$ 80,00\"")
    }

    @Test
    public fun `PDF tem titulo data resumo tabela e rodape`() {
        val bytes = buildReportExportBytes(spec, ReportFormat.PDF, generatedAt)
        val text = String(bytes, Charsets.ISO_8859_1)

        assertThat(text).startsWith("%PDF-1.4")
        assertThat(text).contains("Miniaturas mais caras")
        assertThat(text).contains("Gerado em:")
        assertThat(text).contains("Filtros: Fabricante: Hot Wheels")
        assertThat(text).contains("Ranking")
        assertThat(text).contains("Código")
        assertThat(text).contains("HW-1")
        assertThat(text).contains("Ordem: maior para menor")
        assertThat(text).contains("%%EOF")
    }

    @Test
    public fun `XLSX traz aba de resumo e abas de dados`() {
        val bytes = buildReportExportBytes(spec, ReportFormat.XLSX, generatedAt)
        val entries = mutableSetOf<String>()
        ZipInputStream(ByteArrayInputStream(bytes)).use { zip ->
            while (true) {
                val entry = zip.nextEntry ?: break
                if (!entry.isDirectory) entries += entry.name
            }
        }
        assertThat(entries).containsAtLeast(
            "xl/worksheets/sheet1.xml",
            "xl/worksheets/sheet2.xml",
        )
        val csv = XlsxReader.toCsv(bytes).csv
        assertThat(csv).contains("Relatório: Miniaturas mais caras")
        assertThat(csv).contains("Gerado em: ")
        assertThat(csv).contains("Filtros: Fabricante: Hot Wheels")
    }
}
