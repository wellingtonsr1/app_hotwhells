package br.com.diecastcollector.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import br.com.diecastcollector.R
import br.com.diecastcollector.feature.help.HelpElementRef

/**
 * Folha da ajuda rápida de um campo (T1036, FR-1030/FR-1032).
 *
 * Mostra exatamente o que o manual publica para o `elementos:`: texto, regra e exemplo.
 * A folha é estado da tela (`rememberSaveable` no botão), então girar a tela mantém a mesma
 * folha e o mesmo texto — a leitura é refeita do cache do pacote, nunca de texto embutido.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun HelpFieldSheet(
    element: HelpElementRef?,
    failed: Boolean,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 480.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp)
                .padding(bottom = 24.dp)
                .semantics { liveRegion = LiveRegionMode.Polite },
        ) {
            when {
                element != null -> ElementBody(element)
                failed -> Text(
                    text = stringResource(R.string.help_field_error),
                    style = MaterialTheme.typography.bodyLarge,
                )
                else -> {
                    Spacer(Modifier.height(8.dp))
                    CircularProgressIndicator()
                }
            }

            TextButton(onClick = onDismiss, modifier = Modifier.padding(top = 8.dp)) {
                Text(stringResource(R.string.help_field_close))
            }
        }
    }
}

@Composable
private fun ElementBody(ref: HelpElementRef) {
    val element = ref.element
    Text(text = element.label, style = MaterialTheme.typography.titleMedium)
    Spacer(Modifier.height(8.dp))
    Text(text = element.text, style = MaterialTheme.typography.bodyMedium)

    element.rule?.let { rule ->
        Spacer(Modifier.height(12.dp))
        Text(
            text = stringResource(R.string.help_field_rule),
            style = MaterialTheme.typography.labelLarge,
        )
        Text(text = rule, style = MaterialTheme.typography.bodyMedium)
    }

    element.example?.let { example ->
        Spacer(Modifier.height(12.dp))
        Text(
            text = stringResource(R.string.help_field_example),
            style = MaterialTheme.typography.labelLarge,
        )
        Text(text = example, style = MaterialTheme.typography.bodyMedium)
    }
}
