package br.com.diecastcollector.feature.catalog

import androidx.compose.foundation.layout.Arrangement
import br.com.diecastcollector.ui.components.AppActionButton
import br.com.diecastcollector.ui.components.ActionEmphasis
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import br.com.diecastcollector.ui.components.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import br.com.diecastcollector.R
import br.com.diecastcollector.ui.components.HelpFieldButton
import br.com.diecastcollector.feature.help.HelpElementIds
import br.com.diecastcollector.ui.components.SubscreenTopBar
import br.com.diecastcollector.ui.components.HelpTopBarAction
import br.com.diecastcollector.ui.components.FlowChipGroup
import br.com.diecastcollector.ui.components.FormColumn

/**
 * Modelo e veículo real (T043, FR-014).
 *
 * O modelo nasce no fluxo do `+ Mini`; esta tela completa o que ficou de fora e permite
 * apontar o carro do mundo real. Um veículo digitado nos campos de baixo é criado e
 * vinculado no mesmo «Salvar» — sem passo extra nem cadastro órfão.
 */
@Composable
public fun ModelFormScreen(
    onBack: () -> Unit,
    onSaved: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ModelFormViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsState()
    val saved = state.saved
    LaunchedEffect(saved) {
        if (saved) onSaved()
    }
    ModelFormContent(
        state = state,
        onBack = onBack,
        onNameChange = viewModel::setName,
        onScaleChange = viewModel::setScale,
        onBodyTypeChange = viewModel::setBodyType,
        onMaterialChange = viewModel::setMaterial,
        onCountryChange = viewModel::setCountryOfManufacture,
        onNotesChange = viewModel::setNotes,
        onSelectVehicle = viewModel::selectRealVehicle,
        onVehicleMakeChange = viewModel::setVehicleMake,
        onVehicleModelChange = viewModel::setVehicleModel,
        onVehicleYearChange = viewModel::setVehicleYear,
        onVehicleCountryChange = viewModel::setVehicleCountry,
        onSave = viewModel::save,
        modifier = modifier,
    )
}

@Composable
internal fun ModelFormContent(
    state: ModelFormUiState,
    onBack: () -> Unit,
    onNameChange: (String) -> Unit,
    onScaleChange: (String) -> Unit,
    onBodyTypeChange: (String) -> Unit,
    onMaterialChange: (String) -> Unit,
    onCountryChange: (String) -> Unit,
    onNotesChange: (String) -> Unit,
    onSelectVehicle: (String?) -> Unit,
    onVehicleMakeChange: (String) -> Unit,
    onVehicleModelChange: (String) -> Unit,
    onVehicleYearChange: (String) -> Unit,
    onVehicleCountryChange: (String) -> Unit,
    onSave: () -> Unit,
    modifier: Modifier = Modifier,
) {
    // T334: campos ≤ 720 dp centralizados; autocompletes acompanham a coluna.
    // A tela não passa por `Scaffold`, então ela mesma reserva as barras do sistema: sem
    // isso o título encostava na barra de status e o **Salvar** ficava atrás da barra de
    // navegação do aparelho. O cabeçalho ocupa a largura toda, como em Coleções.
    Column(
        modifier = modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
        SubscreenTopBar(
            title = stringResource(R.string.model_form_title),
            onBack = onBack,
            backContentDescription = stringResource(R.string.model_form_back),
        ) {
            HelpTopBarAction()
        }
        FormColumn(
            modifier = Modifier.weight(1f),
            scrollable = true,
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {

            if (state.loading) {
                CircularProgressIndicator()
                return@FormColumn
            }

            OutlinedTextField(
                value = state.modelName,
                onValueChange = onNameChange,
                label = { Text(stringResource(R.string.model_form_name)) },
                maxLines = 4,
                supportingText = { Text("${state.modelName.length}/120") },
                isError = state.modelName.trim().length > 120,
                trailingIcon = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (state.modelName.isNotEmpty()) {
                            IconButton(onClick = { onNameChange("") }) {
                                Icon(
                                    imageVector = Icons.Filled.Close,
                                    contentDescription = stringResource(
                                        R.string.model_form_clear_name,
                                    ),
                                )
                            }
                        }
                        HelpFieldButton(
                            elementId = HelpElementIds.MODEL_FORM_NAME,
                            label = stringResource(R.string.model_form_name),
                        )
                    }
                },
                modifier = Modifier.fillMaxWidth(),
            )
                    OutlinedTextField(
                value = state.scale,
                onValueChange = onScaleChange,
                label = { Text(stringResource(R.string.model_form_scale)) },
                singleLine = true,
                trailingIcon = {
                    HelpFieldButton(
                        elementId = HelpElementIds.MODEL_FORM_SCALE,
                        label = stringResource(R.string.model_form_scale),
                    )
                },
                modifier = Modifier.fillMaxWidth(),
            )
                    OutlinedTextField(
                value = state.bodyType,
                onValueChange = onBodyTypeChange,
                label = { Text(stringResource(R.string.model_form_body)) },
                singleLine = true,
                trailingIcon = {
                    HelpFieldButton(
                        elementId = HelpElementIds.MODEL_FORM_BODY,
                        label = stringResource(R.string.model_form_body),
                    )
                },
                modifier = Modifier.fillMaxWidth(),
            )
                    OutlinedTextField(
                value = state.material,
                onValueChange = onMaterialChange,
                label = { Text(stringResource(R.string.model_form_material)) },
                singleLine = true,
                trailingIcon = {
                    HelpFieldButton(
                        elementId = HelpElementIds.MODEL_FORM_MATERIAL,
                        label = stringResource(R.string.model_form_material),
                    )
                },
                modifier = Modifier.fillMaxWidth(),
            )
                    OutlinedTextField(
                value = state.countryOfManufacture,
                onValueChange = onCountryChange,
                label = { Text(stringResource(R.string.model_form_country)) },
                singleLine = true,
                trailingIcon = {
                    HelpFieldButton(
                        elementId = HelpElementIds.MODEL_FORM_COUNTRY,
                        label = stringResource(R.string.model_form_country),
                    )
                },
                modifier = Modifier.fillMaxWidth(),
            )
                    OutlinedTextField(
                value = state.notes,
                onValueChange = onNotesChange,
                label = { Text(stringResource(R.string.model_form_notes)) },
                minLines = 2,
                trailingIcon = {
                    HelpFieldButton(
                        elementId = HelpElementIds.MODEL_FORM_NOTES,
                        label = stringResource(R.string.model_form_notes),
                    )
                },
                modifier = Modifier.fillMaxWidth(),
            )

            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = stringResource(R.string.model_form_real_vehicle),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f),
                )
                HelpFieldButton(
                    elementId = HelpElementIds.MODEL_FORM_REAL_VEHICLE,
                    label = stringResource(R.string.model_form_real_vehicle),
                )
            }
            Text(
                text = stringResource(R.string.model_form_real_vehicle_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            // Com vários veículos cadastrados a linha crescia para a direita e cortava os
            // últimos chips em 360 dp; o grupo passa a quebrar linha (T328, FR-313).
            FlowChipGroup {
                FilterChip(
                    selected = state.realVehicleId == null,
                    onClick = { onSelectVehicle(null) },
                    label = { Text(stringResource(R.string.model_form_real_vehicle_none)) },
                )
                state.realVehicles.forEach { vehicle ->
                    FilterChip(
                        selected = state.realVehicleId == vehicle.id,
                        onClick = { onSelectVehicle(vehicle.id) },
                        label = {
                            Text(
                                listOfNotNull(
                                    vehicle.make,
                                    vehicle.model,
                                    vehicle.year?.toString(),
                                ).joinToString(" "),
                            )
                        },
                    )
                }
            }

            Text(
                text = stringResource(R.string.model_form_new_vehicle),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(top = 4.dp),
            )
            Text(
                text = stringResource(R.string.model_form_new_vehicle_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            OutlinedTextField(
                value = state.vehicleMake,
                onValueChange = onVehicleMakeChange,
                label = { Text(stringResource(R.string.model_form_make)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = state.vehicleModel,
                onValueChange = onVehicleModelChange,
                label = { Text(stringResource(R.string.model_form_vehicle_model)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = state.vehicleYear,
                    onValueChange = onVehicleYearChange,
                    label = { Text(stringResource(R.string.model_form_vehicle_year)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = state.vehicleCountry,
                    onValueChange = onVehicleCountryChange,
                    label = { Text(stringResource(R.string.model_form_vehicle_country)) },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
            }

            state.error?.let { error ->
                Text(
                    text = stringResource(error.messageRes()),
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }

            AppActionButton(
                label = if (state.saving) {
                    stringResource(R.string.model_form_saving)
                } else {
                    stringResource(R.string.model_form_save)
                },
                emphasis = ActionEmphasis.PRIMARY,
                onClick = onSave,
                enabled = !state.saving,
                loading = state.saving,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

private fun ModelFormError.messageRes(): Int = when (this) {
    ModelFormError.REQUIRED_NAME -> R.string.model_form_error_name
    ModelFormError.NAME_TOO_LONG -> R.string.model_form_error_name_too_long
    ModelFormError.INVALID_SCALE -> R.string.model_form_error_scale
    ModelFormError.DUPLICATE -> R.string.model_form_error_duplicate
    ModelFormError.INVALID_YEAR -> R.string.model_form_error_year
    ModelFormError.STORAGE -> R.string.model_form_error_storage
}
