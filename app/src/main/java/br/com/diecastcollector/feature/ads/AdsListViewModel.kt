package br.com.diecastcollector.feature.ads

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import br.com.diecastcollector.R
import br.com.diecastcollector.data.ads.AdsContentMapper
import br.com.diecastcollector.data.ads.AdsRenderer
import br.com.diecastcollector.domain.model.AdFile
import br.com.diecastcollector.domain.model.Advertisement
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
    val confirmClosed: Advertisement? = null,
    val shareEvent: AdFile? = null,
)

/**
 * Meus anúncios (spec 038, US5).
 *
 * O estado do anúncio muda só aqui; nenhuma chamada altera exemplar, oferta ou negociação.
 * Anúncio Retirado não é compartilhado: a tela orienta reativar. Não há exclusão definitiva.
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
            _state.update { it.copy(confirmClosed = ad) }
        } else {
            applyStatus(ad, status)
        }
    }

    public fun onConfirmClosed() {
        val ad = _state.value.confirmClosed ?: return
        _state.update { it.copy(confirmClosed = null) }
        applyStatus(ad, AdvertisementStatus.CLOSED)
    }

    public fun onDismissConfirm() = _state.update { it.copy(confirmClosed = null) }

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
                onFailure = {
                    _state.update {
                        it.copy(busyId = null, message = UiMessage(R.string.ads_error_status))
                    }
                },
            )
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
        if (ad.status == AdvertisementStatus.WITHDRAWN) {
            _state.update {
                it.copy(message = UiMessage(R.string.ads_withdrawn_block_text))
            }
            return
        }
        if (_state.value.busyId != null) return
        _state.update { it.copy(busyId = ad.id, message = null) }
        viewModelScope.launch {
            try {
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

    private suspend fun render(ad: Advertisement): ByteArray {
        val content = repository.buildContent(ad)
        return renderer.render(content, ad.template, ad.format)
    }

    public fun onMessageShown() = _state.update { it.copy(message = null) }

    public fun onShareHandled() = _state.update { it.copy(shareEvent = null) }
}
