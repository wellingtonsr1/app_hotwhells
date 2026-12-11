package br.com.diecastcollector.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import br.com.diecastcollector.R
import br.com.diecastcollector.domain.model.RarityFamily
import br.com.diecastcollector.domain.model.RarityTargetScope
import br.com.diecastcollector.domain.model.RarityType
import br.com.diecastcollector.domain.repository.RarityRepository
import br.com.diecastcollector.domain.usecase.CreateRarityType
import br.com.diecastcollector.domain.usecase.DeleteRarityType
import br.com.diecastcollector.domain.usecase.SaveRarityType
import br.com.diecastcollector.domain.usecase.SetRarityTypeActive
import br.com.diecastcollector.ui.UiMessage
import br.com.diecastcollector.ui.toUiMessage
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

public data class RarityTypesUiState(
    val types: List<RarityType> = emptyList(),
    val families: List<RarityFamily> = RarityFamily.entries,
    val message: UiMessage? = null,
    val busy: Boolean = false,
)

/**
 * Gestão do catálogo de tipos (FR-3062, FR-3101).
 *
 * Desativar não apaga classificação; excluir só vale para tipo de usuário sem uso (RN-06).
 */
@HiltViewModel
public class RarityTypesViewModel @Inject constructor(
    repository: RarityRepository,
    private val createType: CreateRarityType,
    private val saveType: SaveRarityType,
    private val setActive: SetRarityTypeActive,
    private val deleteType: DeleteRarityType,
) : ViewModel() {

    private val feedback = MutableStateFlow<UiMessage?>(null)
    private val busy = MutableStateFlow(false)

    public val state: StateFlow<RarityTypesUiState> = combine(
        repository.observeTypes(includeInactive = true),
        feedback,
        busy,
    ) { types, message, running ->
        RarityTypesUiState(types = types, message = message, busy = running)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = RarityTypesUiState(),
    )

    public fun onCreate(name: String, family: RarityFamily) {
        if (name.isBlank() || busy.value) return
        run { createType(name, family, RarityTargetScope.VARIANT) }
    }

    public fun onRename(type: RarityType, name: String) {
        if (name.isBlank() || busy.value) return
        run { saveType(type.copy(name = name)) }
    }

    public fun onToggle(type: RarityType) {
        if (busy.value) return
        run { setActive(type.id, !type.isActive) }
    }

    public fun onDelete(type: RarityType) {
        if (busy.value) return
        run { deleteType(type.id) }
    }

    public fun onMessageShown() {
        feedback.value = null
    }

    private fun run(operation: suspend () -> Result<*>) {
        busy.value = true
        viewModelScope.launch {
            val outcome = operation()
            busy.value = false
            feedback.value = outcome.fold(
                onSuccess = { UiMessage(R.string.rarity_saved) },
                onFailure = { error -> error.toUiMessage(R.string.error_generic_save) },
            )
        }
    }
}
