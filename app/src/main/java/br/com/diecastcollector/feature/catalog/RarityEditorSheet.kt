package br.com.diecastcollector.feature.catalog

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp
import br.com.diecastcollector.R
import br.com.diecastcollector.domain.model.RarityClassification
import br.com.diecastcollector.domain.model.RarityClassificationDraft
import br.com.diecastcollector.domain.model.RarityFamily
import br.com.diecastcollector.domain.model.RaritySourceCategory
import br.com.diecastcollector.domain.model.RaritySourceDraft
import br.com.diecastcollector.domain.model.RarityStatus
import br.com.diecastcollector.domain.model.RarityTargetScope
import br.com.diecastcollector.domain.model.RarityType
import br.com.diecastcollector.ui.components.FilterChip
import br.com.diecastcollector.ui.components.FlowChipGroup

/**
 * Editor de classificação (FR-3066–FR-3073, D-02).
 *
 * O tipo nunca vem pré-selecionado (SC-3028): o usuário escolhe a família e o tipo. A
 * situação nasce «informada pelo colecionador» e «Confirmada» exige fonte de categoria
 * elegível; a mensagem aparece quando a combinação é inválida.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun RarityEditorSheet(
    types: List<RarityType>,
    initial: RarityClassification?,
    exemplarId: String? = null,
    onDismiss: () -> Unit,
    onSave: (RarityClassificationDraft) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = if (exemplarId == null) RarityTargetScope.VARIANT else RarityTargetScope.EXEMPLAR
    val available = types.filter { it.isActive && it.targetScope == scope }

    var typeId by remember(initial) { mutableStateOf(initial?.typeId) }
    var status by remember(initial) { mutableStateOf(initial?.status ?: RarityStatus.REPORTED) }
    var editionName by remember(initial) { mutableStateOf(initial?.editionName.orEmpty()) }
    var editionCode by remember(initial) { mutableStateOf(initial?.editionCode.orEmpty()) }
    var year by remember(initial) { mutableStateOf(initial?.year?.toString().orEmpty()) }
    var quantity by remember(initial) { mutableStateOf(initial?.productionQuantity?.toString().orEmpty()) }
    var region by remember(initial) { mutableStateOf(initial?.region.orEmpty()) }
    var eventName by remember(initial) { mutableStateOf(initial?.eventName.orEmpty()) }
    var storeName by remember(initial) { mutableStateOf(initial?.storeName.orEmpty()) }
    var features by remember(initial) { mutableStateOf(initial?.specialFeatures.orEmpty()) }
    var notes by remember(initial) { mutableStateOf(initial?.notes.orEmpty()) }
    var sources by remember(initial) {
        mutableStateOf(
            initial?.sources?.map { source ->
                RaritySourceDraft(
                    category = source.category,
                    title = source.title,
                    reference = source.reference,
                    consultedAt = source.consultedAt,
                    notes = source.notes,
                )
            }.orEmpty(),
        )
    }
    var sourceTitle by remember { mutableStateOf("") }
    var sourceCategory by remember { mutableStateOf(RaritySourceCategory.MANUFACTURER_OFFICIAL) }
    var sourceReference by remember { mutableStateOf("") }

    val eligibleSource = sources.any { it.category.isEligible }
    val confirmationBlocked = status == RarityStatus.CONFIRMED && !eligibleSource

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = stringResource(
                    if (initial == null) R.string.rarity_editor_title_new else R.string.rarity_editor_title_edit,
                ),
                style = MaterialTheme.typography.titleLarge,
            )

            Text(
                text = stringResource(R.string.rarity_type_label),
                style = MaterialTheme.typography.labelLarge,
            )
            RarityFamily.entries.forEach { family ->
                val familyTypes = available.filter { it.family == family }
                if (familyTypes.isNotEmpty()) {
                    Text(text = family.label(), style = MaterialTheme.typography.labelLarge)
                    FlowChipGroup {
                        familyTypes.forEach { type ->
                            FilterChip(
                                selected = typeId == type.id,
                                onClick = { typeId = type.id },
                                label = { Text(type.name) },
                            )
                        }
                    }
                }
            }

            Text(
                text = stringResource(R.string.rarity_status_label),
                style = MaterialTheme.typography.labelLarge,
            )
            FlowChipGroup {
                RarityStatus.entries.forEach { value ->
                    FilterChip(
                        selected = status == value,
                        onClick = { status = value },
                        label = { Text(value.label()) },
                    )
                }
            }
            if (confirmationBlocked) {
                Text(
                    text = stringResource(R.string.rarity_status_requires_source),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }

            Text(
                text = stringResource(R.string.rarity_source_label),
                style = MaterialTheme.typography.labelLarge,
            )
            sources.forEachIndexed { index, source ->
                Row(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "${source.title} (${source.category.label()})",
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    TextButton(onClick = { sources = sources.filterIndexed { i, _ -> i != index } }) {
                        Text(stringResource(R.string.rarity_source_remove))
                    }
                }
            }
            OutlinedTextField(
                value = sourceTitle,
                onValueChange = { sourceTitle = it },
                label = { Text(stringResource(R.string.rarity_source_title)) },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
            )
            FlowChipGroup {
                RaritySourceCategory.entries.forEach { category ->
                    FilterChip(
                        selected = sourceCategory == category,
                        onClick = { sourceCategory = category },
                        label = { Text(category.label()) },
                    )
                }
            }
            OutlinedTextField(
                value = sourceReference,
                onValueChange = { sourceReference = it },
                label = { Text(stringResource(R.string.rarity_source_reference)) },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
            )
            TextButton(
                onClick = {
                    val title = sourceTitle.trim()
                    if (title.isNotEmpty()) {
                        sources = sources + RaritySourceDraft(
                            category = sourceCategory,
                            title = title,
                            reference = sourceReference.trim().takeIf { it.isNotEmpty() },
                        )
                    }
                    sourceTitle = ""
                    sourceReference = ""
                },
                enabled = sourceTitle.isNotBlank(),
            ) { Text(stringResource(R.string.rarity_source_add)) }

            OutlinedTextField(
                value = editionName,
                onValueChange = { editionName = it },
                label = { Text(stringResource(R.string.rarity_field_edition)) },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
            )
            OutlinedTextField(
                value = editionCode,
                onValueChange = { editionCode = it },
                label = { Text(stringResource(R.string.rarity_field_code)) },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = year,
                    onValueChange = { year = it.filter(Char::isDigit) },
                    label = { Text(stringResource(R.string.rarity_field_year)) },
                    modifier = Modifier.weight(1f),
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                )
                OutlinedTextField(
                    value = quantity,
                    onValueChange = { quantity = it.filter(Char::isDigit) },
                    label = { Text(stringResource(R.string.rarity_field_quantity)) },
                    modifier = Modifier.weight(1f),
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                )
            }
            OutlinedTextField(
                value = region,
                onValueChange = { region = it },
                label = { Text(stringResource(R.string.rarity_field_region)) },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
            )
            OutlinedTextField(
                value = eventName,
                onValueChange = { eventName = it },
                label = { Text(stringResource(R.string.rarity_field_event)) },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
            )
            OutlinedTextField(
                value = storeName,
                onValueChange = { storeName = it },
                label = { Text(stringResource(R.string.rarity_field_store)) },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
            )
            OutlinedTextField(
                value = features,
                onValueChange = { features = it },
                label = { Text(stringResource(R.string.rarity_field_features)) },
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text(stringResource(R.string.rarity_field_notes)) },
                modifier = Modifier.fillMaxWidth(),
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
            ) {
                TextButton(onClick = onDismiss) {
                    Text(stringResource(R.string.common_cancel))
                }
                Button(
                    onClick = {
                        val chosen = typeId ?: return@Button
                        onSave(
                            RarityClassificationDraft(
                                id = initial?.id,
                                typeId = chosen,
                                variantId = initial?.variantId.orEmpty(),
                                exemplarId = exemplarId ?: initial?.exemplarId,
                                status = status,
                                editionName = editionName.trim().takeIf { it.isNotEmpty() },
                                year = year.toIntOrNull(),
                                editionCode = editionCode.trim().takeIf { it.isNotEmpty() },
                                productionQuantity = quantity.toIntOrNull(),
                                region = region.trim().takeIf { it.isNotEmpty() },
                                eventName = eventName.trim().takeIf { it.isNotEmpty() },
                                storeName = storeName.trim().takeIf { it.isNotEmpty() },
                                specialFeatures = features.trim().takeIf { it.isNotEmpty() },
                                notes = notes.trim().takeIf { it.isNotEmpty() },
                                sources = sources,
                                photoIds = initial?.photoIds.orEmpty(),
                            ),
                        )
                    },
                    enabled = typeId != null && !confirmationBlocked,
                ) {
                    Text(stringResource(R.string.rarity_editor_save))
                }
            }
        }
    }
}
