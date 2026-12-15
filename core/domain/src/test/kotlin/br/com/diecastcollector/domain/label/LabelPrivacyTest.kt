package br.com.diecastcollector.domain.label

import com.google.common.truth.Truth.assertThat
import org.junit.Test

/**
 * Privacidade do texto impresso (T059, NFR-4009, RN-09, data-model.md §4.1).
 *
 * Em todos os modelos, o texto dos blocos e o conteúdo do QR só trazem campos do registo.
 * Valor, preço, observação, nome de pessoa, loja, telefone, endereço, e-mail e caminho de
 * arquivo ficam de fora.
 */
public class LabelPrivacyTest {

    private val encoder = QrEncoder { _, _ ->
        QrMatrix(29, BooleanArray(29 * 29) { it % 2 == 0 })
    }
    private val engine = LabelLayoutEngine(encoder)

    private val proibidos: List<String> = listOf(
        "R$",
        "R$ 1.234,56",
        "1234,56",
        "observação secreta",
        "João da Silva",
        "Colecionador Exemplo",
        "Loja do Bairro",
        "(11) 98765-4321",
        "Rua das Flores, 100",
        "joao@exemplo.com",
        "content://media/external/images/1",
        "/storage/emulated/0/DCIM/foto.jpg",
    )

    private val item = LabelItem(
        type = LabelType.EXEMPLAR,
        entityId = "b2a1c3d4-5e6f-4a7b-8c9d-0e1f2a3b4c5d",
        code = "HW-000123",
        name = "Porsche 911 Carrera",
        manufacturer = "Bburago",
        series = "Race",
        path = "Estante A / Caixa 3",
        itemCount = 12,
        countedAt = "14/12/2026",
        locationTypeName = "CAIXA",
    )

    @Test
    public fun `nenhum texto impresso traz dados proibidos em nenhum modelo`() {
        LabelTemplates.all.forEach { template ->
            val config = LabelTemplates.configFor(template).copy(labelWidthMm = 200f, labelHeightMm = 60f)
            val pagina = (engine.layout(config, template, listOf(item)) as LabelLayoutOutcome.Ready)
                .pages.single()
            val etiqueta = pagina.labels.single()
            val textos = buildList {
                addAll(etiqueta.lines.map { it.text })
                etiqueta.code?.let { add(it.text) }
            }

            textos.forEach { texto ->
                proibidos.forEach { proibido ->
                    assertThat(texto).doesNotContain(proibido)
                }
            }
            assertThat(textos).containsAtLeast("Porsche 911 Carrera", "HW-000123")
        }
    }

    @Test
    public fun `payload do QR nao contem texto livre nem dados proibidos`() {
        LabelTemplates.all.forEach { template ->
            val payload = engine.payloadFor(item)
            val parse = LabelPayloadCodec.parse(payload)

            assertThat(payload).isEqualTo("DCC1:EX:${item.entityId}")
            assertThat(parse).isInstanceOf(LabelParseResult.Success::class.java)
            proibidos.forEach { proibido -> assertThat(payload).doesNotContain(proibido) }
            assertThat(payload).doesNotContain(item.name)
            assertThat(payload).doesNotContain(item.manufacturer!!)
            assertThat(payload).doesNotContain(item.path!!)
        }
    }
}
