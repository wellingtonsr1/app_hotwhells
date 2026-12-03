package br.com.diecastcollector.feature.help

import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.runBlocking
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/**
 * Contrato entre formulários e manual (T1035, FR-1012, II.5).
 *
 * O app só pode pedir ajuda por identificador publicado; e todo `elementos:` do manual
 * precisa ter botão. Se a fonte ganhar um campo novo sem tela, ou a tela pedir um id que
 * não existe, este teste nomeia o identificador.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
public class ElementIdsContractTest {

    private val repository by lazy {
        AssetManualContentRepository(RuntimeEnvironment.getApplication().assets)
    }

    @Test
    public fun `todo id usado por uma tela existe no pacote`() = runBlocking<Unit> {
        val elements = repository.elements()

        assertThat(HelpElementIds.all).hasSize(24)
        HelpElementIds.all.forEach { id ->
            assertThat(elements).containsKey(id)
        }
    }

    @Test
    public fun `todo elemento publicado tem botao`() = runBlocking<Unit> {
        val published = repository.elements()

        assertThat(published.keys).containsExactlyElementsIn(HelpElementIds.all)
        assertThat(HelpElementIds.all.distinct()).hasSize(HelpElementIds.all.size)
    }

    @Test
    public fun `texto de ajuda rapida nunca e vazio e aponta para o bloco`() = runBlocking<Unit> {
        val elements = repository.elements()
        val topics = repository.manifest().topics.associateBy { it.id }

        HelpElementIds.all.forEach { id ->
            val ref = elements.getValue(id)
            assertThat(ref.element.text.trim()).isNotEmpty()
            assertThat(ref.element.label.trim()).isNotEmpty()
            val topic = topics.getValue(ref.topicId)
            assertThat(topic.hasQuickHelp).isTrue()
            assertThat(topic.blocks).isAtLeast(1)
            val blocks = repository.topic(ref.topicId).blocks
            assertThat(blocks.map { it.id }).contains(ref.element.blockId)
        }
    }

    @Test
    public fun `capitulos com ajuda rapida sao os cinco formularios`() = runBlocking<Unit> {
        val topics = repository.manifest().topics.filter { it.hasQuickHelp }

        assertThat(topics.map { it.number }).containsExactly(8, 9, 11, 12, 13)
    }
}
