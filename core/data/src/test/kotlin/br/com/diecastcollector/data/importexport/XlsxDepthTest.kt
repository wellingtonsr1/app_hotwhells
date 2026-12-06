package br.com.diecastcollector.data.importexport

import br.com.diecastcollector.data.importexport.XlsxTestFixtures.NS
import br.com.diecastcollector.data.importexport.XlsxTestFixtures.xlsx
import com.google.common.truth.Truth.assertThat
import org.junit.Test

/**
 * Profundidade e estrutura (T010, FR-1210/FR-1211, D-12).
 *
 * 256 níveis é aceito; 257 é recusado; XML malformado vira E014 com mensagem fixa, sem
 * caminho, parte interna, hash ou trecho do conteúdo.
 */
class XlsxDepthTest {

    @Test
    fun `257 niveis e recusado`() {
        assertRefused(xlsx(sheetWithDepth(257)), FileFailure.STRUCTURE)
    }

    @Test
    fun `256 niveis e aceito`() {
        val result = XlsxReader.toCsv(xlsx(sheetWithDepth(256)))

        assertThat(result.csv).isEqualTo("fabricante\nMattel\n")
    }

    @Test
    fun `xml malformado e recusado com mensagem fixa`() {
        val malformed = """<?xml version="1.0"?><worksheet xmlns="$NS"><sheetData></worksheet>"""

        val exception = assertRefused(xlsx(malformed), FileFailure.STRUCTURE)

        assertThat(exception.message).isEqualTo("E014: planilha XLSX com estrutura inválida.")
        assertThat(exception.message).doesNotContain("sheetData")
        assertThat(exception.message).doesNotContain("worksheet")
    }

    @Test
    fun `texto com menor que solto e recusado`() {
        val malformed = """<?xml version="1.0"?><worksheet xmlns="$NS"><sheetData>""" +
            "<row r=\"1\"><c r=\"A1\" t=\"inlineStr\"><is><t>x < y</t></is></c></row>" +
            "</sheetData></worksheet>"

        assertRefused(xlsx(malformed), FileFailure.STRUCTURE)
    }

    private fun sheetWithDepth(depth: Int): String {
        val nested = "<d>".repeat(depth - 1) + "</d>".repeat(depth - 1)
        return """<?xml version="1.0" encoding="UTF-8"?><worksheet xmlns="$NS"><sheetData>""" +
            """<row r="1"><c r="A1" t="inlineStr"><is><t>fabricante</t></is></c></row>""" +
            """<row r="2"><c r="A2" t="inlineStr"><is><t>Mattel</t></is></c></row>""" +
            "</sheetData>$nested</worksheet>"
    }

    private fun assertRefused(xlsx: ByteArray, failure: FileFailure): CsvFormatException {
        val thrown = runCatching { XlsxReader.toCsv(xlsx) }.exceptionOrNull()
        assertThat(thrown).isInstanceOf(CsvFormatException::class.java)
        val exception = thrown as CsvFormatException
        assertThat(exception.message).isEqualTo(failure.message)
        return exception
    }
}
