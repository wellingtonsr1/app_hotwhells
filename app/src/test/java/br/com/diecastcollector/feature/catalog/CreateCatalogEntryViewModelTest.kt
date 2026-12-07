package br.com.diecastcollector.feature.catalog

import androidx.lifecycle.SavedStateHandle
import br.com.diecastcollector.diagnostic.OperationKind
import br.com.diecastcollector.diagnostic.RecordingOperationTracker
import br.com.diecastcollector.domain.error.DomainError
import br.com.diecastcollector.domain.error.DomainResult
import br.com.diecastcollector.domain.model.CarModel
import br.com.diecastcollector.domain.model.IncompleteEntry
import br.com.diecastcollector.domain.model.Manufacturer
import br.com.diecastcollector.domain.repository.CarModelRepository
import br.com.diecastcollector.domain.repository.DraftRepository
import br.com.diecastcollector.domain.repository.ManufacturerRepository
import br.com.diecastcollector.domain.usecase.CreateCatalogEntryUseCase
import com.google.common.truth.Truth.assertThat
import java.time.Instant
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Before
import org.junit.Test

/**
 * T045 — correlação e estados do [CreateCatalogEntryViewModel]:
 * salvar mantém o mesmo `correlationId` até o fim, falha registra erro sem prender a tela,
 * toque repetido não abre segunda operação e cada salvamento usa um id novo.
 */
@OptIn(ExperimentalCoroutinesApi::class)
public class CreateCatalogEntryViewModelTest {

    private val manufacturers = FakeCreateManufacturers()
    private val models = FakeCreateCarModels()
    private val drafts = FakeDraftRepository()
    private val tracker = RecordingOperationTracker()

    @Before
    public fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @After
    public fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun viewModel() = CreateCatalogEntryViewModel(
        createEntry = CreateCatalogEntryUseCase(manufacturers, models),
        carModelRepository = models,
        manufacturerRepository = manufacturers,
        draftRepository = drafts,
        savedStateHandle = SavedStateHandle(),
        operations = tracker,
    )

    @Test
    public fun salvarValidoMantemMesmaCorrelacaoDoInicioAoFim() = runTest {
        val viewModel = viewModel()
        viewModel.onManufacturerChange("Mattel")
        viewModel.onModelChange("Twin Mill")
        viewModel.onScaleChange("1:64")
        advanceUntilIdle()

        viewModel.onSave()
        advanceUntilIdle()

        val started = tracker.records.single { it.outcome == RecordingOperationTracker.Outcome.STARTED }
        val finished = tracker.records.single { it.outcome == RecordingOperationTracker.Outcome.FINISHED }
        assertThat(started.kind).isEqualTo(OperationKind.CATALOG_SAVE)
        assertThat(finished.kind).isEqualTo(OperationKind.CATALOG_SAVE)
        assertThat(finished.correlationId).isEqualTo(started.correlationId)
        assertThat(viewModel.state.value.saving).isFalse()
        assertThat(viewModel.state.value.createdModelId).isEqualTo("cm-1")
        assertThat(drafts.cleared).isAtLeast(1)
    }

    @Test
    public fun falhaDeValidacaoEncerraCorrelacaoComFalhaESemPrenderTela() = runTest {
        val viewModel = viewModel()
        viewModel.onManufacturerChange("   ")
        viewModel.onModelChange("Twin Mill")
        advanceUntilIdle()

        viewModel.onSave()
        advanceUntilIdle()

        val started = tracker.records.single { it.outcome == RecordingOperationTracker.Outcome.STARTED }
        val failed = tracker.records.single { it.outcome == RecordingOperationTracker.Outcome.FAILED }
        assertThat(failed.kind).isEqualTo(OperationKind.CATALOG_SAVE)
        assertThat(failed.correlationId).isEqualTo(started.correlationId)
        assertThat(viewModel.state.value.saving).isFalse()
        assertThat(viewModel.state.value.message).isNotNull()
        assertThat(viewModel.state.value.createdModelId).isNull()
    }

    @Test
    public fun falhaDeArmazenamentoEncerraCorrelacaoComFalha() = runTest {
        models.failWith = DomainError.Storage("disco cheio")
        val viewModel = viewModel()
        viewModel.onManufacturerChange("Mattel")
        viewModel.onModelChange("Bone Shaker")
        advanceUntilIdle()

        viewModel.onSave()
        advanceUntilIdle()

        val started = tracker.records.single { it.outcome == RecordingOperationTracker.Outcome.STARTED }
        val failed = tracker.records.single { it.outcome == RecordingOperationTracker.Outcome.FAILED }
        assertThat(failed.correlationId).isEqualTo(started.correlationId)
        assertThat(viewModel.state.value.saving).isFalse()
        assertThat(viewModel.state.value.message).isNotNull()
    }

    @Test
    public fun toqueRepetidoEnquantoSalvaNaoIniciaSegundaCorrelacao() = runTest {
        val gate = CompletableDeferred<Unit>()
        models.addGate = gate
        val viewModel = viewModel()
        viewModel.onManufacturerChange("Mattel")
        viewModel.onModelChange("Deora II")
        advanceUntilIdle()

        viewModel.onSave()
        viewModel.onSave()

        assertThat(tracker.records.count { it.outcome == RecordingOperationTracker.Outcome.STARTED })
            .isEqualTo(1)

        gate.complete(Unit)
        advanceUntilIdle()

        assertThat(tracker.outcomes(OperationKind.CATALOG_SAVE))
            .containsExactly(
                RecordingOperationTracker.Outcome.STARTED,
                RecordingOperationTracker.Outcome.FINISHED,
            )
    }

    @Test
    public fun doisSalvamentosRecebemCorrelacoesDistintas() = runTest {
        val viewModel = viewModel()
        viewModel.onManufacturerChange("Mattel")
        viewModel.onModelChange("Twin Mill")
        advanceUntilIdle()
        viewModel.onSave()
        advanceUntilIdle()

        viewModel.onModelChange("Bone Shaker")
        viewModel.onSave()
        advanceUntilIdle()

        val startedIds = tracker.records
            .filter { it.outcome == RecordingOperationTracker.Outcome.STARTED }
            .map { it.correlationId }
        assertThat(startedIds).hasSize(2)
        assertThat(startedIds.distinct()).hasSize(2)
    }
}

private class FakeCreateManufacturers : ManufacturerRepository {
    private val now = Instant.parse("2026-12-06T12:00:00Z")
    private var nextId = 1
    private val items = mutableListOf<Manufacturer>()

    override fun observeActive(): Flow<List<Manufacturer>> = flowOf(items.toList())
    override suspend fun findById(id: String): Manufacturer? = items.find { it.id == id }
    override suspend fun findByName(name: String): Manufacturer? =
        items.find { it.name.equals(name, ignoreCase = true) }

    override suspend fun add(name: String, country: String?): DomainResult<Manufacturer> {
        val created = Manufacturer(
            id = "mf-${nextId++}",
            name = name,
            country = country,
            createdAt = now,
            updatedAt = now,
        )
        items += created
        return Result.success(created)
    }

    override suspend fun rename(id: String, name: String): DomainResult<Unit> = Result.success(Unit)
    override suspend fun archive(id: String): DomainResult<Unit> = Result.success(Unit)
}

private class FakeCreateCarModels : CarModelRepository {
    private val now = Instant.parse("2026-12-06T12:00:00Z")
    private var nextId = 1
    private val items = mutableListOf<CarModel>()
    var failWith: DomainError? = null
    var addGate: CompletableDeferred<Unit>? = null

    override fun observeActive(): Flow<List<CarModel>> = flowOf(items.toList())
    override fun observeById(id: String): Flow<CarModel?> = flowOf(items.find { it.id == id })
    override fun observeByManufacturer(manufacturerId: String): Flow<List<CarModel>> =
        flowOf(items.filter { it.manufacturerId == manufacturerId })

    override suspend fun findById(id: String): CarModel? = items.find { it.id == id }

    override suspend fun findByIdentity(
        manufacturerId: String,
        name: String,
        scale: String,
    ): CarModel? = items.find {
        it.manufacturerId == manufacturerId &&
            it.name.equals(name, ignoreCase = true) &&
            it.scale == scale
    }

    override suspend fun add(
        manufacturerId: String,
        name: String,
        scale: String,
        brandId: String?,
        realVehicleId: String?,
    ): DomainResult<CarModel> {
        addGate?.await()
        failWith?.let { return Result.failure(it) }
        val created = CarModel(
            id = "cm-${nextId++}",
            manufacturerId = manufacturerId,
            name = name,
            scale = scale,
            brandId = brandId,
            realVehicleId = realVehicleId,
            createdAt = now,
            updatedAt = now,
        )
        items += created
        return Result.success(created)
    }

    override suspend fun update(
        id: String,
        name: String,
        scale: String,
        bodyType: String?,
        material: String?,
        countryOfManufacture: String?,
        notes: String?,
        realVehicleId: String?,
    ): DomainResult<CarModel> = Result.failure(DomainError.Storage("não usado"))

    override suspend fun archive(id: String): DomainResult<Unit> = Result.success(Unit)
    override fun observeIncomplete(): Flow<List<IncompleteEntry>> = flowOf(emptyList())
}

private class FakeDraftRepository : DraftRepository {
    private val store = mutableMapOf<String, String>()
    var cleared = 0

    override suspend fun saveDraft(key: String, payloadJson: String) {
        store[key] = payloadJson
    }

    override suspend fun getDraft(key: String): String? = store[key]
    override fun observeDraft(key: String): Flow<String?> = flowOf(store[key])
    override suspend fun clearDraft(key: String) {
        cleared++
        store.remove(key)
    }
}
