package br.com.diecastcollector.feature.catalog

import androidx.lifecycle.SavedStateHandle
import br.com.diecastcollector.domain.model.IncompleteEntry
import br.com.diecastcollector.domain.model.VariantSummary
import br.com.diecastcollector.testing.FakeRarityRepository
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Before
import org.junit.Test

/**
 * Pesquisa integrada ao Catálogo no ViewModel (spec 011, US1 — T905).
 *
 * Os repositórios são os dublês de T904 e o tempo é o virtual do `runTest`: o `debounce` de
 * 150 ms é exercitado avançando o relógio, nunca dormindo. A coleta fica em `backgroundScope`
 * porque o `stateIn` só liga com assinante ativo — sem ela, nada seria filtrado.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class CatalogSearchViewModelTest {

    private val dispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun summary(id: String, name: String): VariantSummary = VariantSummary(
        variantId = id,
        modelName = name,
        manufacturerName = "Hot Wheels",
        colorName = "Vermelho",
        releaseYear = 2024,
        exemplarCount = 1,
    )

    private val allVariants = listOf(
        summary("v1", "Twin Mill"),
        summary("v2", "Bone Shaker"),
        summary("v3", "Skyline"),
    )

    private val searchByTerm = mapOf(
        "t" to listOf("v1", "v2"),
        "tw" to listOf("v1", "v2"),
        "twin" to listOf("v1"),
        "sky" to listOf("v3"),
    )

    private fun viewModel(
        variants: FakeCatalogVariantRepository = FakeCatalogVariantRepository(allVariants),
        models: FakeCatalogCarModelRepository = FakeCatalogCarModelRepository(),
        search: FakeCatalogSearchRepository = FakeCatalogSearchRepository(searchByTerm),
    ): CatalogViewModel = CatalogViewModel(
        variants,
        models,
        search,
        rarities,
        SavedStateHandle(),
    )

    private val rarities = FakeRarityRepository()

    /** Liga o `stateIn` e deixa o estado inicial assentar. */
    private fun TestScope.observe(viewModel: CatalogViewModel) {
        backgroundScope.launch { viewModel.state.collect { } }
        advanceUntilIdle()
    }

    /** Passa o `debounce` e processa a consulta disparada pelo termo. */
    private fun TestScope.settle() {
        advanceTimeBy(SEARCH_DEBOUNCE_MS + 50L)
        runCurrent()
    }

    @Test
    fun pesquisaFiltraNoPrimeiroCaractere() = runTest(dispatcher) {
        val viewModel = viewModel()
        observe(viewModel)
        viewModel.onOpenSearch()

        viewModel.onQueryChange("t")
        settle()

        assertThat(viewModel.state.value.variants.map { it.variantId }).isEqualTo(listOf("v1", "v2"))
    }

    @Test
    fun cadaCaractereRefina() = runTest(dispatcher) {
        val search = FakeCatalogSearchRepository(searchByTerm)
        val viewModel = viewModel(search = search)
        observe(viewModel)
        viewModel.onOpenSearch()

        viewModel.onQueryChange("t")
        settle()
        assertThat(viewModel.state.value.variants.map { it.variantId })
            .isEqualTo(listOf("v1", "v2"))

        viewModel.onQueryChange("tw")
        settle()
        assertThat(viewModel.state.value.variants.map { it.variantId })
            .isEqualTo(listOf("v1", "v2"))

        viewModel.onQueryChange("twin")
        settle()
        assertThat(viewModel.state.value.variants.map { it.variantId }).isEqualTo(listOf("v1"))
        assertThat(search.queries).isEqualTo(listOf("t", "tw", "twin"))
    }

    @Test
    fun apagarAmplia() = runTest(dispatcher) {
        val viewModel = viewModel()
        observe(viewModel)
        viewModel.onOpenSearch()

        viewModel.onQueryChange("twin")
        settle()
        assertThat(viewModel.state.value.variants.map { it.variantId }).isEqualTo(listOf("v1"))

        viewModel.onQueryChange("t")
        settle()
        assertThat(viewModel.state.value.variants.map { it.variantId })
            .isEqualTo(listOf("v1", "v2"))
    }

    @Test
    fun semEnterAtualizaAoDigitar() = runTest(dispatcher) {
        val viewModel = viewModel()
        observe(viewModel)
        viewModel.onOpenSearch()

        // Nenhuma confirmação: só a mudança do termo já filtra a listagem.
        viewModel.onQueryChange("sky")
        settle()

        assertThat(viewModel.state.value.query).isEqualTo("sky")
        assertThat(viewModel.state.value.variants.map { it.variantId }).isEqualTo(listOf("v3"))
    }

    @Test
    fun limparRestauraListaEMantemCampoAberto() = runTest(dispatcher) {
        val viewModel = viewModel()
        observe(viewModel)
        viewModel.onOpenSearch()
        viewModel.onQueryChange("twin")
        settle()

        viewModel.onClearSearch()
        settle()

        assertThat(viewModel.state.value.query).isEmpty()
        assertThat(viewModel.state.value.searchOpen).isTrue()
        assertThat(viewModel.state.value.variants).hasSize(3)
    }

    @Test
    fun encerrarEscondeEClara() = runTest(dispatcher) {
        val viewModel = viewModel()
        observe(viewModel)
        viewModel.onOpenSearch()
        viewModel.onQueryChange("twin")
        settle()

        viewModel.onCloseSearch()
        settle()

        assertThat(viewModel.state.value.searchOpen).isFalse()
        assertThat(viewModel.state.value.query).isEmpty()
        assertThat(viewModel.state.value.variants).hasSize(3)
        assertThat(viewModel.state.value.isEmpty).isFalse()
    }

    @Test
    fun termoSemCorrespondenciaViraNoResults() = runTest(dispatcher) {
        val viewModel = viewModel()
        observe(viewModel)
        viewModel.onOpenSearch()

        viewModel.onQueryChange("zzz")
        settle()

        assertThat(viewModel.state.value.variants).isEmpty()
        assertThat(viewModel.state.value.noResults).isTrue()
        assertThat(viewModel.state.value.isEmpty).isFalse()
    }

    @Test
    fun acervoVazioComTermoMostraNoResults() = runTest(dispatcher) {
        val viewModel = viewModel(variants = FakeCatalogVariantRepository(emptyList()))
        observe(viewModel)
        viewModel.onOpenSearch()

        viewModel.onQueryChange("t")
        settle()

        assertThat(viewModel.state.value.noResults).isTrue()
        assertThat(viewModel.state.value.isEmpty).isFalse()
    }

    @Test
    fun acervoVazioSemTermoMantemEmpty() = runTest(dispatcher) {
        val viewModel = viewModel(variants = FakeCatalogVariantRepository(emptyList()))
        observe(viewModel)
        viewModel.onOpenSearch()

        assertThat(viewModel.state.value.isEmpty).isTrue()
        assertThat(viewModel.state.value.noResults).isFalse()
    }

    @Test
    fun naoConsultaComTermoVazio() = runTest(dispatcher) {
        val search = FakeCatalogSearchRepository(searchByTerm)
        val viewModel = viewModel(search = search)
        observe(viewModel)

        viewModel.onOpenSearch()
        viewModel.onQueryChange("")
        settle()
        viewModel.onQueryChange("   ")
        settle()

        assertThat(search.callCount).isEqualTo(0)
        assertThat(viewModel.state.value.variants).hasSize(3)
    }

    @Test
    fun debounceLimitaConsultas() = runTest(dispatcher) {
        val search = FakeCatalogSearchRepository(searchByTerm)
        val viewModel = viewModel(search = search)
        observe(viewModel)
        viewModel.onOpenSearch()

        // Três teclas em menos de 150 ms: só o último termo sobrevive ao `flatMapLatest`.
        viewModel.onQueryChange("t")
        advanceTimeBy(40L)
        viewModel.onQueryChange("tw")
        advanceTimeBy(40L)
        viewModel.onQueryChange("twin")
        settle()

        assertThat(search.queries).isEqualTo(listOf("twin"))
        assertThat(search.callCount).isEqualTo(1)
    }

    @Test
    fun preservaOrdemDoCatalogo() = runTest(dispatcher) {
        val search = FakeCatalogSearchRepository(mapOf("t" to listOf("v3", "v1")))
        val viewModel = viewModel(search = search)
        observe(viewModel)
        viewModel.onOpenSearch()

        viewModel.onQueryChange("t")
        settle()

        // A ordem é a do acervo, não a que a FTS devolveu.
        assertThat(viewModel.state.value.variants.map { it.variantId }).isEqualTo(listOf("v1", "v3"))
    }

    @Test
    fun semResultadosNaoZeraContagemDeIncompletos() = runTest(dispatcher) {
        val incomplete = listOf(
            IncompleteEntry(
                modelId = "m1",
                modelName = "Twin Mill",
                manufacturerName = "Hot Wheels",
                scale = "1:64",
            ),
        )
        val viewModel = viewModel(models = FakeCatalogCarModelRepository(incomplete))
        observe(viewModel)
        viewModel.onOpenSearch()

        viewModel.onQueryChange("zzz")
        settle()

        assertThat(viewModel.state.value.variants).isEmpty()
        assertThat(viewModel.state.value.incompleteCount).isEqualTo(1)
        assertThat(viewModel.state.value.hasIncomplete).isTrue()
    }

    @Test
    fun termoSoComEspacosTratadoComoVazio() = runTest(dispatcher) {
        val search = FakeCatalogSearchRepository(searchByTerm)
        val viewModel = viewModel(search = search)
        observe(viewModel)
        viewModel.onOpenSearch()

        viewModel.onQueryChange("   ")
        settle()

        assertThat(search.callCount).isEqualTo(0)
        assertThat(viewModel.state.value.variants).hasSize(3)
        assertThat(viewModel.state.value.noResults).isFalse()
    }

    @Test
    fun termoSemTokenNaoQuebra() = runTest(dispatcher) {
        val search = FakeCatalogSearchRepository(searchByTerm)
        val viewModel = viewModel(search = search)
        observe(viewModel)
        viewModel.onOpenSearch()

        // Só pontuação: para a FTS não há token; a listagem normal continua (SearchQuery).
        viewModel.onQueryChange("-*")
        settle()

        assertThat(search.callCount).isEqualTo(0)
        assertThat(viewModel.state.value.variants).hasSize(3)
        assertThat(viewModel.state.value.noResults).isFalse()
        assertThat(viewModel.state.value.loading).isFalse()
    }

    @Test
    fun termoMuitoLongoNaoQuebra() = runTest(dispatcher) {
        val longTerm = "a".repeat(500)
        val viewModel = viewModel()
        observe(viewModel)
        viewModel.onOpenSearch()

        viewModel.onQueryChange(longTerm)
        settle()

        assertThat(viewModel.state.value.query).hasLength(500)
        assertThat(viewModel.state.value.loading).isFalse()
        assertThat(viewModel.state.value.noResults).isTrue()
    }

    @Test
    fun itemForaDaListaNaoEReintroduzido() = runTest(dispatcher) {
        // O índice ainda conhece uma variante arquivada: ela não pode voltar pela pesquisa.
        val search = FakeCatalogSearchRepository(mapOf("t" to listOf("v1", "arquivada")))
        val viewModel = viewModel(search = search)
        observe(viewModel)
        viewModel.onOpenSearch()

        viewModel.onQueryChange("t")
        settle()

        assertThat(viewModel.state.value.variants.map { it.variantId }).isEqualTo(listOf("v1"))
    }

    @Test
    fun consultaRefeitaQuandoAcervoMuda() = runTest(dispatcher) {
        val variants = FakeCatalogVariantRepository(allVariants)
        val search = FakeCatalogSearchRepository(searchByTerm)
        val viewModel = viewModel(variants = variants, search = search)
        observe(viewModel)
        viewModel.onOpenSearch()

        viewModel.onQueryChange("t")
        settle()
        assertThat(viewModel.state.value.variants.map { it.variantId })
            .isEqualTo(listOf("v1", "v2"))
        assertThat(search.callCount).isEqualTo(1)

        // Edição/exclusão durante a pesquisa: o acervo reemite e a consulta é refeita com o
        // mesmo termo, em vez de manter o conjunto de ids antigo.
        variants.summaries.value = listOf(allVariants[0], allVariants[2])
        advanceUntilIdle()

        assertThat(search.queries).isEqualTo(listOf("t", "t"))
        assertThat(viewModel.state.value.variants.map { it.variantId }).isEqualTo(listOf("v1"))
        assertThat(viewModel.state.value.query).isEqualTo("t")
    }

    @Test
    fun processoEncerradoVoltaAoEstadoNormal() = runTest(dispatcher) {
        val variants = FakeCatalogVariantRepository(allVariants)
        val search = FakeCatalogSearchRepository(searchByTerm)
        val first = viewModel(variants = variants, search = search)
        observe(first)
        first.onOpenSearch()
        first.onQueryChange("twin")
        settle()
        assertThat(first.state.value.query).isEqualTo("twin")

        // Sessão nova, mesmos repositórios: sem SavedStateHandle, o termo não persiste.
        val second = viewModel(variants = variants, search = search)
        observe(second)

        assertThat(second.state.value.query).isEmpty()
        assertThat(second.state.value.searchOpen).isFalse()
        assertThat(second.state.value.variants).hasSize(3)
    }

    @Test
    fun `catalogo carrega paginas e mostra mais sob demanda`() = runTest(dispatcher) {
        val all = (1..150).map { index -> summary("v$index", "Modelo $index") }
        val viewModel = viewModel(variants = FakeCatalogVariantRepository(all))
        observe(viewModel)

        assertThat(viewModel.state.value.variants).hasSize(100)
        assertThat(viewModel.state.value.hasMore).isTrue()

        viewModel.loadMore()
        advanceUntilIdle()

        assertThat(viewModel.state.value.variants).hasSize(150)
        assertThat(viewModel.state.value.hasMore).isFalse()
    }

    @Test
    fun `pesquisa alcanca variante alem da primeira pagina`() = runTest(dispatcher) {
        val all = (1..150).map { index -> summary("v$index", "Modelo $index") }
        val search = FakeCatalogSearchRepository(mapOf("v120" to listOf("v120")))
        val viewModel = viewModel(variants = FakeCatalogVariantRepository(all), search = search)
        observe(viewModel)
        assertThat(viewModel.state.value.variants.map { it.variantId }).doesNotContain("v120")

        viewModel.onOpenSearch()
        viewModel.onQueryChange("v120")
        settle()

        assertThat(viewModel.state.value.variants.map { it.variantId }).containsExactly("v120")
        assertThat(viewModel.state.value.hasMore).isFalse()
    }

    private companion object {
        /** Igual ao `SEARCH_DEBOUNCE_MS` do ViewModel, mais uma folga de relógio virtual. */
        const val SEARCH_DEBOUNCE_MS = 150L
    }
}
