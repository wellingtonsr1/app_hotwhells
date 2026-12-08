package br.com.diecastcollector.data.search

import com.google.common.truth.Truth.assertThat
import org.junit.Test

/**
 * Contrato da preparação do termo (spec 019, FR-1901–FR-1906).
 *
 * O índice FTS já separa `F-150` em `f` e `150`; a consulta precisa falar a mesma língua.
 */
class SearchQueryTest {

    @Test
    fun separadoresViramTermosIndependentesComPrefixo() {
        assertThat(buildSearchMatch("F-150")).isEqualTo("F* 150*")
        assertThat(buildSearchMatch("f-150")).isEqualTo("f* 150*")
        assertThat(buildSearchMatch("GT-R")).isEqualTo("GT* R*")
        assertThat(buildSearchMatch("1:64")).isEqualTo("1* 64*")
        assertThat(buildSearchMatch("F-150 XLT 1:64")).isEqualTo("F* 150* XLT* 1* 64*")
    }

    @Test
    fun separadoresRepetidosEEspacosSaoIgnorados() {
        assertThat(buildSearchMatch("F--150")).isEqualTo("F* 150*")
        assertThat(buildSearchMatch("  GT-R  ")).isEqualTo("GT* R*")
        assertThat(buildSearchMatch("Skyline   R34")).isEqualTo("Skyline* R34*")
    }

    @Test
    fun caixaEAcentoNaoSaoAlteradosNaPreparacao() {
        // A normalização de acento/caixa continua sendo a do índice, não deste passo.
        assertThat(buildSearchMatch("Série")).isEqualTo("Série*")
        assertThat(buildSearchMatch("SKYLINE")).isEqualTo("SKYLINE*")
    }

    @Test
    fun termoSemSeparadorContinuaUmUnicoPrefixo() {
        // Limitação declarada (SC-1908): F150 não passa a casar f + 150 nesta etapa.
        assertThat(buildSearchMatch("F150")).isEqualTo("F150*")
        assertThat(buildSearchMatch("GTR")).isEqualTo("GTR*")
    }

    @Test
    fun termoSemSequenciaAlfanumericaDevolveNulo() {
        assertThat(buildSearchMatch("---")).isNull()
        assertThat(buildSearchMatch("::")).isNull()
        assertThat(buildSearchMatch("   ")).isNull()
        assertThat(buildSearchMatch("")).isNull()
    }

    @Test
    fun caracteresDeOperadorNaoEntramNaConsulta() {
        assertThat(buildSearchMatch("\"F-150\"")).isEqualTo("F* 150*")
        assertThat(buildSearchMatch("(GT-R)")).isEqualTo("GT* R*")
        assertThat(buildSearchMatch("1:64*")).isEqualTo("1* 64*")
    }
}
