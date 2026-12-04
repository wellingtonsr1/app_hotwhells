package br.com.diecastcollector.feature.help

import com.google.common.truth.Truth.assertThat
import java.time.Instant
import org.junit.Test

/** Regras puras de progresso, bordas e validação da retomada (T007/T032). */
class HelpNavigationTest {

    private fun topic(id: String, number: Int, sections: List<HelpSectionSummary> = emptyList()) =
        HelpTopicSummary(
            id = id,
            number = number,
            title = "Capítulo $number",
            groupId = "g",
            order = number,
            anchor = "capitulo-$number",
            relation = "assunto",
            screens = emptyList(),
            covers = emptyList(),
            subject = true,
            blocks = 0,
            figures = emptyList(),
            hasQuickHelp = false,
            sections = sections,
        )

    private fun manifest(vararg topics: HelpTopicSummary) = ManualManifest(
        manualVersion = "1",
        declaredAt = "2026-12-03",
        sha256 = "hash",
        stampCommit = "commit",
        stampDate = "2026-12-03",
        appVersionName = "1.0",
        appVersionCode = 1,
        excludedHistorical = 0,
        groups = listOf(HelpGroup("g", "Grupo", 1, topics.map { it.id })),
        topics = topics.toList(),
    )

    @Test
    fun `percentual usa arredondamento e trata total zero`() {
        assertThat(progressPercent(1, 35)).isEqualTo(3)
        assertThat(progressPercent(35, 35)).isEqualTo(100)
        assertThat(progressPercent(0, 35)).isEqualTo(0)
        assertThat(progressPercent(1, 0)).isEqualTo(0)
        assertThat(progressPercent(40, 35)).isEqualTo(100)
    }

    @Test
    fun `posicao e bordas seguem a ordem do manifest`() {
        val ordered = listOf(topic("a", 1), topic("b", 2), topic("c", 3))

        assertThat(positionOf("b", ordered)).isEqualTo(2)
        assertThat(positionOf("x", ordered)).isNull()
        assertThat(previousTopicId("a", ordered)).isNull()
        assertThat(previousTopicId("b", ordered)).isEqualTo("a")
        assertThat(nextTopicId("c", ordered)).isNull()
        assertThat(nextTopicId("b", ordered)).isEqualTo("c")
    }

    @Test
    fun `validacao descarta topico removido e seção removida`() {
        val summary = topic(
            id = "a",
            number = 1,
            sections = listOf(HelpSectionSummary("regras", "Regras", "regras")),
        )
        val manual = manifest(summary)
        val base = StoredReadingPosition("a", "regras", Instant.EPOCH)

        assertThat(validateReadingPosition(base, manual)).isEqualTo(base)
        assertThat(
            validateReadingPosition(base.copy(sectionId = "sumiu"), manual)?.sectionId,
        ).isNull()
        assertThat(
            validateReadingPosition(base.copy(topicId = "sumiu"), manual),
        ).isNull()
    }
}
