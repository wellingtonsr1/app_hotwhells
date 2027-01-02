package br.com.diecastcollector.feature.catalog

import androidx.compose.foundation.layout.Arrangement
import br.com.diecastcollector.ui.components.AppActionButton
import br.com.diecastcollector.ui.components.ActionEmphasis
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import br.com.diecastcollector.R
import br.com.diecastcollector.domain.model.RarityClassification
import br.com.diecastcollector.domain.model.RarityClassificationDraft
import br.com.diecastcollector.domain.model.RarityFamily
import br.com.diecastcollector.domain.model.RarityPhotoEvidence
import br.com.diecastcollector.domain.model.RaritySourceCategory
import br.com.diecastcollector.domain.model.RaritySourceDraft
import br.com.diecastcollector.domain.model.RarityStatus
import br.com.diecastcollector.domain.model.RarityTargetScope
import br.com.diecastcollector.domain.model.RarityType
import br.com.diecastcollector.ui.components.FilterChip
import br.com.diecastcollector.ui.components.FlowChipGroup
import br.com.diecastcollector.ui.components.SelectionCheckbox
import coil.compose.AsyncImage
import java.io.File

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
    variantId: String? = null,
    onDismiss: () -> Unit,
    onSave: (RarityClassificationDraft) -> Unit,
    options: RarityEditorOptions = hiltViewModel<RarityEditorOptionsViewModel>(),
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

    // T034: série e fabricante opcionais; a série só é consultada depois do fabricante.
    var manufacturerId by remember(initial) { mutableStateOf(initial?.manufacturerId) }
    var seriesId by remember(initial) { mutableStateOf(initial?.seriesId) }
    var manufacturerMenu by remember { mutableStateOf(false) }
    var seriesMenu by remember { mutableStateOf(false) }
    val manufacturers by options.manufacturers.collectAsState()
    val seriesOptions by options.series.collectAsState()
    val manufacturerName = manufacturers.firstOrNull { it.id == manufacturerId }?.name
    val seriesName = seriesOptions.firstOrNull { it.id == seriesId }?.name

    // T061: fotos existentes do exemplar (ou dos exemplares da variante), sem copiar arquivo.
    var photoEvidence by remember(initial) { mutableStateOf(initial?.photos.orEmpty()) }
    val availablePhotos by options.photos.collectAsState()
    val context = LocalContext.current

    LaunchedEffect(Unit) { options.onManufacturerSelected(manufacturerId) }
    LaunchedEffect(variantId, exemplarId) { options.loadPhotos(variantId, exemplarId) }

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
                    val removerFonte = stringResource(
                        R.string.rarity_source_remove_of,
                        source.title,
                    )
                    TextButton(
                        onClick = { sources = sources.filterIndexed { i, _ -> i != index } },
                        modifier = Modifier.semantics { contentDescription = removerFonte },
                    ) {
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

            ExposedDropdownMenuBox(
                expanded = manufacturerMenu,
                onExpandedChange = { manufacturerMenu = it },
            ) {
                OutlinedTextField(
                    value = manufacturerName
                        ?: stringResource(R.string.rarity_field_none),
                    onValueChange = {},
                    readOnly = true,
                    singleLine = true,
                    label = { Text(stringResource(R.string.rarity_field_manufacturer)) },
                    trailingIcon = {
                        ExposedDropdownMenuDefaults.TrailingIcon(expanded = manufacturerMenu)
                    },
                    modifier = Modifier
                        .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                        .fillMaxWidth(),
                )
                ExposedDropdownMenu(
                    expanded = manufacturerMenu,
                    onDismissRequest = { manufacturerMenu = false },
                ) {
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.rarity_field_none)) },
                        onClick = {
                            manufacturerId = null
                            seriesId = null
                            options.onManufacturerSelected(null)
                            manufacturerMenu = false
                        },
                    )
                    manufacturers.forEach { manufacturer ->
                        DropdownMenuItem(
                            text = { Text(manufacturer.name) },
                            onClick = {
                                manufacturerId = manufacturer.id
                                seriesId = null
                                options.onManufacturerSelected(manufacturer.id)
                                manufacturerMenu = false
                            },
                        )
                    }
                }
            }

            ExposedDropdownMenuBox(
                expanded = seriesMenu,
                onExpandedChange = {
                    if (manufacturerId != null && seriesOptions.isNotEmpty()) seriesMenu = it
                },
            ) {
                OutlinedTextField(
                    value = seriesName ?: stringResource(R.string.rarity_field_none),
                    onValueChange = {},
                    readOnly = true,
                    singleLine = true,
                    enabled = manufacturerId != null && seriesOptions.isNotEmpty(),
                    label = { Text(stringResource(R.string.rarity_field_series)) },
                    trailingIcon = {
                        ExposedDropdownMenuDefaults.TrailingIcon(expanded = seriesMenu)
                    },
                    modifier = Modifier
                        .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                        .fillMaxWidth(),
                )
                ExposedDropdownMenu(
                    expanded = seriesMenu,
                    onDismissRequest = { seriesMenu = false },
                ) {
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.rarity_field_none)) },
                        onClick = {
                            seriesId = null
                            seriesMenu = false
                        },
                    )
                    seriesOptions.forEach { series ->
                        DropdownMenuItem(
                            text = { Text(series.name) },
                            onClick = {
                                seriesId = series.id
                                seriesMenu = false
                            },
                        )
                    }
                }
            }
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

            if (availablePhotos.isNotEmpty()) {
                Text(
                    text = stringResource(R.string.rarity_photos_label),
                    style = MaterialTheme.typography.labelLarge,
                )
                availablePhotos.forEach { photo ->
                    val selected = photoEvidence.firstOrNull { it.photoId == photo.id }
                    val checked = selected != null
                    val rotuloFoto = stringResource(
                        R.string.rarity_photo_toggle,
                        stringResource(photo.angle.labelRes()),
                    )
                    val togglePhoto: (Boolean) -> Unit = { isChecked ->
                        photoEvidence = if (isChecked) {
                            photoEvidence + RarityPhotoEvidence(photoId = photo.id)
                        } else {
                            photoEvidence.filterNot { it.photoId == photo.id }
                        }
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .toggleable(
                                value = checked,
                                onValueChange = togglePhoto,
                                role = Role.Checkbox,
                            )
                            .semantics { contentDescription = rotuloFoto },
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        SelectionCheckbox(
                            checked = checked,
                            onCheckedChange = null,
                            modifier = Modifier.padding(end = 8.dp),
                        )
                        AsyncImage(
                            model = File(context.filesDir, photo.path),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(4.dp)),
                        )
                        Text(
                            text = stringResource(photo.angle.labelRes()),
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(start = 12.dp),
                        )
                    }
                    if (selected != null) {
                        OutlinedTextField(
                            value = selected.caption.orEmpty(),
                            onValueChange = { text ->
                                photoEvidence = photoEvidence.map {
                                    if (it.photoId == photo.id) it.copy(caption = text) else it
                                }
                            },
                            label = { Text(stringResource(R.string.rarity_photo_caption)) },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                        )
                    }
                }
            } else if (!exemplarId.isNullOrBlank() || !variantId.isNullOrBlank()) {
                Text(
                    text = stringResource(R.string.rarity_photos_empty),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            val saveEnabled = typeId != null && !confirmationBlocked
            val onSaveClick: () -> Unit = {
                typeId?.let { chosen ->
                    onSave(
                        RarityClassificationDraft(
                            id = initial?.id,
                            typeId = chosen,
                            variantId = initial?.variantId.orEmpty(),
                            exemplarId = exemplarId ?: initial?.exemplarId,
                            status = status,
                            editionName = editionName.trim().takeIf { it.isNotEmpty() },
                            seriesId = seriesId,
                            manufacturerId = manufacturerId,
                            year = year.toIntOrNull(),
                            editionCode = editionCode.trim().takeIf { it.isNotEmpty() },
                            productionQuantity = quantity.toIntOrNull(),
                            region = region.trim().takeIf { it.isNotEmpty() },
                            eventName = eventName.trim().takeIf { it.isNotEmpty() },
                            storeName = storeName.trim().takeIf { it.isNotEmpty() },
                            specialFeatures = features.trim().takeIf { it.isNotEmpty() },
                            notes = notes.trim().takeIf { it.isNotEmpty() },
                            sources = sources,
                            photos = photoEvidence.map { evidence ->
                                evidence.copy(
                                    caption = evidence.caption
                                        ?.trim()
                                        ?.takeIf { it.isNotEmpty() },
                                )
                            },
                        ),
                    )
                }
            }
            val stacked = LocalDensity.current.fontScale > 1.3f
            if (stacked) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    AppActionButton(
                        label = stringResource(R.string.rarity_editor_save),
                        emphasis = ActionEmphasis.PRIMARY,
                        onClick = onSaveClick,
                        enabled = saveEnabled,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp),
                    )
                    AppActionButton(
                        label = stringResource(R.string.common_cancel),
                        emphasis = ActionEmphasis.SECONDARY,
                        onClick = onDismiss,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp),
                    )
                }
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    AppActionButton(
                        label = stringResource(R.string.common_cancel),
                        emphasis = ActionEmphasis.SECONDARY,
                        onClick = onDismiss,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp),
                    )
                    AppActionButton(
                        label = stringResource(R.string.rarity_editor_save),
                        emphasis = ActionEmphasis.PRIMARY,
                        onClick = onSaveClick,
                        enabled = saveEnabled,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp),
                    )
                }
            }
        }
    }
}
