package br.com.diecastcollector.feature.settings

import androidx.compose.foundation.layout.Arrangement
import br.com.diecastcollector.ui.components.AppActionButton
import br.com.diecastcollector.ui.components.ActionEmphasis
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import br.com.diecastcollector.R
import br.com.diecastcollector.domain.model.PhotoIntegrity

/**
 * Aviso de restauração incompleta (spec 017, FR-007).
 *
 * Aparece quando existem fotos referenciadas no banco sem arquivo no aparelho — o estado
 * típico de uma restauração que trouxe só o backup do sistema. A contagem é informada e o
 * caminho para recuperar é o pacote manual.
 */
@Composable
public fun PhotoMissingCard(
    integrity: PhotoIntegrity,
    onRestoreBackup: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (integrity.missing <= 0) return

    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.secondaryContainer,
        ),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                text = stringResource(R.string.photo_restore_missing_title),
                style = MaterialTheme.typography.titleMedium,
            )
            Text(
                text = pluralStringResource(
                    R.plurals.photo_restore_missing_body,
                    integrity.missing,
                    integrity.missing,
                ),
            )
            AppActionButton(
                label = stringResource(R.string.photo_restore_missing_action),
                emphasis = ActionEmphasis.PRIMARY,
                onClick = onRestoreBackup,
            )
        }
    }
}
