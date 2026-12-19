package br.com.diecastcollector.ui.components

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Envolve uma linha horizontal rolável e indica itens escondidos nas bordas.
 *
 * Quando a rolagem permite avançar, a borda direita recebe um esmaecimento na cor do
 * fundo e um `>`; quando permite voltar, o mesmo à esquerda com `<`. As setas ficam acima
 * do esmaecimento e somem quando não há mais itens naquele lado (VII.5).
 */
@Composable
public fun HorizontalScrollHintBox(
    state: LazyListState,
    moreStartContentDescription: String,
    moreEndContentDescription: String,
    modifier: Modifier = Modifier,
    startTag: String? = null,
    endTag: String? = null,
    fadeWidth: Dp = 88.dp,
    content: @Composable () -> Unit,
) {
    val background = MaterialTheme.colorScheme.background
    val canScrollForward = state.canScrollForward
    val canScrollBackward = state.canScrollBackward
    Box(modifier = modifier) {
        content()
        Box(
            modifier = Modifier
                .matchParentSize()
                .drawBehind {
                    val fade = fadeWidth.toPx().coerceAtMost(size.width)
                    if (canScrollBackward) {
                        drawRect(
                            brush = Brush.horizontalGradient(
                                colorStops = arrayOf(
                                    0f to background,
                                    0.1f to background,
                                    0.75f to Color.Transparent,
                                    1f to Color.Transparent,
                                ),
                                startX = 0f,
                                endX = fade,
                            ),
                            size = Size(fade, size.height),
                        )
                    }
                    if (canScrollForward) {
                        drawRect(
                            brush = Brush.horizontalGradient(
                                colorStops = arrayOf(
                                    0f to Color.Transparent,
                                    0.25f to Color.Transparent,
                                    0.9f to background,
                                    1f to background,
                                ),
                                startX = size.width - fade,
                                endX = size.width,
                            ),
                            topLeft = Offset(size.width - fade, 0f),
                            size = Size(fade, size.height),
                        )
                    }
                },
        )
        if (canScrollForward) {
            Icon(
                imageVector = Icons.Filled.ChevronRight,
                contentDescription = moreEndContentDescription,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .then(if (endTag != null) Modifier.testTag(endTag) else Modifier),
            )
        }
        if (canScrollBackward) {
            Icon(
                imageVector = Icons.Filled.ChevronLeft,
                contentDescription = moreStartContentDescription,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .then(if (startTag != null) Modifier.testTag(startTag) else Modifier),
            )
        }
    }
}

/** Sobrecarga para linhas roláveis por `ScrollState` (Row + horizontalScroll). */
@Composable
public fun HorizontalScrollHintBox(
    state: ScrollState,
    moreStartContentDescription: String,
    moreEndContentDescription: String,
    modifier: Modifier = Modifier,
    startTag: String? = null,
    endTag: String? = null,
    fadeWidth: Dp = 88.dp,
    content: @Composable () -> Unit,
) {
    val background = MaterialTheme.colorScheme.background
    val canScrollForward = state.value < state.maxValue
    val canScrollBackward = state.value > 0
    Box(modifier = modifier) {
        content()
        Box(
            modifier = Modifier
                .matchParentSize()
                .drawBehind {
                    val fade = fadeWidth.toPx().coerceAtMost(size.width)
                    if (canScrollBackward) {
                        drawRect(
                            brush = Brush.horizontalGradient(
                                colorStops = arrayOf(
                                    0f to background,
                                    0.1f to background,
                                    0.75f to Color.Transparent,
                                    1f to Color.Transparent,
                                ),
                                startX = 0f,
                                endX = fade,
                            ),
                            size = Size(fade, size.height),
                        )
                    }
                    if (canScrollForward) {
                        drawRect(
                            brush = Brush.horizontalGradient(
                                colorStops = arrayOf(
                                    0f to Color.Transparent,
                                    0.25f to Color.Transparent,
                                    0.9f to background,
                                    1f to background,
                                ),
                                startX = size.width - fade,
                                endX = size.width,
                            ),
                            topLeft = Offset(size.width - fade, 0f),
                            size = Size(fade, size.height),
                        )
                    }
                },
        )
        if (canScrollForward) {
            Icon(
                imageVector = Icons.Filled.ChevronRight,
                contentDescription = moreEndContentDescription,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .then(if (endTag != null) Modifier.testTag(endTag) else Modifier),
            )
        }
        if (canScrollBackward) {
            Icon(
                imageVector = Icons.Filled.ChevronLeft,
                contentDescription = moreStartContentDescription,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .then(if (startTag != null) Modifier.testTag(startTag) else Modifier),
            )
        }
    }
}
