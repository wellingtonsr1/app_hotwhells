package br.com.diecastcollector.feature.help

import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.test.runTest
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
    }

    @Test
    public fun `indice de busca carrega e responde por prefixo`() = runTest {
        val index = repository.searchIndex()
        val hits = index.search("ba")

        assertThat(hits).isNotEmpty()
        assertThat(hits.all { it.topicId != "07-busca" }).isTrue()
    }
}
