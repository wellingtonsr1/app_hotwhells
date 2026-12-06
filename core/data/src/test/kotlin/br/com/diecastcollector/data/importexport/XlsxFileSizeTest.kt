package br.com.diecastcollector.data.importexport

import br.com.diecastcollector.data.importexport.XlsxTestFixtures.bytesEntry
import br.com.diecastcollector.data.importexport.XlsxTestFixtures.sheet
import br.com.diecastcollector.data.importexport.XlsxTestFixtures.xlsx
import com.google.common.truth.Truth.assertThat
import org.junit.Test

/**
 * Limite do arquivo compactado (T017, FR-1228, SC-1211, D-11/D-14).
 *
 * O caso real de 21 MB não é fixture: o teste injeta um teto reduzido e o caso documentado
 * fica em `docs/validacao.md`. A recusa acontece antes de o pacote ser descompactado.
 */
class XlsxFileSizeTest {

    private val sheetXml = sheet(
        """<row r="1"><c r="A1" t="inlineStr"><is><t>fabricante</t></is></c></row>""" +
            """<row r="2"><c r="A2" t="inlineStr"><is><t>Mattel</t></is></c></row>""",
    )

    private val limits = XlsxLimits(
        maxCompressedBytes = 600,
        maxEntries = 512,
        maxEntryBytes = 32 * 1024,
        maxTotalBytes = 64 * 1024,
        maxDepth = 256,
    )

    @Test
    fun `compactado acima do limite e recusado`() {
        val incompressible = ByteArray(4000) { index -> ((index * 37 + 11) % 251).toByte() }
        val zip = xlsx(sheetXml, extraEntries = listOf(bytesEntry("xl/media/big.bin", incompressible)))

        assertRefused(zip, FileFailure.LIMIT)
    }

    @Test
    fun `tamanho e verificado antes de qualquer parse`() {
        val notAZip = ByteArray(1000) { 0x41 }

        assertRefused(notAZip, FileFailure.LIMIT)
    }

    @Test
    fun `compactado dentro do limite e aceito`() {
        val zip = xlsx(sheetXml)

        assertThat(XlsxReader.toCsv(zip, limits).csv).isEqualTo("fabricante\nMattel\n")
    }

    private fun assertRefused(bytes: ByteArray, failure: FileFailure) {
        val thrown = runCatching { XlsxReader.toCsv(bytes, limits) }.exceptionOrNull()
        assertThat(thrown).isInstanceOf(CsvFormatException::class.java)
        assertThat((thrown as CsvFormatException).message).isEqualTo(failure.message)
    }
}
