package br.com.diecastcollector.feature.catalog

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import br.com.diecastcollector.domain.model.Manufacturer
import br.com.diecastcollector.domain.model.Photo
import br.com.diecastcollector.domain.model.Series
import br.com.diecastcollector.domain.repository.ExemplarRepository
import br.com.diecastcollector.domain.repository.ManufacturerRepository
import br.com.diecastcollector.domain.repository.PhotoRepository
import br.com.diecastcollector.domain.repository.SeriesRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * Dados de apoio que o editor consome. A interface deixa a folha testável sem Hilt.
 */
internal interface RarityEditorOptions {
    public val manufacturers: StateFlow<List<Manufacturer>>
    public val series: StateFlow<List<Series>>
    public val photos: StateFlow<List<Photo>>
    public fun onManufacturerSelected(id: String?)
    public fun loadPhotos(variantId: String?, exemplarId: String?)
}

/**
 * Dados de apoio do editor de raridade (spec 021, T034/T061).
 *
 * Fabricante e série são opcionais na classificação: o fabricante lista os ativos e a série
 * só aparece depois dele, porque `SeriesRepository` consulta por fabricante. As fotos são as
 * já existentes — do exemplar ou, na classificação da variante, dos exemplares dela — e são
 * apenas referenciadas, sem copiar arquivo (D-06).
 */
@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
internal class RarityEditorOptionsViewModel @Inject constructor(
    manufacturerRepository: ManufacturerRepository,
    private val seriesRepository: SeriesRepository,
    private val photoRepository: PhotoRepository,
    private val exemplarRepository: ExemplarRepository,
) : ViewModel(), RarityEditorOptions {

    override val manufacturers: StateFlow<List<Manufacturer>> =
        manufacturerRepository.observeActive()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    private val manufacturerId = MutableStateFlow<String?>(null)

    override val series: StateFlow<List<Series>> = manufacturerId
        .flatMapLatest { id ->
            if (id.isNullOrBlank()) {
                flowOf(emptyList())
            } else {
                seriesRepository.observeByManufacturer(id)
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    private val _photos = MutableStateFlow<List<Photo>>(emptyList())
    override val photos: StateFlow<List<Photo>> = _photos.asStateFlow()

    override fun onManufacturerSelected(id: String?) {
        manufacturerId.value = id
    }

    /** Carrega as fotos existentes do alvo; sem alvo não há o que selecionar. */
    override fun loadPhotos(variantId: String?, exemplarId: String?) {
        viewModelScope.launch {
            _photos.value = when {
                !exemplarId.isNullOrBlank() ->
                    photoRepository.observeByExemplar(exemplarId).first()

                !variantId.isNullOrBlank() ->
                    exemplarRepository.observeByVariant(variantId).first()
                        .flatMap { exemplar -> photoRepository.observeByExemplar(exemplar.id).first() }

                else -> emptyList()
            }
        }
    }

    private companion object {
        const val STOP_TIMEOUT_MS = 5_000L
    }
}
