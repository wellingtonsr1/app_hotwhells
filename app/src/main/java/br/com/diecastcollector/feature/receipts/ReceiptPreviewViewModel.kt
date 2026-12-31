package br.com.diecastcollector.feature.receipts

import android.content.Context
import android.net.Uri
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import br.com.diecastcollector.R
import br.com.diecastcollector.data.receipt.ReceiptPdfPngRenderer
import br.com.diecastcollector.data.storage.ReceiptFileStore
import br.com.diecastcollector.domain.error.DomainError
import br.com.diecastcollector.domain.model.ReceiptDocument
import br.com.diecastcollector.domain.model.ReceiptEmitRequest
import br.com.diecastcollector.domain.model.ReceiptFormat
import br.com.diecastcollector.domain.model.ReceiptIdentity
import br.com.diecastcollector.domain.model.ReceiptLogo
import br.com.diecastcollector.domain.model.ReceiptOptions
import br.com.diecastcollector.domain.model.ReceiptSnapshotSource
import br.com.diecastcollector.domain.repository.ReceiptRepository
import br.com.diecastcollector.domain.usecase.ReceiptContentBuilder
import br.com.diecastcollector.domain.usecase.ReceiptRules
import br.com.diecastcollector.ui.UiMessage
import br.com.diecastcollector.ui.toUiMessage
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.util.UUID
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Eventos de entrega que a tela executa (SAF, seletor Android, impressão). */
public sealed class ReceiptDeliveryEvent {
    public data class LaunchPdfSave(val suggestedName: String) : ReceiptDeliveryEvent()
    public data class ShareFiles(val files: List<String>, val mimeType: String) : ReceiptDeliveryEvent()
    public data class PrintPdf(val file: String, val jobName: String) : ReceiptDeliveryEvent()
}

public data class ReceiptPreviewUiState(
    val loading: Boolean = true,
    val ready: Boolean = false,
    val working: Boolean = false,
    val eligible: Boolean = true,
    val blockedMessage: UiMessage? = null,
    val document: ReceiptDocument? = null,
    val previewFiles: List<String> = emptyList(),
    val format: ReceiptFormat = ReceiptFormat.PDF,
    val options: ReceiptOptions = ReceiptOptions(),
    val identity: ReceiptIdentity = ReceiptIdentity(),
    val logo: ReceiptLogo? = null,
    val hasReceipt: Boolean = false,
    val displayCode: String = "",
    val revisionNumber: Int = 1,
    val legacy: Boolean = false,
    val feedback: UiMessage? = null,
    val error: UiMessage? = null,
) {
    public val snapshotSource: ReceiptSnapshotSource
        get() = document?.snapshotSource ?: ReceiptSnapshotSource.NEGOTIATION_CLOSE
}

/**
 * Pré-visualização, opções, personalização e emissão do comprovante (SPEC 040).
 *
 * - `preparePreview` é somente leitura: abrir a tela ou mudar opções não cria registro.
 * - Confirmar em Salvar/Compartilhar/Imprimir emite a revisão (primeira vez: comprovante +
 *   revisão 1; depois: próxima revisão) e só então entrega o arquivo.
 * - Estado preservado em `SavedStateHandle` (negociação, formato, opções e identidade).
 */
@HiltViewModel
public class ReceiptPreviewViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val repository: ReceiptRepository,
    private val renderer: ReceiptPdfPngRenderer,
    private val fileStore: ReceiptFileStore,
    @ApplicationContext private val context: Context,
) : ViewModel() {

    private val negotiationId: String =
        savedStateHandle.get<String>(ARG_NEGOTIATION_ID).orEmpty()
    private val savedState: SavedStateHandle = savedStateHandle

    private val _state = MutableStateFlow(ReceiptPreviewUiState())
    public val state: StateFlow<ReceiptPreviewUiState> = _state.asStateFlow()

    private val _events = MutableSharedFlow<ReceiptDeliveryEvent>(extraBufferCapacity = 4)
    public val events: SharedFlow<ReceiptDeliveryEvent> = _events.asSharedFlow()

    private var previewJob: Job? = null
    private var previewFiles: List<File> = emptyList()

    init {
        viewModelScope.launch {
            val preferences = repository.observePreferences().first()
            restoreFromSavedState(preferences)
            loadPreview()
        }
    }

    private fun restoreFromSavedState(preferences: br.com.diecastcollector.domain.model.ReceiptPreferences) {
        val defaultOptions = preferences.options
        val format = ReceiptFormat.valueOf(
            savedState.get<String>(KEY_FORMAT) ?: preferences.preferredFormat.name,
        ).takeIf { ReceiptRules.isPreferenceFormat(it) } ?: ReceiptFormat.PDF
        val options = ReceiptOptions(
            includePhotos = savedState.get<Boolean>(KEY_PHOTOS) ?: defaultOptions.includePhotos,
            includeValues = savedState.get<Boolean>(KEY_VALUES) ?: defaultOptions.includeValues,
            includeParticipants = savedState.get<Boolean>(KEY_PARTICIPANTS)
                ?: defaultOptions.includeParticipants,
            includeNotes = savedState.get<Boolean>(KEY_NOTES) ?: defaultOptions.includeNotes,
            includeManufacturerCode = savedState.get<Boolean>(KEY_MANUFACTURER_CODE)
                ?: defaultOptions.includeManufacturerCode,
            includeSeries = savedState.get<Boolean>(KEY_SERIES) ?: defaultOptions.includeSeries,
            includeScale = savedState.get<Boolean>(KEY_SCALE) ?: defaultOptions.includeScale,
            includeColor = savedState.get<Boolean>(KEY_COLOR) ?: defaultOptions.includeColor,
            includeVariant = savedState.get<Boolean>(KEY_VARIANT) ?: defaultOptions.includeVariant,
            includeCondition = savedState.get<Boolean>(KEY_CONDITION) ?: defaultOptions.includeCondition,
            includeAppBranding = savedState.get<Boolean>(KEY_APP_BRANDING)
                ?: defaultOptions.includeAppBranding,
        )
        val identity = ReceiptIdentity(
            displayName = savedState.get<String>(KEY_DISPLAY_NAME) ?: preferences.identity.displayName,
            collectionName = savedState.get<String>(KEY_COLLECTION_NAME)
                ?: preferences.identity.collectionName,
            alias = savedState.get<String>(KEY_ALIAS) ?: preferences.identity.alias,
        )
        _state.update {
            it.copy(
                format = format,
                options = options,
                identity = identity,
                logo = preferences.logo,
            )
        }
    }

    private suspend fun loadPreview() {
        _state.update { it.copy(loading = true, error = null) }
        val current = _state.value
        val result = repository.preparePreview(negotiationId, current.options, current.identity)
        result.fold(
            onSuccess = { preview ->
                val files = renderPreviewFiles(preview.document)
                _state.update {
                    it.copy(
                        loading = false,
                        ready = true,
                        eligible = true,
                        blockedMessage = null,
                        document = preview.document,
                        previewFiles = files.map { file -> file.absolutePath },
                        hasReceipt = preview.hasReceipt,
                        displayCode = preview.displayCode,
                        revisionNumber = preview.revisionNumber,
                        legacy = preview.snapshotSource == ReceiptSnapshotSource.LEGACY_AT_EMISSION,
                    )
                }
            },
            onFailure = { error ->
                val blocked = error is DomainError.Blocked
                _state.update {
                    it.copy(
                        loading = false,
                        ready = false,
                        eligible = !blocked,
                        blockedMessage = if (blocked) blockedMessage(error) else null,
                        error = if (blocked) null else error.toUiMessage(R.string.receipt_error_generation),
                    )
                }
            },
        )
    }

    private suspend fun renderPreviewFiles(document: ReceiptDocument): List<File> =
        withContext(Dispatchers.IO) {
            runCatching {
                val rendered = renderer.renderPreviewPng(document)
                previewFiles.forEach { runCatching { it.delete() } }
                previewFiles = rendered.files
                rendered.files
            }.getOrDefault(emptyList())
        }

    private fun schedulePreview() {
        previewJob?.cancel()
        previewJob = viewModelScope.launch {
            delay(DEBOUNCE_MS)
            loadPreview()
        }
    }

    public fun onFormatChange(format: ReceiptFormat) {
        if (!ReceiptRules.isPreferenceFormat(format)) return
        savedState[KEY_FORMAT] = format.name
        _state.update { it.copy(format = format) }
        schedulePreview()
    }

    public fun onOptionsChange(options: ReceiptOptions) {
        savedState[KEY_PHOTOS] = options.includePhotos
        savedState[KEY_VALUES] = options.includeValues
        savedState[KEY_PARTICIPANTS] = options.includeParticipants
        savedState[KEY_NOTES] = options.includeNotes
        savedState[KEY_MANUFACTURER_CODE] = options.includeManufacturerCode
        savedState[KEY_SERIES] = options.includeSeries
        savedState[KEY_SCALE] = options.includeScale
        savedState[KEY_COLOR] = options.includeColor
        savedState[KEY_VARIANT] = options.includeVariant
        savedState[KEY_CONDITION] = options.includeCondition
        savedState[KEY_APP_BRANDING] = options.includeAppBranding
        _state.update { it.copy(options = options) }
        schedulePreview()
    }

    public fun onIdentityChange(identity: ReceiptIdentity) {
        savedState[KEY_DISPLAY_NAME] = identity.displayName.orEmpty()
        savedState[KEY_COLLECTION_NAME] = identity.collectionName.orEmpty()
        savedState[KEY_ALIAS] = identity.alias.orEmpty()
        _state.update { it.copy(identity = identity) }
        schedulePreview()
    }

    public fun onLogoSelected(logo: ReceiptLogo?) {
        if (logo == null) {
            _state.update { it.copy(logo = null) }
            schedulePreview()
            return
        }
        val validation = ReceiptRules.validateLogo(logo)
        if (validation.isFailure) {
            _state.update { it.copy(error = UiMessage(R.string.receipt_error_invalid_logo)) }
            return
        }
        _state.update { it.copy(logo = logo, error = null) }
        schedulePreview()
    }

    public fun onMessageShown() = _state.update { it.copy(feedback = null, error = null) }

    public fun onRetry() {
        viewModelScope.launch { loadPreview() }
    }

    /** Confirma a emissão e inicia a entrega escolhida. */
    public fun onAction(action: ReceiptAction) {
        val current = _state.value
        if (current.working || !current.ready || !current.eligible || current.working) return
        _state.update { it.copy(working = true, error = null) }
        viewModelScope.launch {
            val requestFormat = when (action) {
                ReceiptAction.PRINT -> ReceiptFormat.PRINT
                else -> current.format
            }
            val request = ReceiptEmitRequest(
                negotiationId = negotiationId,
                requestId = UUID.randomUUID().toString(),
                format = requestFormat,
                options = current.options,
                identity = current.identity,
                logo = current.logo,
            )
            repository.emit(request).fold(
                onSuccess = { result ->
                    _state.update {
                        it.copy(
                            hasReceipt = true,
                            displayCode = result.receipt.displayCode,
                            revisionNumber = result.revision.revisionNumber,
                            feedback = if (result.revision.revisionNumber > 1) {
                                UiMessage(
                                    R.string.receipt_issued_feedback,
                                    result.receipt.displayCode,
                                    result.revision.revisionNumber,
                                )
                            } else {
                                UiMessage(
                                    R.string.receipt_issued_feedback_first,
                                    result.receipt.displayCode,
                                )
                            },
                        )
                    }
                    deliver(action, result.receipt.displayCode, result.revision.revisionNumber)
                },
                onFailure = { error ->
                    _state.update {
                        it.copy(
                            working = false,
                            error = blockedMessage(error),
                        )
                    }
                },
            )
        }
    }

    private suspend fun deliver(action: ReceiptAction, displayCode: String, revisionNumber: Int) {
        try {
            val preview = repository.preparePreview(
                negotiationId,
                _state.value.options,
                _state.value.identity,
            ).getOrNull() ?: error("Pré-visualização indisponível para entrega.")
            val document = preview.document
            when (action) {
                ReceiptAction.SAVE -> {
                    if (_state.value.format == ReceiptFormat.PNG) {
                        val rendered = withContext(Dispatchers.IO) { renderer.renderPng(document) }
                        val saved = savePngFiles(rendered.files, displayCode, revisionNumber)
                        cleanup(rendered.files)
                        _state.update {
                            it.copy(
                                working = false,
                                feedback = saved.fold(
                                    onSuccess = { UiMessage(R.string.receipt_saved_feedback) },
                                    onFailure = { UiMessage(R.string.receipt_error_save) },
                                ),
                            )
                        }
                    } else {
                        _events.tryEmit(
                            ReceiptDeliveryEvent.LaunchPdfSave(
                                ReceiptPdfPngRenderer.fileName(document, "pdf"),
                            ),
                        )
                    }
                }
                ReceiptAction.SHARE -> {
                    val rendered = withContext(Dispatchers.IO) { renderForShare(document) }
                    _events.tryEmit(
                        ReceiptDeliveryEvent.ShareFiles(
                            files = rendered.files.map { it.absolutePath },
                            mimeType = rendered.mimeType,
                        ),
                    )
                    _state.update {
                        it.copy(
                            working = false,
                            feedback = UiMessage(R.string.receipt_shared_feedback),
                        )
                    }
                }
                ReceiptAction.PRINT -> {
                    val rendered = withContext(Dispatchers.IO) { renderer.renderPdf(document) }
                    val pdf = rendered.files.first()
                    _events.tryEmit(
                        ReceiptDeliveryEvent.PrintPdf(
                            file = pdf.absolutePath,
                            jobName = context.getString(R.string.receipt_print_job),
                        ),
                    )
                    // O PDF é lido pelo serviço de impressão depois do diálogo; fica em cache.
                    _state.update {
                        it.copy(
                            working = false,
                            feedback = UiMessage(R.string.receipt_print_feedback),
                        )
                    }
                }
            }
        } catch (error: Throwable) {
            _state.update {
                it.copy(
                    working = false,
                    error = UiMessage(R.string.receipt_error_generation),
                )
            }
        }
    }

    private fun renderForShare(document: ReceiptDocument) =
        if (_state.value.format == ReceiptFormat.PNG) renderer.renderPng(document) else renderer.renderPdf(document)

    private suspend fun savePngFiles(
        files: List<File>,
        displayCode: String,
        revisionNumber: Int,
    ): Result<Unit> = withContext(Dispatchers.IO) {
        files.forEach { file ->
            val result = ReceiptImageSaver.save(context, file, file.name)
            if (result.isFailure) return@withContext result
        }
        Result.success(Unit)
    }

    /** Chamado pela tela depois que o usuário escolhe o destino do PDF. */
    public fun onPdfDestinationSelected(uri: Uri?) {
        if (uri == null) {
            onPdfSaveCancelled()
            return
        }
        viewModelScope.launch {
            val saved = runCatching {
                val preview = repository.preparePreview(
                    negotiationId,
                    _state.value.options,
                    _state.value.identity,
                ).getOrNull() ?: error("sem documento")
                val rendered = withContext(Dispatchers.IO) { renderer.renderPdf(preview.document) }
                val bytes = rendered.files.first().readBytes()
                withContext(Dispatchers.IO) {
                    context.contentResolver.openOutputStream(uri)?.use { output -> output.write(bytes) }
                        ?: error("sem destino")
                }
                cleanup(rendered.files)
                Unit
            }
            _state.update {
                it.copy(
                    working = false,
                    feedback = if (saved.isSuccess) {
                        UiMessage(R.string.receipt_saved_feedback)
                    } else {
                        null
                    },
                    error = if (saved.isSuccess) null else UiMessage(R.string.receipt_error_save),
                )
            }
        }
    }

    public fun onPdfSaveCancelled() {
        _state.update { it.copy(working = false) }
    }

    /** Android 8–9: usuário recusou a permissão de armazenamento ao salvar PNG. */
    public fun onPngPermissionDenied() {
        _state.update {
            it.copy(
                working = false,
                error = UiMessage(R.string.receipt_error_permission),
            )
        }
    }

    private fun cleanup(files: List<File>) {
        files.forEach { runCatching { it.delete() } }
    }

    private fun blockedMessage(error: Throwable): UiMessage = when (error) {
        is DomainError.Blocked -> when (error.reason) {
            "Negociação não encontrada." -> UiMessage(R.string.receipt_error_not_found)
            "Esta negociação ainda não foi concluída." -> UiMessage(R.string.receipt_error_not_closed)
            "Negociação cancelada não gera comprovante." -> UiMessage(R.string.receipt_error_cancelled)
            "Esta negociação não tem dados suficientes para um comprovante." ->
                UiMessage(R.string.receipt_error_missing_data)
            else -> UiMessage(R.string.receipt_error_generation)
        }
        else -> error.toUiMessage(R.string.receipt_error_generation)
    }

    override fun onCleared() {
        previewFiles.forEach { runCatching { it.delete() } }
        fileStore.cleanCache()
        super.onCleared()
    }

    /** Resumo textual acessível do documento (ordem do documento). */
    public fun accessibleSummary(): String {
        val document = _state.value.document ?: return ""
        return ReceiptContentBuilder.accessibleSummary(document)
    }

    public companion object {
        public const val ARG_NEGOTIATION_ID: String = "negotiationId"
        private const val DEBOUNCE_MS: Long = 250L
        private const val KEY_FORMAT: String = "receipt.format"
        private const val KEY_PHOTOS: String = "receipt.option.photos"
        private const val KEY_VALUES: String = "receipt.option.values"
        private const val KEY_PARTICIPANTS: String = "receipt.option.participants"
        private const val KEY_NOTES: String = "receipt.option.notes"
        private const val KEY_MANUFACTURER_CODE: String = "receipt.option.manufacturerCode"
        private const val KEY_SERIES: String = "receipt.option.series"
        private const val KEY_SCALE: String = "receipt.option.scale"
        private const val KEY_COLOR: String = "receipt.option.color"
        private const val KEY_VARIANT: String = "receipt.option.variant"
        private const val KEY_CONDITION: String = "receipt.option.condition"
        private const val KEY_APP_BRANDING: String = "receipt.option.appBranding"
        private const val KEY_DISPLAY_NAME: String = "receipt.identity.displayName"
        private const val KEY_COLLECTION_NAME: String = "receipt.identity.collectionName"
        private const val KEY_ALIAS: String = "receipt.identity.alias"
    }
}

public enum class ReceiptAction { SAVE, SHARE, PRINT }
