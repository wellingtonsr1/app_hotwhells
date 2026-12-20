package br.com.diecastcollector.feature.catalog

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.ui.platform.testTag
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BrokenImage
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.TextButton
import br.com.diecastcollector.ui.components.FilterChip
import br.com.diecastcollector.ui.components.HorizontalScrollHintBox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import br.com.diecastcollector.R
import br.com.diecastcollector.domain.model.PhotoAngle
import br.com.diecastcollector.ui.components.FlowChipGroup
import br.com.diecastcollector.ui.components.LocalWindowSizeClass
import br.com.diecastcollector.ui.components.MediaDialogScaffold
import br.com.diecastcollector.ui.components.isExpanded
import br.com.diecastcollector.ui.components.isMediumOrWider
import coil.compose.AsyncImage
import coil.request.ImageRequest

/** Marcas de teste da grade de fotos (T352). */
public object PhotoGridTags {
    public const val TILE: String = "photo-tile"

    /** Etiqueta do ângulo sobre a miniatura; usada pelo teste de contraste renderizado. */
    public const val ANGLE_BADGE: String = "photo-angle-badge"
}

/**
 * Uma miniatura da grade.
 *
 * `source` é qualquer coisa que o Coil carregue: `File` para foto já gravada pelo
 * `PhotoRepository` e `ByteArray` para captura que ainda não tem exemplar para receber.
 * `pending` só controla o rótulo — não é estado de negócio.
 */
public data class PhotoTile(
    val id: String,
    val angle: PhotoAngle,
    val isPrimary: Boolean,
    val source: Any,
    val pending: Boolean = false,
    /** A foto exibida já é uma versão editada; o original continua recuperável (FR-217). */
    val isEdited: Boolean = false,
)

/**
 * Grade de fotografias por ângulo com indicação e definição de foto principal (T046 - US2,
 * FR-020, FR-021).
 *
 * A grade é construída com `Row`/`Column`, não com `LazyVerticalGrid`: ela é usada dentro
 * de formulários que já rolam, e lista preguiçosa dentro de `verticalScroll` estoura em
 * tempo de execução por receber altura infinita.
 */
@Composable
public fun PhotoGrid(
    photos: List<PhotoTile>,
    onAddPhotoBytes: (ByteArray, PhotoAngle) -> Unit,
    onSetPrimary: (photoId: String) -> Unit,
    onRemovePhoto: (photoId: String) -> Unit,
    onPermissionDenied: () -> Unit,
    modifier: Modifier = Modifier,
    /** Abre o editor para uma foto já gravada; ausente em formulários com capturas pendentes. */
    onEditPhoto: ((PhotoTile) -> Unit)? = null,
    /** Troca o ângulo de uma foto já gravada; ausente em modo somente leitura. */
    onChangeAngle: ((photoId: String, angle: PhotoAngle) -> Unit)? = null,
    /** Ficha somente leitura (spec 024): sem captura, sem editar, sem remover e sem definir principal. */
    readOnly: Boolean = false,
) {
    var selectedAngle by remember { mutableStateOf(PhotoAngle.FRONT) }
    // A sequência 360° tem visualizador próprio e não entra na grade nem no seletor de ângulo.
    val gridPhotos = photos.filterNot { it.angle == PhotoAngle.TURN_360 }
    // Tocar na miniatura abre a foto inteira; o visualizador é local à grade para
    // servir tanto às capturas pendentes quanto às fotos já gravadas.
    var fullScreenIndex by remember { mutableStateOf<Int?>(null) }

    // T349: colunas por classe de janela — 2 no celular, 3 na média e 4 na expandida.
    val windowSizeClass = LocalWindowSizeClass.current
    val photoColumns = when {
        windowSizeClass.isExpanded -> 4
        windowSizeClass.isMediumOrWider -> 3
        else -> 2
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = stringResource(R.string.photo_grid_title),
            style = MaterialTheme.typography.titleMedium,
        )

        // Seletor de ângulo para a próxima foto (FR-020). Exceção justificada à quebra de
        // chips: são 9 ângulos e, quebrando em linhas, o seletor ocuparia mais altura que
        // a própria miniatura; a rolagem horizontal mantém um único gesto. Com fonte a partir
        // de 130% a linha rolável mostrava só dois chips por vez e cortava «Lateral esquerda»,
        // então o grupo passa a quebrar em linhas.
        val fonteAmpliada = LocalDensity.current.fontScale >= 1.3f
        val seletores: @Composable () -> Unit = {
            PhotoAngle.entries.filterNot { it == PhotoAngle.TURN_360 }.forEach { angle ->
                FilterChip(
                    selected = selectedAngle == angle,
                    onClick = { selectedAngle = angle },
                    label = { Text(stringResource(angle.labelRes())) },
                )
            }
        }
        if (fonteAmpliada) {
            FlowChipGroup(horizontalArrangement = Arrangement.spacedBy(6.dp)) { seletores() }
        } else {
            val angleScrollState = rememberScrollState()
            HorizontalScrollHintBox(
                state = angleScrollState,
                moreStartContentDescription = stringResource(
                    R.string.report_composition_grouping_more_start,
                ),
                moreEndContentDescription = stringResource(
                    R.string.report_composition_grouping_more_end,
                ),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(angleScrollState),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    seletores()
                }
            }
        }

        // Ações de captura (câmera ou Photo Picker)
        if (!readOnly) {
            PhotoCaptureActions(
                selectedAngle = selectedAngle,
                onPhotoBytesReceived = onAddPhotoBytes,
                onPermissionDenied = onPermissionDenied,
            )
        }

        if (readOnly && gridPhotos.isEmpty()) {
            Text(
                text = stringResource(R.string.exemplar_photos_empty),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.testTag("photos_empty"),
            )
        }
        val shownPhotos = if (readOnly) gridPhotos.filter { it.angle == selectedAngle } else gridPhotos

        if (shownPhotos.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                shownPhotos.chunked(photoColumns).forEach { rowPhotos ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        rowPhotos.forEach { tile ->
                            PhotoItemCard(
                                tile = tile,
                                onOpen = {
                                    fullScreenIndex = shownPhotos.indexOfFirst { it.id == tile.id }
                                },
                                onSetPrimary = { onSetPrimary(tile.id) },
                                onRemove = { onRemovePhoto(tile.id) },
                                onEdit = if (readOnly) {
                                    null
                                } else {
                                    onEditPhoto
                                        ?.takeIf { !tile.pending }
                                        ?.let { handler -> { handler(tile) } }
                                },
                                modifier = Modifier.weight(1f),
                                readOnly = readOnly,
                            )
                        }
                        if (rowPhotos.size == 1) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }

    fullScreenIndex?.let { index ->
        val shownPhotos = if (readOnly) gridPhotos.filter { it.angle == selectedAngle } else gridPhotos
        PhotoViewerDialog(
            photos = shownPhotos,
            initialIndex = index,
            onDismiss = { fullScreenIndex = null },
            onChangeAngle = if (readOnly) null else onChangeAngle,
        )
    }
}

/**
 * Foto em tamanho cheio, sobre fundo escuro, com deslize entre os ângulos do exemplar.
 *
 * `usePlatformDefaultWidth = false` deixa a imagem usar a tela inteira. O gesto horizontal
 * do pager não fecha o visualizador: fechar fica no X e no botão voltar, para um arrasto
 * lateral nunca encerrar a foto por engano.
 */
@Composable
private fun PhotoViewerDialog(
    photos: List<PhotoTile>,
    initialIndex: Int,
    onDismiss: () -> Unit,
    onChangeAngle: ((photoId: String, angle: PhotoAngle) -> Unit)? = null,
) {
    val context = LocalContext.current
    val pagerState = rememberPagerState(
        initialPage = initialIndex.coerceIn(0, (photos.size - 1).coerceAtLeast(0)),
        pageCount = { photos.size },
    )
    var angleTarget by remember { mutableStateOf<PhotoTile?>(null) }

    // O visualizador usa o contêiner de mídia com `safeDrawing`: em paisagem com recorte
    // de câmera a imagem e o fechar não ficam sob as barras (T350, FR-323).
    MediaDialogScaffold(onDismiss = onDismiss) {
        Box(modifier = Modifier.fillMaxSize()) {
            HorizontalPager(
                state = pagerState,
                modifier = Modifier.fillMaxSize(),
            ) { page ->
                val tile = photos[page]
                var failed by remember(tile.source) { mutableStateOf(false) }
                if (failed) {
                    MissingPhotoPlaceholder(modifier = Modifier.fillMaxSize())
                } else {
                    AsyncImage(
                        model = ImageRequest.Builder(context)
                            .data(tile.source)
                            .crossfade(true)
                            .build(),
                        contentDescription = stringResource(tile.angle.labelRes()),
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(12.dp),
                        onError = { failed = true },
                    )
                }
            }

            val current = photos.getOrNull(pagerState.currentPage)
            if (onChangeAngle != null && current != null && !current.pending) {
                TextButton(
                    onClick = { angleTarget = current },
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(8.dp),
                ) {
                    Text(
                        text = stringResource(R.string.photo_angle_change),
                        color = Color.White,
                    )
                }
            }
            if (current != null) {
                Surface(
                    color = MaterialTheme.colorScheme.scrim.copy(alpha = 0.6f),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 24.dp),
                ) {
                    Text(
                        text = if (photos.size > 1) {
                            stringResource(
                                R.string.photo_viewer_position,
                                stringResource(current.angle.labelRes()),
                                pagerState.currentPage + 1,
                                photos.size,
                            )
                        } else {
                            stringResource(current.angle.labelRes())
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
            }

        }
    }

    angleTarget?.let { tile ->
        ChangeAngleDialog(
            current = tile.angle,
            onDismiss = { angleTarget = null },
            onConfirm = { angle ->
                angleTarget = null
                onChangeAngle?.invoke(tile.id, angle)
            },
        )
    }
}

/** Diálogo com todos os ângulos do giro para trocar o rótulo de uma foto já gravada. */
@Composable
private fun ChangeAngleDialog(
    current: PhotoAngle,
    onDismiss: () -> Unit,
    onConfirm: (PhotoAngle) -> Unit,
) {
    var selected by remember(current) { mutableStateOf(current) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.photo_angle_change_title)) },
        text = {
            FlowChipGroup {
                PhotoAngle.entries.filterNot { it == PhotoAngle.TURN_360 }.forEach { angle ->
                    FilterChip(
                        selected = selected == angle,
                        onClick = { selected = angle },
                        label = { Text(stringResource(angle.labelRes())) },
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onConfirm(selected) },
                enabled = selected != current,
            ) {
                Text(stringResource(R.string.photo_angle_change_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.common_cancel))
            }
        },
    )
}

/** Marcador de foto ausente: recuperável pelo backup manual, nunca "sem foto". */
@Composable
private fun MissingPhotoPlaceholder(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(
            imageVector = Icons.Filled.BrokenImage,
            contentDescription = stringResource(R.string.photo_missing_description),
            tint = MaterialTheme.colorScheme.error,
            modifier = Modifier.size(32.dp),
        )
        Text(
            text = stringResource(R.string.photo_missing),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.error,
        )
    }
}

@Composable
private fun PhotoItemCard(
    tile: PhotoTile,
    onOpen: () -> Unit,
    onSetPrimary: () -> Unit,
    onRemove: () -> Unit,
    onEdit: (() -> Unit)?,
    modifier: Modifier = Modifier,
    readOnly: Boolean = false,
) {
    val context = LocalContext.current
    var failed by remember(tile.source) { mutableStateOf(false) }

    // Ícones repetidos por miniatura: a descrição leva a ação e o alvo (o ângulo), para
    // que o leitor de tela distinga uma foto da outra (FR-4011).
    val angleLabel = stringResource(tile.angle.labelRes())
    val editDescription = stringResource(R.string.photo_edit_action) + " · " + angleLabel
    val primaryDescription = stringResource(R.string.photo_set_primary) + " · " + angleLabel
    val removeDescription = stringResource(R.string.photo_remove) + " · " + angleLabel

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag(PhotoGridTags.TILE)
            // Proporção retrato: as fotos são tiradas com o celular em pé, e o recorte
            // quadrado cortava as laterais do carrinho. 3:4 se mantém em qualquer
            // número de colunas (FR-321/FR-322).
            .aspectRatio(3f / 4f)
            .clickable(onClick = onOpen),
        shape = RoundedCornerShape(8.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            if (failed) {
                // Referência sem arquivo: marcador próprio, distinto de "sem foto"
                // (spec 017, FR-007/FR-008).
                MissingPhotoPlaceholder(modifier = Modifier.fillMaxSize())
            } else {
                AsyncImage(
                    model = ImageRequest.Builder(context)
                        .data(tile.source)
                        .crossfade(true)
                        .build(),
                    contentDescription = stringResource(tile.angle.labelRes()),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                    onError = { failed = true },
                )
            }

            // Badge do ângulo
            Surface(
                color = MaterialTheme.colorScheme.scrim.copy(alpha = 0.6f),
                shape = RoundedCornerShape(bottomEnd = 6.dp),
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .testTag(PhotoGridTags.ANGLE_BADGE),
            ) {
                Text(
                    text = stringResource(tile.angle.labelRes()),
                    style = MaterialTheme.typography.labelSmall,
                    // Branco fixo: a película é preta a 60% nos dois temas. O
                    // `inverseOnSurface` é escuro no tema escuro e sumia sobre a foto.
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                )
            }

            if (tile.pending || tile.isEdited) {
                Surface(
                    color = MaterialTheme.colorScheme.scrim.copy(alpha = 0.6f),
                    shape = RoundedCornerShape(topEnd = 6.dp),
                    modifier = Modifier.align(Alignment.BottomStart),
                ) {
                    Text(
                        text = stringResource(
                            if (tile.pending) R.string.photo_pending else R.string.photo_edit_edited_badge,
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                    )
                }
            }

            // Editar foto já gravada (FR-219); capturas pendentes ainda não têm id salvo.
            if (onEdit != null) {
                Surface(
                    color = MaterialTheme.colorScheme.scrim.copy(alpha = 0.6f),
                    shape = RoundedCornerShape(bottomStart = 6.dp),
                    modifier = Modifier.align(Alignment.TopEnd),
                ) {
                    // Área de toque de 48 dp com o ícone pequeno (T330, FR-324):
                    // o botão de 36 dp ficava abaixo do mínimo e o dedo errava o alvo
                    // sobre a miniatura.
                    IconButton(
                        onClick = onEdit,
                        modifier = Modifier.size(48.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Edit,
                            contentDescription = editDescription,
                            tint = Color.White,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }

            // Badge e botão de foto principal (FR-021) — ocultos na ficha somente leitura.
            if (!readOnly) Row(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .background(
                        color = MaterialTheme.colorScheme.scrim.copy(alpha = 0.6f),
                        shape = RoundedCornerShape(topStart = 8.dp),
                    )
                    .padding(2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(
                    onClick = onSetPrimary,
                    modifier = Modifier.size(48.dp),
                ) {
                    Icon(
                        imageVector = if (tile.isPrimary) Icons.Filled.Star else Icons.Outlined.StarOutline,
                        contentDescription = primaryDescription,
                        tint = if (tile.isPrimary) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            Color.White
                        },
                        modifier = Modifier.size(18.dp),
                    )
                }

                IconButton(
                    onClick = onRemove,
                    modifier = Modifier.size(48.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Delete,
                        contentDescription = removeDescription,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }
}

/** Rótulo pt-BR de cada ângulo; o texto mora em `strings.xml`, não no Kotlin (Art. IV). */
@StringRes
internal fun PhotoAngle.labelRes(): Int = when (this) {
    PhotoAngle.FRONT -> R.string.photo_angle_front
    PhotoAngle.FRONT_RIGHT -> R.string.photo_angle_front_right
    PhotoAngle.FRONT_LEFT -> R.string.photo_angle_front_left
    PhotoAngle.BACK -> R.string.photo_angle_back
    PhotoAngle.BACK_RIGHT -> R.string.photo_angle_back_right
    PhotoAngle.BACK_LEFT -> R.string.photo_angle_back_left
    PhotoAngle.LEFT -> R.string.photo_angle_left
    PhotoAngle.RIGHT -> R.string.photo_angle_right
    PhotoAngle.TOP -> R.string.photo_angle_top
    PhotoAngle.BASE -> R.string.photo_angle_base
    PhotoAngle.PACKAGING -> R.string.photo_angle_packaging
    PhotoAngle.DETAIL -> R.string.photo_angle_detail
    PhotoAngle.TURN_360 -> R.string.photo_angle_turn
}
