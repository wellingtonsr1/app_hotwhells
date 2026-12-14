package br.com.diecastcollector.data.label

import br.com.diecastcollector.domain.label.LabelCode
import br.com.diecastcollector.domain.label.LabelItem
import br.com.diecastcollector.domain.label.LabelLayoutEngine
import br.com.diecastcollector.domain.label.LabelLayoutOutcome
import br.com.diecastcollector.domain.label.LabelPage
import br.com.diecastcollector.domain.label.LabelTemplates
import br.com.diecastcollector.domain.label.LabelType
import br.com.diecastcollector.domain.label.QrEncoder
import br.com.diecastcollector.domain.label.QrMatrix
import com.google.common.truth.Truth.assertThat
import java.util.zip.Inflater
import org.junit.Test

/**
 * PDF da folha de etiquetas (T019, FR-4032, FR-4034, NFR-4004, T17, T18).
 *
 * O PDF é escrito em Kotlin puro, como o relatório de inventário: texto vetorial, QR desenhado
 * por módulo e páginas A4 medidas em pontos. Nada de bitmap intermediário.
 */
public class PdfLabelWriterTest {

    private val encoder = QrEncoder { _, _ ->
        val lado = 37
        QrMatrix(lado, BooleanArray(lado * lado) { indice -> indice % 5 == 0 })
    }
    private val engine = LabelLayoutEngine(encoder)

    private val item = LabelItem(
        type = LabelType.EXEMPLAR,
        entityId = "b2a1c3d4-5e6f-4a7b-8c9d-0e1f2a3b4c5d",
        code = "HW-000123",
        name = "Porsche 911 Carrera",
        manufacturer = "Bburago",
        series = "Race",
    )

    private fun paginas(quantidade: Int): List<LabelPage> {
        val itens = (1..quantidade).map {
            item.copy(entityId = "00000000-0000-4000-8000-%012d".format(it))
        }
        return (engine.layout(LabelTemplates.configFor(LabelTemplates.MINIATURA), LabelTemplates.MINIATURA, itens)
            as LabelLayoutOutcome.Ready).pages
    }

    @Test
    public fun `pagina e A4 com 595 virgula 28 por 841 virgula 89 pontos`() {
        val pdf = PdfLabelWriter.write(paginas(1))
        val sonda = PdfProbe(pdf.bytes)

        assertThat(sonda.pageCount).isEqualTo(1)
        val (largura, altura) = sonda.mediaBoxes.single()
        assertThat(largura).isWithin(0.5f).of(595.28f)
        assertThat(altura).isWithin(0.5f).of(841.89f)
        assertThat(pdf.pageCount).isEqualTo(1)
    }

    @Test
    public fun `etiqueta de cinquenta por trinta milimetros e desenhada nos pontos certos`() {
        val content = PdfProbe(PdfLabelWriter.write(paginas(1)).bytes).contents.single()
        val contornos = rects(content).filter { it.operador == "S" }

        val contorno = contornos.single()
        // 50 mm = 141,73 pt e 30 mm = 85,04 pt, com tolerância de ±0,5 mm (1,42 pt).
        assertThat(contorno.width).isWithin(1.42f).of(141.73f)
        assertThat(contorno.height).isWithin(1.42f).of(85.04f)
    }

    @Test
    public fun `vinte e quatro etiquetas cabem na primeira pagina e o resto vai para a segunda`() {
        val paginasDoPdf = PdfProbe(PdfLabelWriter.write(paginas(30)).bytes).contents

        assertThat(PdfProbe(PdfLabelWriter.write(paginas(30)).bytes).pageCount).isEqualTo(2)
        assertThat(paginasDoPdf[0].let { rects(it).count { rect -> rect.operador == "S" } }).isEqualTo(24)
        assertThat(paginasDoPdf[1].let { rects(it).count { rect -> rect.operador == "S" } }).isEqualTo(6)
    }

    @Test
    public fun `texto e vetorial e traz o codigo do exemplar`() {
        val pdf = PdfLabelWriter.write(paginas(1))
        val content = PdfProbe(pdf.bytes).contents.single()

        assertThat(content).contains("(HW-000123) Tj")
        assertThat(content).contains("BT")
        assertThat(content).doesNotContain("/Subtype /Image")
        assertThat(content).doesNotContain(" Do")
    }

    @Test
    public fun `QR e desenhado por modulo com o lado impresso de vinte milimetros`() {
        val content = PdfProbe(PdfLabelWriter.write(paginas(1)).bytes).contents.single()
        val modulos = rects(content).filter { it.operador == "f" }

        // 37 módulos em 20 mm: cada módulo tem 20/37 mm = 1,53 pt.
        val esperado = 20f / 37f * (72f / 25.4f)
        assertThat(modulos).isNotEmpty()
        // Todos os módulos escuros têm exatamente o lado calculado pelo lado impresso.
        assertThat(modulos.count { kotlin.math.abs(it.width - esperado) < 0.05f }).isEqualTo(modulos.size)
        assertThat(modulos.count { kotlin.math.abs(it.height - esperado) < 0.05f }).isEqualTo(modulos.size)
        // Matriz de 37 módulos com os índices múltiplos de 5 escuros: 274 módulos escuros.
        assertThat(modulos).hasSize(274)
    }

    @Test
    public fun `codigo da localizacao e o caminho entram na etiqueta de caixa`() {
        val caixa = LabelItem(
            type = LabelType.LOCATION,
            entityId = "0b5d9e10-42c7-4f3a-8e61-7a2c4d8f0b19",
            code = LabelCode.encode("0b5d9e10-42c7-4f3a-8e61-7a2c4d8f0b19"),
            name = "Caixa 3",
            path = "Estante A / Caixa 3",
            itemCount = 12,
            countedAt = "14/12/2026",
        )
        val paginas = (engine.layout(LabelTemplates.configFor(LabelTemplates.CAIXA), LabelTemplates.CAIXA, listOf(caixa))
            as LabelLayoutOutcome.Ready).pages

        val content = PdfProbe(PdfLabelWriter.write(paginas).bytes).contents.single()

        assertThat(content).contains("(${caixa.code}) Tj")
        assertThat(content).contains("(Caixa 3) Tj")
        assertThat(content).contains("(Estante A / Caixa 3) Tj")
        assertThat(content).contains("(12 itens) Tj")
    }

    @Test
    public fun `nome longo sai cortado com reticencias e o codigo inteiro`() {
        val longo = item.copy(name = "Ferrari 250 GTO Berlinetta vermelha edição limitada 1962")
        val paginas = (engine.layout(LabelTemplates.configFor(LabelTemplates.MINIATURA), LabelTemplates.MINIATURA, listOf(longo))
            as LabelLayoutOutcome.Ready).pages

        val content = PdfProbe(PdfLabelWriter.write(paginas).bytes).contents.single()

        assertThat(content).contains("(HW-000123) Tj")
        assertThat(content).contains("(Ferrari 250 GTO Berlinetta...) Tj")
    }

    // --- Sonda de leitura do PDF: descomprime os fluxos e lê os retângulos ---

    private data class Rect(val x: Float, val y: Float, val width: Float, val height: Float, val operador: String)

    private fun rects(content: String): List<Rect> =
        RECT.findAll(content).map {
            Rect(
                x = it.groupValues[1].toFloat(),
                y = it.groupValues[2].toFloat(),
                width = it.groupValues[3].toFloat(),
                height = it.groupValues[4].toFloat(),
                operador = it.groupValues[5],
            )
        }.toList()

    private class PdfProbe(bytes: ByteArray) {
        private val raw = String(bytes, Charsets.ISO_8859_1)

        val pageCount: Int = Regex("/Type /Page[^s]").findAll(raw).count()

        val mediaBoxes: List<Pair<Float, Float>> = MEDIA_BOX.findAll(raw)
            .map { it.groupValues[1].toFloat() to it.groupValues[2].toFloat() }
            .toList()

        val contents: List<String> = run {
            val saida = mutableListOf<String>()
            var cursor = raw.indexOf("/Length ")
            while (cursor >= 0) {
                val tamanho = raw.substring(cursor + 8).takeWhile { it.isDigit() }.toIntOrNull() ?: break
                val inicio = raw.indexOf("stream\n", cursor)
                if (inicio < 0) break
                val dadosInicio = inicio + "stream\n".length
                val dados = raw.substring(dadosInicio, minOf(dadosInicio + tamanho, raw.length))
                saida += inflar(dados)
                cursor = raw.indexOf("/Length ", dadosInicio + tamanho)
            }
            saida
        }

        private fun inflar(dados: String): String {
            val entrada = dados.toByteArray(Charsets.ISO_8859_1)
            val inflater = Inflater()
            return try {
                inflater.setInput(entrada)
                val saida = ByteArray(8 * 1024 * 1024)
                val total = inflater.inflate(saida)
                String(saida, 0, total, Charsets.ISO_8859_1)
            } catch (erro: Exception) {
                dados
            } finally {
                inflater.end()
            }
        }
    }

    private companion object {
        val MEDIA_BOX = Regex("/MediaBox \\[0 0 ([0-9.]+) ([0-9.]+)\\]")
        val RECT = Regex("([0-9.]+) ([0-9.]+) ([0-9.]+) ([0-9.]+) re ([Sf])")
    }
}
