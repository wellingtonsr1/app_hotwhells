package br.com.diecastcollector.feature.labels

import android.net.Uri
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import br.com.diecastcollector.data.label.LabelExportResult
import br.com.diecastcollector.data.label.LabelOutputTarget
import br.com.diecastcollector.data.label.LabelPdfExporter
import br.com.diecastcollector.domain.label.LabelCode
import br.com.diecastcollector.domain.label.LabelItem
import br.com.diecastcollector.domain.label.LabelPreset
import br.com.diecastcollector.domain.label.LabelLayoutEngine
import br.com.diecastcollector.domain.label.LabelLayoutOutcome
import br.com.diecastcollector.domain.label.LabelPage
import br.com.diecastcollector.domain.label.LabelSheetConfig
import br.com.diecastcollector.domain.label.LabelType
import br.com.diecastcollector.domain.label.QrEncoder
import br.com.diecastcollector.domain.model.Exemplar
import br.com.diecastcollector.domain.model.LocationNode
import br.com.diecastcollector.domain.model.VariantSummary
import br.com.diecastcollector.domain.repository.ExemplarRepository
import br.com.diecastcollector.domain.repository.LabelEntityType
import br.com.diecastcollector.domain.repository.LabelPrintRecord
import br.com.diecastcollector.domain.repository.LabelRepository
import br.com.diecastcollector.domain.repository.LocationRepository
import br.com.diecastcollector.domain.repository.VariantRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Seleção e prévia do lote de etiquetas (T026–T028, FR-4013–FR-4033).
 *
 * A mesma classe serve as duas rotas: a de seleção e a de prévia, marcada pelo argumento
 * `preview`. A seleção vive no `SavedStateHandle`; a configuração vive no
 * [LabelSessionStore], em memória, para sobreviver a sair da tela e voltar (D9).
 */
@HiltViewModel
public class LabelsViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val exemplarRepository: ExemplarRepository,
    private val locationRepository: LocationRepository,
    variantRepository: VariantRepository,
    private val qrEncoder: QrEncoder,
    private val session: LabelSessionStore,
    private val labelRepository: LabelRepository,
) : ViewModel() {

    private val exporter: LabelPdfExporter = LabelPdfExporter()

    private val previewMode: Boolean = savedStateHandle.get<Boolean>(ARG_PREVIEW) ?: false

    /** Contexto de abertura: `EX:<id>`, `LC:<id>` ou `VR:<id>`, separado por vírgula (FR-4047). */
    private val presetParts: List<String> = savedStateHandle.get<String>(ARG_PRESET).orEmpty()
        .split(',')
        .filter { it.isNotBlank() }
    private val presetIds: List<String> = presetParts
        .mapNotNull { it.substringAfter(':', "").takeIf(String::isNotBlank) }

    /** A pré-seleção do ponto de entrada entra uma vez, quando a lista de registros chega. */
    private var presetApplied: Boolean = false

    private val engine = LabelLayoutEngine(qrEncoder)

    private val _state = MutableStateFlow(
        LabelsUiState(
            selectedIds = if (previewMode) {
                session.selectionIds
            } else {
                savedStateHandle.get<List<String>>(ARG_SELECTED).orEmpty()
            },
            copiesById = if (previewMode) {
                session.copiesById
            } else {
                savedStateHandle.get<Map<String, Int>>(ARG_COPIES).orEmpty()
            },
            presetIds = presetIds,
            config = session.config.value,
            loading = true,
        ),
    )
    public val state: StateFlow<LabelsUiState> = _state.asStateFlow()

    /** Páginas da prévia: mesma composição que o PDF exporta (D-07). */
    public val pages: StateFlow<List<LabelPage>> = _state
        .map { atual ->
            when (val resultado = engine.layout(atual.config, atual.template, atual.layoutItems())) {
                is LabelLayoutOutcome.Ready -> resultado.pages
                is LabelLayoutOutcome.Rejected -> emptyList()
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    init {
        viewModelScope.launch {
            combine(
                exemplarRepository.observeOwned(),
                variantRepository.observeSummaries(),
                locationRepository.observeTree(),
            ) { exemplares, variantes, arvore ->
                Pair(buildAvailable(exemplares, variantes, arvore), exemplares)
            }.collect { (disponiveis, exemplares) ->
                aplicarPreset(disponiveis, exemplares)
            }
        }
        viewModelScope.launch {
            session.config.collect { config -> _state.update { it.copy(config = config) } }
        }
    }

    public fun onToggle(entityId: String) {
        _state.update { atual ->
            val selecionados = if (entityId in atual.selectedIds) {
                atual.selectedIds - entityId
            } else {
                atual.selectedIds + entityId
            }
            atual.copy(selectedIds = selecionados)
        }
        persistSelection()
    }

    /** Soma ou tira uma cópia, entre 1 e 50 por item (FR-4016). */
    public fun onCopiesChange(entityId: String, delta: Int) {
        _state.update { atual ->
            val novo = (atual.copiesOf(entityId) + delta).coerceIn(1, MAX_COPIES)
            atual.copy(copiesById = atual.copiesById + (entityId to novo))
        }
        persistSelection()
    }

    public fun onPageChange(index: Int) {
        _state.update { atual ->
            atual.copy(pageIndex = index.coerceAtLeast(0))
        }
    }

    public fun onConfigChange(config: LabelSheetConfig) {
        session.updateConfig(config)
    }

    /** Guarda a seleção para a rota da prévia antes de navegar. */
    public fun rememberSelection() {
        session.rememberSelection(_state.value.selectedIds, _state.value.copiesById)
    }

    /** Exporta para o destino escolhido. `null` significa seletor cancelado (FR-4035). */
    public fun export(target: LabelOutputTarget?) {
        val atual = _state.value
        if (!atual.hasSelection || atual.exporting) return
        _state.update { it.copy(exporting = true, message = null) }
        viewModelScope.launch {
            val resultado = exporter.export(pages.value, target)
            _state.update {
                it.copy(
                    exporting = false,
                    message = when (resultado) {
                        is LabelExportResult.Success -> {
                            registrarGeracao(atual)
                            "PDF gravado: ${resultado.fileName}"
                        }
                        LabelExportResult.Cancelled -> null
                        is LabelExportResult.Failure -> "Não foi possível gravar o PDF."
                    },
                )
            }
        }
    }

    public fun onMessageShown() = _state.update { it.copy(message = null) }

    /** Nome do arquivo sugerido, mostrado antes de abrir o seletor. */
    public fun suggestedFileName(): String = exporter.fileNameFor(java.util.Date())

    private fun persistSelection() {        val atual = _state.value
        // A prévia não é dona da seleção: só a tela de seleção grava no estado salvo.
        if (previewMode) return
        savedState[ARG_SELECTED] = atual.selectedIds
        savedState[ARG_COPIES] = atual.copiesById
    }

    private val savedState: SavedStateHandle = savedStateHandle

    /**
     * Aplica a pré-seleção do ponto de entrada (FR-4047).
     *
     * Uma variante expande nos exemplares dela; ids que não existem na lista ficam de fora,
     * para a contagem e a prévia nunca mostrarem um registro que o usuário não pode ver.
     */
    private fun aplicarPreset(disponiveis: List<LabelItem>, exemplares: List<Exemplar>) {
        val ids = presetParts.flatMap { parte ->
            val id = parte.substringAfter(':', "")
            when {
                id.isBlank() -> emptyList()
                LabelPreset.typeOf(parte) == LabelPreset.Type.VARIANT ->
                    exemplares.filter { it.variantId == id }.map { it.id }
                else -> listOf(id)
            }
        }.distinct()
        val validos = ids.filter { id -> disponiveis.any { item -> item.entityId == id } }
        val aplicar = !presetApplied
        presetApplied = true
        _state.update { atual ->
            atual.copy(
                available = disponiveis,
                selectedIds = if (aplicar) (atual.selectedIds + validos).distinct() else atual.selectedIds,
                presetIds = ids.ifEmpty { atual.presetIds },
                loading = false,
            )
        }
        if (aplicar && validos.isNotEmpty()) persistSelection()
    }

    /**
     * Grava a geração na trilha (`history_entry`, `source = "label"`). Uma linha por
     * elemento etiquetado, com a quantidade (FR-4045). A falha não desfaz o PDF já gravado.
     */
    private fun registrarGeracao(atual: LabelsUiState) {
        val registros = atual.selectedItems.map { item ->
            LabelPrintRecord(
                entityType = if (item.type == LabelType.EXEMPLAR) {
                    LabelEntityType.EXEMPLAR
                } else {
                    LabelEntityType.LOCATION
                },
                entityId = item.entityId,
                copies = atual.copiesOf(item.entityId),
            )
        }
        viewModelScope.launch { labelRepository.recordPrint(registros) }
    }

    private fun buildAvailable(
        exemplares: List<Exemplar>,
        variantes: List<VariantSummary>,
        arvore: List<LocationNode>,
    ): List<LabelItem> {
        val porVariante = variantes.associateBy { it.variantId }
        val itens = ArrayList<LabelItem>(exemplares.size + arvore.size)

        exemplares.forEach { exemplar ->
            val resumo = porVariante[exemplar.variantId]
            itens += LabelItem(
                type = LabelType.EXEMPLAR,
                entityId = exemplar.id,
                code = exemplar.internalCode,
                name = resumo?.modelName ?: exemplar.internalCode,
                manufacturer = resumo?.manufacturerName,
                series = resumo?.colorName,
            )
        }

        fun visitar(no: LocationNode, caminho: String) {
            val atual = if (caminho.isEmpty()) no.location.name else "$caminho / ${no.location.name}"
            // O código deriva do UUID: um id fora desse formato não gera etiqueta válida e
            // não pode derrubar a tela inteira (dado vindo de fora do app).
            val codigo = runCatching { LabelCode.encode(no.location.id) }.getOrNull()
            if (codigo != null) {
                itens += LabelItem(
                    type = LabelType.LOCATION,
                    entityId = no.location.id,
                    code = codigo,
                    name = no.location.name,
                    path = atual,
                    itemCount = no.subtreeExemplarCount,
                    locationTypeName = no.location.type.name,
                )
            }
            no.children.forEach { filho -> visitar(filho, atual) }
        }
        arvore.forEach { raiz -> visitar(raiz, "") }

        return itens
    }

    public companion object {
        public const val ARG_SELECTED: String = "selectedIds"
        public const val ARG_COPIES: String = "copies"
        public const val ARG_PRESET: String = "preset"
        public const val ARG_PREVIEW: String = "preview"
        private const val MAX_COPIES: Int = 50

        /** Usado pela tela para montar o destino SAF a partir da `Uri` escolhida. */
        public fun safTarget(resolver: android.content.ContentResolver, uri: Uri): LabelOutputTarget =
            LabelPdfExporter.safTarget(resolver, uri)
    }
}
