package br.com.diecastcollector.domain.repository

import br.com.diecastcollector.domain.model.ExemplarFicha

/**
 * Leitura da ficha do exemplar (spec 037, R-001).
 *
 * Somente leitura por construção: não existe método de escrita nesta interface.
 */
public interface FichaRepository {

    /** Instantâneo atual do exemplar, ou `null` quando o exemplar não existe. */
    public suspend fun load(exemplarId: String): ExemplarFicha?
}
