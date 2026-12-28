package br.com.diecastcollector.feature.catalog

import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import br.com.diecastcollector.R
import br.com.diecastcollector.domain.model.Condition
import br.com.diecastcollector.domain.model.FichaFile
import br.com.diecastcollector.domain.model.Location
import br.com.diecastcollector.domain.model.Movement
import br.com.diecastcollector.domain.model.PackagingCondition
import br.com.diecastcollector.domain.model.Photo
import br.com.diecastcollector.domain.model.PhotoAngle
import br.com.diecastcollector.feature.duplicates.ExemplarOfferSheet
import br.com.diecastcollector.feature.duplicates.OfferSheetSubject
import br.com.diecastcollector.feature.duplicates.UniqueExemplarDialog
import br.com.diecastcollector.domain.label.LabelPreset
import br.com.diecastcollector.feature.duplicates.labelRes
import br.com.diecastcollector.ui.components.ActionEmphasis
import br.com.diecastcollector.ui.components.ActionPresentation
import br.com.diecastcollector.ui.components.AppActionButton
import br.com.diecastcollector.ui.components.HelpTopBarAction
import br.com.diecastcollector.ui.components.ItemThumbnail
import br.com.diecastcollector.ui.components.SubscreenTopBar
import br.com.diecastcollector.ui.theme.LocalStatusColors
import java.io.File
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/**
 * Ficha do exemplar (spec 024): somente leitura, com ações explícitas.
 *
 * Nenhum campo editável mora aqui. «Editar exemplar» (lápis) abre [ExemplarEditScreen];
 * «Etiqueta» continua abrindo a prévia direta (spec 023, US6-1).
 */
@Composable
public fun ExemplarDetailScreen(
    onDone: () -> Unit,
    modifier: Modifier = Modifier,
    onEdit: () -> Unit = {},
    onOpenNegotiation: (exemplarId: String) -> Unit = {},
    onLabel: (preset: String) -> Unit = {},
    onShare: (FichaFile) -> Unit = {},
    onGenerateAd: () -> Unit = {},
    adSavedMessage: String? = null,
    onAdSavedMessageShown: () -> Unit = {},
    viewModel: ExemplarDetailViewModel = hiltViewModel(),
    shareViewModel: FichaShareViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsState()
    val shareState by shareViewModel.state.collectAsState()

    // Recriação da janela: o aviso pendente não volta (SC-505) e o exemplar é relido do
    // repositório (FR-506), porque o status pode ter mudado na edição ou na negociação.
    LaunchedEffect(Unit) {
        viewModel.onWindowRecreated()
        viewModel.onScreenEntered()
    }

    LaunchedEffect(state.negotiationRequested) {
        if (state.negotiationRequested) {
            onOpenNegotiation(state.exemplarId)
            viewModel.onNegotiationOpened()
        }
    }
    val snackbarHostState = remember { SnackbarHostState() }
    val messageText = state.message?.text()

    LaunchedEffect(state.message) {
        messageText?.let { message ->
            snackbarHostState.showSnackbar(message)
            viewModel.onMessageShown()
        }
    }
    LaunchedEffect(adSavedMessage) {
        adSavedMessage?.let { message ->
            snackbarHostState.showSnackbar(message)
            onAdSavedMessageShown()
        }
    }
    LaunchedEffect(state.finished) {
        if (state.finished) onDone()
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { padding ->
        ExemplarDetailContent(
            onDone = onDone,
            onEdit = onEdit,
            onOpenLabel = { onLabel(LabelPreset.forExemplar(state.exemplarId)) },
            onOpenShare = shareViewModel::open,
            onGenerateAd = onGenerateAd,
            state = state,
            contentPadding = padding,
            onAcquisitionPriceChange = viewModel::onAcquisitionPriceChange,
            onAcquisitionShippingChange = viewModel::onAcquisitionShippingChange,
            onAcquisitionDiscountChange = viewModel::onAcquisitionDiscountChange,
            onAcquisitionDateChange = viewModel::onAcquisitionDateChange,
            onAcquisitionStoreChange = viewModel::onAcquisitionStoreChange,
            onAcquisitionSellerChange = viewModel::onAcquisitionSellerChange,
            onAcquisitionMethodChange = viewModel::onAcquisitionMethodChange,
            onAcquisitionNotesChange = viewModel::onAcquisitionNotesChange,
            onSaveAcquisition = viewModel::onSaveAcquisition,
            onValuationValueChange = viewModel::onValuationValueChange,
            onValuationDateChange = viewModel::onValuationDateChange,
            onValuationSourceChange = viewModel::onValuationSourceChange,
            onValuationNotesChange = viewModel::onValuationNotesChange,
            onAddValuation = viewModel::onAddValuation,
            onTargetLocationChange = viewModel::onTargetLocationChange,
            onMoveNoteChange = viewModel::onMoveNoteChange,
            onMove = viewModel::onMove,
            onArchive = viewModel::onArchive,
            onDelete = viewModel::onDelete,
            onReloadConflict = viewModel::reloadAfterConflict,
            onRetryConflict = viewModel::retryAfterConflict,
            onOpenOfferSheet = viewModel::onOpenOfferSheet,
            onDismissOfferSheet = viewModel::onDismissOfferSheet,
            onSaveOffer = viewModel::onSaveOffer,
            onContinueUniqueWarning = viewModel::onContinueUniqueWarning,
            onCancelUniqueWarning = viewModel::onCancelUniqueWarning,
            onNegotiate = viewModel::onNegotiate,
            onSaveRarity = viewModel::onSaveRarity,
            onRemoveRarity = viewModel::onRemoveRarity,
            onSaveSpinFrames = viewModel::onSaveSpinFrames,
        )
    }

    FichaShareSheet(
        state = shareState,
        onToggleField = shareViewModel::toggleField,
        onSelectFormat = shareViewModel::selectFormat,
        onGenerate = shareViewModel::generate,
        onCancel = shareViewModel::onDismiss,
        onRetry = shareViewModel::retry,
        onShareHandled = shareViewModel::onShareHandled,
        onShare = onShare,
    )
}

/**
 * Conteúdo da ficha. Os parâmetros de edição que existiam antes permanecem opcionais
 * para manter o contrato de testes de UI; a ficha não os usa para editar campos.
 */
@Composable
internal fun ExemplarDetailContent(
    onDone: () -> Unit = {},
    onEdit: () -> Unit = {},
    onOpenLabel: () -> Unit = {},
    onOpenShare: () -> Unit = {},
    onGenerateAd: () -> Unit = {},
    state: ExemplarDetailUiState,
    contentPadding: PaddingValues,
    onConditionChange: (Condition) -> Unit = {},
    onPackagingChange: (PackagingCondition?) -> Unit = {},
    onNotesChange: (String) -> Unit = {},
    onTargetLocationChange: (String?) -> Unit = {},
    onMoveNoteChange: (String) -> Unit = {},
    onSaveDetails: () -> Unit = {},
    onMove: () -> Unit = {},
    onArchive: () -> Unit = {},
    onDelete: () -> Unit = {},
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
    onAddPhoto: (ByteArray, br.com.diecastcollector.domain.model.PhotoAngle) -> Unit = { _, _ -> },
    onSetPrimaryPhoto: (String) -> Unit = {},
    onRemovePhoto: (String) -> Unit = {},
    onSavePhotoEdit: (photoId: String, bytes: ByteArray, edit: br.com.diecastcollector.domain.model.PhotoEdit) -> Unit = { _, _, _ -> },
    onRestorePhotoOriginal: (String) -> Unit = {},
    onPhotoPermissionDenied: () -> Unit = {},
    onValuationValueChange: (String) -> Unit = {},
    onValuationDateChange: (String) -> Unit = {},
    onValuationSourceChange: (String) -> Unit = {},
    onValuationNotesChange: (String) -> Unit = {},
    onAddValuation: () -> Unit = {},
    onOpenOfferSheet: () -> Unit = {},
    onDismissOfferSheet: () -> Unit = {},
    onSaveOffer: (br.com.diecastcollector.domain.model.DuplicateAvailability, Condition?, String, String) -> Unit = { _, _, _, _ -> },
    onContinueUniqueWarning: () -> Unit = {},
    onCancelUniqueWarning: () -> Unit = {},
    onNegotiate: () -> Unit = {},
    onSaveRarity: (br.com.diecastcollector.domain.model.RarityClassificationDraft) -> Unit = {},
    onRemoveRarity: (String) -> Unit = {},
    onSaveSpinFrames: (List<ByteArray>) -> Unit = {},
) {
    var showArchiveDialog by remember { mutableStateOf(false) }
    var spinOpen by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }
    var rarityEditorOpen by remember { mutableStateOf(false) }
    var rarityToRemove by remember { mutableStateOf<br.com.diecastcollector.domain.model.RarityClassification?>(null) }
    var acquisitionSheetOpen by remember { mutableStateOf(false) }
    var valuationSheetOpen by remember { mutableStateOf(false) }
    var moveSheetOpen by remember { mutableStateOf(false) }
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
                    .padding(contentPadding),
            ) {
                SubscreenTopBar(
                    title = state.internalCode,
                    onBack = onDone,
                    backContentDescription = stringResource(R.string.exemplar_back),
                ) {
                    IconButton(
                        onClick = onEdit,
                        modifier = Modifier
                            .testTag("exemplar_edit")
                            .size(48.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Edit,
                            contentDescription = stringResource(R.string.exemplar_edit_action),
                        )
                    }
                    HelpTopBarAction()
                }
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(18.dp),
                ) {
                    // ---- Resumo da variante + ações principais ----------------------
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        val summary = state.variantSummary
                        if (summary != null) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("exemplar_variant_card"),
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    ItemThumbnail(
                                        photoPath = summary.primaryPhotoPath,
                                        contentDescription = summary.modelName,
                                    )
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = summary.modelName,
                                            style = MaterialTheme.typography.titleMedium,
                                        )
                                        Text(
                                            text = listOfNotNull(
                                                summary.colorName,
                                                summary.releaseYear?.toString(),
                                            ).joinToString(" · ").ifBlank {
                                                stringResource(R.string.exemplar_value_not_informed)
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            AppActionButton(
                                label = stringResource(R.string.ficha_share),
                                emphasis = ActionEmphasis.SECONDARY,
                                onClick = onOpenShare,
                                presentation = ActionPresentation.CONVENTIONAL,
                                contentDescription = stringResource(R.string.ficha_share),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag(FichaTags.SHARE_ACTION),
                            )
                            AppActionButton(
                                label = stringResource(R.string.labels_action_exemplar),
                                emphasis = ActionEmphasis.SECONDARY,
                                onClick = onOpenLabel,
                                presentation = ActionPresentation.CONVENTIONAL,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("exemplar_label"),
                            )
                        }
                        val availability = state.offer?.availability
                        val canGenerateAd = state.status == br.com.diecastcollector.domain.model.ExemplarStatus.OWNED &&
                            (availability == br.com.diecastcollector.domain.model.DuplicateAvailability.SALE ||
                                availability == br.com.diecastcollector.domain.model.DuplicateAvailability.TRADE ||
                                availability == br.com.diecastcollector.domain.model.DuplicateAvailability.BOTH)
                        if (canGenerateAd) {
                            AppActionButton(
                                label = stringResource(R.string.ad_action_generate),
                                emphasis = ActionEmphasis.PRIMARY,
                                onClick = onGenerateAd,
                                presentation = ActionPresentation.CONVENTIONAL,
                                contentDescription = stringResource(R.string.ad_action_generate),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag(br.com.diecastcollector.feature.ads.AdTags.ACTION_GENERATE),
                            )
                        } else if (state.status == br.com.diecastcollector.domain.model.ExemplarStatus.OWNED) {
                            Text(
                                text = stringResource(R.string.ad_hint_mark_availability),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    if (state.isArchived) {
                        Text(
                            text = stringResource(R.string.exemplar_archived_badge),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }

                    // ---- Informações do exemplar ------------------------------------
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        DetailSectionTitle(stringResource(R.string.exemplar_info_section))
                        OutlinedInfoCard {
                            DetailInfoRow(
                                label = stringResource(R.string.exemplar_condition),
                                value = stringResource(state.condition.labelRes()),
                            )
                            HorizontalDivider(modifier = Modifier.padding(horizontal = 14.dp))
                            DetailInfoRow(
                                label = stringResource(R.string.exemplar_packaging),
                                value = state.packagingCondition?.let { stringResource(it.labelRes()) }
                                    ?: stringResource(R.string.packaging_unknown),
                            )
                            HorizontalDivider(modifier = Modifier.padding(horizontal = 14.dp))
                            DetailInfoRow(
                                label = stringResource(R.string.exemplar_notes),
                                value = state.notes.ifBlank {
                                    stringResource(R.string.exemplar_value_not_informed)
                                },
                            )
                        }
                    }

                    // ---- Classificações em leitura + ações explícitas ---------------
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        DetailSectionTitle(stringResource(R.string.rarity_exemplar_section_title))
                        if (state.exemplarRarities.isEmpty()) {
                            OutlinedInfoCard {
                                Text(
                                    text = stringResource(R.string.rarity_exemplar_none_here),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(14.dp),
                                )
                            }
                        } else {
                            OutlinedInfoCard {
                                state.exemplarRarities.forEachIndexed { index, classification ->
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(start = 14.dp, end = 4.dp),
                                    ) {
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
                                    if (index < state.exemplarRarities.lastIndex) {
                                        HorizontalDivider(modifier = Modifier.padding(horizontal = 14.dp))
                                    }
                                }
                            }
                        }
                        FullWidthAction(
                            label = stringResource(R.string.rarity_exemplar_action),
                            onClick = { rarityEditorOpen = true },
                            enabled = !state.raritySaving &&
                                state.exemplarRarities.none { it.typeCode == "ERROR_CAR" },
                        )
                    }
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

                    // ---- Fotos somente leitura -------------------------------------
                    PhotoGrid(
                        photos = state.photos.map { photo -> photo.toTile(context.filesDir) },
                        onAddPhotoBytes = { _, _ -> },
                        onSetPrimary = {},
                        onRemovePhoto = {},
                        onPermissionDenied = {},
                        onEditPhoto = null,
                        readOnly = true,
                    )
                    FullWidthAction(
                        label = stringResource(R.string.spin360_action),
                        onClick = { spinOpen = true },
                    )

                    // ---- Disponibilidade e negociação ------------------------------
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        DetailSectionTitle(stringResource(R.string.exemplar_negotiation_section))
                        val availability = state.offer?.availability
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
                        if (state.status != br.com.diecastcollector.domain.model.ExemplarStatus.OWNED) {
                            Text(
                                text = stringResource(R.string.exemplar_negotiation_blocked),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        FullWidthAction(
                            label = stringResource(R.string.duplicates_offer_action),
                            onClick = onOpenOfferSheet,
                            enabled = state.status == br.com.diecastcollector.domain.model.ExemplarStatus.OWNED && !state.savingOffer,
                        )
                        FullWidthAction(
                            label = stringResource(R.string.duplicates_negotiate_action),
                            onClick = onNegotiate,
                            enabled = state.status == br.com.diecastcollector.domain.model.ExemplarStatus.OWNED,
                        )
                    }

                    // ---- Aquisição (leitura + sheet) --------------------------------
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        DetailSectionTitle(stringResource(R.string.acquisition_section))
                        val totalCost = state.acquisition?.totalCost()
                        OutlinedInfoCard {
                            Text(
                                text = when {
                                    state.acquisition == null -> stringResource(R.string.acquisition_none)
                                    totalCost == null -> stringResource(R.string.acquisition_without_value)
                                    else -> stringResource(R.string.acquisition_total, totalCost.formatPtBr())
                                },
                                style = MaterialTheme.typography.bodyLarge,
                                color = if (totalCost != null) {
                                    LocalStatusColors.current.success
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                modifier = Modifier.padding(14.dp),
                            )
                        }
                        FullWidthAction(
                            label = stringResource(
                                if (state.acquisition == null) {
                                    R.string.exemplar_acquisition_add
                                } else {
                                    R.string.exemplar_acquisition_edit
                                },
                            ),
                            onClick = { acquisitionSheetOpen = true },
                        )
                    }

                    // ---- Avaliação (leitura + sheet) --------------------------------
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        DetailSectionTitle(stringResource(R.string.valuation_section))
                        Text(
                            text = stringResource(R.string.valuation_hint),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        OutlinedInfoCard {
                            val currentValuation = state.currentValuation
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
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
                            }
                        }
                        FullWidthAction(
                            label = stringResource(R.string.valuation_add),
                            onClick = { valuationSheetOpen = true },
                            enabled = !state.savingValuation,
                        )
                    }

                    // ---- Localização e movimentação (leitura + sheet) ---------------
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        DetailSectionTitle(stringResource(R.string.exemplar_location))
                        OutlinedInfoCard {
                            DetailInfoRow(
                                label = stringResource(R.string.exemplar_location_position),
                                value = locationLabel(state.currentLocationId, state.locations),
                            )
                        }
                        FullWidthAction(
                            label = stringResource(R.string.exemplar_move),
                            onClick = { moveSheetOpen = true },
                            enabled = !state.saving,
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
                    }

                    // ---- Dados de registro ------------------------------------------
                    if (state.createdAt != null && state.updatedAt != null) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            DetailSectionTitle(stringResource(R.string.exemplar_registry_section))
                            Text(
                                text = stringResource(
                                    R.string.exemplar_created_at,
                                    MOVEMENT_FORMAT.format(state.createdAt),
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                text = stringResource(
                                    R.string.exemplar_updated_at,
                                    MOVEMENT_FORMAT.format(state.updatedAt),
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    // ---- Gerenciamento do exemplar ----------------------------------
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        DetailSectionTitle(stringResource(R.string.exemplar_management_section))
                        FullWidthAction(
                            label = stringResource(R.string.exemplar_archive),
                            onClick = { showArchiveDialog = true },
                            emphasis = ActionEmphasis.DESTRUCTIVE,
                            enabled = !state.saving && !state.isArchived,
                        )
                        Text(
                            text = stringResource(R.string.exemplar_archive_description),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        FullWidthAction(
                            label = stringResource(R.string.exemplar_delete),
                            onClick = { showDeleteDialog = true },
                            emphasis = ActionEmphasis.DESTRUCTIVE,
                            enabled = !state.saving && state.canDelete,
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
        }
    }

    if (acquisitionSheetOpen) {
        AcquisitionSheet(
            state = state,
            onPriceChange = onAcquisitionPriceChange,
            onShippingChange = onAcquisitionShippingChange,
            onDiscountChange = onAcquisitionDiscountChange,
            onDateChange = onAcquisitionDateChange,
            onStoreChange = onAcquisitionStoreChange,
            onSellerChange = onAcquisitionSellerChange,
            onMethodChange = onAcquisitionMethodChange,
            onNotesChange = onAcquisitionNotesChange,
            onSave = {
                acquisitionSheetOpen = false
                onSaveAcquisition()
            },
            onDismiss = { acquisitionSheetOpen = false },
        )
    }
    if (valuationSheetOpen) {
        ValuationSheet(
            state = state,
            onValueChange = onValuationValueChange,
            onDateChange = onValuationDateChange,
            onSourceChange = onValuationSourceChange,
            onNotesChange = onValuationNotesChange,
            onSave = {
                valuationSheetOpen = false
                onAddValuation()
            },
            onDismiss = { valuationSheetOpen = false },
        )
    }
    if (moveSheetOpen) {
        MoveSheet(
            state = state,
            onTargetChange = onTargetLocationChange,
            onNoteChange = onMoveNoteChange,
            onMove = {
                moveSheetOpen = false
                onMove()
            },
            onDismiss = { moveSheetOpen = false },
        )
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
    if (spinOpen) {
        Spin360Dialog(
            frames = state.photos
                .filter { it.angle == PhotoAngle.TURN_360 }
                .sortedBy { it.sortOrder },
            existingFrames = reusableSpinFrames(state.photos),
            filesDir = context.filesDir,
            saving = state.savingSpin,
            onDismiss = { spinOpen = false },
            onSaveFrames = onSaveSpinFrames,
            onRemoveFrames = { onSaveSpinFrames(emptyList()) },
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
}

@Composable
private fun DetailSectionTitle(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleMedium,
    )
}

@Composable
private fun OutlinedInfoCard(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(content = content)
    }
}

@Composable
private fun DetailInfoRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
        Spacer(Modifier.width(12.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.End,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun FullWidthAction(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    emphasis: ActionEmphasis = ActionEmphasis.SECONDARY,
    enabled: Boolean = true,
) {
    AppActionButton(
        label = label,
        emphasis = emphasis,
        onClick = onClick,
        enabled = enabled,
        presentation = ActionPresentation.CONVENTIONAL,
        modifier = modifier.fillMaxWidth(),
    )
}

private fun Photo.toTile(filesDir: File): PhotoTile = PhotoTile(
    id = id,
    angle = angle,
    isPrimary = isPrimary,
    source = File(filesDir, path),
    isEdited = isEdited,
)

@Composable
private fun AcquisitionSheet(
    state: ExemplarDetailUiState,
    onPriceChange: (String) -> Unit,
    onShippingChange: (String) -> Unit,
    onDiscountChange: (String) -> Unit,
    onDateChange: (String) -> Unit,
    onStoreChange: (String) -> Unit,
    onSellerChange: (String) -> Unit,
    onMethodChange: (String) -> Unit,
    onNotesChange: (String) -> Unit,
    onSave: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.acquisition_section)) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedTextField(
                    value = state.acquisitionPrice,
                    onValueChange = onPriceChange,
                    label = { Text(stringResource(R.string.add_exemplar_price)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = state.acquisitionShipping,
                    onValueChange = onShippingChange,
                    label = { Text(stringResource(R.string.add_exemplar_shipping)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = state.acquisitionDiscount,
                    onValueChange = onDiscountChange,
                    label = { Text(stringResource(R.string.add_exemplar_discount)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = state.acquisitionDate,
                    onValueChange = onDateChange,
                    label = { Text(stringResource(R.string.add_exemplar_date)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = state.acquisitionStore,
                    onValueChange = onStoreChange,
                    label = { Text(stringResource(R.string.add_exemplar_store)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = state.acquisitionSeller,
                    onValueChange = onSellerChange,
                    label = { Text(stringResource(R.string.acquisition_seller)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = state.acquisitionMethod,
                    onValueChange = onMethodChange,
                    label = { Text(stringResource(R.string.acquisition_method)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = state.acquisitionNotes,
                    onValueChange = onNotesChange,
                    label = { Text(stringResource(R.string.exemplar_notes)) },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onSave, enabled = !state.savingAcquisition) {
                Text(stringResource(R.string.acquisition_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.common_cancel))
            }
        },
    )
}

@Composable
private fun ValuationSheet(
    state: ExemplarDetailUiState,
    onValueChange: (String) -> Unit,
    onDateChange: (String) -> Unit,
    onSourceChange: (String) -> Unit,
    onNotesChange: (String) -> Unit,
    onSave: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.valuation_section)) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedTextField(
                    value = state.valuationValue,
                    onValueChange = onValueChange,
                    label = { Text(stringResource(R.string.valuation_value)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = state.valuationDate,
                    onValueChange = onDateChange,
                    label = { Text(stringResource(R.string.valuation_date)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = state.valuationSource,
                    onValueChange = onSourceChange,
                    label = { Text(stringResource(R.string.valuation_source)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = state.valuationNotes,
                    onValueChange = onNotesChange,
                    label = { Text(stringResource(R.string.valuation_notes)) },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onSave, enabled = !state.savingValuation) {
                Text(stringResource(R.string.valuation_add))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.common_cancel))
            }
        },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MoveSheet(
    state: ExemplarDetailUiState,
    onTargetChange: (String?) -> Unit,
    onNoteChange: (String) -> Unit,
    onMove: () -> Unit,
    onDismiss: () -> Unit,
) {
    var locationMenuOpen by remember { mutableStateOf(false) }
    val targetName = state.targetLocationId?.let { id ->
        state.locations.firstOrNull { it.id == id }?.name
    } ?: stringResource(R.string.add_exemplar_no_location)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.exemplar_move)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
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
                                onTargetChange(null)
                                locationMenuOpen = false
                            },
                        )
                        state.locations.forEach { location ->
                            DropdownMenuItem(
                                text = { Text(location.name) },
                                onClick = {
                                    onTargetChange(location.id)
                                    locationMenuOpen = false
                                },
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = state.moveNote,
                    onValueChange = onNoteChange,
                    label = { Text(stringResource(R.string.exemplar_move_note)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onMove, enabled = !state.saving) {
                Text(stringResource(R.string.exemplar_move))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.common_cancel))
            }
        },
    )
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

internal val MOVEMENT_FORMAT: DateTimeFormatter =
    DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm").withZone(ZoneId.systemDefault())

@Composable
internal fun ConflictVersionDialog(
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
