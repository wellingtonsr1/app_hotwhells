package br.com.diecastcollector.domain.repository

import br.com.diecastcollector.domain.error.DomainResult
import br.com.diecastcollector.domain.model.AppSetting
import br.com.diecastcollector.domain.model.HistoryEntry
import br.com.diecastcollector.domain.model.PageResult
import br.com.diecastcollector.domain.model.SearchFilterOptions
import br.com.diecastcollector.domain.model.SearchFilters
import br.com.diecastcollector.domain.model.SearchResultItem
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** Trilha de auditoria: leitura por entidade; escrita só pelo `AuditLogWriter`. */
public interface HistoryRepository {
    public fun observeFor(entityType: String, entityId: String): Flow<List<HistoryEntry>>
}

/** Preferências em chave/valor (FR-145, FR-171). */
public interface SettingRepository {
    public suspend fun value(key: String): String?
    public fun observeValue(key: String): Flow<String?>
    public suspend fun put(setting: AppSetting): DomainResult<Unit>
    public suspend fun remove(key: String): DomainResult<Unit>
}

/**
 * Busca do acervo sobre o índice FTS4, com diacríticos removidos (FR-114–FR-122).
 *
 * `observeResults` devolve exemplares já filtrados e ordenados; a apresentação só monta
 * os cartões. `variantIds`/`rebuild` são operações diretas no índice, usadas por testes e
 * por manutenção.
 */
public interface SearchRepository {
    public fun observeResults(filters: SearchFilters): Flow<List<SearchResultItem>>

    /** Página da busca (A-01), na mesma ordem da consulta completa. */
    public fun observeResultsPage(
        filters: SearchFilters,
        limit: Int,
        offset: Int,
    ): Flow<PageResult<SearchResultItem>> = observeResults(filters).map { all ->
        val safeLimit = limit.coerceAtLeast(1)
        val safeOffset = offset.coerceAtLeast(0)
        val items = all.drop(safeOffset).take(safeLimit)
        PageResult(items, safeOffset + items.size < all.size)
    }
    public fun observeOptions(): Flow<SearchFilterOptions>
    public suspend fun variantIds(query: String, limit: Int = 50): List<String>
    public suspend fun rebuild(): DomainResult<Unit>
}
