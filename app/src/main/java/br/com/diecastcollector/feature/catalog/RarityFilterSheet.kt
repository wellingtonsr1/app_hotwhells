package br.com.diecastcollector.feature.catalog

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import br.com.diecastcollector.R
import br.com.diecastcollector.domain.model.RarityFamily
import br.com.diecastcollector.domain.model.RarityFilter
import br.com.diecastcollector.domain.model.RarityStatus
import br.com.diecastcollector.domain.model.RarityType
import br.com.diecastcollector.ui.components.DialogList
import br.com.diecastcollector.ui.components.FilterChip
import br.com.diecastcollector.ui.components.FlowChipGroup

/**
 * Filtro de raridade do Catálogo (FR-3082, FR-3102).
 *
 * Dentro de cada dimensão a seleção soma em OU (qualquer tipo selecionado); entre tipo,
 * situação e termo de busca a combinação é em E. Nada aqui apaga a pesquisa.
 */
@Composable
internal fun RarityFilterSheet(
    types: List<RarityType>,
    initial: RarityFilter,
    onDismiss: () -> Unit,
    onApply: (RarityFilter) -> Unit,
) {
    var families by remember { mutableStateOf(initial.families) }
    var typeIds by remember { mutableStateOf(initial.typeIds) }
    var statuses by remember { mutableStateOf(initial.statuses) }

    fun toggleFamily(family: RarityFamily) {
        families = if (family in families) families - family else families + family
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.rarity_filter_title)) },
        text = {
            DialogList {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = stringResource(R.string.rarity_filter_family),
                        style = MaterialTheme.typography.labelLarge,
                    )
                    FlowChipGroup {
                        RarityFamily.entries.forEach { family ->
                            FilterChip(
                                selected = family in families,
                                onClick = { toggleFamily(family) },
                                label = { Text(family.label()) },
                            )
                        }
                    }
                    Text(
                        text = stringResource(R.string.rarity_filter_type),
                        style = MaterialTheme.typography.labelLarge,
                    )
                    FlowChipGroup {
                        types.filter { it.isActive }.forEach { type ->
                            FilterChip(
                                selected = type.id in typeIds,
                                onClick = {
                                    typeIds = if (type.id in typeIds) {
                                        typeIds - type.id
                                    } else {
                                        typeIds + type.id
                                    }
                                },
                                label = { Text(type.name) },
                            )
                        }
                    }
                    Text(
                        text = stringResource(R.string.rarity_filter_status),
                        style = MaterialTheme.typography.labelLarge,
                    )
                    FlowChipGroup {
                        RarityStatus.entries.forEach { status ->
                            FilterChip(
                                selected = status in statuses,
                                onClick = {
                                    statuses = if (status in statuses) {
                                        statuses - status
                                    } else {
                                        statuses + status
                                    }
                                },
                                label = { Text(status.label()) },
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    onApply(RarityFilter(typeIds = typeIds, families = families, statuses = statuses))
                },
            ) { Text(stringResource(R.string.rarity_filter_apply)) }
        },
        dismissButton = {
            TextButton(onClick = { onApply(RarityFilter()) }) {
                Text(stringResource(R.string.rarity_filter_clear))
            }
        },
    )
}
