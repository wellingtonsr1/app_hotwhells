package br.com.diecastcollector.feature.locations

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import br.com.diecastcollector.domain.error.DomainError
import br.com.diecastcollector.domain.model.InventoryItem
import br.com.diecastcollector.domain.model.Location
import br.com.diecastcollector.domain.repository.ExemplarMoveRequest
import br.com.diecastcollector.domain.repository.ExemplarRepository
import br.com.diecastcollector.domain.repository.LocationRepository
import br.com.diecastcollector.navigation.RouteArgs
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Passo do fluxo de movimentação em lote: seleção → destino/observação → confirmação. */
public enum class BatchStep { SELECTING, DESTINATION, CONFIRMING }

/** Avisos de validação inline do fluxo (mapeados para texto na tela). */
public enum class BatchValidation { DESTINATION_REQUIRED, SAME_ORIGIN, UNAVAILABLE_ITEMS }

/** Causa acionável de falha do lote (texto pt-BR na tela, sem exceção técnica). */
public enum class BatchErrorKind {
    EMPTY,
    DUPLICATES,
    DESTINATION_MISSING,
    DESTINATION_ARCHIVED,
    ITEM_MISSING,
    ITEM_CHANGED,
    UNAVAILABLE,
    SAME_ORIGIN,
    FAILED,
}

/** Mensagem única exibida em snackbar e consumida pela tela. */
public sealed interface BatchMessage {
    public data class Success(
        val count: Int,
        val destinationId: String?,
        val destinationName: String?,
    ) : BatchMessage

    public data class Error(val kind: BatchErrorKind) : BatchMessage
}

public data class LocationContentsUiState(
    val loading: Boolean = true,
    val locationId: String = "",
    val name: String = "",
    val items: List<InventoryItem> = emptyList(),
    /** Arquivada: o conteúdo continua visível e a tela informa a situação (RN-08). */
    val archived: Boolean = false,
    /** Modo de seleção em lote ativo na mesma tela (FR-811; D-041-02). */
    val selectionMode: Boolean = false,
    val step: BatchStep = BatchStep.SELECTING,
    val query: String = "",
    val searchOpen: Boolean = false,
    /** Itens exibidos para o termo atual (fonte única do filtro; a tela não refiltra). */
    val visibleItems: List<InventoryItem> = emptyList(),
    /** Selecionados por ID, com origem real e versão lidas no momento da escolha. */
    val selected: Map<String, SelectedItem> = emptyMap(),
    /** Selecionados que saíram do escopo ou mudaram de origem/versão (FR-837). */
    val invalidSelected: Set<String> = emptySet(),
    /** Opções de destino ativas com caminho hierárquico (D-041-07). */
    val destinationOptions: List<LocationOption> = emptyList(),
    /** Rótulo hierárquico de cada localização conhecida (ativas e arquivadas). */
    val locationLabels: Map<String, String> = emptyMap(),
    val destinationChosen: Boolean = false,
    val destinationId: String? = null,
    val note: String = "",
    val executing: Boolean = false,
    val validation: BatchValidation? = null,
    val confirmSelectAllOpen: Boolean = false,
    /** Selecionados que já estão no destino escolhido (aviso D-041-06). */
    val selectedAtDestinationCount: Int = 0,
    /** Origens agrupadas para o resumo da confirmação. */
    val origins: List<BatchOrigin> = emptyList(),
    /** Há seleção ou observação que seriam descartadas ao sair do modo. */
    val hasPendingInput: Boolean = false,
    val message: BatchMessage? = null,
)

/**
 * Inventário por localização (T106, FR-094–FR-095) e movimentação em lote (spec 041).
 *
 * É a fonte de verdade da tela e do modo de seleção (data-contract §5): a consulta já
 * desce a hierarquia; o lote vive no mesmo estado, sem rota nova, e a seleção guarda a
 * origem real e a versão de cada exemplar para a operação atômica (`moveMany`).
 */
@HiltViewModel
public class LocationContentsViewModel @Inject constructor(
    private val locations: LocationRepository,
    private val exemplars: ExemplarRepository,
    private val savedStateHandle: SavedStateHandle,
) : ViewModel() {

    private val locationId: String = savedStateHandle
        .get<String>(RouteArgs.LOCATION_ID)
        .orEmpty()

    private val session = MutableStateFlow(BatchSession())
    private val latestItems = MutableStateFlow<List<InventoryItem>>(emptyList())
    private val allLocations = MutableStateFlow<List<Location>>(emptyList())
    private var pendingMoveEntry: Boolean = false

    init {
        restoreSession()
        // `mover=true` (menu do cartão na árvore) entra no modo uma única vez, mas só
        // quando há exemplares no escopo (BR-824): em localização vazia o modo não abre.
        // A flag é consumida para não reabrir o modo depois de cancelar (ui-contract).
        pendingMoveEntry = savedStateHandle.get<Boolean>(RouteArgs.MOVER) == true
        if (pendingMoveEntry) {
            savedStateHandle[RouteArgs.MOVER] = false
        }
        viewModelScope.launch {
            locations.observeContents(locationId).collect { items ->
                latestItems.value = items
                if (pendingMoveEntry && !session.value.selectionMode) {
                    pendingMoveEntry = false
                    if (items.isNotEmpty()) startSelection()
                }
            }
        }
        if (session.value.selectionMode) refreshLocations()
    }

    public val state: StateFlow<LocationContentsUiState> = combine(
        locations.observeActive(),
        latestItems,
        // A localização pode estar arquivada: `observeActive` não a trás, então o nome e a
        // situação vêm da leitura direta (abertura pela leitura de etiqueta, T039).
        flow { emit(locations.findById(locationId)) },
        session,
        allLocations,
    ) { active, items, local, s, known ->
        val labels = locationLabelsById(known.ifEmpty { active + listOfNotNull(local) })
        LocationContentsUiState(
            loading = false,
            locationId = locationId,
            name = local?.name ?: active.firstOrNull { it.id == locationId }?.name.orEmpty(),
            items = items,
            archived = local?.archivedAt != null,
            selectionMode = s.selectionMode,
            step = s.step,
            query = s.query,
            searchOpen = s.searchOpen,
            visibleItems = visibleItems(items, s.query),
            selected = s.selected,
            invalidSelected = if (s.selectionMode) invalidSelectedIds(s.selected, items) else emptySet(),
            destinationOptions = destinationOptions(active),
            locationLabels = labels,
            destinationChosen = s.destinationChosen,
            destinationId = s.destinationId,
            note = s.note,
            executing = s.executing,
            validation = s.validation,
            confirmSelectAllOpen = s.confirmSelectAllOpen,
            selectedAtDestinationCount = selectedAtDestinationCount(s.selected.values, s.destinationId),
            origins = groupSelectionByOrigin(s.selected.values) { id -> labels[id] },
            hasPendingInput = s.selected.isNotEmpty() || s.note.isNotBlank(),
            message = s.message,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
        initialValue = LocationContentsUiState(locationId = locationId),
    )

    /** Entra no modo de seleção pelo botão «Mover exemplares» do detalhe. */
    public fun onStartSelection() {
        if (session.value.selectionMode || session.value.executing) return
        startSelection()
    }

    private fun startSelection() {
        refreshLocations()
        updateSession {
            it.copy(
                selectionMode = true,
                step = BatchStep.SELECTING,
                selected = emptyMap(),
                destinationChosen = false,
                destinationId = null,
                note = "",
                executing = false,
                validation = null,
                confirmSelectAllOpen = false,
            )
        }
    }

    /** Sai do modo (após confirmação de descarte, se houver dados a perder). Mantém a pesquisa. */
    public fun onCancelMode() {
        if (session.value.executing) return
        updateSession {
            it.copy(
                selectionMode = false,
                step = BatchStep.SELECTING,
                selected = emptyMap(),
                destinationChosen = false,
                destinationId = null,
                note = "",
                executing = false,
                validation = null,
                confirmSelectAllOpen = false,
            )
        }
    }

    /**
     * Alterna a seleção só daquele exemplar (FR-811; clarificação 2026-12-31).
     * No modo de seleção a linha não abre a ficha; fora do modo a tela nem chama esta ação.
     * Um item selecionado que saiu da lista ainda pode ser removido pelo ID.
     */
    public fun onToggleSelection(exemplarId: String) {
        val s = session.value
        if (!s.selectionMode || s.executing) return
        val item = latestItems.value.firstOrNull { it.exemplarId == exemplarId }
        val next = if (s.selected.containsKey(exemplarId)) {
            s.selected - exemplarId
        } else if (item != null) {
            s.selected + (exemplarId to SelectedItem(exemplarId, item.locationId, item.rowVersion))
        } else {
            return
        }
        updateSession { it.copy(selected = next, validation = null) }
    }

    public fun onQueryChange(query: String) {
        updateSession { it.copy(query = query) }
    }

    public fun onSearchOpen() {
        updateSession { it.copy(searchOpen = true) }
    }

    /** Fecha a busca e limpa o termo; a seleção permanece (ui-contract «Pesquisa»). */
    public fun onCloseSearch() {
        updateSession { it.copy(query = "", searchOpen = false) }
    }

    public fun onClearSearch() {
        updateSession { it.copy(query = "") }
    }

    /** «Selecionar resultados (N)»: marca só os exibidos, preservando as seleções anteriores. */
    public fun onSelectResults() {
        val s = session.value
        if (!s.selectionMode || s.executing) return
        val shown = visibleItems(latestItems.value, s.query)
        updateSession { it.copy(selected = withItems(s.selected, shown), validation = null) }
    }

    /** «Desmarcar resultados (N)»: remove da seleção só os itens exibidos pela pesquisa. */
    public fun onClearResults() {
        val s = session.value
        if (!s.selectionMode || s.executing) return
        val shownIds = visibleItems(latestItems.value, s.query)
            .mapTo(mutableSetOf()) { it.exemplarId }
        updateSession { it.copy(selected = s.selected - shownIds, validation = null) }
    }

    /** «Selecionar todos (M)»: marca todo o escopo; sob pesquisa pede confirmação (D-041-04). */
    public fun onSelectAllClick() {
        val s = session.value
        if (!s.selectionMode || s.executing) return
        if (s.query.isBlank()) {
            selectAllItems()
        } else {
            updateSession { it.copy(confirmSelectAllOpen = true) }
        }
    }

    public fun onDismissSelectAll() {
        updateSession { it.copy(confirmSelectAllOpen = false) }
    }

    public fun onConfirmSelectAll() {
        if (!session.value.selectionMode || session.value.executing) return
        updateSession { it.copy(confirmSelectAllOpen = false) }
        selectAllItems()
    }

    /** «Desmarcar todos»: limpa a seleção e mantém a pesquisa; não sai do modo. */
    public fun onClearSelection() {
        val s = session.value
        if (!s.selectionMode || s.executing) return
        updateSession { it.copy(selected = emptyMap(), validation = null) }
    }

    /** Remove da seleção os itens que saíram do escopo ou mudaram (FR-837). */
    public fun onRemoveInvalidSelection() {
        val s = session.value
        if (!s.selectionMode || s.executing) return
        val invalid = invalidSelectedIds(s.selected, latestItems.value)
        updateSession { it.copy(selected = s.selected - invalid, validation = null) }
    }

    /** Botão principal «Mover N exemplares»: valida e abre a etapa de destino. */
    public fun onMoveClick() {
        val s = session.value
        if (!s.selectionMode || s.executing || s.selected.isEmpty()) return
        if (invalidSelectedIds(s.selected, latestItems.value).isNotEmpty()) {
            updateSession { it.copy(validation = BatchValidation.UNAVAILABLE_ITEMS) }
            return
        }
        updateSession { it.copy(step = BatchStep.DESTINATION, validation = null) }
    }

    /** Destino escolhido explicitamente; `null` é «Sem localização» (D-041-05). */
    public fun onDestinationSelected(destinationId: String?) {
        val s = session.value
        if (!s.selectionMode || s.executing) return
        updateSession {
            it.copy(destinationChosen = true, destinationId = destinationId, validation = null)
        }
    }

    public fun onNoteChange(note: String) {
        val s = session.value
        if (!s.selectionMode || s.executing) return
        updateSession { it.copy(note = note) }
    }

    /** Cancelar no sheet/confirmação volta um passo preservando seleção, pesquisa e observação. */
    public fun onBackStep() {
        val s = session.value
        if (!s.selectionMode || s.executing) return
        val previous = when (s.step) {
            BatchStep.CONFIRMING -> BatchStep.DESTINATION
            BatchStep.DESTINATION -> BatchStep.SELECTING
            BatchStep.SELECTING -> BatchStep.SELECTING
        }
        updateSession { it.copy(step = previous, validation = null, confirmSelectAllOpen = false) }
    }

    /** Ação «Desmarcar exemplares já no destino» (D-041-06). */
    public fun onUnselectAtDestination() {
        val s = session.value
        if (!s.selectionMode || s.executing) return
        val destinationId = s.destinationId ?: return
        updateSession {
            it.copy(
                selected = it.selected.filterValues { choice -> choice.locationId != destinationId },
                validation = null,
            )
        }
    }

    /** «Continuar» no sheet: valida e abre a confirmação; qualquer pendência bloqueia. */
    public fun onContinueToConfirm() {
        val s = session.value
        if (!s.selectionMode || s.executing) return
        if (s.selected.isEmpty()) {
            updateSession { it.copy(step = BatchStep.SELECTING) }
            return
        }
        if (invalidSelectedIds(s.selected, latestItems.value).isNotEmpty()) {
            updateSession { it.copy(validation = BatchValidation.UNAVAILABLE_ITEMS) }
            return
        }
        if (!s.destinationChosen) {
            updateSession { it.copy(validation = BatchValidation.DESTINATION_REQUIRED) }
            return
        }
        if (selectedAtDestinationCount(s.selected.values, s.destinationId) > 0) {
            updateSession { it.copy(validation = BatchValidation.SAME_ORIGIN) }
            return
        }
        updateSession { it.copy(step = BatchStep.CONFIRMING, validation = null) }
    }

    /**
     * «Confirmar movimentação»: chama `moveMany` uma única vez (data-contract §5).
     * Enquanto executa, novas chamadas são ignoradas; sucesso encerra o modo; falha
     * preserva a seleção e mostra a causa acionável.
     */
    public fun onConfirm() {
        val s = session.value
        if (!s.selectionMode || s.executing || s.step != BatchStep.CONFIRMING ||
            s.selected.isEmpty() || !s.destinationChosen
        ) {
            return
        }
        if (invalidSelectedIds(s.selected, latestItems.value).isNotEmpty()) {
            updateSession { it.copy(step = BatchStep.SELECTING, validation = BatchValidation.UNAVAILABLE_ITEMS) }
            return
        }
        if (selectedAtDestinationCount(s.selected.values, s.destinationId) > 0) {
            updateSession { it.copy(step = BatchStep.DESTINATION, validation = BatchValidation.SAME_ORIGIN) }
            return
        }
        val requests = s.selected.values.map { ExemplarMoveRequest(it.exemplarId, it.rowVersion) }
        val destinationId = s.destinationId
        val note = s.note
        updateSession { it.copy(executing = true, validation = null) }
        viewModelScope.launch {
            val result = exemplars.moveMany(requests, destinationId, note)
            result.fold(
                onSuccess = { count ->
                    val name = destinationId?.let { id -> locationLabelsById(allLocations.value)[id] ?: id }
                    updateSession {
                        it.copy(
                            selectionMode = false,
                            step = BatchStep.SELECTING,
                            selected = emptyMap(),
                            destinationChosen = false,
                            destinationId = null,
                            note = "",
                            executing = false,
                            validation = null,
                            confirmSelectAllOpen = false,
                            message = BatchMessage.Success(count, destinationId, name),
                        )
                    }
                },
                onFailure = { error ->
                    val kind = classifyFailure(error, destinationId)
                    val destinationStillValid =
                        kind != BatchErrorKind.DESTINATION_MISSING && kind != BatchErrorKind.DESTINATION_ARCHIVED
                    updateSession {
                        it.copy(
                            step = BatchStep.SELECTING,
                            executing = false,
                            validation = null,
                            destinationChosen = if (destinationStillValid) it.destinationChosen else false,
                            destinationId = if (destinationStillValid) it.destinationId else null,
                            message = BatchMessage.Error(kind),
                        )
                    }
                },
            )
        }
    }

    /** Mensagem consumida pela tela (snackbar). */
    public fun onMessageShown() {
        if (session.value.message == null) return
        session.value = session.value.copy(message = null)
    }

    private fun selectAllItems() {
        val s = session.value
        updateSession { it.copy(selected = withItems(s.selected, latestItems.value), validation = null) }
    }

    private fun withItems(
        selected: Map<String, SelectedItem>,
        items: List<InventoryItem>,
    ): Map<String, SelectedItem> {
        val next = LinkedHashMap(selected)
        items.forEach { item ->
            next[item.exemplarId] = SelectedItem(item.exemplarId, item.locationId, item.rowVersion)
        }
        return next
    }

    private suspend fun classifyFailure(error: Throwable, destinationId: String?): BatchErrorKind {
        val destination = destinationId?.let { id -> runCatching { locations.findById(id) }.getOrNull() }
        return when (error) {
            is DomainError.StaleWrite -> BatchErrorKind.ITEM_CHANGED
            is DomainError.NotFound -> if (destinationId != null && destination == null) {
                BatchErrorKind.DESTINATION_MISSING
            } else {
                BatchErrorKind.ITEM_MISSING
            }
            is DomainError.Blocked -> BatchErrorKind.UNAVAILABLE
            is DomainError.Validation -> {
                val reason = error.reason
                when {
                    reason.contains("Nenhum exemplar", ignoreCase = true) -> BatchErrorKind.EMPTY
                    reason.contains("repetidos", ignoreCase = true) -> BatchErrorKind.DUPLICATES
                    reason.contains("arquivada", ignoreCase = true) || destination?.archivedAt != null ->
                        BatchErrorKind.DESTINATION_ARCHIVED
                    reason.contains("não estão disponíveis", ignoreCase = true) -> BatchErrorKind.UNAVAILABLE
                    reason.contains("já estão na localização de destino", ignoreCase = true) ->
                        BatchErrorKind.SAME_ORIGIN
                    else -> BatchErrorKind.FAILED
                }
            }
            else -> BatchErrorKind.FAILED
        }
    }

    private fun refreshLocations() {
        viewModelScope.launch {
            allLocations.value = locations.allIncludingArchived()
        }
    }

    private fun updateSession(transform: (BatchSession) -> BatchSession) {
        val updated = transform(session.value)
        session.value = updated
        persistSession(updated)
    }

    // Rotação/recriação: só o estado de sessão sobrevive; `executing` não é restaurado
    // como «em andamento» (o banco reflete o resultado real) — data-contract §5.
    private fun persistSession(s: BatchSession) {
        savedStateHandle[KEY_MODE] = s.selectionMode
        savedStateHandle[KEY_STEP] = s.step.name
        savedStateHandle[KEY_QUERY] = s.query
        savedStateHandle[KEY_SEARCH_OPEN] = s.searchOpen
        savedStateHandle[KEY_SELECTED] = encodeBatchSelection(s.selected)
        savedStateHandle[KEY_DESTINATION_CHOSEN] = s.destinationChosen
        savedStateHandle[KEY_DESTINATION] = s.destinationId
        savedStateHandle[KEY_NOTE] = s.note
    }

    private fun restoreSession() {
        val stepName = savedStateHandle.get<String>(KEY_STEP)
        val restored = BatchSession(
            selectionMode = savedStateHandle.get<Boolean>(KEY_MODE) ?: false,
            step = BatchStep.values().firstOrNull { it.name == stepName } ?: BatchStep.SELECTING,
            query = savedStateHandle.get<String>(KEY_QUERY) ?: "",
            searchOpen = savedStateHandle.get<Boolean>(KEY_SEARCH_OPEN) ?: false,
            selected = decodeBatchSelection(savedStateHandle.get<String>(KEY_SELECTED)),
            destinationChosen = savedStateHandle.get<Boolean>(KEY_DESTINATION_CHOSEN) ?: false,
            destinationId = savedStateHandle.get<String>(KEY_DESTINATION),
            note = savedStateHandle.get<String>(KEY_NOTE) ?: "",
        )
        session.value = if (restored.selectionMode) {
            restored
        } else {
            BatchSession(query = restored.query, searchOpen = restored.searchOpen)
        }
    }

    private data class BatchSession(
        val selectionMode: Boolean = false,
        val step: BatchStep = BatchStep.SELECTING,
        val query: String = "",
        val searchOpen: Boolean = false,
        val selected: Map<String, SelectedItem> = emptyMap(),
        val destinationChosen: Boolean = false,
        val destinationId: String? = null,
        val note: String = "",
        val executing: Boolean = false,
        val validation: BatchValidation? = null,
        val confirmSelectAllOpen: Boolean = false,
        val message: BatchMessage? = null,
    )

    private companion object {
        const val STOP_TIMEOUT_MS = 5_000L
        const val KEY_MODE = "batch_selection_mode"
        const val KEY_STEP = "batch_step"
        const val KEY_QUERY = "batch_query"
        const val KEY_SEARCH_OPEN = "batch_search_open"
        const val KEY_SELECTED = "batch_selected"
        const val KEY_DESTINATION_CHOSEN = "batch_destination_chosen"
        const val KEY_DESTINATION = "batch_destination"
        const val KEY_NOTE = "batch_note"
    }
}
