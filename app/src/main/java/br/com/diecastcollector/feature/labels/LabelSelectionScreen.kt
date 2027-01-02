package br.com.diecastcollector.feature.labels

import androidx.compose.foundation.border
import br.com.diecastcollector.ui.components.AppActionButton
import br.com.diecastcollector.ui.components.ActionEmphasis
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import br.com.diecastcollector.R
import br.com.diecastcollector.ui.components.FilterChip
import br.com.diecastcollector.domain.label.LabelField
import br.com.diecastcollector.domain.label.LabelLayoutEngine
import br.com.diecastcollector.domain.label.LabelLayoutOutcome
import br.com.diecastcollector.domain.label.LabelSheetConfig
import br.com.diecastcollector.domain.label.LabelTemplate
import br.com.diecastcollector.domain.label.LabelTemplates
import br.com.diecastcollector.domain.label.QrEncoder
import br.com.diecastcollector.domain.label.QrMatrix
import br.com.diecastcollector.ui.components.CardAction
import br.com.diecastcollector.ui.components.CompactActionRow
import br.com.diecastcollector.ui.components.SubscreenTopBar
import br.com.diecastcollector.ui.components.HorizontalScrollHintBox

/** Só valida a configuração; a matriz de QR gerada não é usada na seleção. */
private val VALIDATION_ENCODER = QrEncoder { _, _ -> QrMatrix(1, BooleanArray(1)) }

/**
 * Seleção para o lote de etiquetas (T027, FR-4013, FR-4014, FR-4017, NFR-4007).
 *
 * Lista com caixa de marcação, quantidade de cópias por item e a ação fixa no rodapé. A
 * tela não guarda estado: recebe [LabelsUiState] e devolve intenções.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
public fun LabelSelectionContent(
    state: LabelsUiState,
    onToggle: (String) -> Unit,
    onCopiesChange: (String, Int) -> Unit,
    onPreview: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    onConfigChange: (LabelSheetConfig) -> Unit = {},
    onSelectAll: () -> Unit = {},
    onClearAll: () -> Unit = {},
) {
    // Ao abrir ou voltar da prévia, a lista pode receber foco e pintar a primeira linha.
    // Limpar o foco mantém o destaque só para navegação por teclado.
    val focusManager = LocalFocusManager.current
    LaunchedEffect(Unit) { focusManager.clearFocus(force = true) }
    val configError = remember(state.config, state.selectedIds, state.copiesById) {
        when (
            val resultado = LabelLayoutEngine(VALIDATION_ENCODER)
                .layout(state.config, state.template, state.layoutItems())
        ) {
            is LabelLayoutOutcome.Rejected -> resultado.errors.joinToString(" ") { it.message }
            is LabelLayoutOutcome.Ready -> null
        }
    }
    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            // Mesmo cabeçalho da Prévia: «← Etiquetas» com o recuo e o inset da barra de estado.
            SubscreenTopBar(
                title = stringResource(R.string.labels_title),
                onBack = onBack,
                backContentDescription = stringResource(R.string.labels_back),
                modifier = Modifier.statusBarsPadding(),
            )
        },
        bottomBar = {
            Surface(tonalElevation = 3.dp) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = pluralStringResource(
                            R.plurals.labels_units,
                            state.totalLabels,
                            state.totalLabels,
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("labels_total"),
                        style = MaterialTheme.typography.titleMedium,
                    )
                    AppActionButton(
                        label = stringResource(R.string.labels_preview),
                        emphasis = ActionEmphasis.PRIMARY,
                        onClick = onPreview,
                        enabled = state.hasSelection && configError == null,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("labels_preview"),
                    )
                }
            }
        },
    ) { espaco ->
        Column(
            modifier = Modifier
                .padding(espaco)
                .fillMaxSize(),
        ) {
            LabelConfigPanel(
                state = state,
                onConfigChange = onConfigChange,
            )
            if (state.available.isNotEmpty()) {
                Text(
                    text = pluralStringResource(
                        R.plurals.labels_selection_count,
                        state.available.size,
                        state.selectedItems.size,
                        state.available.size,
                    ),
                    modifier = Modifier
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                        .testTag("labels_selection_count"),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                // Ação contextual única no padrão de «Selecionar exemplares»: alterna entre
                // selecionar todos (com a contagem) e desmarcar todos.
                val allSelected = state.selectedItems.size >= state.available.size
                CompactActionRow(
                    actions = listOf(
                        if (allSelected) {
                            CardAction(
                                label = stringResource(R.string.labels_clear_all),
                                onClick = onClearAll,
                            )
                        } else {
                            CardAction(
                                label = pluralStringResource(
                                    R.plurals.location_batch_select_all,
                                    state.available.size,
                                    state.available.size,
                                ),
                                onClick = onSelectAll,
                            )
                        },
                    ),
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
            }
            if (configError != null) {
                Text(
                    text = configError,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                        .testTag("labels_config_error"),
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            if (state.duplicates.isNotEmpty()) {
                Text(
                    text = stringResource(R.string.labels_repeat_warning),
                    modifier = Modifier
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                        .testTag("labels_repeat_warning"),
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            if (!state.loading && state.available.isEmpty()) {
                Text(
                    text = stringResource(R.string.labels_empty),
                    modifier = Modifier.padding(16.dp),
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            LazyColumn(modifier = Modifier.fillMaxSize()) {
                items(state.available, key = { it.entityId }) { item ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onToggle(item.entityId) }
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Checkbox(
                            checked = state.isSelected(item.entityId),
                            onCheckedChange = { onToggle(item.entityId) },
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(text = item.name, style = MaterialTheme.typography.bodyLarge)
                            Text(
                                text = item.code,
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }
                        if (state.isSelected(item.entityId)) {
                            IconButton(
                                onClick = { onCopiesChange(item.entityId, -1) },
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("labels_minus_${item.code}"),
                            ) {
                                Icon(Icons.Filled.Remove, contentDescription = stringResource(R.string.labels_remove_copy))
                            }
                            Text(
                                text = state.copiesOf(item.entityId).toString(),
                                modifier = Modifier.testTag("labels_copies_${item.code}"),
                                style = MaterialTheme.typography.titleMedium,
                            )
                            IconButton(
                                onClick = { onCopiesChange(item.entityId, 1) },
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("labels_plus_${item.code}"),
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = stringResource(R.string.labels_add_copy))
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LabelConfigPanel(
    state: LabelsUiState,
    onConfigChange: (LabelSheetConfig) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = stringResource(
                    R.string.labels_config_summary,
                    state.template.displayName,
                    formatMm(state.config.labelWidthMm),
                    formatMm(state.config.labelHeightMm),
                    formatMm(state.config.marginMm),
                ),
                modifier = Modifier
                    .weight(1f)
                    .testTag("labels_config_summary"),
                style = MaterialTheme.typography.bodyMedium,
            )
            TextButton(
                onClick = { expanded = !expanded },
                modifier = Modifier.testTag("labels_config_toggle"),
            ) {
                Text(
                    stringResource(
                        if (expanded) R.string.labels_config_done else R.string.labels_config_edit,
                    ),
                )
            }
        }
        if (!expanded) return@Column
        Text(
            text = stringResource(R.string.labels_config_template),
            style = MaterialTheme.typography.labelMedium,
        )
        val templateScrollState = rememberScrollState()
        HorizontalScrollHintBox(
            state = templateScrollState,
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
                    .horizontalScroll(templateScrollState),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                LabelTemplates.all.forEach { template ->
                    FilterChip(
                        selected = state.config.templateId == template.id,
                        onClick = { onConfigChange(configForTemplate(state.config, template)) },
                        label = { Text(template.displayName) },
                        modifier = Modifier.testTag("labels_template_${template.id}"),
                    )
                }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            NumberField(
                label = stringResource(R.string.labels_config_width),
                value = state.config.labelWidthMm,
                onChange = { onConfigChange(state.config.copy(labelWidthMm = it)) },
                tag = "labels_width",
                modifier = Modifier.weight(1f),
            )
            NumberField(
                label = stringResource(R.string.labels_config_height),
                value = state.config.labelHeightMm,
                onChange = { onConfigChange(state.config.copy(labelHeightMm = it)) },
                tag = "labels_height",
                modifier = Modifier.weight(1f),
            )
            NumberField(
                label = stringResource(R.string.labels_config_margin),
                value = state.config.marginMm,
                onChange = { onConfigChange(state.config.copy(marginMm = it)) },
                tag = "labels_margin",
                modifier = Modifier.weight(1f),
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = stringResource(R.string.labels_config_show_qr),
                    style = MaterialTheme.typography.bodyMedium,
                )
                Switch(
                    checked = state.config.showQr,
                    onCheckedChange = { onConfigChange(state.config.copy(showQr = it)) },
                    modifier = Modifier.testTag("labels_show_qr"),
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = stringResource(R.string.labels_config_show_code),
                    style = MaterialTheme.typography.bodyMedium,
                )
                Switch(
                    checked = state.config.showCode,
                    onCheckedChange = { onConfigChange(state.config.copy(showCode = it)) },
                    modifier = Modifier.testTag("labels_show_code"),
                )
            }
        }
    }
}

@Composable
private fun NumberField(
    label: String,
    value: Float,
    onChange: (Float) -> Unit,
    tag: String,
    modifier: Modifier = Modifier,
) {
    var text by remember { mutableStateOf(formatMm(value)) }
    LaunchedEffect(value) {
        if (text.replace(',', '.').toFloatOrNull() != value) text = formatMm(value)
    }
    val interactionSource = remember { MutableInteractionSource() }
    val focused by interactionSource.collectIsFocusedAsState()
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(
            text = label,
            maxLines = 1,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        BasicTextField(
            value = text,
            onValueChange = { novo ->
                text = novo
                novo.replace(',', '.').toFloatOrNull()?.let(onChange)
            },
            singleLine = true,
            textStyle = MaterialTheme.typography.bodyMedium.copy(
                color = MaterialTheme.colorScheme.onSurface,
            ),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            interactionSource = interactionSource,
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag(tag),
            decorationBox = { inner ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .border(
                            width = 1.dp,
                            color = if (focused) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.outline
                            },
                            shape = RoundedCornerShape(4.dp),
                        )
                        .padding(horizontal = 12.dp),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    inner()
                }
            },
        )
    }
}

private fun formatMm(value: Float): String =
    (if (value % 1f == 0f) value.toInt().toString() else value.toString()).replace('.', ',')

private fun configForTemplate(config: LabelSheetConfig, template: LabelTemplate): LabelSheetConfig =
    config.copy(
        templateId = template.id,
        labelWidthMm = template.widthMm,
        labelHeightMm = template.heightMm,
        showQr = LabelField.QR in template.fields,
        showCode = LabelField.CODE in template.fields,
        qrSideMm = null,
    )

/** Rota da seleção: liga o estado do ViewModel à tela sem estado. */
@Composable
public fun LabelSelectionRoute(
    onPreview: () -> Unit,
    onBack: () -> Unit,
    autoPreview: Boolean = false,
    viewModel: LabelsViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsState()
    // Entrada pelo detalhe do exemplar (US6-1): assim que a seleção do contexto fica
    // pronta, abre a prévia uma vez. «Ajustar» na prévia volta para esta seleção.
    var saltou by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(autoPreview, state.loading, state.hasSelection) {
        if (autoPreview && !saltou && !state.loading && state.hasSelection) {
            saltou = true
            viewModel.rememberSelection()
            onPreview()
        }
    }
    LabelSelectionContent(
        state = state,
        onToggle = viewModel::onToggle,
        onCopiesChange = viewModel::onCopiesChange,
        onPreview = {
            viewModel.rememberSelection()
            onPreview()
        },
        onBack = onBack,
        onConfigChange = viewModel::onConfigChange,
        onSelectAll = viewModel::onSelectAll,
        onClearAll = viewModel::onClearAll,
    )
}
