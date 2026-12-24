package br.com.diecastcollector.feature.organization

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import br.com.diecastcollector.R
import br.com.diecastcollector.ui.components.HelpTopBarAction
import androidx.compose.ui.Alignment
import br.com.diecastcollector.ui.components.FormColumn
import br.com.diecastcollector.ui.components.MenuMaxHeight

/** Marcas de teste do formulário de coleção (T366). */
public object CollectionFormTags {
    public const val PARENT_MENU: String = "collection-form-parent-menu"
}

@Composable
public fun CollectionFormScreen(
    onDone: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: CollectionFormViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsState()

    LaunchedEffect(state.saved) {
        if (state.saved) onDone()
    }

    CollectionFormContent(
        state = state,
        onNameChange = viewModel::onNameChange,
        onDescriptionChange = viewModel::onDescriptionChange,
        onParentChange = viewModel::onParentChange,
        onSave = viewModel::onSave,
        onMessageShown = viewModel::onMessageShown,
        onCancel = onDone,
        modifier = modifier,
    )
}

@Composable
internal fun CollectionFormContent(
    state: CollectionFormUiState,
    onNameChange: (String) -> Unit,
    onDescriptionChange: (String) -> Unit,
    onParentChange: (String?) -> Unit,
    onSave: () -> Unit,
    onMessageShown: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val snackbarHostState = remember { SnackbarHostState() }

    val messageText = state.message?.text()

    LaunchedEffect(state.message) {
        messageText?.let {
            snackbarHostState.showSnackbar(it)
            onMessageShown()
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { padding ->
        // T336: salvar continua visível sem rolagem lateral em tablet e paisagem.
        FormColumn(
            modifier = Modifier.padding(padding),
            scrollable = true,
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onCancel,
                    modifier = Modifier.offset(x = (-12).dp),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = stringResource(R.string.action_back),
                    )
                }
                Text(
                    text = stringResource(
                        if (state.editing) {
                            R.string.collection_form_edit_title
                        } else {
                            R.string.collection_form_title
                        },
                    ),
                    style = MaterialTheme.typography.headlineSmall,
                    modifier = Modifier
                        .weight(1f)
                        .offset(x = (-8).dp),
                )
                HelpTopBarAction()
            }

            OutlinedTextField(
                value = state.name,
                onValueChange = onNameChange,
                label = { Text(stringResource(R.string.collection_form_name)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            OutlinedTextField(
                value = state.description,
                onValueChange = onDescriptionChange,
                label = { Text(stringResource(R.string.collection_form_description)) },
                minLines = 2,
                modifier = Modifier.fillMaxWidth(),
            )

            ParentPicker(
                state = state,
                onParentChange = onParentChange,
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Button(
                    onClick = onSave,
                    enabled = !state.saving && state.name.isNotBlank(),
                ) {
                    Text(stringResource(R.string.collection_form_save))
                }
                TextButton(onClick = onCancel) {
                    Text(stringResource(R.string.common_cancel))
                }
            }
        }
    }
}

@Composable
private fun ParentPicker(
    state: CollectionFormUiState,
    onParentChange: (String?) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    val selectedName = state.parents.firstOrNull { it.id == state.parentId }?.name
        ?: stringResource(R.string.collection_form_no_parent)

    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = stringResource(R.string.collection_form_parent),
            style = MaterialTheme.typography.labelLarge,
        )
        Box {
            TextButton(onClick = { expanded = true }) { Text(selectedName) }
            // T366/FR-319: coleção superior com muitas opções rola dentro do menu.
            DropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false },
                modifier = Modifier
                    .heightIn(max = MenuMaxHeight)
                    .testTag(CollectionFormTags.PARENT_MENU),
            ) {
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.collection_form_no_parent)) },
                    onClick = {
                        onParentChange(null)
                        expanded = false
                    },
                )
                state.parents.forEach { option ->
                    DropdownMenuItem(
                        text = { Text(option.name) },
                        onClick = {
                            onParentChange(option.id)
                            expanded = false
                        },
                    )
                }
            }
        }
    }
}
