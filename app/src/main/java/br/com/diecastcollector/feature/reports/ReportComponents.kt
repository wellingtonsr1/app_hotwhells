package br.com.diecastcollector.feature.reports

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import br.com.diecastcollector.R
import br.com.diecastcollector.domain.model.CompositionOption
import br.com.diecastcollector.ui.components.FilterChip
import br.com.diecastcollector.ui.components.FlowChipGroup
import br.com.diecastcollector.ui.components.FormColumn
import br.com.diecastcollector.ui.components.HelpTopBarAction
import br.com.diecastcollector.ui.components.ProgressBar
import br.com.diecastcollector.ui.components.SubscreenTopBar
import br.com.diecastcollector.ui.theme.LocalSelectionColors

/**
 * Fração da barra normalizada pelo maior valor; zero não vira divisão por zero.
 *
 * Em modo [legible] (escala «Legível») usa a raiz quadrada da fração proporcional para que
 * valores baixos continuem visíveis frente ao maior item da lista.
 */
public fun reportBarFraction(value: Long, max: Long, legible: Boolean = false): Float {
    if (max <= 0L) return 0f
    val fraction = (value.toFloat() / max.toFloat()).coerceIn(0f, 1f)
    if (!legible) return fraction
    return kotlin.math.sqrt(fraction).coerceIn(0f, 1f)
}

/** Estado comum das telas de relatório (FR-6006). */
public sealed interface ReportScreenState {
    public data object Loading : ReportScreenState
    public data object Empty : ReportScreenState
    public data object EmptyByFilter : ReportScreenState
    public data class Error(val message: String) : ReportScreenState
    public data object Ready : ReportScreenState
}

/** Cabeçalho + corpo padrão das telas de relatório (contrato §Padrão comum). */
@Composable
public fun ReportScreenScaffold(
    title: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    titleMaxLines: Int = Int.MAX_VALUE,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
        SubscreenTopBar(
            title = title,
            onBack = onBack,
            backContentDescription = stringResource(R.string.report_back),
            titleMaxLines = titleMaxLines,
        ) {
            HelpTopBarAction()
        }
        FormColumn(
            modifier = Modifier.weight(1f),
            scrollable = true,
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            content = content,
        )
    }
}

@Composable
public fun ReportSectionTitle(
    text: String,
    modifier: Modifier = Modifier,
) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleMedium,
        modifier = modifier.semantics { heading() },
    )
}

/** Barra de filtros comuns: seções de chips em `FlowChipGroup` e «Limpar filtros» (FR-6160–FR-6168). */
@Composable
public fun ReportFilterBar(
    active: Boolean,
    onClear: () -> Unit,
    modifier: Modifier = Modifier,
    showClearAlways: Boolean = false,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        content()
        if (active || showClearAlways) {
            TextButton(
                onClick = onClear,
                enabled = active,
                modifier = Modifier.heightIn(min = 48.dp),
            ) {
                Text(stringResource(R.string.report_clear_filters))
            }
        }
    }
}

internal const val REPORT_FILTER_INITIAL_VISIBLE = 20

/** Cabeçalho recolhível de filtro: alvo ≥ 48 dp, opção ativa e contagem (FR-6160–FR-6168). */
@Composable
internal fun ReportCollapsibleFilterHeader(
    title: String,
    selectedLabel: String?,
    selectedCount: Int,
    expanded: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val stateText = stringResource(
        if (expanded) R.string.common_expanded else R.string.common_collapsed,
    )
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clickable(onClick = onToggle)
            .semantics {
                stateDescription = stateText
            }
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
            Text(text = title, style = MaterialTheme.typography.labelLarge)
            if (selectedLabel != null) {
                Text(
                    text = selectedLabel,
                    style = MaterialTheme.typography.bodySmall,
                    color = LocalSelectionColors.current.container,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (selectedCount > 0) {
            Text(
                text = pluralStringResource(
                    R.plurals.report_filter_selected_count,
                    selectedCount,
                    selectedCount,
                ),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(end = 8.dp),
            )
        }
        Icon(
            imageVector = if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
            contentDescription = stringResource(
                if (expanded) R.string.help_collapse else R.string.help_expand,
            ),
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/** Seção recolhível de filtro por chips, com 20 opções iniciais e «Mostrar mais» (RF01/RF02). */
@Composable
internal fun ReportCollapsibleFilterGroup(
    title: String,
    options: List<CompositionOption>,
    selectedValue: String?,
    expanded: Boolean,
    onToggle: () -> Unit,
    onSelect: (String) -> Unit,
    headerTag: String,
    optionTag: (String) -> String,
    showMoreTag: String,
) {
    if (options.isEmpty()) return
    val selectedLabel = selectedValue?.let { value ->
        options.firstOrNull { it.value == value }?.label ?: value
    }
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        ReportCollapsibleFilterHeader(
            title = title,
            selectedLabel = selectedLabel,
            selectedCount = if (selectedValue != null) 1 else 0,
            expanded = expanded,
            onToggle = onToggle,
            modifier = Modifier.testTag(headerTag),
        )
        if (expanded) {
            var showAll by rememberSaveable(title) { mutableStateOf(false) }
            val visibleOptions = if (showAll || options.size <= REPORT_FILTER_INITIAL_VISIBLE) {
                options
            } else {
                options.filterIndexed { index, option ->
                    index < REPORT_FILTER_INITIAL_VISIBLE || option.value == selectedValue
                }
            }
            FlowChipGroup {
                visibleOptions.forEach { option ->
                    FilterChip(
                        selected = selectedValue == option.value,
                        onClick = { onSelect(option.value) },
                        label = { Text(option.label) },
                        modifier = Modifier.testTag(optionTag(option.value)),
                    )
                }
            }
            if (options.size > REPORT_FILTER_INITIAL_VISIBLE) {
                TextButton(
                    onClick = { showAll = !showAll },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag(showMoreTag),
                ) {
                    Text(
                        if (showAll) {
                            stringResource(R.string.report_filter_show_less)
                        } else {
                            stringResource(
                                R.string.report_filter_show_more,
                                options.size - visibleOptions.size,
                            )
                        },
                    )
                }
            }
        }
    }
}

/** Estados explícitos: carregando, vazio, vazio por filtro, erro (FR-6006). */
@Composable
public fun ReportStateMessage(
    state: ReportScreenState,
    modifier: Modifier = Modifier,
    onRetry: () -> Unit = {},
    onClearFilters: () -> Unit = {},
) {
    when (state) {
        ReportScreenState.Ready -> Unit
        ReportScreenState.Loading -> Row(
            modifier = modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CircularProgressIndicator(modifier = Modifier.padding(4.dp))
            Text(stringResource(R.string.report_state_loading))
        }
        ReportScreenState.Empty -> Text(
            text = stringResource(R.string.report_state_empty),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = modifier,
        )
        ReportScreenState.EmptyByFilter -> Column(
            modifier = modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = stringResource(R.string.report_state_empty_filter),
                style = MaterialTheme.typography.bodyMedium,
            )
            TextButton(
                onClick = onClearFilters,
                modifier = Modifier.heightIn(min = 48.dp),
            ) {
                Text(stringResource(R.string.report_clear_filters))
            }
        }
        is ReportScreenState.Error -> Column(
            modifier = modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = stringResource(R.string.report_state_error),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.error,
            )
            if (state.message.isNotBlank()) {
                Text(
                    text = state.message,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            TextButton(
                onClick = onRetry,
                modifier = Modifier.heightIn(min = 48.dp),
            ) {
                Text(stringResource(R.string.report_state_retry))
            }
        }
    }
}

/** Nota de origem/base/filtros comum (FR-6007). */
@Composable
public fun ReportOriginNote(
    text: String,
    modifier: Modifier = Modifier,
) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier,
    )
}

public data class ReportBar(
    val label: String,
    val value: Long,
    val valueText: String,
    val onClick: (() -> Unit)? = null,
    val testTag: String? = null,
)

/**
 * Gráfico de barras horizontais nativo (PD-04) com os rótulos e valores sempre visíveis.
 *
 * Cada linha é a alternativa textual do gráfico: a barra reforça a leitura, mas o
 * significado está no texto (FR-6182).
 */
@Composable
public fun HorizontalBarChart(
    bars: List<ReportBar>,
    modifier: Modifier = Modifier,
) {
    val max = bars.maxOfOrNull { it.value } ?: 0L
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        bars.forEach { bar ->
            val fraction = reportBarFraction(bar.value, max)
            val barModifier = Modifier
                .fillMaxWidth()
                .then(if (bar.testTag != null) Modifier.testTag(bar.testTag) else Modifier)
                .then(
                    if (bar.onClick != null) {
                        Modifier
                            .heightIn(min = 48.dp)
                            .clickable(onClick = bar.onClick)
                    } else {
                        Modifier
                    },
                )
            Column(
                modifier = barModifier,
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = bar.label,
                    style = MaterialTheme.typography.bodyMedium,
                )
                Text(
                    text = bar.valueText,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                val track = MaterialTheme.colorScheme.surfaceVariant
                val fill = MaterialTheme.colorScheme.primary
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp),
                ) {
                    val radius = CornerRadius(size.height / 2f, size.height / 2f)
                    drawRoundRect(color = track, cornerRadius = radius, size = size)
                    if (fraction > 0f) {
                        drawRoundRect(
                            color = fill,
                            cornerRadius = radius,
                            size = Size(size.width * fraction, size.height),
                        )
                    }
                }
            }
        }
    }
}

/** Progresso por coleção reutilizando a barra existente (FR-6131). */
@Composable
public fun ReportProgressRow(
    label: String,
    fraction: Float,
    valueText: String,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.weight(1f),
            )
            Text(text = valueText, style = MaterialTheme.typography.bodyMedium)
        }
        ProgressBar(fraction = fraction)
    }
}
