package br.com.diecastcollector.feature.reports

/** Tamanho da página das listas dos relatórios analíticos (A-01). */
internal const val REPORT_PAGE_SIZE = 5

/**
 * Quantidade visível da lista: os totais continuam sobre a população completa; só a
 * apresentação cresce por páginas.
 *
 * [legacyExpanded] preserva o estado «Ver todos» usado pelos testes de tela que dirigem
 * `UiState` diretamente, sem ViewModel.
 */
internal fun reportVisibleLimit(total: Int, visibleCount: Int, legacyExpanded: Boolean): Int {
    if (total <= 0) return 0
    if (legacyExpanded) return total
    return visibleCount.coerceAtLeast(REPORT_PAGE_SIZE).coerceAtMost(total)
}

internal fun reportHasMore(total: Int, visibleCount: Int, legacyExpanded: Boolean): Boolean =
    reportVisibleLimit(total, visibleCount, legacyExpanded) < total

internal fun reportCanCollapse(visibleCount: Int, legacyExpanded: Boolean): Boolean =
    legacyExpanded || visibleCount > REPORT_PAGE_SIZE

internal fun reportNextVisibleCount(current: Int): Int =
    current.coerceAtLeast(REPORT_PAGE_SIZE) + REPORT_PAGE_SIZE
