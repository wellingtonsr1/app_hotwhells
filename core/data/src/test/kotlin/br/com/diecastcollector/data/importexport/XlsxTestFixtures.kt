package br.com.diecastcollector.data.importexport

import java.io.ByteArrayOutputStream
import java.util.zip.CRC32
import java.util.zip.Deflater

/**
 * Construtor de pacotes OOXML em memória para os testes da feature 014.
 *
 * Escreve o ZIP à mão para poder controlar o tamanho declarado de cada entrada (inclusive
 * `-1` ou mentiroso), criar entradas de diretório, truncar o pacote e corromper os bytes
 * comprimidos — coisas que `ZipOutputStream` recusa ao escrever (T004, D-11, R-10).
 */
internal object XlsxTestFixtures {

    const val NS: String = "http://schemas.openxmlformats.org/spreadsheetml/2006/main"

    data class Entry(
        val name: String,
        val content: ByteArray = ByteArray(0),
        val declaredSize: Long = content.size.toLong(),
        val directory: Boolean = false,
    )

    fun entry(name: String, content: String): Entry = Entry(name, content.toByteArray(Charsets.UTF_8))

    fun bytesEntry(name: String, content: ByteArray): Entry = Entry(name, content)

    fun declared(name: String, content: String, declaredSize: Long): Entry =
        Entry(name, content.toByteArray(Charsets.UTF_8), declaredSize)

    fun directory(name: String): Entry = Entry(name = if (name.endsWith("/")) name else "$name/", directory = true)

    fun sheet(rows: String): String =
        """<?xml version="1.0" encoding="UTF-8"?><worksheet xmlns="$NS"><sheetData>$rows</sheetData></worksheet>"""

    fun sheetWithRows(rows: List<List<String>>, startRow: Int = 1): String =
        sheet(
            rows.mapIndexed { rowIndex, cells ->
                val number = startRow + rowIndex
                "<row r=\"$number\">" + cells.mapIndexed { column, value ->
                    "<c r=\"${columnName(column)}$number\" t=\"inlineStr\"><is><t xml:space=\"preserve\">" +
                        escape(value) + "</t></is></c>"
                }.joinToString("") + "</row>"
            }.joinToString(""),
        )

    fun sharedStrings(values: List<String>): String =
        """<?xml version="1.0" encoding="UTF-8"?><sst xmlns="$NS">""" +
            values.joinToString("") { "<si><t xml:space=\"preserve\">${escape(it)}</t></si>" } +
            "</sst>"

    fun zip(vararg entries: Entry): ByteArray = writeZip(entries.toList())

    fun xlsx(
        sheetXml: String,
        sharedStringsXml: String? = null,
        extraEntries: List<Entry> = emptyList(),
    ): ByteArray {
        val entries = ArrayList<Entry>()
        sharedStringsXml?.let { entries += entry("xl/sharedStrings.xml", it) }
        entries += entry("xl/worksheets/sheet1.xml", sheetXml)
        entries += extraEntries
        return zip(*entries.toTypedArray())
    }

    fun truncated(zip: ByteArray, keepBytes: Int): ByteArray = zip.copyOf(keepBytes)

    /** Corrompe o miolo dos bytes comprimidos da primeira entrada depois do cabeçalho local. */
    fun corruptFirstEntryData(zip: ByteArray): ByteArray {
        val copy = zip.copyOf()
        val nameLength = readShort(copy, 26)
        val extraLength = readShort(copy, 28)
        val dataStart = 30 + nameLength + extraLength
        for (offset in 0 until 8) {
            val index = dataStart + offset
            if (index < copy.size) copy[index] = (copy[index].toInt() xor 0xFF).toByte()
        }
        return copy
    }

    fun columnName(index: Int): String {
        var remaining = index + 1
        val builder = StringBuilder()
        while (remaining > 0) {
            val digit = (remaining - 1) % 26
            builder.insert(0, ('A' + digit))
            remaining = (remaining - 1) / 26
        }
        return builder.toString()
    }

    fun escape(value: String): String = value
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")

    // --- ZIP manual (deflate, sem data descriptor) -------------------------------------------

    private fun writeZip(entries: List<Entry>): ByteArray {
        val out = ByteArrayOutputStream()
        val central = ArrayList<ByteArray>()
        var offset = 0

        for (item in entries) {
            val name = item.name.toByteArray(Charsets.UTF_8)
            val raw = if (item.directory) ByteArray(0) else item.content
            val compressed = deflate(raw)
            val crc = crc(raw)
            val declared = if (item.directory) 0L else item.declaredSize

            val streamed = !item.directory && item.declaredSize < 0
            val local = ByteArrayOutputStream()
            writeInt(local, 0x04034b50)
            writeShort(local, 20)
            writeShort(local, if (streamed) 0x0008 else 0)
            writeShort(local, 8)
            writeShort(local, 0)
            writeShort(local, 0)
            writeInt(local, if (streamed) 0 else crc)
            writeInt(local, if (streamed) 0 else compressed.size.toLong())
            writeInt(local, if (streamed) 0 else declared)
            writeShort(local, name.size)
            writeShort(local, 0)
            local.write(name)
            local.write(compressed)
            if (streamed) {
                writeInt(local, 0x08074b50)
                writeInt(local, crc)
                writeInt(local, compressed.size.toLong())
                writeInt(local, raw.size.toLong())
            }
            val localBytes = local.toByteArray()
            out.write(localBytes)

            val header = ByteArrayOutputStream()
            writeInt(header, 0x02014b50)
            writeShort(header, 20)
            writeShort(header, 20)
            writeShort(header, 0)
            writeShort(header, 8)
            writeShort(header, 0)
            writeShort(header, 0)
            writeInt(header, crc)
            writeInt(header, compressed.size.toLong())
            writeInt(header, declared)
            writeShort(header, name.size)
            writeShort(header, 0)
            writeShort(header, 0)
            writeShort(header, 0)
            writeShort(header, 0)
            writeInt(header, 0)
            writeInt(header, offset.toLong())
            header.write(name)
            central += header.toByteArray()

            offset += localBytes.size
        }

        val centralStart = offset
        var centralSize = 0
        for (record in central) {
            out.write(record)
            centralSize += record.size
        }
        writeInt(out, 0x06054b50)
        writeShort(out, 0)
        writeShort(out, 0)
        writeShort(out, entries.size)
        writeShort(out, entries.size)
        writeInt(out, centralSize.toLong())
        writeInt(out, centralStart.toLong())
        writeShort(out, 0)
        return out.toByteArray()
    }

    private fun deflate(bytes: ByteArray): ByteArray {
        val deflater = Deflater(Deflater.DEFAULT_COMPRESSION, true)
        return try {
            deflater.setInput(bytes)
            deflater.finish()
            val out = ByteArrayOutputStream()
            val buffer = ByteArray(4096)
            while (!deflater.finished()) {
                val read = deflater.deflate(buffer)
                out.write(buffer, 0, read)
            }
            out.toByteArray()
        } finally {
            deflater.end()
        }
    }

    private fun crc(bytes: ByteArray): Long =
        CRC32().apply { update(bytes) }.value

    private fun writeShort(out: ByteArrayOutputStream, value: Int) {
        out.write(value and 0xFF)
        out.write((value ushr 8) and 0xFF)
    }

    private fun writeInt(out: ByteArrayOutputStream, value: Long) {
        out.write((value and 0xFF).toInt())
        out.write(((value ushr 8) and 0xFF).toInt())
        out.write(((value ushr 16) and 0xFF).toInt())
        out.write(((value ushr 24) and 0xFF).toInt())
    }

    private fun readShort(bytes: ByteArray, offset: Int): Int =
        (bytes[offset].toInt() and 0xFF) or ((bytes[offset + 1].toInt() and 0xFF) shl 8)
}
