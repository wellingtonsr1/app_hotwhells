package br.com.diecastcollector.feature.catalog

import androidx.lifecycle.SavedStateHandle
import br.com.diecastcollector.domain.model.RarityBadge
import br.com.diecastcollector.domain.model.RarityFamily
import br.com.diecastcollector.domain.model.RarityFilter
import br.com.diecastcollector.domain.model.RarityStatus
import br.com.diecastcollector.domain.model.RaritySummary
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
 * Filtro de raridade do Catálogo (spec 021, T046, FR-3084/FR-3085).
 *
 * Dentro de cada dimensão a seleção soma em OU (qualquer tipo/situação); entre dimensões a
 * combinação é em E. Busca e filtro são independentes: limpar um não apaga o outro.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class CatalogRarityFilterTest {

    private val dispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private val variants = listOf(
        summary("v1", "Twin Mill"),
        summary("v2", "Bone Shaker"),
        summary("v3", "Skyline"),
        summary("v4", "Deora"),
    )

    private val badges = mapOf(
        "v1" to summary("v1", badge("rarity-sth", "STH", RarityFamily.TREASURE_HUNT, RarityStatus.CONFIRMED)),
        "v2" to summary("v2", badge("rarity-th", "TH", RarityFamily.TREASURE_HUNT, RarityStatus.REPORTED)),
        "v3" to summary("v3", badge("rarity-chase", "CHASE", RarityFamily.CHASE_SPECIAL, RarityStatus.REPORTED)),
    )

    private val searchByTerm = mapOf(
        "t" to listOf("v1", "v2"),
        "twin" to listOf("v1"),
    )

    private fun viewModel(
        search: FakeCatalogSearchRepository = FakeCatalogSearchRepository(searchByTerm),
    ): CatalogViewModel = CatalogViewModel(
        FakeCatalogVariantRepository(variants),
        FakeCatalogCarModelRepository(),
        search,
        FakeRarityRepository(badges = badges),
        SavedStateHandle(),
    )

    private fun TestScope.observe(viewModel: CatalogViewModel) {
        backgroundScope.launch { viewModel.state.collect { } }
        advanceUntilIdle()
    }

    private fun TestScope.settle() {
        advanceTimeBy(200L)
        runCurrent()
    }

    private fun ids(viewModel: CatalogViewModel) =
        viewModel.state.value.variants.map { it.variantId }

    @Test
    fun tiposSomamEmOu() = runTest(dispatcher) {
        val viewModel = viewModel()
        observe(viewModel)

        viewModel.onApplyRarityFilter(
            RarityFilter(typeIds = setOf("rarity-sth", "rarity-chase")),
        )
        advanceUntilIdle()

        assertThat(ids(viewModel)).containsExactly("v1", "v3").inOrder()
    }

    @Test
    fun situacoesSomamEmOu() = runTest(dispatcher) {
        val viewModel = viewModel()
        observe(viewModel)

        viewModel.onApplyRarityFilter(
            RarityFilter(statuses = setOf(RarityStatus.CONFIRMED, RarityStatus.REPORTED)),
        )
        advanceUntilIdle()

        assertThat(ids(viewModel)).containsExactly("v1", "v2", "v3").inOrder()
    }

    @Test
    fun tipoESituacaoCombinamEmE() = runTest(dispatcher) {
        val viewModel = viewModel()
        observe(viewModel)

        viewModel.onApplyRarityFilter(
            RarityFilter(
                typeIds = setOf("rarity-sth", "rarity-chase"),
                statuses = setOf(RarityStatus.CONFIRMED),
            ),
        )
        advanceUntilIdle()

        // STH está confirmada; Chase, não.
        assertThat(ids(viewModel)).containsExactly("v1")
    }

    @Test
    fun familiaFiltraPelaFamiliaDoSelo() = runTest(dispatcher) {
        val viewModel = viewModel()
        observe(viewModel)

        viewModel.onApplyRarityFilter(
            RarityFilter(families = setOf(RarityFamily.CHASE_SPECIAL)),
        )
        advanceUntilIdle()

        assertThat(ids(viewModel)).containsExactly("v3")
    }

    @Test
    fun varianteSemSeloSomeQuandoHaFiltro() = runTest(dispatcher) {
        val viewModel = viewModel()
        observe(viewModel)

        viewModel.onApplyRarityFilter(RarityFilter(typeIds = setOf("rarity-th")))
        advanceUntilIdle()

        assertThat(ids(viewModel)).doesNotContain("v4")
        assertThat(ids(viewModel)).containsExactly("v2")
    }

    @Test
    fun filtroVazioDevolveTodoOAcervo() = runTest(dispatcher) {
        val viewModel = viewModel()
        observe(viewModel)

        viewModel.onApplyRarityFilter(RarityFilter())
        advanceUntilIdle()

        assertThat(ids(viewModel)).containsExactly("v1", "v2", "v3", "v4").inOrder()
    }

    @Test
    fun limparBuscaPreservaFiltro() = runTest(dispatcher) {
        val viewModel = viewModel()
        observe(viewModel)
        viewModel.onApplyRarityFilter(RarityFilter(typeIds = setOf("rarity-sth")))
        advanceUntilIdle()
        viewModel.onOpenSearch()
        viewModel.onQueryChange("twin")
        settle()

        viewModel.onClearSearch()
        settle()

        assertThat(viewModel.state.value.query).isEmpty()
        assertThat(ids(viewModel)).containsExactly("v1")
    }

    @Test
    fun limparFiltroPreservaBusca() = runTest(dispatcher) {
        val viewModel = viewModel()
        observe(viewModel)
        viewModel.onOpenSearch()
        viewModel.onQueryChange("t")
        settle()
        viewModel.onApplyRarityFilter(RarityFilter(typeIds = setOf("rarity-chase")))
        advanceUntilIdle()

        // O termo «t» não alcança a Chase: a combinação E deixa a lista vazia.
        assertThat(ids(viewModel)).isEmpty()
        assertThat(viewModel.state.value.rarityEmpty).isTrue()

        viewModel.onClearRarityFilter()
        advanceUntilIdle()

        assertThat(viewModel.state.value.query).isEqualTo("t")
        assertThat(ids(viewModel)).containsExactly("v1", "v2").inOrder()
        assertThat(viewModel.state.value.rarityEmpty).isFalse()
    }

    private fun summary(id: String, name: String): VariantSummary = VariantSummary(
        variantId = id,
        modelName = name,
        manufacturerName = "Hot Wheels",
        colorName = "Vermelho",
        releaseYear = 2024,
        exemplarCount = 1,
    )

    private fun summary(id: String, badge: RarityBadge): RaritySummary = RaritySummary(
        variantId = id,
        badges = listOf(badge),
        strongestStatus = badge.status,
    )

    private fun badge(
        typeId: String,
        code: String,
        family: RarityFamily,
        status: RarityStatus,
    ): RarityBadge = RarityBadge(
        typeId = typeId,
        typeName = code,
        typeCode = code,
        family = family,
        status = status,
    )
}
