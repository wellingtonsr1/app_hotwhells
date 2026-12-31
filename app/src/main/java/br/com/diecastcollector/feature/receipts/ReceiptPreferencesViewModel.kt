package br.com.diecastcollector.feature.receipts

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import br.com.diecastcollector.R
import br.com.diecastcollector.domain.model.ReceiptFormat
import br.com.diecastcollector.domain.model.ReceiptIdentity
import br.com.diecastcollector.domain.model.ReceiptLogo
import br.com.diecastcollector.domain.model.ReceiptOptions
import br.com.diecastcollector.domain.model.ReceiptPreferences
import br.com.diecastcollector.domain.repository.ReceiptRepository
import br.com.diecastcollector.domain.usecase.ReceiptRules
import br.com.diecastcollector.ui.UiMessage
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

public data class ReceiptPreferencesUiState(
    val loading: Boolean = true,
    val working: Boolean = false,
    val format: ReceiptFormat = ReceiptFormat.PDF,
    val identity: ReceiptIdentity = ReceiptIdentity(),
    val logo: ReceiptLogo? = null,
    val options: ReceiptOptions = ReceiptOptions(),
    val message: UiMessage? = null,
    val error: UiMessage? = null,
)

/**
 * Ajustes → Comprovantes (SPEC 040, US4).
 *
 * Nenhum campo é obrigatório; logotipo inválido é recusado com mensagem e nunca impede
 * a emissão. Salvar grava em `app_setting` chave `receipts.preferences`; ajustes feitos na
 * pré-visualização não alteram estes padrões.
 */
@HiltViewModel
public class ReceiptPreferencesViewModel @Inject constructor(
    private val repository: ReceiptRepository,
    private val savedStateHandle: SavedStateHandle,
) : ViewModel() {

    private val _state = MutableStateFlow(ReceiptPreferencesUiState())
    public val state: StateFlow<ReceiptPreferencesUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            val preferences = repository.observePreferences().first()
            _state.update {
                ReceiptPreferencesUiState(
                    loading = false,
                    format = savedStateHandle.get<String>(KEY_FORMAT)
                        ?.let { name -> runCatching { ReceiptFormat.valueOf(name) }.getOrNull() }
                        ?.takeIf { ReceiptRules.isPreferenceFormat(it) }
                        ?: preferences.preferredFormat,
                    identity = ReceiptIdentity(
                        displayName = savedStateHandle.get<String>(KEY_DISPLAY_NAME)
                            ?: preferences.identity.displayName,
                        collectionName = savedStateHandle.get<String>(KEY_COLLECTION_NAME)
                            ?: preferences.identity.collectionName,
                        alias = savedStateHandle.get<String>(KEY_ALIAS)
                            ?: preferences.identity.alias,
                    ),
                    logo = preferences.logo,
                    options = preferences.options,
                )
            }
        }
    }

    public fun onFormatChange(format: ReceiptFormat) {
        if (!ReceiptRules.isPreferenceFormat(format)) return
        savedStateHandle[KEY_FORMAT] = format.name
        _state.update { it.copy(format = format) }
    }

    public fun onIdentityChange(identity: ReceiptIdentity) {
        savedStateHandle[KEY_DISPLAY_NAME] = identity.displayName.orEmpty()
        savedStateHandle[KEY_COLLECTION_NAME] = identity.collectionName.orEmpty()
        savedStateHandle[KEY_ALIAS] = identity.alias.orEmpty()
        _state.update { it.copy(identity = identity) }
    }

    public fun onOptionsChange(options: ReceiptOptions) = _state.update { it.copy(options = options) }

    public fun onLogoSelected(logo: ReceiptLogo?) {
        if (logo == null) {
            _state.update { it.copy(logo = null, error = null) }
            return
        }
        if (ReceiptRules.validateLogo(logo).isFailure) {
            _state.update { it.copy(error = UiMessage(R.string.receipt_error_invalid_logo)) }
            return
        }
        _state.update { it.copy(logo = logo, error = null) }
    }

    public fun onSave() {
        val current = _state.value
        if (current.working) return
        _state.update { it.copy(working = true, error = null, message = null) }
        viewModelScope.launch {
            val preferences = ReceiptPreferences(
                preferredFormat = current.format,
                identity = current.identity,
                options = current.options,
                logo = current.logo,
            )
            repository.savePreferences(preferences).fold(
                onSuccess = {
                    _state.update {
                        it.copy(
                            working = false,
                            message = UiMessage(R.string.receipt_preferences_saved),
                        )
                    }
                },
                onFailure = { error ->
                    _state.update {
                        it.copy(
                            working = false,
                            error = if (error.message?.contains("Logotipo") == true) {
                                UiMessage(R.string.receipt_error_invalid_logo)
                            } else if (error.message?.contains("caracteres") == true) {
                                UiMessage(R.string.receipt_error_identity_too_long)
                            } else {
                                UiMessage(R.string.receipt_preferences_save_error)
                            },
                        )
                    }
                },
            )
        }
    }

    public fun onMessageShown() = _state.update { it.copy(message = null, error = null) }

    public companion object {
        private const val KEY_FORMAT: String = "receiptPrefs.format"
        private const val KEY_DISPLAY_NAME: String = "receiptPrefs.displayName"
        private const val KEY_COLLECTION_NAME: String = "receiptPrefs.collectionName"
        private const val KEY_ALIAS: String = "receiptPrefs.alias"
    }
}
