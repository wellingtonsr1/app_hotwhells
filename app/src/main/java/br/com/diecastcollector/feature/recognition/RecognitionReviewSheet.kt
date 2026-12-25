package br.com.diecastcollector.feature.recognition

import androidx.compose.foundation.layout.Arrangement
import br.com.diecastcollector.ui.components.AppActionButton
import br.com.diecastcollector.ui.components.ActionEmphasis
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import br.com.diecastcollector.R
import br.com.diecastcollector.domain.model.RecognitionSource
import br.com.diecastcollector.domain.recognition.RecognitionField
import br.com.diecastcollector.domain.recognition.RecognitionProposal
import br.com.diecastcollector.domain.recognition.RecognitionSuggestion
import br.com.diecastcollector.ui.components.formMaxWidth
import kotlin.math.roundToInt

/**
 * Revisão de sugestões com aceite campo a campo (T127, FR-104).
 *
 * A folha não grava nada: só devolve, em [onApply], os campos que o usuário marcou. Cada
 * sugestão nasce **desmarcada** — aceitar é um ato explícito por campo, não um efeito de
 * abrir a folha. Quando a leitura foi inconclusiva, a folha diz "não identificado" e não
 * oferece nenhum campo para aplicar (FR-105).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
public fun RecognitionReviewSheet(
    proposal: RecognitionProposal,
    onApply: (Map<RecognitionField, String>) -> Unit,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
) {
    // Folha de decisão, não de navegação: aberta pela metade as ações fixas ficavam abaixo
    // do recorte da folha em paisagem (T368/FR-317).
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = sheetState,
        modifier = modifier,
    ) {
        RecognitionReviewContent(
            proposal = proposal,
            onApply = onApply,
            onDismissRequest = onDismissRequest,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

/**
 * Corpo da revisão, sem a folha (T368, FR-317).
 *
 * O corpo rola por conta própria e as ações ficam no rodapé, fora da rolagem: com seis
 * sugestões a folha crescia e "Aplicar selecionados" saía da janela em paisagem. A largura
 * de leitura ([formMaxWidth]) deixa a coluna centralizada em vez de esticar a linha por
 * 1.000 dp no tablet. Fica separado para o teste medir a folha inteira em paisagem real e
 * o corpo em 360/1.000 dp sem depender da janela do diálogo.
 */
@Composable
internal fun RecognitionReviewContent(
    proposal: RecognitionProposal,
    onApply: (Map<RecognitionField, String>) -> Unit,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var acceptedFields by remember { mutableStateOf(emptySet<RecognitionField>()) }

    Column(modifier = modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .weight(1f, fill = false)
                .fillMaxWidth(),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = formMaxWidth)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = stringResource(R.string.recognition_review_title),
                    style = MaterialTheme.typography.titleLarge,
                )
                Text(
                    text = stringResource(
                        R.string.recognition_review_origin,
                        originLabel(proposal.source),
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                if (!proposal.identified) {
                    Text(
                        text = stringResource(R.string.recognition_review_unidentified_title),
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Text(text = stringResource(R.string.recognition_review_unidentified_body))
                    AppActionButton(
                        label = stringResource(R.string.recognition_review_dismiss),
                        emphasis = ActionEmphasis.TERTIARY,
                        onClick = onDismissRequest,
                        modifier = Modifier.fillMaxWidth(),
                    )
                } else {
                    SuggestionList(
                        proposal = proposal,
                        acceptedFields = acceptedFields,
                        onAcceptedFieldsChange = { acceptedFields = it },
                    )
                }
            }
        }

        if (proposal.identified) {
            ReviewActions(
                proposal = proposal,
                acceptedFields = acceptedFields,
                onApply = onApply,
                onDismissRequest = onDismissRequest,
            )
        }
    }
}

@Composable
private fun SuggestionList(
    proposal: RecognitionProposal,
    acceptedFields: Set<RecognitionField>,
    onAcceptedFieldsChange: (Set<RecognitionField>) -> Unit,
) {
    Text(
        text = stringResource(R.string.recognition_review_intro),
        style = MaterialTheme.typography.bodyMedium,
    )

    proposal.suggestions.forEachIndexed { index, suggestion ->
        if (index > 0) HorizontalDivider()
        ReviewRow(
            suggestion = suggestion,
            accepted = suggestion.field in acceptedFields,
            onToggle = { checked ->
                onAcceptedFieldsChange(
                    if (checked) {
                        acceptedFields + suggestion.field
                    } else {
                        acceptedFields - suggestion.field
                    },
                )
            },
        )
    }

    if (proposal.suggestions.size > 1) {
        TextButton(
            onClick = {
                onAcceptedFieldsChange(
                    if (acceptedFields.size == proposal.suggestions.size) {
                        emptySet()
                    } else {
                        proposal.suggestions.map { it.field }.toSet()
                    },
                )
            },
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                stringResource(
                    if (acceptedFields.size == proposal.suggestions.size) {
                        R.string.recognition_review_clear
                    } else {
                        R.string.recognition_review_accept_all
                    },
                ),
            )
        }
    }
}

/** Rodapé fixo da folha: as duas ações nunca entram na rolagem (T368). */
@Composable
private fun ReviewActions(
    proposal: RecognitionProposal,
    acceptedFields: Set<RecognitionField>,
    onApply: (Map<RecognitionField, String>) -> Unit,
    onDismissRequest: () -> Unit,
) {
    HorizontalDivider()
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            modifier = Modifier
                .widthIn(max = formMaxWidth)
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AppActionButton(
                label = stringResource(R.string.recognition_review_dismiss),
                emphasis = ActionEmphasis.TERTIARY,
                onClick = onDismissRequest,
                modifier = Modifier.weight(1f),
            )
            AppActionButton(
                label = stringResource(R.string.recognition_review_apply),
                emphasis = ActionEmphasis.PRIMARY,
                onClick = {
                    onApply(
                        proposal.suggestions
                            .filter { it.field in acceptedFields }
                            .associate { it.field to it.value },
                    )
                },
                enabled = acceptedFields.isNotEmpty(),
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun ReviewRow(
    suggestion: RecognitionSuggestion,
    accepted: Boolean,
    onToggle: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("recognition-field-${suggestion.field.name}")
            .toggleable(
                value = accepted,
                role = Role.Checkbox,
                onValueChange = onToggle,
            )
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Checkbox(checked = accepted, onCheckedChange = null)
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = fieldLabel(suggestion.field),
                style = MaterialTheme.typography.labelLarge,
            )
            Text(
                text = suggestion.value,
                style = MaterialTheme.typography.bodyLarge,
            )
            Text(
                text = stringResource(
                    R.string.recognition_review_confidence,
                    (suggestion.confidence * 100).roundToInt(),
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
internal fun fieldLabel(field: RecognitionField): String = stringResource(
    when (field) {
        RecognitionField.MANUFACTURER -> R.string.recognition_field_manufacturer
        RecognitionField.MODEL -> R.string.recognition_field_model
        RecognitionField.SERIES -> R.string.recognition_field_series
        RecognitionField.YEAR -> R.string.recognition_field_year
        RecognitionField.VARIANT -> R.string.recognition_field_variant
        RecognitionField.CODE -> R.string.recognition_field_code
    },
)

/**
 * OCR só aparece aqui ao reabrir um resultado antigo: a spec 019 removeu o provedor e não
 * existe fluxo que produza `RecognitionSource.OCR`; o rótulo fica para leitura histórica.
 */
@Composable
private fun originLabel(source: RecognitionSource): String = stringResource(
    when (source) {
        RecognitionSource.PHOTO -> R.string.recognition_source_photo
        RecognitionSource.OCR -> R.string.recognition_source_ocr
        RecognitionSource.BARCODE -> R.string.recognition_source_barcode
        RecognitionSource.CATALOG -> R.string.recognition_source_catalog
    },
)
