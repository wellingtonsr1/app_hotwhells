package br.com.diecastcollector.feature.receipts

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.foundation.selection.toggleable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import br.com.diecastcollector.R
import br.com.diecastcollector.domain.model.ReceiptFormat
import br.com.diecastcollector.domain.model.ReceiptIdentity
import br.com.diecastcollector.domain.model.ReceiptLogo
import br.com.diecastcollector.domain.model.ReceiptOptions
import br.com.diecastcollector.ui.components.ActionEmphasis
import br.com.diecastcollector.ui.components.AppActionButton
import br.com.diecastcollector.ui.components.FormColumn
import br.com.diecastcollector.ui.components.HelpTopBarAction
import br.com.diecastcollector.ui.components.LocalWindowSizeClass
import br.com.diecastcollector.ui.components.SubscreenTopBar
import br.com.diecastcollector.ui.components.isExpanded
import java.io.File

/**
 * Pré-visualização, ajustes e emissão do comprovante (SPEC 040, ui-contract.md).
 *
 * Layout adaptativo: coluna única em compacta/média; dois painéis (ajustes + prévia) na
 * expandida. Documento/prévia sempre em fundo claro. Nenhuma regra de negócio aqui.
 */
@Composable
public fun ReceiptPreviewScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ReceiptPreviewViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsState()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val expanded = LocalWindowSizeClass.current.isExpanded
    val printAvailable = remember { ReceiptPrint.isAvailable(context) }

    val pdfLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/pdf"),
    ) { uri -> viewModel.onPdfDestinationSelected(uri) }

    val logoLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia(),
    ) { uri -> uri?.let { selected -> viewModel.onLogoSelected(readLogo(context, selected)) } }

    // Android 8–9: PNG na galeria exige WRITE e READ_EXTERNAL_STORAGE (FR-744, FR-759).
    // Desde o Android 8 cada permissão é concedida individualmente, e a gravação em
    // Pictures exige as duas (validado no emulador API 26).
    val pngPermissions = arrayOf(
        Manifest.permission.WRITE_EXTERNAL_STORAGE,
        Manifest.permission.READ_EXTERNAL_STORAGE,
    )
    val pngPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) { result ->
        if (pngPermissions.all { result[it] == true }) {
            viewModel.onAction(ReceiptAction.SAVE)
        } else {
            viewModel.onPngPermissionDenied()
        }
    }
    val saveWithPermission: () -> Unit = {
        val needsPermission = state.format == ReceiptFormat.PNG &&
            Build.VERSION.SDK_INT < Build.VERSION_CODES.Q &&
            pngPermissions.any {
                ContextCompat.checkSelfPermission(context, it) != PackageManager.PERMISSION_GRANTED
            }
        if (needsPermission) {
            pngPermissionLauncher.launch(pngPermissions)
        } else {
            viewModel.onAction(ReceiptAction.SAVE)
        }
    }

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                is ReceiptDeliveryEvent.LaunchPdfSave -> pdfLauncher.launch(event.suggestedName)
                is ReceiptDeliveryEvent.ShareFiles -> {
                    ReceiptShareLauncher.share(
                        context = context,
                        files = event.files.map { File(it) },
                        mimeType = event.mimeType,
                        chooserTitle = context.getString(R.string.receipt_share_chooser),
                    )
                }
                is ReceiptDeliveryEvent.PrintPdf -> {
                    ReceiptPrint.print(context, File(event.file), event.jobName)
                }
            }
        }
    }

    val messageText = state.feedback?.text() ?: state.error?.text()
    LaunchedEffect(messageText) {
        messageText?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.onMessageShown()
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            SubscreenTopBar(
                title = stringResource(R.string.receipt_title),
                onBack = onBack,
                backContentDescription = stringResource(R.string.receipt_action_back),
                modifier = Modifier.testTag(ReceiptTags.ACTION_BACK),
            ) {
                HelpTopBarAction()
            }

            when {
                state.loading && !state.ready -> Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    CircularProgressIndicator(modifier = Modifier.testTag(ReceiptTags.PROGRESS))
                    Text(
                        text = stringResource(R.string.receipt_loading),
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(top = 12.dp),
                    )
                }
                !state.eligible -> Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        text = state.blockedMessage?.text()
                            ?: stringResource(R.string.receipt_error_not_found),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier
                            .testTag(ReceiptTags.ERROR)
                            .semantics { liveRegion = LiveRegionMode.Polite },
                    )
                }
                else -> {
                    val controls: @Composable () -> Unit = {
                        ReceiptControls(
                            state = state,
                            modifier = Modifier.testTag(ReceiptTags.PREVIEW),
                            onFormat = viewModel::onFormatChange,
                            onOptions = viewModel::onOptionsChange,
                            onIdentity = viewModel::onIdentityChange,
                            onPickLogo = {
                                logoLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                                )
                            },
                            onRemoveLogo = { viewModel.onLogoSelected(null) },
                            summary = viewModel.accessibleSummary(),
                        )
                    }
                    val preview: @Composable () -> Unit = {
                        ReceiptPreviewPane(state = state)
                    }
                    if (expanded) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                        ) {
                            FormColumn(
                                modifier = Modifier.weight(1f),
                                scrollable = true,
                                contentPadding = PaddingValues(bottom = 24.dp),
                            ) { controls() }
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .verticalScroll(rememberScrollState())
                                    .padding(bottom = 24.dp),
                            ) { preview() }
                        }
                    } else {
                        FormColumn(
                            modifier = Modifier.weight(1f),
                            scrollable = true,
                            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp),
                        ) {
                            preview()
                            controls()
                        }
                    }

                    ReceiptActions(
                        state = state,
                        printAvailable = printAvailable,
                        onSave = saveWithPermission,
                        onShare = { viewModel.onAction(ReceiptAction.SHARE) },
                        onPrint = { viewModel.onAction(ReceiptAction.PRINT) },
                        onRetry = viewModel::onRetry,
                    )
                }
            }
        }
    }
}

@Composable
private fun ReceiptPreviewPane(state: ReceiptPreviewUiState) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (state.working) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .testTag(ReceiptTags.PROGRESS)
                    .semantics { liveRegion = LiveRegionMode.Polite },
            ) {
                CircularProgressIndicator()
                Text(
                    text = stringResource(R.string.receipt_generating),
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }
        if (state.legacy) {
            Text(
                text = stringResource(R.string.receipt_legacy_notice),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.testTag(ReceiptTags.LEGACY_NOTICE),
            )
        }
        Text(
            text = stringResource(
                if (state.options.includeValues) {
                    R.string.receipt_summary_values_included
                } else {
                    R.string.receipt_summary_values_hidden
                },
            ),
            style = MaterialTheme.typography.labelLarge,
        )
        Text(
            text = stringResource(
                if (state.options.includeParticipants) {
                    R.string.receipt_summary_participants_included
                } else {
                    R.string.receipt_summary_participants_hidden
                },
            ),
            style = MaterialTheme.typography.labelLarge,
        )
        Text(
            text = stringResource(R.string.receipt_summary_disclaimer),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        state.previewFiles.forEachIndexed { index, path ->
            val bitmap = remember(path) {
                runCatching { BitmapFactory.decodeFile(path)?.asImageBitmap() }.getOrNull()
            }
            val description = stringResource(
                if (state.format == ReceiptFormat.PNG) {
                    R.string.receipt_preview_part_description
                } else {
                    R.string.receipt_preview_page_description
                },
                index + 1,
                state.previewFiles.size,
            )
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag(ReceiptTags.previewPage(index + 1))
                    .semantics { contentDescription = description },
            ) {
                if (bitmap != null) {
                    Image(
                        bitmap = bitmap,
                        contentDescription = description,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }
}

@Composable
private fun ReceiptControls(
    state: ReceiptPreviewUiState,
    modifier: Modifier,
    onFormat: (ReceiptFormat) -> Unit,
    onOptions: (ReceiptOptions) -> Unit,
    onIdentity: (ReceiptIdentity) -> Unit,
    onPickLogo: () -> Unit,
    onRemoveLogo: () -> Unit,
    summary: String,
) {
    var showDetails by remember { mutableStateOf(false) }
    var showPersonalize by remember { mutableStateOf(false) }
    var showSummary by remember { mutableStateOf(false) }
    val options = state.options
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (state.displayCode.isNotBlank()) {
            val codeLabel = if (state.revisionNumber > 1) {
                "${state.displayCode} · rev. ${state.revisionNumber}"
            } else {
                state.displayCode
            }
            Text(
                text = codeLabel,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
            )
        }
        Text(
            text = stringResource(R.string.receipt_options_title),
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.semantics { heading() },
        )
        Text(
            text = stringResource(R.string.receipt_format_title),
            style = MaterialTheme.typography.labelLarge,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AppActionButton(
                label = stringResource(R.string.receipt_format_pdf),
                emphasis = if (state.format == ReceiptFormat.PDF) ActionEmphasis.PRIMARY else ActionEmphasis.SECONDARY,
                onClick = { onFormat(ReceiptFormat.PDF) },
                enabled = !state.working,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag(ReceiptTags.FORMAT_PDF),
            )
            AppActionButton(
                label = stringResource(R.string.receipt_format_png),
                emphasis = if (state.format == ReceiptFormat.PNG) ActionEmphasis.PRIMARY else ActionEmphasis.SECONDARY,
                onClick = { onFormat(ReceiptFormat.PNG) },
                enabled = !state.working,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag(ReceiptTags.FORMAT_PNG),
            )
        }
        Text(
            text = stringResource(R.string.receipt_display_title),
            style = MaterialTheme.typography.labelLarge,
        )
        OptionSwitch(
            label = stringResource(R.string.receipt_option_photos),
            checked = options.includePhotos,
            tag = ReceiptTags.OPTION_PHOTOS,
            enabled = !state.working,
            onChange = { onOptions(options.copy(includePhotos = it)) },
        )
        OptionSwitch(
            label = stringResource(R.string.receipt_option_values),
            checked = options.includeValues,
            tag = ReceiptTags.OPTION_VALUES,
            enabled = !state.working,
            onChange = { onOptions(options.copy(includeValues = it)) },
        )
        OptionSwitch(
            label = stringResource(R.string.receipt_option_participants),
            checked = options.includeParticipants,
            tag = ReceiptTags.OPTION_PARTICIPANTS,
            enabled = !state.working,
            onChange = { onOptions(options.copy(includeParticipants = it)) },
        )
        OptionSwitch(
            label = stringResource(R.string.receipt_option_notes),
            checked = options.includeNotes,
            tag = ReceiptTags.OPTION_NOTES,
            enabled = !state.working,
            onChange = { onOptions(options.copy(includeNotes = it)) },
        )
        OptionSwitch(
            label = stringResource(R.string.receipt_option_app_branding),
            checked = options.includeAppBranding,
            tag = ReceiptTags.OPTION_APP_BRANDING,
            enabled = !state.working,
            onChange = { onOptions(options.copy(includeAppBranding = it)) },
        )
        AppActionButton(
            label = stringResource(R.string.receipt_details_title),
            emphasis = ActionEmphasis.TERTIARY,
            onClick = { showDetails = !showDetails },
            enabled = !state.working,
        )
        if (showDetails) {
            OptionSwitch(
                label = stringResource(R.string.receipt_option_manufacturer_code),
                checked = options.includeManufacturerCode,
                tag = ReceiptTags.OPTION_MANUFACTURER_CODE,
                enabled = !state.working,
                onChange = { onOptions(options.copy(includeManufacturerCode = it)) },
            )
            OptionSwitch(
                label = stringResource(R.string.receipt_option_series),
                checked = options.includeSeries,
                tag = ReceiptTags.OPTION_SERIES,
                enabled = !state.working,
                onChange = { onOptions(options.copy(includeSeries = it)) },
            )
            OptionSwitch(
                label = stringResource(R.string.receipt_option_scale),
                checked = options.includeScale,
                tag = ReceiptTags.OPTION_SCALE,
                enabled = !state.working,
                onChange = { onOptions(options.copy(includeScale = it)) },
            )
            OptionSwitch(
                label = stringResource(R.string.receipt_option_color),
                checked = options.includeColor,
                tag = ReceiptTags.OPTION_COLOR,
                enabled = !state.working,
                onChange = { onOptions(options.copy(includeColor = it)) },
            )
            OptionSwitch(
                label = stringResource(R.string.receipt_option_variant),
                checked = options.includeVariant,
                tag = ReceiptTags.OPTION_VARIANT,
                enabled = !state.working,
                onChange = { onOptions(options.copy(includeVariant = it)) },
            )
            OptionSwitch(
                label = stringResource(R.string.receipt_option_condition),
                checked = options.includeCondition,
                tag = ReceiptTags.OPTION_CONDITION,
                enabled = !state.working,
                onChange = { onOptions(options.copy(includeCondition = it)) },
            )
        }
        AppActionButton(
            label = stringResource(R.string.receipt_personalize_title),
            emphasis = ActionEmphasis.TERTIARY,
            onClick = { showPersonalize = !showPersonalize },
            enabled = !state.working,
        )
        if (showPersonalize) {
            Text(
                text = stringResource(R.string.receipt_identity_optional_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            ReceiptTextField(
                label = stringResource(R.string.receipt_identity_display_name),
                value = state.identity.displayName.orEmpty(),
                tag = ReceiptTags.IDENTITY_DISPLAY_NAME,
                onChange = { onIdentity(state.identity.copy(displayName = it)) },
                enabled = !state.working,
            )
            ReceiptTextField(
                label = stringResource(R.string.receipt_identity_collection_name),
                value = state.identity.collectionName.orEmpty(),
                tag = ReceiptTags.IDENTITY_COLLECTION_NAME,
                onChange = { onIdentity(state.identity.copy(collectionName = it)) },
                enabled = !state.working,
            )
            ReceiptTextField(
                label = stringResource(R.string.receipt_identity_alias),
                value = state.identity.alias.orEmpty(),
                tag = ReceiptTags.IDENTITY_ALIAS,
                onChange = { onIdentity(state.identity.copy(alias = it)) },
                enabled = !state.working,
            )
            AppActionButton(
                label = stringResource(R.string.receipt_identity_logo_select),
                emphasis = ActionEmphasis.SECONDARY,
                onClick = onPickLogo,
                enabled = !state.working,
                modifier = Modifier.testTag(ReceiptTags.IDENTITY_LOGO),
            )
            if (state.logo != null) {
                AppActionButton(
                    label = stringResource(R.string.receipt_identity_logo_remove),
                    emphasis = ActionEmphasis.TERTIARY,
                    onClick = onRemoveLogo,
                    enabled = !state.working,
                )
            }
        }
        AppActionButton(
            label = stringResource(R.string.receipt_content_summary),
            emphasis = ActionEmphasis.TERTIARY,
            onClick = { showSummary = !showSummary },
        )
        if (showSummary) {
            Text(
                text = summary,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.testTag(ReceiptTags.PREVIEW_SUMMARY),
            )
        }
    }
}

@Composable
private fun ReceiptActions(
    state: ReceiptPreviewUiState,
    printAvailable: Boolean,
    onSave: () -> Unit,
    onShare: () -> Unit,
    onPrint: () -> Unit,
    onRetry: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (state.error != null) {
            Text(
                text = state.error.text(),
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier
                    .testTag(ReceiptTags.ERROR)
                    .semantics { liveRegion = LiveRegionMode.Polite },
            )
            if (!state.ready && state.eligible) {
                AppActionButton(
                    label = stringResource(R.string.receipt_action_retry),
                    emphasis = ActionEmphasis.SECONDARY,
                    onClick = onRetry,
                    enabled = !state.working,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag(ReceiptTags.RETRY),
                )
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AppActionButton(
                label = stringResource(R.string.receipt_action_save),
                emphasis = ActionEmphasis.PRIMARY,
                onClick = onSave,
                enabled = state.ready && !state.working,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag(ReceiptTags.ACTION_SAVE),
            )
            AppActionButton(
                label = stringResource(R.string.receipt_action_share),
                emphasis = ActionEmphasis.SECONDARY,
                onClick = onShare,
                enabled = state.ready && !state.working,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag(ReceiptTags.ACTION_SHARE),
            )
        }
        if (printAvailable) {
            AppActionButton(
                label = stringResource(R.string.receipt_action_print),
                emphasis = ActionEmphasis.SECONDARY,
                onClick = onPrint,
                enabled = state.ready && !state.working,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag(ReceiptTags.ACTION_PRINT),
            )
        }
    }
}

@Composable
private fun OptionSwitch(
    label: String,
    checked: Boolean,
    tag: String,
    enabled: Boolean,
    onChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .testTag(tag)
            .toggleable(
                value = checked,
                enabled = enabled,
                role = Role.Switch,
                onValueChange = onChange,
            )
            .semantics { contentDescription = label },
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text = label, style = MaterialTheme.typography.bodyMedium)
        Switch(
            checked = checked,
            onCheckedChange = null,
            enabled = enabled,
        )
    }
}

@Composable
private fun ReceiptTextField(
    label: String,
    value: String,
    tag: String,
    enabled: Boolean,
    onChange: (String) -> Unit,
) {
    androidx.compose.material3.OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label) },
        enabled = enabled,
        singleLine = true,
        modifier = Modifier
            .fillMaxWidth()
            .testTag(tag),
    )
}

private fun readLogo(context: android.content.Context, uri: android.net.Uri): ReceiptLogo? =
    runCatching {
        val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            ?: return null
        val mime = context.contentResolver.getType(uri) ?: "image/png"
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        ReceiptLogo(
            bytes = bytes,
            mimeType = mime,
            width = bounds.outWidth,
            height = bounds.outHeight,
        )
    }.getOrNull()
