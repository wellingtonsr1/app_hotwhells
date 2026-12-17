package br.com.diecastcollector.domain.repository

import br.com.diecastcollector.domain.model.CompletionSource
import br.com.diecastcollector.domain.model.ReportPopulation
import kotlinx.coroutines.flow.Flow

/**
 * Fonte somente leitura dos relatórios avançados (FR-6004, FR-6005).
 *
 * O fluxo reflete alterações do banco local: inserir, editar ou excluir um exemplar muda
 * a próxima emissão sem cópia estática.
 */
public interface ReportRepository {

    public fun observePopulation(): Flow<ReportPopulation>

    /**
     * Fonte do RF06: coleções ativas com itens resolvidos pela regra única de posse
     * (`OWNED`) e séries ativas do catálogo (RC-11, FR-6136).
     */
    public fun observeCompletionSource(): Flow<CompletionSource>
}
