package br.com.diecastcollector.feature.settings

import androidx.compose.foundation.layout.Arrangement
import br.com.diecastcollector.ui.components.AppActionButton
import br.com.diecastcollector.ui.components.ActionEmphasis
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import br.com.diecastcollector.R
import br.com.diecastcollector.domain.model.RarityFamily
import br.com.diecastcollector.domain.model.RarityType
import br.com.diecastcollector.feature.catalog.label
import br.com.diecastcollector.ui.components.FilterChip
import br.com.diecastcollector.ui.components.FlowChipGroup
import br.com.diecastcollector.ui.components.FormColumn
import br.com.diecastcollector.ui.components.SubscreenTopBar

/** Tela «Tipos de raridade» em Ajustes (FR-3062, FR-3101). */
@Composable
public fun RarityTypesRoute(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: RarityTypesViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsState()
    val snackbar = remember { SnackbarHostState() }
    val message = state.message?.text()
    LaunchedEffect(state.message) {
        message?.let {
            snackbar.showSnackbar(it)
            viewModel.onMessageShown()
        }
    }

    var newName by remember { mutableStateOf("") }
    var newFamily by remember { mutableStateOf(RarityFamily.OTHER) }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing),
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = {
            SubscreenTopBar(
                title = stringResource(R.string.rarity_types_title),
                onBack = onBack,
                backContentDescription = stringResource(R.string.rarity_back),
            )
        },
    ) { padding ->
        FormColumn(
            modifier = Modifier.padding(padding),
            scrollable = true,
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(
                text = stringResource(R.string.rarity_types_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            OutlinedTextField(
                value = newName,
                onValueChange = { newName = it },
                label = { Text(stringResource(R.string.rarity_type_name)) },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
            )
            FlowChipGroup {
                RarityFamily.entries.forEach { family ->
                    FilterChip(
                        selected = newFamily == family,
                        onClick = { newFamily = family },
                        label = { Text(family.label()) },
                    )
                }
            }
            AppActionButton(
                label = stringResource(R.string.rarity_type_new),
                emphasis = ActionEmphasis.PRIMARY,
                onClick = {
                    viewModel.onCreate(newName, newFamily)
                    newName = ""
                },
                enabled = newName.isNotBlank() && !state.busy,
                modifier = Modifier.fillMaxWidth(),
            )

            RarityFamily.entries.forEach { family ->
                val types = state.types.filter { it.family == family }
                if (types.isEmpty()) return@forEach
                Text(text = family.label(), style = MaterialTheme.typography.titleSmall)
                types.forEach { type ->
                    RarityTypeRow(
                        type = type,
                        busy = state.busy,
                        onToggle = { viewModel.onToggle(type) },
                        onDelete = { viewModel.onDelete(type) },
                    )
                }
            }
        }
    }
}

@Composable
private fun RarityTypeRow(
    type: RarityType,
    busy: Boolean,
    onToggle: () -> Unit,
    onDelete: () -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = type.name,
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = stringResource(
                    if (type.isActive) R.string.rarity_type_active else R.string.rarity_type_inactive,
                ),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        type.description?.let {
            Text(
                text = it,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Row {
            if (type.isSystem) {
                Text(
                    text = stringResource(R.string.rarity_type_system),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            TextButton(onClick = onToggle, enabled = !busy) {
                Text(
                    stringResource(
                        if (type.isActive) R.string.rarity_type_inactive else R.string.rarity_type_active,
                    ),
                )
            }
            if (!type.isSystem) {
                TextButton(onClick = onDelete, enabled = !busy) {
                    Text(stringResource(R.string.rarity_type_delete))
                }
            }
        }
    }
}
