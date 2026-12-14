package br.com.diecastcollector.domain.label

import com.google.common.truth.Truth.assertThat
import org.junit.Test

/**
 * Motor de layout: configuração + itens → páginas em milímetros (T013, FR-4023, FR-4032, SC-4006).
 *
 * A composição é lógica: nenhum Compose e nenhum PDF aqui. O mesmo resultado alimenta a prévia
 * e o arquivo (D-07, contracts/label-page.md §1).
 */
public class LabelLayoutEngineTest {

    private val encoder = QrEncoder { _, sizePx ->
        val lado = if (sizePx > 0) 37 else 37
        QrMatrix(lado, BooleanArray(lado * lado) { false })
    }
    private val engine = LabelLayoutEngine(encoder)

    private fun item(indice: Int, copies: Int = 1): LabelItem = LabelItem(
        type = LabelType.EXEMPLAR,
        entityId = uuidDe(indice),
        code = "HW-%06d".format(indice),
        name = "Ferrari Testarossa $indice",
        manufacturer = "Bburago",
        series = "Race",
        copies = copies,
    )

    private fun uuidDe(indice: Int): String =
        "00000000-0000-4000-8000-%012d".format(indice)

    private fun config(
        template: LabelTemplate = LabelTemplates.MINIATURA,
        marginMm: Float = 5f,
        gapXMm: Float = 0f,
        gapYMm: Float = 0f,
    ): LabelSheetConfig = LabelSheetConfig(
        templateId = template.id,
        labelWidthMm = template.widthMm,
        labelHeightMm = template.heightMm,
        marginMm = marginMm,
        gapXMm = gapXMm,
        gapYMm = gapYMm,
        orientation = LabelOrientation.PORTRAIT,
        copies = 1,
        showQr = true,
        showCode = true,
    )

    private fun ready(outcome: LabelLayoutOutcome): LabelLayoutOutcome.Ready {
        assertThat(outcome).isInstanceOf(LabelLayoutOutcome.Ready::class.java)
        return outcome as LabelLayoutOutcome.Ready
    }

    @Test
    public fun `trinta etiquetas de miniatura geram duas paginas de vinte e quatro`() {
        val paginas = ready(engine.layout(config(), LabelTemplates.MINIATURA, (1..30).map(::item))).pages

        assertThat(paginas).hasSize(2)
        assertThat(paginas[0].labels).hasSize(24)
        assertThat(paginas[1].labels).hasSize(6)
    }

    @Test
    public fun `pagina A4 em retrato mede 210 por 297`() {
        val pagina = ready(engine.layout(config(), LabelTemplates.MINIATURA, listOf(item(1)))).pages.single()

        assertThat(pagina.widthMm).isWithin(0.01f).of(210f)
        assertThat(pagina.heightMm).isWithin(0.01f).of(297f)
        assertThat(pagina.cutGuides).isTrue()
    }

    @Test
    public fun `nenhuma etiqueta e dividida entre paginas`() {
        val paginas = ready(engine.layout(config(), LabelTemplates.MINIATURA, (1..30).map(::item))).pages

        paginas.forEach { pagina ->
            pagina.labels.forEach { etiqueta ->
                assertThat(etiqueta.xMm).isAtLeast(5f - 0.001f)
                assertThat(etiqueta.yMm).isAtLeast(5f - 0.001f)
                assertThat(etiqueta.xMm + etiqueta.widthMm).isAtMost(205f + 0.001f)
                assertThat(etiqueta.yMm + etiqueta.heightMm).isAtMost(292f + 0.001f)
            }
        }
    }

    @Test
    public fun `preenche da esquerda para a direita e de cima para baixo`() {
        val etiquetas = ready(engine.layout(config(), LabelTemplates.MINIATURA, (1..5).map(::item))).pages.single().labels

        assertThat(etiquetas).hasSize(5)
        assertThat(etiquetas[0].xMm).isWithin(0.01f).of(5f)
        assertThat(etiquetas[0].yMm).isWithin(0.01f).of(5f)
        assertThat(etiquetas[1].xMm).isWithin(0.01f).of(55f)
        assertThat(etiquetas[1].yMm).isWithin(0.01f).of(5f)
        assertThat(etiquetas[4].xMm).isWithin(0.01f).of(5f)
        assertThat(etiquetas[4].yMm).isWithin(0.01f).of(35f)
        assertThat(etiquetas.map { it.entityId }).containsExactlyElementsIn((1..5).map(::uuidDe)).inOrder()
    }

    @Test
    public fun `espacamento entra entre as etiquetas e nao nas margens`() {
        val etiquetas = ready(
            engine.layout(config(gapXMm = 2f), LabelTemplates.MINIATURA, (1..2).map(::item)),
        ).pages.single().labels

        assertThat(etiquetas[0].xMm).isWithin(0.01f).of(5f)
        assertThat(etiquetas[1].xMm).isWithin(0.01f).of(57f)
    }

    @Test
    public fun `copias do mesmo item viram etiquetas seguidas`() {
        val etiquetas = ready(engine.layout(config(), LabelTemplates.MINIATURA, listOf(item(7, copies = 3)))).pages.single().labels

        assertThat(etiquetas).hasSize(3)
        assertThat(etiquetas.map { it.entityId }).containsExactly(uuidDe(7), uuidDe(7), uuidDe(7))
    }

    @Test
    public fun `etiqueta maior que a area util e recusada com sugestao`() {
        val grande = config().copy(labelWidthMm = 300f, labelHeightMm = 30f)
        val resultado = engine.layout(grande, LabelTemplates.MINIATURA, listOf(item(1)))

        val recusa = resultado as LabelLayoutOutcome.Rejected
        assertThat(recusa.errors).contains(LabelLayoutError.LABEL_WIDER_THAN_CONTENT)
        assertThat(recusa.suggestion).isNotNull()
        assertThat(recusa.suggestion!!.widthMm).isWithin(0.01f).of(200f)
    }

    @Test
    public fun `margens que nao deixam espaco para uma etiqueta sao recusadas`() {
        val resultado = engine.layout(config(marginMm = 105f), LabelTemplates.MINIATURA, listOf(item(1)))

        val recusa = resultado as LabelLayoutOutcome.Rejected
        assertThat(recusa.errors).contains(LabelLayoutError.NO_SPACE_FOR_LABEL)
    }

    @Test
    public fun `quantidade por pagina vem do modelo e cabe na area util`() {
        val miniatura = engine.perPage(config(), LabelTemplates.MINIATURA)
        val caixa = engine.perPage(config(), LabelTemplates.CAIXA)
        val estante = engine.perPage(config(), LabelTemplates.ESTANTE)

        assertThat(miniatura).isEqualTo(24)
        assertThat(caixa).isEqualTo(12)
        assertThat(estante).isEqualTo(6)
    }

    @Test
    public fun `paisagem usa 297 por 210 e cabem mais colunas`() {
        val retrato = engine.perPage(config(), LabelTemplates.MINIATURA)
        val paisagem = engine.perPage(config().copy(orientation = LabelOrientation.LANDSCAPE), LabelTemplates.MINIATURA)

        assertThat(paisagem).isAtLeast(retrato)
    }

    @Test
    public fun `lote acima de mil etiquetas e recusado`() {
        val resultado = engine.layout(config(), LabelTemplates.MINIATURA, (1..11).map { item(it, copies = 100) })

        val recusa = resultado as LabelLayoutOutcome.Rejected
        assertThat(recusa.errors).contains(LabelLayoutError.TOO_MANY_LABELS)
    }
}
