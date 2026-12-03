package br.com.diecastcollector.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.HelpOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.stringResource
import br.com.diecastcollector.R
import br.com.diecastcollector.feature.help.HelpElementRef
import br.com.diecastcollector.navigation.LocalHelpElement

/**
 * Ajuda rápida de um campo (T1036, FR-1012/FR-1031).
 *
 * Botão de 48 dp ao lado do rótulo do campo. A folha mostra apenas o que o manual publica
 * para aquele `elementos:` — texto, regra e exemplo, lidos sob demanda pelo shell (a tela
 * não conhece Hilt nem o repositório). Ao fechar, o foco volta ao botão, que fica junto do
 * campo: o valor digitado nunca é perdido (o formulário não é recriado).
 */
@Composable
public fun HelpFieldButton(
    elementId: String,
    label: String,
    modifier: Modifier = Modifier,
) {
    val load = LocalHelpElement.current
    var open by rememberSaveable { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }
    val focusRequester = remember { FocusRequester() }

    // Carrega só quando a folha abre; trocar de campo na mesma tela recarrega o texto.
    val element: HelpElementRef? by produceState<HelpElementRef?>(null, elementId, open) {
        failed = false
        if (open) {
            val loaded = load(elementId)
            failed = loaded == null
            value = loaded
        }
    }

    IconButton(
        onClick = { open = true },
        modifier = modifier.focusRequester(focusRequester),
    ) {
        Icon(
            imageVector = Icons.Outlined.HelpOutline,
            contentDescription = stringResource(R.string.help_field_action, label),
        )
    }

    if (open) {
        HelpFieldSheet(
            element = element,
            failed = failed,
            onDismiss = {
                open = false
                runCatching { focusRequester.requestFocus() }
            },
        )
    }
}
