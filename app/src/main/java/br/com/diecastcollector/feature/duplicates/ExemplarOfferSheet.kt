package br.com.diecastcollector.feature.duplicates

import androidx.compose.foundation.layout.Arrangement
import br.com.diecastcollector.ui.components.AppActionButton
import br.com.diecastcollector.ui.components.ActionEmphasis
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import br.com.diecastcollector.ui.components.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import br.com.diecastcollector.R
import br.com.diecastcollector.domain.model.Condition
import br.com.diecastcollector.domain.model.DuplicateAvailability
import br.com.diecastcollector.domain.model.DuplicateOffer
import br.com.diecastcollector.feature.catalog.labelRes
import br.com.diecastcollector.ui.components.FlowChipGroup

/**
 * Assunto da folha de disponibilidade: só o que ela exibe.
 *
 * Não carrega `exemplarId` de propósito — a folha não grava nada, apenas devolve a intenção
 * para quem a abriu (ficha, lista de exemplares ou Duplicados).
 */
public data class OfferSheetSubject(
    val internalCode: String,
    /** Linha secundária (modelo e cor). Vazia quando o chamador não tem esse dado. */
    val title: String,
    val condition: Condition,
    val offer: DuplicateOffer?,
)

/**
 * Intenção já validada da folha, à espera do aviso de exemplar único (FR-515a).
 *
 * O preço chega convertido porque a validação é do ViewModel: a folha só devolve texto.
 */
public data class PendingOffer(
    val availability: DuplicateAvailability,
    val condition: Condition?,
    val askingPrice: br.com.diecastcollector.domain.model.MoneyCents?,
    val notes: String,
)

/**
 * Marcação de disponibilidade de **qualquer** exemplar do acervo (T084 e T508, FR-066–FR-067,
 * FR-508).
 *
 * Troca, venda, ambos ou indisponível; a condição e o valor pretendido valem para a
 * proposta, não alteram o exemplar. A folha sempre parte da oferta atual do exemplar e só
 * grava no **Salvar** explícito — é ela a confirmação exigida por RN-004.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
public fun ExemplarOfferSheet(
    subject: OfferSheetSubject,
    saving: Boolean,
    onDismiss: () -> Unit,
    onSave: (DuplicateAvailability, Condition?, String, String) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var availability by remember(subject.internalCode) {
        mutableStateOf(subject.offer?.availability ?: DuplicateAvailability.SALE)
    }
    var condition by remember(subject.internalCode) {
        mutableStateOf(subject.offer?.condition ?: subject.condition)
    }
    var priceText by remember(subject.internalCode) {
        mutableStateOf(subject.offer?.askingPrice?.formatPtBr().orEmpty())
    }
    var notes by remember(subject.internalCode) {
        mutableStateOf(subject.offer?.notes.orEmpty())
    }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        // Os botões ficam fora da área rolável: com fonte a 200% eles caíam abaixo da dobra
        // e sumiam da folha. O conteúdo rola, as ações permanecem visíveis.
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = stringResource(R.string.duplicates_sheet_title),
                    style = MaterialTheme.typography.titleLarge,
                )
                Text(
                    text = listOfNotNull(
                        subject.internalCode,
                        subject.title.takeIf { it.isNotBlank() },
                    ).joinToString(" · "),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                Text(
                    text = stringResource(R.string.duplicates_sheet_availability),
                    style = MaterialTheme.typography.labelLarge,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    DuplicateAvailability.entries.take(2).forEach { option ->
                        FilterChip(
                            selected = availability == option,
                            onClick = { availability = option },
                            label = { Text(stringResource(option.labelRes())) },
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    DuplicateAvailability.entries.drop(2).forEach { option ->
                        FilterChip(
                            selected = availability == option,
                            onClick = { availability = option },
                            label = { Text(stringResource(option.labelRes())) },
                        )
                    }
                }

                Text(
                    text = stringResource(R.string.duplicates_sheet_condition),
                    style = MaterialTheme.typography.labelLarge,
                )
                // Cinco condições: em janela compacta com fonte ampliada a linha única
                // deixava a última fora da tela; o grupo passa a quebrar (T327, FR-313).
                FlowChipGroup {
                    Condition.entries.forEach { option ->
                        FilterChip(
                            selected = condition == option,
                            onClick = { condition = option },
                            label = { Text(stringResource(option.labelRes())) },
                        )
                    }
                }

                OutlinedTextField(
                    value = priceText,
                    onValueChange = { priceText = it },
                    label = { Text(stringResource(R.string.duplicates_sheet_price)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text(stringResource(R.string.duplicates_sheet_notes)) },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                horizontalArrangement = Arrangement.End,
            ) {
                TextButton(onClick = onDismiss) {
                    Text(stringResource(R.string.duplicates_sheet_cancel))
                }
                AppActionButton(
                    label = stringResource(R.string.duplicates_sheet_save),
                    emphasis = ActionEmphasis.PRIMARY,
                    onClick = { onSave(availability, condition, priceText, notes) },
                    enabled = !saving,
                    loading = saving,
                )
            }
        }
    }
}

/** Rótulo pt-BR da disponibilidade (Art. IV: texto só na apresentação). */
@Composable
internal fun DuplicateAvailability.labelRes(): Int = when (this) {
    DuplicateAvailability.TRADE -> R.string.duplicates_availability_trade
    DuplicateAvailability.SALE -> R.string.duplicates_availability_sale
    DuplicateAvailability.BOTH -> R.string.duplicates_availability_both
    DuplicateAvailability.UNAVAILABLE -> R.string.duplicates_availability_unavailable
}
