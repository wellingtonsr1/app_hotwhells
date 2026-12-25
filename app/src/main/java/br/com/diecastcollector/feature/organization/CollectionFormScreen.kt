package br.com.diecastcollector.feature.organization

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import br.com.diecastcollector.R
import br.com.diecastcollector.ui.components.ActionEmphasis
import br.com.diecastcollector.ui.components.AppActionButton
import br.com.diecastcollector.ui.components.FormColumn
import br.com.diecastcollector.ui.components.HelpTopBarAction
import br.com.diecastcollector.ui.components.MenuMaxHeight
import br.com.diecastcollector.ui.components.SubscreenTopBar

/** Marcas de teste do formulário de coleção (T366). */
public object CollectionFormTags {
    public const val PARENT_MENU: String = "collection-form-parent-menu"
    public const val PARENT_FIELD: String = "collection-form-parent-field"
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
    // Padrão do app (edição de exemplar): rota de saída com dados digitados pede confirmação.
    var showDiscardDialog by rememberSaveable { mutableStateOf(false) }
    val requestExit: () -> Unit = {
        if (state.hasPendingChanges) showDiscardDialog = true else onCancel()
    }
    BackHandler(enabled = state.hasPendingChanges) { showDiscardDialog = true }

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
        // Esmaecer o rodapé separa a ação fixa do conteúdo que rola atrás dele.
        bottomBar = {
            Surface(tonalElevation = 3.dp) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .imePadding()
                        .padding(horizontal = 20.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    AppActionButton(
                        label = stringResource(R.string.common_cancel),
                        emphasis = ActionEmphasis.SECONDARY,
                        onClick = requestExit,
                        modifier = Modifier.weight(1f),
                    )
                    AppActionButton(
                        label = stringResource(R.string.collection_form_save),
                        emphasis = ActionEmphasis.PRIMARY,
                        onClick = onSave,
                        enabled = !state.saving && state.name.isNotBlank(),
                        loading = state.saving,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            // Cabeçalho fixo, igual às outras subtelas: a seta acompanha o formulário.
            SubscreenTopBar(
                title = stringResource(
                    if (state.editing) {
                        R.string.collection_form_edit_title
                    } else {
                        R.string.collection_form_title
                    },
                ),
                onBack = requestExit,
                backContentDescription = stringResource(R.string.action_back),
            ) {
                HelpTopBarAction()
            }

            // T336: salvar continua visível sem rolagem lateral em tablet e paisagem.
            // O teclado é reservado pelo rodapé fixo, por isso a coluna não o reserva duas vezes.
            FormColumn(
                modifier = Modifier.weight(1f),
                scrollable = true,
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
                // 12 dp é o espaço entre campos dos outros formulários (desejo, ajustes).
                verticalArrangement = Arrangement.spacedBy(16.dp),
                imeInsets = WindowInsets(0.dp, 0.dp, 0.dp, 0.dp),
            ) {
                // O nome é obrigatório: o rótulo diz isso e explica o botão salvar desativado.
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
            }
        }
    }

    if (showDiscardDialog) {
        AlertDialog(
            onDismissRequest = { showDiscardDialog = false },
            title = { Text(stringResource(R.string.collection_form_discard_title)) },
            text = { Text(stringResource(R.string.collection_form_discard_message)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDiscardDialog = false
                        onCancel()
                    },
                ) {
                    Text(
                        text = stringResource(R.string.collection_form_discard_confirm),
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showDiscardDialog = false }) {
                    Text(stringResource(R.string.collection_form_discard_keep))
                }
            },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ParentPicker(
    state: CollectionFormUiState,
    onParentChange: (String?) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    val selectedName = state.parents.firstOrNull { it.id == state.parentId }?.name
        ?: stringResource(R.string.collection_form_no_parent)

    // Campo de lista suspensa com seta: o texto solto em vermelho parecia link ou erro.
    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = it },
    ) {
        OutlinedTextField(
            value = selectedName,
            onValueChange = {},
            readOnly = true,
            label = { Text(stringResource(R.string.collection_form_parent)) },
            trailingIcon = {
                ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded)
            },
            modifier = Modifier
                .fillMaxWidth()
                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                .testTag(CollectionFormTags.PARENT_FIELD),
        )
        // T366/FR-319: coleção superior com muitas opções rola dentro do menu.
        ExposedDropdownMenu(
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
