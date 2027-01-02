package br.com.diecastcollector.ui.components

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Checkbox as MaterialCheckbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.FilterChip as MaterialFilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.NavigationBarItemColors
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRailItemColors
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.RadioButton as MaterialRadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import br.com.diecastcollector.ui.theme.LocalSelectionColors

/**
 * Chip de **opção selecionada** com a cor de destaque do tema.
 *
 * O Material 3 usa o mesmo papel (`secondaryContainer`) para seleção e para cartões de
 * destaque; aqui a seleção tem cor própria: o mesmo laranja nos dois temas. O vermelho
 * fica reservado a ações principais, e a opção não marcada mantém o contorno/cinza padrão.
 */
@Composable
public fun FilterChip(
    selected: Boolean,
    onClick: () -> Unit,
    label: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    leadingIcon: (@Composable () -> Unit)? = null,
) {
    val selection = LocalSelectionColors.current
    // Seleção também por forma e peso (FR-4012): o chip marcado fica mais reto, com
    // contorno mais grosso e rótulo em negrito; a cor deixa de ser o único sinal.
    val textStyle = LocalTextStyle.current
    MaterialFilterChip(
        selected = selected,
        onClick = onClick,
        leadingIcon = leadingIcon,
        label = {
            CompositionLocalProvider(
                LocalTextStyle provides if (selected) {
                    textStyle.copy(fontWeight = FontWeight.SemiBold)
                } else {
                    textStyle
                },
            ) {
                label()
            }
        },
        modifier = modifier,
        enabled = enabled,
        shape = if (selected) {
            RoundedCornerShape(4.dp)
        } else {
            FilterChipDefaults.shape
        },
        border = FilterChipDefaults.filterChipBorder(
            enabled = enabled,
            selected = selected,
            borderWidth = 1.dp,
            selectedBorderWidth = 2.dp,
        ),
        colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = selection.container,
            selectedLabelColor = selection.content,
            selectedLeadingIconColor = selection.content,
            selectedTrailingIconColor = selection.content,
            labelColor = selection.unselectedContent,
            iconColor = selection.unselectedContent,
        ),
    )
}

/**
 * Cores do item da barra de navegação.
 *
 * O indicador da aba ativa é a cor de seleção e o ícone, que fica dentro da pílula, usa o
 * conteúdo escuro — como nos chips. O rótulo, porém, é desenhado **abaixo** da pílula,
 * direto sobre a barra: pintá-lo com o conteúdo escuro o sumiria no tema escuro (tinta
 * sobre grafite), então ele usa o próprio acento, legível nos dois temas.
 */
@Composable
public fun selectionNavigationBarItemColors(): NavigationBarItemColors {
    val selection = LocalSelectionColors.current
    return NavigationBarItemDefaults.colors(
        indicatorColor = selection.container,
        selectedIconColor = selection.content,
        selectedTextColor = selection.container,
    )
}

/** Mesma regra para a aba ativa do trilho (janelas médias/expandas). */
@Composable
public fun selectionNavigationRailItemColors(): NavigationRailItemColors {
    val selection = LocalSelectionColors.current
    return NavigationRailItemDefaults.colors(
        indicatorColor = selection.container,
        selectedIconColor = selection.content,
        selectedTextColor = selection.container,
    )
}

/** Seleção única (radio) com a mesma cor de opção selecionada dos chips. */
@Composable
public fun SelectionRadioButton(
    selected: Boolean,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    leadingIcon: (@Composable () -> Unit)? = null,
) {
    MaterialRadioButton(
        selected = selected,
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        colors = RadioButtonDefaults.colors(
            selectedColor = LocalSelectionColors.current.container,
        ),
    )
}

/** Seleção múltipla (checkbox) com a mesma cor de opção selecionada dos chips. */
@Composable
public fun SelectionCheckbox(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val selection = LocalSelectionColors.current
    MaterialCheckbox(
        checked = checked,
        onCheckedChange = onCheckedChange,
        modifier = modifier,
        enabled = enabled,
        colors = CheckboxDefaults.colors(
            checkedColor = selection.container,
            checkmarkColor = selection.content,
        ),
    )
}
