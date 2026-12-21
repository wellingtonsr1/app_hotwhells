package br.com.diecastcollector.feature.catalog

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import androidx.exifinterface.media.ExifInterface
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.core.graphics.scale
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableIntState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import br.com.diecastcollector.R
import br.com.diecastcollector.domain.model.Photo
import br.com.diecastcollector.domain.model.PhotoAngle
import br.com.diecastcollector.ui.components.MediaDialogScaffold
import coil.compose.AsyncImage
import coil.imageLoader
import coil.request.ImageRequest
import java.io.ByteArrayOutputStream
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Marcas de teste da visualização 360°. */
public object Spin360Tags {
    public const val STAGE: String = "spin360-stage"
    public const val FRAME: String = "spin360-frame"
    public const val PICK: String = "spin360-pick"
    public const val REMOVE: String = "spin360-remove"
    public const val HINT: String = "spin360-hint"
    public const val AUTO: String = "spin360-auto"
    public const val PREV: String = "spin360-prev"
    public const val NEXT: String = "spin360-next"
}

internal const val SPIN360_MIN_FRAMES: Int = 24
internal const val SPIN360_MAX_FRAMES: Int = 36

/**
 * Fotos já tiradas do exemplar que servem de giro quando não há sequência 360° própria.
 * A ordem segue o giro: frente → frente-direita → lateral direita → traseira-direita →
 * traseira → traseira-esquerda → lateral esquerda → frente-esquerda. Fica no máximo uma
 * foto por ângulo, com preferência pela principal.
 */
internal fun reusableSpinFrames(photos: List<Photo>): List<Photo> {
    val order = listOf(
        PhotoAngle.FRONT,
        PhotoAngle.FRONT_RIGHT,
        PhotoAngle.RIGHT,
        PhotoAngle.BACK_RIGHT,
        PhotoAngle.BACK,
        PhotoAngle.BACK_LEFT,
        PhotoAngle.LEFT,
        PhotoAngle.FRONT_LEFT,
    )
    return order.mapNotNull { angle ->
        photos.firstOrNull { it.angle == angle && it.isPrimary }
            ?: photos.firstOrNull { it.angle == angle }
    }
}

/** Um quadro a cada 10 dp de arrasto: com 24 fotos, uma volta completa em ~240 dp. */
private val SPIN_STEP_DP = 10.dp

/** Duração alvo de uma volta no giro automático, em ms, dividida entre os quadros. */
private const val SPIN_AUTO_TURN_MS = 6000

/** Limites do intervalo entre quadros no giro automático. */
private const val SPIN_AUTO_MIN_STEP_MS = 100L
private const val SPIN_AUTO_MAX_STEP_MS = 1500L

/** Tamanho decodificado de cada quadro na memória: 36 quadros cabem no cache do Coil. */
private const val SPIN_FRAME_PRELOAD_PX = 600
private const val SPIN_FRAME_MAX_EDGE = 1024
private const val SPIN_FRAME_JPEG_QUALITY = 82

/**
 * Visualização 360° por sequência de fotos (teste da opção A).
 *
 * Não usa motor 3D: o arrasto horizontal troca o quadro exibido. As fotos entram pelo
 * seletor do sistema, são reduzidas e gravadas pelo `ImageStore` como fotos comuns do
 * exemplar com o ângulo `TURN_360`, então seguem a mesma pasta, o mesmo backup e a mesma
 * rotina de integridade das demais fotos.
 */
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
internal fun Spin360Dialog(
    frames: List<Photo>,
    existingFrames: List<Photo>,
    filesDir: File,
    saving: Boolean,
    onDismiss: () -> Unit,
    onSaveFrames: (List<ByteArray>) -> Unit,
    onRemoveFrames: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var reading by remember { mutableStateOf(false) }
    var readProgress by remember { mutableStateOf(0 to 0) }
    var selectedCount by remember { mutableStateOf<Int?>(null) }
    var readFailed by remember { mutableStateOf(false) }
    var confirmRemove by remember { mutableStateOf(false) }
    var autoRotate by remember { mutableStateOf(true) }
    val indexState = remember { mutableIntStateOf(0) }
    // Sem sequência própria, o giro usa as fotos já tiradas do exemplar. Com menos de
    // dois ângulos não há giro: a tela continua no estado vazio.
    val reusable = existingFrames.takeIf { it.size >= 2 }.orEmpty()
    val shownFrames = frames.ifEmpty { reusable }
    val shownIndex = indexState.intValue.coerceIn(0, (shownFrames.size - 1).coerceAtLeast(0))

    // Sequência nova (troca ou remoção) volta ao primeiro quadro.
    LaunchedEffect(shownFrames.map { it.id }) { indexState.intValue = 0 }

    val pickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(),
    ) { uris: List<Uri> ->
        if (uris.isEmpty()) return@rememberLauncherForActivityResult
        selectedCount = null
        readFailed = false
        if (uris.size !in SPIN360_MIN_FRAMES..SPIN360_MAX_FRAMES) {
            selectedCount = uris.size
            return@rememberLauncherForActivityResult
        }
        scope.launch {
            reading = true
            readProgress = 0 to uris.size
            try {
                val framesBytes = ArrayList<ByteArray>(uris.size)
                uris.forEachIndexed { index, uri ->
                    readProgress = (index + 1) to uris.size
                    framesBytes += readTurnFrame(context, uri)
                }
                onSaveFrames(framesBytes)
            } catch (_: Exception) {
                readFailed = true
            } finally {
                reading = false
            }
        }
    }

    MediaDialogScaffold(onDismiss = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
        ) {
            Text(
                text = stringResource(R.string.spin360_title),
                style = MaterialTheme.typography.headlineSmall,
                color = Color.White,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(end = 56.dp),
            )
            if (frames.isEmpty() && reusable.isNotEmpty()) {
                Text(
                    text = stringResource(R.string.spin360_using_existing),
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.8f),
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp),
                contentAlignment = Alignment.Center,
            ) {
                if (shownFrames.isEmpty()) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(vertical = 32.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.spin360_empty_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White,
                            textAlign = TextAlign.Center,
                        )
                        Text(
                            text = stringResource(R.string.spin360_empty_body),
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White.copy(alpha = 0.8f),
                            textAlign = TextAlign.Center,
                        )
                    }
                } else {
                    SpinStage(
                        frames = shownFrames,
                        filesDir = filesDir,
                        autoRotate = autoRotate,
                        indexState = indexState,
                    )
                }
            }

            if (shownFrames.size >= 2) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(
                        onClick = {
                            indexState.intValue = (shownIndex - 1 + shownFrames.size) % shownFrames.size
                        },
                        enabled = !reading && !saving,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag(Spin360Tags.PREV),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.ChevronLeft,
                            contentDescription = stringResource(R.string.spin360_prev),
                            tint = Color.White,
                        )
                    }
                    IconButton(
                        onClick = { autoRotate = !autoRotate },
                        enabled = !reading && !saving,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag(Spin360Tags.AUTO),
                    ) {
                        Icon(
                            imageVector = if (autoRotate) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                            contentDescription = stringResource(
                                if (autoRotate) R.string.spin360_pause else R.string.spin360_resume,
                            ),
                            tint = Color.White,
                        )
                    }
                    IconButton(
                        onClick = {
                            indexState.intValue = (shownIndex + 1) % shownFrames.size
                        },
                        enabled = !reading && !saving,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag(Spin360Tags.NEXT),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.ChevronRight,
                            contentDescription = stringResource(R.string.spin360_next),
                            tint = Color.White,
                        )
                    }
                    Text(
                        text = stringResource(R.string.spin360_position, shownIndex + 1, shownFrames.size),
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White.copy(alpha = 0.8f),
                    )
                }
            }

            selectedCount?.let { count ->
                Text(
                    text = stringResource(R.string.spin360_error_count, count),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(bottom = 8.dp),
                )
            }
            if (readFailed) {
                Text(
                    text = stringResource(R.string.spin360_error_read),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(bottom = 8.dp),
                )
            }
            if (reading) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(bottom = 8.dp),
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = Color.White,
                    )
                    Text(
                        text = stringResource(
                            R.string.spin360_reading,
                            readProgress.first.coerceAtLeast(1),
                            readProgress.second.coerceAtLeast(1),
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White,
                    )
                }
            }
            if (saving) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(bottom = 8.dp),
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = Color.White,
                    )
                    Text(
                        text = stringResource(R.string.spin360_saving),
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White,
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                FilledTonalButton(
                    onClick = {
                        selectedCount = null
                        readFailed = false
                        pickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                        )
                    },
                    enabled = !reading && !saving,
                    modifier = Modifier.testTag(Spin360Tags.PICK),
                ) {
                    Text(stringResource(R.string.spin360_add_or_replace))
                }
                if (frames.isNotEmpty()) {
                    TextButton(
                        onClick = { confirmRemove = true },
                        enabled = !reading && !saving,
                        modifier = Modifier.testTag(Spin360Tags.REMOVE),
                    ) {
                        Text(
                            text = stringResource(R.string.spin360_remove),
                            color = Color.White,
                        )
                    }
                }
            }
        }
    }

    if (confirmRemove) {
        AlertDialog(
            onDismissRequest = { confirmRemove = false },
            title = { Text(stringResource(R.string.spin360_remove_title)) },
            text = { Text(stringResource(R.string.spin360_remove_message)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmRemove = false
                        onRemoveFrames()
                    },
                ) {
                    Text(
                        text = stringResource(R.string.spin360_remove_confirm),
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmRemove = false }) {
                    Text(stringResource(R.string.common_cancel))
                }
            },
        )
    }
}

@Composable
private fun SpinStage(
    frames: List<Photo>,
    filesDir: File,
    autoRotate: Boolean,
    indexState: MutableIntState,
) {
    val context = LocalContext.current
    val stepPx = with(LocalDensity.current) { SPIN_STEP_DP.toPx() }
    val currentIndex = indexState.intValue.coerceIn(0, frames.lastIndex)
    var dragging by remember { mutableStateOf(false) }

    // Giro automático: avança um quadro por vez, em velocidade angular constante.
    // O arrasto pausa e retoma o giro.
    LaunchedEffect(autoRotate, dragging, frames.size) {
        if (!autoRotate || dragging || frames.size < 2) return@LaunchedEffect
        val stepMs = (SPIN_AUTO_TURN_MS / frames.size).toLong()
            .coerceIn(SPIN_AUTO_MIN_STEP_MS, SPIN_AUTO_MAX_STEP_MS)
        while (true) {
            delay(stepMs)
            indexState.intValue = (indexState.intValue + 1) % frames.size
        }
    }

    // Pré-carrega todos os quadros no cache de memória para o arrasto não piscar.
    LaunchedEffect(frames) {
        frames.forEach { frame ->
            context.imageLoader.enqueue(
                spinImageRequest(context, File(filesDir, frame.path)),
            )
        }
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(1f)
            .clip(RoundedCornerShape(16.dp))
            .background(Color.Black.copy(alpha = 0.35f))
            .testTag(Spin360Tags.STAGE)
            .pointerInput(frames.size, stepPx) {
                var accumulated = 0f
                detectHorizontalDragGestures(
                    onDragStart = { dragging = true },
                    onDragEnd = { dragging = false },
                    onDragCancel = { dragging = false },
                ) { change, dragAmount ->
                    change.consume()
                    var current = indexState.intValue
                    var acc = accumulated + dragAmount
                    while (acc >= stepPx) {
                        current = (current + 1) % frames.size
                        acc -= stepPx
                    }
                    while (acc <= -stepPx) {
                        current = (current - 1 + frames.size) % frames.size
                        acc += stepPx
                    }
                    indexState.intValue = current
                    accumulated = acc
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        val frame = frames[currentIndex]
        AsyncImage(
            model = spinImageRequest(context, File(filesDir, frame.path)),
            contentDescription = stringResource(
                R.string.spin360_frame_description,
                currentIndex + 1,
                frames.size,
            ),
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .fillMaxSize()
                .padding(8.dp)
                .testTag(Spin360Tags.FRAME),
        )
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(start = 12.dp, end = 12.dp, bottom = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Surface(
                color = MaterialTheme.colorScheme.scrim.copy(alpha = 0.6f),
                shape = RoundedCornerShape(8.dp),
            ) {
                Text(
                    text = stringResource(R.string.spin360_hint),
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White,
                    modifier = Modifier
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                        .testTag(Spin360Tags.HINT),
                )
            }
        }
    }
}

private fun spinImageRequest(context: Context, file: File): ImageRequest =
    ImageRequest.Builder(context)
        .data(file)
        .size(SPIN_FRAME_PRELOAD_PX)
        .crossfade(false)
        .build()

/**
 * Lê uma foto da galeria, aplica a orientação do EXIF, reduz para caber em 1024 px e
 * recodifica em JPEG. O `ImageStore` faz a compressão final e grava o arquivo.
 *
 * Uma foto de cada vez entra na memória: 36 originais de câmera não precisam caber juntos.
 */
private suspend fun readTurnFrame(context: Context, uri: Uri): ByteArray = withContext(Dispatchers.IO) {
    val resolver = context.contentResolver
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        ?: error("Falha ao ler a foto.")
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) error("Arquivo não é uma imagem válida.")

    val orientation = runCatching {
        resolver.openInputStream(uri)?.use { stream ->
            ExifInterface(stream).getAttributeInt(
                ExifInterface.TAG_ORIENTATION,
                ExifInterface.ORIENTATION_NORMAL,
            )
        } ?: ExifInterface.ORIENTATION_NORMAL
    }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)

    var sample = 1
    while (
        bounds.outWidth / (sample * 2) >= SPIN_FRAME_MAX_EDGE &&
        bounds.outHeight / (sample * 2) >= SPIN_FRAME_MAX_EDGE
    ) {
        sample *= 2
    }
    val options = BitmapFactory.Options().apply { inSampleSize = sample }
    val decoded = resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, options) }
        ?: error("Falha ao ler a foto.")

    val matrix = orientationMatrix(orientation)
    val oriented = if (matrix != null) {
        Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, matrix, true).also {
            if (it !== decoded) decoded.recycle()
        }
    } else {
        decoded
    }

    val longest = maxOf(oriented.width, oriented.height)
    val scaled = if (longest > SPIN_FRAME_MAX_EDGE) {
        val ratio = SPIN_FRAME_MAX_EDGE.toFloat() / longest
        oriented.scale(
            (oriented.width * ratio).toInt().coerceAtLeast(1),
            (oriented.height * ratio).toInt().coerceAtLeast(1),
            filter = true,
        ).also {
            if (it !== oriented) oriented.recycle()
        }
    } else {
        oriented
    }

    try {
        ByteArrayOutputStream().use { output ->
            if (!scaled.compress(Bitmap.CompressFormat.JPEG, SPIN_FRAME_JPEG_QUALITY, output)) {
                error("Falha ao codificar a foto.")
            }
            val bytes = output.toByteArray()
            if (bytes.isEmpty()) error("A imagem está vazia.")
            bytes
        }
    } finally {
        scaled.recycle()
    }
}

private fun orientationMatrix(orientation: Int): Matrix? = when (orientation) {
    ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> Matrix().apply { setScale(-1f, 1f) }
    ExifInterface.ORIENTATION_ROTATE_180 -> Matrix().apply { setRotate(180f) }
    ExifInterface.ORIENTATION_FLIP_VERTICAL -> Matrix().apply {
        setRotate(180f)
        postScale(-1f, 1f)
    }
    ExifInterface.ORIENTATION_TRANSPOSE -> Matrix().apply {
        setRotate(90f)
        postScale(-1f, 1f)
    }
    ExifInterface.ORIENTATION_ROTATE_90 -> Matrix().apply { setRotate(90f) }
    ExifInterface.ORIENTATION_TRANSVERSE -> Matrix().apply {
        setRotate(-90f)
        postScale(-1f, 1f)
    }
    ExifInterface.ORIENTATION_ROTATE_270 -> Matrix().apply { setRotate(-90f) }
    else -> null
}
