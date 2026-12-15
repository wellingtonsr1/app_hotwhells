package br.com.diecastcollector.domain.label

import com.google.common.truth.Truth.assertThat
import org.junit.Test

/**
 * Limites de caracteres por campo (T057, FR-4024, FR-4031, data-model.md §2.5).
 *
 * Os limites são de exibição: o valor guardado não muda, o texto cortado cabe no campo em
 * todos os modelos e o código nunca é truncado.
 */
public class LabelFieldLimitsTest {

    private val encoder = QrEncoder { _, _ ->
        QrMatrix(29, BooleanArray(29 * 29) { it % 2 == 0 })
    }
    private val engine = LabelLayoutEngine(encoder)

    private val esperado: Map<LabelField, Int> = mapOf(
        LabelField.NAME to 28,
        LabelField.MANUFACTURER to 22,
        LabelField.SERIES to 20,
        LabelField.PATH to 30,
        LabelField.ITEM_COUNT to 12,
        LabelField.TYPE to 14,
    )

    private val itemLongo = LabelItem(
        type = LabelType.EXEMPLAR,
        entityId = "b2a1c3d4-5e6f-4a7b-8c9d-0e1f2a3b4c5d",
        code = "HW-000123-CODIGO-MUITO-LONGO-QUE-NAO-ENCOLHE",
        name = "Porsche 911 Carrera S Convertible Coleção Especial",
        manufacturer = "Fabricante Com Nome Muito Comprido Demais",
        series = "Série Limitada de Coleção Especial",
        path = "Estante Principal / Prateleira Superior / Caixa de Vidro 3",
        itemCount = 12,
        countedAt = "14/12/2026 12:30",
        locationTypeName = "PRATELEIRA_SUPERIOR",
    )

    private fun etiqueta(template: LabelTemplate): PlacedLabel {
        val config = LabelTemplates.configFor(template).copy(labelWidthMm = 200f, labelHeightMm = 60f)
        val pages = (engine.layout(config, template, listOf(itemLongo)) as LabelLayoutOutcome.Ready).pages
        return pages.single().labels.single()
    }

    @Test
    public fun `limites de exibicao coincidem com o data model`() {
        LabelTemplates.all.forEach { template ->
            esperado.forEach { (campo, limite) ->
                if (campo in template.fields) {
                    assertThat(template.limitFor(campo)).isEqualTo(limite)
                }
            }
            assertThat(template.limitFor(LabelField.CODE)).isEqualTo(Int.MAX_VALUE)
        }
    }

    @Test
    public fun `texto cortado cabe no campo em todos os modelos`() {
        LabelTemplates.all.forEach { template ->
            val etiqueta = etiqueta(template)
            val blocos = etiqueta.lines + listOfNotNull(etiqueta.code)
            blocos.forEach { bloco ->
                assertThat(bloco.text.length).isAtMost(bloco.maxChars)
            }
        }
    }

    @Test
    public fun `codigo nunca e truncado mesmo acima do limite do nome`() {
        val etiqueta = etiqueta(LabelTemplates.MINIATURA)

        assertThat(etiqueta.code!!.text).isEqualTo(itemLongo.code)
        assertThat(etiqueta.code!!.text.length).isGreaterThan(28)
        assertThat(etiqueta.truncations).doesNotContain(LabelField.CODE)
        assertThat(etiqueta.truncations).containsAtLeast(LabelField.NAME, LabelField.MANUFACTURER, LabelField.SERIES)
    }
}
