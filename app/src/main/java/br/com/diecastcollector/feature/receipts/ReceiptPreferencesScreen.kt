package br.com.diecastcollector.feature.receipts

import android.graphics.BitmapFactory
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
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
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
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
import br.com.diecastcollector.ui.components.SubscreenTopBar

/**
 * Ajustes → Comprovantes (SPEC 040, ui-contract.md).
 *
 * Formato preferido, identidade opcional, logotipo validado e padrões de exibição.
 * Coluna única com rolagem; nenhum campo obrigatório.
 */
@Composable
public fun ReceiptPreferencesScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ReceiptPreferencesViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsState()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val logoLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia(),
    ) { uri -> uri?.let { viewModel.onLogoSelected(readLogo(context, it)) } }

    val messageText = state.message?.text() ?: state.error?.text()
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
                title = stringResource(R.string.receipt_preferences_title),
                onBack = onBack,
                backContentDescription = stringResource(R.string.receipt_action_back),
            ) {
                HelpTopBarAction()
            }
            FormColumn(
                modifier = Modifier.weight(1f),
                scrollable = true,
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Text(
                    text = stringResource(R.string.receipt_preferences_format),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.semantics { heading() },
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AppActionButton(
                        label = stringResource(R.string.receipt_format_pdf),
                        emphasis = if (state.format == ReceiptFormat.PDF) ActionEmphasis.PRIMARY else ActionEmphasis.SECONDARY,
                        onClick = { viewModel.onFormatChange(ReceiptFormat.PDF) },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag(ReceiptTags.FORMAT_PDF),
                    )
                    AppActionButton(
                        label = stringResource(R.string.receipt_format_png),
                        emphasis = if (state.format == ReceiptFormat.PNG) ActionEmphasis.PRIMARY else ActionEmphasis.SECONDARY,
                        onClick = { viewModel.onFormatChange(ReceiptFormat.PNG) },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag(ReceiptTags.FORMAT_PNG),
                    )
                }
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.receipt_preferences_identity),
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.semantics { heading() },
                        )
                        Text(
                            text = stringResource(R.string.receipt_preferences_identity_hint),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        OutlinedTextField(
                            value = state.identity.displayName.orEmpty(),
                            onValueChange = { viewModel.onIdentityChange(state.identity.copy(displayName = it)) },
                            label = { Text(stringResource(R.string.receipt_identity_display_name)) },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag(ReceiptTags.IDENTITY_DISPLAY_NAME),
                        )
                        OutlinedTextField(
                            value = state.identity.collectionName.orEmpty(),
                            onValueChange = { viewModel.onIdentityChange(state.identity.copy(collectionName = it)) },
                            label = { Text(stringResource(R.string.receipt_identity_collection_name)) },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag(ReceiptTags.IDENTITY_COLLECTION_NAME),
                        )
                        OutlinedTextField(
                            value = state.identity.alias.orEmpty(),
                            onValueChange = { viewModel.onIdentityChange(state.identity.copy(alias = it)) },
                            label = { Text(stringResource(R.string.receipt_identity_alias)) },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag(ReceiptTags.IDENTITY_ALIAS),
                        )
                        Text(
                            text = stringResource(R.string.receipt_preferences_logo),
                            style = MaterialTheme.typography.titleSmall,
                        )
                        Text(
                            text = stringResource(R.string.receipt_preferences_logo_hint),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        AppActionButton(
                            label = stringResource(R.string.receipt_identity_logo_select),
                            emphasis = ActionEmphasis.SECONDARY,
                            onClick = {
                                logoLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                                )
                            },
                            modifier = Modifier.testTag(ReceiptTags.SETTINGS_LOGO),
                        )
                        if (state.logo != null) {
                            Text(
                                text = stringResource(R.string.receipt_preferences_logo_selected),
                                style = MaterialTheme.typography.bodySmall,
                            )
                            AppActionButton(
                                label = stringResource(R.string.receipt_identity_logo_remove),
                                emphasis = ActionEmphasis.TERTIARY,
                                onClick = { viewModel.onLogoSelected(null) },
                            )
                        }
                    }
                }
                Text(
                    text = stringResource(R.string.receipt_preferences_defaults),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.semantics { heading() },
                )
                val options = state.options
                SettingsOptionSwitch(
                    label = stringResource(R.string.receipt_option_photos),
                    checked = options.includePhotos,
                    tag = ReceiptTags.OPTION_PHOTOS,
                    onChange = { viewModel.onOptionsChange(options.copy(includePhotos = it)) },
                )
                SettingsOptionSwitch(
                    label = stringResource(R.string.receipt_option_values),
                    checked = options.includeValues,
                    tag = ReceiptTags.OPTION_VALUES,
                    onChange = { viewModel.onOptionsChange(options.copy(includeValues = it)) },
                )
                SettingsOptionSwitch(
                    label = stringResource(R.string.receipt_option_participants),
                    checked = options.includeParticipants,
                    tag = ReceiptTags.OPTION_PARTICIPANTS,
                    onChange = { viewModel.onOptionsChange(options.copy(includeParticipants = it)) },
                )
                SettingsOptionSwitch(
                    label = stringResource(R.string.receipt_option_notes),
                    checked = options.includeNotes,
                    tag = ReceiptTags.OPTION_NOTES,
                    onChange = { viewModel.onOptionsChange(options.copy(includeNotes = it)) },
                )
                SettingsOptionSwitch(
                    label = stringResource(R.string.receipt_option_app_branding),
                    checked = options.includeAppBranding,
                    tag = ReceiptTags.OPTION_APP_BRANDING,
                    onChange = { viewModel.onOptionsChange(options.copy(includeAppBranding = it)) },
                )
                var showDetails by remember { mutableStateOf(false) }
                AppActionButton(
                    label = stringResource(R.string.receipt_details_title),
                    emphasis = ActionEmphasis.TERTIARY,
                    onClick = { showDetails = !showDetails },
                )
                if (showDetails) {
                    SettingsOptionSwitch(
                        label = stringResource(R.string.receipt_option_manufacturer_code),
                        checked = options.includeManufacturerCode,
                        tag = ReceiptTags.OPTION_MANUFACTURER_CODE,
                        onChange = { viewModel.onOptionsChange(options.copy(includeManufacturerCode = it)) },
                    )
                    SettingsOptionSwitch(
                        label = stringResource(R.string.receipt_option_series),
                        checked = options.includeSeries,
                        tag = ReceiptTags.OPTION_SERIES,
                        onChange = { viewModel.onOptionsChange(options.copy(includeSeries = it)) },
                    )
                    SettingsOptionSwitch(
                        label = stringResource(R.string.receipt_option_scale),
                        checked = options.includeScale,
                        tag = ReceiptTags.OPTION_SCALE,
                        onChange = { viewModel.onOptionsChange(options.copy(includeScale = it)) },
                    )
                    SettingsOptionSwitch(
                        label = stringResource(R.string.receipt_option_color),
                        checked = options.includeColor,
                        tag = ReceiptTags.OPTION_COLOR,
                        onChange = { viewModel.onOptionsChange(options.copy(includeColor = it)) },
                    )
                    SettingsOptionSwitch(
                        label = stringResource(R.string.receipt_option_variant),
                        checked = options.includeVariant,
                        tag = ReceiptTags.OPTION_VARIANT,
                        onChange = { viewModel.onOptionsChange(options.copy(includeVariant = it)) },
                    )
                    SettingsOptionSwitch(
                        label = stringResource(R.string.receipt_option_condition),
                        checked = options.includeCondition,
                        tag = ReceiptTags.OPTION_CONDITION,
                        onChange = { viewModel.onOptionsChange(options.copy(includeCondition = it)) },
                    )
                }
                AppActionButton(
                    label = stringResource(R.string.receipt_preferences_save),
                    emphasis = ActionEmphasis.PRIMARY,
                    onClick = viewModel::onSave,
                    enabled = !state.working,
                    loading = state.working,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag(ReceiptTags.SETTINGS_SAVE),
                )
            }
        }
    }
}

@Composable
private fun SettingsOptionSwitch(
    label: String,
    checked: Boolean,
    tag: String,
    onChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text = label, style = MaterialTheme.typography.bodyMedium)
        Switch(
            checked = checked,
            onCheckedChange = onChange,
            modifier = Modifier
                .testTag(tag)
                .semantics { contentDescription = label },
        )
    }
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
