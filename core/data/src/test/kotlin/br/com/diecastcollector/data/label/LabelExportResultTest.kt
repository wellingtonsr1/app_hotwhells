package br.com.diecastcollector.data.label

import br.com.diecastcollector.domain.label.LabelItem
import br.com.diecastcollector.domain.label.LabelLayoutEngine
import br.com.diecastcollector.domain.label.LabelLayoutOutcome
import br.com.diecastcollector.domain.label.LabelTemplates
import br.com.diecastcollector.domain.label.LabelType
import br.com.diecastcollector.domain.label.QrEncoder
import br.com.diecastcollector.domain.label.QrMatrix
import com.google.common.truth.Truth.assertThat
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.util.Date
import kotlinx.coroutines.test.runTest
import org.junit.Test

/**
 * Resultado da exportação por SAF (T024, FR-4035, NFR-4010).
 *
 * Três desfechos distintos — sucesso, cancelamento do seletor e falha de escrita — e nenhuma
 * alteração na seleção de quem exporta: o PDF é uma leitura do acervo.
 */
public class LabelExportResultTest {

    private val encoder = QrEncoder { _, _ ->
        val lado = 37
        QrMatrix(lado, BooleanArray(lado * lado) { false })
    }
    private val engine = LabelLayoutEngine(encoder)
    private val exporter = LabelPdfExporter(now = { Date(0) })

    private val itens = listOf(
        LabelItem(
            type = LabelType.EXEMPLAR,
            entityId = "b2a1c3d4-5e6f-4a7b-8c9d-0e1f2a3b4c5d",
            code = "HW-000123",
            name = "Porsche 911",
        ),
    )

    private val paginas = (engine.layout(LabelTemplates.configFor(LabelTemplates.MINIATURA), LabelTemplates.MINIATURA, itens)
        as LabelLayoutOutcome.Ready).pages

    @Test
    public fun `exportacao com sucesso grava o PDF e devolve o nome do arquivo`() = runTest {
        val destino = ByteArrayOutputStream()
        val progresso = mutableListOf<Float>()

        val resultado = exporter.export(paginas, destino.abrir(), onProgress = { progresso += it })

        assertThat(resultado).isInstanceOf(LabelExportResult.Success::class.java)
        val sucesso = resultado as LabelExportResult.Success
        assertThat(sucesso.fileName).matches("etiquetas-diecast-\\d{4}-\\d{2}-\\d{2}-\\d{6}\\.pdf")
        assertThat(sucesso.pageCount).isEqualTo(1)
        assertThat(String(destino.toByteArray(), 0, 4, Charsets.ISO_8859_1)).isEqualTo("%PDF")
        assertThat(progresso.last()).isWithin(0.001f).of(1f)
    }

    @Test
    public fun `seletor cancelado nao grava nada e nao e falha`() = runTest {
        val resultado = exporter.export(paginas, null)

        assertThat(resultado).isEqualTo(LabelExportResult.Cancelled)
    }

    @Test
    public fun `falha de escrita devolve causa distinta do cancelamento`() = runTest {
        val destino = object : LabelOutputTarget {
            override fun open() = object : ByteArrayOutputStream() {
                override fun write(b: ByteArray, off: Int, len: Int) {
                    throw IOException("sem espaço")
                }

                override fun write(b: Int) {
                    throw IOException("sem espaço")
                }
            }
        }

        val resultado = exporter.export(paginas, destino)

        assertThat(resultado).isInstanceOf(LabelExportResult.Failure::class.java)
        val falha = resultado as LabelExportResult.Failure
        assertThat(falha.cause).isInstanceOf(IOException::class.java)
        assertThat(falha.fileName).matches("etiquetas-diecast-\\d{4}-\\d{2}-\\d{2}-\\d{6}\\.pdf")
    }

    @Test
    public fun `nome sugerido usa data e hora locais do momento`() {
        val nome = exporter.fileNameFor(Date(0))

        assertThat(nome).matches("etiquetas-diecast-\\d{4}-\\d{2}-\\d{2}-\\d{6}\\.pdf")
    }

    @Test
    public fun `exportar nao altera a selecao nem a configuracao`() = runTest {
        val config = LabelTemplates.configFor(LabelTemplates.MINIATURA)
        val selecao = itens.toList()

        exporter.export(paginas, ByteArrayOutputStream().abrir())

        assertThat(selecao).isEqualTo(itens)
        assertThat(config).isEqualTo(LabelTemplates.configFor(LabelTemplates.MINIATURA))
        assertThat(paginas.flatMap { it.labels }).hasSize(1)
    }

    private fun ByteArrayOutputStream.abrir(): LabelOutputTarget = object : LabelOutputTarget {
        override fun open() = this@abrir
    }
}
