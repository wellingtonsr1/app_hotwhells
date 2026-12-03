package br.com.diecastcollector.feature.help

import androidx.lifecycle.SavedStateHandle
import br.com.diecastcollector.navigation.RouteArgs
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Before
import org.junit.Test

/**
 * Estado da central e do capítulo (T1024).
 *
 * O repositório é fake: o que se testa é a conversão de sucesso/falha em estado de tela —
 * erro de pacote vira código curto para o log (V.6), nunca um crash — e a ordem da leitura
 * sequencial. Nenhum histórico aqui: essa superfície é de «Continuar de onde parei».
 */
@OptIn(ExperimentalCoroutinesApi::class)
public class HelpViewModelTest {

    private val dispatcher = UnconfinedTestDispatcher()

    @Before
    public fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @After
    public fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    public fun `central carrega o manifest`() {
        val viewModel = HelpViewModel(FakeManualContentRepository())

        val state = viewModel.state.value
        assertThat(state).isInstanceOf(HelpHubUiState.Ready::class.java)
        assertThat((state as HelpHubUiState.Ready).manifest.topics).isNotEmpty()
    }

    @Test
    public fun `pacote ausente vira erro com codigo`() {
        val viewModel = HelpViewModel(FakeManualContentRepository(fail = true))

        val state = viewModel.state.value
        assertThat(state).isInstanceOf(HelpHubUiState.Error::class.java)
        assertThat((state as HelpHubUiState.Error).correlationId).isNotEmpty()
    }

    @Test
    public fun `capitulo traz o proximo da leitura sequencial`() {
        val viewModel = HelpTopicViewModel(
            SavedStateHandle(mapOf(RouteArgs.TOPIC_ID to "05-painel")),
            FakeManualContentRepository(),
        )

        val state = viewModel.state.value as HelpTopicUiState.Ready
        assertThat(state.topic.id).isEqualTo("05-painel")
        assertThat(state.nextTopicId).isEqualTo("06-catalogo")
        assertThat(state.openAtStart).isFalse()
    }

    @Test
    public fun `capitulo mae abre no inicio`() {
        val viewModel = HelpTopicViewModel(
            SavedStateHandle(
                mapOf(
                    RouteArgs.TOPIC_ID to "05-painel",
                    RouteArgs.ENTRY to RouteArgs.ENTRY_START,
                ),
            ),
            FakeManualContentRepository(),
        )

        assertThat((viewModel.state.value as HelpTopicUiState.Ready).openAtStart).isTrue()
    }

    @Test
    public fun `rota sem capitulo vira erro`() {
        val viewModel = HelpTopicViewModel(SavedStateHandle(), FakeManualContentRepository())

        assertThat(viewModel.state.value).isInstanceOf(HelpTopicUiState.Error::class.java)
    }
}

private class FakeManualContentRepository(
    private val fail: Boolean = false,
) : ManualContentRepository {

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
            summary("05-painel", 5),
            summary("06-catalogo", 6),
        ),
    )

    override suspend fun manifest(): ManualManifest {
        if (fail) throw HelpPackageException.of("pacote de teste ausente")
        return manifest
    }

    override suspend fun topic(topicId: String): HelpTopic {
        val found = manifest.topics.firstOrNull { it.id == topicId }
            ?: throw HelpPackageException.of("capítulo «$topicId» não encontrado")
        return HelpTopic(
            id = found.id,
            number = found.number,
            title = found.title,
            anchor = found.anchor,
            groupId = found.groupId,
            intro = emptyList(),
            sections = emptyList(),
            figures = emptyList(),
            faq = emptyList(),
            elements = emptyList(),
        )
    }

    override suspend fun searchIndex(): ManualSearchIndex = ManualSearchIndex(emptyMap())

    override suspend fun elements(): Map<String, HelpElementRef> = emptyMap()

    override suspend fun faq(): List<HelpFaqItem> = emptyList()

    private fun summary(id: String, number: Int) = HelpTopicSummary(
        id = id,
        number = number,
        title = id,
        groupId = "acervo",
        order = number,
        anchor = id,
        relation = "tela",
        screens = listOf(id),
        covers = emptyList(),
        subject = false,
        blocks = 0,
        figures = emptyList(),
        hasQuickHelp = false,
    )
}
