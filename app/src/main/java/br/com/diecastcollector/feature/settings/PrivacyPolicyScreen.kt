package br.com.diecastcollector.feature.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import br.com.diecastcollector.R
import br.com.diecastcollector.ui.components.BackTopBarAction
import br.com.diecastcollector.ui.components.HelpTopBarAction
import androidx.compose.ui.Alignment
import androidx.compose.foundation.layout.Row
import br.com.diecastcollector.ui.components.FormColumn

/**
 * Política de privacidade dentro do app (T132, FR-172).
 *
 * O texto descreve o que o app faz de fato: nada sai do aparelho, não há conta, telemetria
 * nem anúncio. Link de referência só abre quando a pessoa toca nele.
 */
@Composable
public fun PrivacyPolicyScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    // T369: a política mantém linha de leitura em E (FR-311). Tela empilhada, sem
    // Scaffold: reserva a barra de status e a de navegação aqui.
    FormColumn(
        modifier = modifier.windowInsetsPadding(WindowInsets.safeDrawing),
        scrollable = true,
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            BackTopBarAction(
                onClick = onBack,
                contentDescription = stringResource(R.string.privacy_back),
            )
            Text(
                text = stringResource(R.string.privacy_title),
                style = MaterialTheme.typography.headlineSmall,
                modifier = Modifier.weight(1f),
            )
            HelpTopBarAction()
        }
        Text(
            text = stringResource(R.string.privacy_body),
            style = MaterialTheme.typography.bodyMedium,
        )
        Text(
            text = stringResource(R.string.backup_promise_shared),
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}
