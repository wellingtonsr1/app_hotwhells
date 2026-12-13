package br.com.diecastcollector.feature.catalog

import androidx.lifecycle.SavedStateHandle
import br.com.diecastcollector.domain.error.DomainError
import br.com.diecastcollector.domain.error.DomainResult
import br.com.diecastcollector.domain.model.Brand
import br.com.diecastcollector.domain.model.CarModel
import br.com.diecastcollector.domain.model.ColorItem
import br.com.diecastcollector.domain.model.IncompleteEntry
import br.com.diecastcollector.domain.model.Manufacturer
import br.com.diecastcollector.domain.model.RealVehicle
import br.com.diecastcollector.domain.model.Variant
import br.com.diecastcollector.domain.model.VariantSummary
import br.com.diecastcollector.domain.repository.CarModelRepository
import br.com.diecastcollector.domain.repository.ManufacturerRepository
import br.com.diecastcollector.domain.repository.RealVehicleRepository
import br.com.diecastcollector.domain.repository.VariantRepository
import br.com.diecastcollector.navigation.RouteArgs
import br.com.diecastcollector.testing.FakeRarityRepository
import com.google.common.truth.Truth.assertThat
import java.time.Instant
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Before
import org.junit.Test

/**
 * Cabeçalho e lista da tela do modelo (T810, FR-807–FR-812, FR-819, FR-820).
 *
 * O que o teste protege: a tela lê **um** modelo e as variantes daquele modelo, deriva os
 * totais da própria lista e distingue os três estados de borda — ausente, arquivado e com
 * destaque vindo da rota. Nenhuma regra de negócio é duplicada aqui.
 */
@OptIn(ExperimentalCoroutinesApi::class)
public class ModelDetailViewModelTest {

    private val now = Instant.parse("2026-11-30T12:00:00Z")

    @Before
    public fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @After
    public fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    public fun cabecalhoTrazModeloFabricanteEscalaEDetalhes() = runTest {
        val model = CarModel(
            id = "m1",
            manufacturerId = "mf1",
            name = "Twin Mill",
            scale = "1:64",
            realVehicleId = "rv1",
            bodyType = "Cupê",
            material = "Metal",
            countryOfManufacture = "EUA",
            notes = "Primeira edição",
            createdAt = now,
            updatedAt = now,
        )
        val viewModel = viewModel(
            model = model,
            realVehicle = RealVehicle("rv1", "Plymouth", "Road Runner", 1970, "EUA"),
        )
        advanceUntilIdle()

        val state = viewModel.state.value
        assertThat(state.loading).isFalse()
        assertThat(state.modelName).isEqualTo("Twin Mill")
        assertThat(state.scale).isEqualTo("1:64")
        assertThat(state.manufacturerName).isEqualTo("Mattel")
        assertThat(state.realVehicle?.make).isEqualTo("Plymouth")
        assertThat(state.realVehicle?.model).isEqualTo("Road Runner")
        assertThat(state.hasDetails).isTrue()
        assertThat(state.notFound).isFalse()
        assertThat(state.archived).isFalse()
    }

    @Test
    public fun semVeiculoRealECamposOpcionaisVaziosNaoInventaValor() = runTest {
        val model = CarModel(
            id = "m1",
            manufacturerId = "mf1",
            name = "Twin Mill",
            createdAt = now,
            updatedAt = now,
        )
        val viewModel = viewModel(model = model)
        advanceUntilIdle()

        val state = viewModel.state.value
        assertThat(state.realVehicle).isNull()
        assertThat(state.bodyType).isNull()
        assertThat(state.material).isNull()
        assertThat(state.countryOfManufacture).isNull()
        assertThat(state.notes).isNull()
        assertThat(state.hasDetails).isFalse()
    }

    @Test
    public fun totaisSaoSomadosDaPropriaLista() = runTest {
        val model = newModel()
        val viewModel = viewModel(
            model = model,
            variants = listOf(
                summary("v1", exemplarCount = 2),
                summary("v2", exemplarCount = 0),
            ),
        )
        advanceUntilIdle()

        val state = viewModel.state.value
        assertThat(state.variantCount).isEqualTo(2)
        assertThat(state.exemplarCount).isEqualTo(2)
        assertThat(state.variants.map { it.variantId }).containsExactly("v1", "v2").inOrder()
    }

    @Test
    public fun modeloAusenteViraNotFoundSemErroTecnico() = runTest {
        val viewModel = viewModel(model = null)
        advanceUntilIdle()

        val state = viewModel.state.value
        assertThat(state.notFound).isTrue()
        assertThat(state.loading).isFalse()
        assertThat(state.modelName).isEmpty()
        assertThat(state.archived).isFalse()
    }

    @Test
    public fun modeloArquivadoFicaMarcadoComoSomenteLeitura() = runTest {
        val viewModel = viewModel(model = newModel(archivedAt = now))
        advanceUntilIdle()

        val state = viewModel.state.value
        assertThat(state.archived).isTrue()
        assertThat(state.notFound).isFalse()
    }

    @Test
    public fun destaqueVemDoArgumentoDaRota() = runTest {
        val viewModel = viewModel(
            model = newModel(),
            variants = listOf(summary("v1"), summary("v2")),
            highlightVariantId = "v2",
        )
        advanceUntilIdle()

        assertThat(viewModel.state.value.highlightVariantId).isEqualTo("v2")
    }

    /**
     * O estado é `stateIn(WhileSubscribed)`: sem coletor o fluxo não inicia. O teste coleta
     * em segundo plano, como a tela faz, e só então observa o valor.
     */
    private fun TestScope.viewModel(
        model: CarModel?,
        variants: List<VariantSummary> = emptyList(),
        realVehicle: RealVehicle? = null,
        highlightVariantId: String? = null,
    ): ModelDetailViewModel {
        val args = buildMap {
            put(RouteArgs.MODEL_ID, "m1")
            if (highlightVariantId != null) put(RouteArgs.VARIANT_ID, highlightVariantId)
        }
        val viewModel = ModelDetailViewModel(
            savedStateHandle = SavedStateHandle(args),
            models = FakeModels(model),
            manufacturers = FakeManufacturers(),
            vehicles = FakeVehicles(realVehicle),
            variants = FakeVariants(variants),
            rarityRepository = FakeRarityRepository(),
        )
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.state.collect { }
        }
        return viewModel
    }

    private fun newModel(archivedAt: Instant? = null): CarModel = CarModel(
        id = "m1",
        manufacturerId = "mf1",
        name = "Twin Mill",
        createdAt = now,
        updatedAt = now,
        archivedAt = archivedAt,
    )

    private fun summary(id: String, exemplarCount: Int = 1): VariantSummary = VariantSummary(
        variantId = id,
        modelName = "Twin Mill",
        manufacturerName = "Mattel",
        colorName = "Vermelho",
        releaseYear = 2024,
        exemplarCount = exemplarCount,
        modelId = "m1",
    )

    private class FakeModels(private val model: CarModel?) : CarModelRepository {
        override fun observeActive(): Flow<List<CarModel>> = flowOf(listOfNotNull(model))
        override fun observeById(id: String): Flow<CarModel?> = flowOf(model?.takeIf { it.id == id })
        override fun observeByManufacturer(manufacturerId: String): Flow<List<CarModel>> =
            flowOf(listOfNotNull(model))
        override suspend fun findById(id: String): CarModel? = model?.takeIf { it.id == id }
        override suspend fun findByIdentity(
            manufacturerId: String,
            name: String,
            scale: String,
        ): CarModel? = null
        override suspend fun add(
            manufacturerId: String,
            name: String,
            scale: String,
            brandId: String?,
            realVehicleId: String?,
        ): DomainResult<CarModel> = Result.failure(DomainError.NotFound)
        override suspend fun update(
            id: String,
            name: String,
            scale: String,
            bodyType: String?,
            material: String?,
            countryOfManufacture: String?,
            notes: String?,
            realVehicleId: String?,
        ): DomainResult<CarModel> = Result.failure(DomainError.NotFound)
        override suspend fun archive(id: String): DomainResult<Unit> =
            Result.failure(DomainError.NotFound)
        override fun observeIncomplete(): Flow<List<IncompleteEntry>> = flowOf(emptyList())
    }

    private class FakeManufacturers : ManufacturerRepository {
        private val mattel = Manufacturer(
            id = "mf1",
            name = "Mattel",
            createdAt = Instant.parse("2026-11-30T12:00:00Z"),
            updatedAt = Instant.parse("2026-11-30T12:00:00Z"),
        )
        override fun observeActive(): Flow<List<Manufacturer>> = flowOf(listOf(mattel))
        override suspend fun findById(id: String): Manufacturer? = mattel.takeIf { it.id == id }
        override suspend fun findByName(name: String): Manufacturer? = null
        override suspend fun add(name: String, country: String?): DomainResult<Manufacturer> =
            Result.failure(DomainError.NotFound)
        override suspend fun rename(id: String, name: String): DomainResult<Unit> =
            Result.failure(DomainError.NotFound)
        override suspend fun archive(id: String): DomainResult<Unit> =
            Result.failure(DomainError.NotFound)
    }

    private class FakeVehicles(private val vehicle: RealVehicle?) : RealVehicleRepository {
        override fun observeAll(): Flow<List<RealVehicle>> = flowOf(listOfNotNull(vehicle))
        override suspend fun findById(id: String): RealVehicle? =
            vehicle?.takeIf { it.id == id }
        override suspend fun add(
            make: String,
            model: String,
            year: Int?,
            country: String?,
        ): DomainResult<RealVehicle> = Result.failure(DomainError.NotFound)
    }

    private class FakeVariants(private val summaries: List<VariantSummary>) : VariantRepository {
        override fun observeSummaries(): Flow<List<VariantSummary>> = flowOf(summaries)
        override fun observeSummariesByModel(modelId: String): Flow<List<VariantSummary>> =
            flowOf(summaries.filter { it.modelId == modelId })
        override fun observeByModel(modelId: String): Flow<List<Variant>> = flowOf(emptyList())
        override suspend fun findById(id: String): Variant? = null
        override suspend fun findActiveByFingerprint(fingerprint: String): Variant? = null
        override suspend fun create(variant: Variant): DomainResult<Variant> =
            Result.failure(DomainError.NotFound)
        override suspend fun update(variant: Variant): DomainResult<Variant> =
            Result.failure(DomainError.NotFound)
        override suspend fun archive(id: String): DomainResult<Unit> =
            Result.failure(DomainError.NotFound)
        override suspend fun mergeVariants(targetId: String, absorbedId: String): DomainResult<Unit> =
            Result.failure(DomainError.NotFound)
    }
}
