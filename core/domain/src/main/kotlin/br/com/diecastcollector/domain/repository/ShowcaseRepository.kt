package br.com.diecastcollector.domain.repository

import br.com.diecastcollector.domain.model.ShowcaseItem
import br.com.diecastcollector.domain.model.ShowcaseScope
import kotlinx.coroutines.flow.Flow

/**
 * Leitura da vitrine (spec 036, FR-012).
 *
 * Somente leitura por construção: não existe método de escrita nesta interface.
 */
public interface ShowcaseRepository {

    /** Exemplares possuídos com foto principal, na ordem da tela de origem. */
    public fun observe(scope: ShowcaseScope): Flow<List<ShowcaseItem>>
}
