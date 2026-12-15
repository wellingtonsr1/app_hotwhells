package br.com.diecastcollector.feature.labels

import br.com.diecastcollector.domain.label.LabelItem
import br.com.diecastcollector.domain.label.LabelLayoutEngine
import br.com.diecastcollector.domain.label.LabelLayoutOutcome
import br.com.diecastcollector.domain.label.LabelPage
import br.com.diecastcollector.domain.label.LabelSheetConfig
import br.com.diecastcollector.domain.label.LabelTemplate
import br.com.diecastcollector.domain.label.LabelTemplates
import br.com.diecastcollector.domain.label.QrEncoder

/**
 * Estado da seleção e da prévia (T026, spec 023 FR-4013–FR-4026).
 *
 * Imutável e sem Android: a tela recebe este estado e devolve intenções. Assim a contagem de
 * etiquetas e a prévia podem ser provadas sem banco e sem emulador.
 */
public data class LabelsUiState(
    val available: List<LabelItem> = emptyList(),
    val selectedIds: List<String> = emptyList(),
    val copiesById: Map<String, Int> = emptyMap(),
    val presetIds: List<String> = emptyList(),
    val config: LabelSheetConfig = LabelTemplates.configFor(),
    val pageIndex: Int = 0,
    val loading: Boolean = false,
    val exporting: Boolean = false,
    val message: String? = null,
) {

    /** Modelo escolhido; o identificador da configuração sempre aponta para um modelo válido. */
    public val template: LabelTemplate
        get() = LabelTemplates.byId(config.templateId) ?: LabelTemplates.DEFAULT

    public val selectedItems: List<LabelItem>
        get() {
            val escolhidos = selectedIds.toSet()
            return available.filter { it.entityId in escolhidos }
        }

    /**
     * Registros que chegaram por mais de uma entrada: `presetIds` guarda só os repetidos,
     * e a tela avisa sem marcar quem veio por uma única entrada (FR-4015, RN-07).
     */
    public val duplicates: List<String>
        get() = selectedIds.filter { it in presetIds }.distinct()

    public fun isSelected(entityId: String): Boolean = entityId in selectedIds

    public fun copiesOf(entityId: String): Int = copiesById[entityId] ?: 1

    public val totalLabels: Int
        get() = selectedItems.sumOf { copiesOf(it.entityId) }

    public val hasSelection: Boolean
        get() = selectedIds.isNotEmpty()

    public fun layoutItems(): List<LabelItem> =
        selectedItems.map { item -> item.copy(copies = copiesOf(item.entityId)) }

    public fun pages(encoder: QrEncoder): List<LabelPage> =
        when (val resultado = LabelLayoutEngine(encoder).layout(config, template, layoutItems())) {
            is LabelLayoutOutcome.Ready -> resultado.pages
            is LabelLayoutOutcome.Rejected -> emptyList()
        }
}
