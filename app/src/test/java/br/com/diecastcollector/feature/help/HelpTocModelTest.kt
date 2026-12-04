package br.com.diecastcollector.feature.help

import com.google.common.truth.Truth.assertThat
import org.junit.Test

/** Árvore do sumário derivada do manifest (T015). */
class HelpTocModelTest {

    private fun topic(id: String, number: Int, group: String, sections: List<HelpSectionSummary>) =
        HelpTopicSummary(
            id = id,
            number = number,
            title = "Capítulo $number",
            groupId = group,
            order = number,
            anchor = id,
            relation = "assunto",
            screens = emptyList(),
            covers = emptyList(),
            subject = true,
            blocks = 0,
            figures = emptyList(),
            hasQuickHelp = false,
            sections = sections,
        )

    @Test
    fun `grupos vazios e topicos historicos nao entram na arvore`() {
        val a = topic("a", 1, "g1", listOf(HelpSectionSummary("s1", "Seção 1", "s1")))
        val b = topic("b", 2, "g2", emptyList())
        val manifest = ManualManifest(
            manualVersion = "1",
            declaredAt = "2026-12-03",
            sha256 = "hash",
            stampCommit = "commit",
            stampDate = "2026-12-03",
            appVersionName = "1",
            appVersionCode = 1,
            excludedHistorical = 1,
            groups = listOf(
                HelpGroup("g1", "Grupo 1", 1, listOf("a")),
                HelpGroup("g2", "Grupo 2", 2, listOf("b")),
                HelpGroup("vazio", "Vazio", 3, emptyList()),
            ),
            topics = listOf(a, b),
        )

        assertThat(tocGroups(manifest).map { it.id }).containsExactly("g1", "g2").inOrder()
        assertThat(manifest.topicsOf(manifest.group("g1")!!).single().sections.map { it.id })
            .containsExactly("s1")
    }
}
