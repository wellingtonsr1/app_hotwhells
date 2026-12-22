package br.com.diecastcollector.domain.repository

import br.com.diecastcollector.domain.model.CompletionSource
import br.com.diecastcollector.domain.model.PageResult
import br.com.diecastcollector.domain.model.ReportExemplar
import br.com.diecastcollector.domain.model.ReportPopulation
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * Fonte somente leitura dos relatórios avançados (FR-6004, FR-6005).
 *
 * O fluxo reflete alterações do banco local: inserir, editar ou excluir um exemplar muda
 * a próxima emissão sem cópia estática.
 */
public interface ReportRepository {

    public fun observePopulation(): Flow<ReportPopulation>

    /** Página da população dos relatórios (A-01), na ordem estável da consulta base. */
    public fun observePopulationPage(limit: Int, offset: Int): Flow<PageResult<ReportExemplar>> =
        observePopulation().map { population ->
            val safeLimit = limit.coerceAtLeast(1)
            val safeOffset = offset.coerceAtLeast(0)
            val items = population.exemplars.drop(safeOffset).take(safeLimit)
            PageResult(items, safeOffset + items.size < population.exemplars.size)
        }

    /**
     * Fonte do RF06: coleções ativas com itens resolvidos pela regra única de posse
     * (`OWNED`) e séries ativas do catálogo (RC-11, FR-6136).
     */
    public fun observeCompletionSource(): Flow<CompletionSource>
}
