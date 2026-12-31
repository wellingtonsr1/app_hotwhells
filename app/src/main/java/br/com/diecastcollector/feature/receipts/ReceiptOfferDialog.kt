package br.com.diecastcollector.feature.receipts

import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import br.com.diecastcollector.R

/**
 * Oferta pós-conclusão de negociação (SPEC 040, ui-contract.md).
 *
 * Aparece somente depois de a negociação e seus efeitos estarem persistidos. Back do sistema
 * e toque fora equivalem a **Concluir sem comprovante** — nunca cria comprovante.
 */
@Composable
public fun ReceiptOfferDialog(
    onEmit: () -> Unit,
    onDecline: () -> Unit,
    modifier: Modifier = Modifier,
) {
    AlertDialog(
        onDismissRequest = onDecline,
        modifier = modifier.testTag(ReceiptTags.OFFER_DIALOG),
        title = {
            Text(
                text = stringResource(R.string.receipt_offer_title),
                style = MaterialTheme.typography.headlineSmall,
            )
        },
        text = { Text(stringResource(R.string.receipt_offer_text)) },
        confirmButton = {
            TextButton(
                onClick = onEmit,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag(ReceiptTags.OFFER_EMIT),
            ) {
                Text(stringResource(R.string.receipt_offer_emit))
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDecline,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag(ReceiptTags.OFFER_DECLINE),
            ) {
                Text(stringResource(R.string.receipt_offer_decline))
            }
        },
    )
}
