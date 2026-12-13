package br.com.diecastcollector.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import br.com.diecastcollector.ui.components.ActionPresentation.COMPACT
import br.com.diecastcollector.ui.components.AppActionButton
import br.com.diecastcollector.ui.components.AppActionDefaults

/**
 * Grupo de ações compactas, alinhadas à esquerda, como na imagem aprovada da seção 16.
 *
 * Cada botão é uma cápsula do tamanho do próprio rótulo, com área de toque de 48 dp
 * (FR-4043, FR-4049). O grupo não estica os botões: quando a linha enche, os próximos vão
 * para a linha de baixo (FR-4048).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
public fun CompactActionRow(
    actions: List<CardAction>,
    modifier: Modifier = Modifier,
    alignment: Alignment.Horizontal = Alignment.Start,
) {
    if (actions.isEmpty()) return

    FlowRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(AppActionDefaults.Spacing, alignment),
        verticalArrangement = Arrangement.spacedBy(AppActionDefaults.Spacing),
    ) {
        actions.forEach { action ->
            AppActionButton(
                label = action.label,
                emphasis = action.emphasis,
                onClick = action.onClick,
                enabled = action.enabled,
                presentation = COMPACT,
            )
        }
    }
}
