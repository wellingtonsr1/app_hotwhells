package br.com.diecastcollector.feature.catalog

import br.com.diecastcollector.domain.model.IncompleteEntry
import br.com.diecastcollector.domain.model.SearchFilterOptions
import br.com.diecastcollector.domain.model.SearchFilters
import br.com.diecastcollector.domain.model.SearchResultItem
import br.com.diecastcollector.domain.model.VariantSummary
import br.com.diecastcollector.domain.repository.CarModelRepository
import br.com.diecastcollector.domain.repository.SearchRepository
import br.com.diecastcollector.domain.repository.VariantRepository
import br.com.diecastcollector.domain.error.DomainResult
import br.com.diecastcollector.domain.model.CarModel
import br.com.diecastcollector.domain.model.Variant
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf

/**
 * Dublês da pesquisa integrada ao Catálogo (spec 011, Fase 2 — T904).
 *
 * Existem só no código de teste. As interfaces de `core:domain` não mudam: o que se dubla
 * aqui é o que a feature consome (`observeSummaries`, `observeIncomplete`, `variantIds`).
 *
 * Os nomes levam o prefixo `Catalog` porque o pacote de teste `feature.catalog` já declara
 * `private class FakeVariantRepository` e `FakeCarModelRepository` (em
 * `VariantFormViewModelTest.kt`), e classes de topo do mesmo pacote colidem.
 */

/**
 * Acervo observável: emitir em [summaries] simula inclusão, edição, arquivamento ou exclusão
 * durante a pesquisa (`consultaRefeitaQuandoAcervoMuda`, T912).
 */
internal class FakeCatalogVariantRepository(
    initial: List<VariantSummary> = emptyList(),
) : VariantRepository {

    val summaries: MutableStateFlow<List<VariantSummary>> = MutableStateFlow(initial)

    override fun observeSummaries(): Flow<List<VariantSummary>> = summaries

    override fun observeSummariesByModel(modelId: String): Flow<List<VariantSummary>> =
        flowOf(summaries.value.filter { it.modelId == modelId })

    override fun observeByModel(modelId: String): Flow<List<Variant>> = flowOf(emptyList())

    override suspend fun findById(id: String): Variant? = null

    override suspend fun findActiveByFingerprint(fingerprint: String): Variant? = null

    override suspend fun create(variant: Variant): DomainResult<Variant> =
        Result.failure(IllegalStateException("não usado nos testes da pesquisa"))

    override suspend fun update(variant: Variant): DomainResult<Variant> =
        Result.failure(IllegalStateException("não usado nos testes da pesquisa"))

    override suspend fun archive(id: String): DomainResult<Unit> =
        Result.failure(IllegalStateException("não usado nos testes da pesquisa"))

    override suspend fun mergeVariants(targetId: String, absorbedId: String): DomainResult<Unit> =
        Result.failure(IllegalStateException("não usado nos testes da pesquisa"))
}

/**
 * Cadastros incompletos: a pesquisa não os altera (`semResultadosNaoZeraContagemDeIncompletos`).
 * [initialIncomplete] existe para provar que a contagem sobrevive à filtragem.
 */
internal class FakeCatalogCarModelRepository(
    private val initialIncomplete: List<IncompleteEntry> = emptyList(),
) : CarModelRepository {

    override fun observeActive(): Flow<List<CarModel>> = flowOf(emptyList())

    override fun observeById(id: String): Flow<CarModel?> = flowOf(null)

    override fun observeByManufacturer(manufacturerId: String): Flow<List<CarModel>> =
        flowOf(emptyList())

    override suspend fun findById(id: String): CarModel? = null

    override suspend fun findByIdentity(
        manufacturerId: String,
        name: String,
        scale: String,
    ): CarModel? = null

    override suspend fun add(
        manufacturerId: String,
        name: String,
        scale: String,
        brandId: String?,
        realVehicleId: String?,
    ): DomainResult<CarModel> = Result.failure(IllegalStateException("não usado"))

    override suspend fun update(
        id: String,
        name: String,
        scale: String,
        bodyType: String?,
        material: String?,
        countryOfManufacture: String?,
        notes: String?,
        realVehicleId: String?,
    ): DomainResult<CarModel> = Result.failure(IllegalStateException("não usado"))

    override suspend fun archive(id: String): DomainResult<Unit> =
        Result.failure(IllegalStateException("não usado"))

    override fun observeIncomplete(): Flow<List<IncompleteEntry>> = flowOf(initialIncomplete)
}

/**
 * Correspondência por termo, como a FTS4 do repositório real: [idsByTerm] é o mapa
 * `termo → ids`. [queries] registra a ordem dos termos recebidos e [callsByTerm], quantas
 * vezes cada termo foi consultado — é com isso que se prova NFR-905 (uma consulta por termo
 * digerido) e FR-936 (nenhuma consulta com termo branco).
 */
internal class FakeCatalogSearchRepository(
    private val idsByTerm: Map<String, List<String>> = emptyMap(),
) : SearchRepository {

    val queries: MutableList<String> = mutableListOf()

    val callsByTerm: MutableMap<String, Int> = mutableMapOf()

    val callCount: Int get() = queries.size

    override fun observeResults(filters: SearchFilters): Flow<List<SearchResultItem>> =
        flowOf(emptyList())

    override fun observeOptions(): Flow<SearchFilterOptions> = flowOf(SearchFilterOptions())

    override suspend fun variantIds(query: String, limit: Int): List<String> {
        queries += query
        callsByTerm[query] = (callsByTerm[query] ?: 0) + 1
        return idsByTerm[query].orEmpty().take(limit)
    }

    override suspend fun rebuild(): DomainResult<Unit> = Result.success(Unit)
}
