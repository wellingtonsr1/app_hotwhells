package br.com.diecastcollector.feature.catalog

import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import br.com.diecastcollector.R
import br.com.diecastcollector.domain.model.Condition
import br.com.diecastcollector.domain.model.ExemplarFicha
import br.com.diecastcollector.domain.model.ExemplarStatus
import br.com.diecastcollector.domain.model.FichaField
import br.com.diecastcollector.domain.model.FichaFile
import br.com.diecastcollector.domain.model.FichaFormat
import br.com.diecastcollector.domain.model.PackagingCondition
import br.com.diecastcollector.ui.components.ActionEmphasis
import br.com.diecastcollector.ui.components.AppActionButton
import br.com.diecastcollector.ui.components.SelectionCheckbox
import br.com.diecastcollector.ui.components.SelectionRadioButton

/**
 * Folha de confirmação do compartilhamento da ficha (spec 037, ui-contract.md).
 *
 * Mostra o que entra sempre, os opcionais disponíveis (todos desmarcados ao abrir), o
 * formato (PDF padrão) e o aviso de privacidade. O rodapé com as ações fica fora da área
 * rolável para continuar visível em janela compacta; a lista rola por dentro.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
public fun FichaShareSheet(
    state: FichaShareUiState,
    onToggleField: (FichaField) -> Unit,
    onSelectFormat: (FichaFormat) -> Unit,
    onGenerate: () -> Unit,
    onCancel: () -> Unit,
    onRetry: () -> Unit,
    onShareHandled: () -> Unit = {},
    onShare: (FichaFile) -> Unit = {},
) {
    if (!state.open) return
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    LaunchedEffect(state.shareEvent) {
        state.shareEvent?.let { event ->
            onShare(event.file)
            onShareHandled()
        }
    }

    ModalBottomSheet(onDismissRequest = onCancel, sheetState = sheetState) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.safeDrawing),
            contentAlignment = Alignment.TopCenter,
        ) {
            FichaShareSheetBody(
                state = state,
                onToggleField = onToggleField,
                onSelectFormat = onSelectFormat,
                onGenerate = onGenerate,
                onCancel = onCancel,
                onRetry = onRetry,
            )
        }
    }
}

/**
 * Corpo da folha sem a janela modal: usado pela folha e pelos testes de classe de janela.
 */
@Composable
internal fun FichaShareSheetBody(
    state: FichaShareUiState,
    onToggleField: (FichaField) -> Unit,
    onSelectFormat: (FichaFormat) -> Unit,
    onGenerate: () -> Unit,
    onCancel: () -> Unit,
    onRetry: () -> Unit,
) {
    Column(
        modifier = Modifier
            .widthIn(max = 560.dp)
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, bottom = 16.dp)
            .testTag(FichaTags.SHEET),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f, fill = false)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            val ficha = state.ficha
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = stringResource(R.string.ficha_sheet_title),
                    style = MaterialTheme.typography.titleLarge,
                )
                if (ficha != null && state.error == null && !state.loading) {
                    val header = listOfNotNull(
                        ficha.manufacturerName.takeIf { it.isNotBlank() },
                        ficha.modelName.takeIf { it.isNotBlank() },
                        ficha.variantName?.takeIf { it.isNotBlank() },
                    ).joinToString(" · ")
                    Text(
                        text = stringResource(R.string.ficha_caption, header),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f),
                    )
                    Text(
                        text = stringResource(R.string.ficha_label_code) + ": " + ficha.internalCode,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
                    )
                }
            }

            state.error?.let { error ->
                Text(
                    text = error.text(),
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodyMedium,
                )
                AppActionButton(
                    label = stringResource(R.string.ficha_retry),
                    emphasis = ActionEmphasis.SECONDARY,
                    onClick = onRetry,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag(FichaTags.RETRY),
                )
            }

            when {
                state.loading -> Text(
                    text = stringResource(R.string.ficha_loading),
                    style = MaterialTheme.typography.bodyMedium,
                )

                ficha != null -> FichaSheetContent(
                    ficha = ficha,
                    state = state,
                    onToggleField = onToggleField,
                    onSelectFormat = onSelectFormat,
                )
            }
        }

        FichaSheetActions(
            state = state,
            onGenerate = onGenerate,
            onCancel = onCancel,
        )
    }
}

@Composable
private fun FichaSheetContent(
    ficha: ExemplarFicha,
    state: FichaShareUiState,
    onToggleField: (FichaField) -> Unit,
    onSelectFormat: (FichaFormat) -> Unit,
) {
    // 1. Sempre incluído (somente leitura).
    Text(
        text = stringResource(R.string.ficha_always_included),
        style = MaterialTheme.typography.labelLarge,
    )
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag(FichaTags.ALWAYS),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            SummaryRow(stringResource(R.string.ficha_label_manufacturer), ficha.manufacturerName)
            SummaryRow(stringResource(R.string.ficha_label_model), ficha.modelName)
            val variantAndYear = listOfNotNull(
                ficha.variantName?.takeIf { it.isNotBlank() },
                ficha.releaseYear?.toString(),
            ).joinToString(" · ")
            if (variantAndYear.isNotBlank()) {
                SummaryRow(
                    stringResource(R.string.ficha_label_variant) + " / " + stringResource(R.string.ficha_label_year),
                    variantAndYear,
                )
            }
            ficha.seriesName?.takeIf { it.isNotBlank() }?.let {
                SummaryRow(stringResource(R.string.ficha_label_series), it)
            }
            ficha.seriesNumber?.takeIf { it.isNotBlank() }?.let {
                SummaryRow(stringResource(R.string.ficha_label_series_number), it)
            }
            ficha.collectionNumber?.takeIf { it.isNotBlank() }?.let {
                SummaryRow(stringResource(R.string.ficha_label_collection_number), it)
            }
            SummaryRow(stringResource(R.string.ficha_label_code), ficha.internalCode)
            SummaryRow(
                stringResource(R.string.ficha_label_condition),
                stringResource(ficha.condition.labelRes()),
            )
            ficha.packagingCondition?.let {
                SummaryRow(stringResource(R.string.ficha_label_packaging), stringResource(it.labelRes()))
            }
            statusLabel(ficha)?.let {
                SummaryRow(stringResource(R.string.ficha_label_status), it)
            }
            HorizontalDivider(
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
                modifier = Modifier.padding(vertical = 2.dp),
            )
            Text(
                text = stringResource(R.string.ficha_included_photos_qr),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f),
            )
            if (ficha.photos.isEmpty()) {
                Text(
                    text = stringResource(R.string.ficha_no_photos_warning),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.testTag(FichaTags.NO_PHOTOS),
                )
            }
        }
    }

    // 2. Campos opcionais: apenas os que têm dado; todos começam desligados.
    if (state.availableFields.isNotEmpty()) {
        Text(
            text = stringResource(R.string.ficha_optional_fields),
            style = MaterialTheme.typography.labelLarge,
        )
        Column(modifier = Modifier.fillMaxWidth()) {
            FichaField.entries.filter { it in state.availableFields }.forEach { field ->
                OptionRow(
                    field = field,
                    ficha = ficha,
                    checked = field in state.options.enabledFields,
                    onToggle = { onToggleField(field) },
                )
            }
        }
    }

    // 3. Formato.
    Text(
        text = stringResource(R.string.ficha_format_label),
        style = MaterialTheme.typography.labelLarge,
    )
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .selectableGroup(),
    ) {
        FichaFormat.entries.forEach { format ->
            val selected = state.options.format == format
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("${FichaTags.FORMAT_PREFIX}${format.name}")
                    .selectable(
                        selected = selected,
                        onClick = { onSelectFormat(format) },
                        role = Role.RadioButton,
                    ),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SelectionRadioButton(selected = selected, onClick = null)
                Spacer(Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(format.labelRes()),
                        style = MaterialTheme.typography.bodyLarge,
                    )
                    Text(
                        text = stringResource(format.hintRes()),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }

    // 4. Aviso de privacidade.
    Text(
        text = stringResource(R.string.ficha_privacy_note),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
private fun SummaryRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f),
            modifier = Modifier.weight(0.42f),
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.End,
            modifier = Modifier.weight(0.58f),
        )
    }
}

@Composable
private fun OptionRow(
    field: FichaField,
    ficha: ExemplarFicha,
    checked: Boolean,
    onToggle: () -> Unit,
) {
    val support = optionSupport(field, ficha)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .testTag("${FichaTags.OPTIONAL_PREFIX}${field.name}")
            .toggleable(
                value = checked,
                onValueChange = { onToggle() },
                role = Role.Checkbox,
            ),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SelectionCheckbox(checked = checked, onCheckedChange = null)
        Spacer(Modifier.width(8.dp))
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(vertical = 4.dp),
        ) {
            Text(
                text = stringResource(field.labelRes()),
                style = MaterialTheme.typography.bodyLarge,
            )
            if (!support.isNullOrBlank()) {
                Text(
                    text = support,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun optionSupport(field: FichaField, ficha: ExemplarFicha): String? = when (field) {
    FichaField.LOCATION -> ficha.locationPath
    FichaField.NOTES -> null
    FichaField.ACQUISITION_DATE -> ficha.acquisitionDate?.formatPtBr()
    FichaField.PURCHASE_PRICE -> ficha.purchaseTotal?.let { "R$ ${it.formatPtBr()}" }
    FichaField.ESTIMATED_VALUE -> ficha.estimatedValue?.let {
        val details = listOfNotNull(
            ficha.estimatedDate?.formatPtBr(),
            ficha.estimatedSource?.takeIf { source -> source.isNotBlank() },
        ).joinToString(" · ")
        val suffix = if (details.isBlank()) "" else " · $details"
        stringResource(R.string.ficha_estimated_hint, suffix)
    }
}

@Composable
private fun FichaSheetActions(
    state: FichaShareUiState,
    onGenerate: () -> Unit,
    onCancel: () -> Unit,
) {
    val canGenerate = !state.loading && !state.generating && state.ficha != null && state.error == null
    val generateLabel = if (state.generating) {
        stringResource(R.string.ficha_generating)
    } else {
        stringResource(R.string.ficha_generate)
    }
    val stacked = LocalDensity.current.fontScale > 1.3f
    if (stacked) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            AppActionButton(
                label = generateLabel,
                emphasis = ActionEmphasis.PRIMARY,
                onClick = onGenerate,
                enabled = canGenerate,
                loading = state.generating,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag(FichaTags.GENERATE),
            )
            AppActionButton(
                label = stringResource(R.string.ficha_cancel),
                emphasis = ActionEmphasis.SECONDARY,
                onClick = onCancel,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag(FichaTags.CANCEL),
            )
        }
    } else {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AppActionButton(
                label = stringResource(R.string.ficha_cancel),
                emphasis = ActionEmphasis.SECONDARY,
                onClick = onCancel,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag(FichaTags.CANCEL),
            )
            AppActionButton(
                label = generateLabel,
                emphasis = ActionEmphasis.PRIMARY,
                onClick = onGenerate,
                enabled = canGenerate,
                loading = state.generating,
                modifier = Modifier
                    .weight(1.6f)
                    .heightIn(min = 48.dp)
                    .testTag(FichaTags.GENERATE),
            )
        }
    }
}

@Composable
private fun statusLabel(ficha: ExemplarFicha): String? = when {
    ficha.status == ExemplarStatus.SOLD -> stringResource(R.string.ficha_status_sold)
    ficha.status == ExemplarStatus.TRADED -> stringResource(R.string.ficha_status_traded)
    ficha.status == ExemplarStatus.ARCHIVED -> stringResource(R.string.ficha_status_archived)
    ficha.negotiationOpen -> stringResource(R.string.duplicates_reserved)
    else -> null
}

@StringRes
private fun FichaField.labelRes(): Int = when (this) {
    FichaField.LOCATION -> R.string.ficha_field_location
    FichaField.NOTES -> R.string.ficha_field_notes
    FichaField.ACQUISITION_DATE -> R.string.ficha_field_acquisition_date
    FichaField.PURCHASE_PRICE -> R.string.ficha_field_purchase_price
    FichaField.ESTIMATED_VALUE -> R.string.ficha_field_estimated_value
}

@StringRes
private fun FichaFormat.labelRes(): Int = when (this) {
    FichaFormat.PDF -> R.string.ficha_format_pdf
    FichaFormat.IMAGE -> R.string.ficha_format_image
}

@StringRes
private fun FichaFormat.hintRes(): Int = when (this) {
    FichaFormat.PDF -> R.string.ficha_format_pdf_hint
    FichaFormat.IMAGE -> R.string.ficha_format_image_hint
}
