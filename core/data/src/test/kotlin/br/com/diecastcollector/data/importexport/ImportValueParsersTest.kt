package br.com.diecastcollector.data.importexport

import com.google.common.truth.Truth.assertThat
import org.junit.Test

/** Conversões compartilhadas entre pré-visualização e aplicação (T604/T605). */
class ImportValueParsersTest {

    @Test
    fun `aceita data ISO e formato brasileiro`() {
        assertThat(ImportValueParsers.parseDate("2024-05-18")?.toString()).isEqualTo("2024-05-18")
        assertThat(ImportValueParsers.parseDate("18/05/2024")?.toString()).isEqualTo("2024-05-18")
        assertThat(ImportValueParsers.parseDate(" 2024-05-18 ")?.toString()).isEqualTo("2024-05-18")
    }

    @Test
    fun `recusa data invalida ou vazia`() {
        assertThat(ImportValueParsers.parseDate("31/02/2024")).isNull()
        assertThat(ImportValueParsers.parseDate("2024-13-01")).isNull()
        assertThat(ImportValueParsers.parseDate("")).isNull()
        assertThat(ImportValueParsers.parseDate("ontem")).isNull()
    }

    @Test
    fun `converte dinheiro para centavos com virgula ou ponto`() {
        assertThat(ImportValueParsers.toCents("19,90")).isEqualTo(1990)
        assertThat(ImportValueParsers.toCents("19.90")).isEqualTo(1990)
        assertThat(ImportValueParsers.toCents("8")).isEqualTo(800)
        assertThat(ImportValueParsers.toCents("0,05")).isEqualTo(5)
    }

    @Test
    fun `arredonda meio para cima na segunda casa`() {
        assertThat(ImportValueParsers.toCents("19,995")).isEqualTo(2000)
        assertThat(ImportValueParsers.toCents("19,994")).isEqualTo(1999)
    }

    @Test
    fun `negativo e texto invalido voltam para o chamador decidir`() {
        assertThat(ImportValueParsers.toCents("-5,00")).isEqualTo(-500)
        assertThat(ImportValueParsers.toCents("abc")).isNull()
        assertThat(ImportValueParsers.toCents("")).isNull()
    }

    @Test
    fun `cores secundarias descartam vazio e repeticao`() {
        assertThat(
            ImportValueParsers.splitSecondaryColors(" branco; vermelho ; branco;"),
        ).containsExactly("branco", "vermelho").inOrder()
        assertThat(ImportValueParsers.splitSecondaryColors(null)).isEmpty()
        assertThat(ImportValueParsers.splitSecondaryColors("  ")).isEmpty()
    }

    @Test
    fun `hierarquia preserva nivel vazio para a validacao recusar`() {
        assertThat(ImportValueParsers.splitHierarchy("Armário A > Estante 2 > Caixa 12"))
            .containsExactly("Armário A", "Estante 2", "Caixa 12").inOrder()
        assertThat(ImportValueParsers.splitHierarchy("A >  > B")).containsExactly("A", "", "B")
        assertThat(ImportValueParsers.splitHierarchy(null)).isEmpty()
    }
}
