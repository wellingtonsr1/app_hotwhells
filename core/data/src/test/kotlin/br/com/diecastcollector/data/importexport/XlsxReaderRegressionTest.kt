package br.com.diecastcollector.data.importexport

import br.com.diecastcollector.data.importexport.XlsxTestFixtures.NS
import br.com.diecastcollector.data.importexport.XlsxTestFixtures.entry
import br.com.diecastcollector.data.importexport.XlsxTestFixtures.sheetWithRows
import br.com.diecastcollector.data.importexport.XlsxTestFixtures.xlsx
import com.google.common.truth.Truth.assertThat
import org.junit.Test

/**
 * Corpus golden de Excel, Google Sheets e LibreOffice (T006, FR-1215, D-09).
 *
 * O CSV gerado tem de continuar o mesmo de antes da mudança: mesmas linhas, mesma forma e
 * mesmo `ignoredSheetCount`; a única diferença permitida é o texto corrigido.
 */
class XlsxReaderRegressionTest {

    @Test
    fun `excel com shared strings mantem o csv esperado`() {
        val shared = """<?xml version="1.0" encoding="UTF-8"?><sst xmlns="$NS">""" +
            "<si><t>fabricante</t></si><si><t>modelo</t></si><si><t>ano_lancamento</t></si>" +
            "<si><t>Mattel</t></si><si><t>Skyline, R34</t></si><si><t>2024</t></si></sst>"
        val sheet = """<?xml version="1.0" encoding="UTF-8"?><worksheet xmlns="$NS"><sheetData>""" +
            """<row r="1"><c r="A1" t="s"><v>0</v></c><c r="B1" t="s"><v>1</v></c><c r="C1" t="s"><v>2</v></c></row>""" +
            """<row r="2"><c r="A2" t="s"><v>3</v></c><c r="B2" t="s"><v>4</v></c><c r="C2" t="s"><v>5</v></c></row>""" +
            "</sheetData></worksheet>"

        val result = XlsxReader.toCsv(xlsx(sheetXml = sheet, sharedStringsXml = shared))

        assertThat(result.csv).isEqualTo("fabricante,modelo,ano_lancamento\nMattel,\"Skyline, R34\",2024\n")
        assertThat(result.ignoredSheetCount).isEqualTo(0)
        assertThat(result.warnings).isEmpty()
    }

    @Test
    fun `google sheets com inline strings mantem o csv esperado`() {
        val result = XlsxReader.toCsv(
            xlsx(
                sheetXml = sheetWithRows(
                    listOf(
                        listOf("fabricante", "modelo", "condicao"),
                        listOf("Hot Wheels", "Twin Mill", "lacrado"),
                    ),
                ),
            ),
        )

        assertThat(result.csv).isEqualTo("fabricante,modelo,condicao\nHot Wheels,Twin Mill,lacrado\n")
    }

    @Test
    fun `libreoffice com rich text e aba extra mantem o csv esperado`() {
        val shared = """<?xml version="1.0" encoding="UTF-8"?><sst xmlns="$NS">""" +
            "<si><t>fabricante</t></si><si><t>modelo</t></si>" +
            "<si><r><t>Bone</t></r><r><t xml:space=\"preserve\"> Shaker</t></r></si></sst>"
        val first = """<?xml version="1.0" encoding="UTF-8"?><worksheet xmlns="$NS"><sheetData>""" +
            """<row r="1"><c r="A1" t="s"><v>0</v></c><c r="B1" t="s"><v>1</v></c></row>""" +
            """<row r="2"><c r="A2" t="inlineStr"><is><t>Hot Wheels</t></is></c><c r="B2" t="s"><v>2</v></c></row>""" +
            "</sheetData></worksheet>"
        val second = """<?xml version="1.0" encoding="UTF-8"?><worksheet xmlns="$NS"><sheetData>""" +
            """<row r="1"><c r="A1" t="inlineStr"><is><t>ignorada</t></is></c></row>""" +
            "</sheetData></worksheet>"

        val result = XlsxReader.toCsv(
            XlsxTestFixtures.zip(
                entry("xl/sharedStrings.xml", shared),
                entry("xl/worksheets/sheet1.xml", first),
                entry("xl/worksheets/sheet2.xml", second),
            ),
        )

        assertThat(result.csv).isEqualTo("fabricante,modelo\nHot Wheels,Bone Shaker\n")
        assertThat(result.ignoredSheetCount).isEqualTo(1)
        assertThat(result.warnings).containsExactly("Abas adicionais ignoradas: 1")
    }
}
