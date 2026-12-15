package br.com.diecastcollector.feature.labels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import br.com.diecastcollector.data.di.BarcodeRecognition
import br.com.diecastcollector.domain.label.LabelCode
import br.com.diecastcollector.domain.label.LabelLocationState
import br.com.diecastcollector.domain.label.LabelLookup
import br.com.diecastcollector.domain.label.LabelResolution
import br.com.diecastcollector.domain.label.LabelResolver
import br.com.diecastcollector.domain.repository.ExemplarRepository
import br.com.diecastcollector.domain.recognition.RecognitionInput
import br.com.diecastcollector.domain.recognition.RecognitionProvider
import br.com.diecastcollector.domain.repository.LocationRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Estado da leitura de etiqueta. */
public data class LabelScanUiState(
    val text: String = "",
    val resolution: LabelResolution? = null,
    val reading: Boolean = false,
    val readFailed: Boolean = false,
)

/**
 * Leitura de etiqueta (T036, FR-4038–FR-4044).
 *
 * O campo de digitação está sempre disponível; a leitura do QR só preenche o mesmo caminho.
 * Nenhuma escrita acontece aqui: a leitura abre registos, não os altera.
 */
@HiltViewModel
public class LabelScanViewModel @Inject constructor(
    exemplarRepository: ExemplarRepository,
    locationRepository: LocationRepository,
    @BarcodeRecognition private val recognitionProvider: RecognitionProvider,
) : ViewModel() {

    private val exemplares = exemplarRepository
    private val locais = locationRepository

    private val lookup = object : LabelLookup {
        override suspend fun exemplarByCode(code: String): String? =
            exemplares.observeOwned().first().firstOrNull {
                it.internalCode.equals(code, ignoreCase = true)
            }?.id

        override suspend fun exemplarExists(id: String): Boolean = exemplares.findById(id) != null

        override suspend fun locationById(id: String): LabelLocationState? =
            locais.findById(id)?.let { LabelLocationState(it.id, archived = it.archivedAt != null) }

        override suspend fun locationByCode(code: String): LabelLocationState? =
            // Uma localização arquivada continua a ter o código impresso: a procura inclui
            // as arquivadas e a tela informa a situação (RN-08).
            locais.allIncludingArchived().firstOrNull { LabelCode.encode(it.id) == code }
                ?.let { LabelLocationState(it.id, archived = it.archivedAt != null) }
    }

    private val resolver = LabelResolver(lookup)

    private val _state = MutableStateFlow(LabelScanUiState())
    public val state: StateFlow<LabelScanUiState> = _state.asStateFlow()

    public fun onTextChange(value: String) {
        _state.update { it.copy(text = value, resolution = null, readFailed = false) }
    }

    /** Foto estática da etiqueta: o mesmo caminho de validação do QR e do texto (FR-4038). */
    public fun onImageCaptured(bytes: ByteArray) {
        _state.update { it.copy(reading = true, resolution = null, readFailed = false) }
        viewModelScope.launch {
            val raw = runCatching {
                recognitionProvider.recognize(RecognitionInput.Image(bytes)).rawValue
            }.getOrNull()
            if (raw.isNullOrBlank()) {
                _state.update { it.copy(reading = false, readFailed = true) }
            } else {
                onRead(raw)
            }
        }
    }

    /** Texto digitado ou conteúdo do QR: o mesmo caminho de validação. */
    public fun onRead(raw: String = _state.value.text) {
        val texto = raw.trim()
        if (texto.isEmpty()) return
        _state.update { it.copy(text = texto, reading = true, resolution = null, readFailed = false) }
        viewModelScope.launch {
            val resultado = resolver.resolve(texto)
            _state.update { it.copy(reading = false, resolution = resultado) }
        }
    }
}
