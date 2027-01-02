package br.com.diecastcollector.data.ficha

import br.com.diecastcollector.data.label.ZxingQrEncoder
import br.com.diecastcollector.domain.label.QrEncoder
import br.com.diecastcollector.domain.label.QrMatrix
import br.com.diecastcollector.domain.model.Condition
import br.com.diecastcollector.domain.model.ExemplarFicha
import br.com.diecastcollector.domain.model.ExemplarStatus
import br.com.diecastcollector.domain.model.FichaContent
import br.com.diecastcollector.domain.model.FichaField
import br.com.diecastcollector.domain.model.FichaFormat
import br.com.diecastcollector.domain.model.FichaOptions
import br.com.diecastcollector.domain.model.FichaPhoto
import br.com.diecastcollector.domain.model.IsoDate
import br.com.diecastcollector.domain.model.MoneyCents
import br.com.diecastcollector.domain.model.PackagingCondition
import br.com.diecastcollector.domain.model.PhotoAngle
import com.google.common.truth.Truth.assertThat
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.zip.Inflater
import org.junit.Test

/**
 * PDF da ficha do exemplar (spec 037, T013/T023/T027, contrato `ficha-format.md`).
 *
 * Protege: formato PDF 1.4, tamanho A4, campos fixos e opcionais confirmados, ausência
 * total do que foi desligado, fotos JPEG embutidas na ordem da galeria, paginação, QR do
 * payload da etiqueta, metadados neutros e rodapé.
 */
public class PdfFichaWriterTest {

    private val uuid = "b2a1c3d4-5e6f-4a7b-8c9d-0e1f2a3b4c5d"
    private val generatedAt = Instant.parse("2026-12-24T15:30:00Z")
    private val zone = ZoneId.of("UTC")
    private val encoder = ZxingQrEncoder()
    private val writer = PdfFichaWriter(encoder, zone)

    private fun jpeg(width: Int, height: Int, marker: Byte = 0x11): ByteArray = byteArrayOf(
        0xFF.toByte(), 0xD8.toByte(),
        0xFF.toByte(), 0xC0.toByte(),
        0x00, 0x11, 0x08,
        (height shr 8).toByte(), height.toByte(),
        (width shr 8).toByte(), width.toByte(),
        0x03, 0x01, marker, 0x00, 0x02, 0x11, 0x01, 0x03, 0x11, 0x01,
        0xFF.toByte(), 0xD9.toByte(),
    )

    private fun ficha(
        photos: List<FichaPhoto> = listOf(
            FichaPhoto("p1", PhotoAngle.FRONT, "images/e1/front.jpg", isPrimary = true, width = 800, height = 600),
        ),
    ): ExemplarFicha = ExemplarFicha(
        exemplarId = uuid,
        internalCode = "HW-000123",
        status = ExemplarStatus.OWNED,
        condition = Condition.SEALED,
        packagingCondition = PackagingCondition.OPENED,
        notes = "Nota reservada",
        manufacturerName = "Hot Wheels",
        modelName = "Camaro",
        variantName = "Vermelho",
        releaseYear = 2024,
        seriesName = "Mainline",
        seriesNumber = "S-12",
        collectionNumber = "C-07",
        locationPath = "Estante › Prateleira 2",
        acquisitionDate = IsoDate(LocalDate.of(2026, 11, 2)),
        purchaseTotal = MoneyCents(7100),
        estimatedValue = MoneyCents(8500),
        estimatedDate = IsoDate(LocalDate.of(2026, 11, 10)),
        estimatedSource = "Colecionador",
        photos = photos,
    )

    private fun content(
        options: FichaOptions = FichaOptions(),
        photos: List<FichaPhoto> = ficha().photos,
    ): FichaContent = FichaContentMapper.buildContent(
        ficha = ficha(photos),
        options = options,
        generatedAt = generatedAt,
    )

    private fun loader(vararg paths: String): (String) -> ByteArray? {
        val set = paths.toSet()
        return { path -> if (path in set) jpeg(800, 600) else null }
    }

    @Test
    public fun `PDF comeca com a versao 1 virgula 4 e termina com EOF`() {
        val bytes = writer.write(content(), loader("images/e1/front.jpg"))
        val raw = String(bytes, Charsets.ISO_8859_1)

        assertThat(raw).startsWith("%PDF-1.4\n")
        assertThat(raw.trimEnd()).endsWith("%%EOF")
    }

    @Test
    public fun `pagina e A4 retrato com 595 por 842 pontos`() {
        val probe = PdfProbe(writer.write(content(), loader("images/e1/front.jpg")))

        assertThat(probe.pageCount).isAtLeast(1)
        assertThat(probe.mediaBoxes).hasSize(probe.pageCount)
        assertThat(probe.mediaBoxes).containsExactlyElementsIn(
            List(probe.pageCount) { 595f to 842f },
        )
    }

    @Test
    public fun `contem os campos fixos confirmados`() {
        val text = PdfProbe(writer.write(content(), loader("images/e1/front.jpg"))).contents.joinToString("\n")

        assertThat(text).contains("Ficha do exemplar")
        assertThat(text).contains("Diecast Collector")
        assertThat(text).contains("Fabricante")
        assertThat(text).contains("Hot Wheels")
        assertThat(text).contains("Modelo")
        assertThat(text).contains("Camaro")
        assertThat(text).contains("Variante")
        assertThat(text).contains("Vermelho")
        assertThat(text).contains("Ano")
        assertThat(text).contains("2024")
        assertThat(text).contains("Série")
        assertThat(text).contains("Mainline")
        assertThat(text).contains("Número na série")
        assertThat(text).contains("S-12")
        assertThat(text).contains("Número na coleção")
        assertThat(text).contains("C-07")
        assertThat(text).contains("Código")
        assertThat(text).contains("HW-000123")
        assertThat(text).contains("Condição")
        assertThat(text).contains("Lacrado")
        assertThat(text).contains("Embalagem")
        assertThat(text).contains("Aberta")
        assertThat(text).contains("Identificação")
        assertThat(text).contains("Condição e situação")
    }

    @Test
    public fun `situacao aparece quando diferente de possuido ou em negociacao`() {
        val sold = FichaContentMapper.buildContent(
            ficha().copy(status = ExemplarStatus.SOLD),
            FichaOptions(),
            generatedAt,
        )
        val soldText = PdfProbe(writer.write(sold, loader("images/e1/front.jpg"))).contents.joinToString("\n")
        assertThat(soldText).contains("Situação")
        assertThat(soldText).contains("Vendido")

        val negotiating = FichaContentMapper.buildContent(
            ficha().copy(status = ExemplarStatus.OWNED, negotiationOpen = true),
            FichaOptions(),
            generatedAt,
        )
        val negotiatingText = PdfProbe(writer.write(negotiating, loader("images/e1/front.jpg"))).contents.joinToString("\n")
        assertThat(negotiatingText).contains("Situação")
        assertThat(negotiatingText).contains("Em negociação")

        val ownedText = PdfProbe(writer.write(content(), loader("images/e1/front.jpg"))).contents.joinToString("\n")
        assertThat(ownedText).doesNotContain("Situação")
    }

    @Test
    public fun `embute uma imagem DCTDecode por foto e omite foto ausente`() {
        val photos = listOf(
            FichaPhoto("p1", PhotoAngle.FRONT, "images/e1/front.jpg", isPrimary = true, width = 800, height = 600),
            FichaPhoto("p2", PhotoAngle.BACK, "images/e1/back.jpg", width = 800, height = 600),
            FichaPhoto("p3", PhotoAngle.RIGHT, "images/e1/missing.jpg", width = 800, height = 600),
        )
        val bytes = writer.write(content(photos = photos), loader("images/e1/front.jpg", "images/e1/back.jpg"))
        val raw = String(bytes, Charsets.ISO_8859_1)
        val text = PdfProbe(bytes).contents.joinToString("\n")

        assertThat(Regex("/Filter /DCTDecode").findAll(raw).count()).isEqualTo(2)
        assertThat(Regex("/Subtype /Image").findAll(raw).count()).isEqualTo(2)
        assertThat(text).contains("Frente")
        assertThat(text).contains("Traseira")
        assertThat(text).doesNotContain("Lateral direita")
    }

    @Test
    public fun `rodape traz app data hora e pagina X de Y`() {
        val text = PdfProbe(writer.write(content(), loader("images/e1/front.jpg"))).contents.joinToString("\n")

        assertThat(text).contains("Gerado por Diecast Collector em 24/12/2026 15:30")
        val pageNumber = PdfProbe(writer.write(content(), loader("images/e1/front.jpg"))).pageCount
        assertThat(text).contains("página 1 de $pageNumber")
    }

    @Test
    public fun `metadados sao neutros e sem dado desligado`() {
        val raw = String(writer.write(content(), loader("images/e1/front.jpg")), Charsets.ISO_8859_1)

        assertThat(raw).contains("/Title (Ficha HW-000123)")
        assertThat(raw).contains("/Producer (Diecast Collector)")
        assertThat(raw).doesNotContain("R$ 85,00")
        assertThat(raw).doesNotContain("Estante")
        assertThat(raw).doesNotContain("Nota reservada")
    }

    @Test
    public fun `opcional desligado nao aparece em texto nome nem metadados`() {
        val desligado = content(FichaOptions(format = FichaFormat.PDF, enabledFields = emptySet()))
        val probe = PdfProbe(writer.write(desligado, loader("images/e1/front.jpg")))
        val text = probe.contents.joinToString("\n")

        assertThat(text).doesNotContain("Estante")
        assertThat(text).doesNotContain("Nota reservada")
        assertThat(text).doesNotContain("02/11/2026")
        assertThat(text).doesNotContain("R$ 71,00")
        assertThat(text).doesNotContain("R$ 85,00")
        assertThat(text).doesNotContain("Informações adicionais")
        assertThat(FichaContentMapper.fileName(desligado.internalCode, FichaFormat.PDF))
            .isEqualTo("ficha-HW-000123.pdf")
    }

    @Test
    public fun `opcionais ligados aparecem na ordem do contrato e estimativa e marcada`() {
        val ligado = content(FichaOptions(enabledFields = FichaField.entries.toSet()))
        val text = PdfProbe(writer.write(ligado, loader("images/e1/front.jpg"))).contents.joinToString("\n")

        assertThat(text).contains("Informações adicionais")
        val loc = text.indexOf("Localização")
        val notes = text.indexOf("Notas")
        val date = text.indexOf("Data de aquisição")
        val purchase = text.indexOf("Valor de compra")
        val estimated = text.indexOf("Valor estimado")
        assertThat(loc).isAtLeast(0)
        assertThat(notes).isGreaterThan(loc)
        assertThat(date).isGreaterThan(notes)
        assertThat(purchase).isGreaterThan(date)
        assertThat(estimated).isGreaterThan(purchase)
        assertThat(text).contains("R$ 71,00")
        assertThat(text).contains("Estimativa: R$ 85,00 · 10/11/2026 · Colecionador")
    }

    @Test
    public fun `QR e desenhado por modulo com o payload da etiqueta`() {
        var requested: String? = null
        val recording = PdfFichaWriter(
            qrEncoder = QrEncoder { payload, _ ->
                requested = payload
                QrMatrix(21, BooleanArray(21 * 21) { it % 3 == 0 })
            },
            zone = zone,
        )
        val probe = PdfProbe(recording.write(content(), loader("images/e1/front.jpg")))

        assertThat(requested).isEqualTo("DCC1:EX:$uuid")
        // Módulos escuros desenhados com `re f` (além dos fundos das imagens).
        assertThat(Regex(" re f").findAll(probe.contents.joinToString("\n")).count()).isGreaterThan(100)
    }

    @Test
    public fun `varias fotos mantem a ordem da galeria e paginam quando nao cabem`() {
        val photos = (1..14).map { index ->
            FichaPhoto(
                photoId = "p$index",
                angle = if (index % 2 == 0) PhotoAngle.BACK else PhotoAngle.FRONT,
                path = "images/e1/p$index.jpg",
                isPrimary = index == 1,
                width = 800,
                height = 600,
            )
        }
        val many = content(photos = photos)
        val all = photos.map { it.path }.toTypedArray()
        val probe = PdfProbe(writer.write(many, loader(*all)))

        assertThat(probe.pageCount).isGreaterThan(1)
        assertThat(probe.contents.joinToString("\n")).contains("página 2 de ${probe.pageCount}")
        // A ordem dos desenhos de imagem segue a ordem das fotos.
        val drawOrder = Regex("/Im(\\d+) Do").findAll(probe.contents.joinToString("\n"))
            .map { it.groupValues[1].toInt() }.toList()
        assertThat(drawOrder).isEqualTo((1..14).toList())
    }

    @Test
    public fun `ficha com foto principal e seis extras cabe em uma pagina`() {
        val photos = (1..7).map { index ->
            FichaPhoto(
                photoId = "p$index",
                angle = PhotoAngle.entries[(index - 1) % PhotoAngle.entries.size],
                path = "images/e1/p$index.jpg",
                isPrimary = index == 1,
                width = if (index == 1) 800 else 600,
                height = if (index == 1) 800 else 800,
            )
        }
        val extra = content(
            options = FichaOptions(
                enabledFields = setOf(
                    FichaField.LOCATION,
                    FichaField.ACQUISITION_DATE,
                    FichaField.PURCHASE_PRICE,
                ),
            ),
            photos = photos,
        )
        val probe = PdfProbe(writer.write(extra, loader(*photos.map { it.path }.toTypedArray())))

        assertThat(probe.pageCount).isEqualTo(1)
        assertThat(probe.contents.joinToString("\n")).contains("página 1 de 1")
    }

    @Test
    public fun `exemplar sem fotos gera PDF sem bloco de fotos`() {
        val empty = content(photos = emptyList())
        val text = PdfProbe(writer.write(empty, { null })).contents.joinToString("\n")

        assertThat(text).doesNotContain("Fotos")
        assertThat(text).doesNotContain("/Subtype /Image")
    }

    private class PdfProbe(bytes: ByteArray) {
        private val raw = String(bytes, Charsets.ISO_8859_1)

        val pageCount: Int = Regex("/Type /Page[^s]").findAll(raw).count()

        val mediaBoxes: List<Pair<Float, Float>> = MEDIA_BOX.findAll(raw)
            .map { it.groupValues[1].toFloat() to it.groupValues[2].toFloat() }
            .toList()

        val contents: List<String> = run {
            val output = mutableListOf<String>()
            var cursor = raw.indexOf("/Length ")
            while (cursor >= 0) {
                val size = raw.substring(cursor + 8).takeWhile { it.isDigit() }.toIntOrNull() ?: break
                val start = raw.indexOf("stream\n", cursor)
                if (start < 0) break
                val dataStart = start + "stream\n".length
                val data = raw.substring(dataStart, minOf(dataStart + size, raw.length))
                if (raw.substring(cursor, start).contains("/FlateDecode")) {
                    output += inflate(data)
                }
                cursor = raw.indexOf("/Length ", dataStart + size)
            }
            output
        }

        private fun inflate(data: String): String {
            val input = data.toByteArray(Charsets.ISO_8859_1)
            val inflater = Inflater()
            return try {
                inflater.setInput(input)
                val out = ByteArray(8 * 1024 * 1024)
                val total = inflater.inflate(out)
                String(out, 0, total, Charsets.ISO_8859_1)
            } catch (_: Exception) {
                data
            } finally {
                inflater.end()
            }
        }
    }

    private companion object {
        val MEDIA_BOX = Regex("/MediaBox \\[0 0 ([0-9.]+) ([0-9.]+)\\]")
    }
}
