package br.com.diecastcollector.feature.ads

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import br.com.diecastcollector.R
import br.com.diecastcollector.ui.components.ActionEmphasis
import br.com.diecastcollector.ui.components.AppActionButton

/**
 * Preferências comerciais (spec 038, US4).
 *
 * Salvar é ação explícita: guarda os dados comerciais atuais como padrão para novos anúncios.
 * Limpar apaga a chave `ads.preferences`; nenhum anúncio é apagado.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
public fun AdPreferencesSheet(
    onSaveCurrent: () -> Unit,
    onClear: () -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .testTag(AdTags.PREFERENCES),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = stringResource(R.string.ad_prefs_title),
                style = MaterialTheme.typography.titleLarge,
            )
            Text(
                text = stringResource(R.string.ad_prefs_hint),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            AppActionButton(
                label = stringResource(R.string.ad_prefs_save_current),
                emphasis = ActionEmphasis.PRIMARY,
                onClick = onSaveCurrent,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp),
            )
            AppActionButton(
                label = stringResource(R.string.ad_prefs_clear),
                emphasis = ActionEmphasis.SECONDARY,
                onClick = onClear,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp),
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
            ) {
                AppActionButton(
                    label = stringResource(R.string.ad_close),
                    emphasis = ActionEmphasis.SECONDARY,
                    onClick = onDismiss,
                    modifier = Modifier.heightIn(min = 48.dp),
                )
            }
        }
    }
}
