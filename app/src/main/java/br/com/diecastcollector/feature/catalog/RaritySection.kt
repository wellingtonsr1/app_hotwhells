package br.com.diecastcollector.feature.catalog

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import br.com.diecastcollector.R
import br.com.diecastcollector.domain.model.HistoryEntry
import br.com.diecastcollector.ui.components.ActionEmphasis
import br.com.diecastcollector.ui.components.AppActionButton
import br.com.diecastcollector.domain.model.RarityClassification
import br.com.diecastcollector.domain.model.RarityStatus
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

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
    historySource: RarityHistorySource = hiltViewModel<RarityHistoryViewModel>(),
) {
    var pendingRemoval by remember { mutableStateOf<RarityClassification?>(null) }
    var errorCarTarget by remember { mutableStateOf<String?>(null) }
    var historyTarget by remember { mutableStateOf<RarityClassification?>(null) }
    val historyEntries by historySource.entries.collectAsState()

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
                    onOpenHistory = {
                        historyTarget = classification
                        historySource.load(classification.id)
                    },
                )
            }
        }
        // Largura pelo conteúdo: o botão de adicionar não estica para a largura da seção
        // (seção 16, FR-4041).
        AppActionButton(
            label = stringResource(R.string.rarity_add),
            emphasis = ActionEmphasis.SECONDARY,
            onClick = onAdd,
        )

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
                        val registrarErro = stringResource(
                            R.string.rarity_exemplar_action_of,
                            exemplar.internalCode,
                        )
                        TextButton(
                            onClick = { errorCarTarget = exemplar.id },
                            enabled = own.none { it.typeCode == "ERROR_CAR" },
                            modifier = Modifier.semantics { contentDescription = registrarErro },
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
                            val remover = stringResource(
                                R.string.rarity_remove_of,
                                classification.typeName,
                            )
                            TextButton(
                                onClick = { onRemove(classification) },
                                modifier = Modifier.semantics { contentDescription = remover },
                            ) {
                                Text(
                                    text = stringResource(R.string.rarity_remove),
                                    color = MaterialTheme.colorScheme.error,
                                )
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

    historyTarget?.let { classification ->
        AlertDialog(
            onDismissRequest = {
                historyTarget = null
                historySource.clear()
            },
            title = { Text(stringResource(R.string.rarity_history_title, classification.typeName)) },
            text = {
                if (historyEntries.isEmpty()) {
                    Text(stringResource(R.string.rarity_history_empty))
                } else {
                    Column(
                        modifier = Modifier
                            .heightIn(max = 360.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        historyEntries.forEach { entry ->
                            Column {
                                Text(
                                    text = historyLine(entry),
                                    style = MaterialTheme.typography.bodySmall,
                                )
                                Text(
                                    text = historyFormat().format(entry.at),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        historyTarget = null
                        historySource.clear()
                    },
                ) { Text(stringResource(R.string.rarity_history_close)) }
            },
        )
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
                ) {
                    Text(
                        text = stringResource(R.string.rarity_remove_confirm),
                        color = MaterialTheme.colorScheme.error,
                    )
                }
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
    onOpenHistory: () -> Unit,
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
        Text(
            text = stringResource(
                R.string.rarity_evidence_count,
                classification.sources.size,
                classification.photos.size,
            ),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        val editar = stringResource(R.string.rarity_edit_of, classification.typeName)
        val remover = stringResource(R.string.rarity_remove_of, classification.typeName)
        val historico = stringResource(R.string.rarity_history_of, classification.typeName)
        Row {
            TextButton(
                onClick = onEdit,
                modifier = Modifier.semantics { contentDescription = editar },
            ) { Text(stringResource(R.string.rarity_edit)) }
            TextButton(
                onClick = onRemove,
                modifier = Modifier.semantics { contentDescription = remover },
            ) {
                Text(
                    text = stringResource(R.string.rarity_remove),
                    color = MaterialTheme.colorScheme.error,
                )
            }
            TextButton(
                onClick = onOpenHistory,
                modifier = Modifier.semantics { contentDescription = historico },
            ) {
                Text(stringResource(R.string.rarity_history_action))
            }
        }
    }
}

/** Uma linha do histórico com o vocabulário do contrato (spec 021, T062). */
@Composable
private fun historyLine(entry: HistoryEntry): String = when (entry.field) {
    "created" -> stringResource(R.string.rarity_history_created, entry.newValue.orEmpty())
    "status" -> stringResource(
        R.string.rarity_history_status,
        statusLabel(entry.oldValue),
        statusLabel(entry.newValue),
    )
    "source" -> stringResource(R.string.rarity_history_source, entry.newValue.orEmpty())
    "photo" -> stringResource(R.string.rarity_history_photo_skipped, entry.oldValue.orEmpty())
    "deleted" -> stringResource(R.string.rarity_history_deleted, statusLabel(entry.oldValue))
    else -> stringResource(R.string.rarity_history_updated)
}

/** Nome de enum da situação vira o rótulo pt-BR; valor desconhecido aparece como veio. */
@Composable
private fun statusLabel(value: String?): String =
    RarityStatus.entries.firstOrNull { it.name == value }?.label() ?: value.orEmpty()

private fun historyFormat(): DateTimeFormatter =
    DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm", Locale.getDefault())
        .withZone(ZoneId.systemDefault())
