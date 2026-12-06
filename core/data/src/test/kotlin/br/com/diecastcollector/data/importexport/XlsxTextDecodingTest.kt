package br.com.diecastcollector.data.importexport

import br.com.diecastcollector.data.importexport.XlsxTestFixtures.NS
import br.com.diecastcollector.data.importexport.XlsxTestFixtures.entry
import br.com.diecastcollector.data.importexport.XlsxTestFixtures.sharedStrings
import br.com.diecastcollector.data.importexport.XlsxTestFixtures.sheet
import br.com.diecastcollector.data.importexport.XlsxTestFixtures.xlsx
import com.google.common.truth.Truth.assertThat
import org.junit.Test

/**
 * Texto decodificado uma única vez (T005, FR-1212–FR-1214, D-06/D-09).
 *
 * O parser entrega o texto da célula já decodificado; uma segunda substituição de
 * `&lt;`/`&amp;` transformaria literal em caractere e perderia dado (Art. I.6).
 */
class XlsxTextDecodingTest {

    @Test
    fun `amp literal continua amp literal`() {
        assertThat(readCell("\u0026amp;")).isEqualTo("\u0026amp;")
    }

    @Test
    fun `ampersand real e entregue como ampersand`() {
        assertThat(readCell("A \u0026 B")).isEqualTo("A \u0026 B")
    }

    @Test
    fun `menor que real e entregue como menor que`() {
        assertThat(readCell("x \u003c y")).isEqualTo("x \u003c y")
    }

    @Test
    fun `lt literal continua lt literal`() {
        assertThat(readCell("\u0026lt;")).isEqualTo("\u0026lt;")
    }

    @Test
    fun `rich text concatena os runs na ordem do documento`() {
        val shared = """<?xml version="1.0" encoding="UTF-8"?><sst xmlns="$NS">""" +
            "<si><r><t>Hot</t></r><r><t xml:space=\"preserve\"> Wheels</t></r></si></sst>"
        val xlsx = xlsx(
            sheetXml = sheet("""<row r="1"><c r="A1" t="inlineStr"><is><t>modelo</t></is></c></row>""" +
                """<row r="2"><c r="A2" t="s"><v>0</v></c></row>"""),
            sharedStringsXml = shared,
        )

        assertThat(readModelo(xlsx)).isEqualTo("Hot Wheels")
    }

    @Test
    fun `xml space preserve mantem os espacos das pontas`() {
        val space = """ xml:space="preserve""""
        val shared = """<?xml version="1.0" encoding="UTF-8"?><sst xmlns="$NS">""" +
            "<si><t$space>  a  </t></si></sst>"
        val csv = XlsxReader.toCsv(xlsxFromSharedXml(shared)).csv

        // O CSV preserva os espaços; o pipeline de validação só os apara depois (contrato).
        assertThat(csv).isEqualTo("modelo\n  a  \n")
    }

    @Test
    fun `inline string tem o mesmo resultado do shared string`() {
        val inline = xlsx(
            sheetXml = sheet(
                """<row r="1"><c r="A1" t="inlineStr"><is><t>modelo</t></is></c></row>""" +
                    """<row r="2"><c r="A2" t="inlineStr"><is><t>A &amp;amp; B</t></is></c></row>""",
            ),
        )

        assertThat(readModelo(inline)).isEqualTo("A \u0026amp; B")
        assertThat(readModelo(xlsxFromShared("A \u0026amp; B"))).isEqualTo("A \u0026amp; B")
    }

    @Test
    fun `acentos e emoji chegam identicos`() {
        assertThat(readCell("Coleção São Paulo 🚗")).isEqualTo("Coleção São Paulo 🚗")
    }

    private fun readCell(value: String, preserve: Boolean = false): String {
        val space = if (preserve) """ xml:space="preserve"""" else ""
        val shared = """<?xml version="1.0" encoding="UTF-8"?><sst xmlns="$NS">""" +
            "<si><t$space>${XlsxTestFixtures.escape(value)}</t></si></sst>"
        return readModelo(xlsxFromSharedXml(shared))
    }

    private fun xlsxFromShared(value: String): ByteArray = xlsxFromSharedXml(sharedStrings(listOf(value)))

    private fun xlsxFromSharedXml(shared: String): ByteArray = xlsx(
        sheetXml = sheet(
            """<row r="1"><c r="A1" t="inlineStr"><is><t>modelo</t></is></c></row>""" +
                """<row r="2"><c r="A2" t="s"><v>0</v></c></row>""",
        ),
        sharedStringsXml = shared,
    )

    private fun readModelo(xlsx: ByteArray): String =
        CsvImportPipeline.preview(XlsxReader.toCsv(xlsx).csv).rows.single().values.getValue("modelo")
}
