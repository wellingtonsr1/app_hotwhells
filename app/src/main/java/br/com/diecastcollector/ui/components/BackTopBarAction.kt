package br.com.diecastcollector.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/**
 * Seta de voltar do cabeçalho (T1059).
 *
 * Substitui o botão de texto «Voltar» que ficava à direita do «?»: usa a mesma seta da central
 * de ajuda ([Icons.AutoMirrored.Filled.ArrowBack]) e o mesmo alvo de 48 dp do
 * [HelpTopBarAction], agora à esquerda do título. Com isso o «?» passa a ser a última ação da
 * linha, alinhado ao das abas.
 *
 * O texto continua vindo de `R.string.*_back` como `contentDescription`: quem usa leitor de
 * tela ouve «Voltar» como antes, e nenhuma string foi criada ou traduzida de novo.
 */
@Composable
public fun BackTopBarAction(
    onClick: () -> Unit,
    contentDescription: String,
    modifier: Modifier = Modifier,
) {
    IconButton(onClick = onClick, modifier = modifier) {
        Icon(
            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
            contentDescription = contentDescription,
        )
    }
}
