package br.com.diecastcollector.manualgen

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

/** T1009/T1010: parser da fonte, bloco `help` e invariantes do validador. */
class ParserValidatorTest {

    @get:Rule
    val temp = TemporaryFolder()

    private val chapter = """
        # 9. Formulário de teste

        <!-- help
        tela: catalog/variant/{modelId}
        elementos:
          variant-series: Série
        -->

        > **Tela**: `catalog/variant/{modelId}`

        <figure>
        <img src="capturas/foto.png" alt="Foto do formulário">
        <figcaption>Figura 9.1 — Foto</figcaption>
        </figure>

        ### Finalidade

        Cadastrar a variante.

        ### Elementos da tela

        | Elemento | Tipo | Onde fica | O que faz | Resultado |
        |---|---|---|---|---|
        | **Série** | campo | corpo | série do fabricante | — |

        ### Regras e validações

        - **Série** é opcional.

        ### Exemplos

        Série `Mainline`.

        ### Problemas comuns

        | Sintoma | Causa provável | O que fazer |
        |---|---|---|
        | Série em branco | opcional | preencha se souber |
    """.trimIndent()

    private val capturasDir: File by lazy { temp.newFolder("capturas") }

    private fun capturas(): File = capturasDir

    private fun chaptersOf(markdown: String): List<Chapter> =
        parseChapters(markdown.replace("\r\n", "\n").lines())

    @Test
    fun `le capitulo e bloco help com tela e elementos`() {
        val parsed = chaptersOf(chapter).single()

        assertEquals(9, parsed.number)
        assertEquals("Formulário de teste", parsed.title)
        assertEquals("catalog/variant/{modelId}", parsed.meta?.tela)
        assertEquals("Série", parsed.meta?.elementos?.get("variant-series"))
        assertEquals("tela", parsed.meta?.relation)
        assertEquals("9-formulario-de-teste", parsed.anchor)
    }

    @Test
    fun `secao desconhecida mantem o titulo e o parser preserva figura e tabela`() {
        val markdown = chapter.replace(
            "### Exemplos",
            "### Seção fora do padrão\n\nTexto novo.\n\n### Exemplos",
        )
        val parsed = parseContent(chaptersOf(markdown).single(), capturas())

        assertTrue(parsed.sections.any { it.title == "Seção fora do padrão" })
        val figure = parsed.intro.filterIsInstance<FigureBlock>().single()
        assertEquals("foto.png", figure.path)
        assertEquals("Foto do formulário", figure.alt)
        assertEquals("Figura 9.1 — Foto", figure.caption)
        assertTrue(figure.missing)

        val table = parsed.sections.first { it.id == "elementos" }
            .blocks.filterIsInstance<TableBlock>().single()
        assertEquals(5, table.header.size)
        assertEquals("**Série**", table.rows.single().first())
    }

    @Test
    fun `fonte valida quando cada capitulo tem relacao e a figura tem alt`() {
        val chapters = chaptersOf(chapter)
        val contents = chapters.associate { it.number to parseContent(it, capturas()) }

        Validator(routes = listOf("catalog/variant/{modelId}")).validate(chapters, contents)
    }

    @Test
    fun `capitulo sem bloco help falha`() {
        val markdown = chapter.replace("<!-- help", "<!-- sem-help").replaceFirst("-->", "-->")
        val chapters = chaptersOf(markdown)
        val error = failureOf(chapters)

        assertTrue(error.contains("falta o bloco"))
    }

    @Test
    fun `assunto junto de tela falha`() {
        val chapters = chaptersOf(chapter.replace("tela: catalog/variant/{modelId}", "tela: catalog\nassunto: true"))
        val error = failureOf(chapters)

        assertTrue(error.contains("assunto: true não convive"))
    }

    @Test
    fun `rota repetida em dois capitulos falha`() {
        val segundo = chapter.replace("# 9. Formulário de teste", "# 10. Outro capítulo")
        val chapters = chaptersOf("$chapter\n\n$segundo")
        assertEquals(2, chapters.size)
        val error = failureOf(chapters)

        assertTrue(error.contains("já é tela do capítulo"))
    }

    @Test
    fun `figura sem alt falha`() {
        val chapters = chaptersOf(chapter.replace(" alt=\"Foto do formulário\"", " alt=\"\""))
        val error = failureOf(chapters)

        assertTrue(error.contains("sem texto alternativo"))
    }

    @Test
    fun `elemento com rotulo inexistente na tabela falha`() {
        val chapters = chaptersOf(chapter.replace("variant-series: Série", "variant-series: Cor"))
        val error = failureOf(chapters)

        assertTrue(error.contains("não existe na tabela"))
    }

    @Test
    fun `secao vazia falha`() {
        val chapters = chaptersOf(chapter.replace("### Regras e validações\n\n- **Série** é opcional.", "### Regras e validações"))
        val error = failureOf(chapters)

        assertTrue(error.contains("está vazia"))
    }

    @Test
    fun `link interno que nao resolve falha`() {
        val chapters = chaptersOf("$chapter\n\nVeja [outro](#capitulo-inexistente).")
        val error = failureOf(chapters)

        assertTrue(error.contains("não resolve"))
    }

    @Test
    fun `rota declarada que nao existe no host falha quando a lista e passada`() {
        val chapters = chaptersOf(chapter)
        val contents = chapters.associate { it.number to parseContent(it, capturas()) }

        val error = runCatching {
            Validator(routes = listOf("dashboard")).validate(chapters, contents)
        }.exceptionOrNull() as? ManualgenException

        assertNotNull(error)
        assertTrue(error!!.message!!.contains("não existe no host"))
    }

    @Test
    fun `campo desconhecido no bloco help falha com a linha`() {
        val error = runCatching {
            chaptersOf(chapter.replace("tela: catalog/variant/{modelId}", "rota: catalog"))
        }.exceptionOrNull() as? ManualgenException

        assertNotNull("esperava erro de marcação", error)
        assertTrue(error!!.message!!.contains("campo desconhecido"))
        assertTrue(error.message!!.contains("linha"))
    }

    private fun failureOf(chapters: List<Chapter>): String {
        val contents = chapters.associate { it.number to parseContent(it, capturas()) }
        val error = runCatching {
            Validator(routes = null).validate(chapters, contents)
        }.exceptionOrNull() as? ManualgenException
        assertNotNull("esperava falha de validação", error)
        return error!!.message!!
    }
}
