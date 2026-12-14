package br.com.diecastcollector.domain.label

import com.google.common.truth.Truth.assertThat
import org.junit.Test

/**
 * Truncamento do texto com o código intacto (T018, FR-4024, FR-4031).
 *
 * O nome longo é cortado com reticências e a prévia recebe a lista de campos cortados para
 * avisar. O código é a identidade da etiqueta: nunca é truncado.
 */
public class LabelTruncationTest {

    private val encoder = QrEncoder { _, _ ->
        val lado = 37
        QrMatrix(lado, BooleanArray(lado * lado) { false })
    }
    private val engine = LabelLayoutEngine(encoder)

    private val nomeLongo = "Ferrari 250 GTO Berlinetta vermelha edição limitada 1962"
    private val codigoLongo = "HW-COLECAO-ESPECIAL-000123"

    private fun etiqueta(item: LabelItem, template: LabelTemplate = LabelTemplates.MINIATURA): PlacedLabel =
        (engine.layout(LabelTemplates.configFor(template), template, listOf(item)) as LabelLayoutOutcome.Ready)
            .pages
            .single()
            .labels
            .single()

    @Test
    public fun `nome longo e cortado com reticencias no limite do campo`() {
        val item = LabelItem(
            type = LabelType.EXEMPLAR,
            entityId = "b2a1c3d4-5e6f-4a7b-8c9d-0e1f2a3b4c5d",
            code = "HW-000123",
            name = nomeLongo,
        )

        val placa = etiqueta(item)
        val nome = placa.lines.first { it.text.startsWith("Ferrari 250") }

        // O limite é um máximo: o corte remove o espaço final antes de acrescentar a reticência.
        assertThat(nome.text.length).isAtMost(28)
        assertThat(nome.text.endsWith("…")).isTrue()
        assertThat(nome.text).startsWith("Ferrari 250 GTO")
        assertThat(placa.truncations).contains(LabelField.NAME)
    }

    @Test
    public fun `codigo nunca e truncado`() {
        val item = LabelItem(
            type = LabelType.EXEMPLAR,
            entityId = "b2a1c3d4-5e6f-4a7b-8c9d-0e1f2a3b4c5d",
            code = codigoLongo,
            name = "Bugatti",
        )

        val placa = etiqueta(item)

        assertThat(placa.code!!.text).isEqualTo(codigoLongo)
        assertThat(placa.truncations).doesNotContain(LabelField.CODE)
    }

    @Test
    public fun `texto que cabe nao e cortado nem sinalizado`() {
        val item = LabelItem(
            type = LabelType.EXEMPLAR,
            entityId = "b2a1c3d4-5e6f-4a7b-8c9d-0e1f2a3b4c5d",
            code = "HW-000123",
            name = "Golf GTI",
            manufacturer = "Bburago",
            series = "Race",
        )

        val placa = etiqueta(item)

        assertThat(placa.truncations).isEmpty()
        assertThat(placa.lines.map { it.text }).doesNotContain("…")
    }

    @Test
    public fun `caminho longo e cortado no modelo caixa`() {
        val item = LabelItem(
            type = LabelType.LOCATION,
            entityId = "0b5d9e10-42c7-4f3a-8e61-7a2c4d8f0b19",
            code = LabelCode.encode("0b5d9e10-42c7-4f3a-8e61-7a2c4d8f0b19"),
            name = "Caixa 3",
            path = "Estante A / Prateleira 2 / Caixa 3 / Fundo / Saco 4",
        )

        val placa = etiqueta(item, LabelTemplates.CAIXA)
        val caminho = placa.lines.first { it.text.startsWith("Estante") }

        assertThat(caminho.text).hasLength(30)
        assertThat(caminho.text).endsWith("…")
        assertThat(placa.truncations).contains(LabelField.PATH)
    }

    @Test
    public fun `limites de caracteres seguem a tabela do data model`() {
        assertThat(LabelTemplates.MINIATURA.limitFor(LabelField.NAME)).isEqualTo(28)
        assertThat(LabelTemplates.MINIATURA.limitFor(LabelField.MANUFACTURER)).isEqualTo(22)
        assertThat(LabelTemplates.MINIATURA.limitFor(LabelField.SERIES)).isEqualTo(20)
        assertThat(LabelTemplates.CAIXA.limitFor(LabelField.PATH)).isEqualTo(30)
        assertThat(LabelTemplates.CAIXA.limitFor(LabelField.ITEM_COUNT)).isEqualTo(12)
        assertThat(LabelTemplates.ESTANTE.limitFor(LabelField.TYPE)).isEqualTo(14)
    }
}
