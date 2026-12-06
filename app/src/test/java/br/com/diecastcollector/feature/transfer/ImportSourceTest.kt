package br.com.diecastcollector.feature.transfer

import br.com.diecastcollector.data.importexport.CsvFormatException
import br.com.diecastcollector.data.importexport.FileFailure
import br.com.diecastcollector.data.importexport.XlsxReader
import com.google.common.truth.Truth.assertThat
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import org.junit.Test

/**
 * Borda de importação (T018, FR-1228/FR-1229, NFR-1211/NFR-1212, D-14/D-17).
 *
 * A assinatura é lida nos primeiros bytes; o CSV continua idêntico ao de antes; `.xls`
 * binário renomeado é pacote inválido (E013) e `.xlsm` é aceito sem executar macro.
 */
class ImportSourceTest {

    @Test
    fun `assinatura pk detecta xlsx sem depender do mime ou do nome`() {
        val bytes = xlsx(
            "<worksheet><sheetData><row r=\"1\"><c r=\"A1\" t=\"inlineStr\"><is><t>fabricante</t></is></c></row>" +
                "<row r=\"2\"><c r=\"A2\" t=\"inlineStr\"><is><t>Mattel</t></is></c></row></sheetData></worksheet>",
        )

        val csv = readImportStream(ByteArrayInputStream(bytes), "application/octet-stream", "planilha.bin")

        assertThat(csv).isEqualTo("fabricante\nMattel\n")
    }

    @Test
    fun `mime de planilha sem zip vira e013 e nao csv`() {
        val failure = runCatching {
            readImportStream(
                ByteArrayInputStream("fabricante,modelo\nMattel,Skyline\n".toByteArray()),
                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                "planilha",
            )
        }.exceptionOrNull()

        assertThat(failure).isInstanceOf(CsvFormatException::class.java)
        assertThat((failure as CsvFormatException).message).isEqualTo(FileFailure.PACKAGE.message)
    }

    @Test
    fun `nome xlsx sem zip vira e013`() {
        val failure = runCatching {
            readImportStream(ByteArrayInputStream(ByteArray(64) { 0x41 }), "text/plain", "renomeado.xlsx")
        }.exceptionOrNull()

        assertThat((failure as CsvFormatException).message).isEqualTo(FileFailure.PACKAGE.message)
    }

    @Test
    fun `xls binario renomeado para xlsx vira e013`() {
        // Assinatura OLE2 de um .xls real, com nome de .xlsx.
        val ole2 = byteArrayOf(0xD0.toByte(), 0xCF.toByte(), 0x11, 0xE0.toByte(), 0xA1.toByte(), 0xB1.toByte())

        val failure = runCatching {
            readImportStream(ByteArrayInputStream(ole2), null, "antigo.xlsx")
        }.exceptionOrNull()

        assertThat((failure as CsvFormatException).message).isEqualTo(FileFailure.PACKAGE.message)
    }

    @Test
    fun `xlsm e aceito e a macro nao e executada`() {
        val bytes = xlsx(
            "<worksheet><sheetData><row r=\"1\"><c r=\"A1\" t=\"inlineStr\"><is><t>fabricante</t></is></c></row>" +
                "<row r=\"2\"><c r=\"A2\" t=\"inlineStr\"><is><t>Mattel</t></is></c></row></sheetData></worksheet>",
            macro = true,
        )

        val csv = readImportStream(
            ByteArrayInputStream(bytes),
            "application/vnd.ms-excel.sheet.macroEnabled.12",
            "planilha.xlsm",
        )

        assertThat(csv).isEqualTo("fabricante\nMattel\n")
    }

    @Test
    fun `csv continua identico ao de antes`() {
        val text = "\uFEFFfabricante;modelo\r\nMattel;Twin Mill\r\n"

        val csv = readImportStream(ByteArrayInputStream(text.toByteArray()), "text/csv", "dados.csv")

        assertThat(csv).isEqualTo(text)
    }

    @Test
    fun `acima de 20 mb e recusado com e012 antes da leitura integral`() {
        val tooLarge = ByteArray((XlsxReader.MAX_COMPRESSED_BYTES + 1).toInt()) { 0x41 }

        val failure = runCatching {
            readImportStream(ByteArrayInputStream(tooLarge), null, "gigante.xlsx")
        }.exceptionOrNull()

        assertThat(failure).isInstanceOf(CsvFormatException::class.java)
        assertThat((failure as CsvFormatException).message).isEqualTo(FileFailure.LIMIT.message)
    }

    @Test
    fun `deteccao olha assinatura mime e nome`() {
        assertThat(looksLikeXlsx(byteArrayOf('P'.code.toByte(), 'K'.code.toByte()), null, null)).isTrue()
        assertThat(looksLikeXlsx(ByteArray(0), "application/vnd.ms-excel.sheet.macroEnabled.12", null)).isTrue()
        assertThat(looksLikeXlsx(ByteArray(0), null, "PLANILHA.XLSX")).isTrue()
        assertThat(looksLikeXlsx(ByteArray(0), null, "dados.csv")).isFalse()
    }

    private fun xlsx(sheet: String, macro: Boolean = false): ByteArray {
        val output = ByteArrayOutputStream()
        ZipOutputStream(output).use { zip ->
            zip.putNextEntry(ZipEntry("xl/worksheets/sheet1.xml"))
            zip.write("""<?xml version="1.0" encoding="UTF-8"?>$sheet""".toByteArray())
            zip.closeEntry()
            if (macro) {
                zip.putNextEntry(ZipEntry("xl/vbaProject.bin"))
                zip.write(byteArrayOf(0x50, 0x4B, 0x03, 0x04))
                zip.closeEntry()
            }
        }
        return output.toByteArray()
    }
}
