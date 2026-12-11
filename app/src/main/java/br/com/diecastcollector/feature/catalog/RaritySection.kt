package br.com.diecastcollector.feature.catalog

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import br.com.diecastcollector.R
import br.com.diecastcollector.domain.model.RarityClassification

/**
 * Bloco «Classificações» da ficha da variante (FR-3081, FR-3090–FR-3092).
 *
 * Cada linha mostra tipo, situação e fonte resumida — nunca «rara» isolado. O bloco de
 * exemplares registra Error Car na unidade física (D-01, FR-3064) sem selo na variante.
 */
@Composable
internal fun RaritySection(
    classifications: List<RarityClassification>,
    exemplarClassifications: List<RarityClassification>,
    exemplars: List<VariantExemplarOption>,
    itemsEnabled: Boolean,
    onAdd: () -> Unit,
    onEdit: (RarityClassification) -> Unit,
    onRemove: (RarityClassification) -> Unit,
    onAddErrorCar: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var pendingRemoval by remember { mutableStateOf<RarityClassification?>(null) }
    var errorCarTarget by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(
            text = stringResource(R.string.rarity_section_title),
            style = MaterialTheme.typography.titleMedium,
        )
        if (!itemsEnabled) {
            Text(
                text = stringResource(R.string.rarity_section_hint_new),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            return@Column
        }
        if (classifications.isEmpty()) {
            Text(
                text = stringResource(R.string.rarity_section_empty),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else {
            classifications.forEach { classification ->
                RarityRow(
                    classification = classification,
                    onEdit = { onEdit(classification) },
                    onRemove = { pendingRemoval = classification },
                )
            }
        }
        OutlinedButton(onClick = onAdd, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.rarity_add))
        }

        if (exemplars.isNotEmpty()) {
            HorizontalDivider()
            Text(
                text = stringResource(R.string.rarity_exemplar_title),
                style = MaterialTheme.typography.titleSmall,
            )
            exemplars.forEach { exemplar ->
                val own = exemplarClassifications.filter { it.exemplarId == exemplar.id }
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = exemplar.internalCode,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.weight(1f),
                        )
                        TextButton(
                            onClick = { errorCarTarget = exemplar.id },
                            enabled = own.none { it.typeCode == "ERROR_CAR" },
                        ) {
                            Text(stringResource(R.string.rarity_exemplar_action))
                        }
                    }
                    own.forEach { classification ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "${classification.typeName} · ${classification.status.label()}",
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.weight(1f),
                            )
                            TextButton(onClick = { onRemove(classification) }) {
                                Text(stringResource(R.string.rarity_remove))
                            }
                        }
                    }
                }
            }
            if (exemplarClassifications.isEmpty()) {
                Text(
                    text = stringResource(R.string.rarity_exemplar_empty),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }

    pendingRemoval?.let { classification ->
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { pendingRemoval = null },
            title = { Text(stringResource(R.string.rarity_remove_title)) },
            text = { Text(stringResource(R.string.rarity_remove_body)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        pendingRemoval = null
                        onRemove(classification)
                    },
                ) { Text(stringResource(R.string.rarity_remove_confirm)) }
            },
            dismissButton = {
                TextButton(onClick = { pendingRemoval = null }) {
                    Text(stringResource(R.string.common_cancel))
                }
            },
        )
    }

    errorCarTarget?.let { exemplarId ->
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { errorCarTarget = null },
            title = { Text(stringResource(R.string.rarity_exemplar_action)) },
            text = { Text(stringResource(R.string.rarity_field_notes)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        errorCarTarget = null
                        onAddErrorCar(exemplarId)
                    },
                ) { Text(stringResource(R.string.rarity_exemplar_action)) }
            },
            dismissButton = {
                TextButton(onClick = { errorCarTarget = null }) {
                    Text(stringResource(R.string.common_cancel))
                }
            },
        )
    }
}

@Composable
private fun RarityRow(
    classification: RarityClassification,
    onEdit: () -> Unit,
    onRemove: () -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = classification.typeName,
            style = MaterialTheme.typography.bodyLarge,
        )
        Text(
            text = classification.status.label(),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = if (classification.productionQuantity != null) {
                "${stringResource(R.string.rarity_field_quantity)}: ${classification.productionQuantity}"
            } else {
                stringResource(R.string.rarity_quantity_unknown)
            },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        classification.primarySource?.let { source ->
            Text(
                text = "${stringResource(R.string.rarity_source_label)}: ${source.title} (${source.category.label()})",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Row {
            TextButton(onClick = onEdit) { Text(stringResource(R.string.rarity_edit)) }
            TextButton(onClick = onRemove) { Text(stringResource(R.string.rarity_remove)) }
        }
    }
}
