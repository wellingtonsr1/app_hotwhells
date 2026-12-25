package br.com.diecastcollector.feature.catalog

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import br.com.diecastcollector.R
import br.com.diecastcollector.domain.model.Condition
import br.com.diecastcollector.domain.model.PackagingCondition
import br.com.diecastcollector.domain.model.Photo
import br.com.diecastcollector.domain.model.PhotoAngle
import br.com.diecastcollector.domain.model.PhotoEdit
import br.com.diecastcollector.ui.components.ActionEmphasis
import br.com.diecastcollector.ui.components.AppActionButton
import br.com.diecastcollector.ui.components.FilterChip
import br.com.diecastcollector.ui.components.FlowChipGroup
import br.com.diecastcollector.ui.components.FormColumn
import br.com.diecastcollector.ui.components.SubscreenTopBar
import java.io.File
import kotlinx.coroutines.launch

/**
 * Tela «Editar exemplar» (spec 024): formulário de condição, embalagem, observações e fotos.
 *
 * Fotos gravam na hora (research D4); «Salvar alterações» grava os três campos e só habilita
 * com alteração pendente. «Cancelar»/voltar descartam esses campos, com confirmação.
 */
@Composable
public fun ExemplarEditScreen(
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ExemplarDetailViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsState()

    // Não recarrega ao recompor: o estado de edição sobrevive à recriação da janela.
    LaunchedEffect(Unit) { viewModel.onWindowRecreated() }

    val snackbarHostState = remember { SnackbarHostState() }
    val messageText = state.message?.text()

    LaunchedEffect(state.message) {
        val message = state.message ?: return@LaunchedEffect
        if (message.resId == R.string.exemplar_changes_saved && !state.saving) {
            viewModel.onMessageShown()
            onClose()
        } else {
            messageText?.let { snackbarHostState.showSnackbar(it) }
            viewModel.onMessageShown()
        }
    }

    ExemplarEditContent(
        state = state,
        snackbarHostState = snackbarHostState,
        modifier = modifier,
        onClose = onClose,
        onSave = viewModel::onSaveDetails,
        onConditionChange = viewModel::onConditionChange,
        onPackagingChange = viewModel::onPackagingChange,
        onNotesChange = viewModel::onNotesChange,
        onAddPhoto = viewModel::onAddPhoto,
        onSetPrimaryPhoto = viewModel::onSetPrimaryPhoto,
        onChangeAngle = viewModel::onUpdatePhotoAngle,
        onRemovePhoto = viewModel::onRemovePhoto,
        onSavePhotoEdit = viewModel::onSavePhotoEdit,
        onRestorePhotoOriginal = viewModel::onRestorePhotoOriginal,
        onReloadConflict = viewModel::reloadAfterConflict,
        onRetryConflict = viewModel::retryAfterConflict,
    )
}

/** Conteúdo sem ViewModel: permite teste de UI do formulário e da regra de saída. */
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
internal fun ExemplarEditContent(
    state: ExemplarDetailUiState,
    snackbarHostState: SnackbarHostState,
    modifier: Modifier = Modifier,
    onClose: () -> Unit = {},
    onSave: () -> Unit = {},
    onConditionChange: (Condition) -> Unit = {},
    onPackagingChange: (PackagingCondition?) -> Unit = {},
    onNotesChange: (String) -> Unit = {},
    onAddPhoto: (ByteArray, PhotoAngle) -> Unit = { _, _ -> },
    onSetPrimaryPhoto: (String) -> Unit = {},
    onChangeAngle: (photoId: String, angle: PhotoAngle) -> Unit = { _, _ -> },
    onRemovePhoto: (String) -> Unit = {},
    onSavePhotoEdit: (photoId: String, bytes: ByteArray, edit: PhotoEdit) -> Unit = { _, _, _ -> },
    onRestorePhotoOriginal: (String) -> Unit = {},
    onReloadConflict: () -> Unit = {},
    onRetryConflict: () -> Unit = {},
) {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val permissionDeniedMessage = stringResource(R.string.photo_permission_denied)
    var showDiscardDialog by rememberSaveable { mutableStateOf(false) }
    var photoToRemove by remember { mutableStateOf<String?>(null) }
    var photoBeingEdited by remember { mutableStateOf<Photo?>(null) }
    val notesBringIntoView = remember { BringIntoViewRequester() }
    var notesFocused by remember { mutableStateOf(false) }
    LaunchedEffect(state.notes, notesFocused) {
        if (notesFocused) {
            kotlinx.coroutines.delay(300)
            notesBringIntoView.bringIntoView()
            kotlinx.coroutines.delay(200)
            notesBringIntoView.bringIntoView()
        }
    }

    val requestExit: () -> Unit = {
        if (state.hasPendingChanges) showDiscardDialog = true else onClose()
    }
    BackHandler(enabled = state.hasPendingChanges) { showDiscardDialog = true }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        // Só o topo é reservado: o rodapé fixo já trata barra de navegação e teclado.
        // Sem isso o título ficava debaixo da barra de status.
        contentWindowInsets = WindowInsets.statusBars,
        bottomBar = {
            Surface(tonalElevation = 3.dp) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .imePadding()
                        .padding(horizontal = 20.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    AppActionButton(
                        label = stringResource(R.string.common_cancel),
                        emphasis = ActionEmphasis.SECONDARY,
                        onClick = requestExit,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("exemplar_edit_cancel"),
                    )
                    AppActionButton(
                        label = stringResource(R.string.exemplar_save),
                        emphasis = ActionEmphasis.PRIMARY,
                        onClick = onSave,
                        enabled = state.hasPendingChanges &&
                            !state.saving &&
                            !state.loading &&
                            !state.notFound,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("exemplar_edit_save"),
                    )
                }
            }
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            when {
                state.loading -> Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator()
                }

                state.notFound -> Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = stringResource(R.string.exemplar_not_found),
                        style = MaterialTheme.typography.bodyLarge,
                    )
                }

                else -> {
                    SubscreenTopBar(
                        title = stringResource(R.string.exemplar_edit_title, state.internalCode),
                        onBack = requestExit,
                        backContentDescription = stringResource(R.string.exemplar_back),
                    )
                    FormColumn(
                        modifier = Modifier.weight(1f),
                        scrollable = true,
                        imeInsets = WindowInsets(0.dp, 0.dp, 0.dp, 0.dp),
                        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.exemplar_condition),
                            style = MaterialTheme.typography.labelLarge,
                        )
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
                            modifier = Modifier
                                .fillMaxWidth()
                                .bringIntoViewRequester(notesBringIntoView)
                                .onFocusChanged { focusState ->
                                    notesFocused = focusState.isFocused
                                },
                        )

                        HorizontalDivider()

                        PhotoGrid(
                            photos = buildList {
                                state.photos
                                    .filterNot { it.id in state.pendingRemovedPhotoIds }
                                    .forEach { photo ->
                                        add(
                                            PhotoTile(
                                                id = photo.id,
                                                angle = photo.angle,
                                                isPrimary = state.pendingPrimaryPhotoId?.let { id ->
                                                    id == photo.id
                                                } ?: photo.isPrimary,
                                                source = File(context.filesDir, photo.path),
                                                isEdited = photo.isEdited,
                                            ),
                                        )
                                    }
                                state.pendingPhotos.forEach { pending ->
                                    add(
                                        PhotoTile(
                                            id = pending.id,
                                            angle = pending.angle,
                                            isPrimary = state.pendingPrimaryPhotoId == pending.id,
                                            source = pending.bytes,
                                            pending = true,
                                        ),
                                    )
                                }
                            },
                            onAddPhotoBytes = onAddPhoto,
                            onSetPrimary = onSetPrimaryPhoto,
                            onChangeAngle = onChangeAngle,
                            onRemovePhoto = { photoId -> photoToRemove = photoId },
                            onPermissionDenied = {
                                scope.launch {
                                    snackbarHostState.showSnackbar(permissionDeniedMessage)
                                }
                            },
                            onEditPhoto = { tile ->
                                photoBeingEdited = state.photos.firstOrNull { it.id == tile.id }
                            },
                        )
                    }
                }
            }
        }
    }

    if (showDiscardDialog) {
        AlertDialog(
            onDismissRequest = { showDiscardDialog = false },
            title = { Text(stringResource(R.string.exemplar_edit_discard_title)) },
            text = { Text(stringResource(R.string.exemplar_edit_discard_message)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDiscardDialog = false
                        onClose()
                    },
                ) {
                    Text(
                        text = stringResource(R.string.exemplar_edit_discard_confirm),
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showDiscardDialog = false }) {
                    Text(stringResource(R.string.exemplar_edit_discard_keep))
                }
            },
        )
    }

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

    photoToRemove?.let { photoId ->
        AlertDialog(
            onDismissRequest = { photoToRemove = null },
            title = { Text(stringResource(R.string.photo_remove_title)) },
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

    if (state.conflict != null) {
        ConflictVersionDialog(
            onReload = onReloadConflict,
            onRetry = onRetryConflict,
        )
    }
}
