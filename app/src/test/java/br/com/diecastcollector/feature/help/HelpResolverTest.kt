package br.com.diecastcollector.feature.help

import com.google.common.truth.Truth.assertThat
import org.junit.Test

/**
 * Precedência tela → cobre da ajuda contextual (T1030, FR-1016a, D-08).
 *
 * Resolver puro, sem Android: a escolha é mecânica e verificável, nunca por semelhança de
 * nome ou proximidade.
 */
public class HelpResolverTest {

    private val manifest = ManualManifest(
        manualVersion = "0.1.0",
        declaredAt = "2026-12-02",
        sha256 = "x",
        stampCommit = "abc1234",
        stampDate = "2026-12-02T00:00:00Z",
        appVersionName = "0.1.0",
        appVersionCode = 1,
        excludedHistorical = 1,
        groups = emptyList(),
        topics = listOf(
            summary("05-painel", "5-painel", screens = listOf("dashboard")),
            summary("05-painel-mae", "5-painel", covers = listOf("catalog/performance")),
            summary("36-tela-do-modelo", "36-tela-do-modelo", screens = listOf("catalog/model/{modelId}/detail")),
            summary("01-navegacao-principal", "1-navegacao-principal", subject = true),
        ),
    )

    @Test
    public fun `tela vence cobre`() {
        val target = HelpResolver.resolve("dashboard", manifest)
        assertThat(target).isEqualTo(HelpTarget("05-painel", openAtStart = false))
    }

    @Test
    public fun `sem tela usa cobre no inicio`() {
        val target = HelpResolver.resolve("catalog/performance", manifest)
        assertThat(target).isEqualTo(HelpTarget("05-painel-mae", openAtStart = true))
    }

    @Test
    public fun `sem relacao devolve null`() {
        assertThat(HelpResolver.resolve("wishlist", manifest)).isNull()
        assertThat(HelpResolver.resolve(null, manifest)).isNull()
        assertThat(HelpResolver.resolve("", manifest)).isNull()
    }

    @Test
    public fun `capitulo de assunto nunca e destino`() {
        val subject = manifest.topics.first { it.subject }
        assertThat(subject.screens).isEmpty()
        assertThat(subject.covers).isEmpty()
        assertThat(HelpResolver.resolve("catalog/navegacao", manifest)).isNull()
    }

    @Test
    public fun `query e argumento nao mudam a resolucao`() {
        assertThat(HelpResolver.resolve("dashboard?tab=1", manifest)?.topicId).isEqualTo("05-painel")
        assertThat(
            HelpResolver.resolve("catalog/model/{modelId}/detail", manifest)?.topicId,
        ).isEqualTo("36-tela-do-modelo")
        assertThat(HelpResolver.resolve("catalog/model/abc/detail", manifest)).isNull()
    }

    private fun summary(
        id: String,
        anchor: String,
        screens: List<String> = emptyList(),
        covers: List<String> = emptyList(),
        subject: Boolean = false,
    ) = HelpTopicSummary(
        id = id,
        number = 1,
        title = id,
        groupId = "acervo",
        order = 1,
        anchor = anchor,
        relation = when {
            screens.isNotEmpty() -> "tela"
            covers.isNotEmpty() -> "mãe"
            else -> "assunto"
        },
        screens = screens,
        covers = covers,
        subject = subject,
        blocks = 0,
        figures = emptyList(),
        hasQuickHelp = false,
    )
}
