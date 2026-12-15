package br.com.diecastcollector.domain.label

import com.google.common.truth.Truth.assertThat
import com.google.common.truth.Truth.assertWithMessage
import org.junit.Test

/**
 * Casos-limite de exibição (T060, data-model.md §4).
 *
 * Exemplar sem localização não mostra linha de localização (nem vazia, nem com traço).
 * Localização raiz mostra o caminho igual ao próprio nome, sem separador à esquerda.
 */
public class LabelEdgeCasesTest {

    private val encoder = QrEncoder { _, _ ->
        QrMatrix(29, BooleanArray(29 * 29) { it % 2 == 0 })
    }
    private val engine = LabelLayoutEngine(encoder)

    private val semLocalizacao = LabelItem(
        type = LabelType.EXEMPLAR,
        entityId = "b2a1c3d4-5e6f-4a7b-8c9d-0e1f2a3b4c5d",
        code = "HW-000123",
        name = "Porsche 911 Carrera",
        manufacturer = "Bburago",
        series = "Race",
        path = null,
    )

    private val raiz = LabelItem(
        type = LabelType.LOCATION,
        entityId = "0b5d9e10-42c7-4f3a-8e61-7a2c4d8f0b19",
        code = LabelCode.encode("0b5d9e10-42c7-4f3a-8e61-7a2c4d8f0b19"),
        name = "Estante A",
        path = "Estante A",
        itemCount = 2,
        locationTypeName = "SHELF",
    )

    private fun etiqueta(template: LabelTemplate, item: LabelItem): PlacedLabel {
        val config = LabelTemplates.configFor(template).copy(labelWidthMm = 200f, labelHeightMm = 60f)
        return (engine.layout(config, template, listOf(item)) as LabelLayoutOutcome.Ready)
            .pages.single().labels.single()
    }

    @Test
    public fun `exemplar sem localizacao nao mostra linha de localizacao`() {
        LabelTemplates.all.forEach { template ->
            val etiqueta = etiqueta(template, semLocalizacao)
            val textos = etiqueta.lines.map { it.text }

            assertWithMessage("modelo ${template.id}")
                .that(etiqueta.lines.none { bloco -> bloco.text.isBlank() || bloco.text == "-" || bloco.text == "—" })
                .isTrue()
            assertWithMessage("modelo ${template.id}")
                .that(textos.none { it.contains("Estante") || it.contains("Caixa") })
                .isTrue()
            assertThat(textos).contains("Porsche 911 Carrera")
        }
    }

    @Test
    public fun `localizacao raiz mostra caminho igual ao proprio nome sem separador`() {
        val etiqueta = etiqueta(LabelTemplates.ESTANTE, raiz)
        val textos = etiqueta.lines.map { it.text }

        assertThat(textos).contains("Estante A")
        assertThat(textos.none { it.startsWith("/") || it.startsWith(" /") || it.contains(" / ") }).isTrue()
    }
}
