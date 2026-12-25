package br.com.diecastcollector.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Cabeçalho «← Texto» das telas empilhadas.
 *
 * Reproduz as medidas da tela Coleções, que é a referência do app: 4 dp de recuo na linha
 * mais os 12 dp do alvo de 48 dp põem o ícone a 16 dp da borda; o título começa 4 dp depois
 * do alvo; 8 dp no topo e 4 dp embaixo fecham a área de 60 dp. Ações à direita (ajuda, busca,
 * menu) entram pelo slot `actions` e mantêm o alvo de 48 dp.
 */
@Composable
public fun SubscreenTopBar(
    title: String,
    onBack: () -> Unit,
    backContentDescription: String,
    modifier: Modifier = Modifier,
    titleMaxLines: Int = Int.MAX_VALUE,
    subtitle: String? = null,
    fitTitle: Boolean = subtitle != null,
    actionsOnSecondLine: Boolean = false,
    actions: @Composable RowScope.() -> Unit = {},
) {
    val baseTitleStyle = if (subtitle != null) {
        MaterialTheme.typography.titleLarge
    } else {
        MaterialTheme.typography.headlineSmall
    }
    // Título ajustável: reduz o corpo em passos de 1 sp até caber nas linhas pedidas,
    // para o texto completo continuar visível, sem "…", nas larguras compactas.
    var fittedTitleSize by remember(subtitle, fitTitle) { mutableStateOf<TextUnit?>(null) }
    val titleStyle: TextStyle = if (fitTitle) {
        val size = fittedTitleSize ?: baseTitleStyle.fontSize
        baseTitleStyle.copy(fontSize = size, lineHeight = size * 1.25f)
    } else {
        baseTitleStyle
    }
    val titleBlock: @Composable (Modifier) -> Unit = { blockModifier ->
        Column(modifier = blockModifier) {
            Text(
                text = title,
                style = titleStyle,
                maxLines = titleMaxLines,
                overflow = TextOverflow.Ellipsis,
                onTextLayout = { layout ->
                    if (fitTitle && layout.hasVisualOverflow) {
                        val current = fittedTitleSize ?: baseTitleStyle.fontSize
                        if (current > 16.sp) {
                            fittedTitleSize = (current.value - 1f).sp
                        }
                    }
                },
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
    if (actionsOnSecondLine) {
        Column(
            modifier = modifier
                .fillMaxWidth()
                .padding(start = 4.dp, end = 16.dp, top = 16.dp, bottom = 4.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                BackTopBarAction(
                    onClick = onBack,
                    contentDescription = backContentDescription,
                )
                titleBlock(Modifier.weight(1f).padding(start = 4.dp))
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically,
                content = actions,
            )
        }
    } else {
        Row(
            modifier = modifier
                .fillMaxWidth()
                .padding(start = 4.dp, end = 16.dp, top = 16.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BackTopBarAction(
                onClick = onBack,
                contentDescription = backContentDescription,
            )
            titleBlock(Modifier.weight(1f).padding(start = 4.dp))
            actions()
        }
    }
}
