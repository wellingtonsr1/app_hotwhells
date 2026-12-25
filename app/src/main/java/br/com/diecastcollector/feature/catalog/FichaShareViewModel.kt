package br.com.diecastcollector.feature.catalog

import android.content.Context
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import br.com.diecastcollector.R
import br.com.diecastcollector.data.ficha.FichaContentMapper
import br.com.diecastcollector.data.ficha.FichaRenderer
import br.com.diecastcollector.domain.model.ExemplarFicha
import br.com.diecastcollector.domain.model.FichaField
import br.com.diecastcollector.domain.model.FichaFile
import br.com.diecastcollector.domain.model.FichaFormat
import br.com.diecastcollector.domain.model.FichaOptions
import br.com.diecastcollector.domain.repository.FichaRepository
import br.com.diecastcollector.navigation.RouteArgs
import br.com.diecastcollector.ui.UiMessage
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.time.Clock
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Origem da falha: define se «Tentar de novo» relê a ficha ou gera de novo. */
public enum class FichaShareErrorKind { LOAD, GENERATE }

/** Arquivo pronto; consumido uma vez por `onShareHandled`. */
public data class FichaShareEvent(public val file: FichaFile)

/** Estado da folha de confirmação (spec 037, data-model.md, ui-contract.md). */
public data class FichaShareUiState(
    val open: Boolean = false,
    val loading: Boolean = false,
    val ficha: ExemplarFicha? = null,
    val options: FichaOptions = FichaOptions(),
    val availableFields: Set<FichaField> = emptySet(),
    val generating: Boolean = false,
    val error: UiMessage? = null,
    val errorKind: FichaShareErrorKind? = null,
    val shareEvent: FichaShareEvent? = null,
)

/**
 * Estado e geração da ficha do exemplar (spec 037, T018/T026/T031).
 *
 * Somente leitura no acervo. A folha sempre abre com o padrão seguro (PDF, nenhum
 * opcional). As escolhas vivem só em memória e são descartadas ao fechar. O arquivo
 * temporário mora em `cacheDir/fichas`, limpo ao abrir, gerar, cancelar e fechar.
 */
@HiltViewModel
public class FichaShareViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val repository: FichaRepository,
    @ApplicationContext private val context: Context,
    private val renderer: FichaRenderer,
    private val clock: Clock,
) : ViewModel() {

    private val exemplarId: String =
        savedStateHandle.get<String>(RouteArgs.EXEMPLAR_ID).orEmpty()

    private val _state = MutableStateFlow(FichaShareUiState())
    public val state: StateFlow<FichaShareUiState> = _state.asStateFlow()

    private var loadJob: Job? = null
    private var generateJob: Job? = null

    private val fichasDir: File get() = File(context.cacheDir, "fichas")

    /** Lê os bytes da foto em `filesDir`; ausente ou ilegível devolve `null`. */
    private val photoLoader: (String) -> ByteArray? = { path ->
        runCatching {
            File(context.filesDir, path).takeIf { it.isFile }?.readBytes()
        }.getOrNull()
    }

    /** Abre a folha com o padrão seguro e lê a ficha atual do banco. */
    public fun open() {
        loadJob?.cancel()
        generateJob?.cancel()
        cleanCache()
        _state.value = FichaShareUiState(
            open = true,
            loading = true,
            options = FichaOptions(),
        )
        loadJob = viewModelScope.launch {
            try {
                val ficha = withContext(Dispatchers.IO) { repository.load(exemplarId) }
                if (ficha == null) {
                    _state.update { current ->
                        if (!current.open) current else current.copy(
                            loading = false,
                            ficha = null,
                            error = UiMessage(R.string.ficha_error_load),
                            errorKind = FichaShareErrorKind.LOAD,
                        )
                    }
                } else {
                    _state.update { current ->
                        if (!current.open) current else current.copy(
                            loading = false,
                            ficha = ficha,
                            availableFields = FichaContentMapper.availableFields(ficha),
                            error = null,
                            errorKind = null,
                        )
                    }
                }
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (_: Exception) {
                _state.update { current ->
                    if (!current.open) current else current.copy(
                        loading = false,
                        ficha = null,
                        error = UiMessage(R.string.ficha_error_load),
                        errorKind = FichaShareErrorKind.LOAD,
                    )
                }
            }
        }
    }

    /** Fecha a folha, descarta as escolhas, cancela a geração e limpa o cache. */
    public fun close() {
        loadJob?.cancel()
        generateJob?.cancel()
        loadJob = null
        generateJob = null
        _state.value = FichaShareUiState()
        cleanCache()
    }

    /** Mesmo efeito de [close]: gesto para baixo, «Cancelar», fora da folha ou Voltar. */
    public fun onDismiss() = close()

    public fun toggleField(field: FichaField) {
        _state.update { current ->
            if (field !in current.availableFields) return@update current
            val enabled = current.options.enabledFields
            val next = if (field in enabled) enabled - field else enabled + field
            current.copy(options = current.options.copy(enabledFields = next))
        }
    }

    public fun selectFormat(format: FichaFormat) {
        _state.update { current ->
            current.copy(options = current.options.copy(format = format))
        }
    }

    /** Gera o arquivo no formato escolhido e emite [FichaShareEvent] uma única vez. */
    public fun generate() {
        val snapshot = _state.value
        if (snapshot.generating || snapshot.loading || snapshot.ficha == null) return
        val ficha = snapshot.ficha
        val options = snapshot.options
        _state.update {
            it.copy(generating = true, error = null, errorKind = null, shareEvent = null)
        }
        generateJob?.cancel()
        generateJob = viewModelScope.launch {
            try {
                val content = FichaContentMapper.buildContent(
                    ficha = ficha,
                    options = options,
                    generatedAt = clock.instant(),
                )
                val displayName = FichaContentMapper.fileName(ficha.internalCode, options.format)
                val file = withContext(Dispatchers.IO) {
                    cleanCache()
                    fichasDir.mkdirs()
                    val bytes = renderer.render(content, options.format, photoLoader)
                    val output = File(fichasDir, displayName)
                    output.writeBytes(bytes)
                    output
                }
                val fichaFile = FichaFile(
                    file = file,
                    mimeType = FichaContentMapper.mimeType(options.format),
                    displayName = displayName,
                )
                _state.update { current ->
                    if (!current.open) current else current.copy(
                        generating = false,
                        shareEvent = FichaShareEvent(fichaFile),
                    )
                }
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (_: Exception) {
                withContext(Dispatchers.IO) { cleanCache() }
                _state.update { current ->
                    if (!current.open) current else current.copy(
                        generating = false,
                        error = UiMessage(R.string.ficha_error_generate),
                        errorKind = FichaShareErrorKind.GENERATE,
                        shareEvent = null,
                    )
                }
            }
        }
    }

    /** Limpa o evento depois que o seletor foi aberto, para não compartilhar duas vezes. */
    public fun onShareHandled() {
        _state.update { it.copy(shareEvent = null) }
    }

    /** Repete a leitura (falha ao abrir) ou a geração (falha ao gerar). */
    public fun retry() {
        val kind = _state.value.errorKind
        _state.update { it.copy(error = null, errorKind = null) }
        when (kind) {
            FichaShareErrorKind.LOAD -> open()
            FichaShareErrorKind.GENERATE -> generate()
            null -> Unit
        }
    }

    private fun cleanCache() {
        runCatching {
            val dir = fichasDir
            if (dir.exists()) dir.listFiles()?.forEach { it.delete() }
        }
    }
}
