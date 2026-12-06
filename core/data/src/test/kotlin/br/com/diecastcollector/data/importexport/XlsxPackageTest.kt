package br.com.diecastcollector.data.importexport

import br.com.diecastcollector.data.importexport.XlsxTestFixtures.corruptFirstEntryData
import br.com.diecastcollector.data.importexport.XlsxTestFixtures.directory
import br.com.diecastcollector.data.importexport.XlsxTestFixtures.entry
import br.com.diecastcollector.data.importexport.XlsxTestFixtures.sheet
import br.com.diecastcollector.data.importexport.XlsxTestFixtures.truncated
import br.com.diecastcollector.data.importexport.XlsxTestFixtures.xlsx
import com.google.common.truth.Truth.assertThat
import java.io.File
import org.junit.Test

/**
 * Pacote inválido, truncado e corrompido (T016, FR-1204/FR-1205, D-05/D-07).
 *
 * A recusa é E013 com mensagem fixa; o nome da entrada nunca aparece. Diretório é ignorado
 * como linha, mas conta no limite. Nome com `..`/`/` é só chave em memória: nada é gravado.
 */
class XlsxPackageTest {

    private val sheetXml = sheet(
        """<row r="1"><c r="A1" t="inlineStr"><is><t>fabricante</t></is></c></row>""" +
            """<row r="2"><c r="A2" t="inlineStr"><is><t>Mattel</t></is></c></row>""",
    )

    private val limits = XlsxLimits(
        maxCompressedBytes = 1024 * 1024,
        maxEntries = 512,
        maxEntryBytes = 32 * 1024,
        maxTotalBytes = 64 * 1024,
        maxDepth = 256,
    )

    @Test
    fun `zip truncado e recusado`() {
        val zip = xlsx(sheetXml)

        assertRefused(truncated(zip, 60), FileFailure.PACKAGE)
    }

    @Test
    fun `arquivo que nao e zip e recusado`() {
        assertRefused("fabricante,modelo\nMattel,Skyline\n".toByteArray(), FileFailure.PACKAGE)
    }

    @Test
    fun `entrada corrompida e recusada`() {
        assertRefused(corruptFirstEntryData(xlsx(sheetXml)), FileFailure.PACKAGE)
    }

    @Test
    fun `diretorio e ignorado mas conta no limite`() {
        val zip = XlsxTestFixtures.zip(
            directory("xl"),
            entry("xl/worksheets/sheet1.xml", sheetXml),
        )

        assertThat(XlsxReader.toCsv(zip, limits.copy(maxEntries = 2)).csv).isEqualTo("fabricante\nMattel\n")
        assertRefused(zip, FileFailure.LIMIT, limits.copy(maxEntries = 1))
    }

    @Test
    fun `nome com barra e ponto ponto nao cria arquivo`() {
        val zip = xlsx(
            sheetXml,
            extraEntries = listOf(entry("../../evil-014.txt", "conteudo")),
        )

        val result = XlsxReader.toCsv(zip, limits)

        assertThat(result.csv).isEqualTo("fabricante\nMattel\n")
        assertThat(File("../../evil-014.txt").exists()).isFalse()
        assertThat(File("evil-014.txt").exists()).isFalse()
    }

    @Test
    fun `mensagem nao expoe nome de entrada`() {
        val failure = runCatching {
            XlsxReader.toCsv(corruptFirstEntryData(xlsx(sheetXml)), limits)
        }.exceptionOrNull() as CsvFormatException

        assertThat(failure.message).isEqualTo("E013: pacote XLSX inválido ou truncado.")
        assertThat(failure.message).doesNotContain("sheet1")
        assertThat(failure.message).doesNotContain("xl/")
    }

    private fun assertRefused(zip: ByteArray, failure: FileFailure, limits: XlsxLimits = this.limits) {
        val thrown = runCatching { XlsxReader.toCsv(zip, limits) }.exceptionOrNull()
        assertThat(thrown).isInstanceOf(CsvFormatException::class.java)
        assertThat((thrown as CsvFormatException).message).isEqualTo(failure.message)
    }
}
