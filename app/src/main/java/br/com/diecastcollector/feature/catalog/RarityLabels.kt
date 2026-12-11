package br.com.diecastcollector.feature.catalog

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import br.com.diecastcollector.R
import br.com.diecastcollector.domain.model.RarityFamily
import br.com.diecastcollector.domain.model.RaritySourceCategory
import br.com.diecastcollector.domain.model.RarityStatus

/**
 * Rótulos de raridade (contrato §7): a situação sempre aparece junto do tipo — o app não
 * exibe «rara» sozinho (SC-3021). Nomes de terceiros só como conteúdo do tipo.
 */
@Composable
internal fun RarityStatus.label(): String = stringResource(
    when (this) {
        RarityStatus.CONFIRMED -> R.string.rarity_status_confirmed
        RarityStatus.REPORTED -> R.string.rarity_status_reported
        RarityStatus.PENDING -> R.string.rarity_status_pending
        RarityStatus.DISPUTED -> R.string.rarity_status_disputed
    },
)

@Composable
internal fun RarityFamily.label(): String = stringResource(
    when (this) {
        RarityFamily.TREASURE_HUNT -> R.string.rarity_family_treasure
        RarityFamily.CHASE_SPECIAL -> R.string.rarity_family_chase
        RarityFamily.VARIANT -> R.string.rarity_family_variant
        RarityFamily.OTHER -> R.string.rarity_family_other
    },
)

@Composable
internal fun RaritySourceCategory.label(): String = stringResource(
    when (this) {
        RaritySourceCategory.MANUFACTURER_OFFICIAL -> R.string.rarity_source_manufacturer
        RaritySourceCategory.DISTRIBUTOR -> R.string.rarity_source_distributor
        RaritySourceCategory.SPECIALIST_PUBLICATION -> R.string.rarity_source_publication
        RaritySourceCategory.COLLECTOR -> R.string.rarity_source_collector
        RaritySourceCategory.USER -> R.string.rarity_source_user
        RaritySourceCategory.OTHER -> R.string.rarity_source_other
    },
)
