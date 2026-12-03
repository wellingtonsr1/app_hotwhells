package br.com.diecastcollector.feature.help

import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.runBlocking
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/**
 * Perguntas frequentes e solução de problemas (T1038, FR-1009, D-05).
 *
 * Os dois modos saem da mesma fonte: os itens agregados precisam de pergunta, resposta,
 * grupo válido e bloco existente no capítulo — nada é sintetizado na central.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
public class HelpFaqContractTest {

    private val repository by lazy {
        AssetManualContentRepository(RuntimeEnvironment.getApplication().assets)
    }

    @Test
    public fun `faq agrega problemas e mensagens de todos os capitulos`() = runBlocking<Unit> {
        val items = repository.faq()

        assertThat(items.count { it.kind == HelpFaqViewModel.KIND_PROBLEM }).isAtLeast(1)
        assertThat(items.count { it.kind == HelpFaqViewModel.KIND_MESSAGE }).isAtLeast(1)
        assertThat(items.map { it.kind }.toSet())
            .containsExactly(HelpFaqViewModel.KIND_PROBLEM, HelpFaqViewModel.KIND_MESSAGE)
    }

    @Test
    public fun `todo item tem pergunta resposta grupo e bloco validos`() = runBlocking<Unit> {
        val manifest = repository.manifest()
        val groupIds = manifest.groups.map { it.id }.toSet()
        val topics = manifest.topics

        repository.faq().forEach { item ->
            assertThat(item.question.trim()).isNotEmpty()
            // Algumas «mensagens» da fonte são só o texto da mensagem, sem explicação;
            // qualquer outra espécie precisa de resposta.
            if (item.answer.trim().isEmpty()) {
                assertThat(item.kind).isEqualTo(HelpFaqViewModel.KIND_MESSAGE)
            }
            assertThat(groupIds).contains(item.groupId)
            assertThat(topics.map { it.id }).contains(item.topicId)
            val topic = repository.topic(item.topicId)
            assertThat(topic.blocks.any { it.id == item.blockId }).isTrue()
        }
    }

    @Test
    public fun `agrupamento cobre mais de um grupo do indice`() = runBlocking<Unit> {
        val groups = repository.faq().map { it.groupId }.toSet()

        assertThat(groups.size).isAtLeast(2)
    }
}
