package br.com.diecastcollector.feature.catalog

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import br.com.diecastcollector.ui.components.FilterChip
import androidx.compose.foundation.layout.offset
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import br.com.diecastcollector.ui.components.SelectionRadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import br.com.diecastcollector.R
import br.com.diecastcollector.ui.components.HelpFieldButton
import br.com.diecastcollector.feature.help.HelpElementIds
import br.com.diecastcollector.ui.components.HelpTopBarAction
import androidx.compose.ui.Alignment
import br.com.diecastcollector.domain.model.Condition
import br.com.diecastcollector.domain.model.PhotoAngle
import br.com.diecastcollector.domain.model.RarityClassification
import br.com.diecastcollector.domain.model.RarityClassificationDraft
import br.com.diecastcollector.domain.model.RarityType
import br.com.diecastcollector.ui.components.ActionEmphasis
import br.com.diecastcollector.ui.components.AdaptiveFieldPair
import br.com.diecastcollector.ui.components.AppActionButton
import br.com.diecastcollector.ui.components.CardAction
import br.com.diecastcollector.ui.components.CompactActionRow
import br.com.diecastcollector.ui.components.DialogList
import br.com.diecastcollector.ui.components.FlowChipGroup
import br.com.diecastcollector.ui.components.FormColumn
import br.com.diecastcollector.domain.model.HistoryEntry
import br.com.diecastcollector.domain.model.Manufacturer
import br.com.diecastcollector.domain.model.Photo
import br.com.diecastcollector.domain.model.Series
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

/**
 * Cadastro completo de variante (T044 - US2, FR-014, FR-020, FR-040).
 *
 * Junto com a variante nasce o primeiro exemplar, que é quem recebe as fotos: no schema
 * `photo` referencia `exemplar`, e uma foto não pode existir solta na variante. O
 * `modelId` vem da tela anterior — a tela não inventa identificador.
 */
@Composable
public fun VariantFormScreen(
    modelId: String,
    onVariantSaved: (variantId: String) -> Unit,
    modifier: Modifier = Modifier,
    initialManufacturerCode: String? = null,
    onBack: () -> Unit = {},
    viewModel: VariantFormViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsState()
    val rarityOptions = hiltViewModel<RarityEditorOptionsViewModel>()
    val rarityHistory = hiltViewModel<RarityHistoryViewModel>()

    // Código lido no reconhecimento: entra uma vez, sem sobrescrever digitação (FR-112).
    LaunchedEffect(initialManufacturerCode) {
        viewModel.prefillManufacturerCode(initialManufacturerCode)
    }

    LaunchedEffect(state.savedVariantId) {
        state.savedVariantId?.let(onVariantSaved)
    }

    VariantFormContent(
        state = state,
        onBack = onBack,
        onPrimaryColorChange = viewModel::onPrimaryColorChange,
        onSecondaryColorsChange = viewModel::onSecondaryColorsChange,
        onWheelsTypeChange = viewModel::onWheelsTypeChange,
        onBaseTypeChange = viewModel::onBaseTypeChange,
        onDecorationChange = viewModel::onDecorationChange,
        onSeriesChange = viewModel::onSeriesChange,
        onReleaseYearChange = viewModel::onReleaseYearChange,
        onManufacturerCodeChange = viewModel::onManufacturerCodeChange,
        onConditionChange = viewModel::onConditionChange,
        onAddPhoto = viewModel::onAddPhoto,
        onSetPrimary = viewModel::onSetPrimary,
        onRemovePhoto = viewModel::onRemovePhoto,
        onSave = { viewModel.onSave(modelId) },
        onMessageShown = viewModel::onMessageShown,
        showExemplarSection = true,
        modifier = modifier,
        rarityOptions = rarityOptions,
        rarityHistory = rarityHistory,
    )
}

/**
 * Completa uma variante que ficou sem cor principal ou sem ano (FR-029).
 *
 * É o mesmo formulário, com o bloco do exemplar escondido: a variante já tem seus
 * exemplares, e completar um campo não pode criar uma segunda unidade física. A tela só
 * existe depois que a lista de incompletos entrega o `variantId`.
 */
@Composable
public fun VariantEditScreen(
    variantId: String,
    onSaved: () -> Unit,
    modifier: Modifier = Modifier,
    onBack: () -> Unit = {},
    viewModel: VariantFormViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsState()
    val rarityOptions = hiltViewModel<RarityEditorOptionsViewModel>()
    val rarityHistory = hiltViewModel<RarityHistoryViewModel>()

    LaunchedEffect(variantId) { viewModel.loadForEdit(variantId) }
    LaunchedEffect(state.savedVariantId) {
        if (state.savedVariantId != null) onSaved()
    }
    LaunchedEffect(state.variantClosed) {
        if (state.variantClosed) onSaved()
    }

    VariantFormContent(
        state = state,
        onBack = onBack,
        onPrimaryColorChange = viewModel::onPrimaryColorChange,
        onSecondaryColorsChange = viewModel::onSecondaryColorsChange,
        onWheelsTypeChange = viewModel::onWheelsTypeChange,
        onBaseTypeChange = viewModel::onBaseTypeChange,
        onDecorationChange = viewModel::onDecorationChange,
        onSeriesChange = viewModel::onSeriesChange,
        onReleaseYearChange = viewModel::onReleaseYearChange,
        onManufacturerCodeChange = viewModel::onManufacturerCodeChange,
        onConditionChange = viewModel::onConditionChange,
        onAddPhoto = viewModel::onAddPhoto,
        onSetPrimary = viewModel::onSetPrimary,
        onRemovePhoto = viewModel::onRemovePhoto,
        // Em edição o modelo não é criado nem alterado: o id já está no ViewModel.
        onSave = { viewModel.onSave(modelId = "") },
        onMessageShown = viewModel::onMessageShown,
        showExemplarSection = false,
        showActions = true,
        rarityTypes = state.rarityTypes,
        rarityClassifications = state.rarityClassifications,
        exemplarClassifications = state.exemplarClassifications,
        onSaveRarity = viewModel::onSaveRarity,
        onRemoveRarity = viewModel::onRemoveRarity,
        onAddErrorCar = viewModel::onAddErrorCar,
        onArchive = viewModel::onArchive,
        onMerge = viewModel::onMergeInto,
        onSplit = viewModel::onSplitInto,
        siblings = state.siblingVariants,
        exemplars = state.exemplars,
        splitSelection = state.splitSelection,
        onToggleSplitExemplar = viewModel::onToggleSplitExemplar,
        runningAction = state.runningAction,
        createdAt = state.createdAt,
        updatedAt = state.updatedAt,
        modifier = modifier,
        rarityOptions = rarityOptions,
        rarityHistory = rarityHistory,
    )
}

@Composable
internal fun VariantFormContent(
    state: VariantFormUiState,
    onPrimaryColorChange: (String) -> Unit,
    onSecondaryColorsChange: (String) -> Unit,
    onWheelsTypeChange: (String) -> Unit,
    onBaseTypeChange: (String) -> Unit,
    onDecorationChange: (String) -> Unit,
    onSeriesChange: (String) -> Unit,
    onReleaseYearChange: (String) -> Unit,
    onManufacturerCodeChange: (String) -> Unit,
    onConditionChange: (Condition) -> Unit,
    onAddPhoto: (ByteArray, PhotoAngle) -> Unit,
    onSetPrimary: (String) -> Unit,
    onRemovePhoto: (String) -> Unit,
    onSave: () -> Unit,
    onMessageShown: () -> Unit,
    showExemplarSection: Boolean,
    modifier: Modifier = Modifier,
    onBack: () -> Unit = {},
    showActions: Boolean = false,
    onArchive: () -> Unit = {},
    onMerge: (String) -> Unit = {},
    onSplit: (String) -> Unit = {},
    siblings: List<VariantOption> = emptyList(),
    exemplars: List<VariantExemplarOption> = emptyList(),
    splitSelection: Set<String> = emptySet(),
    onToggleSplitExemplar: (String) -> Unit = {},
    runningAction: Boolean = false,
    createdAt: Instant? = null,
    updatedAt: Instant? = null,
    rarityTypes: List<RarityType> = emptyList(),
    rarityClassifications: List<RarityClassification> = emptyList(),
    exemplarClassifications: List<RarityClassification> = emptyList(),
    onSaveRarity: (RarityClassificationDraft) -> Unit = {},
    onRemoveRarity: (String) -> Unit = {},
    onAddErrorCar: (String) -> Unit = {},
    rarityOptions: RarityEditorOptions = EmptyRarityEditorOptions,
    rarityHistory: RarityHistorySource = EmptyRarityHistorySource,
) {
    val snackbarHostState = remember { SnackbarHostState() }
    var photoToRemove by remember { mutableStateOf<String?>(null) }
    var showArchiveDialog by remember { mutableStateOf(false) }
    var showMergeDialog by remember { mutableStateOf(false) }
    var showSplitDialog by remember { mutableStateOf(false) }

    val scope = rememberCoroutineScope()
    val permissionDeniedMessage = stringResource(R.string.photo_permission_denied)

    val messageText = state.message?.text()

    LaunchedEffect(state.message) {
        messageText?.let { message ->
            snackbarHostState.showSnackbar(message)
            onMessageShown()
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { padding ->
        // T335: campos e `PhotoGrid` na coluna de leitura de 720 dp.
        FormColumn(
            modifier = Modifier.padding(padding),
            scrollable = true,
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.offset(x = (-12).dp),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = stringResource(R.string.action_back),
                    )
                }
                Text(
                    text = stringResource(
                        if (showExemplarSection) {
                            R.string.variant_form_title
                        } else {
                            R.string.variant_edit_title
                        },
                    ),
                    style = MaterialTheme.typography.headlineSmall,
                    modifier = Modifier
                        .weight(1f)
                        .offset(x = (-8).dp),
                )
                HelpTopBarAction()
            }
            Text(
                text = stringResource(
                    if (showExemplarSection) {
                        R.string.variant_form_hint
                    } else {
                        R.string.variant_edit_hint
                    },
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            // Pares lado a lado a partir da janela média; empilham em 360 dp/F (T338).
            AdaptiveFieldPair(
                spacing = 8.dp,
                first = { fieldModifier ->
                    OutlinedTextField(
                        value = state.primaryColor,
                        onValueChange = onPrimaryColorChange,
                        label = { Text(stringResource(R.string.create_entry_color)) },
                        singleLine = true,
                        trailingIcon = {
                            HelpFieldButton(
                                elementId = if (showExemplarSection) {
                                    HelpElementIds.VARIANT_FORM_COLOR
                                } else {
                                    HelpElementIds.VARIANT_EDIT_COLOR
                                },
                                label = stringResource(R.string.create_entry_color),
                            )
                        },
                        modifier = fieldModifier,
                    )
                },
                second = { fieldModifier ->
                    OutlinedTextField(
                        value = state.releaseYearText,
                        onValueChange = onReleaseYearChange,
                        label = { Text(stringResource(R.string.create_entry_year)) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        trailingIcon = {
                            HelpFieldButton(
                                elementId = if (showExemplarSection) {
                                    HelpElementIds.VARIANT_FORM_YEAR
                                } else {
                                    HelpElementIds.VARIANT_EDIT_YEAR
                                },
                                label = stringResource(R.string.create_entry_year),
                            )
                        },
                        modifier = fieldModifier,
                    )
                },
            )

            OutlinedTextField(
                value = state.secondaryColors,
                onValueChange = onSecondaryColorsChange,
                label = { Text(stringResource(R.string.variant_secondary_colors)) },
                placeholder = { Text(stringResource(R.string.variant_secondary_colors_hint)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            OutlinedTextField(
                value = state.wheelsType,
                onValueChange = onWheelsTypeChange,
                label = { Text(stringResource(R.string.variant_wheels)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            OutlinedTextField(
                value = state.baseType,
                onValueChange = onBaseTypeChange,
                label = { Text(stringResource(R.string.variant_base)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            OutlinedTextField(
                value = state.decoration,
                onValueChange = onDecorationChange,
                label = { Text(stringResource(R.string.variant_decoration)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            AdaptiveFieldPair(
                spacing = 8.dp,
                first = { fieldModifier ->
                    OutlinedTextField(
                        value = state.seriesName,
                        onValueChange = onSeriesChange,
                        label = { Text(stringResource(R.string.variant_series)) },
                        singleLine = true,
                        trailingIcon = {
                            HelpFieldButton(
                                elementId = HelpElementIds.VARIANT_FORM_SERIES,
                                label = stringResource(R.string.variant_series),
                            )
                        },
                        modifier = fieldModifier,
                    )
                },
                second = { fieldModifier ->
                    OutlinedTextField(
                        value = state.manufacturerCode,
                        onValueChange = onManufacturerCodeChange,
                        label = { Text(stringResource(R.string.create_entry_code)) },
                        singleLine = true,
                        modifier = fieldModifier,
                    )
                },
            )

            if (showExemplarSection) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = stringResource(R.string.variant_condition),
                        style = MaterialTheme.typography.labelLarge,
                        modifier = Modifier.weight(1f),
                    )
                    HelpFieldButton(
                        elementId = HelpElementIds.EXEMPLAR_FORM_CONDITION,
                        label = stringResource(R.string.variant_condition),
                    )
                }
                // Em vez de blocos fixos de três, o grupo quebra conforme a largura e a
                // fonte: em 360 dp com 200% as cinco condições continuam visíveis (T329).
                FlowChipGroup {
                    Condition.entries.forEach { condition ->
                        FilterChip(
                            selected = state.condition == condition,
                            onClick = { onConditionChange(condition) },
                            label = { Text(stringResource(condition.labelRes())) },
                        )
                    }
                }

                PhotoGrid(
                    photos = state.photos.map { pending ->
                        PhotoTile(
                            id = pending.id,
                            angle = pending.angle,
                            isPrimary = pending.isPrimary,
                            source = pending.bytes,
                            pending = true,
                        )
                    },
                    onAddPhotoBytes = onAddPhoto,
                    onSetPrimary = onSetPrimary,
                    onRemovePhoto = { photoId -> photoToRemove = photoId },
                    onPermissionDenied = {
                        scope.launch { snackbarHostState.showSnackbar(permissionDeniedMessage) }
                    },
                )
            }

            if (showActions) {
                var rarityEditorOpen by remember { mutableStateOf(false) }
                var rarityEditing by remember { mutableStateOf<RarityClassification?>(null) }
                RaritySection(
                    classifications = rarityClassifications,
                    exemplarClassifications = exemplarClassifications,
                    exemplars = exemplars,
                    itemsEnabled = true,
                    onAdd = {
                        rarityEditing = null
                        rarityEditorOpen = true
                    },
                    onEdit = { classification ->
                        rarityEditing = classification
                        rarityEditorOpen = true
                    },
                    onRemove = { classification -> onRemoveRarity(classification.id) },
                    onAddErrorCar = onAddErrorCar,
                    historySource = rarityHistory,
                )
                if (rarityEditorOpen) {
                    RarityEditorSheet(
                        types = rarityTypes,
                        initial = rarityEditing,
                        variantId = state.variantId,
                        options = rarityOptions,
                        onDismiss = { rarityEditorOpen = false },
                        onSave = { draft ->
                            rarityEditorOpen = false
                            onSaveRarity(draft)
                        },
                    )
                }
            }

            AppActionButton(
                label = stringResource(
                    if (showExemplarSection) {
                        R.string.variant_form_save
                    } else {
                        R.string.variant_edit_save
                    },
                ),
                emphasis = ActionEmphasis.PRIMARY,
                onClick = onSave,
                enabled = !state.saving && !state.loading && !runningAction,
                modifier = Modifier.fillMaxWidth(),
            )

            if (createdAt != null && updatedAt != null) {
                Text(
                    text = stringResource(
                        R.string.variant_dates,
                        DATE_FORMAT.format(createdAt),
                        DATE_FORMAT.format(updatedAt),
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            if (showActions) {
                Text(
                    text = stringResource(R.string.variant_actions_title),
                    style = MaterialTheme.typography.titleMedium,
                )
                // Grupo de ações de seção: padrão compacto, sem esticar para a largura
                // toda (seção 16, FR-4041/FR-4051).
                CompactActionRow(
                    actions = listOf(
                        CardAction(
                            label = stringResource(R.string.variant_archive),
                            emphasis = ActionEmphasis.DESTRUCTIVE,
                            onClick = { showArchiveDialog = true },
                            enabled = !runningAction,
                        ),
                        CardAction(
                            label = stringResource(R.string.variant_merge),
                            emphasis = ActionEmphasis.SECONDARY,
                            onClick = { showMergeDialog = true },
                            enabled = !runningAction,
                        ),
                        CardAction(
                            label = stringResource(R.string.variant_split),
                            emphasis = ActionEmphasis.SECONDARY,
                            onClick = { showSplitDialog = true },
                            enabled = !runningAction,
                        ),
                    ),
                )
            }
        }
    }

    photoToRemove?.let { photoId ->
        AlertDialog(
            onDismissRequest = { photoToRemove = null },
            title = { Text(stringResource(R.string.photo_remove_title)) },
            text = { Text(stringResource(R.string.photo_remove_message)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        photoToRemove = null
                        onRemovePhoto(photoId)
                    },
                ) {
                    Text(
                        text = stringResource(R.string.photo_remove_confirm),
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { photoToRemove = null }) {
                    Text(stringResource(R.string.common_cancel))
                }
            },
        )
    }

    if (showArchiveDialog) {
        AlertDialog(
            onDismissRequest = { showArchiveDialog = false },
            title = { Text(stringResource(R.string.variant_archive_title)) },
            text = { Text(stringResource(R.string.variant_archive_message)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showArchiveDialog = false
                        onArchive()
                    },
                ) {
                    Text(
                        text = stringResource(R.string.variant_archive_confirm),
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showArchiveDialog = false }) {
                    Text(stringResource(R.string.common_cancel))
                }
            },
        )
    }

    if (showMergeDialog) {
        VariantTargetDialog(
            title = stringResource(R.string.variant_merge_title),
            message = stringResource(R.string.variant_merge_message),
            options = siblings,
            emptyMessage = stringResource(R.string.variant_merge_empty),
            confirmLabel = stringResource(R.string.variant_merge_confirm),
            onDismiss = { showMergeDialog = false },
            onConfirm = { targetId ->
                showMergeDialog = false
                onMerge(targetId)
            },
        )
    }

    if (showSplitDialog) {
        SplitExemplarsDialog(
            options = siblings,
            exemplars = exemplars,
            selected = splitSelection,
            running = runningAction,
            onToggle = onToggleSplitExemplar,
            onDismiss = { showSplitDialog = false },
            onConfirm = { targetId ->
                showSplitDialog = false
                onSplit(targetId)
            },
        )
    }
}

private val DATE_FORMAT: DateTimeFormatter =
    DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm").withZone(ZoneId.systemDefault())

@Composable
private fun variantOptionText(option: VariantOption): String {
    val parts = listOfNotNull(
        option.colorName,
        option.year?.toString(),
        option.manufacturerCode,
    )
    return parts.joinToString(" · ").ifBlank {
        stringResource(R.string.variant_fallback_label, option.id.take(8))
    }
}

@Composable
private fun VariantTargetDialog(
    title: String,
    message: String,
    options: List<VariantOption>,
    emptyMessage: String,
    confirmLabel: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    var selected by remember(options) { mutableStateOf(options.firstOrNull()?.id) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            // T367: lista de variantes rola dentro do espaço do diálogo.
            DialogList {
                Text(message)
                if (options.isEmpty()) {
                    Text(emptyMessage)
                } else {
                    options.forEach { option ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
                        ) {
                            SelectionRadioButton(
                                selected = selected == option.id,
                                onClick = { selected = option.id },
                            )
                            Text(variantOptionText(option))
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { selected?.let(onConfirm) },
                enabled = selected != null,
            ) { Text(confirmLabel) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.common_cancel))
            }
        },
    )
}

@Composable
private fun SplitExemplarsDialog(
    options: List<VariantOption>,
    exemplars: List<VariantExemplarOption>,
    selected: Set<String>,
    running: Boolean,
    onToggle: (String) -> Unit,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    var target by remember(options) { mutableStateOf(options.firstOrNull()?.id) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.variant_split_title)) },
        text = {
            // T367: exemplares e variantes de destino rolam; confirmar fica visível.
            DialogList {
                Text(stringResource(R.string.variant_split_message))
                Text(
                    text = stringResource(R.string.variant_split_select),
                    style = MaterialTheme.typography.labelLarge,
                )
                if (exemplars.isEmpty()) {
                    Text(stringResource(R.string.variant_split_empty))
                } else {
                    exemplars.forEach { exemplar ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
                        ) {
                            Checkbox(
                                checked = exemplar.id in selected,
                                onCheckedChange = { onToggle(exemplar.id) },
                            )
                            Text(
                                "${exemplar.internalCode} · " +
                                    stringResource(exemplar.condition.labelRes()),
                            )
                        }
                    }
                }
                Text(
                    text = stringResource(R.string.variant_merge_target),
                    style = MaterialTheme.typography.labelLarge,
                )
                if (options.isEmpty()) {
                    Text(stringResource(R.string.variant_merge_empty))
                } else {
                    options.forEach { option ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
                        ) {
                            SelectionRadioButton(
                                selected = target == option.id,
                                onClick = { target = option.id },
                            )
                            Text(variantOptionText(option))
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { target?.let(onConfirm) },
                enabled = target != null && selected.isNotEmpty() && !running,
            ) { Text(stringResource(R.string.variant_split_confirm)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.common_cancel))
            }
        },
    )
}

/** Dados vazios para os testes que renderizam o formulário sem Hilt. */
private object EmptyRarityEditorOptions : RarityEditorOptions {
    override val manufacturers: StateFlow<List<Manufacturer>> = MutableStateFlow(emptyList())
    override val series: StateFlow<List<Series>> = MutableStateFlow(emptyList())
    override val photos: StateFlow<List<Photo>> = MutableStateFlow(emptyList())
    override fun onManufacturerSelected(id: String?) = Unit
    override fun loadPhotos(variantId: String?, exemplarId: String?) = Unit
}

/** Histórico vazio para os testes que renderizam o formulário sem Hilt. */
private object EmptyRarityHistorySource : RarityHistorySource {
    override val entries: StateFlow<List<HistoryEntry>> = MutableStateFlow(emptyList())
    override fun load(classificationId: String) = Unit
    override fun clear() = Unit
}
