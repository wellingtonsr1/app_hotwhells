package br.com.diecastcollector.ui.components

import androidx.compose.material3.FilterChip as MaterialFilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.NavigationBarItemColors
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRailItemColors
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.RadioButton as MaterialRadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import br.com.diecastcollector.ui.theme.LocalSelectionColors

/**
 * Chip de **opção selecionada** com a cor de destaque do tema.
 *
 * O Material 3 usa o mesmo papel (`secondaryContainer`) para seleção e para cartões de
 * destaque; aqui a seleção tem cor própria: laranja no claro e ciano no escuro. O vermelho
 * fica reservado a ações principais, e a opção não marcada mantém o contorno/cinza padrão.
 */
@Composable
public fun FilterChip(
    selected: Boolean,
    onClick: () -> Unit,
    label: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val selection = LocalSelectionColors.current
    MaterialFilterChip(
        selected = selected,
        onClick = onClick,
        label = label,
        modifier = modifier,
        enabled = enabled,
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
