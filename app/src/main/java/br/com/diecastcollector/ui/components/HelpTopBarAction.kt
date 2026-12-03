package br.com.diecastcollector.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.HelpOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import br.com.diecastcollector.R
import br.com.diecastcollector.navigation.LocalHelpContext
import br.com.diecastcollector.navigation.LocalHelpNavigation
import br.com.diecastcollector.navigation.LocalHelpTarget

/**
 * Botão de ajuda contextual do topo da tela (T1031, FR-1003).
 *
 * Componente único, usado em todas as telas cobertas: resolve a rota atual pelo manifest e,
 * quando não há relação (`tela` nem `cobre`), simplesmente não aparece — nunca se escolhe
 * capítulo por aproximação (FR-1016a). É acréscimo ao topo existente, sem substituir,
 * reordenar ou remover ação alguma (FR-1007).
 *
 * O manifest e a navegação vêm do shell por `CompositionLocal`: a tela não conhece Hilt,
 * então o botão também funciona em preview e em teste de tela isolada (nele, sem destino,
 * o botão simplesmente não existe).
 */
@Composable
public fun HelpTopBarAction(modifier: Modifier = Modifier) {
    val routePattern = LocalHelpContext.current ?: return
    val navigate = LocalHelpNavigation.current
    val resolve = LocalHelpTarget.current
    val target = resolve(routePattern) ?: return

    IconButton(onClick = { navigate(target) }, modifier = modifier) {
        Icon(
            imageVector = Icons.Outlined.HelpOutline,
            contentDescription = stringResource(R.string.help_context_action),
        )
    }
}
