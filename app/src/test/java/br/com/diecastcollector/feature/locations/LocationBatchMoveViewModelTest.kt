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
import kotlinx.coroutines.CompletableDeferred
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
 * Movimentação em lote: estado e ações do `LocationContentsViewModel` (spec 041; T024, T035,
 * T045, T061). Cobre seleção, pesquisa, destinos, agrupamento de origens, execução única,
 * falhas, reconciliação e persistência do estado.
 */
@OptIn(ExperimentalCoroutinesApi::class)
public class LocationBatchMoveViewModelTest {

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
    public fun `selecao alterna por exemplar e conta os selecionados`(): Unit = runTest {
        val locations = FakeLocations(listOf(loc("loc1", "Caixa 01")), listOf(item("e1", "Porsche 911", "loc1"), item("e2", "Twin Mill", "loc1")))
        val vm = newViewModel(locations)
        val collector = launch(dispatcher) { vm.state.collect {} }
        advanceUntilIdle()

        vm.onStartSelection()
        advanceUntilIdle()
        vm.onToggleSelection("e1")
        vm.onToggleSelection("e2")
        vm.onToggleSelection("e1")
        advanceUntilIdle()

        assertThat(vm.state.value.selectionMode).isTrue()
        assertThat(vm.state.value.selected.keys).containsExactly("e2")
        assertThat(vm.state.value.origins.single().count).isEqualTo(1)
        collector.cancel()
    }

    @Test
    public fun `abrir com mover inicia o modo uma unica vez`(): Unit = runTest {
        val locations = FakeLocations(listOf(loc("loc1", "Caixa 01")), listOf(item("e1", "Porsche 911", "loc1")))
        val handle = SavedStateHandle(
            mapOf(RouteArgs.LOCATION_ID to "loc1", RouteArgs.MOVER to true),
        )
        val vm = newViewModel(locations, savedStateHandle = handle)
        val collector = launch(dispatcher) { vm.state.collect {} }
        advanceUntilIdle()
        assertThat(vm.state.value.selectionMode).isTrue()

        vm.onCancelMode()
        advanceUntilIdle()
        assertThat(vm.state.value.selectionMode).isFalse()

        // Mesmo SavedStateHandle recriado: a flag foi consumida e não reabre o modo.
        val recreated = newViewModel(locations, savedStateHandle = handle)
        val recreatedCollector = launch(dispatcher) { recreated.state.collect {} }
        advanceUntilIdle()
        assertThat(recreated.state.value.selectionMode).isFalse()
        collector.cancel()
        recreatedCollector.cancel()
    }

    @Test
    public fun `abrir com mover em localizacao vazia nao inicia selecao`(): Unit = runTest {
        val locations = FakeLocations(listOf(loc("loc1", "Caixa 01")), emptyList())
        val handle = SavedStateHandle(
            mapOf(RouteArgs.LOCATION_ID to "loc1", RouteArgs.MOVER to true),
        )
        val vm = newViewModel(locations, savedStateHandle = handle)
        val collector = launch(dispatcher) { vm.state.collect {} }
        advanceUntilIdle()

        assertThat(vm.state.value.selectionMode).isFalse()
        assertThat(vm.state.value.items).isEmpty()
        assertThat(handle.get<Boolean>(RouteArgs.MOVER)).isFalse()
        collector.cancel()
    }

    @Test
    public fun `pesquisa preserva selecao e selecionar resultados marca so os visiveis`(): Unit = runTest {
        val items = listOf(
            item("e1", "Porsche 911", "loc1"),
            item("e2", "Twin Mill", "loc1"),
            item("e3", "Deora", "loc1"),
        )
        val locations = FakeLocations(listOf(loc("loc1", "Caixa 01")), items)
        val vm = newViewModel(locations)
        val collector = launch(dispatcher) { vm.state.collect {} }
        advanceUntilIdle()
        vm.onStartSelection()
        advanceUntilIdle()

        vm.onToggleSelection("e1")
        vm.onQueryChange("twin")
        advanceUntilIdle()
        assertThat(vm.state.value.selected.keys).containsExactly("e1")
        assertThat(vm.state.value.visibleItems.map { it.exemplarId }).containsExactly("e2")

        vm.onSelectResults()
        advanceUntilIdle()
        assertThat(vm.state.value.selected.keys).containsExactly("e1", "e2")

        // «Selecionar todos» com pesquisa pede confirmação (D-041-04).
        vm.onSelectAllClick()
        assertThat(vm.state.value.confirmSelectAllOpen).isTrue()
        assertThat(vm.state.value.selected.keys).containsExactly("e1", "e2")
        vm.onConfirmSelectAll()
        advanceUntilIdle()
        assertThat(vm.state.value.confirmSelectAllOpen).isFalse()
        assertThat(vm.state.value.selected.keys).containsExactly("e1", "e2", "e3")

        // Desmarcar todos limpa a seleção e mantém a pesquisa.
        vm.onClearSelection()
        assertThat(vm.state.value.selected).isEmpty()
        assertThat(vm.state.value.query).isEqualTo("twin")

        // Fechar a busca limpa o termo e preserva a seleção.
        vm.onToggleSelection("e1")
        vm.onCloseSearch()
        advanceUntilIdle()
        assertThat(vm.state.value.query).isEmpty()
        assertThat(vm.state.value.searchOpen).isFalse()
        assertThat(vm.state.value.selected.keys).containsExactly("e1")
        collector.cancel()
    }

    @Test
    public fun `desmarcar resultados remove so os visiveis e preserva o resto`(): Unit = runTest {
        val items = listOf(
            item("e1", "Porsche 911", "loc1"),
            item("e2", "Twin Mill", "loc1"),
            item("e3", "Deora", "loc1"),
        )
        val locations = FakeLocations(listOf(loc("loc1", "Caixa 01")), items)
        val vm = newViewModel(locations)
        val collector = launch(dispatcher) { vm.state.collect {} }
        advanceUntilIdle()
        vm.onStartSelection()
        advanceUntilIdle()
        vm.onToggleSelection("e1")
        vm.onToggleSelection("e2")
        vm.onToggleSelection("e3")
        vm.onQueryChange("twin")
        advanceUntilIdle()
        assertThat(vm.state.value.visibleItems.map { it.exemplarId }).containsExactly("e2")

        vm.onClearResults()
        advanceUntilIdle()
        assertThat(vm.state.value.selected.keys).containsExactly("e1", "e3")
        assertThat(vm.state.value.query).isEqualTo("twin")
        collector.cancel()
    }

    @Test
    public fun `destino exige escolha explicita incluindo sem localizacao`(): Unit = runTest {
        val locations = FakeLocations(listOf(loc("loc1", "Caixa 01")), listOf(item("e1", "Porsche 911", "loc1")))
        val vm = newViewModel(locations)
        val collector = launch(dispatcher) { vm.state.collect {} }
        advanceUntilIdle()
        vm.onStartSelection()
        advanceUntilIdle()
        vm.onToggleSelection("e1")

        vm.onMoveClick()
        advanceUntilIdle()
        assertThat(vm.state.value.step).isEqualTo(BatchStep.DESTINATION)

        vm.onContinueToConfirm()
        advanceUntilIdle()
        assertThat(vm.state.value.step).isEqualTo(BatchStep.DESTINATION)
        assertThat(vm.state.value.validation).isEqualTo(BatchValidation.DESTINATION_REQUIRED)

        // «Sem localização» é escolha explícita válida (D-041-05).
        vm.onDestinationSelected(null)
        vm.onContinueToConfirm()
        advanceUntilIdle()
        assertThat(vm.state.value.validation).isNull()
        assertThat(vm.state.value.step).isEqualTo(BatchStep.CONFIRMING)
        collector.cancel()
    }

    @Test
    public fun `destino igual a origem real bloqueia e desmarcar no destino resolve`(): Unit = runTest {
        val locations = FakeLocations(
            listOf(loc("loc1", "Caixa 01"), loc("loc2", "Caixa 02")),
            listOf(item("e1", "Porsche 911", "loc1"), item("e2", "Twin Mill", "loc2")),
        )
        val vm = newViewModel(locations)
        val collector = launch(dispatcher) { vm.state.collect {} }
        advanceUntilIdle()
        vm.onStartSelection()
        advanceUntilIdle()
        vm.onToggleSelection("e1")
        vm.onToggleSelection("e2")
        vm.onMoveClick()
        vm.onDestinationSelected("loc2")
        vm.onContinueToConfirm()
        advanceUntilIdle()

        assertThat(vm.state.value.validation).isEqualTo(BatchValidation.SAME_ORIGIN)
        assertThat(vm.state.value.selectedAtDestinationCount).isEqualTo(1)
        assertThat(vm.state.value.step).isEqualTo(BatchStep.DESTINATION)

        vm.onUnselectAtDestination()
        advanceUntilIdle()
        assertThat(vm.state.value.selected.keys).containsExactly("e1")
        assertThat(vm.state.value.selectedAtDestinationCount).isEqualTo(0)
        assertThat(vm.state.value.validation).isNull()

        vm.onContinueToConfirm()
        advanceUntilIdle()
        assertThat(vm.state.value.step).isEqualTo(BatchStep.CONFIRMING)
        collector.cancel()
    }

    @Test
    public fun `confirmar chama moveMany uma vez e limpa o modo com mensagem de sucesso`(): Unit =
        runTest {
            val locations = FakeLocations(
                listOf(loc("loc1", "Caixa 01"), loc("loc2", "Caixa Preta - 02")),
                listOf(item("e1", "Porsche 911", "loc1", 3L)),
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
            vm.onNoteChange("  Reorganização  ")
            vm.onContinueToConfirm()
            vm.onConfirm()
            advanceUntilIdle()

            assertThat(exemplars.calls).isEqualTo(1)
            assertThat(exemplars.lastRequests).containsExactly(ExemplarMoveRequest("e1", 3L))
            assertThat(exemplars.lastDestination).isEqualTo("loc2")
            assertThat(exemplars.lastNote).isEqualTo("  Reorganização  ")
            val state = vm.state.value
            assertThat(state.selectionMode).isFalse()
            assertThat(state.selected).isEmpty()
            assertThat(state.note).isEmpty()
            assertThat(state.message)
                .isEqualTo(BatchMessage.Success(1, "loc2", "Caixa Preta - 02"))
            collector.cancel()
        }

    @Test
    public fun `toque duplo durante a execucao nao dispara segunda chamada`(): Unit = runTest {
        val locations = FakeLocations(
            listOf(loc("loc1", "Caixa 01"), loc("loc2", "Caixa 02")),
            listOf(item("e1", "Porsche 911", "loc1")),
        )
        val exemplars = FakeExemplars()
        val gate = CompletableDeferred<Unit>()
        exemplars.gate = gate
        val vm = newViewModel(locations, exemplars)
        val collector = launch(dispatcher) { vm.state.collect {} }
        advanceUntilIdle()
        vm.onStartSelection()
        advanceUntilIdle()
        vm.onToggleSelection("e1")
        vm.onMoveClick()
        vm.onDestinationSelected("loc2")
        vm.onContinueToConfirm()

        vm.onConfirm()
        vm.onConfirm()
        advanceUntilIdle()
        assertThat(vm.state.value.executing).isTrue()
        assertThat(exemplars.calls).isEqualTo(1)

        gate.complete(Unit)
        advanceUntilIdle()
        assertThat(vm.state.value.executing).isFalse()
        assertThat(vm.state.value.selectionMode).isFalse()
        assertThat(exemplars.calls).isEqualTo(1)
        collector.cancel()
    }

    @Test
    public fun `falha preserva a selecao e mostra a causa acionavel`(): Unit = runTest {
        val locations = FakeLocations(
            listOf(loc("loc1", "Caixa 01"), loc("loc2", "Caixa 02")),
            listOf(item("e1", "Porsche 911", "loc1")),
        )
        val exemplars = FakeExemplars().apply { failure = DomainError.StaleWrite }
        val vm = newViewModel(locations, exemplars)
        val collector = launch(dispatcher) { vm.state.collect {} }
        advanceUntilIdle()
        vm.onStartSelection()
        advanceUntilIdle()
        vm.onToggleSelection("e1")
        vm.onMoveClick()
        vm.onDestinationSelected("loc2")
        vm.onContinueToConfirm()
        vm.onConfirm()
        advanceUntilIdle()

        val state = vm.state.value
        assertThat(state.selectionMode).isTrue()
        assertThat(state.selected.keys).containsExactly("e1")
        assertThat(state.step).isEqualTo(BatchStep.SELECTING)
        assertThat(state.executing).isFalse()
        assertThat(state.message).isEqualTo(BatchMessage.Error(BatchErrorKind.ITEM_CHANGED))
        collector.cancel()
    }

    @Test
    public fun `reconciliacao sinaliza item alterado e bloqueia o avanco`(): Unit = runTest {
        val locations = FakeLocations(
            listOf(loc("loc1", "Caixa 01")),
            listOf(item("e1", "Porsche 911", "loc1", 0L)),
        )
        val vm = newViewModel(locations)
        val collector = launch(dispatcher) { vm.state.collect {} }
        advanceUntilIdle()
        vm.onStartSelection()
        advanceUntilIdle()
        vm.onToggleSelection("e1")

        // Outra tela alterou o exemplar: versão mudou.
        locations.items.value = listOf(item("e1", "Porsche 911", "loc1", 1L))
        advanceUntilIdle()
        assertThat(vm.state.value.invalidSelected).containsExactly("e1")

        vm.onMoveClick()
        advanceUntilIdle()
        assertThat(vm.state.value.step).isEqualTo(BatchStep.SELECTING)
        assertThat(vm.state.value.validation).isEqualTo(BatchValidation.UNAVAILABLE_ITEMS)

        vm.onRemoveInvalidSelection()
        advanceUntilIdle()
        assertThat(vm.state.value.selected).isEmpty()
        collector.cancel()
    }

    @Test
    public fun `origens agrupadas incluem sublocalizacao e sem localizacao`(): Unit = runTest {
        val locations = FakeLocations(
            listOf(
                loc("root", "Estante"),
                loc("sub", "Prateleira 1", parentId = "root"),
            ),
            listOf(
                item("e1", "Porsche 911", "root"),
                item("e2", "Twin Mill", "sub"),
                item("e3", "Deora", null),
            ),
        )
        val vm = newViewModel(locations)
        val collector = launch(dispatcher) { vm.state.collect {} }
        advanceUntilIdle()
        vm.onStartSelection()
        advanceUntilIdle()
        vm.onToggleSelection("e1")
        vm.onToggleSelection("e2")
        vm.onToggleSelection("e3")
        advanceUntilIdle()

        val origins = vm.state.value.origins
        assertThat(origins.map { it.locationId }).containsExactly("root", "sub", null).inOrder()
        assertThat(origins.map { it.count }).containsExactly(1, 1, 1).inOrder()
        assertThat(origins[1].label).isEqualTo("Estante / Prateleira 1")
        assertThat(origins.last().label).isNull()
        collector.cancel()
    }

    @Test
    public fun `cancelar o modo limpa a selecao e preserva a pesquisa`(): Unit = runTest {
        val locations = FakeLocations(listOf(loc("loc1", "Caixa 01")), listOf(item("e1", "Porsche 911", "loc1")))
        val vm = newViewModel(locations)
        val collector = launch(dispatcher) { vm.state.collect {} }
        advanceUntilIdle()
        vm.onStartSelection()
        advanceUntilIdle()
        vm.onToggleSelection("e1")
        vm.onQueryChange("porsche")
        vm.onCancelMode()
        advanceUntilIdle()

        assertThat(vm.state.value.selectionMode).isFalse()
        assertThat(vm.state.value.selected).isEmpty()
        assertThat(vm.state.value.query).isEqualTo("porsche")
        collector.cancel()
    }

    @Test
    public fun `selecao e passo sobrevivem a recriacao do estado`(): Unit = runTest {
        val locations = FakeLocations(
            listOf(loc("loc1", "Caixa 01"), loc("loc2", "Caixa 02")),
            listOf(item("e1", "Porsche 911", "loc1")),
        )
        val handle = SavedStateHandle(mapOf(RouteArgs.LOCATION_ID to "loc1"))
        val vm = newViewModel(locations, savedStateHandle = handle)
        val collector = launch(dispatcher) { vm.state.collect {} }
        advanceUntilIdle()
        vm.onStartSelection()
        advanceUntilIdle()
        vm.onToggleSelection("e1")
        vm.onMoveClick()
        vm.onDestinationSelected("loc2")
        vm.onNoteChange("Guardar juntos")
        advanceUntilIdle()

        val restored = newViewModel(locations, savedStateHandle = handle)
        val restoredCollector = launch(dispatcher) { restored.state.collect {} }
        advanceUntilIdle()
        val state = restored.state.value
        assertThat(state.selectionMode).isTrue()
        assertThat(state.step).isEqualTo(BatchStep.DESTINATION)
        assertThat(state.selected.keys).containsExactly("e1")
        assertThat(state.destinationChosen).isTrue()
        assertThat(state.destinationId).isEqualTo("loc2")
        assertThat(state.note).isEqualTo("Guardar juntos")
        collector.cancel()
        restoredCollector.cancel()
    }

    @Test
    public fun `falha de destino inexistente limpa o destino escolhido`(): Unit = runTest {
        val locations = FakeLocations(
            listOf(loc("loc1", "Caixa 01")),
            listOf(item("e1", "Porsche 911", "loc1")),
        )
        val exemplars = FakeExemplars().apply { failure = DomainError.NotFound }
        val vm = newViewModel(locations, exemplars)
        val collector = launch(dispatcher) { vm.state.collect {} }
        advanceUntilIdle()
        vm.onStartSelection()
        advanceUntilIdle()
        vm.onToggleSelection("e1")
        vm.onMoveClick()
        vm.onDestinationSelected("ghost")
        vm.onContinueToConfirm()
        vm.onConfirm()
        advanceUntilIdle()

        val state = vm.state.value
        assertThat(state.message)
            .isEqualTo(BatchMessage.Error(BatchErrorKind.DESTINATION_MISSING))
        assertThat(state.destinationChosen).isFalse()
        assertThat(state.destinationId).isNull()
        assertThat(state.selectionMode).isTrue()
        collector.cancel()
    }

    @Test
    public fun `volume de cem quinhentos e mil exemplares confirma em um unico lote`(): Unit = runTest {
        listOf(100, 500, 1000).forEach { total ->
            val items = (0 until total).map { item("v$it", "Modelo $it", "loc1") }
            val locations = FakeLocations(
                listOf(loc("loc1", "Caixa 01"), loc("loc2", "Caixa 02")),
                items,
            )
            val exemplars = FakeExemplars()
            val vm = newViewModel(locations, exemplars)
            val collector = launch(dispatcher) { vm.state.collect {} }
            advanceUntilIdle()
            vm.onStartSelection()
            advanceUntilIdle()
            vm.onSelectAllClick()
            advanceUntilIdle()
            assertThat(vm.state.value.selected.size).isEqualTo(total)
            vm.onMoveClick()
            vm.onDestinationSelected("loc2")
            vm.onContinueToConfirm()
            assertThat(vm.state.value.step).isEqualTo(BatchStep.CONFIRMING)
            vm.onConfirm()
            advanceUntilIdle()

            assertThat(exemplars.calls).isEqualTo(1)
            assertThat(exemplars.lastRequests?.size).isEqualTo(total)
            assertThat(exemplars.lastRequests?.map { it.exemplarId }?.toSet()).hasSize(total)
            assertThat(exemplars.lastDestination).isEqualTo("loc2")
            assertThat(vm.state.value.selectionMode).isFalse()
            assertThat(vm.state.value.message)
                .isEqualTo(BatchMessage.Success(total, "loc2", "Caixa 02"))
            collector.cancel()
        }
    }

    private fun newViewModel(
        locations: FakeLocations,
        exemplars: FakeExemplars = FakeExemplars(),
        savedStateHandle: SavedStateHandle = SavedStateHandle(
            mapOf(RouteArgs.LOCATION_ID to "loc1"),
        ),
    ): LocationContentsViewModel = LocationContentsViewModel(locations, exemplars, savedStateHandle)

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

    private fun loc(
        id: String,
        name: String,
        parentId: String? = null,
        archived: Boolean = false,
    ): Location = Location(
        id = id,
        type = LocationType.SHELF,
        name = name,
        parentId = parentId,
        archivedAt = if (archived) Instant.parse("2026-01-02T00:00:00Z") else null,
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
        var lastRequests: List<ExemplarMoveRequest>? = null
        var lastDestination: String? = null
        var lastNote: String? = null
        var failure: DomainError? = null
        var gate: CompletableDeferred<Unit>? = null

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
            lastRequests = requests
            lastDestination = toLocationId
            lastNote = note
            gate?.await()
            return failure?.let { Result.failure(it) } ?: Result.success(requests.size)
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
