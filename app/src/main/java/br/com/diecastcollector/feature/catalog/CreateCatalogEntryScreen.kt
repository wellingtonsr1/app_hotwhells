package br.com.diecastcollector.feature.catalog

import androidx.compose.foundation.layout.Arrangement
import br.com.diecastcollector.ui.components.AppActionButton
import br.com.diecastcollector.ui.components.ActionEmphasis
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.offset
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import br.com.diecastcollector.R
import br.com.diecastcollector.ui.components.HelpFieldButton
import br.com.diecastcollector.feature.help.HelpElementIds
import br.com.diecastcollector.ui.components.HelpTopBarAction
import androidx.compose.ui.Alignment
import androidx.compose.foundation.layout.Row
import br.com.diecastcollector.ui.components.FormColumn
import br.com.diecastcollector.ui.theme.DiecastTheme

/**
 * Cadastro da primeira miniatura: fabricante, modelo e escala.
 *
 * A variante, o exemplar e as fotos vêm na tela seguinte — aqui só se resolve o que
 * identifica o carro, para não criar uma variante que ninguém consegue completar.
 */
@Composable
public fun CreateCatalogEntryScreen(
    onModelCreated: (modelId: String) -> Unit,
    modifier: Modifier = Modifier,
    onBack: () -> Unit = {},
    viewModel: CreateCatalogEntryViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }

    val messageText = state.message?.text()

    LaunchedEffect(state.message) {
        messageText?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.onMessageShown()
        }
    }
    LaunchedEffect(state.createdModelId) {
        state.createdModelId?.let(onModelCreated)
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { padding ->
        Surface(modifier = Modifier.fillMaxSize()) {
            // Largura de leitura limitada a 720 dp e centralizada em tablet (T334).
            FormColumn(
                modifier = Modifier.padding(padding),
                scrollable = true,
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.offset(x = (-12).dp),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.action_back),
                        )
                    }
                    Text(
                        text = stringResource(R.string.create_entry_title),
                        style = MaterialTheme.typography.headlineSmall,
                        modifier = Modifier
                            .weight(1f)
                            .offset(x = (-8).dp),
                    )
                    HelpTopBarAction()
                }
                Text(
                    text = stringResource(R.string.create_entry_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                OutlinedTextField(
                    value = state.manufacturer,
                    onValueChange = viewModel::onManufacturerChange,
                    label = { Text(stringResource(R.string.create_entry_manufacturer)) },
                    singleLine = true,
                    trailingIcon = {
                        HelpFieldButton(
                            elementId = HelpElementIds.CREATE_MANUFACTURER,
                            label = stringResource(R.string.create_entry_manufacturer),
                        )
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
                ManufacturerAutocomplete(
                    query = state.manufacturer,
                    availableManufacturers = state.availableManufacturers,
                    onSelectManufacturer = viewModel::onSelectManufacturerSuggestion,
                )
                OutlinedTextField(
                    value = state.model,
                    onValueChange = viewModel::onModelChange,
                    label = { Text(stringResource(R.string.create_entry_model)) },
                    singleLine = true,
                    trailingIcon = {
                        HelpFieldButton(
                            elementId = HelpElementIds.CREATE_MODEL,
                            label = stringResource(R.string.create_entry_model),
                        )
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
                ModelAutocomplete(
                    query = state.model,
                    availableModels = state.availableModels,
                    onSelectModel = viewModel::onSelectModelSuggestion,
                )
                OutlinedTextField(
                    value = state.scale,
                    onValueChange = viewModel::onScaleChange,
                    label = { Text(stringResource(R.string.create_entry_scale)) },
                    singleLine = true,
                    trailingIcon = {
                        HelpFieldButton(
                            elementId = HelpElementIds.CREATE_SCALE,
                            label = stringResource(R.string.create_entry_scale),
                        )
                    },
                    modifier = Modifier.fillMaxWidth(),
                )

                AppActionButton(
                    label = stringResource(R.string.create_entry_save),
                    emphasis = ActionEmphasis.PRIMARY,
                    onClick = viewModel::onSave,
                    enabled = !state.saving,
                    loading = state.saving,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun CreateCatalogEntryPreview() {
    DiecastTheme {
        Surface {
            Column(modifier = Modifier.padding(PaddingValues(20.dp))) {
                Text(text = "Novo modelo", style = MaterialTheme.typography.headlineSmall)
            }
        }
    }
}
