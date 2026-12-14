package br.com.diecastcollector.feature.labels

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import br.com.diecastcollector.R
import br.com.diecastcollector.domain.label.LabelResolution

/**
 * Leitura de etiqueta (T037, FR-4038, FR-4041, FR-4043, FR-4044, NFR-4007).
 *
 * O campo de digitação fica sempre visível: uma etiqueta danificada não impede encontrar o
 * registro. A foto estática e o ML Kit entram no mesmo caminho de validação do campo.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
public fun LabelScanContent(
    state: LabelScanUiState,
    onTextChange: (String) -> Unit,
    onRead: () -> Unit,
    onOpenExemplar: (String) -> Unit,
    onOpenLocation: (String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.label_scan_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
                    }
                },
            )
        },
    ) { espaco ->
        Column(
            modifier = Modifier
                .padding(espaco)
                .padding(16.dp)
                .fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            OutlinedTextField(
                value = state.text,
                onValueChange = onTextChange,
                label = { Text(stringResource(R.string.label_scan_field)) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("scan_field"),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = onRead,
                    enabled = state.text.isNotBlank() && !state.reading,
                    modifier = Modifier.testTag("scan_action"),
                ) {
                    Text(stringResource(R.string.label_scan_action))
                }
            }

            val resolucao = state.resolution
            if (resolucao != null) {
                val mensagem = when (resolucao) {
                    is LabelResolution.UnknownLabel -> stringResource(R.string.label_scan_unknown)
                    is LabelResolution.UnsupportedVersion -> stringResource(R.string.label_scan_version)
                    is LabelResolution.MalformedPayload -> stringResource(R.string.label_scan_malformed)
                    is LabelResolution.InvalidCode -> stringResource(R.string.label_scan_invalid_code)
                    is LabelResolution.NotFound -> stringResource(R.string.label_scan_not_found)
                    is LabelResolution.LocationArchived -> stringResource(R.string.label_scan_archived)
                    is LabelResolution.Exemplar, is LabelResolution.Location -> null
                }
                if (mensagem != null) {
                    Text(
                        text = mensagem,
                        modifier = Modifier.testTag("scan_message"),
                        style = MaterialTheme.typography.bodyLarge,
                    )
                }
                when (resolucao) {
                    is LabelResolution.Exemplar -> Button(
                        onClick = { onOpenExemplar(resolucao.id) },
                        modifier = Modifier.testTag("scan_open_exemplar"),
                    ) {
                        Text(stringResource(R.string.label_scan_open_exemplar))
                    }

                    is LabelResolution.Location, is LabelResolution.LocationArchived -> {
                        val id = (resolucao as? LabelResolution.Location)?.id
                            ?: (resolucao as LabelResolution.LocationArchived).id
                        Button(
                            onClick = { onOpenLocation(id) },
                            modifier = Modifier.testTag("scan_open_location"),
                        ) {
                            Text(stringResource(R.string.label_scan_open_location))
                        }
                    }

                    else -> Unit
                }
            }
        }
    }
}

/** Rota da leitura: uma só tela para o QR e para o código digitado. */
@Composable
public fun LabelScanRoute(
    onOpenExemplar: (String) -> Unit,
    onOpenLocation: (String) -> Unit,
    onBack: () -> Unit,
    viewModel: LabelScanViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsState()
    LabelScanContent(
        state = state,
        onTextChange = viewModel::onTextChange,
        onRead = { viewModel.onRead() },
        onOpenExemplar = onOpenExemplar,
        onOpenLocation = onOpenLocation,
        onBack = onBack,
    )
}
