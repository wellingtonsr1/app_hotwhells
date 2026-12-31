package br.com.diecastcollector.feature.ads

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import br.com.diecastcollector.R
import br.com.diecastcollector.data.ads.AdsContentMapper
import br.com.diecastcollector.data.ads.AdsRenderer
import br.com.diecastcollector.domain.error.DomainError
import br.com.diecastcollector.domain.error.ValidationTag
import br.com.diecastcollector.domain.model.AdClosureReason
import br.com.diecastcollector.domain.model.AdClosureTarget
import br.com.diecastcollector.domain.model.AdFile
import br.com.diecastcollector.domain.model.Advertisement
import br.com.diecastcollector.domain.model.AdvertisementClosure
import br.com.diecastcollector.domain.model.AdvertisementKind
import br.com.diecastcollector.domain.model.AdvertisementStatus
import br.com.diecastcollector.domain.repository.AdvertisementRepository
import br.com.diecastcollector.ui.UiMessage
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

public data class AdsListUiState(
    val loading: Boolean = true,
    val ads: List<Advertisement> = emptyList(),
    val titles: Map<String, String> = emptyMap(),
    val previews: Map<String, ByteArray> = emptyMap(),
    val busyId: String? = null,
    val message: UiMessage? = null,
    val shareEvent: AdFile? = null,
    val closeTargetsAdId: String? = null,
    val closeTargets: List<AdClosureTarget> = emptyList(),
    val closures: Map<String, List<AdvertisementClosure>> = emptyMap(),
)

/**
 * Meus anúncios (spec 038, US5; SPEC 039).
 *
 * O encerramento por motivo é a única ação que fecha o anúncio. A regra de negócio fica no
 * domínio/repositório; esta ViewModel só coordena estado e intenção.
 */
@HiltViewModel
public class AdsListViewModel @Inject constructor(
    private val repository: AdvertisementRepository,
    private val renderer: AdsRenderer,
    @ApplicationContext private val context: Context,
) : ViewModel() {

    private val _state = MutableStateFlow(AdsListUiState())
    public val state: StateFlow<AdsListUiState> = _state.asStateFlow()

    private val adsDir: File get() = File(context.cacheDir, "anuncios")

    init {
        viewModelScope.launch {
            repository.observeAll().collect { ads ->
                _state.update { it.copy(ads = ads, loading = false) }
                loadMissingTitles(ads)
                runCatching {
                    if (adsDir.exists()) {
                        val valid = ads.map { AdsContentMapper.fileName(it.id) }.toSet()
                        adsDir.listFiles()?.forEach { file ->
                            if (file.name !in valid) file.delete()
                        }
                    }
                }
            }
        }
    }

    private fun loadMissingTitles(ads: List<Advertisement>) {
        val missing = ads.filter { it.id !in _state.value.titles }
        if (missing.isEmpty()) return
        viewModelScope.launch {
            val titles = withContext(Dispatchers.IO) {
                missing.associate { ad ->
                    val title = when (ad.kind) {
                        AdvertisementKind.BATCH -> {
                            val total = ad.items.sumOf { it.quantity }
                            "Lote com $total exemplares"
                        }
                        AdvertisementKind.INDIVIDUAL -> {
                            val exemplarId = ad.items.firstOrNull()?.exemplarId
                            exemplarId?.let { repository.getExemplar(it)?.modelName }
                                ?: "Exemplar"
                        }
                    }
                    ad.id to title
                }
            }
            _state.update { it.copy(titles = it.titles + titles) }
        }
    }

    public fun onRequestStatus(ad: Advertisement, status: AdvertisementStatus) {
        if (ad.status == status) return
        if (status == AdvertisementStatus.CLOSED) {
            _state.update { it.copy(message = UiMessage(R.string.ads_close_use_action)) }
            return
        }
        applyStatus(ad, status)
    }

    private fun applyStatus(ad: Advertisement, status: AdvertisementStatus) {
        if (_state.value.busyId != null) return
        _state.update { it.copy(busyId = ad.id, message = null) }
        viewModelScope.launch {
            repository.updateStatus(ad.id, status, ad.rowVersion).fold(
                onSuccess = {
                    _state.update {
                        it.copy(busyId = null, message = UiMessage(R.string.ads_status_updated))
                    }
                },
                onFailure = { error ->
                    _state.update {
                        it.copy(
                            busyId = null,
                            message = reactivationError(error),
                        )
                    }
                },
            )
        }
    }

    /** Carrega itens e estado real dos exemplares para o seletor de lote. */
    public fun onLoadCloseTargets(ad: Advertisement) {
        _state.update { it.copy(busyId = ad.id, message = null) }
        viewModelScope.launch {
            repository.closureTargets(ad.id).fold(
                onSuccess = { targets ->
                    _state.update {
                        it.copy(
                            busyId = null,
                            closeTargetsAdId = ad.id,
                            closeTargets = targets,
                        )
                    }
                },
                onFailure = { error ->
                    _state.update {
                        it.copy(
                            busyId = null,
                            closeTargetsAdId = null,
                            closeTargets = emptyList(),
                            message = closeError(error),
                        )
                    }
                },
            )
        }
    }

    public fun onCloseTargetsConsumed() =
        _state.update { it.copy(closeTargetsAdId = null, closeTargets = emptyList()) }

    /** Encerramento sem negociação (Desisti de vender / Outro motivo). */
    public fun onCloseAd(
        ad: Advertisement,
        reason: AdClosureReason,
        description: String? = null,
    ) {
        if (_state.value.busyId != null) return
        _state.update { it.copy(busyId = ad.id, message = null) }
        viewModelScope.launch {
            repository.closeAd(ad.id, reason, description, ad.rowVersion).fold(
                onSuccess = {
                    _state.update {
                        it.copy(
                            busyId = null,
                            message = UiMessage(R.string.ads_close_withdrawn_success),
                        )
                    }
                },
                onFailure = { error ->
                    _state.update {
                        it.copy(busyId = null, message = closeError(error))
                    }
                },
            )
        }
    }

    public fun onLoadClosures(ad: Advertisement) {
        onLoadClosures(ad.id)
    }

    /** Recarrega o histórico de encerramentos (ex.: ao voltar da tela de comprovante). */
    public fun onLoadClosures(adId: String) {
        viewModelScope.launch {
            val closures = runCatching { repository.closuresFor(adId) }.getOrDefault(emptyList())
            _state.update { it.copy(closures = it.closures + (adId to closures)) }
        }
    }

    public fun onView(ad: Advertisement) {
        if (_state.value.busyId != null) return
        _state.update { it.copy(busyId = ad.id) }
        viewModelScope.launch {
            try {
                val bytes = withContext(Dispatchers.IO) { render(ad) }
                _state.update {
                    it.copy(
                        busyId = null,
                        previews = it.previews + (ad.id to bytes),
                    )
                }
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (error: Exception) {
                _state.update {
                    it.copy(busyId = null, message = UiMessage(R.string.ad_error_render))
                }
            }
        }
    }

    public fun onShare(ad: Advertisement) {
        if (_state.value.busyId != null) return
        _state.update { it.copy(busyId = ad.id, message = null) }
        viewModelScope.launch {
            try {
                // Revalidação imediata no domínio/persistência antes de renderizar (FR-622).
                repository.validateShare(ad.id).getOrElse { error ->
                    _state.update { it.copy(busyId = null, message = shareError(error)) }
                    return@launch
                }
                val bytes = withContext(Dispatchers.IO) { render(ad) }
                val fileName = AdsContentMapper.fileName(ad.id)
                val file = withContext(Dispatchers.IO) {
                    adsDir.mkdirs()
                    File(adsDir, fileName).apply { writeBytes(bytes) }
                }
                _state.update {
                    it.copy(
                        busyId = null,
                        shareEvent = AdFile(file = file, displayName = fileName),
                    )
                }
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (error: Exception) {
                _state.update {
                    it.copy(busyId = null, message = UiMessage(R.string.ad_error_render))
                }
            }
        }
    }

    private fun shareError(error: Throwable): UiMessage = shareBlockedMessage(error)

    private fun reactivationError(error: Throwable): UiMessage = reactivationBlockedMessage(error)

    private fun closeError(error: Throwable): UiMessage {
        val validation = error as? DomainError.Validation
        return when (validation?.tag) {
            ValidationTag.AD_CLOSE_DESCRIPTION_REQUIRED ->
                UiMessage(R.string.ads_close_description_required)
            ValidationTag.AD_CLOSE_DESCRIPTION_TOO_LONG ->
                UiMessage(R.string.ads_close_description_too_long)
            ValidationTag.AD_CLOSE_BATCH_EMPTY ->
                UiMessage(R.string.ads_close_batch_empty)
            else -> UiMessage(R.string.ads_close_error)
        }
    }

    private suspend fun render(ad: Advertisement): ByteArray {
        val content = repository.buildContent(ad)
        return renderer.render(content, ad.template, ad.format)
    }

    public fun onMessageShown() = _state.update { it.copy(message = null) }

    public fun onShareHandled() = _state.update { it.copy(shareEvent = null) }
}
