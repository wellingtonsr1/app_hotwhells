package br.com.diecastcollector.feature.labels

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import br.com.diecastcollector.R

/**
 * Seleção para o lote de etiquetas (T027, FR-4013, FR-4014, FR-4017, NFR-4007).
 *
 * Lista com caixa de marcação, quantidade de cópias por item e a ação fixa no rodapé. A
 * tela não guarda estado: recebe [LabelsUiState] e devolve intenções.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
public fun LabelSelectionContent(
    state: LabelsUiState,
    onToggle: (String) -> Unit,
    onCopiesChange: (String, Int) -> Unit,
    onPreview: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.labels_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
                    }
                },
            )
        },
        bottomBar = {
            Surface(tonalElevation = 3.dp) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = pluralStringResource(
                            R.plurals.labels_units,
                            state.totalLabels,
                            state.totalLabels,
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("labels_total"),
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Button(
                        onClick = onPreview,
                        enabled = state.hasSelection,
                        modifier = Modifier.testTag("labels_preview"),
                    ) {
                        Text(stringResource(R.string.labels_preview))
                    }
                }
            }
        },
    ) { espaco ->
        Column(
            modifier = Modifier
                .padding(espaco)
                .fillMaxSize(),
        ) {
            if (state.duplicates.isNotEmpty()) {
                Text(
                    text = stringResource(R.string.labels_repeat_warning),
                    modifier = Modifier
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                        .testTag("labels_repeat_warning"),
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            if (!state.loading && state.available.isEmpty()) {
                Text(
                    text = stringResource(R.string.labels_empty),
                    modifier = Modifier.padding(16.dp),
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            LazyColumn(modifier = Modifier.fillMaxSize()) {
                items(state.available, key = { it.entityId }) { item ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onToggle(item.entityId) }
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Checkbox(
                            checked = state.isSelected(item.entityId),
                            onCheckedChange = { onToggle(item.entityId) },
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(text = item.name, style = MaterialTheme.typography.bodyLarge)
                            Text(
                                text = item.code,
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }
                        if (state.isSelected(item.entityId)) {
                            IconButton(
                                onClick = { onCopiesChange(item.entityId, -1) },
                                modifier = Modifier.testTag("labels_minus_${item.code}"),
                            ) {
                                Icon(Icons.Filled.Remove, contentDescription = stringResource(R.string.labels_remove_copy))
                            }
                            Text(
                                text = state.copiesOf(item.entityId).toString(),
                                modifier = Modifier.testTag("labels_copies_${item.code}"),
                                style = MaterialTheme.typography.titleMedium,
                            )
                            IconButton(
                                onClick = { onCopiesChange(item.entityId, 1) },
                                modifier = Modifier.testTag("labels_plus_${item.code}"),
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = stringResource(R.string.labels_add_copy))
                            }
                        }
                    }
                }
            }
        }
    }
}

/** Rota da seleção: liga o estado do ViewModel à tela sem estado. */
@Composable
public fun LabelSelectionRoute(
    onPreview: () -> Unit,
    onBack: () -> Unit,
    viewModel: LabelsViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsState()
    LabelSelectionContent(
        state = state,
        onToggle = viewModel::onToggle,
        onCopiesChange = viewModel::onCopiesChange,
        onPreview = {
            viewModel.rememberSelection()
            onPreview()
        },
        onBack = onBack,
    )
}
