package br.com.diecastcollector.domain.model

/**
 * Página de uma leitura incremental (A-01).
 *
 * [items] são só os itens da página pedida; [hasMore] indica se existe pelo menos mais
 * um item depois dela. A ordem é estável entre páginas, sem sobreposição.
 */
public data class PageResult<T>(
    public val items: List<T>,
    public val hasMore: Boolean,
)
