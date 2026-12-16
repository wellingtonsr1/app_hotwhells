package br.com.diecastcollector.feature.help

import com.google.common.truth.Truth.assertThat
import org.json.JSONObject
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/** Ajuda contextual do hub e dos seis relatórios (T009, FR-6010, FR-6206). */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
public class ReportHelpCoverageTest {

    private val manifest: ManualManifest = HelpJson.manifest(
        JSONObject(
            RuntimeEnvironment.getApplication().assets
                .open("manual/manifest.json").bufferedReader().use { it.readText() },
        ),
    )

    @Test
    public fun `hub e seis relatorios resolvem para o capitulo de relatorios`() {
        assertThat(HelpResolver.resolve("settings/reports", manifest)?.topicId)
            .isEqualTo("30-relatorios")

        listOf(
            "settings/reports/composition",
            "settings/reports/priciest",
            "settings/reports/spending",
            "settings/reports/duplicates",
            "settings/reports/valuations",
            "settings/reports/completion",
        ).forEach { route ->
            val target = HelpResolver.resolve(route, manifest)
            assertThat(target).isNotNull()
            assertThat(target!!.topicId).isEqualTo("38-relatorios-analiticos")
        }
    }

    @Test
    public fun `capitulo cobre os seis criterios de calculo`() {
        val topic = manifest.topics.first { it.id == "38-relatorios-analiticos" }
        assertThat(topic.relation).isEqualTo("tela")
        assertThat(topic.screens).containsExactly("settings/reports/composition")
        assertThat(topic.covers).containsExactly(
            "settings/reports/priciest",
            "settings/reports/spending",
            "settings/reports/duplicates",
            "settings/reports/valuations",
            "settings/reports/completion",
        )
    }
}
