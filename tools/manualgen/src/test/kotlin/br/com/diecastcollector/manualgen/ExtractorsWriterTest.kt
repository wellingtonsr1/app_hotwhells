package br.com.diecastcollector.manualgen

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

/** T1011–T1013: ajuda rápida, FAQ, índice normalizado e pacote reprodutível. */
class ExtractorsWriterTest {

    @get:Rule
    val temp = TemporaryFolder()

    private val markdown = """
        # 9. Formulário de teste

        <!-- help
        tela: catalog/variant/{modelId}
        elementos:
          variant-series: Série
          variant-year: Ano
        -->

        <figure>
        <img src="capturas/foto.png" alt="Foto do formulário">
        <figcaption>Figura 9.1 — Foto</figcaption>
        </figure>

        ### Elementos da tela

        | Elemento | Tipo | Onde fica | O que faz | Resultado |
        |---|---|---|---|---|
        | **Série** | campo | corpo | série do fabricante | — |
        | **Ano** | campo numérico | corpo | ano de lançamento | — |

        ### Regras e validações

        - **Série** é opcional; **Ano** aceita quatro dígitos.

        ### Exemplos

        Série `Mainline 2023`.

        ### Mensagens e situações especiais

        | Mensagem | Quando aparece | O que fazer |
        |---|---|---|
        | «Série em branco» | campo não preenchido | preencha se souber |

        ### Problemas comuns

        | Sintoma | Causa provável | O que fazer |
        |---|---|---|
        | Botão fora da tela | formulário rolável | role até o fim |
    """.trimIndent()

    /** Pasta de capturas com uma figura PNG mínima (cabeçalho com 4×3). */
    private val capturasDir: File by lazy {
        val dir = temp.newFolder("capturas")
        val bytes = ByteArray(33)
        bytes[0] = 0x89.toByte()
        bytes[1] = 'P'.code.toByte()
        bytes[2] = 'N'.code.toByte()
        bytes[3] = 'G'.code.toByte()
        bytes[19] = 4
        bytes[23] = 3
        File(dir, "foto.png").writeBytes(bytes)
        dir
    }

    private fun capturas(): File = capturasDir

    private fun topicOf(source: String): Topic {
        val lines = source.replace("\r\n", "\n").lines()
        val chapter = parseChapters(lines).single()
        val content = parseContent(chapter, capturas())
        return Topic(
            id = chapter.id,
            number = chapter.number,
            title = chapter.title,
            anchor = chapter.anchor,
            groupId = "acervo",
            relation = chapter.meta?.relation ?: "assunto",
            screens = listOfNotNull(chapter.meta?.tela),
            covers = chapter.meta?.cobre.orEmpty(),
            subject = chapter.meta?.assunto == true,
            intro = content.intro,
            sections = content.sections,
            elements = ElementExtractor.extract(chapter, content, chapter.id, "acervo"),
            faq = FaqExtractor.extract(chapter, content, chapter.id, "acervo"),
        )
    }

    @Test
    fun `ajuda rapida usa a linha da tabela e so preenche regra e exemplo quando existem`() {
        val elements = topicOf(markdown).elements.associateBy { it.id }

        assertEquals("Série", elements.getValue("variant-series").label)
        assertTrue(elements.getValue("variant-series").text.contains("série do fabricante"))
        assertTrue(elements.getValue("variant-series").rule!!.contains("opcional"))
        assertTrue(elements.getValue("variant-series").example!!.contains("Mainline 2023"))
        assertTrue(elements.getValue("variant-year").rule!!.contains("quatro dígitos"))
    }

    @Test
    fun `sem regra ou exemplo os campos ficam nulos`() {
        val source = markdown
            .replace("### Regras e validações\n\n- **Série** é opcional; **Ano** aceita quatro dígitos.\n\n", "")
            .replace("### Exemplos\n\nSérie `Mainline 2023`.\n\n", "")
        val elements = topicOf(source).elements.associateBy { it.id }

        assertEquals(null, elements.getValue("variant-series").rule)
        assertEquals(null, elements.getValue("variant-series").example)
    }

    @Test
    fun `faq deriva das tabelas de problemas e mensagens com o grupo do capitulo`() {
        val faq = topicOf(markdown).faq

        assertEquals(2, faq.size)
        val problema = faq.first { it.kind == "problema" }
        assertEquals("Botão fora da tela", problema.question)
        assertTrue(problema.answer.contains("role até o fim"))
        assertEquals("acervo", problema.groupId)
        assertEquals("09#problemas#0", problema.blockId)

        val mensagem = faq.first { it.kind == "mensagem" }
        assertEquals("Série em branco", mensagem.question)
        assertEquals("09#mensagens#0", mensagem.blockId)
    }

    @Test
    fun `indice normaliza caixa e acento e marca titulo`() {
        val topic = topicOf(markdown)
        val index = SearchIndexer.build(listOf(topic))

        assertEquals(tokens("FRETE"), tokens("fréte"))
        assertTrue(index.containsKey("serie"))
        assertTrue(index.getValue("elementos").any { it.inTitle })
        assertFalse(index.keys.any { it.length < 2 })
    }

    @Test
    fun `pacote gerado duas vezes tem os mesmos bytes`() {
        val topic = topicOf(markdown)
        val input = PackageInput(
            sourceSha256 = "abc",
            manualVersion = "0.1.0 (versionCode 1)",
            declaredAt = "2026-11-28",
            stamp = Stamp(commit = "10a6931", date = "2026-12-02T00:00:00-03:00", dirty = false),
            appVersionName = "0.1.0",
            appVersionCode = 1,
            topics = listOf(topic),
            groups = listOf(Group("acervo", "Acervo", 2, listOf(topic.id))),
            excludedHistorical = emptyList(),
            chaptersWithElements = setOf(9),
        )
        val search = SearchIndexer.build(listOf(topic))
        val first = temp.newFolder("pacote-a")
        val second = temp.newFolder("pacote-b")

        HelpPackageWriter(first, capturas()).write(input, search)
        HelpPackageWriter(second, capturas()).write(input, search)

        assertDirectoryEquals(first, second)
        assertTrue(File(first, "manifest.json").isFile)
        assertTrue(File(first, "topics/${topic.id}.json").isFile)
        assertTrue(File(first, "search.json").isFile)
        assertEquals(1, File(first, "figures").listFiles()?.size)
        assertTrue(File(first, "manifest.json").readText().contains("\"dirty\": false"))
        assertTrue(File(first, "manifest.json").readText().contains("\"hasQuickHelp\": true"))
    }

    private fun assertDirectoryEquals(left: File, right: File) {
        val leftFiles = left.walkTopDown().filter { it.isFile }.map { it.relativeTo(left).path }.sorted().toList()
        val rightFiles = right.walkTopDown().filter { it.isFile }.map { it.relativeTo(right).path }.sorted().toList()
        assertEquals(leftFiles, rightFiles)
        leftFiles.forEach { path ->
            assertTrue(
                "bytes diferentes em $path",
                File(left, path).readBytes().contentEquals(File(right, path).readBytes()),
            )
        }
    }
}
