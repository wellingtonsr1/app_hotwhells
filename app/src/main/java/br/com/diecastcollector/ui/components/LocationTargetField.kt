package br.com.diecastcollector.ui.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag

/** Opção do seletor de destino. `id == null` representa «Sem localização». */
public data class LocationTargetOption(
    val id: String?,
    val label: String,
)

/**
 * Campo de destino (dropdown somente leitura), neutro para o fluxo individual e o lote
 * (D-041-07). No individual recebe os nomes atuais; no lote recebe o caminho hierárquico
 * (`Estante / Prateleira 1`) para desambiguar destinos com nomes parecidos (FR-826).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
public fun LocationTargetField(
    label: String,
    selectedLabel: String,
    options: List<LocationTargetOption>,
    onSelect: (String?) -> Unit,
    modifier: Modifier = Modifier,
    testTagValue: String? = null,
) {
    var menuOpen by remember { mutableStateOf(false) }
    ExposedDropdownMenuBox(
        expanded = menuOpen,
        onExpandedChange = { menuOpen = !menuOpen },
        modifier = modifier,
    ) {
        OutlinedTextField(
            value = selectedLabel,
            onValueChange = {},
            readOnly = true,
            label = { Text(label) },
            trailingIcon = {
                ExposedDropdownMenuDefaults.TrailingIcon(expanded = menuOpen)
            },
            modifier = Modifier
                .fillMaxWidth()
                .then(if (testTagValue != null) Modifier.testTag(testTagValue) else Modifier)
                .menuAnchor(MenuAnchorType.PrimaryNotEditable),
        )
        ExposedDropdownMenu(
            expanded = menuOpen,
            onDismissRequest = { menuOpen = false },
        ) {
            options.forEach { option ->
                DropdownMenuItem(
                    text = { Text(option.label) },
                    onClick = {
                        onSelect(option.id)
                        menuOpen = false
                    },
                )
            }
        }
    }
}
