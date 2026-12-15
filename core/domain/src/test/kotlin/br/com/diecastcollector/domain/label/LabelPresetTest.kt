package br.com.diecastcollector.domain.label

import com.google.common.truth.Truth.assertThat
import org.junit.Test

/**
 * Codificação do contexto de abertura da geração (T044–T046, FR-4047).
 *
 * Cada ponto de entrada entrega o que o usuário está a ver: um exemplar, uma localização ou
 * os itens de uma variante. O formato tem de sobreviver à rota (texto), não pode crescer
 * com ids repetidos e não pode confundir um tipo com o outro.
 */
public class LabelPresetTest {

    private val exemplar1: String = "11111111-aaaa-4aaa-8aaa-111111111111"
    private val exemplar2: String = "22222222-bbbb-4bbb-8bbb-222222222222"
    private val local: String = "33333333-cccc-4ccc-8ccc-333333333333"

    @Test
    public fun exemplarViraPresetDeExemplar() {
        assertThat(LabelPreset.forExemplar(exemplar1)).isEqualTo("EX:$exemplar1")
    }

    @Test
    public fun localizacaoViraPresetDeLocalizacao() {
        assertThat(LabelPreset.forLocation(local)).isEqualTo("LC:$local")
    }

    @Test
    public fun listaCodificaNaOrdemRecebida() {
        val preset = LabelPreset.encode(
            listOf(LabelPreset.forExemplar(exemplar1), LabelPreset.forLocation(local)),
        )

        assertThat(preset).isEqualTo("EX:$exemplar1,LC:$local")
    }

    @Test
    public fun idsVoltamSemRepetir() {
        val preset = LabelPreset.encode(
            listOf(
                LabelPreset.forExemplar(exemplar1),
                LabelPreset.forExemplar(exemplar1),
                LabelPreset.forExemplar(exemplar2),
            ),
        )

        assertThat(LabelPreset.idsOf(preset)).containsExactly(exemplar1, exemplar2).inOrder()
    }

    @Test
    public fun tipoVoltaSeparadoDoId() {
        val preset = LabelPreset.forLocation(local)

        assertThat(LabelPreset.typeOf(preset)).isEqualTo(LabelPreset.Type.LOCATION)
        assertThat(LabelPreset.idsOf(preset)).containsExactly(local)
    }

    @Test
    public fun presetDeItensDALocalizacaoUsaLI() {
        assertThat(LabelPreset.forLocationItems("loc-1")).isEqualTo("LI:loc-1")
        assertThat(LabelPreset.typeOf("LI:loc-1")).isEqualTo(LabelPreset.Type.LOCATION_ITEMS)
        assertThat(LabelPreset.idsOf("LI:loc-1")).containsExactly("loc-1")
    }

    @Test
    public fun presetVazioNaoProduzId() {
        assertThat(LabelPreset.encode(emptyList())).isEmpty()
        assertThat(LabelPreset.idsOf("")).isEmpty()
    }

    @Test
    public fun entradaEstranhaNaoProduzId() {
        // Dado vindo de fora do app: sem `tipo:id` não há seleção, e nada quebra.
        assertThat(LabelPreset.idsOf("lixo,sem-dois-pontos,EX:")).isEmpty()
    }
}
