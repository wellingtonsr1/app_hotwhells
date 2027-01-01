package br.com.diecastcollector.feature.locations

import br.com.diecastcollector.domain.model.InventoryItem
import br.com.diecastcollector.domain.model.Location

/**
 * Regras puras da movimentação em lote (spec 041, D-041-02/D-041-05/D-041-06/D-041-08).
 *
 * Ficam fora do ViewModel e longe de Android para serem testadas sem UI nem banco.
 */

/** Item selecionado: ID do exemplar, origem real e versão lida (data-contract §5). */
public data class SelectedItem(
    val exemplarId: String,
    val locationId: String?,
    val rowVersion: Long,
)

/** Origem agrupada da seleção; `label == null` significa «Sem localização». */
public data class BatchOrigin(
    val locationId: String?,
    val label: String?,
    val count: Int,
)

/** Opção do seletor de destino: ID e caminho hierárquico («Estante / Prateleira 1»). */
public data class LocationOption(
    val id: String,
    val label: String,
)

/**
 * Normaliza a observação da operação com a mesma regra do fluxo individual:
 * `trim()` e texto em branco vira `null` (FR-829; D-041-08).
 */
internal fun normalizeMoveNote(note: String?): String? = note?.trim()?.ifBlank { null }

/** Itens exibidos para o termo de pesquisa atual (mesmo predicado do Catálogo/Localizações). */
internal fun visibleItems(items: List<InventoryItem>, query: String): List<InventoryItem> =
    if (query.isBlank()) items else items.filter { locationSearchMatches(it.title, query) }

/** IDs selecionados que saíram do escopo ou mudaram de origem/versão (FR-837). */
internal fun invalidSelectedIds(
    selected: Map<String, SelectedItem>,
    currentItems: List<InventoryItem>,
): Set<String> {
    if (selected.isEmpty()) return emptySet()
    val current = currentItems.associateBy { it.exemplarId }
    return selected.filterValues { choice ->
        val item = current[choice.exemplarId]
        item == null || item.locationId != choice.locationId || item.rowVersion != choice.rowVersion
    }.keys
}

/** Agrupa a seleção pela origem real, com «Sem localização» ao final e demais em ordem de nome. */
internal fun groupSelectionByOrigin(
    selected: Collection<SelectedItem>,
    labelOf: (String) -> String?,
): List<BatchOrigin> = selected
    .groupBy { it.locationId }
    .map { (locationId, items) ->
        BatchOrigin(locationId = locationId, label = locationId?.let(labelOf), count = items.size)
    }
    .sortedWith(
        compareBy<BatchOrigin>(
            { it.label == null },
            { it.label?.lowercase().orEmpty() },
            { it.locationId.orEmpty() },
        ),
    )

/** Quantos selecionados já estão na localização de destino (destino «Sem localização» não colide). */
internal fun selectedAtDestinationCount(
    selected: Collection<SelectedItem>,
    destinationId: String?,
): Int = if (destinationId == null) 0 else selected.count { it.locationId == destinationId }

/**
 * Rótulo hierárquico de cada localização conhecida («Pai / Filho»).
 * Pais ausentes (arquivados fora da lista) não quebram o caminho: o nome vale como está.
 */
internal fun locationLabelsById(locations: List<Location>): Map<String, String> {
    val byId = locations.associateBy { it.id }
    val cache = mutableMapOf<String, String>()

    fun labelOf(id: String, visiting: Set<String>): String {
        cache[id]?.let { return it }
        val location = byId[id] ?: return id
        val parentId = location.parentId
        val label = if (parentId != null && parentId !in visiting && byId.containsKey(parentId)) {
            labelOf(parentId, visiting + id) + " / " + location.name
        } else {
            location.name
        }
        cache[id] = label
        return label
    }

    return locations.associate { it.id to labelOf(it.id, emptySet()) }
}

/** Opções de destino: árvore das localizações ativas em pré-ordem, com o caminho hierárquico. */
internal fun destinationOptions(active: List<Location>): List<LocationOption> {
    val labels = locationLabelsById(active)
    val known = active.map { it.id }.toSet()
    val children = active.groupBy { location -> location.parentId?.takeIf { it in known } }
    val options = mutableListOf<LocationOption>()

    fun visit(parentId: String?) {
        children[parentId].orEmpty().forEach { location ->
            options += LocationOption(location.id, labels[location.id] ?: location.name)
            visit(location.id)
        }
    }
    visit(null)
    return options
}

/** Codificação compacta da seleção para o `SavedStateHandle` (T011). */
internal fun encodeBatchSelection(selected: Map<String, SelectedItem>): String =
    selected.values.joinToString("\n") { item ->
        listOf(item.exemplarId, item.locationId.orEmpty(), item.rowVersion.toString()).joinToString("\t")
    }

/** Lê a seleção persistida; linhas inválidas são ignoradas (estado seguro após morte do processo). */
internal fun decodeBatchSelection(raw: String?): Map<String, SelectedItem> =
    raw.orEmpty().lineSequence()
        .filter { it.isNotBlank() }
        .mapNotNull { line ->
            val parts = line.split("\t")
            if (parts.size != 3) return@mapNotNull null
            val version = parts[2].toLongOrNull() ?: return@mapNotNull null
            SelectedItem(parts[0], parts[1].ifEmpty { null }, version)
        }
        .associateBy { it.exemplarId }
