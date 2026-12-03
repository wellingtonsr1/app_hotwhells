package br.com.diecastcollector.feature.help

import com.google.common.truth.Truth.assertThat
import org.json.JSONObject
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/**
 * Ajuda contextual nas 30 telas (T1049, SC-1009, FR-1016a).
 *
 * Percorre os destinos declarados no manifest — a mesma lista que a cobertura compara com
 * `AppNavHost` — e prova que cada um resolve para **o capítulo que o manifest declara**,
 * que capítulo de assunto nunca é devolvido e que `cobre` abre no início.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
public class HelpContextualCoverageTest {

    private val manifest: ManualManifest = HelpJson.manifest(
        JSONObject(
            RuntimeEnvironment.getApplication().assets
                .open("manual/manifest.json").bufferedReader().use { it.readText() },
        ),
    )

    @Test
    public fun `cada rota resolve para o capitulo declarado no manifest`() {
        val declared = manifest.topics.flatMap { topic ->
            (topic.screens + topic.covers).map { route -> route to topic.id }
        }

        assertThat(declared).hasSize(30)
        declared.forEach { (route, expected) ->
            val target = HelpResolver.resolve(route, manifest)
            assertThat(target?.topicId).isEqualTo(expected)
            if (route in manifest.topics.first { it.id == expected }.screens) {
                assertThat(target?.openAtStart).isFalse()
            }
        }
    }

    @Test
    public fun `capitulo de assunto nunca e devolvido`() {
        val subjects = manifest.topics.filter { it.subject }
        val routes = manifest.topics.flatMap { it.screens + it.covers }

        assertThat(subjects).hasSize(5)
        routes.forEach { route ->
            val target = HelpResolver.resolve(route, manifest)
            if (target != null) {
                assertThat(manifest.topic(target.topicId)?.subject).isFalse()
            }
        }
        subjects.flatMap { it.screens + it.covers }.forEach { route ->
            assertThat(HelpResolver.resolve(route, manifest)).isNull()
        }
    }

    @Test
    public fun `rota coberta por capitulo mae abre no inicio`() {
        val subject = HelpTopicSummary(
            id = "05-painel",
            number = 5,
            title = "Painel",
            groupId = "acervo",
            order = 5,
            anchor = "5-painel",
            relation = "mãe",
            screens = emptyList(),
            covers = listOf("catalog/performance"),
            subject = false,
            blocks = 1,
            figures = emptyList(),
            hasQuickHelp = false,
        )
        val withCover = manifest.copy(topics = manifest.topics + subject)

        val target = HelpResolver.resolve("catalog/performance", withCover)
        assertThat(target).isEqualTo(HelpTarget("05-painel", openAtStart = true))
    }

    @Test
    public fun `rota desconhecida nao tem ajuda`() {
        assertThat(HelpResolver.resolve("catalog/inexistente", manifest)).isNull()
        assertThat(HelpResolver.resolve("help/topic/05-painel", manifest)).isNull()
    }
}
