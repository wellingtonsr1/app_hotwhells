package br.com.diecastcollector.ui

import androidx.annotation.AnyRes
import androidx.annotation.PluralsRes
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import br.com.diecastcollector.R
import br.com.diecastcollector.domain.error.DomainError

/**
 * Texto de interface com origem em `strings.xml` (T131, Art. IV).
 *
 * O ViewModel não conhece Android nem redige português: carrega o id do recurso e os
 * argumentos, e a tela resolve com [text]. Assim, mensagem de snackbar, erro e confirmação
 * passam pelo mesmo caminho das demais strings — e entram na tradução/lint.
 */
public data class UiMessage(
    /** `string` ou `plurals`: por isso a anotação é [AnyRes]. */
    @AnyRes val resId: Int,
    val args: List<Any> = emptyList(),
    /** Quantidade do plural; `null` quando o recurso é uma `string`. */
    val quantity: Int? = null,
) {
    public constructor(@AnyRes resId: Int, vararg args: Any) : this(resId, args.toList())

    @Composable
    public fun text(): String = quantity?.let { plural ->
        pluralStringResource(resId, plural, *args.toTypedArray())
    } ?: stringResource(resId, *args.toTypedArray())

    public companion object {
        /**
         * Mensagem com plural: o Android escolhe a forma por [quantity] (`one`/`other`).
         *
         * Sem isso a tela escrevia «1 exemplar(es)» — o parêntese é um atalho que não
         * funciona em português nem no leitor de tela.
         */
        public fun plural(@PluralsRes resId: Int, quantity: Int): UiMessage =
            UiMessage(resId = resId, args = listOf(quantity), quantity = quantity)
    }
}

/**
 * Tradução de exceção para mensagem de tela.
 *
 * Erros de domínio mantêm a mensagem específica de [DomainError.messageRes]; o motivo
 * livre (`reason`) vira argumento. Qualquer outra exceção cai no texto genérico da
 * operação — texto cru de exceção não é interface e não deve chegar ao snackbar.
 */
public fun Throwable.toUiMessage(
    @StringRes fallback: Int = R.string.error_generic,
): UiMessage = when (this) {
    is DomainError.Validation -> UiMessage(messageRes(), reason)
    is DomainError.Blocked -> UiMessage(messageRes(), reason)
    is DomainError.Storage -> UiMessage(messageRes(), reason)
    is DomainError -> UiMessage(messageRes())
    else -> UiMessage(fallback)
}
