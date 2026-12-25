package br.com.diecastcollector.feature.settings

import androidx.compose.foundation.layout.Arrangement
import br.com.diecastcollector.ui.components.ActionPresentation
import br.com.diecastcollector.ui.components.AppActionButton
import br.com.diecastcollector.ui.components.ActionEmphasis
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.size
import androidx.compose.ui.unit.dp
import br.com.diecastcollector.R
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

/**
 * Aviso visível de backup manual pendente (spec 017, FR-004).
 *
 * Só aparece quando o lembrete está habilitado e nunca houve backup ou o intervalo venceu;
 * mostra a data do último backup (ou “nunca”) e leva direto à tela de backup. Desligar o
 * lembrete (intervalo 0) suprime o aviso, por escolha explícita da pessoa.
 */
@Composable
public fun BackupWarningCard(
    reminder: BackupReminder,
    onCreateBackup: () -> Unit,
    modifier: Modifier = Modifier,
    now: Instant = Instant.now(),
) {
    if (!reminder.isOverdue(now)) return

    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.errorContainer,
        ),
    ) {
        // Aviso compacto: mantém o lembrete visível sem empurrar o card principal e os
        // indicadores rápidos para fora da primeira tela (SC-001).
        Row(
            modifier = Modifier.padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Filled.Warning,
                contentDescription = null,
                modifier = Modifier.size(24.dp),
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = stringResource(R.string.settings_backup_warning_title),
                    style = MaterialTheme.typography.titleSmall,
                )
                Text(
                    text = reminder.lastBackupAt?.let { last ->
                        stringResource(
                            R.string.settings_backup_reminder_last,
                            WARNING_DATE.format(last),
                        )
                    } ?: stringResource(R.string.settings_backup_reminder_never),
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            AppActionButton(
                label = stringResource(R.string.settings_backup_warning_action),
                emphasis = ActionEmphasis.PRIMARY,
                onClick = onCreateBackup,
                presentation = ActionPresentation.COMPACT,
            )
        }
    }
}

private val WARNING_DATE: DateTimeFormatter =
    DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM)
        .withLocale(java.util.Locale("pt", "BR"))
        .withZone(ZoneId.systemDefault())
