package br.com.diecastcollector.ui.components

import androidx.compose.foundation.layout.Arrangement
import br.com.diecastcollector.ui.components.ActionPresentation
import br.com.diecastcollector.ui.components.AppActionButton
import br.com.diecastcollector.ui.components.ActionEmphasis
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import br.com.diecastcollector.R

/**
 * Uma ação de cartão ou de cabeçalho, com rótulo curto.
 *
 * [emphasis] escolhe o peso visual (SPEC 022, FR-4025). O padrão é `SECONDARY`, o mesmo
 * desenho de antes da SPEC, para que a API continue compatível.
 */
public data class CardAction(
    public val label: String,
    public val onClick: () -> Unit,
    public val emphasis: ActionEmphasis = ActionEmphasis.SECONDARY,
    /** Mantém o estado de hoje: ação indisponível continua indisponível (FR-4027). */
    public val enabled: Boolean = true,
)

/**
 * Ações lado a lado que viram menu quando não couberem (FR-309, FR-311).
 *
 * A largura de cada ação vem do próprio rótulo, com o padding do padrão compacto
 * (seção 16, FR-4041/FR-4043). Os botões não são esticados: a sobra fica com o contêiner.
 *
 * O grupo só fica numa linha quando a soma medida dos rótulos cabe na largura disponível.
 * Se não couber, as ações vão para o menu de três pontos com o rótulo inteiro — assim
 * nenhuma palavra é dividida (FR-4045/FR-4048) e nenhum botão é apertado até «Exclu/ir».
 *
 * [minActionWidth] é o piso da área de toque, e não uma reserva de rótulo: no padrão
 * compacto o botão pode ficar mais estreito que 96 dp, desde que não perca os 48 dp de
 * toque (FR-4049). A decisão de caber usa a largura medida, não um chute por quantidade.
 *
 * [overflowActions] são as ações menos frequentes: ficam sempre no menu de três pontos, à
 * direita, enquanto [actions] aparecem como cápsulas à esquerda. Assim o cartão mostra o que
 * se usa mais e esconde, sem sumir com ela, a ação destrutiva.
 */
@Composable
public fun AdaptableCardActions(
    actions: List<CardAction>,
    modifier: Modifier = Modifier,
    minActionWidth: Dp = 48.dp,
    overflowActions: List<CardAction> = emptyList(),
) {
    if (actions.isEmpty() && overflowActions.isEmpty()) return

    val density = LocalDensity.current
    val textMeasurer = rememberTextMeasurer()
    val textStyle = MaterialTheme.typography.labelLarge

    BoxWithConstraints(modifier = modifier) {
        // Largura real de cada rótulo em uma linha, com a escala de fonte do sistema, mais o
        // padding horizontal do padrão compacto.
        val paddingPx = with(density) {
            (AppActionDefaults.CompactHorizontalPadding * 2).toPx()
        }
        val minWidthPx = with(density) { minActionWidth.toPx() }
        var larguraDasAcoes = 0f
        actions.forEach { action ->
            val texto = textMeasurer.measure(
                text = AnnotatedString(action.label),
                style = textStyle,
                maxLines = 1,
                softWrap = false,
            ).size.width
            larguraDasAcoes += maxOf(texto + paddingPx, minWidthPx)
        }
        val espacos = when {
            overflowActions.isNotEmpty() && actions.isNotEmpty() -> actions.size + 1
            actions.size > 1 -> actions.size - 1
            else -> 0
        }
        val espacosPx = with(density) { (AppActionDefaults.Spacing * espacos).toPx() }
        val overflowPx = if (overflowActions.isEmpty()) {
            0f
        } else {
            with(density) { 48.dp.toPx() }
        }
        val maxWidthPx = with(density) { maxWidth.toPx() }
        val fitsInRow = larguraDasAcoes + espacosPx + overflowPx <= maxWidthPx

        if (fitsInRow) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                // 8 dp entre áreas de toque vizinhas (FR-4020, FR-4046).
                // O grupo compacto fica alinhado ao início do bloco (FR-4054).
                horizontalArrangement = Arrangement.spacedBy(
                    AppActionDefaults.Spacing,
                    Alignment.Start,
                ),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                actions.forEach { action ->
                    AppActionButton(
                        label = action.label,
                        emphasis = action.emphasis,
                        onClick = action.onClick,
                        enabled = action.enabled,
                        presentation = ActionPresentation.COMPACT,
                    )
                }
                if (overflowActions.isNotEmpty()) {
                    // O menu fica na borda direita: as cápsulas não mudam de lugar.
                    Spacer(Modifier.weight(1f))
                    CardActionsOverflowMenu(overflowActions)
                }
            }
        } else {
            // Não coube: o menu guarda tudo, inclusive as ações de menor frequência.
            CardActionsOverflowMenu(actions + overflowActions)
        }
    }
}

/** Menu de três pontos com rótulos inteiros, usado para as ações que não ficam na linha. */
@Composable
private fun CardActionsOverflowMenu(actions: List<CardAction>) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { expanded = true }) {
            Icon(
                imageVector = Icons.Filled.MoreVert,
                contentDescription = stringResource(R.string.common_more_actions),
                modifier = Modifier.size(24.dp),
            )
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            actions.forEach { action ->
                DropdownMenuItem(
                    text = { Text(action.label) },
                    onClick = {
                        expanded = false
                        action.onClick()
                    },
                )
            }
        }
    }
}
