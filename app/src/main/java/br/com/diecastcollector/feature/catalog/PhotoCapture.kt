package br.com.diecastcollector.feature.catalog

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import br.com.diecastcollector.R
import br.com.diecastcollector.domain.model.PhotoAngle
import br.com.diecastcollector.feature.media.readImageBytes
import br.com.diecastcollector.feature.photoeditor.PhotoEditorDialog
import br.com.diecastcollector.feature.photoeditor.PhotoReviewDialog
import br.com.diecastcollector.ui.components.ActionEmphasis
import br.com.diecastcollector.ui.components.CardAction
import br.com.diecastcollector.ui.components.CompactActionRow
import java.io.File
import java.io.InputStream

/** Captura em memória aguardando a decisão da revisão (FR-201). */
private data class PendingCapture(
    val bytes: ByteArray,
    val fromCamera: Boolean,
) {
    override fun equals(other: Any?): Boolean = this === other
    override fun hashCode(): Int = System.identityHashCode(this)
}

/**
 * Captura por câmera e seleção via Photo Picker com revisão e editor integrados
 * (T045/T212 - US2, FR-020, FR-108, FR-201–FR-204).
 *
 * A foto só chega a [onPhotoBytesReceived] depois de "Salvar sem editar" ou de uma edição
 * confirmada. "Tirar novamente"/"Cancelar" descartam a captura — inclusive o temporário da
 * câmera, que antes ficava no cache do aplicativo.
 */
@Composable
public fun PhotoCaptureActions(
    selectedAngle: PhotoAngle,
    onPhotoBytesReceived: (ByteArray, PhotoAngle) -> Unit,
    onPermissionDenied: () -> Unit,
    modifier: Modifier = Modifier,
    openImageStream: ((Uri) -> InputStream?)? = null,
    // Onde a foto não é a ação principal da tela, as duas cápsulas ficam iguais e à esquerda.
    actionsAlignment: Alignment.Horizontal = Alignment.End,
    galleryEmphasis: ActionEmphasis = ActionEmphasis.PRIMARY,
) {
    val context = LocalContext.current
    var pending by remember { mutableStateOf<PendingCapture?>(null) }
    var editing by remember { mutableStateOf<PendingCapture?>(null) }
    var tempCameraUri by remember { mutableStateOf<Uri?>(null) }
    var tempCameraFile by remember { mutableStateOf<File?>(null) }
    // A leitura do conteúdo é assíncrona: o callback só guarda a URI (T629).
    var pendingUri by remember { mutableStateOf<Uri?>(null) }
    var reading by remember { mutableStateOf(false) }
    var readFailed by remember { mutableStateOf(false) }

    // Launcher do Photo Picker do Android (não exige permissões especiais)
    val pickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri: Uri? ->
        uri?.let {
            readFailed = false
            pendingUri = it
        }
    }

    // Launcher da Câmera
    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture(),
    ) { success: Boolean ->
        val uri = tempCameraUri
        if (success && uri != null) {
            readFailed = false
            pendingUri = uri
        } else {
            // Sem captura não há o que ler: o temporário sai agora.
            tempCameraFile?.delete()
            tempCameraFile = null
            tempCameraUri = null
        }
    }

    // Solicitação de permissão de câmera
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { isGranted: Boolean ->
        if (isGranted) {
            val temp = createTempImageFile(context)
            tempCameraFile = temp
            tempCameraUri = uriFor(context, temp)
            cameraLauncher.launch(uriFor(context, temp))
        } else {
            onPermissionDenied()
        }
    }

    fun launchCamera() {
        val hasPermission = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.CAMERA,
        ) == PackageManager.PERMISSION_GRANTED

        if (hasPermission) {
            val temp = createTempImageFile(context)
            tempCameraFile = temp
            tempCameraUri = uriFor(context, temp)
            cameraLauncher.launch(uriFor(context, temp))
        } else {
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    fun launchGallery() {
        pickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
    }

    LaunchedEffect(pendingUri) {
        val uri = pendingUri ?: return@LaunchedEffect
        reading = true
        readFailed = false
        try {
            val bytes = readImageBytes(context.contentResolver, uri, openImageStream)
            pending = PendingCapture(bytes, fromCamera = uri == tempCameraUri)
        } catch (_: Exception) {
            readFailed = true
        } finally {
            // O arquivo temporário só existe para a câmera gravar; a leitura já aconteceu.
            if (uri == tempCameraUri) {
                tempCameraFile?.delete()
                tempCameraFile = null
                tempCameraUri = null
            }
            pendingUri = null
            reading = false
        }
    }

    // Ações compactas da seção 16: cápsulas do tamanho do rótulo.
    // Duas caberem lado a lado em 360 dp; com a fonte em 200% a segunda vai para baixo,
    // sem apertar e sem dividir palavra (FR-4045/FR-4048).
    CompactActionRow(
        modifier = modifier,
        alignment = actionsAlignment,
        actions = listOf(
            CardAction(
                label = stringResource(R.string.photo_gallery),
                onClick = { launchGallery() },
                emphasis = galleryEmphasis,
                enabled = !reading,
            ),
            CardAction(
                label = stringResource(R.string.photo_camera),
                onClick = { launchCamera() },
                emphasis = ActionEmphasis.SECONDARY,
                enabled = !reading,
            ),
        ),
    )

    if (reading) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
        ) {
            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
            Text(stringResource(R.string.media_reading_image))
        }
    }
    if (readFailed) {
        Text(
            text = stringResource(R.string.media_read_error),
            color = MaterialTheme.colorScheme.error,
            style = MaterialTheme.typography.bodyMedium,
        )
    }

    pending?.let { capture ->
        PhotoReviewDialog(
            imageBytes = capture.bytes,
            fromCamera = capture.fromCamera,
            onEdit = {
                editing = capture
                pending = null
            },
            onSave = {
                pending = null
                onPhotoBytesReceived(capture.bytes, selectedAngle)
            },
            onRetake = {
                pending = null
                if (capture.fromCamera) launchCamera() else launchGallery()
            },
            onCancel = { pending = null },
        )
    }

    editing?.let { capture ->
        PhotoEditorDialog(
            sourceKey = "capture-${capture.bytes.contentHashCode()}",
            sourceBytes = capture.bytes,
            onDismiss = { editing = null },
            onSaved = { bytes, edit ->
                editing = null
                // Sem alterações, grava os bytes originais: nenhuma recompressão à toa.
                onPhotoBytesReceived(if (edit.isNeutral) capture.bytes else bytes, selectedAngle)
            },
        )
    }
}


private fun createTempImageFile(context: Context): File =
    File.createTempFile("camera_capture_", ".jpg", context.cacheDir)

private fun uriFor(context: Context, file: File): Uri =
    FileProvider.getUriForFile(
        context,
        "${context.packageName}.fileprovider",
        file,
    )
