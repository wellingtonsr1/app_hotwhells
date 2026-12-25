package br.com.diecastcollector.feature.showcase

import android.app.Activity
import br.com.diecastcollector.ui.components.AppActionButton
import br.com.diecastcollector.ui.components.ActionEmphasis
import android.content.Context
import android.content.ContextWrapper
import android.view.WindowManager
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import br.com.diecastcollector.R
import coil.compose.AsyncImage
import java.io.File

/**
 * Tela cheia da vitrine (spec 036, FR-001–FR-019).
 *
 * Enquanto a tela está em primeiro plano, mantém o aparelho ligado e oculta as barras do
 * sistema; ao ir para segundo plano ou sair, desliga o pedido e mostra as barras de novo
 * (FR-009, FR-019, R-004). A leitura é somente do ViewModel: nada é editado aqui.
 */
@Composable
public fun ShowcaseScreen(
    onExit: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ShowcaseViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsState()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    DisposableEffect(lifecycleOwner) {
        val activity = context.findActivity()
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_PAUSE -> {
                    viewModel.onSystemPause()
                    applyShowcaseWindow(activity, active = false)
                }

                Lifecycle.Event.ON_RESUME -> {
                    viewModel.onSystemResume()
                    applyShowcaseWindow(activity, active = true)
                }

                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        applyShowcaseWindow(activity, active = true)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            applyShowcaseWindow(activity, active = false)
        }
    }

    ShowcaseContent(
        state = state,
        onNext = viewModel::next,
        onPrevious = viewModel::previous,
        onTogglePause = viewModel::togglePause,
        onToggleLegend = viewModel::toggleLegend,
        onExit = onExit,
        onImageError = viewModel::skipUnloadable,
        modifier = modifier,
    )
}

/**
 * Liga ou desliga a tela ligada e as barras do sistema (FR-009, FR-019).
 *
 * Ligado: `FLAG_KEEP_SCREEN_ON` e barras ocultas com gesto transitório (o Voltar do
 * sistema continua funcionando). Desligado: limpa o flag e mostra as barras de novo.
 */
internal fun applyShowcaseWindow(activity: Activity?, active: Boolean) {
    val window = activity?.window ?: return
    if (active) {
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
    } else {
        window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
    }
    val controller = WindowCompat.getInsetsController(window, window.decorView)
    if (active) {
        controller.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller.hide(WindowInsetsCompat.Type.systemBars())
    } else {
        controller.show(WindowInsetsCompat.Type.systemBars())
    }
}

/**
 * Conteúdo visual da vitrine, sem ViewModel e sem ciclo de vida: é o que os testes de
 * interface montam (mesmo padrão de `CollectionDetailContent`).
 */
@Composable
internal fun ShowcaseContent(
    state: ShowcaseUiState,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onTogglePause: () -> Unit,
    onToggleLegend: () -> Unit,
    onExit: () -> Unit,
    onImageError: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .testTag(ShowcaseTags.ROOT),
    ) {
        when {
            state.loading -> ShowcaseMessage(
                title = stringResource(R.string.showcase_loading),
                message = null,
                onExit = null,
            )

            state.error -> ShowcaseMessage(
                title = stringResource(R.string.showcase_error_title),
                message = stringResource(R.string.showcase_error_message),
                onExit = onExit,
            )

            state.items.isEmpty() || state.currentItem == null -> ShowcaseMessage(
                title = stringResource(R.string.showcase_empty_title),
                message = stringResource(R.string.showcase_empty_message),
                onExit = onExit,
                tag = ShowcaseTags.EMPTY,
            )

            else -> ShowcaseStage(
                state = state,
                onNext = onNext,
                onPrevious = onPrevious,
                onTogglePause = onTogglePause,
                onToggleLegend = onToggleLegend,
                onExit = onExit,
                onImageError = onImageError,
            )
        }
    }
}

@Composable
private fun ShowcaseMessage(
    title: String,
    message: String?,
    onExit: (() -> Unit)?,
    tag: String? = null,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(24.dp)
            .then(if (tag != null) Modifier.testTag(tag) else Modifier),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center,
        )
        if (message != null) {
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 8.dp),
            )
        }
        if (onExit != null) {
            OutlinedButton(
                onClick = onExit,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.onSurface),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.onSurface),
                modifier = Modifier
                    .padding(top = 16.dp)
                    .heightIn(min = 48.dp)
                    .testTag(ShowcaseTags.EXIT),
            ) {
                Text(stringResource(R.string.showcase_exit))
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ShowcaseStage(
    state: ShowcaseUiState,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onTogglePause: () -> Unit,
    onToggleLegend: () -> Unit,
    onExit: () -> Unit,
    onImageError: () -> Unit,
) {
    val item = state.currentItem ?: return
    val context = LocalContext.current
    val thresholdPx = with(LocalDensity.current) { DRAG_THRESHOLD.toPx() }
    val currentOnNext by rememberUpdatedState(onNext)
    val currentOnPrevious by rememberUpdatedState(onPrevious)
    val currentOnImageError by rememberUpdatedState(onImageError)

    Column(modifier = Modifier.fillMaxSize()) {
        // A foto recebe toda a altura que sobra: legenda e controles nunca a cobrem, e o
        // `Fit` mantém a imagem inteira em qualquer classe de janela (FR-004, VII.5).
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .windowInsetsPadding(
                    WindowInsets.safeDrawing.only(
                        WindowInsetsSides.Top + WindowInsetsSides.Horizontal,
                    ),
                )
                .testTag(ShowcaseTags.PHOTO)
                .pointerInput(Unit) {
                    detectTapGestures(onTap = { currentOnNext() })
                }
                .pointerInput(thresholdPx) {
                    var total = 0f
                    detectHorizontalDragGestures(
                        onDragStart = { total = 0f },
                        onDragCancel = { total = 0f },
                        onDragEnd = {
                            if (total > thresholdPx) currentOnPrevious()
                            total = 0f
                        },
                        onHorizontalDrag = { change, amount ->
                            change.consume()
                            total += amount
                        },
                    )
                },
            contentAlignment = Alignment.Center,
        ) {
            var loaded by remember(item.exemplarId) { mutableStateOf(false) }
            if (!loaded) {
                CircularProgressIndicator(
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.align(Alignment.Center),
                )
            }
            AsyncImage(
                model = File(context.filesDir, item.photoPath),
                contentDescription = stringResource(
                    R.string.showcase_photo_description,
                    item.caption,
                ),
                contentScale = ContentScale.Fit,
                onSuccess = { loaded = true },
                onError = { currentOnImageError() },
                modifier = Modifier.fillMaxSize(),
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(
                    WindowInsets.safeDrawing.only(
                        WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal,
                    ),
                )
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            if (state.paused) {
                Text(
                    text = stringResource(R.string.showcase_paused),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            if (state.legendVisible) {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    shape = RoundedCornerShape(12.dp),
                    tonalElevation = 2.dp,
                    modifier = Modifier.widthIn(max = 480.dp),
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            text = item.caption,
                            style = MaterialTheme.typography.titleMedium,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.testTag(ShowcaseTags.LEGEND),
                        )
                        Text(
                            text = stringResource(
                                R.string.showcase_counter,
                                state.currentIndex + 1,
                                state.items.size,
                            ),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.testTag(ShowcaseTags.COUNTER),
                        )
                    }
                }
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.widthIn(max = 480.dp),
            ) {
                OutlinedButton(
                    onClick = onTogglePause,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.onSurface),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.onSurface),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag(ShowcaseTags.PAUSE),
                ) {
                    Text(
                        stringResource(
                            if (state.pausedByUser) R.string.showcase_resume
                            else R.string.showcase_pause,
                        ),
                    )
                }
                OutlinedButton(
                    onClick = onToggleLegend,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.onSurface),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.onSurface),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag(ShowcaseTags.LEGEND_TOGGLE),
                ) {
                    Text(
                        stringResource(
                            if (state.legendVisible) R.string.showcase_hide_legend
                            else R.string.showcase_show_legend,
                        ),
                    )
                }
                AppActionButton(
                    label = stringResource(R.string.showcase_exit),
                    emphasis = ActionEmphasis.PRIMARY,
                    onClick = onExit,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag(ShowcaseTags.EXIT),
                )
            }
        }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

private val DRAG_THRESHOLD = 48.dp
