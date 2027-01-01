package br.com.diecastcollector.feature.ads

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedIconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Warning
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.com.diecastcollector.R
import br.com.diecastcollector.data.ads.AdsStyle
import br.com.diecastcollector.domain.model.AdAvailableExemplar
import br.com.diecastcollector.domain.model.AdPaymentCondition
import br.com.diecastcollector.domain.model.AdPaymentMethod
import br.com.diecastcollector.domain.model.AdPickupPhrase
import br.com.diecastcollector.domain.model.AdPriceMode
import br.com.diecastcollector.domain.model.AdValidationError
import br.com.diecastcollector.domain.model.AdsFormat
import br.com.diecastcollector.domain.model.AdsTemplate
import br.com.diecastcollector.domain.model.AdvertisementKind
import br.com.diecastcollector.domain.model.AdvertisementStatus
import br.com.diecastcollector.domain.usecase.AdvertisementRules
import br.com.diecastcollector.ui.components.ActionEmphasis
import br.com.diecastcollector.ui.components.AppActionButton
import br.com.diecastcollector.ui.components.FilterChip
import br.com.diecastcollector.ui.components.HorizontalScrollHintBox
import br.com.diecastcollector.ui.components.LocalWindowSizeClass
import br.com.diecastcollector.ui.components.SubscreenTopBar
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import java.io.File

@Composable
public fun AdEditorScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    onOpenAds: () -> Unit = {},
    onSaved: () -> Unit = onBack,
    viewModel: AdEditorViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val messageText = state.message?.text()

    // Salvar com sucesso volta à origem; a confirmação é mostrada pela tela de origem.
    LaunchedEffect(state.finished) {
        if (state.finished) onSaved()
    }
    LaunchedEffect(state.message) {
        // Erros de validação aparecem junto aos campos; o Snackbar cobriria os botões (P-10).
        if (state.finished || state.message?.resId == R.string.ad_error_validation) {
            viewModel.onMessageShown()
        } else {
            messageText?.let { message ->
                snackbarHostState.showSnackbar(message)
                viewModel.onMessageShown()
            }
        }
    }
    LaunchedEffect(state.shareEvent) {
        state.shareEvent?.let { event ->
            AdShareLauncher.share(context, event.file, event.displayName, event.mimeType)
            viewModel.onShareHandled()
        }
    }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) viewModel.onSave() else viewModel.onSavePermissionDenied()
    }
    val saveWithPermission: () -> Unit = {
        val allowed = Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q ||
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.WRITE_EXTERNAL_STORAGE,
            ) == PackageManager.PERMISSION_GRANTED
        if (allowed) {
            viewModel.onSave()
        } else {
            permissionLauncher.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE)
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentAlignment = Alignment.TopCenter,
        ) {
            when {
                state.loading -> Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    CircularProgressIndicator()
                    Text(
                        text = stringResource(R.string.ad_loading),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
                state.unavailable -> UnavailableContent(
                    onBack = onBack,
                    onRetry = viewModel::retry,
                )
                else -> AdEditorContent(
                    state = state,
                    onBack = onBack,
                    onDiscard = {
                        viewModel.discardDraft()
                        onBack()
                    },
                    onNext = viewModel::nextStep,
                    onBackStep = viewModel::backStep,
                    onUpdateDraft = viewModel::updateDraft,
                    onSelectPhoto = viewModel::selectPhoto,
                    onToggleExemplar = viewModel::toggleExemplarSelection,
                    onRetry = viewModel::retry,
                    onSave = saveWithPermission,
                    onShare = viewModel::onShare,
                    onOpenPreferences = viewModel::onPreferencesOpen,
                    onAcknowledgeNoPhoto = viewModel::acknowledgeNoPhoto,
                    onSelectExemplar = viewModel::selectExemplar,
                    onReactivate = viewModel::onReactivate,
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(Modifier.widthIn(max = 1100.dp)),
                )
            }
        }
    }

    if (state.noPhotoWarning) {
        AlertDialog(
            onDismissRequest = {},
            title = { Text(stringResource(R.string.ad_no_photo_warning_title)) },
            text = { Text(stringResource(R.string.ad_no_photo_warning_text)) },
            confirmButton = {
                TextButton(onClick = viewModel::acknowledgeNoPhoto) {
                    Text(stringResource(R.string.ad_continue))
                }
            },
            dismissButton = {
                TextButton(onClick = onBack) {
                    Text(stringResource(R.string.ad_cancel))
                }
            },
        )
    }
    if (state.preferencesOpen) {
        AdPreferencesSheet(
            onSaveCurrent = viewModel::saveCurrentPreferences,
            onClear = viewModel::clearPreferences,
            onDismiss = viewModel::onPreferencesClose,
        )
    }
    state.availabilityNotice?.let { notice ->
        AvailabilityNoticeDialog(
            notice = notice,
            onContinue = viewModel::onAvailabilityContinue,
            onReturnToSelection = viewModel::onAvailabilityReturnToSelection,
        )
    }
}

/** Aviso de disponibilidade alterada antes de gerar: bloqueia ou pede confirmação (P-27). */
@Composable
private fun AvailabilityNoticeDialog(
    notice: AdAvailabilityNotice,
    onContinue: () -> Unit,
    onReturnToSelection: () -> Unit,
) {
    val names = notice.unavailableNames.joinToString(", ")
    val text = when {
        notice.kind == AdvertisementKind.INDIVIDUAL ->
            stringResource(R.string.ad_availability_individual_unavailable, names)
        notice.canContinueWithout ->
            pluralStringResource(
                R.plurals.ad_availability_batch_confirm,
                notice.remainingItems,
                names,
                notice.remainingItems,
            )
        else ->
            stringResource(R.string.ad_availability_batch_insufficient, names)
    }
    AlertDialog(
        onDismissRequest = onReturnToSelection,
        title = { Text(stringResource(R.string.ad_availability_title)) },
        text = { Text(text) },
        confirmButton = {
            if (notice.canContinueWithout) {
                TextButton(onClick = onContinue) {
                    Text(stringResource(R.string.ad_availability_continue))
                }
            } else {
                TextButton(onClick = onReturnToSelection) {
                    Text(stringResource(R.string.ad_availability_return))
                }
            }
        },
        dismissButton = if (notice.canContinueWithout) {
            {
                TextButton(onClick = onReturnToSelection) {
                    Text(stringResource(R.string.ad_availability_return))
                }
            }
        } else {
            null
        },
    )
}

@Composable
private fun UnavailableContent(
    onBack: () -> Unit,
    onRetry: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = stringResource(R.string.ad_not_available),
            style = MaterialTheme.typography.bodyLarge,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AppActionButton(
                label = stringResource(R.string.ad_back),
                emphasis = ActionEmphasis.SECONDARY,
                onClick = onBack,
                modifier = Modifier.heightIn(min = 48.dp),
            )
            AppActionButton(
                label = stringResource(R.string.ad_retry),
                emphasis = ActionEmphasis.PRIMARY,
                onClick = onRetry,
                modifier = Modifier.heightIn(min = 48.dp),
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
internal fun AdEditorContent(
    state: AdEditorUiState,
    onBack: () -> Unit,
    onNext: () -> Unit,
    onBackStep: () -> Unit,
    onUpdateDraft: ((br.com.diecastcollector.domain.model.AdDraft) -> br.com.diecastcollector.domain.model.AdDraft) -> Unit,
    onSelectPhoto: (String, String?) -> Unit,
    onToggleExemplar: (String) -> Unit,
    onRetry: () -> Unit,
    onSave: () -> Unit,
    onShare: () -> Unit,
    onOpenPreferences: () -> Unit,
    onAcknowledgeNoPhoto: () -> Unit,
    onSelectExemplar: (String) -> Unit = {},
    onReactivate: () -> Unit = {},
    onDiscard: () -> Unit = onBack,
    modifier: Modifier = Modifier,
) {
    val widthClass = LocalWindowSizeClass.current.widthSizeClass
    val expanded = widthClass == WindowWidthSizeClass.Expanded
    val draft = state.draft
    val context = LocalContext.current
    val scrollState = rememberScrollState()
    var showDiscard by rememberSaveable { mutableStateOf(false) }
    // Indica qual ação final foi tocada, para o indicador aparecer só no botão tocado.
    var pendingAction by rememberSaveable { mutableStateOf<String?>(null) }
    LaunchedEffect(state.busy) {
        if (!state.busy) pendingAction = null
    }
    val requestExit: () -> Unit = {
        if (state.dirty) {
            if (!showDiscard) showDiscard = true
        } else {
            onBack()
        }
    }
    // Voltar do Android segue a mesma regra da seta: etapa anterior ou saída do gerador.
    BackHandler(enabled = !showDiscard) {
        if (state.step > 0) onBackStep() else requestExit()
    }
    // Cada etapa inicia no topo; a rolagem da etapa anterior não é reaproveitada (P-09).
    LaunchedEffect(state.step) { scrollState.scrollTo(0) }
    val scheme = MaterialTheme.colorScheme
    // Superfície neutra do tema (sem surfaceTint) para evitar tom avermelhado no rodapé escuro.
    val footerColor = scheme.surface
    val blockedStatus = state.existing?.status?.takeIf {
        it == AdvertisementStatus.WITHDRAWN || it == AdvertisementStatus.CLOSED
    }
    val blockedNotice: @Composable () -> Unit = {
        val status = blockedStatus
        if (status != null) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.errorContainer,
                ),
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Warning,
                            contentDescription = null,
                            modifier = Modifier.size(24.dp),
                            tint = MaterialTheme.colorScheme.onErrorContainer,
                        )
                        Text(
                            text = stringResource(
                                if (status == AdvertisementStatus.WITHDRAWN) {
                                    R.string.ads_withdrawn_block_text
                                } else {
                                    R.string.ads_share_blocked_closed
                                },
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                        )
                    }
                    // P-006: oferece Reativar quando o compartilhamento está bloqueado.
                    AppActionButton(
                        label = stringResource(R.string.ads_status_reactivate),
                        emphasis = ActionEmphasis.SECONDARY,
                        onClick = onReactivate,
                        enabled = !state.busy,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp),
                    )
                }
            }
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        SubscreenTopBar(
            title = stringResource(
                if (state.adId == null) R.string.ad_title_generate else R.string.ad_title_edit,
            ),
            onBack = if (state.step > 0) onBackStep else requestExit,
            backContentDescription = stringResource(R.string.ad_back),
            modifier = Modifier.testTag(AdTags.EDITOR),
            fitTitle = true,
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
        ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(
                    start = 16.dp,
                    end = 16.dp,
                    top = 12.dp,
                    // Espaço extra no fim da rolagem para o último item não encostar no rodapé fixo.
                    bottom = 24.dp,
                ),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = stringResource(R.string.ad_step_indicator, state.step + 1),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.testTag(AdTags.STEP),
            )
            LinearProgressIndicator(
                progress = { (state.step + 1) / 4f },
                modifier = Modifier.fillMaxWidth(),
            )
            Text(
                text = stringResource(
                    when (state.step) {
                        0 -> R.string.ad_step_1_title
                        1 -> if (
                            state.draft.items.isNotEmpty() &&
                            !AdvertisementRules.requiresPrice(state.draft)
                        ) {
                            R.string.ad_step_2_title_trade
                        } else {
                            R.string.ad_step_2_title
                        }
                        2 -> R.string.ad_step_3_title
                        else -> R.string.ad_step_4_title
                    },
                ),
                style = MaterialTheme.typography.titleLarge,
            )

            if (state.validationShown && state.stepErrors.isNotEmpty()) {
                TonalMessage(
                    title = stringResource(R.string.ad_errors_title),
                    lines = state.stepErrors.map { "• " + validationLabel(it) },
                )
            }

            state.error?.let { error ->
                TonalMessage(
                    title = null,
                    lines = listOf(error.text()),
                )
                AppActionButton(
                    label = stringResource(R.string.ad_retry),
                    emphasis = ActionEmphasis.SECONDARY,
                    onClick = onRetry,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag(AdTags.RETRY),
                )
            }

            if (state.errors.isNotEmpty()) {
                ErrorsBlock(state.errors)
            }

            val form: @Composable () -> Unit = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    when (state.step) {
                        0 -> StepPhotoAndExemplars(
                            state = state,
                            context = context,
                            onSelectPhoto = onSelectPhoto,
                            onToggleExemplar = onToggleExemplar,
                            onSelectExemplar = onSelectExemplar,
                            onAcknowledgeNoPhoto = onAcknowledgeNoPhoto,
                        )
                        1 -> StepPriceAndPayment(
                            state = state,
                            onUpdateDraft = onUpdateDraft,
                        )
                        2 -> StepPickupContactText(
                            state = state,
                            onUpdateDraft = onUpdateDraft,
                            onOpenPreferences = onOpenPreferences,
                        )
                        else -> StepPreviewAndActions(
                            state = state,
                            onUpdateDraft = onUpdateDraft,
                        )
                    }
                }
            }

            if (expanded && state.step == 3) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) { form() }
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        blockedNotice()
                        AdPreview(
                            bytes = state.previewBytes,
                            format = draft.format,
                            previewing = state.previewing,
                        )
                    }
                }
            } else {
                form()
                if (state.step == 3) {
                    blockedNotice()
                    AdPreview(
                        bytes = state.previewBytes,
                        format = draft.format,
                        previewing = state.previewing,
                    )
                }
            }
        }
        if (scrollState.canScrollForward) {
            // Degradê condicional no fim da rolagem: aparece só enquanto há mais conteúdo abaixo.
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .height(32.dp)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                footerColor.copy(alpha = 0f),
                                footerColor.copy(alpha = 0.72f),
                                footerColor,
                            ),
                        ),
                    )
                    .testTag(AdTags.FOOTER_FADE),
            )
        }
        }
        // Rodapé fixo em uma linha nas quatro etapas; o Scaffold externo aplica os insets.
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = footerColor,
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                HorizontalDivider(color = scheme.outlineVariant.copy(alpha = 0.6f))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    AppActionButton(
                        label = stringResource(R.string.ad_cancel),
                        emphasis = ActionEmphasis.SECONDARY,
                        // Mantém aparência ativa durante busy para evitar "piscar"; o clique é ignorado.
                        onClick = { if (!state.busy) requestExit() },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag(AdTags.CANCEL),
                    )
                    if (state.step < 3) {
                        AppActionButton(
                            label = stringResource(R.string.ad_next),
                            emphasis = ActionEmphasis.PRIMARY,
                            onClick = { if (!state.busy) onNext() },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag(AdTags.NEXT),
                        )
                    } else {
                        val saveLoading = state.busy &&
                            (pendingAction == AdTags.SAVE || pendingAction == null)
                        val shareLoading = state.busy && pendingAction == AdTags.SHARE
                        AppActionButton(
                            label = stringResource(R.string.ad_save),
                            emphasis = ActionEmphasis.PRIMARY,
                            onClick = {
                                if (!state.busy) {
                                    pendingAction = AdTags.SAVE
                                    onSave()
                                }
                            },
                            // Não apaga Salvar enquanto Compartilhar executa; evita flash visual.
                            enabled = !state.previewing,
                            loading = saveLoading,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag(AdTags.SAVE),
                        )
                        // Ação compacta em ícone (48×48 dp) para manter o rodapé em uma linha.
                        if (blockedStatus == null) {
                            val shareLabel = stringResource(R.string.ad_share)
                            val shareEnabled = !state.previewing
                            OutlinedIconButton(
                                onClick = {
                                    if (!state.busy && !shareLoading) {
                                        pendingAction = AdTags.SHARE
                                        onShare()
                                    }
                                },
                                enabled = shareEnabled,
                                colors = IconButtonDefaults.outlinedIconButtonColors(
                                    contentColor = scheme.primary,
                                ),
                                border = BorderStroke(
                                    1.dp,
                                    if (shareEnabled) {
                                        scheme.outline
                                    } else {
                                        scheme.onSurface.copy(alpha = 0.12f)
                                    },
                                ),
                                modifier = Modifier
                                    .size(48.dp)
                                    .semantics { contentDescription = shareLabel }
                                    .testTag(AdTags.SHARE),
                            ) {
                                if (shareLoading) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        strokeWidth = 2.dp,
                                        color = scheme.primary,
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Filled.Share,
                                        contentDescription = null,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showDiscard) {
        AlertDialog(
            onDismissRequest = { showDiscard = false },
            title = { Text(stringResource(R.string.ad_discard_title)) },
            text = { Text(stringResource(R.string.ad_discard_message)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDiscard = false
                        onDiscard()
                    },
                ) {
                    Text(stringResource(R.string.ad_discard_confirm))
                }
            },
            dismissButton = {
                TextButton(onClick = { showDiscard = false }) {
                    Text(stringResource(R.string.ad_discard_keep))
                }
            },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StepPhotoAndExemplars(
    state: AdEditorUiState,
    context: android.content.Context,
    onSelectPhoto: (String, String?) -> Unit,
    onToggleExemplar: (String) -> Unit,
    onSelectExemplar: (String) -> Unit,
    onAcknowledgeNoPhoto: () -> Unit,
) {
    val draft = state.draft
    if (state.kind == AdvertisementKind.INDIVIDUAL) {
        val exemplar = state.exemplar
        if (exemplar != null) {
            ExemplarReadOnly(
                exemplar = exemplar,
                context = context,
                selectedPhotoId = draft.items.firstOrNull()?.photoId,
                onSelectPhoto = onSelectPhoto,
            )
            MissingPhotoNotice(exemplars = listOf(exemplar), context = context)
            if (exemplar.photos.isEmpty()) {
                Text(
                    text = stringResource(R.string.ad_no_photo_warning_text),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                TextButton(onClick = onAcknowledgeNoPhoto) {
                    Text(stringResource(R.string.ad_continue))
                }
            }
        } else if (state.availableExemplars.isEmpty()) {
            Text(
                text = stringResource(R.string.ad_select_exemplar_hint),
                style = MaterialTheme.typography.bodyMedium,
            )
        } else {
            // Aberto pelo menu «Meus anúncios», sem exemplar definido: mostra os mesmos
            // disponíveis do lote para o usuário escolher um.
            Text(
                text = stringResource(R.string.ad_select_one_exemplar),
                style = MaterialTheme.typography.labelLarge,
            )
            state.availableExemplars.forEach { exemplar ->
                val selected = draft.items.any { it.exemplarId == exemplar.exemplarId }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .selectable(
                            selected = selected,
                            onClick = { onSelectExemplar(exemplar.exemplarId) },
                            role = Role.RadioButton,
                        ),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    RadioButton(selected = selected, onClick = null)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = exemplar.modelName,
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        Text(
                            text = "${exemplar.manufacturerName} • ${exemplar.scale}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
        return
    }

    Text(
        text = stringResource(R.string.ad_select_exemplars),
        style = MaterialTheme.typography.labelLarge,
    )
    if (state.draft.items.size < AdvertisementRules.MIN_BATCH_ITEMS) {
        TonalMessage(
            title = null,
            lines = listOf(stringResource(R.string.ad_error_batch_min)),
        )
    }
    state.availableExemplars.forEach { exemplar ->
        val selected = draft.items.any { it.exemplarId == exemplar.exemplarId }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .toggleable(
                    value = selected,
                    onValueChange = { onToggleExemplar(exemplar.exemplarId) },
                    role = Role.Checkbox,
                ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Checkbox(checked = selected, onCheckedChange = null)
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = exemplar.modelName,
                    style = MaterialTheme.typography.bodyMedium,
                )
                Text(
                    text = "${exemplar.manufacturerName} • ${exemplar.scale}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
    val batchExemplars = draft.items.mapNotNull { item ->
        state.availableExemplars.firstOrNull { it.exemplarId == item.exemplarId }
    }
    MissingPhotoNotice(exemplars = batchExemplars, context = context)
    val selectedItems = draft.items.mapNotNull { item ->
        state.availableExemplars.firstOrNull { it.exemplarId == item.exemplarId }
            ?.let { item to it }
    }
    selectedItems.forEach { (item, exemplar) ->
        Text(
            text = stringResource(R.string.ad_batch_selected, exemplar.modelName),
            style = MaterialTheme.typography.labelLarge,
        )
        ExemplarReadOnly(
            exemplar = exemplar,
            context = context,
            selectedPhotoId = item.photoId,
            onSelectPhoto = onSelectPhoto,
        )
    }
}

/** Avisa, antes de gerar, que a foto cadastrada não existe mais no armazenamento (P-07 / FR-044). */
@Composable
private fun MissingPhotoNotice(
    exemplars: List<AdAvailableExemplar>,
    context: android.content.Context,
) {
    val missing = exemplars
        .filter { it.photos.isNotEmpty() }
        .filter { exemplar ->
            exemplar.photos.none { photo -> File(context.filesDir, photo.path).isFile }
        }
    if (missing.isEmpty()) return
    TonalMessage(
        title = stringResource(R.string.ad_missing_photo_title),
        lines = missing.map { exemplar ->
            stringResource(R.string.ad_missing_photo_item, exemplar.modelName)
        },
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ExemplarReadOnly(
    exemplar: AdAvailableExemplar,
    context: android.content.Context,
    onSelectPhoto: (String, String?) -> Unit,
    selectedPhotoId: String? = null,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface,
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = stringResource(R.string.exemplar_info_section),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = stringResource(R.string.ad_label_model),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 8.dp),
            )
            Text(
                text = exemplar.modelName,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            HorizontalDivider(
                modifier = Modifier.padding(vertical = 8.dp),
                color = MaterialTheme.colorScheme.outlineVariant,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = stringResource(R.string.ad_label_manufacturer),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = exemplar.manufacturerName,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = stringResource(R.string.ad_label_scale),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = exemplar.scale,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
        }
    }
    val activePhotoId = selectedPhotoId ?: exemplar.defaultPhoto()?.photoId
    if (exemplar.photos.isNotEmpty()) {
        Text(
            text = stringResource(R.string.ad_label_photo),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 16.dp, top = 4.dp),
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            exemplar.photos.forEachIndexed { index, photo ->
                val label = if (photo.isPrimary) {
                    stringResource(R.string.ad_photo_primary)
                } else {
                    stringResource(R.string.ad_photo_n, index + 1)
                }
                FilterChip(
                    selected = photo.photoId == activePhotoId,
                    onClick = { onSelectPhoto(exemplar.exemplarId, photo.photoId) },
                    label = { Text(label) },
                )
            }
        }
        val thumbBytes = runCatching {
            exemplar.photos.firstOrNull { it.photoId == activePhotoId }?.let { photo ->
                File(context.filesDir, photo.path).takeIf { it.isFile }?.readBytes()
            }
        }.getOrNull()
        AdPhotoThumb(
            photoBytes = thumbBytes,
            contentDescription = exemplar.modelName,
            modifier = Modifier
                .fillMaxWidth(0.4f)
                .heightIn(min = 72.dp),
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StepPriceAndPayment(
    state: AdEditorUiState,
    onUpdateDraft: ((br.com.diecastcollector.domain.model.AdDraft) -> br.com.diecastcollector.domain.model.AdDraft) -> Unit,
) {
    val draft = state.draft
    val stackItemFields = LocalDensity.current.fontScale > 1.3f
    val tradeOnly = AdvertisementRules.isTradeOnly(draft)
    val requiresPrice = AdvertisementRules.requiresPrice(draft)
    if (tradeOnly) {
        Text(
            text = stringResource(R.string.ad_trade_no_price),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    if (state.kind == AdvertisementKind.INDIVIDUAL) {
        if (requiresPrice) {
            OutlinedTextField(
                value = draft.priceInput,
                onValueChange = { value -> onUpdateDraft { it.copy(priceInput = value) } },
                label = { Text(stringResource(R.string.ad_price_label)) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag(AdTags.PRICE),
            )
        }
    } else {
        draft.items.forEachIndexed { index, item ->
            val exemplar = state.availableExemplars.firstOrNull { it.exemplarId == item.exemplarId }
            Text(
                text = exemplar?.modelName ?: item.exemplarId,
                style = MaterialTheme.typography.labelLarge,
            )
            val unitPriceField: @Composable (Modifier) -> Unit = { fieldModifier ->
                OutlinedTextField(
                    value = item.unitPriceInput,
                    onValueChange = { value ->
                        onUpdateDraft { current ->
                            current.copy(
                                items = current.items.mapIndexed { i, old ->
                                    if (i == index) old.copy(unitPriceInput = value) else old
                                },
                            )
                        }
                    },
                    label = { Text(stringResource(R.string.ad_unit_price_label)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = fieldModifier,
                )
            }
            val quantityField: @Composable (Modifier) -> Unit = { fieldModifier ->
                OutlinedTextField(
                    value = item.quantityInput,
                    onValueChange = { value ->
                        onUpdateDraft { current ->
                            current.copy(
                                items = current.items.mapIndexed { i, old ->
                                    if (i == index) old.copy(quantityInput = value) else old
                                },
                            )
                        }
                    },
                    label = { Text(stringResource(R.string.ad_quantity_label)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = fieldModifier,
                )
            }
            if (stackItemFields) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (AdvertisementRules.itemRequiresPrice(item.availability)) {
                        unitPriceField(Modifier.fillMaxWidth())
                    }
                    quantityField(Modifier.fillMaxWidth())
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (AdvertisementRules.itemRequiresPrice(item.availability)) {
                        unitPriceField(Modifier.weight(1f))
                    }
                    quantityField(Modifier.weight(0.7f))
                }
            }
        }
        if (requiresPrice) {
            OutlinedTextField(
                value = draft.batchPriceInput,
                onValueChange = { value -> onUpdateDraft { it.copy(batchPriceInput = value) } },
                label = { Text(stringResource(R.string.ad_batch_price_label)) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }

    if (requiresPrice) {
        Text(
            text = stringResource(R.string.ad_price_mode),
            style = MaterialTheme.typography.labelLarge,
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.testTag(AdTags.PRICE_MODE),
        ) {
            AdPriceMode.entries.forEach { mode ->
                FilterChip(
                    selected = draft.priceMode == mode,
                    onClick = { onUpdateDraft { it.copy(priceMode = mode) } },
                    label = {
                        Text(
                            stringResource(
                                if (mode == AdPriceMode.FIXED) R.string.ad_price_fixed
                                else R.string.ad_price_negotiable,
                            ),
                        )
                    },
                )
            }
        }
    }

    if (requiresPrice) {
        Text(
            text = stringResource(R.string.ad_payment_methods),
            style = MaterialTheme.typography.labelLarge,
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.testTag(AdTags.PAYMENT_CHIPS),
        ) {
            AdPaymentMethod.entries.forEach { method ->
                val selected = method in draft.paymentMethods
                FilterChip(
                    selected = selected,
                    onClick = {
                        onUpdateDraft { current ->
                            val methods = current.paymentMethods.toMutableSet()
                            if (selected) methods.remove(method) else methods.add(method)
                            current.copy(paymentMethods = methods)
                        }
                    },
                    label = { Text(paymentMethodLabel(method)) },
                )
            }
        }
        if (AdPaymentMethod.OTHER in draft.paymentMethods) {
            OutlinedTextField(
                value = draft.paymentOtherText,
                onValueChange = { value -> onUpdateDraft { it.copy(paymentOtherText = value) } },
                label = { Text(stringResource(R.string.ad_other_payment_label)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
        }

        Text(
            text = stringResource(R.string.ad_payment_condition),
            style = MaterialTheme.typography.labelLarge,
        )
        Column(modifier = Modifier.fillMaxWidth()) {
            ConditionRow(
                label = stringResource(R.string.ad_condition_none),
                selected = draft.paymentCondition == null,
                onClick = { onUpdateDraft { it.copy(paymentCondition = null) } },
            )
            ConditionRow(
                label = stringResource(R.string.ad_condition_reservation),
                selected = draft.paymentCondition == AdPaymentCondition.ON_RESERVATION,
                onClick = { onUpdateDraft { it.copy(paymentCondition = AdPaymentCondition.ON_RESERVATION) } },
            )
            ConditionRow(
                label = stringResource(R.string.ad_condition_pickup),
                selected = draft.paymentCondition == AdPaymentCondition.ON_PICKUP,
                onClick = { onUpdateDraft { it.copy(paymentCondition = AdPaymentCondition.ON_PICKUP) } },
            )
            ConditionRow(
                label = stringResource(R.string.ad_condition_other),
                selected = draft.paymentCondition == AdPaymentCondition.OTHER,
                onClick = { onUpdateDraft { it.copy(paymentCondition = AdPaymentCondition.OTHER) } },
            )
        }
        if (draft.paymentCondition == AdPaymentCondition.OTHER) {
            OutlinedTextField(
                value = draft.paymentConditionText,
                onValueChange = { value -> onUpdateDraft { it.copy(paymentConditionText = value) } },
                label = { Text(stringResource(R.string.ad_condition_other_label)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun ConditionRow(label: String, selected: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .selectable(selected = selected, onClick = onClick, role = Role.RadioButton),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        RadioButton(selected = selected, onClick = null)
        Text(text = label, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun paymentMethodLabel(method: AdPaymentMethod): String = stringResource(
    when (method) {
        AdPaymentMethod.PIX -> R.string.ad_method_pix
        AdPaymentMethod.CASH -> R.string.ad_method_cash
        AdPaymentMethod.CREDIT_CARD -> R.string.ad_method_credit
        AdPaymentMethod.DEBIT_CARD -> R.string.ad_method_debit
        AdPaymentMethod.BANK_TRANSFER -> R.string.ad_method_transfer
        AdPaymentMethod.OTHER -> R.string.ad_method_other
    },
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StepPickupContactText(
    state: AdEditorUiState,
    onUpdateDraft: ((br.com.diecastcollector.domain.model.AdDraft) -> br.com.diecastcollector.domain.model.AdDraft) -> Unit,
    onOpenPreferences: () -> Unit,
) {
    val draft = state.draft
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .toggleable(
                value = draft.pickupEnabled,
                onValueChange = { checked -> onUpdateDraft { it.copy(pickupEnabled = checked) } },
                role = Role.Switch,
            )
            .testTag(AdTags.PICKUP_TOGGLE),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = stringResource(R.string.ad_pickup_toggle),
            style = MaterialTheme.typography.bodyMedium,
        )
        Switch(checked = draft.pickupEnabled, onCheckedChange = null)
    }
    if (draft.pickupEnabled) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OutlinedTextField(
                value = draft.pickupCity,
                onValueChange = { value -> onUpdateDraft { it.copy(pickupCity = value) } },
                label = { Text(stringResource(R.string.ad_pickup_city)) },
                singleLine = true,
                modifier = Modifier.weight(1.4f),
            )
            OutlinedTextField(
                value = draft.pickupState,
                onValueChange = { value ->
                    onUpdateDraft { it.copy(pickupState = value.uppercase().take(2)) }
                },
                label = { Text(stringResource(R.string.ad_pickup_state)) },
                singleLine = true,
                modifier = Modifier.weight(0.6f),
            )
        }
        OutlinedTextField(
            value = draft.pickupNeighborhood,
            onValueChange = { value -> onUpdateDraft { it.copy(pickupNeighborhood = value) } },
            label = { Text(stringResource(R.string.ad_pickup_neighborhood)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
            value = draft.pickupReference,
            onValueChange = { value -> onUpdateDraft { it.copy(pickupReference = value) } },
            label = { Text(stringResource(R.string.ad_pickup_reference)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        Text(
            text = stringResource(R.string.ad_pickup_phrase),
            style = MaterialTheme.typography.labelLarge,
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AdPickupPhrase.entries.forEach { phrase ->
                FilterChip(
                    selected = (draft.pickupPhrase ?: AdvertisementRules.suggestPickupPhrase(
                        hasCity = draft.pickupCity.isNotBlank(),
                        hasReference = draft.pickupReference.isNotBlank(),
                        hasNeighborhood = draft.pickupNeighborhood.isNotBlank(),
                    )) == phrase,
                    onClick = { onUpdateDraft { it.copy(pickupPhrase = phrase) } },
                    label = {
                        Text(
                            stringResource(
                                when (phrase) {
                                    AdPickupPhrase.HANDS_ON -> R.string.ad_phrase_hands_on
                                    AdPickupPhrase.AGREED_LOCATION -> R.string.ad_phrase_agreed
                                    AdPickupPhrase.INFORMED_CITY -> R.string.ad_phrase_city
                                },
                            ),
                        )
                    },
                )
            }
        }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .toggleable(
                value = draft.contactEnabled,
                onValueChange = { checked -> onUpdateDraft { it.copy(contactEnabled = checked) } },
                role = Role.Switch,
            )
            .testTag(AdTags.CONTACT_TOGGLE),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = stringResource(R.string.ad_contact_toggle),
            style = MaterialTheme.typography.bodyMedium,
        )
        Switch(checked = draft.contactEnabled, onCheckedChange = null)
    }
    if (draft.contactEnabled) {
        OutlinedTextField(
            value = draft.contactText,
            onValueChange = { value -> onUpdateDraft { it.copy(contactText = value) } },
            label = { Text(stringResource(R.string.ad_contact_label)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
    }

    OutlinedTextField(
        value = draft.promoText,
        onValueChange = { value -> onUpdateDraft { it.copy(promoText = value) } },
        label = { Text(stringResource(R.string.ad_promo_label)) },
        singleLine = true,
        modifier = Modifier
            .fillMaxWidth()
            .testTag(AdTags.PROMO),
    )
    // Sugestões derivadas só dos exemplares selecionados no anúncio (P-06 / FR-021).
    val selectedExemplars = state.draft.items.mapNotNull { item ->
        state.availableExemplars.firstOrNull { it.exemplarId == item.exemplarId }
    }.ifEmpty { listOfNotNull(state.exemplar) }
    val suggestions = AdvertisementRules.suggestionsFor(
        selectedExemplars.map { it.availability },
    )
    Text(
        text = stringResource(R.string.ad_promo_suggestions),
        style = MaterialTheme.typography.labelMedium,
    )
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        suggestions.forEach { suggestion ->
            FilterChip(
                selected = draft.promoText == suggestion,
                onClick = { onUpdateDraft { it.copy(promoText = suggestion) } },
                label = { Text(suggestion) },
            )
        }
    }

    AppActionButton(
        label = stringResource(R.string.ad_prefs_save),
        emphasis = ActionEmphasis.SECONDARY,
        onClick = onOpenPreferences,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .testTag(AdTags.PREFERENCES),
    )
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalFoundationApi::class)
@Composable
private fun StepPreviewAndActions(
    state: AdEditorUiState,
    onUpdateDraft: ((br.com.diecastcollector.domain.model.AdDraft) -> br.com.diecastcollector.domain.model.AdDraft) -> Unit,
) {
    val draft = state.draft
    if (state.kind == AdvertisementKind.INDIVIDUAL) {
        val templates = remember(state.kind) {
            AdvertisementRules.availableTemplates(state.kind)
        }
        val templateScrollState = rememberScrollState()
        val requesters = remember(templates) {
            templates.associateWith { BringIntoViewRequester() }
        }
        LaunchedEffect(Unit) {
            requesters[draft.template]?.bringIntoView()
        }
        Text(
            text = stringResource(R.string.ad_template),
            style = MaterialTheme.typography.labelLarge,
        )
        HorizontalScrollHintBox(
            state = templateScrollState,
            moreStartContentDescription = stringResource(
                R.string.report_composition_grouping_more_start,
            ),
            moreEndContentDescription = stringResource(
                R.string.report_composition_grouping_more_end,
            ),
            fadeWidth = 56.dp,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(templateScrollState),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                templates.forEach { template ->
                    val requester = requesters.getValue(template)
                    FilterChip(
                        selected = draft.template == template,
                        onClick = { onUpdateDraft { it.copy(template = template) } },
                        leadingIcon = { TemplateColorSwatch(template = template) },
                        label = { Text(templateLabel(template)) },
                        modifier = Modifier
                            .bringIntoViewRequester(requester)
                            .testTag(AdTags.TEMPLATE),
                    )
                }
            }
        }
    } else {
        Text(
            text = stringResource(R.string.ad_template) + ": " +
                templateLabel(AdsTemplate.BATCH),
            style = MaterialTheme.typography.bodyMedium,
        )
    }
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(
            text = stringResource(R.string.ad_format),
            style = MaterialTheme.typography.labelLarge,
            modifier = Modifier.align(Alignment.CenterVertically),
        )
        Row(
            modifier = Modifier.align(Alignment.CenterVertically),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            AdsFormat.entries.forEach { format ->
                val isVertical = format == AdsFormat.VERTICAL
                val shortLabel = stringResource(
                    if (isVertical) R.string.ad_format_vertical_short
                    else R.string.ad_format_square_short,
                )
                val fullLabel = stringResource(
                    if (isVertical) R.string.ad_format_vertical
                    else R.string.ad_format_square,
                )
                FilterChip(
                    selected = draft.format == format,
                    onClick = { onUpdateDraft { it.copy(format = format) } },
                    leadingIcon = { FormatAspectIcon(vertical = isVertical) },
                    label = { Text(shortLabel) },
                    modifier = Modifier
                        .semantics { contentDescription = fullLabel }
                        .testTag(AdTags.FORMAT),
                )
            }
        }
    }
}

@Composable
private fun FormatAspectIcon(vertical: Boolean) {
    val tint = LocalContentColor.current
    Box(
        modifier = Modifier.size(16.dp),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(
                    width = if (vertical) 9.dp else 12.dp,
                    height = if (vertical) 14.dp else 12.dp,
                )
                .border(
                    width = 1.5.dp,
                    color = tint,
                    shape = RoundedCornerShape(2.dp),
                ),
        )
    }
}

@Composable
private fun TemplateColorSwatch(template: AdsTemplate) {
    val palette = remember(template) { AdsStyle.palette(template) }
    val borderColor = LocalContentColor.current.copy(alpha = 0.4f)
    Row(
        modifier = Modifier
            .size(14.dp)
            .clip(CircleShape)
            .border(width = 1.dp, color = borderColor, shape = CircleShape),
    ) {
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .background(Color(palette.background)),
        )
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .background(Color(palette.primary)),
        )
    }
}

@Composable
private fun templateLabel(template: AdsTemplate): String = stringResource(
    when (template) {
        AdsTemplate.SPORT -> R.string.ad_tpl_sport
        AdsTemplate.PREMIUM -> R.string.ad_tpl_premium
        AdsTemplate.PROMO -> R.string.ad_tpl_promo
        AdsTemplate.BATCH -> R.string.ad_tpl_batch
        AdsTemplate.MINIMAL -> R.string.ad_tpl_minimal
        AdsTemplate.FUTURISTIC -> R.string.ad_tpl_futuristic
        AdsTemplate.RACING -> R.string.ad_tpl_racing
        AdsTemplate.VINTAGE -> R.string.ad_tpl_vintage
        AdsTemplate.LUXURY -> R.string.ad_tpl_luxury
        AdsTemplate.CATALOG -> R.string.ad_tpl_catalog
    },
)

/** Aviso tonal MD3: mensagem informativa ou de erro junto ao conteúdo (P-18). */
@Composable
private fun TonalMessage(
    title: String?,
    lines: List<String>,
    error: Boolean = true,
) {
    val container = if (error) {
        MaterialTheme.colorScheme.errorContainer
    } else {
        MaterialTheme.colorScheme.secondaryContainer
    }
    val content = if (error) {
        MaterialTheme.colorScheme.onErrorContainer
    } else {
        MaterialTheme.colorScheme.onSecondaryContainer
    }
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = container),
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.Top,
        ) {
            Icon(
                imageVector = if (error) Icons.Filled.Warning else Icons.Filled.Warning,
                contentDescription = null,
                modifier = Modifier.size(24.dp),
                tint = content,
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                if (title != null) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.labelLarge,
                        color = content,
                    )
                }
                lines.forEach { line ->
                    Text(
                        text = line,
                        style = MaterialTheme.typography.bodyMedium,
                        color = content,
                    )
                }
            }
        }
    }
}

@Composable
private fun ErrorsBlock(errors: Set<AdValidationError>) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = stringResource(R.string.ad_errors_title),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.error,
        )
        errors.forEach { error ->
            Text(
                text = "• " + validationLabel(error),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
            )
        }
    }
}

@Composable
internal fun validationLabel(error: AdValidationError): String = stringResource(
    when (error) {
        AdValidationError.PRICE_REQUIRED -> R.string.ad_error_price_required
        AdValidationError.PRICE_INVALID -> R.string.ad_error_price_invalid
        AdValidationError.PRICE_MODE_REQUIRED -> R.string.ad_error_price_mode
        AdValidationError.PAYMENT_REQUIRED -> R.string.ad_error_payment
        AdValidationError.PAYMENT_OTHER_REQUIRED -> R.string.ad_error_other_payment
        AdValidationError.PAYMENT_OTHER_TOO_LONG -> R.string.ad_error_payment_other_long
        AdValidationError.PAYMENT_CONDITION_REQUIRED -> R.string.ad_error_condition
        AdValidationError.PAYMENT_CONDITION_TOO_LONG -> R.string.ad_error_condition_long
        AdValidationError.CONTACT_REQUIRED -> R.string.ad_error_contact_required
        AdValidationError.CONTACT_TOO_LONG -> R.string.ad_error_contact_long
        AdValidationError.PROMO_TOO_LONG -> R.string.ad_error_promo_long
        AdValidationError.PICKUP_CITY_REQUIRED -> R.string.ad_error_pickup_city
        AdValidationError.PICKUP_STATE_REQUIRED -> R.string.ad_error_pickup_state
        AdValidationError.PICKUP_TEXT_TOO_LONG -> R.string.ad_error_pickup_long
        AdValidationError.TEMPLATE_INVALID -> R.string.ad_error_template
        AdValidationError.ITEMS_INVALID -> R.string.ad_error_items
        AdValidationError.BATCH_MIN_ITEMS -> R.string.ad_error_batch_min
        AdValidationError.BATCH_PRICE_REQUIRED -> R.string.ad_error_batch_price
        AdValidationError.BATCH_PRICE_INVALID -> R.string.ad_error_batch_price_invalid
        AdValidationError.ITEM_PRICE_INVALID -> R.string.ad_error_item_price
        AdValidationError.ITEM_QUANTITY_INVALID -> R.string.ad_error_item_quantity
    },
)
