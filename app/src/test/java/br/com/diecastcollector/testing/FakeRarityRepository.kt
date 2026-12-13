package br.com.diecastcollector.testing

import br.com.diecastcollector.domain.error.DomainError
import br.com.diecastcollector.domain.error.DomainResult
import br.com.diecastcollector.domain.model.RarityClassification
import br.com.diecastcollector.domain.model.RarityClassificationDraft
import br.com.diecastcollector.domain.model.RarityReport
import br.com.diecastcollector.domain.model.RaritySummary
import br.com.diecastcollector.domain.model.RarityType
import br.com.diecastcollector.domain.repository.RarityRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map

/**
 * Repositório de raridade em memória para os testes de ViewModel.
 *
 * Guarda tipos e classificações em `MutableStateFlow`, então a tela reage como no app sem
 * precisar de Room. A regra de situação/fonte continua sendo a do domínio.
 */
internal class FakeRarityRepository(
    types: List<RarityType> = emptyList(),
    /** Tipos com uso: `deleteType` recusa, como no repositório real (RN-06). */
    private val inUseTypeIds: Set<String> = emptySet(),
    /** Selos por variante; vazio nos testes que não exercitam raridade no Catálogo. */
    private val badges: Map<String, RaritySummary> = emptyMap(),
) : RarityRepository {

    private val typeFlow = MutableStateFlow(types)
    private val classifications = MutableStateFlow<List<RarityClassification>>(emptyList())
    val deletedTypeIds: MutableList<String> = mutableListOf()

    override fun observeTypes(includeInactive: Boolean): Flow<List<RarityType>> =
        typeFlow.map { list -> if (includeInactive) list else list.filter { it.isActive } }

    override fun observeByVariant(variantId: String): Flow<List<RarityClassification>> =
        classifications.map { list -> list.filter { it.variantId == variantId } }

    override fun observeByExemplar(exemplarId: String): Flow<List<RarityClassification>> =
        classifications.map { list -> list.filter { it.exemplarId == exemplarId } }

    override fun observeBadges(): Flow<Map<String, RaritySummary>> = flowOf(badges)

    override suspend fun findType(id: String): RarityType? = typeFlow.value.firstOrNull { it.id == id }

    override suspend fun findClassification(id: String): RarityClassification? =
        classifications.value.firstOrNull { it.id == id }

    override suspend fun exemplarVariantId(exemplarId: String): String? = null

    override suspend fun saveType(type: RarityType): DomainResult<RarityType> {
        typeFlow.value = typeFlow.value.filterNot { it.id == type.id } + type
        return Result.success(type)
    }

    override suspend fun setTypeActive(id: String, active: Boolean): DomainResult<Unit> {
        typeFlow.value = typeFlow.value.map { if (it.id == id) it.copy(isActive = active) else it }
        return Result.success(Unit)
    }

    override suspend fun deleteType(id: String): DomainResult<Unit> {
        if (id in inUseTypeIds) return Result.failure(DomainError.Blocked("Tipo em uso."))
        typeFlow.value = typeFlow.value.filterNot { it.id == id }
        deletedTypeIds += id
        return Result.success(Unit)
    }

    override suspend fun saveClassification(
        draft: RarityClassificationDraft,
    ): DomainResult<RarityClassification> {
        val type = findType(draft.typeId) ?: return Result.failure(IllegalStateException("tipo"))
        val id = draft.id ?: "rarity-${classifications.value.size + 1}"
        val saved = RarityClassification(
            id = id,
            typeId = type.id,
            typeName = type.name,
            typeCode = type.code,
            family = type.family,
            variantId = draft.variantId,
            exemplarId = draft.exemplarId,
            status = draft.status,
            notes = draft.notes,
            createdAt = java.time.Instant.EPOCH,
            updatedAt = java.time.Instant.EPOCH,
        )
        classifications.value = classifications.value.filterNot { it.id == id } + saved
        return Result.success(saved)
    }

    override suspend fun removeClassification(id: String): DomainResult<Unit> {
        classifications.value = classifications.value.filterNot { it.id == id }
        return Result.success(Unit)
    }

    override suspend fun report(): RarityReport =
        RarityReport(emptyList(), emptyList(), 0, 0)
}
