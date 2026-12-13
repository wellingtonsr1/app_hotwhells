package br.com.diecastcollector.ui.components

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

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
    actions: @Composable RowScope.() -> Unit = {},
) {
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
        Text(
            text = title,
            style = MaterialTheme.typography.headlineSmall,
            maxLines = titleMaxLines,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .weight(1f)
                .padding(start = 4.dp),
        )
        actions()
    }
}
