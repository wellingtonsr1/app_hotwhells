package br.com.diecastcollector.feature.catalog

import androidx.annotation.StringRes
import br.com.diecastcollector.ui.components.AppActionButton
import br.com.diecastcollector.ui.components.ActionEmphasis
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import br.com.diecastcollector.ui.components.FilterChip
import androidx.compose.material3.MenuAnchorType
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import br.com.diecastcollector.R
import br.com.diecastcollector.ui.components.HelpFieldButton
import br.com.diecastcollector.feature.help.HelpElementIds
import br.com.diecastcollector.ui.components.HelpTopBarAction
import androidx.compose.ui.Alignment
import androidx.compose.foundation.layout.Row
import br.com.diecastcollector.domain.model.Condition
import br.com.diecastcollector.ui.UiMessage
import br.com.diecastcollector.ui.components.AdaptiveFieldPair
import br.com.diecastcollector.ui.components.FlowChipGroup
import br.com.diecastcollector.ui.components.FormColumn
import br.com.diecastcollector.ui.theme.DiecastTheme

/**
 * Cadastro rápido (US1): só o que muda de um exemplar para outro.
 *
 * Modelo, variante e cor não aparecem aqui de propósito — já foram escolhidos, e
 * redigitar seria justamente o que a história promete evitar.
 */
@Composable
public fun AddExemplarScreen(
    onSaved: (exemplarId: String) -> Unit,
    modifier: Modifier = Modifier,
    onBack: () -> Unit = {},
    viewModel: AddExemplarViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }

    val messageText = state.message?.text()

    LaunchedEffect(state.message) {
        messageText?.let { message ->
            snackbarHostState.showSnackbar(message)
            viewModel.onMessageShown()
        }
    }
    LaunchedEffect(state.savedExemplarId) {
        state.savedExemplarId?.let(onSaved)
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { padding ->
        AddExemplarContent(
            onBack = onBack,
            state = state,
            contentPadding = padding,
            onConditionChange = viewModel::onConditionChange,
            onLocationChange = viewModel::onLocationChange,
            onPriceChange = viewModel::onPriceChange,
            onShippingChange = viewModel::onShippingChange,
            onDiscountChange = viewModel::onDiscountChange,
            onDateChange = viewModel::onDateChange,
            onStoreChange = viewModel::onStoreChange,
            onNotesChange = viewModel::onNotesChange,
            onSave = viewModel::onSave,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun AddExemplarContent(
    onBack: () -> Unit = {},
    state: AddExemplarUiState,
    contentPadding: PaddingValues,
    onConditionChange: (Condition) -> Unit,
    onLocationChange: (String?) -> Unit,
    onPriceChange: (String) -> Unit,
    onShippingChange: (String) -> Unit,
    onDiscountChange: (String) -> Unit,
    onDateChange: (String) -> Unit,
    onStoreChange: (String) -> Unit,
    onNotesChange: (String) -> Unit,
    onSave: () -> Unit,
) {
    Surface(modifier = Modifier.fillMaxSize()) {
        // T335: a `PhotoGrid` e os campos acompanham a coluna de leitura de 720 dp.
        FormColumn(
            modifier = Modifier.padding(contentPadding),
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
                    text = stringResource(R.string.add_exemplar_title),
                    style = MaterialTheme.typography.headlineSmall,
                    modifier = Modifier
                        .weight(1f)
                        .offset(x = (-8).dp),
                )
                HelpTopBarAction()
            }

            // Aviso de repetição: informa, não bloqueia (FR-039).
            state.duplicateNotice?.let { notice ->
                Text(
                    text = notice.text(),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = stringResource(R.string.add_exemplar_condition),
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.weight(1f),
                )
                HelpFieldButton(
                    elementId = HelpElementIds.EXEMPLAR_ADD_CONDITION,
                    label = stringResource(R.string.add_exemplar_condition),
                )
            }
            // As cinco condições num grupo que quebra linha: em 360 dp com fonte
            // ampliada os dois `Row` fixos empurravam a última condição para fora da
            // tela (T325, FR-313).
            FlowChipGroup {
                Condition.entries.forEach { condition ->
                    FilterChip(
                        selected = state.condition == condition,
                        onClick = { onConditionChange(condition) },
                        label = { Text(stringResource(condition.labelRes())) },
                    )
                }
            }

            // Seletor real: só é possível escolher uma localização cadastrada, ou nenhuma.
            // Digitar texto livre aqui criaria localização fantasma e quebraria FR-088.
            var locationMenuOpen by remember { mutableStateOf(false) }
            val selectedLocation = state.locations.firstOrNull { it.id == state.locationId }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ExposedDropdownMenuBox(
                    expanded = locationMenuOpen,
                    onExpandedChange = { locationMenuOpen = !locationMenuOpen },
                    modifier = Modifier.weight(1f),
                ) {
                    OutlinedTextField(
                        value = selectedLocation?.name ?: stringResource(R.string.add_exemplar_no_location),
                        onValueChange = {},
                        readOnly = true,
                        label = { Text(stringResource(R.string.add_exemplar_location)) },
                        trailingIcon = {
                            ExposedDropdownMenuDefaults.TrailingIcon(expanded = locationMenuOpen)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable),
                    )
                    ExposedDropdownMenu(
                        expanded = locationMenuOpen,
                        onDismissRequest = { locationMenuOpen = false },
                    ) {
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.add_exemplar_no_location)) },
                            onClick = {
                                onLocationChange(null)
                                locationMenuOpen = false
                            },
                        )
                        state.locations.forEach { location ->
                            DropdownMenuItem(
                                text = { Text(location.name) },
                                onClick = {
                                    onLocationChange(location.id)
                                    locationMenuOpen = false
                                },
                            )
                        }
                    }
                }
                // Localização é seletor: o botão fica ao lado do campo, sem disputar o
                // `trailingIcon` que abre a lista nem alongar a coluna verticalmente.
                HelpFieldButton(
                    elementId = HelpElementIds.EXEMPLAR_ADD_LOCATION,
                    label = stringResource(R.string.add_exemplar_location),
                )
            }
            if (state.locations.isEmpty()) {
                Text(
                    text = stringResource(R.string.add_exemplar_no_locations_yet),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            OutlinedTextField(
                value = state.priceText,
                onValueChange = onPriceChange,
                label = { Text(stringResource(R.string.add_exemplar_price)) },
                singleLine = true,
                keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                    keyboardType = KeyboardType.Decimal,
                ),
                trailingIcon = {
                    HelpFieldButton(
                        elementId = HelpElementIds.EXEMPLAR_ADD_PRICE,
                        label = stringResource(R.string.add_exemplar_price),
                    )
                },
                modifier = Modifier.fillMaxWidth(),
            )

            // Pares lado a lado a partir da janela média; em 360 dp/F empilham (T338).
            AdaptiveFieldPair(
                first = { fieldModifier ->
                    OutlinedTextField(
                        value = state.shippingText,
                        onValueChange = onShippingChange,
                        label = { Text(stringResource(R.string.add_exemplar_shipping)) },
                        singleLine = true,
                        trailingIcon = {
                            HelpFieldButton(
                                elementId = HelpElementIds.EXEMPLAR_ADD_SHIPPING,
                                label = stringResource(R.string.add_exemplar_shipping),
                            )
                        },
                        keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                            keyboardType = KeyboardType.Decimal,
                        ),
                        modifier = fieldModifier,
                    )
                },
                second = { fieldModifier ->
                    OutlinedTextField(
                        value = state.discountText,
                        onValueChange = onDiscountChange,
                        label = { Text(stringResource(R.string.add_exemplar_discount)) },
                        singleLine = true,
                        trailingIcon = {
                            HelpFieldButton(
                                elementId = HelpElementIds.EXEMPLAR_ADD_DISCOUNT,
                                label = stringResource(R.string.add_exemplar_discount),
                            )
                        },
                        keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                            keyboardType = KeyboardType.Decimal,
                        ),
                        modifier = fieldModifier,
                    )
                },
            )

            AdaptiveFieldPair(
                first = { fieldModifier ->
                    OutlinedTextField(
                        value = state.dateText,
                        onValueChange = onDateChange,
                        label = { Text(stringResource(R.string.add_exemplar_date)) },
                        singleLine = true,
                        trailingIcon = {
                            HelpFieldButton(
                                elementId = HelpElementIds.EXEMPLAR_ADD_PURCHASE_DATE,
                                label = stringResource(R.string.add_exemplar_date),
                            )
                        },
                        modifier = fieldModifier,
                    )
                },
                second = { fieldModifier ->
                    OutlinedTextField(
                        value = state.store,
                        onValueChange = onStoreChange,
                        label = { Text(stringResource(R.string.add_exemplar_store)) },
                        singleLine = true,
                        trailingIcon = {
                            HelpFieldButton(
                                elementId = HelpElementIds.EXEMPLAR_ADD_STORE,
                                label = stringResource(R.string.add_exemplar_store),
                            )
                        },
                        modifier = fieldModifier,
                    )
                },
            )

            OutlinedTextField(
                value = state.notes,
                onValueChange = onNotesChange,
                label = { Text(stringResource(R.string.add_exemplar_notes)) },
                minLines = 2,
                trailingIcon = {
                    HelpFieldButton(
                        elementId = HelpElementIds.EXEMPLAR_ADD_NOTES,
                        label = stringResource(R.string.add_exemplar_notes),
                    )
                },
                modifier = Modifier.fillMaxWidth(),
            )

            AppActionButton(
                label = stringResource(R.string.add_exemplar_save),
                emphasis = ActionEmphasis.PRIMARY,
                onClick = onSave,
                enabled = !state.saving,
                loading = state.saving,
                modifier = Modifier.fillMaxWidth(),
            )

            if (state.variantId.isBlank()) {
                Text(
                    text = stringResource(R.string.add_exemplar_no_variant),
                    style = MaterialTheme.typography.bodySmall,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

/** Rótulo pt-BR de cada condição; o texto mora em `strings.xml` (T131, Art. IV). */
@StringRes
internal fun Condition.labelRes(): Int = when (this) {
    Condition.SEALED -> R.string.condition_sealed
    Condition.LOOSE -> R.string.condition_loose
    Condition.DAMAGED -> R.string.condition_damaged
    Condition.RESTORED -> R.string.condition_restored
    Condition.INCOMPLETE -> R.string.condition_incomplete
}

@Preview(showBackground = true)
@Composable
private fun AddExemplarPreview() {
    DiecastTheme {
        AddExemplarContent(
            state = AddExemplarUiState(
                variantId = "v1",
                duplicateNotice = UiMessage.plural(R.plurals.add_exemplar_duplicate_variant, 2),
            ),
            contentPadding = PaddingValues(0.dp),
            onConditionChange = {},
            onLocationChange = {},
            onPriceChange = {},
            onShippingChange = {},
            onDiscountChange = {},
            onDateChange = {},
            onStoreChange = {},
            onNotesChange = {},
            onSave = {},
        )
    }
}
