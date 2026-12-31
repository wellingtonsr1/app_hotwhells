package br.com.diecastcollector.feature.ads

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import br.com.diecastcollector.R
import br.com.diecastcollector.ui.format.formatMoneyPtBr
import br.com.diecastcollector.domain.model.AdClosureReason
import br.com.diecastcollector.domain.model.AdClosureValidationError
import br.com.diecastcollector.domain.model.AdClosureTarget
import br.com.diecastcollector.domain.model.AdvertisementClosure
import br.com.diecastcollector.domain.usecase.AdvertisementRules
import br.com.diecastcollector.feature.duplicates.ReceiptHistoryAction
import br.com.diecastcollector.feature.duplicates.closureReceiptAction
import br.com.diecastcollector.feature.receipts.ReceiptTags
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/** Seleção de motivo do encerramento com confirmação e descrição de Outro motivo. */
@Composable
public fun AdCloseReasonDialog(
    onDismiss: () -> Unit,
    onGaveUp: () -> Unit,
    onOther: (String) -> Unit,
    onSold: () -> Unit,
    onTraded: () -> Unit,
    adTitle: String? = null,
    adPrice: String? = null,
) {
    var selected by rememberSaveable { mutableStateOf<AdClosureReason?>(null) }
    var step by rememberSaveable { mutableStateOf(0) }
    var description by rememberSaveable { mutableStateOf("") }
    var descriptionError by rememberSaveable { mutableStateOf<Int?>(null) }

    BackHandler { onDismiss() }

    when (step) {
        0 -> AlertDialog(
            onDismissRequest = onDismiss,
            title = {
                Column {
                    Text(
                        text = stringResource(R.string.ads_close_title),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                    )
                    val subtitle = listOfNotNull(
                        adTitle?.takeIf { it.isNotBlank() },
                        adPrice?.takeIf { it.isNotBlank() },
                    ).joinToString(" • ")
                    if (subtitle.isNotEmpty()) {
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                            modifier = Modifier.padding(top = 4.dp),
                        )
                    }
                }
            },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                ) {
                    reasonOption(
                        selected = selected == AdClosureReason.SOLD,
                        label = stringResource(R.string.ads_close_reason_sold),
                        hint = stringResource(R.string.ads_close_reason_sold_hint),
                        tag = AdTags.CLOSE_REASON_SOLD,
                        onSelect = { selected = AdClosureReason.SOLD },
                    )
                    reasonOption(
                        selected = selected == AdClosureReason.TRADED,
                        label = stringResource(R.string.ads_close_reason_traded),
                        hint = stringResource(R.string.ads_close_reason_traded_hint),
                        tag = AdTags.CLOSE_REASON_TRADED,
                        onSelect = { selected = AdClosureReason.TRADED },
                    )
                    reasonOption(
                        selected = selected == AdClosureReason.GAVE_UP,
                        label = stringResource(R.string.ads_close_reason_gave_up),
                        hint = stringResource(R.string.ads_close_reason_gave_up_hint),
                        tag = AdTags.CLOSE_REASON_GAVE_UP,
                        onSelect = { selected = AdClosureReason.GAVE_UP },
                    )
                    reasonOption(
                        selected = selected == AdClosureReason.OTHER,
                        label = stringResource(R.string.ads_close_reason_other),
                        hint = stringResource(R.string.ads_close_reason_other_hint),
                        tag = AdTags.CLOSE_REASON_OTHER,
                        onSelect = { selected = AdClosureReason.OTHER },
                    )
                }
            },
            confirmButton = {
                Button(
                    enabled = selected != null,
                    shape = RoundedCornerShape(50),
                    contentPadding = PaddingValues(horizontal = 24.dp, vertical = 8.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = Color.White,
                    ),
                    modifier = Modifier.testTag(AdTags.CLOSE_CONTINUE),
                    onClick = { step = 1 },
                ) {
                    Text(
                        text = stringResource(R.string.ads_close_continue),
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = onDismiss,
                    colors = ButtonDefaults.textButtonColors(
                        contentColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f),
                    ),
                ) {
                    Text(stringResource(R.string.ad_cancel))
                }
            },
        )
        1 -> AlertDialog(
            onDismissRequest = onDismiss,
            title = { Text(stringResource(R.string.ads_close_title)) },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                ) {
                    val reason = selected
                    if (reason == AdClosureReason.OTHER) {
                        Text(
                            text = stringResource(R.string.ads_close_confirm_other),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        OutlinedTextField(
                            value = description,
                            onValueChange = {
                                description = it
                                descriptionError = null
                            },
                            label = { Text(stringResource(R.string.ads_close_reason_other_field)) },
                            singleLine = false,
                            isError = descriptionError != null,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag(AdTags.CLOSE_DESCRIPTION),
                        )
                        if (description.length >= AdvertisementRules.MAX_CLOSURE_DESCRIPTION) {
                            Text(
                                text = stringResource(
                                    R.string.ads_close_other_counter,
                                    description.length,
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        descriptionError?.let { errorRes ->
                            Text(
                                text = stringResource(errorRes),
                                color = MaterialTheme.colorScheme.error,
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.semantics {
                                    liveRegion = LiveRegionMode.Polite
                                },
                            )
                        }
                    } else {
                        Text(
                            text = stringResource(
                                when (reason) {
                                    AdClosureReason.SOLD -> R.string.ads_close_confirm_sold
                                    AdClosureReason.TRADED -> R.string.ads_close_confirm_traded
                                    else -> R.string.ads_close_confirm_gave_up
                                },
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(
                    modifier = Modifier.testTag(AdTags.CLOSE_CONFIRM),
                    onClick = {
                        when (selected) {
                            AdClosureReason.SOLD -> onSold()
                            AdClosureReason.TRADED -> onTraded()
                            AdClosureReason.GAVE_UP -> onGaveUp()
                            AdClosureReason.OTHER -> {
                                val errors = AdvertisementRules.validateClosure(
                                    AdClosureReason.OTHER,
                                    description,
                                )
                                when {
                                    AdClosureValidationError.CLOSURE_DESCRIPTION_REQUIRED in errors ->
                                        descriptionError = R.string.ads_close_description_required
                                    AdClosureValidationError.CLOSURE_DESCRIPTION_TOO_LONG in errors ->
                                        descriptionError = R.string.ads_close_description_too_long
                                    else -> onOther(description.trim())
                                }
                            }
                            null -> onDismiss()
                        }
                    },
                ) {
                    Text(
                        stringResource(
                            when (selected) {
                                AdClosureReason.SOLD -> R.string.ads_close_confirm_action_sold
                                AdClosureReason.TRADED -> R.string.ads_close_confirm_action_traded
                                else -> R.string.ads_close_confirm_action_close
                            },
                        ),
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = onDismiss) {
                    Text(stringResource(R.string.ad_cancel))
                }
            },
        )
    }
}

@Composable
private fun reasonOption(
    selected: Boolean,
    label: String,
    hint: String,
    tag: String,
    onSelect: () -> Unit,
) {
    val shape = RoundedCornerShape(16.dp)
    val container = if (selected) {
        MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
    } else {
        Color.Transparent
    }
    Row(
        verticalAlignment = Alignment.Top,
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(container)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onSelect)
            .heightIn(min = 48.dp)
            .padding(horizontal = 8.dp, vertical = 8.dp)
            .testTag(tag),
    ) {
        // Caixa da altura da primeira linha: o círculo fica no centro do título,
        // independente da altura da área de toque do RadioButton.
        Box(
            modifier = Modifier.height(with(LocalDensity.current) { 24.sp.toDp() }),
            contentAlignment = Alignment.Center,
        ) {
            RadioButton(
                selected = selected,
                onClick = null,
                colors = RadioButtonDefaults.colors(
                    selectedColor = MaterialTheme.colorScheme.primary,
                    unselectedColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.55f),
                ),
            )
        }
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(start = 8.dp),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = hint,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f),
            )
        }
    }
}

/** Seletor de exemplar do lote para vendido/trocado. */
@Composable
public fun AdCloseBatchDialog(
    targets: List<AdClosureTarget>,
    onDismiss: () -> Unit,
    onSelect: (AdClosureTarget) -> Unit,
) {
    BackHandler { onDismiss() }
    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.testTag(AdTags.CLOSE_BATCH_DIALOG),
        title = { Text(stringResource(R.string.ads_close_batch_title)) },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.verticalScroll(rememberScrollState()),
            ) {
                Text(
                    text = stringResource(R.string.ads_close_batch_warning),
                    style = MaterialTheme.typography.bodyMedium,
                )
                if (targets.none { it.selectable }) {
                    Text(
                        text = stringResource(R.string.ads_close_batch_empty),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
                targets.forEach { target ->
                    val enabled = target.selectable
                    val label = target.internalCode.ifBlank { target.modelName }
                    TextButton(
                        onClick = { onSelect(target) },
                        enabled = enabled,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag(AdTags.CLOSE_BATCH_ITEM),
                    ) {
                        Text(
                            if (enabled) {
                                label
                            } else {
                                stringResource(R.string.ads_close_batch_unavailable, label)
                            },
                        )
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.ad_cancel))
            }
        },
    )
}

/** Histórico append-only de encerramentos do anúncio. */
@Composable
public fun AdClosureHistoryDialog(
    closures: List<AdvertisementClosure>,
    onDismiss: () -> Unit,
    onOpenReceipt: ((String) -> Unit)? = null,
) {
    BackHandler { onDismiss() }
    val formatter = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm")
        .withZone(ZoneId.systemDefault())
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.ads_closure_history_title)) },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .testTag(AdTags.CLOSURE_HISTORY),
            ) {
                if (closures.isEmpty()) {
                    Text(
                        text = stringResource(R.string.ads_closure_history_empty),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                } else {
                    closures.forEach { closure ->
                        val label = when (closure.reason) {
                            AdClosureReason.SOLD -> R.string.ads_closure_reason_sold_label
                            AdClosureReason.TRADED -> R.string.ads_closure_reason_traded_label
                            AdClosureReason.GAVE_UP -> R.string.ads_closure_reason_gave_up_label
                            AdClosureReason.OTHER -> R.string.ads_closure_reason_other_label
                            null -> R.string.ads_closure_reason_non_informed
                        }
                        val date = closure.closedAt?.let { " em ${formatter.format(it)}" }.orEmpty()
                        val linked = if (closure.negotiationId != null) {
                            val amount = closure.linkedAmountCents?.let {
                                formatMoneyPtBr(it)
                            }
                            when (closure.reason) {
                                AdClosureReason.SOLD -> if (amount != null) {
                                    stringResource(R.string.ads_closure_linked_sale_amount, amount)
                                } else {
                                    stringResource(R.string.ads_closure_linked_sale)
                                }
                                AdClosureReason.TRADED -> if (amount != null) {
                                    stringResource(R.string.ads_closure_linked_trade_amount, amount)
                                } else {
                                    stringResource(R.string.ads_closure_linked_trade)
                                }
                                else -> null
                            }
                        } else {
                            null
                        }
                        Column {
                            Text(
                                text = stringResource(label) + date,
                                style = MaterialTheme.typography.bodyLarge,
                            )
                            closure.description?.takeIf { it.isNotBlank() }?.let { text ->
                                Text(
                                    text = text,
                                    style = MaterialTheme.typography.bodySmall,
                                )
                            }
                            linked?.let { text ->
                                Text(
                                    text = text,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            val receiptAction = closureReceiptAction(closure)
                            val negotiationId = closure.negotiationId
                            if (receiptAction != null && negotiationId != null && onOpenReceipt != null) {
                                TextButton(
                                    onClick = { onOpenReceipt(negotiationId) },
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag(ReceiptTags.closureAction(closure.id)),
                                ) {
                                    Text(
                                        text = stringResource(
                                            when (receiptAction) {
                                                ReceiptHistoryAction.EMIT -> R.string.receipt_history_emit
                                                ReceiptHistoryAction.VIEW -> R.string.receipt_history_view
                                            },
                                        ),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.common_close))
            }
        },
    )
}
