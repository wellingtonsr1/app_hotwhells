package br.com.diecastcollector.feature.help

import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.test.runTest
import org.json.JSONObject
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/**
 * Leitura do pacote gerado (T1017): manifest, capítulo e índice decodificados do asset
 * empacotado — o mesmo que o app lê em produção.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
public class AssetManualContentRepositoryTest {

    private val repository = AssetManualContentRepository(RuntimeEnvironment.getApplication().assets)

    @Test
    public fun `manifest tem grupos, topicos e capitulo historico excluido`() = runTest {
        val manifest = repository.manifest()

        assertThat(manifest.topics).isNotEmpty()
        assertThat(manifest.groups).isNotEmpty()
        assertThat(manifest.excludedHistorical).isAtLeast(1)
        // O capítulo 7 (Busca) fica fora do índice e da leitura (FR-1013).
        assertThat(manifest.topics.map { it.id }).doesNotContain("07-busca")
        // Toda entrada de grupo aponta para um tópico existente: sem entradas vazias.
        manifest.groups.forEach { group ->
            assertThat(manifest.topicsOf(group)).hasSize(group.topicIds.size)
        }
    }

    @Test
    public fun `capitulo decodifica secoes e figuras`() = runTest {
        val manifest = repository.manifest()
        val summary = requireNotNull(manifest.topic("29-backup-e-restauracao"))
        val topic = repository.topic(summary.id)

        assertThat(topic.title).isNotEmpty()
        assertThat(topic.sections).isNotEmpty()
        assertThat(topic.blocks).isNotEmpty()
        assertThat(topic.figures).isNotEmpty()
        assertThat(summary.sections).isNotEmpty()
        assertThat(summary.sections.map { it.id }).isEqualTo(topic.sections.map { it.id })
        assertThat(summary.sections.map { it.title }).isEqualTo(topic.sections.map { it.title })
    }

    @Test
    public fun `manifest sem sections continua valido`() {
        val json = JSONObject(
            """
            {
              "schema": 1,
              "manual": {"version":"1","declaredAt":"2026-12-03","sha256":"hash"},
              "stamp": {"commit":"c","date":"2026-12-03","dirty":false},
              "app": {"versionName":"1","versionCode":1},
              "excluded": {"historical":0,"historicalChapters":[]},
              "groups": [{"id":"g","title":"Grupo","order":1,"topics":["a"]}],
              "topics": [{
                "id":"a","number":1,"title":"Capítulo","group":"g","order":1,
                "anchor":"a","relation":"assunto","screens":[],"covers":[],
                "subject":true,"blocks":0,"figures":[],"hasQuickHelp":false
              }]
            }
            """.trimIndent(),
        )

        val manifest = HelpJson.manifest(json)

        assertThat(manifest.topics.single().sections).isEmpty()
    }

    @Test
    public fun `indice de busca carrega e responde por prefixo`() = runTest {
        val index = repository.searchIndex()
        val hits = index.search("ba")

        assertThat(hits).isNotEmpty()
        assertThat(hits.all { it.topicId != "07-busca" }).isTrue()
    }
}
