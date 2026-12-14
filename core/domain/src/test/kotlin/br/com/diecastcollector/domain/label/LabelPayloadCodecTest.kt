package br.com.diecastcollector.domain.label

import com.google.common.truth.Truth.assertThat
import org.junit.Test

/**
 * Formato do payload do QR (T005, FR-4006–FR-4008, contract/label-format.md §1 e §3).
 *
 * O QR guarda só identidade: versão, tipo e UUID. Qualquer texto fora disso é recusado antes
 * de tocar no banco, e cada recusa tem um erro próprio — a tela mostra mensagem diferente
 * para "não é do app" e para "versão mais nova".
 */
public class LabelPayloadCodecTest {

    private val exemplarId = "6f1c2c3a-8b7d-4a1e-9f20-3d5b7c9e1a44"
    private val locationId = "0b5d9e10-42c7-4f3a-8e61-7a2c4d8f0b19"

    @Test
    public fun `formata payload de exemplar e de localizacao`() {
        assertThat(LabelPayloadCodec.format(LabelType.EXEMPLAR, exemplarId))
            .isEqualTo("DCC1:EX:$exemplarId")
        assertThat(LabelPayloadCodec.format(LabelType.LOCATION, locationId))
            .isEqualTo("DCC1:LC:$locationId")
    }

    @Test
    public fun `le payload valido dos dois tipos`() {
        val exemplar = LabelPayloadCodec.parse("DCC1:EX:$exemplarId")
        assertThat(exemplar).isInstanceOf(LabelParseResult.Success::class.java)
        assertThat((exemplar as LabelParseResult.Success).payload)
            .isEqualTo(LabelPayload(LabelType.EXEMPLAR, exemplarId))

        val location = LabelPayloadCodec.parse("DCC1:LC:$locationId")
        assertThat((location as LabelParseResult.Success).payload)
            .isEqualTo(LabelPayload(LabelType.LOCATION, locationId))
    }

    @Test
    public fun `aceita maiusculas no uuid e devolve minusculas`() {
        val resultado = LabelPayloadCodec.parse("DCC1:EX:6F1C2C3A-8B7D-4A1E-9F20-3D5B7C9E1A44")

        assertThat((resultado as LabelParseResult.Success).payload.entityId).isEqualTo(exemplarId)
        assertThat(LabelPayloadCodec.format(LabelType.EXEMPLAR, exemplarId.uppercase()))
            .isEqualTo("DCC1:EX:$exemplarId")
    }

    @Test
    public fun `ignora espacos e quebra de linha ao redor`() {
        val resultado = LabelPayloadCodec.parse("  DCC1:EX:$exemplarId\n")

        assertThat((resultado as LabelParseResult.Success).payload.entityId).isEqualTo(exemplarId)
    }

    @Test
    public fun `recusa versao desconhecida sem abrir registro`() {
        assertThat(LabelPayloadCodec.parse("DCC9:EX:$exemplarId"))
            .isEqualTo(LabelParseResult.Failure(LabelPayloadError.UnsupportedVersion))
        assertThat(LabelPayloadCodec.parse("DCC2:LC:$locationId"))
            .isEqualTo(LabelParseResult.Failure(LabelPayloadError.UnsupportedVersion))
    }

    @Test
    public fun `recusa texto que nao e etiqueta do app`() {
        assertThat(LabelPayloadCodec.parse("https://exemplo.com/produto/123"))
            .isEqualTo(LabelParseResult.Failure(LabelPayloadError.UnknownLabel))
        assertThat(LabelPayloadCodec.parse("HW-000123"))
            .isEqualTo(LabelParseResult.Failure(LabelPayloadError.UnknownLabel))
        assertThat(LabelPayloadCodec.parse(""))
            .isEqualTo(LabelParseResult.Failure(LabelPayloadError.UnknownLabel))
    }

    @Test
    public fun `recusa payload malformado`() {
        val invalidos = listOf(
            "DCC1:XX:$exemplarId",          // tipo inexistente
            "DCC1:EX:nao-e-uuid",           // UUID inválido
            "DCC1:EX:$exemplarId:extra",    // separador a mais
            "DCC1:EX",                      // sem UUID
            "DCC1:EX:6f1c2c3a8b7d4a1e9f203d5b7c9e1a44", // UUID sem hífenes
        )
        invalidos.forEach { texto ->
            assertThat(LabelPayloadCodec.parse(texto))
                .isEqualTo(LabelParseResult.Failure(LabelPayloadError.MalformedPayload))
        }
    }

    @Test
    public fun `nao coloca dado pessoal nem valor no payload`() {
        val payload = LabelPayloadCodec.format(LabelType.EXEMPLAR, exemplarId)

        assertThat(payload).doesNotContain("R$")
        assertThat(payload).doesNotContain(",")
        assertThat(payload.split(":")).hasSize(3)
    }
}
