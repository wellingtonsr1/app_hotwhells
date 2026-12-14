package br.com.diecastcollector.domain.label

import com.google.common.truth.Truth.assertThat
import java.util.UUID
import org.junit.Test

/**
 * Código legível da localização (T006, FR-4003, RN-11, data-model.md §2.1).
 *
 * O código é derivado do UUID: não há contador nem coluna, e o mesmo UUID tem de dar o mesmo
 * código em qualquer aparelho e em qualquer execução. O alfabeto exclui `0/O` e `1/I/L` para
 * a digitação de uma etiqueta danificada não trocar caracteres.
 */
public class LabelCodeTest {

    private val locationId = "0b5d9e10-42c7-4f3a-8e61-7a2c4d8f0b19"

    @Test
    public fun `codigo tem prefixo L e dois grupos de quatro`() {
        val codigo = LabelCode.encode(locationId)

        assertThat(codigo).hasLength(11)
        assertThat(codigo).startsWith("L-")
        assertThat(codigo.substring(2, 6)).matches("[0-9A-HJKMNP-TV-Z]{4}")
        assertThat(codigo.substring(7)).matches("[0-9A-HJKMNP-TV-Z]{4}")
    }

    @Test
    public fun `codigo e estavel entre execucoes`() {
        assertThat(LabelCode.encode(locationId)).isEqualTo(LabelCode.encode(locationId))
        assertThat(LabelCode.encode(locationId)).isEqualTo("L-" + LabelCode.encode(locationId).substring(2))
    }

    @Test
    public fun `codigo nao usa caracteres ambiguos`() {
        val codigos = (1..500).map { LabelCode.encode(UUID.nameUUIDFromBytes("local-$it".toByteArray()).toString()) }

        codigos.forEach { codigo ->
            assertThat(codigo.substring(2)).doesNotContain("I")
            assertThat(codigo.substring(2)).doesNotContain("L")
            assertThat(codigo.substring(2)).doesNotContain("O")
            assertThat(codigo.substring(2)).doesNotContain("U")
        }
    }

    @Test
    public fun `ids diferentes geram codigos diferentes em mil localizacoes`() {
        val codigos = (1..1_000).map { LabelCode.encode(UUID.nameUUIDFromBytes("caixa-$it".toByteArray()).toString()) }

        assertThat(codigos.toSet()).hasSize(codigos.size)
    }

    @Test
    public fun `normaliza digitacao com minusculas espacos e letras trocadas`() {
        val esperado = LabelCode.encode(locationId)

        assertThat(LabelCode.normalize(esperado.lowercase())).isEqualTo(esperado)
        assertThat(LabelCode.normalize(" ${esperado.substring(0, 6)} ${esperado.substring(7)} ")).isEqualTo(esperado)
        assertThat(LabelCode.normalize(esperado.replace('0', 'O'))).isEqualTo(esperado)
        assertThat(LabelCode.normalize(esperado.replace('1', 'I'))).isEqualTo(esperado)
    }

    @Test
    public fun `recusa codigo com tamanho ou caractere invalido`() {
        assertThat(LabelCode.normalize("L-AAAA")).isNull()
        assertThat(LabelCode.normalize("L-7K3M-9QX2-EXTRA")).isNull()
        assertThat(LabelCode.normalize("L-7K3M-9QXU")).isNull()
        assertThat(LabelCode.normalize("HW-000123")).isNull()
        assertThat(LabelCode.normalize("")).isNull()
    }

    @Test
    public fun `decodifica o codigo de volta para o mesmo UUID`() {
        val codigo = LabelCode.encode(locationId)

        assertThat(LabelCode.matchesCode(codigo, locationId)).isTrue()
        assertThat(LabelCode.matchesCode(codigo, "00000000-0000-0000-0000-000000000000")).isFalse()
    }
}
