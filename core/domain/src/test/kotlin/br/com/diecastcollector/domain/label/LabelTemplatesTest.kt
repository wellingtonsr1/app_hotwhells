package br.com.diecastcollector.domain.label

import com.google.common.truth.Truth.assertThat
import org.junit.Test

/**
 * Modelos predefinidos e composição da folha (T016, FR-4019, FR-4020, T03, T04, T05, T20).
 *
 * Cada modelo liga os campos que precisa: o QR e o código estão sempre presentes, e o texto
 * traz só dados do registo (RN-09).
 */
public class LabelTemplatesTest {

    private val encoder = QrEncoder { _, _ ->
        val lado = 37
        QrMatrix(lado, BooleanArray(lado * lado) { indice -> indice % 3 == 0 })
    }
    private val engine = LabelLayoutEngine(encoder)

    private val exemplar = LabelItem(
        type = LabelType.EXEMPLAR,
        entityId = "b2a1c3d4-5e6f-4a7b-8c9d-0e1f2a3b4c5d",
        code = "HW-000123",
        name = "Porsche 911 Carrera",
        manufacturer = "Bburago",
        series = "Race",
    )

    private val caixa = LabelItem(
        type = LabelType.LOCATION,
        entityId = "0b5d9e10-42c7-4f3a-8e61-7a2c4d8f0b19",
        code = LabelCode.encode("0b5d9e10-42c7-4f3a-8e61-7a2c4d8f0b19"),
        name = "Caixa 3",
        path = "Estante A / Caixa 3",
        itemCount = 12,
        countedAt = "14/12/2026",
        locationTypeName = "CAIXA",
    )

    private fun primeiraPagina(template: LabelTemplate, item: LabelItem): LabelPage =
        (engine.layout(LabelTemplates.configFor(template), template, listOf(item)) as LabelLayoutOutcome.Ready)
            .pages
            .first()

    @Test
    public fun `existem tres modelos com as dimensoes e a quantidade por pagina do data model`() {
        assertThat(LabelTemplates.all).hasSize(3)

        assertThat(LabelTemplates.MINIATURA.widthMm).isWithin(0.01f).of(50f)
        assertThat(LabelTemplates.MINIATURA.heightMm).isWithin(0.01f).of(30f)
        assertThat(LabelTemplates.MINIATURA.maxPerPage).isEqualTo(24)

        assertThat(LabelTemplates.CAIXA.widthMm).isWithin(0.01f).of(70f)
        assertThat(LabelTemplates.CAIXA.heightMm).isWithin(0.01f).of(40f)
        assertThat(LabelTemplates.CAIXA.maxPerPage).isEqualTo(12)

        assertThat(LabelTemplates.ESTANTE.widthMm).isWithin(0.01f).of(90f)
        assertThat(LabelTemplates.ESTANTE.heightMm).isWithin(0.01f).of(50f)
        assertThat(LabelTemplates.ESTANTE.maxPerPage).isEqualTo(6)

        assertThat(LabelTemplates.all.map { it.id }).containsExactly("miniatura", "caixa", "estante")
    }

    @Test
    public fun `modelo miniatura traz QR codigo nome fabricante e serie`() {
        val etiqueta = primeiraPagina(LabelTemplates.MINIATURA, exemplar).labels.single()

        assertThat(LabelTemplates.MINIATURA.fields).containsExactly(
            LabelField.QR,
            LabelField.CODE,
            LabelField.NAME,
            LabelField.MANUFACTURER,
            LabelField.SERIES,
        )
        assertThat(etiqueta.qr).isNotNull()
        assertThat(etiqueta.code!!.text).isEqualTo("HW-000123")
        assertThat(etiqueta.lines.map { it.text }).containsAtLeast("Porsche 911 Carrera", "Bburago", "Race")
    }

    @Test
    public fun `modelo caixa traz caminho e contagem com data`() {
        val pagina = primeiraPagina(LabelTemplates.CAIXA, caixa)
        val etiqueta = pagina.labels.single()

        assertThat(LabelTemplates.CAIXA.fields).containsExactly(
            LabelField.QR,
            LabelField.CODE,
            LabelField.NAME,
            LabelField.PATH,
            LabelField.ITEM_COUNT,
        )
        assertThat(etiqueta.code!!.text).isEqualTo(LabelCode.encode(caixa.entityId))
        assertThat(etiqueta.lines.map { it.text }).contains("12 itens")
        assertThat(etiqueta.lines.map { it.text }).contains("14/12/2026")
        assertThat(etiqueta.lines.map { it.text }).contains(caixa.path)
    }

    @Test
    public fun `modelo estante traz tipo e caminho`() {
        val etiqueta = primeiraPagina(LabelTemplates.ESTANTE, caixa).labels.single()

        assertThat(LabelTemplates.ESTANTE.fields).containsExactly(
            LabelField.QR,
            LabelField.CODE,
            LabelField.NAME,
            LabelField.TYPE,
            LabelField.PATH,
        )
        assertThat(etiqueta.lines.map { it.text }).contains("CAIXA")
        assertThat(etiqueta.lines.map { it.text }).contains(caixa.path)
        assertThat(etiqueta.lines.map { it.text }).doesNotContain("12 itens")
    }

    @Test
    public fun `QR carrega so a identidade do registo`() {
        val etiqueta = primeiraPagina(LabelTemplates.MINIATURA, exemplar).labels.single()
        val payload = LabelPayloadCodec.parse(engine.payloadFor(exemplar))

        assertThat(engine.payloadFor(exemplar)).isEqualTo("DCC1:EX:${exemplar.entityId}")
        assertThat(payload).isInstanceOf(LabelParseResult.Success::class.java)
        assertThat(etiqueta.qr!!.matrix.size).isEqualTo(37)
    }

    @Test
    public fun `configuracao predefinida usa margem de cinco milimetros e mostra QR e codigo`() {
        val config = LabelTemplates.configFor(LabelTemplates.CAIXA)

        assertThat(config.templateId).isEqualTo("caixa")
        assertThat(config.marginMm).isWithin(0.01f).of(5f)
        assertThat(config.showQr).isTrue()
        assertThat(config.showCode).isTrue()
        assertThat(config.orientation).isEqualTo(LabelOrientation.PORTRAIT)
        assertThat(config.copies).isEqualTo(1)
    }

    @Test
    public fun `cada pagina tem no maximo a quantidade do modelo`() {
        val itens = (1..20).map { exemplar.copy(entityId = "00000000-0000-4000-8000-%012d".format(it)) }

        val paginas = (engine.layout(LabelTemplates.configFor(LabelTemplates.ESTANTE), LabelTemplates.ESTANTE, itens)
            as LabelLayoutOutcome.Ready).pages

        assertThat(paginas).hasSize(4)
        assertThat(paginas.dropLast(1).flatMap { it.labels }).hasSize(18)
        assertThat(paginas.last().labels).hasSize(2)
    }

    @Test
    public fun `modelo inicial da localizacao depende do tipo`() {
        assertThat(LabelTemplates.forLocationType("CRATE")).isEqualTo(LabelTemplates.CAIXA)
        assertThat(LabelTemplates.forLocationType("SHELF")).isEqualTo(LabelTemplates.ESTANTE)
        assertThat(LabelTemplates.forLocationType("RACK")).isEqualTo(LabelTemplates.ESTANTE)
        assertThat(LabelTemplates.forLocationType(null)).isEqualTo(LabelTemplates.CAIXA)
    }
}
