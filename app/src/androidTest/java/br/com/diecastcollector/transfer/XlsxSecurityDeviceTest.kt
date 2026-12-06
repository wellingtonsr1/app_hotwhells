package br.com.diecastcollector.transfer

import br.com.diecastcollector.data.importexport.CsvFormatException
import br.com.diecastcollector.data.importexport.FileFailure
import br.com.diecastcollector.data.importexport.XlsxReader
import java.io.ByteArrayOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Inspeção de DTD/entidade no parser do aparelho (T011, NFR-1206, SC-1207).
 *
 * Roda os mesmos casos hostis em API 26 e API 36: a garantia portátil é a inspeção textual,
 * então o resultado não depende do `DocumentBuilderFactory` de cada versão. A sentinela do
 * arquivo externo nunca pode aparecer na mensagem — só o código E011.
 */
class XlsxSecurityDeviceTest {

    @Test
    fun dtdComEntidadeExternaERecusadoComE011() {
        val sentinel = "file:///data/local/tmp/xxe-sentinel-014.txt"
        val shared = """<?xml version="1.0"?><!DOCTYPE sst [<!ENTITY xxe SYSTEM "$sentinel">]>""" +
            """<sst xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">""" +
            "<si><t>&xxe;</t></si></sst>"

        val failure = assertRefused(xlsx(sharedStrings = shared))

        assertEquals(FileFailure.DTD.message, failure.message)
        val message = failure.message.orEmpty()
        assertFalse(message.contains(sentinel))
        assertFalse(message.contains("xxe"))
    }

    @Test
    fun dtdNaFolhaERecusadoComE011() {
        val sheet = """<?xml version="1.0"?><!DOCTYPE worksheet><worksheet><sheetData/></worksheet>"""

        val failure = assertRefused(xlsx(sheetXml = sheet))

        assertEquals(FileFailure.DTD.message, failure.message)
    }

    @Test
    fun entidadeDeParametroERecusada() {
        val shared = """<?xml version="1.0"?><!DOCTYPE sst [<!ENTITY % p SYSTEM "file:///data/local/tmp/p.txt"> %p;]>""" +
            """<sst xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main"/>"""

        val failure = assertRefused(xlsx(sharedStrings = shared))

        assertEquals(FileFailure.DTD.message, failure.message)
    }

    @Test
    fun planilhaLegitimaContinuaAceita() {
        val sheet = """<?xml version="1.0" encoding="UTF-8"?>""" +
            """<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main"><sheetData>""" +
            """<row r="1"><c r="A1" t="inlineStr"><is><t>fabricante</t></is></c></row>""" +
            """<row r="2"><c r="A2" t="inlineStr"><is><t>Mattel</t></is></c></row>""" +
            "</sheetData></worksheet>"

        val csv = XlsxReader.toCsv(xlsx(sheetXml = sheet)).csv

        assertTrue(csv.contains("Mattel"))
    }

    private fun assertRefused(bytes: ByteArray): CsvFormatException {
        val thrown = runCatching { XlsxReader.toCsv(bytes) }.exceptionOrNull()
        assertTrue("esperava CsvFormatException, veio $thrown", thrown is CsvFormatException)
        return thrown as CsvFormatException
    }

    private fun xlsx(
        sheetXml: String = """<?xml version="1.0" encoding="UTF-8"?>""" +
            """<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main"><sheetData>""" +
            """<row r="1"><c r="A1" t="inlineStr"><is><t>fabricante</t></is></c></row>""" +
            "</sheetData></worksheet>",
        sharedStrings: String? = null,
    ): ByteArray {
        val output = ByteArrayOutputStream()
        ZipOutputStream(output).use { zip ->
            sharedStrings?.let {
                zip.putNextEntry(ZipEntry("xl/sharedStrings.xml"))
                zip.write(it.toByteArray(Charsets.UTF_8))
                zip.closeEntry()
            }
            zip.putNextEntry(ZipEntry("xl/worksheets/sheet1.xml"))
            zip.write(sheetXml.toByteArray(Charsets.UTF_8))
            zip.closeEntry()
        }
        return output.toByteArray()
    }
}
