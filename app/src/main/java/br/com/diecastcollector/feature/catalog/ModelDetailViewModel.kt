package br.com.diecastcollector.feature.catalog

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import br.com.diecastcollector.domain.model.CarModel
import br.com.diecastcollector.domain.model.RealVehicle
import br.com.diecastcollector.domain.model.VariantSummary
import br.com.diecastcollector.domain.repository.CarModelRepository
import br.com.diecastcollector.domain.repository.ManufacturerRepository
import br.com.diecastcollector.domain.repository.RarityRepository
import br.com.diecastcollector.domain.repository.RealVehicleRepository
import br.com.diecastcollector.domain.repository.VariantRepository
import br.com.diecastcollector.navigation.RouteArgs
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn

/**
 * Estado da tela de leitura do modelo (D-05): cabeçalho, veículo real, variantes e totais.
 *
 * Nenhum campo é armazenado: `variantCount` e `exemplarCount` são derivados da própria
 * lista (FR-810), e a contagem de exemplares já vem contada no SQL (Art. I.2). Campo
 * opcional ausente permanece `null` — quem escolhe o texto «não informado» é a tela
 * (FR-819, Art. IV).
 */
public data class ModelDetailUiState(
    val modelId: String = "",
    val modelName: String = "",
    val manufacturerName: String? = null,
    val scale: String? = null,
    val bodyType: String? = null,
    val material: String? = null,
    val countryOfManufacture: String? = null,
    val notes: String? = null,
    val realVehicle: RealVehicle? = null,
    val variants: List<VariantSummary> = emptyList(),
    /** Variantes do modelo com ao menos um tipo de raridade (spec 021, T053). */
    val classifiedVariantCount: Int = 0,
    val highlightVariantId: String? = null,
    val archived: Boolean = false,
    val notFound: Boolean = false,
    val loading: Boolean = true,
) {
    public val variantCount: Int get() = variants.size

    public val exemplarCount: Int get() = variants.sumOf { it.exemplarCount }

    /** A seção de detalhes só existe quando há o que mostrar (FR-809). */
    public val hasDetails: Boolean
        get() = listOfNotNull(bodyType, material, countryOfManufacture, notes).isNotEmpty()
}

/**
 * Lê o modelo pedido pela rota, o fabricante e o veículo real de apoio, e as variantes.
 *
 * O cabeçalho reage a cada emissão do modelo (`flatMapLatest`): editar nome, escala ou
 * veículo atualiza a tela sem recarga manual (FR-820). Fabricante e veículo são lidos
 * **por id**, nunca carregando o catálogo inteiro (FR-830). Nenhuma regra de negócio vive
 * aqui (II.2): a tela só apresenta o que o domínio devolve.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
public class ModelDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    models: CarModelRepository,
    manufacturers: ManufacturerRepository,
    vehicles: RealVehicleRepository,
    variants: VariantRepository,
    rarityRepository: RarityRepository,
) : ViewModel() {

    private val modelId: String = savedStateHandle[RouteArgs.MODEL_ID] ?: ""

    private val highlightVariantId: String? = savedStateHandle[RouteArgs.VARIANT_ID]

    /** O modelo e o que depende dele; `model == null` cobre id ausente e id inexistente. */
    private data class Header(
        val model: CarModel? = null,
        val manufacturerName: String? = null,
        val realVehicle: RealVehicle? = null,
    )

    private val header: Flow<Header> = models.observeById(modelId).flatMapLatest { model ->
        if (model == null) {
            flowOf(Header())
        } else {
            flow {
                emit(
                    Header(
                        model = model,
                        manufacturerName = manufacturers.findById(model.manufacturerId)?.name,
                        realVehicle = model.realVehicleId?.let { vehicles.findById(it) },
                    ),
                )
            }
        }
    }

    public val state: StateFlow<ModelDetailUiState> = combine(
        header,
        variants.observeSummariesByModel(modelId),
        rarityRepository.observeBadges(),
    ) { loaded, summaries, badges ->
        val model = loaded.model
        ModelDetailUiState(
            modelId = modelId,
            modelName = model?.name.orEmpty(),
            manufacturerName = loaded.manufacturerName,
            scale = model?.scale,
            bodyType = model?.bodyType,
            material = model?.material,
            countryOfManufacture = model?.countryOfManufacture,
            notes = model?.notes,
            realVehicle = loaded.realVehicle,
            variants = summaries,
            classifiedVariantCount = summaries.count { !badges[it.variantId]?.badges.isNullOrEmpty() },
            highlightVariantId = highlightVariantId,
            archived = model?.archivedAt != null,
            notFound = model == null,
            loading = false,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
        initialValue = ModelDetailUiState(modelId = modelId, highlightVariantId = highlightVariantId),
    )

    private companion object {
        const val STOP_TIMEOUT_MS = 5_000L
    }
}
