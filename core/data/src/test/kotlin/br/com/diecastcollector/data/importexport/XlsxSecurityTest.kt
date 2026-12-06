package br.com.diecastcollector.data.importexport

import br.com.diecastcollector.data.importexport.XlsxTestFixtures.NS
import br.com.diecastcollector.data.importexport.XlsxTestFixtures.bytesEntry
import br.com.diecastcollector.data.importexport.XlsxTestFixtures.entry
import br.com.diecastcollector.data.importexport.XlsxTestFixtures.sheet
import br.com.diecastcollector.data.importexport.XlsxTestFixtures.xlsx
import com.google.common.truth.Truth.assertThat
import org.junit.Test

/**
 * DTD e entidade em qualquer parte XML/`.rels` (T009/T033, FR-1206/FR-1209/FR-1210/FR-1230/
 * FR-1232/FR-1233, D-01/D-13/D-15/D-17/D-18).
 *
 * A garantia é a inspeção textual fail-closed: inclusive parte não usada, comentário, CDATA
 * e `.rels`. Nenhuma sentinela externa pode aparecer no resultado ou na mensagem.
 */
class XlsxSecurityTest {

    private val validSheet = sheet(
        """<row r="1"><c r="A1" t="inlineStr"><is><t>fabricante</t></is></c></row>""" +
            """<row r="2"><c r="A2" t="inlineStr"><is><t>Mattel</t></is></c></row>""",
    )

    @Test
    fun `dtd em shared strings e recusado`() {
        val shared = """<?xml version="1.0"?><!DOCTYPE sst [<!ENTITY x "y">]><sst xmlns="$NS"><si><t>a</t></si></sst>"""

        assertRefused(xlsx(validSheet, shared), FileFailure.DTD)
    }

    @Test
    fun `dtd na folha e recusado`() {
        val sheet = """<?xml version="1.0"?><!DOCTYPE worksheet><worksheet xmlns="$NS"><sheetData/></worksheet>"""

        assertRefused(xlsx(sheet), FileFailure.DTD)
    }

    @Test
    fun `dtd em parte nao usada e recusado`() {
        val sheet = validSheet
        val unused = """<?xml version="1.0"?><!DOCTYPE core><core/>"""

        assertRefused(
            xlsx(sheet, extraEntries = listOf(entry("docProps/core.xml", unused))),
            FileFailure.DTD,
        )
    }

    @Test
    fun `dtd em rels e recusado`() {
        val rels = """<?xml version="1.0"?><!DOCTYPE Relationships><Relationships/>"""

        assertRefused(
            xlsx(validSheet, extraEntries = listOf(entry("_rels/.rels", rels))),
            FileFailure.DTD,
        )
    }

    @Test
    fun `dtd em comentario e recusado fail closed`() {
        val sheet = """<?xml version="1.0"?><!-- <!DOCTYPE x> --><worksheet xmlns="$NS"><sheetData/></worksheet>"""

        assertRefused(xlsx(sheet), FileFailure.DTD)
    }

    @Test
    fun `dtd em cdata e recusado fail closed`() {
        val sheet = """<?xml version="1.0"?><worksheet xmlns="$NS"><sheetData>""" +
            "<row r=\"1\"><c r=\"A1\" t=\"inlineStr\"><is><t><![CDATA[<!DOCTYPE x>]]></t></is></c></row>" +
            "</sheetData></worksheet>"

        assertRefused(xlsx(sheet), FileFailure.DTD)
    }

    @Test
    fun `entidade externa com sentinela nao e resolvida`() {
        val sentinel = "file:///data/local/tmp/xxe-sentinel-014.txt"
        val shared = """<?xml version="1.0"?><!DOCTYPE sst [<!ENTITY xxe SYSTEM "$sentinel">]>""" +
            """<sst xmlns="$NS"><si><t>&xxe;</t></si></sst>"""

        val failure = assertRefused(xlsx(validSheet, shared), FileFailure.DTD)

        assertThat(failure.message).doesNotContain(sentinel)
        assertThat(failure.message).doesNotContain("xxe")
        assertThat(failure.message).doesNotContain("sharedStrings")
    }

    @Test
    fun `entidade de parametro e recusada`() {
        val shared = """<?xml version="1.0"?><!DOCTYPE sst [<!ENTITY % p SYSTEM "file:///data/local/tmp/p.txt"> %p;]>""" +
            """<sst xmlns="$NS"/>"""

        assertRefused(xlsx(validSheet, shared), FileFailure.DTD)
    }

    @Test
    fun `billion laughs e recusado sem expandir`() {
        val shared = """<?xml version="1.0"?><!DOCTYPE sst [""" +
            """<!ENTITY lol "lol"><!ENTITY lol2 "&lol;&lol;&lol;&lol;&lol;&lol;&lol;&lol;&lol;&lol;">""" +
            """]><sst xmlns="$NS"/>"""

        assertRefused(xlsx(validSheet, shared), FileFailure.DTD)
    }

    @Test
    fun `doctype minusculo e espacado e recusado`() {
        val shared = """<?xml version="1.0"?><!   doctype sst><sst xmlns="$NS"/>"""

        assertRefused(xlsx(validSheet, shared), FileFailure.DTD)
    }

    @Test
    fun `palavra doctype como texto de celula e aceita`() {
        val escaped = xlsx(
            sheet(
                """<row r="1"><c r="A1" t="inlineStr"><is><t>modelo</t></is></c></row>""" +
                    """<row r="2"><c r="A2" t="inlineStr"><is><t>DOCTYPE e ENTITY</t></is></c></row>""",
            ),
        )
        val literal = xlsx(
            sheet(
                """<row r="1"><c r="A1" t="inlineStr"><is><t>modelo</t></is></c></row>""" +
                    """<row r="2"><c r="A2" t="inlineStr"><is><t>&lt;!DOCTYPE</t></is></c></row>""",
            ),
        )

        assertThat(readModelo(escaped)).isEqualTo("DOCTYPE e ENTITY")
        assertThat(readModelo(literal)).isEqualTo("<!DOCTYPE")
    }

    @Test
    fun `xlsm com macro e aceito e a macro ignorada`() {
        val xlsm = xlsx(
            validSheet,
            extraEntries = listOf(bytesEntry("xl/vbaProject.bin", byteArrayOf(0x50, 0x4B, 0x03, 0x04, 0x00))),
        )

        assertThat(detect(XlsxReader.toCsv(xlsm).csv)).isEqualTo("Mattel")
    }

    @Test
    fun `xml utf8 com bom e aceito com o mesmo conteudo`() {
        val withBom = byteArrayOf(0xEF.toByte(), 0xBB.toByte(), 0xBF.toByte()) +
            validSheet.toByteArray(Charsets.UTF_8)
        val xlsxWithBom = XlsxTestFixtures.zip(bytesEntry("xl/worksheets/sheet1.xml", withBom))
        val withoutBom = xlsx(validSheet)

        assertThat(detect(XlsxReader.toCsv(xlsxWithBom).csv)).isEqualTo("Mattel")
        assertThat(XlsxReader.toCsv(xlsxWithBom).csv).isEqualTo(XlsxReader.toCsv(withoutBom).csv)
    }

    private fun detect(csv: String): String =
        CsvImportPipeline.preview(csv).rows.single().values.getValue("fabricante")

    private fun readModelo(xlsx: ByteArray): String =
        CsvImportPipeline.preview(XlsxReader.toCsv(xlsx).csv).rows.single().values.getValue("modelo")

    private fun assertRefused(xlsx: ByteArray, failure: FileFailure): CsvFormatException {
        val thrown = runCatching { XlsxReader.toCsv(xlsx) }.exceptionOrNull()
        assertThat(thrown).isInstanceOf(CsvFormatException::class.java)
        val exception = thrown as CsvFormatException
        assertThat(exception.message).isEqualTo(failure.message)
        assertThat(exception.message).startsWith(failure.code + ": ")
        return exception
    }
}
