package br.com.diecastcollector.manualgen

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

/** O manifest publica as mesmas seções e na mesma ordem do JSON do tópico (T003). */
class ManifestSectionsTest {

    @get:Rule
    val temp = TemporaryFolder()

    private fun input(vararg sections: Section) = PackageInput(
        sourceSha256 = "hash",
        manualVersion = "1",
        declaredAt = "2026-12-03",
        stamp = Stamp("commit", "2026-12-03", false),
        appVersionName = "1.0",
        appVersionCode = 1,
        topics = listOf(
            Topic(
                id = "01-teste",
                number = 1,
                title = "Teste",
                anchor = "1-teste",
                groupId = "g",
                relation = "assunto",
                screens = emptyList(),
                covers = emptyList(),
                subject = true,
                intro = emptyList(),
                sections = sections.toList(),
                elements = emptyList(),
                faq = emptyList(),
            ),
        ),
        groups = listOf(Group("g", "Grupo", 1, listOf("01-teste"))),
        excludedHistorical = emptyList(),
        chaptersWithElements = emptySet(),
    )

    private fun manifest(sections: List<Section>): String =
        HelpPackageWriter(temp.newFolder("out"), temp.newFolder("figures"))
            .manifestJson(input(*sections.toTypedArray()), emptyList(), 0)
            .render()

    @Test
    fun `sections preservam ids titulos e ordem`() {
        val sections = listOf(
            Section("s1", "Primeira", "primeira", emptyList()),
            Section("s2", "Segunda", "segunda", emptyList()),
        )

        val json = manifest(sections)

        assertTrue(json.contains("\"sections\""))
        assertTrue(json.indexOf("\"s1\"") < json.indexOf("\"s2\""))
        assertTrue(json.contains("\"title\": \"Primeira\""))
        assertTrue(json.contains("\"anchor\": \"segunda\""))
    }

    @Test
    fun `secao omitida falha a expectativa do teste`() {
        val sections = listOf(Section("s1", "Primeira", "primeira", emptyList()))

        val json = manifest(sections)

        assertEquals(1, Regex("\"id\": \"s1\"").findAll(json).count())
        assertTrue("seção omitida", json.contains("\"sections\""))
    }
}
