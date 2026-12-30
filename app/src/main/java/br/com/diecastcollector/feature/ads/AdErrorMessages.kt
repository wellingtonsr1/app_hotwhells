package br.com.diecastcollector.feature.ads

import br.com.diecastcollector.R
import br.com.diecastcollector.domain.error.DomainError
import br.com.diecastcollector.domain.error.ValidationTag
import br.com.diecastcollector.ui.UiMessage

/**
 * Traduz o bloqueio de compartilhamento por código tipado (P-004/FR-619/FR-620),
 * sem depender do texto da mensagem. Usa o código do exemplar ofensor quando houver (P-007).
 */
internal fun shareBlockedMessage(error: Throwable): UiMessage {
    val validation = error as? DomainError.Validation
        ?: return UiMessage(R.string.ads_share_blocked_closed)
    return when (validation.tag) {
        ValidationTag.AD_SHARE_BLOCKED_MISSING ->
            UiMessage(R.string.ads_share_blocked_missing)
        ValidationTag.AD_SHARE_BLOCKED_WITHDRAWN ->
            UiMessage(R.string.ads_withdrawn_block_text)
        ValidationTag.AD_SHARE_BLOCKED_NOT_OWNED -> validation.detail
            ?.takeIf { it.isNotBlank() }
            ?.let { UiMessage(R.string.ads_share_blocked_out_of_collection_code, it) }
            ?: UiMessage(R.string.ads_share_blocked_out_of_collection)
        else -> UiMessage(R.string.ads_share_blocked_closed)
    }
}

/** Traduz bloqueios de reativação por código tipado (P-004/FR-619/FR-620). */
internal fun reactivationBlockedMessage(error: Throwable): UiMessage {
    val validation = error as? DomainError.Validation
    return when (validation?.tag) {
        ValidationTag.AD_REACTIVATE_BLOCKED_MISSING ->
            UiMessage(R.string.ads_reactivate_blocked_missing)
        ValidationTag.AD_REACTIVATE_BLOCKED_NOT_OWNED -> validation.detail
            ?.takeIf { it.isNotBlank() }
            ?.let { UiMessage(R.string.ads_reactivate_blocked_not_owned_code, it) }
            ?: UiMessage(R.string.ads_reactivate_blocked_not_owned)
        else -> UiMessage(R.string.ads_error_status)
    }
}
