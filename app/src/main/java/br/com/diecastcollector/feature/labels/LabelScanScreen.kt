package br.com.diecastcollector.feature.labels

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.hilt.navigation.compose.hiltViewModel
import br.com.diecastcollector.R
import br.com.diecastcollector.domain.label.LabelResolution
import br.com.diecastcollector.feature.media.readImageBytes
import br.com.diecastcollector.ui.components.ActionEmphasis
import br.com.diecastcollector.ui.components.AppActionButton
import java.io.File

/**
 * Leitura de etiqueta (T037, FR-4038, FR-4041, FR-4043, FR-4044, NFR-4007).
 *
 * O campo de digitação fica sempre visível: uma etiqueta danificada não impede encontrar o
 * registro. A foto estática e o ML Kit entram no mesmo caminho de validação do campo.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
public fun LabelScanContent(
    state: LabelScanUiState,
    onTextChange: (String) -> Unit,
    onRead: () -> Unit,
    onOpenExemplar: (String) -> Unit,
    onOpenLocation: (String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    onUseCamera: () -> Unit = {},
    cameraDenied: Boolean = false,
) {
    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.label_scan_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
                    }
                },
            )
        },
    ) { espaco ->
        Column(
            modifier = Modifier
                .padding(espaco)
                .padding(16.dp)
                .fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            OutlinedTextField(
                value = state.text,
                onValueChange = onTextChange,
                label = { Text(stringResource(R.string.label_scan_field)) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("scan_field"),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AppActionButton(
                    label = stringResource(R.string.label_scan_action),
                    emphasis = ActionEmphasis.PRIMARY,
                    onClick = onRead,
                    enabled = state.text.isNotBlank() && !state.reading,
                    loading = state.reading,
                    modifier = Modifier.testTag("scan_action"),
                )
                AppActionButton(
                    label = stringResource(R.string.label_scan_camera),
                    emphasis = ActionEmphasis.SECONDARY,
                    onClick = onUseCamera,
                    enabled = !state.reading,
                    modifier = Modifier.testTag("scan_camera"),
                )
            }
            if (state.reading) {
                Text(
                    text = stringResource(R.string.label_scan_reading),
                    modifier = Modifier.testTag("scan_reading"),
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            if (state.readFailed) {
                Text(
                    text = stringResource(R.string.label_scan_read_failed),
                    modifier = Modifier.testTag("scan_message"),
                    style = MaterialTheme.typography.bodyLarge,
                )
            }
            if (cameraDenied) {
                Text(
                    text = stringResource(R.string.recognition_camera_denied),
                    modifier = Modifier.testTag("scan_camera_denied"),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error,
                )
            }

            val resolucao = state.resolution
            if (resolucao != null) {
                val mensagem = when (resolucao) {
                    is LabelResolution.UnknownLabel -> stringResource(R.string.label_scan_unknown)
                    is LabelResolution.UnsupportedVersion -> stringResource(R.string.label_scan_version)
                    is LabelResolution.MalformedPayload -> stringResource(R.string.label_scan_malformed)
                    is LabelResolution.InvalidCode -> stringResource(R.string.label_scan_invalid_code)
                    is LabelResolution.NotFound -> stringResource(R.string.label_scan_not_found)
                    is LabelResolution.LocationArchived -> stringResource(R.string.label_scan_archived)
                    is LabelResolution.Exemplar, is LabelResolution.Location -> null
                }
                if (mensagem != null) {
                    Text(
                        text = mensagem,
                        modifier = Modifier.testTag("scan_message"),
                        style = MaterialTheme.typography.bodyLarge,
                    )
                }
                when (resolucao) {
                    is LabelResolution.Exemplar -> AppActionButton(
                        label = stringResource(R.string.label_scan_open_exemplar),
                        emphasis = ActionEmphasis.PRIMARY,
                        onClick = { onOpenExemplar(resolucao.id) },
                        modifier = Modifier.testTag("scan_open_exemplar"),
                    )

                    is LabelResolution.Location, is LabelResolution.LocationArchived -> {
                        val id = (resolucao as? LabelResolution.Location)?.id
                            ?: (resolucao as LabelResolution.LocationArchived).id
                        AppActionButton(
                            label = stringResource(R.string.label_scan_open_location),
                            emphasis = ActionEmphasis.PRIMARY,
                            onClick = { onOpenLocation(id) },
                            modifier = Modifier.testTag("scan_open_location"),
                        )
                    }

                    else -> Unit
                }
            }
        }
    }
}

/** Rota da leitura: uma só tela para o QR e para o código digitado. */
@Composable
public fun LabelScanRoute(
    onOpenExemplar: (String) -> Unit,
    onOpenLocation: (String) -> Unit,
    onBack: () -> Unit,
    viewModel: LabelScanViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsState()
    val contexto = LocalContext.current
    var cameraDenied by remember { mutableStateOf(false) }
    var tempCameraUri by remember { mutableStateOf<Uri?>(null) }
    var pendingUri by remember { mutableStateOf<Uri?>(null) }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture(),
    ) { success ->
        val uri = tempCameraUri
        if (success && uri != null) pendingUri = uri
    }
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            cameraDenied = false
            val uri = createLabelTempImageUri(contexto)
            tempCameraUri = uri
            cameraLauncher.launch(uri)
        } else {
            cameraDenied = true
        }
    }

    LaunchedEffect(pendingUri) {
        val uri = pendingUri ?: return@LaunchedEffect
        try {
            viewModel.onImageCaptured(readImageBytes(contexto.contentResolver, uri))
        } catch (_: Exception) {
            viewModel.onImageCaptured(ByteArray(0))
        } finally {
            pendingUri = null
        }
    }

    LabelScanContent(
        state = state,
        onTextChange = viewModel::onTextChange,
        onRead = { viewModel.onRead() },
        onOpenExemplar = onOpenExemplar,
        onOpenLocation = onOpenLocation,
        onBack = onBack,
        onUseCamera = {
            val granted = ContextCompat.checkSelfPermission(
                contexto,
                Manifest.permission.CAMERA,
            ) == PackageManager.PERMISSION_GRANTED
            if (granted) {
                val uri = createLabelTempImageUri(contexto)
                tempCameraUri = uri
                cameraLauncher.launch(uri)
            } else {
                permissionLauncher.launch(Manifest.permission.CAMERA)
            }
        },
        cameraDenied = cameraDenied,
    )
}

private fun createLabelTempImageUri(context: Context): Uri {
    val tempFile = File.createTempFile("label_capture_", ".jpg", context.cacheDir).apply {
        deleteOnExit()
    }
    return FileProvider.getUriForFile(
        context,
        "${context.packageName}.fileprovider",
        tempFile,
    )
}
