package br.com.diecastcollector.feature.help

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Manifest para a ajuda contextual (T1031).
 *
 * Uma tela por vez consulta este ViewModel; ele só carrega o manifest e o mantém. A
 * resolução da rota fica em [HelpResolver], que é pura e testável — nada é decidido por
 * semelhança de nome (D-08).
 */
@HiltViewModel
public class HelpContextViewModel @Inject constructor(
    private val repository: ManualContentRepository,
) : ViewModel() {

    private val _manifest = MutableStateFlow<ManualManifest?>(null)

    /** `null` enquanto carrega ou quando o pacote não pôde ser lido: sem botão, sem erro. */
    public val manifest: StateFlow<ManualManifest?> = _manifest.asStateFlow()

    init {
        viewModelScope.launch {
            _manifest.value = runCatching { repository.manifest() }.getOrNull()
        }
    }

    /** Texto de ajuda rápida de um campo, lido sob demanda pelo botão das telas. */
    public suspend fun element(elementId: String): HelpElementRef? =
        runCatching { repository.elements()[elementId] }.getOrNull()
}
