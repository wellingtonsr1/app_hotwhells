package br.com.diecastcollector.feature.help

import br.com.diecastcollector.navigation.Destination
import com.google.common.truth.Truth.assertThat
import java.io.File
import org.json.JSONObject
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/**
 * Cobertura tela → capítulo (T1016, FR-1015/FR-1016, SC-1004).
 *
 * A lista de destinos vem do próprio aplicativo — `Destination` e os `composable(...)` de
 * `AppNavHost.kt` — nunca de uma cópia paralela no gerador. Uma tela nova sem capítulo
 * falha aqui, qualquer que seja o número de capítulos de assunto.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
public class ManualCoverageTest {

    private val manifest: JSONObject = JSONObject(
        RuntimeEnvironment.getApplication().assets
            .open("manual/manifest.json").bufferedReader().use { it.readText() },
    )

    @Test
    public fun `todo destino do app tem exatamente um capitulo`() {
        val declared = mutableMapOf<String, String>()
        val duplicated = mutableListOf<String>()
        manifest.getJSONArray("topics").let { topics ->
            for (index in 0 until topics.length()) {
                val topic = topics.getJSONObject(index)
                val id = topic.getString("id")
                listOf("screens", "covers").forEach { field ->
                    topic.getJSONArray(field).strings().forEach { route ->
                        val previous = declared.put(route, id)
                        if (previous != null) {
                            duplicated += "$route declarada em $previous e em $id"
                        }
                    }
                }
            }
        }

        assertThat(duplicated).isEmpty()
        val missing = appRoutes().filterNot { it in declared.keys }
        assertThat(missing).isEmpty()
    }

    @Test
    public fun `capitulo de assunto nunca e destino e nao tem tela`() {
        manifest.getJSONArray("topics").let { topics ->
            for (index in 0 until topics.length()) {
                val topic = topics.getJSONObject(index)
                val id = topic.getString("id")
                val screens = topic.getJSONArray("screens").strings()
                val covers = topic.getJSONArray("covers").strings()
                val subject = topic.getBoolean("subject")
                if (subject) {
                    assertThat(screens).isEmpty()
                    assertThat(covers).isEmpty()
                } else {
                    // Todo capítulo não histórico tem tela, cobre ou assunto (D-08).
                    assertThat(screens + covers).isNotEmpty()
                    assertThat(topic.getString("relation")).isNotEqualTo("assunto")
                }
                assertThat(id).isNotEmpty()
            }
        }
    }

    @Test
    public fun `capitulo historico nao aparece no indice nem na cobertura`() {
        val excluded = manifest.getJSONObject("excluded")
        assertThat(excluded.getInt("historical")).isAtLeast(1)
        val historical = excluded.getJSONArray("historicalChapters").strings()
        val topics = manifest.getJSONArray("topics").stringsField("id")
        historical.forEach { id -> assertThat(topics).doesNotContain(id) }
    }

    /**
     * Rotas do app: subclasses de [Destination] (a fonte única) mais literais em
     * `composable("...")`, normalizadas sem query (contrato `manual-package.md` §1).
     * A própria central de ajuda não é conteúdo documentado e fica fora.
     */
    private fun appRoutes(): List<String> {
        // `sealedSubclasses`/`objectInstance` exigiriam kotlin-reflect; a reflexão Java
        // resolve o mesmo `INSTANCE` sem trazer dependência nova para o teste.
        val destinationClass = Destination::class.java
        val fromDestinations = destinationClass.declaredClasses.mapNotNull { nested ->
            runCatching {
                (nested.getDeclaredField("INSTANCE").get(null) as? Destination)?.route
            }.getOrNull()
        }
        val navSource = listOf(
            File("src/main/java/br/com/diecastcollector/navigation/AppNavHost.kt"),
            File("app/src/main/java/br/com/diecastcollector/navigation/AppNavHost.kt"),
        ).firstOrNull { it.isFile }
        val literals = navSource?.readText()?.let { text ->
            Regex("composable\\(\\s*\"([^\"]+)\"").findAll(text).map { it.groupValues[1] }.toList()
        }.orEmpty()

        return (fromDestinations + literals)
            .map { it.substringBefore('?') }
            .filterNot { it.startsWith("help") }
            .distinct()
            .sorted()
    }
}

private fun org.json.JSONArray.strings(): List<String> =
    (0 until length()).map { getString(it) }

private fun org.json.JSONArray.stringsField(field: String): List<String> =
    (0 until length()).map { getJSONObject(it).getString(field) }
