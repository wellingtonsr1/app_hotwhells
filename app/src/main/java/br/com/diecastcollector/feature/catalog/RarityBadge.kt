package br.com.diecastcollector.feature.catalog

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import br.com.diecastcollector.R
import br.com.diecastcollector.domain.model.RaritySummary

/**
 * Indicador discreto de raridade no cartão do Catálogo (FR-3080).
 *
 * Mostra os códigos dos tipos e a situação mais forte. A descrição para leitor de tela diz
 * quantas classificações existem e qual é a situação mais forte, nunca só «rara».
 */
@Composable
internal fun RarityBadgeMark(summary: RaritySummary, modifier: Modifier = Modifier) {
    if (summary.badges.isEmpty()) return
    val codes = summary.badges.take(2).joinToString(" · ") { it.typeCode }
    val extra = summary.badges.size - 2
    val label = if (extra > 0) {
        codes + " " + stringResource(R.string.rarity_summary_more, extra)
    } else {
        codes
    }
    val description = pluralStringResource(
        R.plurals.rarity_badge_description,
        summary.count,
        summary.count,
        summary.strongestStatus.label(),
    )
    Surface(
        modifier = modifier.semantics { contentDescription = description },
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.surfaceVariant,
        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
        )
    }
}
