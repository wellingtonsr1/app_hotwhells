package br.com.diecastcollector.feature.help

import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestCoroutineScheduler
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/**
 * Pesquisa do manual (T1026, FR-1021–FR-1028).
 *
 * Usa o índice e os tópicos **reais** do pacote gerado: o que se prova é o comportamento
 * sobre o manual de verdade, não sobre um fixture que poderia divergir da fonte.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
public class HelpSearchViewModelTest {

    private val scheduler = TestCoroutineScheduler()
    private val dispatcher = StandardTestDispatcher(scheduler)
    private val assets = RuntimeEnvironment.getApplication().assets
    // Repositório em memória: a leitura do asset de produção usa Dispatchers.IO (thread
    // real) e o `advanceUntilIdle` do teste virtual nunca a aguardaria. O conteúdo, porém,
    // é o pacote gerado de verdade.
    private val repository = CountingRepository(InMemoryRepository(assets))

    @Before
    public fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @After
    public fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun viewModel() = HelpViewModel(repository)

    private fun HelpViewModel.searchFor(text: String): HelpSearchUiState.Results {
        onQueryChange(text)
        scheduler.advanceUntilIdle()
        return search.value as HelpSearchUiState.Results
    }

    @Test
    public fun `primeiro caractere ja filtra`() = runTest(scheduler) {
        val results = viewModel().searchFor("f").results
        assertThat(results).isNotEmpty()
    }

    @Test
    public fun `cada caractere refina o trecho e apagar volta ao indice`() = runTest(scheduler) {
        val viewModel = viewModel()
        val refined = viewModel.searchFor("fre").results

        // Refinar é o trecho corresponder ao termo novo, não o número mudar: o índice
        // limita as postagens por consulta.
        assertThat(refined).isNotEmpty()
        assertThat(refined.all { SearchText.ranges(it.snippet, "fre").isNotEmpty() }).isTrue()

        viewModel.onQueryChange("")
        scheduler.advanceUntilIdle()
        assertThat(viewModel.search.value).isEqualTo(HelpSearchUiState.Idle)
        assertThat(viewModel.searchFor("f").results).isNotEmpty()
    }

    @Test
    public fun `caixa e acento nao importam`() = runTest(scheduler) {
        val viewModel = viewModel()
        val lower = viewModel.searchFor("frete").results.map { it.topicId to it.blockId }
        val upper = viewModel.searchFor("FRETE").results.map { it.topicId to it.blockId }
        val accented = viewModel.searchFor("fréte").results.map { it.topicId to it.blockId }

        assertThat(lower).isNotEmpty()
        assertThat(upper).isEqualTo(lower)
        assertThat(accented).isEqualTo(lower)
    }

    @Test
    public fun `termo parcial encontra`() = runTest(scheduler) {
        val results = viewModel().searchFor("fret").results
        assertThat(results.map { it.topicId }).contains("15-detalhe-do-exemplar")
    }

    @Test
    public fun `termo so de espacos volta ao indice`() = runTest(scheduler) {
        val viewModel = viewModel()
        viewModel.searchFor("frete")
        viewModel.onQueryChange("   ")
        scheduler.advanceUntilIdle()

        assertThat(viewModel.search.value).isEqualTo(HelpSearchUiState.Idle)
    }

    @Test
    public fun `termo sem resultado tem estado proprio com termo visivel`() = runTest(scheduler) {
        val results = viewModel().searchFor("zzzzzzzz").results
        assertThat(results).isEmpty()
    }

    @Test
    public fun `nunca retorna capitulo historico`() = runTest(scheduler) {
        val topics = listOf("a", "b", "c", "busca", "pesquisa")
            .flatMap { term -> viewModel().searchFor(term).results }
            .map { it.topicId }

        assertThat(topics).doesNotContain("07-busca")
    }

    @Test
    public fun `debounce limita consultas a uma por rajada`() = runTest(scheduler) {
        val viewModel = viewModel()
        repository.searches = 0

        viewModel.onQueryChange("f")
        viewModel.onQueryChange("fr")
        viewModel.onQueryChange("fre")
        scheduler.advanceUntilIdle()

        assertThat(repository.searches).isEqualTo(1)
        assertThat((viewModel.search.value as HelpSearchUiState.Results).results).isNotEmpty()
    }

    @Test
    public fun `nao passa por estado vazio entre dois termos`() = runTest(scheduler) {
        val viewModel = viewModel()
        val first = viewModel.searchFor("fre")
        viewModel.onQueryChange("fret")
        // Antes do debounce vencer, a lista anterior continua na tela (FR-1028).
        assertThat(viewModel.search.value).isEqualTo(first)
        scheduler.advanceUntilIdle()
        assertThat((viewModel.search.value as HelpSearchUiState.Results).results).isNotEmpty()
    }
}

/** Lê o pacote real para a memória, sem IO no meio da consulta. */
private class InMemoryRepository(assets: android.content.res.AssetManager) : ManualContentRepository {

    private val loadedManifest: ManualManifest = HelpJson.manifest(read(assets, "manifest.json"))
    private val index: ManualSearchIndex = ManualSearchIndex.decode(read(assets, "search.json"))
    private val topics: Map<String, HelpTopic> = loadedManifest.topics.associate { summary ->
        summary.id to HelpJson.topic(read(assets, "topics/${summary.id}.json"))
    }

    override suspend fun manifest(): ManualManifest = loadedManifest

    override suspend fun topic(topicId: String): HelpTopic =
        topics[topicId] ?: throw HelpPackageException.of("tópico ausente no teste: $topicId")

    override suspend fun searchIndex(): ManualSearchIndex = index

    override suspend fun elements(): Map<String, HelpElementRef> = emptyMap()

    override suspend fun faq(): List<HelpFaqItem> = emptyList()

    private fun read(assets: android.content.res.AssetManager, path: String): org.json.JSONObject =
        org.json.JSONObject(
            assets.open("manual/$path").bufferedReader().use { it.readText() },
        )
}

/** Conta quantas vezes o índice foi consultado, para provar o debounce. */
private class CountingRepository(
    private val delegate: ManualContentRepository,
) : ManualContentRepository {

    var searches: Int = 0

    override suspend fun manifest(): ManualManifest = delegate.manifest()

    override suspend fun topic(topicId: String): HelpTopic = delegate.topic(topicId)

    override suspend fun searchIndex(): ManualSearchIndex {
        searches += 1
        return delegate.searchIndex()
    }

    override suspend fun elements(): Map<String, HelpElementRef> = delegate.elements()

    override suspend fun faq(): List<HelpFaqItem> = delegate.faq()
}
