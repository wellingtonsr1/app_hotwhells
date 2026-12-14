package br.com.diecastcollector.feature.catalog

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import br.com.diecastcollector.ui.components.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import br.com.diecastcollector.R
import br.com.diecastcollector.ui.components.HelpTopBarAction
import br.com.diecastcollector.domain.label.LabelPreset
import br.com.diecastcollector.domain.model.Acquisition
import br.com.diecastcollector.domain.model.Condition
import br.com.diecastcollector.domain.model.DuplicateAvailability
import br.com.diecastcollector.domain.model.ExemplarStatus
import br.com.diecastcollector.domain.model.IsoDate
import br.com.diecastcollector.domain.model.Location
import br.com.diecastcollector.domain.model.LocationType
import br.com.diecastcollector.domain.model.MoneyCents
import br.com.diecastcollector.domain.model.Movement
import br.com.diecastcollector.domain.model.PackagingCondition
import br.com.diecastcollector.domain.model.RarityClassification
import br.com.diecastcollector.domain.model.RarityClassificationDraft
import br.com.diecastcollector.domain.model.Photo
import br.com.diecastcollector.domain.model.PhotoAngle
import br.com.diecastcollector.domain.model.PhotoEdit
import br.com.diecastcollector.domain.model.Valuation
import br.com.diecastcollector.domain.repository.ExemplarDependents
import br.com.diecastcollector.feature.duplicates.ExemplarOfferSheet
import br.com.diecastcollector.feature.duplicates.OfferSheetSubject
import br.com.diecastcollector.feature.duplicates.UniqueExemplarDialog
import br.com.diecastcollector.feature.duplicates.labelRes
import br.com.diecastcollector.ui.components.ActionEmphasis
import br.com.diecastcollector.ui.components.AdaptiveFieldPair
import br.com.diecastcollector.ui.components.AppActionButton
import br.com.diecastcollector.ui.components.CardAction
import br.com.diecastcollector.ui.components.CompactActionRow
import br.com.diecastcollector.ui.components.FlowChipGroup
import br.com.diecastcollector.ui.theme.DiecastTheme
import java.io.File
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.launch

/**
 * Edição de um exemplar físico (FR-028, FR-091): condição, embalagem, observações,
 * aquisição, avaliações, movimentação com histórico e a escolha entre arquivar e excluir.
 *
 * A exclusão física só é oferecida quando [ExemplarDependents] está vazio; com qualquer
 * vínculo, a tela explica o bloqueio e mantém o arquivamento como caminho (Art. I.6–I.7).
 * Valores estimados aparecem sempre como estimativa do colecionador, nunca como preço de
 * mercado (FR-086).
 */
@Composable
public fun ExemplarDetailScreen(
    onDone: () -> Unit,
    modifier: Modifier = Modifier,
    onOpenNegotiation: (exemplarId: String) -> Unit = {},
    // Ponto de entrada da geração de etiquetas: o exemplar aberto já entra selecionado (FR-4047).
    onLabel: (preset: String) -> Unit = {},
    viewModel: ExemplarDetailViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsState()

    // Recriação da janela: o aviso pendente não volta (SC-505) e o exemplar é relido do
    // repositório (FR-506), porque o status pode ter mudado na negociação.
    LaunchedEffect(Unit) {
        viewModel.onWindowRecreated()
        viewModel.onScreenEntered()
    }

    // Quem navega é a tela; o ViewModel decide se o aviso vem antes (FR-513, FR-515b).
    LaunchedEffect(state.negotiationRequested) {
        if (state.negotiationRequested) {
            onOpenNegotiation(state.exemplarId)
            viewModel.onNegotiationOpened()
        }
    }
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val permissionDeniedMessage = stringResource(R.string.photo_permission_denied)

    val messageText = state.message?.text()

    LaunchedEffect(state.message) {
        messageText?.let { message ->
            snackbarHostState.showSnackbar(message)
            viewModel.onMessageShown()
        }
    }
    // Arquivou ou excluiu: volta para a lista, que já reflete o novo estado.
    LaunchedEffect(state.finished) {
        if (state.finished) onDone()
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { padding ->
        ExemplarDetailContent(
            onDone = onDone,
            onOpenLabel = { onLabel(LabelPreset.forExemplar(state.exemplarId)) },
            state = state,
            contentPadding = padding,
            onConditionChange = viewModel::onConditionChange,
            onPackagingChange = viewModel::onPackagingChange,
            onNotesChange = viewModel::onNotesChange,
            onTargetLocationChange = viewModel::onTargetLocationChange,
            onMoveNoteChange = viewModel::onMoveNoteChange,
            onSaveDetails = viewModel::onSaveDetails,
            onMove = viewModel::onMove,
            onArchive = viewModel::onArchive,
            onReloadConflict = viewModel::reloadAfterConflict,
            onRetryConflict = viewModel::retryAfterConflict,
            onDelete = viewModel::onDelete,
            onAcquisitionPriceChange = viewModel::onAcquisitionPriceChange,
            onAcquisitionShippingChange = viewModel::onAcquisitionShippingChange,
            onAcquisitionDiscountChange = viewModel::onAcquisitionDiscountChange,
            onAcquisitionDateChange = viewModel::onAcquisitionDateChange,
            onAcquisitionStoreChange = viewModel::onAcquisitionStoreChange,
            onAcquisitionSellerChange = viewModel::onAcquisitionSellerChange,
            onAcquisitionMethodChange = viewModel::onAcquisitionMethodChange,
            onAcquisitionNotesChange = viewModel::onAcquisitionNotesChange,
            onSaveAcquisition = viewModel::onSaveAcquisition,
            onAddPhoto = viewModel::onAddPhoto,
            onSetPrimaryPhoto = viewModel::onSetPrimaryPhoto,
            onRemovePhoto = viewModel::onRemovePhoto,
            onSavePhotoEdit = viewModel::onSavePhotoEdit,
            onRestorePhotoOriginal = viewModel::onRestorePhotoOriginal,
            onPhotoPermissionDenied = {
                scope.launch { snackbarHostState.showSnackbar(permissionDeniedMessage) }
            },
            onValuationValueChange = viewModel::onValuationValueChange,
            onValuationDateChange = viewModel::onValuationDateChange,
            onValuationSourceChange = viewModel::onValuationSourceChange,
            onValuationNotesChange = viewModel::onValuationNotesChange,
            onAddValuation = viewModel::onAddValuation,
            onOpenOfferSheet = viewModel::onOpenOfferSheet,
            onDismissOfferSheet = viewModel::onDismissOfferSheet,
            onSaveOffer = viewModel::onSaveOffer,
            onContinueUniqueWarning = viewModel::onContinueUniqueWarning,
            onCancelUniqueWarning = viewModel::onCancelUniqueWarning,
            onNegotiate = viewModel::onNegotiate,
            onSaveRarity = viewModel::onSaveRarity,
            onRemoveRarity = viewModel::onRemoveRarity,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ExemplarDetailContent(
    onDone: () -> Unit = {},
    onOpenLabel: () -> Unit = {},
    state: ExemplarDetailUiState,
    contentPadding: PaddingValues,
    onConditionChange: (Condition) -> Unit,
    onPackagingChange: (PackagingCondition?) -> Unit,
    onNotesChange: (String) -> Unit,
    onTargetLocationChange: (String?) -> Unit,
    onMoveNoteChange: (String) -> Unit,
    onSaveDetails: () -> Unit,
    onMove: () -> Unit,
    onArchive: () -> Unit,
    onDelete: () -> Unit,
    onReloadConflict: () -> Unit = {},
    onRetryConflict: () -> Unit = {},
    onAcquisitionPriceChange: (String) -> Unit = {},
    onAcquisitionShippingChange: (String) -> Unit = {},
    onAcquisitionDiscountChange: (String) -> Unit = {},
    onAcquisitionDateChange: (String) -> Unit = {},
    onAcquisitionStoreChange: (String) -> Unit = {},
    onAcquisitionSellerChange: (String) -> Unit = {},
    onAcquisitionMethodChange: (String) -> Unit = {},
    onAcquisitionNotesChange: (String) -> Unit = {},
    onSaveAcquisition: () -> Unit = {},
    onAddPhoto: (ByteArray, PhotoAngle) -> Unit = { _, _ -> },
    onSetPrimaryPhoto: (String) -> Unit = {},
    onRemovePhoto: (String) -> Unit = {},
    onSavePhotoEdit: (photoId: String, bytes: ByteArray, edit: PhotoEdit) -> Unit = { _, _, _ -> },
    onRestorePhotoOriginal: (String) -> Unit = {},
    onPhotoPermissionDenied: () -> Unit = {},
    onValuationValueChange: (String) -> Unit = {},
    onValuationDateChange: (String) -> Unit = {},
    onValuationSourceChange: (String) -> Unit = {},
    onValuationNotesChange: (String) -> Unit = {},
    onAddValuation: () -> Unit = {},
    onOpenOfferSheet: () -> Unit = {},
    onDismissOfferSheet: () -> Unit = {},
    onSaveOffer: (DuplicateAvailability, Condition?, String, String) -> Unit = { _, _, _, _ -> },
    onContinueUniqueWarning: () -> Unit = {},
    onCancelUniqueWarning: () -> Unit = {},
    onNegotiate: () -> Unit = {},
    onSaveRarity: (RarityClassificationDraft) -> Unit = {},
    onRemoveRarity: (String) -> Unit = {},
) {
    var showArchiveDialog by remember { mutableStateOf(false) }
    var rarityEditorOpen by remember { mutableStateOf(false) }
    var rarityToRemove by remember { mutableStateOf<RarityClassification?>(null) }
    var showDeleteDialog by remember { mutableStateOf(false) }
    var photoToRemove by remember { mutableStateOf<String?>(null) }
    var photoBeingEdited by remember { mutableStateOf<Photo?>(null) }
    val context = LocalContext.current

    Surface(modifier = Modifier.fillMaxSize()) {
        when {
            state.loading -> Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(contentPadding),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator()
            }

            state.notFound -> Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(contentPadding)
                    .padding(24.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = stringResource(R.string.exemplar_not_found),
                    style = MaterialTheme.typography.bodyLarge,
                )
            }

            else -> Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(contentPadding)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(
                        onClick = onDone,
                        modifier = Modifier.offset(x = (-12).dp),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Voltar",
                        )
                    }
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .offset(x = (-8).dp)
                            .padding(bottom = 4.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.negotiation_exemplar_unknown).uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = state.internalCode,
                            style = MaterialTheme.typography.headlineSmall,
                        )
                    }
                    TextButton(
                        onClick = onOpenLabel,
                        modifier = Modifier.testTag("exemplar_label"),
                    ) {
                        Text(stringResource(R.string.labels_action_exemplar))
                    }
                    HelpTopBarAction()
                }
                if (state.createdAt != null && state.updatedAt != null) {
                    Text(
                        text = stringResource(
                            R.string.exemplar_dates,
                            MOVEMENT_FORMAT.format(state.createdAt),
                            MOVEMENT_FORMAT.format(state.updatedAt),
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (state.isArchived) {
                    Text(
                        text = stringResource(R.string.exemplar_archived_badge),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.error,
                    )
                }

                Text(
                    text = stringResource(R.string.exemplar_condition),
                    style = MaterialTheme.typography.labelLarge,
                )
                // Cinco condições num grupo que quebra linha (T326, FR-313).
                FlowChipGroup {
                    Condition.entries.forEach { condition ->
                        FilterChip(
                            selected = state.condition == condition,
                            onClick = { onConditionChange(condition) },
                            label = { Text(stringResource(condition.labelRes())) },
                        )
                    }
                }

                Text(
                    text = stringResource(R.string.exemplar_packaging),
                    style = MaterialTheme.typography.labelLarge,
                )
                // Embalagem incluindo «não informado» no mesmo grupo: em 360 dp com
                // fonte ampliada o chip de «não informado» sumia da borda (T326).
                FlowChipGroup {
                    PackagingCondition.entries.forEach { packaging ->
                        FilterChip(
                            selected = state.packagingCondition == packaging,
                            onClick = { onPackagingChange(packaging) },
                            label = { Text(stringResource(packaging.labelRes())) },
                        )
                    }
                    FilterChip(
                        selected = state.packagingCondition == null,
                        onClick = { onPackagingChange(null) },
                        label = { Text(stringResource(R.string.packaging_unknown)) },
                    )
                }

                OutlinedTextField(
                    value = state.notes,
                    onValueChange = onNotesChange,
                    label = { Text(stringResource(R.string.exemplar_notes)) },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth(),
                )

                AppActionButton(
                    label = stringResource(R.string.exemplar_save),
                    emphasis = ActionEmphasis.PRIMARY,
                    onClick = onSaveDetails,
                    enabled = !state.saving,
                    modifier = Modifier.fillMaxWidth(),
                )

                // As fotos do cadastro ficam gravadas no exemplar: é aqui, na ficha dele,
                // que o colecionador revê, troca a principal e acrescenta novos ângulos.
                PhotoGrid(
                    photos = state.photos.map { photo ->
                        PhotoTile(
                            id = photo.id,
                            angle = photo.angle,
                            isPrimary = photo.isPrimary,
                            source = File(context.filesDir, photo.path),
                            isEdited = photo.isEdited,
                        )
                    },
                    onAddPhotoBytes = onAddPhoto,
                    onSetPrimary = onSetPrimaryPhoto,
                    onRemovePhoto = { photoId -> photoToRemove = photoId },
                    onPermissionDenied = onPhotoPermissionDenied,
                    onEditPhoto = { tile ->
                        photoBeingEdited = state.photos.firstOrNull { it.id == tile.id }
                    },
                )

                photoBeingEdited?.let { photo ->
                    PhotoEditDialog(
                        photo = photo,
                        onDismiss = { photoBeingEdited = null },
                        onSave = { bytes, edit ->
                            photoBeingEdited = null
                            onSavePhotoEdit(photo.id, bytes, edit)
                        },
                        onRestoreOriginal = {
                            photoBeingEdited = null
                            onRestorePhotoOriginal(photo.id)
                        },
                    )
                }

                HorizontalDivider()

                // ---- Raridades do exemplar (spec 021, T030) -----------------------
                // Error Car é da unidade física: grava no exemplar, sem selo na variante.
                Text(
                    text = stringResource(R.string.rarity_exemplar_section_title),
                    style = MaterialTheme.typography.titleMedium,
                )
                if (state.exemplarRarities.isEmpty()) {
                    Text(
                        text = stringResource(R.string.rarity_exemplar_none_here),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    state.exemplarRarities.forEach { classification ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "${classification.typeName} · ${classification.status.label()}",
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.weight(1f),
                            )
                            TextButton(onClick = { rarityToRemove = classification }) {
                                Text(
                                    text = stringResource(R.string.rarity_remove),
                                    color = MaterialTheme.colorScheme.error,
                                )
                            }
                        }
                    }
                }
                // Ações de seção seguem o modelo compacto da seção 16: cápsula do tamanho
                // do rótulo, alinhadas à esquerda (FR-4041/FR-4042).
                CompactActionRow(
                    actions = listOf(
                        CardAction(
                            label = stringResource(R.string.rarity_exemplar_action),
                            onClick = { rarityEditorOpen = true },
                            emphasis = ActionEmphasis.SECONDARY,
                            enabled = !state.raritySaving &&
                                state.exemplarRarities.none { it.typeCode == "ERROR_CAR" },
                        ),
                    ),
                )
                if (rarityEditorOpen) {
                    RarityEditorSheet(
                        types = state.rarityTypes,
                        initial = null,
                        exemplarId = state.exemplarId,
                        variantId = state.variantId,
                        onDismiss = { rarityEditorOpen = false },
                        onSave = { draft ->
                            rarityEditorOpen = false
                            onSaveRarity(draft)
                        },
                    )
                }
                rarityToRemove?.let { classification ->
                    AlertDialog(
                        onDismissRequest = { rarityToRemove = null },
                        title = { Text(stringResource(R.string.rarity_remove_title)) },
                        text = { Text(stringResource(R.string.rarity_remove_body)) },
                        confirmButton = {
                            TextButton(
                                onClick = {
                                    rarityToRemove = null
                                    onRemoveRarity(classification.id)
                                },
                            ) {
                                Text(
                                    text = stringResource(R.string.rarity_remove_confirm),
                                    color = MaterialTheme.colorScheme.error,
                                )
                            }
                        },
                        dismissButton = {
                            TextButton(onClick = { rarityToRemove = null }) {
                                Text(stringResource(R.string.common_cancel))
                            }
                        },
                    )
                }

                HorizontalDivider()

                // ---- Disponibilidade e negociação ---------------------------------
                Text(
                    text = stringResource(R.string.exemplar_negotiation_section),
                    style = MaterialTheme.typography.titleMedium,
                )
                val availability = state.offer?.availability
                // **Em negociação** domina, mas não esconde a disponibilidade registrada
                // (FR-511): as duas linhas aparecem juntas.
                if (availability != null) {
                    Text(
                        text = stringResource(
                            R.string.exemplar_negotiation_offer_now,
                            stringResource(availability.labelRes()),
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
                if (state.activeNegotiation != null) {
                    Text(
                        text = stringResource(R.string.duplicates_reserved),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
                if (state.status != ExemplarStatus.OWNED) {
                    Text(
                        text = stringResource(R.string.exemplar_negotiation_blocked),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                CompactActionRow(
                    actions = listOf(
                        CardAction(
                            label = stringResource(R.string.duplicates_offer_action),
                            onClick = onOpenOfferSheet,
                            emphasis = ActionEmphasis.SECONDARY,
                            enabled = state.status == ExemplarStatus.OWNED && !state.savingOffer,
                        ),
                        CardAction(
                            label = stringResource(R.string.duplicates_negotiate_action),
                            onClick = onNegotiate,
                            emphasis = ActionEmphasis.SECONDARY,
                            enabled = state.status == ExemplarStatus.OWNED,
                        ),
                    ),
                )

                HorizontalDivider()

                // ---- Aquisição ----------------------------------------------------
                Text(
                    text = stringResource(R.string.acquisition_section),
                    style = MaterialTheme.typography.titleMedium,
                )
                val totalCost = state.acquisition?.totalCost()
                Text(
                    text = when {
                        state.acquisition == null -> stringResource(R.string.acquisition_none)
                        totalCost == null -> stringResource(R.string.acquisition_without_value)
                        else -> stringResource(R.string.acquisition_total, totalCost.formatPtBr())
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                AdaptiveFieldPair(
                    first = { fieldModifier ->
                        OutlinedTextField(
                            value = state.acquisitionPrice,
                            onValueChange = onAcquisitionPriceChange,
                            label = { Text(stringResource(R.string.add_exemplar_price)) },
                            singleLine = true,
                            keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                                keyboardType = KeyboardType.Decimal,
                            ),
                            modifier = fieldModifier,
                        )
                    },
                    second = { fieldModifier ->
                        OutlinedTextField(
                            value = state.acquisitionShipping,
                            onValueChange = onAcquisitionShippingChange,
                            label = { Text(stringResource(R.string.add_exemplar_shipping)) },
                            singleLine = true,
                            keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                                keyboardType = KeyboardType.Decimal,
                            ),
                            modifier = fieldModifier,
                        )
                    },
                )
                AdaptiveFieldPair(
                    first = { fieldModifier ->
                        OutlinedTextField(
                            value = state.acquisitionDiscount,
                            onValueChange = onAcquisitionDiscountChange,
                            label = { Text(stringResource(R.string.add_exemplar_discount)) },
                            singleLine = true,
                            keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                                keyboardType = KeyboardType.Decimal,
                            ),
                            modifier = fieldModifier,
                        )
                    },
                    second = { fieldModifier ->
                        OutlinedTextField(
                            value = state.acquisitionDate,
                            onValueChange = onAcquisitionDateChange,
                            label = { Text(stringResource(R.string.add_exemplar_date)) },
                            singleLine = true,
                            modifier = fieldModifier,
                        )
                    },
                )
                AdaptiveFieldPair(
                    first = { fieldModifier ->
                        OutlinedTextField(
                            value = state.acquisitionStore,
                            onValueChange = onAcquisitionStoreChange,
                            label = { Text(stringResource(R.string.add_exemplar_store)) },
                            singleLine = true,
                            modifier = fieldModifier,
                        )
                    },
                    second = { fieldModifier ->
                        OutlinedTextField(
                            value = state.acquisitionSeller,
                            onValueChange = onAcquisitionSellerChange,
                            label = { Text(stringResource(R.string.acquisition_seller)) },
                            singleLine = true,
                            modifier = fieldModifier,
                        )
                    },
                )
                OutlinedTextField(
                    value = state.acquisitionMethod,
                    onValueChange = onAcquisitionMethodChange,
                    label = { Text(stringResource(R.string.acquisition_method)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = state.acquisitionNotes,
                    onValueChange = onAcquisitionNotesChange,
                    label = { Text(stringResource(R.string.exemplar_notes)) },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth(),
                )
                AppActionButton(
                    label = stringResource(R.string.acquisition_save),
                    emphasis = ActionEmphasis.PRIMARY,
                    onClick = onSaveAcquisition,
                    enabled = !state.savingAcquisition,
                    modifier = Modifier.fillMaxWidth(),
                )

                HorizontalDivider()

                // ---- Avaliações ---------------------------------------------------
                Text(
                    text = stringResource(R.string.valuation_section),
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(
                    text = stringResource(R.string.valuation_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                val currentValuation = state.currentValuation
                if (currentValuation == null) {
                    Text(
                        text = stringResource(R.string.valuation_none),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                } else {
                    Text(
                        text = stringResource(
                            R.string.valuation_current_value,
                            currentValuation.value.formatPtBr(),
                        ),
                        style = MaterialTheme.typography.bodyLarge,
                    )
                    Text(
                        text = listOfNotNull(
                            stringResource(R.string.valuation_on_date, currentValuation.date.formatPtBr()),
                            currentValuation.source,
                        ).joinToString(" · "),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (state.valuations.size > 1) {
                    state.valuations.drop(1).forEach { valuation ->
                        Text(
                            text = listOfNotNull(
                                valuation.date.formatPtBr(),
                                "R$ ${valuation.value.formatPtBr()}",
                                valuation.source,
                            ).joinToString(" · "),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                AdaptiveFieldPair(
                    first = { fieldModifier ->
                        OutlinedTextField(
                            value = state.valuationValue,
                            onValueChange = onValuationValueChange,
                            label = { Text(stringResource(R.string.valuation_value)) },
                            singleLine = true,
                            keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                                keyboardType = KeyboardType.Decimal,
                            ),
                            modifier = fieldModifier,
                        )
                    },
                    second = { fieldModifier ->
                        OutlinedTextField(
                            value = state.valuationDate,
                            onValueChange = onValuationDateChange,
                            label = { Text(stringResource(R.string.valuation_date)) },
                            singleLine = true,
                            modifier = fieldModifier,
                        )
                    },
                )
                OutlinedTextField(
                    value = state.valuationSource,
                    onValueChange = onValuationSourceChange,
                    label = { Text(stringResource(R.string.valuation_source)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = state.valuationNotes,
                    onValueChange = onValuationNotesChange,
                    label = { Text(stringResource(R.string.valuation_notes)) },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth(),
                )
                CompactActionRow(
                    actions = listOf(
                        CardAction(
                            label = stringResource(R.string.valuation_add),
                            onClick = onAddValuation,
                            emphasis = ActionEmphasis.SECONDARY,
                            enabled = !state.savingValuation,
                        ),
                    ),
                )

                HorizontalDivider()

                Text(
                    text = stringResource(R.string.exemplar_location),
                    style = MaterialTheme.typography.labelLarge,
                )
                Text(
                    text = locationLabel(state.currentLocationId, state.locations),
                    style = MaterialTheme.typography.bodyMedium,
                )

                var locationMenuOpen by remember { mutableStateOf(false) }
                val targetName = state.targetLocationId?.let { id ->
                    state.locations.firstOrNull { it.id == id }?.name
                } ?: stringResource(R.string.add_exemplar_no_location)
                ExposedDropdownMenuBox(
                    expanded = locationMenuOpen,
                    onExpandedChange = { locationMenuOpen = !locationMenuOpen },
                ) {
                    OutlinedTextField(
                        value = targetName,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text(stringResource(R.string.exemplar_move_target)) },
                        trailingIcon = {
                            ExposedDropdownMenuDefaults.TrailingIcon(expanded = locationMenuOpen)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable),
                    )
                    ExposedDropdownMenu(
                        expanded = locationMenuOpen,
                        onDismissRequest = { locationMenuOpen = false },
                    ) {
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.add_exemplar_no_location)) },
                            onClick = {
                                onTargetLocationChange(null)
                                locationMenuOpen = false
                            },
                        )
                        state.locations.forEach { location ->
                            DropdownMenuItem(
                                text = { Text(location.name) },
                                onClick = {
                                    onTargetLocationChange(location.id)
                                    locationMenuOpen = false
                                },
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = state.moveNote,
                    onValueChange = onMoveNoteChange,
                    label = { Text(stringResource(R.string.exemplar_move_note)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                CompactActionRow(
                    actions = listOf(
                        CardAction(
                            label = stringResource(R.string.exemplar_move),
                            onClick = onMove,
                            emphasis = ActionEmphasis.SECONDARY,
                            enabled = !state.saving,
                        ),
                    ),
                )

                Text(
                    text = stringResource(R.string.exemplar_history_title),
                    style = MaterialTheme.typography.labelLarge,
                )
                if (state.movements.isEmpty()) {
                    Text(
                        text = stringResource(R.string.exemplar_history_empty),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    state.movements.forEach { movement ->
                        MovementRow(movement = movement, locations = state.locations)
                    }
                }

                HorizontalDivider()

                CompactActionRow(
                    actions = listOf(
                        CardAction(
                            label = stringResource(R.string.exemplar_archive),
                            onClick = { showArchiveDialog = true },
                            emphasis = ActionEmphasis.DESTRUCTIVE,
                            enabled = !state.saving && !state.isArchived,
                        ),
                        CardAction(
                            label = stringResource(R.string.exemplar_delete),
                            onClick = { showDeleteDialog = true },
                            emphasis = ActionEmphasis.DESTRUCTIVE,
                            enabled = !state.saving && state.canDelete,
                        ),
                    ),
                )
                if (!state.canDelete) {
                    Text(
                        text = stringResource(R.string.exemplar_delete_blocked_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }

    if (state.sheetOpen) {
        ExemplarOfferSheet(
            subject = OfferSheetSubject(
                internalCode = state.internalCode,
                title = "",
                condition = state.condition,
                offer = state.offer,
            ),
            saving = state.savingOffer,
            onDismiss = onDismissOfferSheet,
            onSave = onSaveOffer,
        )
    }
    if (state.uniqueWarning) {
        UniqueExemplarDialog(
            onContinue = onContinueUniqueWarning,
            onCancel = onCancelUniqueWarning,
        )
    }
    if (state.conflict != null) {
        ConflictVersionDialog(
            onReload = onReloadConflict,
            onRetry = onRetryConflict,
        )
    }
    if (showArchiveDialog) {
        ArchiveExemplarDialog(
            onConfirm = {
                showArchiveDialog = false
                onArchive()
            },
            onDismiss = { showArchiveDialog = false },
        )
    }
    if (showDeleteDialog) {
        DeleteExemplarDialog(
            dependents = state.dependents,
            onConfirm = {
                showDeleteDialog = false
                onDelete()
            },
            onArchive = {
                showDeleteDialog = false
                onArchive()
            },
            onDismiss = { showDeleteDialog = false },
        )
    }
    photoToRemove?.let { photoId ->
        AlertDialog(
            onDismissRequest = { photoToRemove = null },
            title = { Text(stringResource(R.string.photo_remove_title)) },
            // Aqui a foto já está gravada: remover apaga o registro e o arquivo.
            text = { Text(stringResource(R.string.photo_remove_saved_message)) },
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
}

@Composable
private fun MovementRow(movement: Movement, locations: List<Location>) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = MOVEMENT_FORMAT.format(movement.at),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = stringResource(
                R.string.exemplar_history_entry,
                locationLabel(movement.fromLocationId, locations),
                locationLabel(movement.toLocationId, locations),
            ),
            style = MaterialTheme.typography.bodyMedium,
        )
        movement.note?.takeIf { it.isNotBlank() }?.let { note ->
            Text(
                text = note,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun locationLabel(id: String?, locations: List<Location>): String =
    id?.let { locationId -> locations.firstOrNull { it.id == locationId }?.name }
        ?: stringResource(R.string.add_exemplar_no_location)

/** Rótulo pt-BR da embalagem; o texto mora em `strings.xml` (T131, Art. IV). */
@StringRes
internal fun PackagingCondition.labelRes(): Int = when (this) {
    PackagingCondition.SEALED -> R.string.packaging_sealed
    PackagingCondition.OPENED -> R.string.packaging_opened
    PackagingCondition.DAMAGED -> R.string.packaging_damaged
    PackagingCondition.NONE -> R.string.packaging_none
}

private val MOVEMENT_FORMAT: DateTimeFormatter =
    DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm").withZone(ZoneId.systemDefault())

@Preview(showBackground = true)
@Composable
private fun ExemplarDetailPreview() {
    val now = Instant.parse("2026-11-18T12:00:00Z")
    val location = Location(
        id = "loc1",
        type = LocationType.RACK,
        name = "Estante da sala",
        createdAt = now,
        updatedAt = now,
    )
    DiecastTheme {
        ExemplarDetailContent(
            state = ExemplarDetailUiState(
                exemplarId = "e1",
                internalCode = "HW-000001",
                status = ExemplarStatus.OWNED,
                condition = Condition.SEALED,
                packagingCondition = PackagingCondition.SEALED,
                notes = "Caixa com marca de estoque",
                locations = listOf(location),
                currentLocationId = "loc1",
                targetLocationId = "loc1",
                movements = listOf(
                    Movement(
                        id = "mv1",
                        exemplarId = "e1",
                        at = now,
                        fromLocationId = null,
                        toLocationId = "loc1",
                        note = "Cadastro inicial",
                    ),
                ),
                dependents = ExemplarDependents(photos = 2, acquisitions = 1, movements = 1),
                acquisition = Acquisition(
                    id = "a1",
                    exemplarId = "e1",
                    date = IsoDate(LocalDate.of(2026, 11, 2)),
                    price = MoneyCents(5900),
                    shipping = MoneyCents(1200),
                    store = "Loja do shopping",
                    createdAt = now,
                    updatedAt = now,
                ),
                valuations = listOf(
                    Valuation(
                        id = "val1",
                        exemplarId = "e1",
                        date = IsoDate(LocalDate.of(2026, 11, 10)),
                        value = MoneyCents(8500),
                        source = "Colecionador",
                        createdAt = now,
                    ),
                ),
                loading = false,
            ),
            contentPadding = PaddingValues(0.dp),
            onConditionChange = {},
            onPackagingChange = {},
            onNotesChange = {},
            onTargetLocationChange = {},
            onMoveNoteChange = {},
            onSaveDetails = {},
            onMove = {},
            onArchive = {},
            onDelete = {},
        )
    }
}

/**
 * Conflito de versão (FR-011): a escrita foi recusada porque outra tela já alterou o
 * exemplar. Recarregar mostra a versão atual; recarregar e repetir reaplica a ação com a
 * versão vigente, sem o usuário precisar refazer a escolha.
 */
@Composable
private fun ConflictVersionDialog(
    onReload: () -> Unit,
    onRetry: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onReload,
        title = { Text(stringResource(R.string.exemplar_conflict_title)) },
        text = { Text(stringResource(R.string.exemplar_conflict_message)) },
        confirmButton = {
            TextButton(onClick = onRetry) {
                Text(stringResource(R.string.exemplar_conflict_retry))
            }
        },
        dismissButton = {
            TextButton(onClick = onReload) {
                Text(stringResource(R.string.exemplar_conflict_reload))
            }
        },
    )
}
