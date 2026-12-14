package br.com.diecastcollector.data.label

import br.com.diecastcollector.domain.label.LabelItem
import br.com.diecastcollector.domain.label.LabelLayoutEngine
import br.com.diecastcollector.domain.label.LabelLayoutOutcome
import br.com.diecastcollector.domain.label.LabelTemplates
import br.com.diecastcollector.domain.label.LabelType
import br.com.diecastcollector.domain.label.QrEncoder
import br.com.diecastcollector.domain.label.QrMatrix
import com.google.common.truth.Truth.assertThat
import java.util.concurrent.TimeUnit
import org.junit.Test

/**
 * Desempenho do PDF com 1.000 etiquetas (T020, NFR-4002, NFR-4003, FR-4018, SC-4005).
 *
 * O arquivo é escrito sem bitmap por página: o tempo fica abaixo de 20 s e o tamanho não
 * explode com o número de etiquetas.
 */
public class PdfLabelPerformanceTest {

    private val encoder = QrEncoder { _, _ ->
        val lado = 37
        QrMatrix(lado, BooleanArray(lado * lado) { indice -> indice % 5 == 0 })
    }
    private val engine = LabelLayoutEngine(encoder)

    @Test
    public fun `mil etiquetas saem em menos de vinte segundos`() {
        val itens = (1..1_000).map { indice ->
            LabelItem(
                type = LabelType.EXEMPLAR,
                entityId = "00000000-0000-4000-8000-%012d".format(indice),
                code = "HW-%06d".format(indice),
                name = "Porsche 911 Carrera $indice",
                manufacturer = "Bburago",
                series = "Race",
            )
        }
        val paginas = (engine.layout(LabelTemplates.configFor(LabelTemplates.MINIATURA), LabelTemplates.MINIATURA, itens)
            as LabelLayoutOutcome.Ready).pages

        val inicio = System.nanoTime()
        val pdf = PdfLabelWriter.write(paginas)
        val decorridoMs = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - inicio)

        assertThat(pdf.labelCount).isEqualTo(1_000)
        assertThat(pdf.pageCount).isEqualTo(42)
        assertThat(decorridoMs).isLessThan(20_000L)
    }

    @Test
    public fun `PDF de mil etiquetas nao tem imagem e fica abaixo de vinte e cinco megabytes`() {
        val itens = (1..1_000).map { indice ->
            LabelItem(
                type = LabelType.EXEMPLAR,
                entityId = "00000000-0000-4000-8000-%012d".format(indice),
                code = "HW-%06d".format(indice),
                name = "Modelo $indice",
            )
        }
        val paginas = (engine.layout(LabelTemplates.configFor(LabelTemplates.MINIATURA), LabelTemplates.MINIATURA, itens)
            as LabelLayoutOutcome.Ready).pages

        val pdf = PdfLabelWriter.write(paginas)
        val texto = String(pdf.bytes, Charsets.ISO_8859_1)

        assertThat(texto).startsWith("%PDF")
        assertThat(texto).doesNotContain("/Subtype /Image")
        assertThat(pdf.bytes.size).isLessThan(25 * 1024 * 1024)
    }

    @Test
    public fun `progresso chega ao fim em cada pagina`() {
        val itens = (1..48).map { indice ->
            LabelItem(
                type = LabelType.EXEMPLAR,
                entityId = "00000000-0000-4000-8000-%012d".format(indice),
                code = "HW-%06d".format(indice),
                name = "Modelo $indice",
            )
        }
        val paginas = (engine.layout(LabelTemplates.configFor(LabelTemplates.MINIATURA), LabelTemplates.MINIATURA, itens)
            as LabelLayoutOutcome.Ready).pages
        val marcos = mutableListOf<Float>()

        PdfLabelWriter.write(paginas) { marcos += it }

        assertThat(marcos).hasSize(2)
        assertThat(marcos.last()).isWithin(0.001f).of(1f)
    }
}
