package br.com.diecastcollector.data.importexport

import br.com.diecastcollector.data.importexport.XlsxTestFixtures.bytesEntry
import br.com.diecastcollector.data.importexport.XlsxTestFixtures.declared
import br.com.diecastcollector.data.importexport.XlsxTestFixtures.entry
import br.com.diecastcollector.data.importexport.XlsxTestFixtures.sheet
import br.com.diecastcollector.data.importexport.XlsxTestFixtures.xlsx
import com.google.common.truth.Truth.assertThat
import org.junit.Test

/**
 * Limites de descompactação (T015/T034, FR-1201–FR-1204/FR-1228/FR-1231, D-03/D-04/D-11/D-16).
 *
 * Limites reduzidos injetados: `PRODUCTION` nunca muda. O contador real decide, não o
 * `size` declarado. Valor exatamente no limite é aceito; acima, E012.
 */
class XlsxLimitsTest {

    private val sheetXml = sheet(
        """<row r="1"><c r="A1" t="inlineStr"><is><t>fabricante</t></is></c></row>""" +
            """<row r="2"><c r="A2" t="inlineStr"><is><t>Mattel</t></is></c></row>""",
    )

    private val base = XlsxLimits(
        maxCompressedBytes = 1024 * 1024,
        maxEntries = 10,
        maxEntryBytes = 4096,
        maxTotalBytes = 8192,
        maxDepth = 8,
    )

    @Test
    fun `entradas acima do limite sao recusadas`() {
        val zip = xlsx(
            sheetXml,
            extraEntries = listOf(
                bytesEntry("xl/media/a.bin", ByteArray(10)),
                bytesEntry("xl/media/b.bin", ByteArray(10)),
                bytesEntry("xl/media/c.bin", ByteArray(10)),
            ),
        )

        assertRefused(zip, base.copy(maxEntries = 3), FileFailure.LIMIT)
    }

    @Test
    fun `entradas exatamente no limite sao aceitas`() {
        val zip = xlsx(
            sheetXml,
            extraEntries = listOf(
                bytesEntry("xl/media/a.bin", ByteArray(10)),
                bytesEntry("xl/media/b.bin", ByteArray(10)),
            ),
        )

        assertThat(XlsxReader.toCsv(zip, base.copy(maxEntries = 3)).csv).isEqualTo("fabricante\nMattel\n")
    }

    @Test
    fun `entrada acima do limite de bytes e recusada`() {
        val zip = xlsx(sheetXml, extraEntries = listOf(bytesEntry("xl/media/big.bin", ByteArray(4097))))

        assertRefused(zip, base, FileFailure.LIMIT)
    }

    @Test
    fun `entrada exatamente no limite de bytes e aceita`() {
        val zip = xlsx(sheetXml, extraEntries = listOf(bytesEntry("xl/media/exact.bin", ByteArray(4096))))

        assertThat(XlsxReader.toCsv(zip, base.copy(maxTotalBytes = 16_384)).csv).isEqualTo("fabricante\nMattel\n")
    }

    @Test
    fun `total acima do limite e recusado`() {
        val zip = xlsx(
            sheetXml,
            extraEntries = listOf(
                bytesEntry("xl/media/a.bin", ByteArray(4096)),
                bytesEntry("xl/media/b.bin", ByteArray(4096)),
            ),
        )

        assertRefused(zip, base.copy(maxTotalBytes = 8192), FileFailure.LIMIT)
    }

    @Test
    fun `total exatamente no limite e aceito`() {
        val extraBytes = 200
        val zip = xlsx(sheetXml, extraEntries = listOf(bytesEntry("xl/media/a.bin", ByteArray(extraBytes))))
        val total = sheetXml.toByteArray(Charsets.UTF_8).size + extraBytes
        val exact = base.copy(maxEntryBytes = total.toLong(), maxTotalBytes = total.toLong())

        assertThat(XlsxReader.toCsv(zip, exact).csv).isEqualTo("fabricante\nMattel\n")
    }

    @Test
    fun `size declarado mentiroso nao impede a recusa`() {
        val zip = xlsx(
            sheetXml,
            extraEntries = listOf(declared("xl/media/lie.bin", "x".repeat(5000), declaredSize = 1024)),
        )

        assertRefused(zip, base.copy(maxTotalBytes = 16_384), FileFailure.LIMIT)
    }

    @Test
    fun `size declarado -1 nao impede a recusa`() {
        val zip = xlsx(
            sheetXml,
            extraEntries = listOf(declared("xl/media/nosize.bin", "x".repeat(5000), declaredSize = -1)),
        )

        assertRefused(zip, base.copy(maxTotalBytes = 16_384), FileFailure.LIMIT)
    }

    @Test
    fun `size declarado desconhecido nao decide aceitar`() {
        val zip = xlsx(
            sheetXml,
            extraEntries = listOf(declared("xl/media/small.bin", "x", declaredSize = -1)),
        )

        assertThat(XlsxReader.toCsv(zip, base).csv).isEqualTo("fabricante\nMattel\n")
    }

    @Test
    fun `tamanho compactado e verificado antes de dtd`() {
        val dtd = """<?xml version="1.0"?><!DOCTYPE sst [<!ENTITY x "y">]><sst/>"""
        val zip = XlsxTestFixtures.zip(entry("xl/sharedStrings.xml", dtd), entry("xl/worksheets/sheet1.xml", sheetXml))

        assertRefused(zip, base.copy(maxCompressedBytes = 50), FileFailure.LIMIT)
    }

    @Test
    fun `dtd dentro dos limites continua sendo dtd`() {
        val dtd = """<?xml version="1.0"?><!DOCTYPE sst [<!ENTITY x "y">]><sst/>"""
        val zip = XlsxTestFixtures.zip(entry("xl/sharedStrings.xml", dtd), entry("xl/worksheets/sheet1.xml", sheetXml))

        assertRefused(zip, base, FileFailure.DTD)
    }

    @Test
    fun `pico nao cresce com numero de entradas`() {
        val many = (1..400).map { index -> entry("xl/parts/part$index.xml", "<a/>") }
        val one = xlsx(sheetXml, extraEntries = listOf(entry("xl/parts/part1.xml", "<a/>")))
        val fourHundred = xlsx(sheetXml, extraEntries = many)
        val roomy = base.copy(maxEntries = 512, maxTotalBytes = 32_768)

        assertThat(XlsxReader.toCsv(one, roomy).csv).isEqualTo("fabricante\nMattel\n")
        assertThat(XlsxReader.toCsv(fourHundred, roomy).csv).isEqualTo("fabricante\nMattel\n")
    }

    private fun assertRefused(zip: ByteArray, limits: XlsxLimits, failure: FileFailure) {
        val thrown = runCatching { XlsxReader.toCsv(zip, limits) }.exceptionOrNull()
        assertThat(thrown).isInstanceOf(CsvFormatException::class.java)
        assertThat((thrown as CsvFormatException).message).isEqualTo(failure.message)
    }
}
