package br.com.diecastcollector.feature.locations

import androidx.lifecycle.SavedStateHandle
import br.com.diecastcollector.domain.error.DomainError
import br.com.diecastcollector.domain.error.DomainResult
import br.com.diecastcollector.domain.model.Condition
import br.com.diecastcollector.domain.model.Exemplar
import br.com.diecastcollector.domain.model.InventoryItem
import br.com.diecastcollector.domain.model.Location
import br.com.diecastcollector.domain.model.LocationArchivePolicy
import br.com.diecastcollector.domain.model.LocationNode
import br.com.diecastcollector.domain.model.LocationType
import br.com.diecastcollector.domain.model.Movement
import br.com.diecastcollector.domain.model.PackagingCondition
import br.com.diecastcollector.domain.repository.AddExemplarOutcome
import br.com.diecastcollector.domain.repository.ExemplarDependents
import br.com.diecastcollector.domain.repository.ExemplarMoveRequest
import br.com.diecastcollector.domain.repository.ExemplarRepository
import br.com.diecastcollector.domain.repository.NewExemplar
import br.com.diecastcollector.domain.repository.LocationRepository
import br.com.diecastcollector.navigation.RouteArgs
import com.google.common.truth.Truth.assertThat
import java.time.Instant
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Before
import org.junit.Test

/**
 * Harness DESCARTÁVEL da AFTC 041 — Etapa 4: cancelamento no passo de destino e na
 * confirmação (T041-045, T041-046), com fakes em memória. Removido depois da execução.
 */
@OptIn(ExperimentalCoroutinesApi::class)
public class Aftc041Etapa4VmTempTest {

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
    public fun `cancelar escolha do destino volta para selecao`(): Unit = runTest {
        val locations = FakeLocations(
            listOf(loc("loc1", "Caixa 01"), loc("loc2", "Caixa 02")),
            listOf(item("e1", "Porsche 911", "loc1")),
        )
        val exemplars = FakeExemplars()
        val vm = newViewModel(locations, exemplars)
        val collector = launch(dispatcher) { vm.state.collect {} }
        advanceUntilIdle()
        vm.onStartSelection()
        advanceUntilIdle()
        vm.onToggleSelection("e1")
        vm.onQueryChange("porsche")
        vm.onNoteChange("Guardar juntos")
        vm.onMoveClick()
        advanceUntilIdle()
        assertThat(vm.state.value.step).isEqualTo(BatchStep.DESTINATION)
        vm.onDestinationSelected("loc2")
        advanceUntilIdle()

        vm.onBackStep()
        advanceUntilIdle()

        val state = vm.state.value
        assertThat(state.step).isEqualTo(BatchStep.SELECTING)
        assertThat(state.selected.keys).containsExactly("e1")
        assertThat(state.query).isEqualTo("porsche")
        assertThat(state.note).isEqualTo("Guardar juntos")
        assertThat(exemplars.calls).isEqualTo(0)
        collector.cancel()
    }

    @Test
    public fun `cancelar confirmacao volta para destino sem gravar`(): Unit = runTest {
        val locations = FakeLocations(
            listOf(loc("loc1", "Caixa 01"), loc("loc2", "Caixa 02")),
            listOf(item("e1", "Porsche 911", "loc1")),
        )
        val exemplars = FakeExemplars()
        val vm = newViewModel(locations, exemplars)
        val collector = launch(dispatcher) { vm.state.collect {} }
        advanceUntilIdle()
        vm.onStartSelection()
        advanceUntilIdle()
        vm.onToggleSelection("e1")
        vm.onMoveClick()
        vm.onDestinationSelected("loc2")
        vm.onNoteChange("Guardar juntos")
        vm.onContinueToConfirm()
        advanceUntilIdle()
        assertThat(vm.state.value.step).isEqualTo(BatchStep.CONFIRMING)

        vm.onBackStep()
        advanceUntilIdle()

        val state = vm.state.value
        assertThat(state.step).isEqualTo(BatchStep.DESTINATION)
        assertThat(state.selected.keys).containsExactly("e1")
        assertThat(state.destinationId).isEqualTo("loc2")
        assertThat(state.destinationChosen).isTrue()
        assertThat(state.note).isEqualTo("Guardar juntos")
        assertThat(state.executing).isFalse()
        assertThat(exemplars.calls).isEqualTo(0)
        collector.cancel()
    }

    private fun newViewModel(
        locations: FakeLocations,
        exemplars: FakeExemplars = FakeExemplars(),
    ): LocationContentsViewModel = LocationContentsViewModel(
        locations,
        exemplars,
        SavedStateHandle(mapOf(RouteArgs.LOCATION_ID to "loc1")),
    )

    private fun item(
        id: String,
        title: String,
        locationId: String?,
        rowVersion: Long = 0L,
    ): InventoryItem = InventoryItem(
        exemplarId = id,
        variantId = "v-$id",
        title = title,
        internalCode = "HW-$id",
        condition = Condition.LOOSE,
        locationName = locationId,
        locationId = locationId,
        rowVersion = rowVersion,
    )

    private fun loc(id: String, name: String): Location = Location(
        id = id,
        type = LocationType.SHELF,
        name = name,
        parentId = null,
        archivedAt = null,
        createdAt = Instant.parse("2026-01-01T00:00:00Z"),
        updatedAt = Instant.parse("2026-01-01T00:00:00Z"),
    )

    private class FakeLocations(
        initialLocations: List<Location>,
        initialItems: List<InventoryItem>,
    ) : LocationRepository {
        val locations = MutableStateFlow(initialLocations)
        val items = MutableStateFlow(initialItems)

        override fun observeActive(): Flow<List<Location>> =
            locations.map { list -> list.filter { it.archivedAt == null } }

        override fun observeTree(): Flow<List<LocationNode>> = flowOf(emptyList())
        override suspend fun children(parentId: String): List<Location> = emptyList()
        override suspend fun findById(id: String): Location? =
            locations.value.firstOrNull { it.id == id }

        override suspend fun allIncludingArchived(): List<Location> = locations.value
        override suspend fun add(
            type: LocationType,
            name: String,
            parentId: String?,
        ): DomainResult<Location> = Result.failure(UnsupportedOperationException())

        override suspend fun rename(id: String, name: String): DomainResult<Unit> =
            Result.failure(UnsupportedOperationException())

        override suspend fun archive(
            id: String,
            policy: LocationArchivePolicy,
        ): DomainResult<Int> = Result.failure(UnsupportedOperationException())

        override suspend fun movements(exemplarId: String): Flow<List<Movement>> = flowOf(emptyList())
        override fun observeContents(locationId: String): Flow<List<InventoryItem>> = items
    }

    private class FakeExemplars : ExemplarRepository {
        var calls: Int = 0
        override fun observeOwned(): Flow<List<Exemplar>> = flowOf(emptyList())
        override fun observeByVariant(variantId: String): Flow<List<Exemplar>> = flowOf(emptyList())
        override suspend fun findById(id: String): Exemplar? = null
        override suspend fun add(draft: NewExemplar): DomainResult<AddExemplarOutcome> =
            Result.failure(DomainError.NotFound)

        override suspend fun updateDetails(
            id: String,
            condition: Condition,
            packagingCondition: PackagingCondition?,
            notes: String?,
            expectedRowVersion: Long,
        ): DomainResult<Exemplar> = Result.failure(DomainError.NotFound)

        override suspend fun move(
            id: String,
            toLocationId: String?,
            expectedRowVersion: Long,
            note: String?,
        ): DomainResult<Unit> = Result.success(Unit)

        override suspend fun moveMany(
            requests: List<ExemplarMoveRequest>,
            toLocationId: String?,
            note: String?,
        ): DomainResult<Int> {
            calls++
            return Result.success(requests.size)
        }

        override suspend fun reassignVariant(id: String, toVariantId: String): DomainResult<Unit> =
            Result.success(Unit)

        override suspend fun countByVariant(variantId: String): Int = 0
        override suspend fun archive(id: String, expectedRowVersion: Long): DomainResult<Unit> =
            Result.success(Unit)

        override suspend fun dependents(id: String): ExemplarDependents = ExemplarDependents()
        override suspend fun delete(id: String): DomainResult<Unit> = Result.success(Unit)
    }
}
