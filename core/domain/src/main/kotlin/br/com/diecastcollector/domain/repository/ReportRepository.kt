package br.com.diecastcollector.domain.repository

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
}
