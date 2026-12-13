package br.com.diecastcollector.domain.usecase

import br.com.diecastcollector.domain.error.DomainError
import br.com.diecastcollector.domain.error.DomainResult
import br.com.diecastcollector.domain.model.RarityClassification
import br.com.diecastcollector.domain.model.RarityClassificationDraft
import br.com.diecastcollector.domain.model.RarityFamily
import br.com.diecastcollector.domain.model.RarityReport
import br.com.diecastcollector.domain.model.RaritySourceCategory
import br.com.diecastcollector.domain.model.RaritySourceDraft
import br.com.diecastcollector.domain.model.RarityStatus
import br.com.diecastcollector.domain.model.RaritySummary
import br.com.diecastcollector.domain.model.RarityTargetScope
import br.com.diecastcollector.domain.model.RarityType
import br.com.diecastcollector.domain.repository.RarityRepository
import com.google.common.truth.Truth.assertThat
import java.time.Instant
import java.util.UUID
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Test

/**
 * Casos de uso de classificação (T01–T03, T07, T08, T11, T23).
 *
 * O repositório falso guarda o que foi salvo: o teste confere a regra do domínio, não o
 * SQL — esse fica nos testes de `:core:data`.
 */
public class SaveRarityClassificationTest {

    private val types = listOf(
        RarityType("rarity-th", "TH", "Treasure Hunt (TH)", RarityFamily.TREASURE_HUNT),
        RarityType("rarity-sth", "STH", "Super Treasure Hunt (STH)", RarityFamily.TREASURE_HUNT),
        RarityType("rarity-chase", "CHASE", "Chase", RarityFamily.CHASE_SPECIAL),
        RarityType(
            "rarity-error-car",
            "ERROR_CAR",
            "Error Car",
            RarityFamily.OTHER,
            targetScope = RarityTargetScope.EXEMPLAR,
        ),
        RarityType("rarity-off", "OFF", "Tipo desativado", RarityFamily.OTHER, isActive = false),
    )

    private val repository = FakeRarityRepository(
        types = types,
        exemplarVariants = mapOf("e1" to "v1", "e2" to "v2"),
    )
    private val save = SaveRarityClassification(repository)
    private val remove = RemoveRarityClassification(repository)

    private fun draft(
        typeId: String = "rarity-sth",
        status: RarityStatus = RarityStatus.REPORTED,
        sources: List<RaritySourceDraft> = emptyList(),
        exemplarId: String? = null,
        notes: String? = null,
    ) = RarityClassificationDraft(
        typeId = typeId,
        variantId = "v1",
        exemplarId = exemplarId,
        status = status,
        sources = sources,
        notes = notes,
    )

    @Test
    public fun `classificar th sth e chase usa a situacao padrao`() = runTest {
        listOf("rarity-th", "rarity-sth", "rarity-chase").forEach { typeId ->
            val saved = save(draft(typeId = typeId)).getOrThrow()
            assertThat(saved.status).isEqualTo(RarityStatus.REPORTED)
            assertThat(saved.typeId).isEqualTo(typeId)
        }
        assertThat(repository.stored).hasSize(3)
    }

    @Test
    public fun `mesmo tipo na mesma variante e recusado`() = runTest {
        save(draft()).getOrThrow()
        val repeated = save(draft())

        assertThat(repeated.exceptionOrNull()).isEqualTo(DomainError.Duplicate)
    }

    @Test
    public fun `confirmar sem fonte elegivel e recusado`() = runTest {
        val outcome = save(
            draft(
                status = RarityStatus.CONFIRMED,
                sources = listOf(RaritySourceDraft(RaritySourceCategory.USER, "Minha memória")),
            ),
        )

        assertThat(outcome.exceptionOrNull()).isInstanceOf(DomainError.Validation::class.java)
        assertThat(repository.stored).isEmpty()
    }

    @Test
    public fun `confirmar com fonte oficial e aceito`() = runTest {
        val saved = save(
            draft(
                status = RarityStatus.CONFIRMED,
                sources = listOf(
                    RaritySourceDraft(RaritySourceCategory.MANUFACTURER_OFFICIAL, "Catálogo 2024"),
                ),
            ),
        ).getOrThrow()

        assertThat(saved.status).isEqualTo(RarityStatus.CONFIRMED)
    }

    @Test
    public fun `tipo desativado nao aceita classificacao nova`() = runTest {
        val outcome = save(draft(typeId = "rarity-off"))

        assertThat(outcome.exceptionOrNull()).isInstanceOf(DomainError.Blocked::class.java)
    }

    @Test
    public fun `tipo de variante ligado a exemplar e recusado`() = runTest {
        val outcome = save(draft(typeId = "rarity-sth", exemplarId = "e1"))

        assertThat(outcome.exceptionOrNull()).isInstanceOf(DomainError.Validation::class.java)
        assertThat((outcome.exceptionOrNull() as DomainError.Validation).reason)
            .contains("variante")
        assertThat(repository.stored).isEmpty()
    }

    @Test
    public fun `exemplar de outra variante e recusado`() = runTest {
        val outcome = save(draft(typeId = "rarity-error-car", exemplarId = "e2"))

        assertThat(outcome.exceptionOrNull()).isInstanceOf(DomainError.Validation::class.java)
        assertThat((outcome.exceptionOrNull() as DomainError.Validation).reason)
            .contains("não é desta variante")
        assertThat(repository.stored).isEmpty()
    }

    @Test
    public fun `segundo error car do mesmo tipo no mesmo exemplar e bloqueado`() = runTest {
        save(draft(typeId = "rarity-error-car", exemplarId = "e1")).getOrThrow()

        val repeated = save(draft(typeId = "rarity-error-car", exemplarId = "e1"))

        assertThat(repeated.exceptionOrNull()).isEqualTo(DomainError.Duplicate)
        assertThat(repository.stored).hasSize(1)
    }

    @Test
    public fun `disputar sem fonte e com observacao curta e recusado`() = runTest {
        val outcome = save(
            draft(status = RarityStatus.DISPUTED, notes = "curto"),
        )

        assertThat(outcome.exceptionOrNull()).isInstanceOf(DomainError.Validation::class.java)
        assertThat(repository.stored).isEmpty()
    }

    @Test
    public fun `remover e idempotente e preserva as demais`() = runTest {
        val first = save(draft(typeId = "rarity-th")).getOrThrow()
        save(draft(typeId = "rarity-chase")).getOrThrow()

        assertThat(remove(first.id).isSuccess).isTrue()
        assertThat(remove(first.id).isSuccess).isTrue()
        assertThat(repository.stored).hasSize(1)
        assertThat(repository.stored.values.single().typeId).isEqualTo("rarity-chase")
    }
}

/** Repositório em memória: guarda as classificações e aplica a unicidade por tipo e alvo. */
private class FakeRarityRepository(
    private val types: List<RarityType>,
    private val exemplarVariants: Map<String, String> = emptyMap(),
) : RarityRepository {

    val stored: MutableMap<String, RarityClassification> = linkedMapOf()

    override fun observeTypes(includeInactive: Boolean): Flow<List<RarityType>> =
        flowOf(if (includeInactive) types else types.filter { it.isActive })

    override fun observeByVariant(variantId: String): Flow<List<RarityClassification>> =
        flowOf(stored.values.filter { it.variantId == variantId })

    override fun observeByExemplar(exemplarId: String): Flow<List<RarityClassification>> =
        flowOf(stored.values.filter { it.exemplarId == exemplarId })

    override fun observeBadges(): Flow<Map<String, RaritySummary>> = flowOf(emptyMap())

    override suspend fun findType(id: String): RarityType? = types.firstOrNull { it.id == id }

    override suspend fun findClassification(id: String): RarityClassification? = stored[id]

    override suspend fun exemplarVariantId(exemplarId: String): String? = exemplarVariants[exemplarId]

    override suspend fun saveType(type: RarityType): DomainResult<RarityType> = Result.success(type)

    override suspend fun setTypeActive(id: String, active: Boolean): DomainResult<Unit> =
        Result.success(Unit)

    override suspend fun deleteType(id: String): DomainResult<Unit> = Result.success(Unit)

    override suspend fun saveClassification(
        draft: RarityClassificationDraft,
    ): DomainResult<RarityClassification> {
        val type = types.first { it.id == draft.typeId }
        val repeated = stored.values.any {
            it.typeId == draft.typeId && it.variantId == draft.variantId &&
                it.exemplarId == draft.exemplarId
        }
        if (repeated) return Result.failure(DomainError.Duplicate)
        val id = draft.id ?: UUID.randomUUID().toString()
        val now = Instant.ofEpochMilli(1_700_000_000_000)
        val saved = RarityClassification(
            id = id,
            typeId = type.id,
            typeName = type.name,
            typeCode = type.code,
            family = type.family,
            variantId = draft.variantId,
            exemplarId = draft.exemplarId,
            status = RarityRules.settleStatus(draft.status, draft.sources),
            notes = draft.notes,
            createdAt = now,
            updatedAt = now,
        )
        stored[id] = saved
        return Result.success(saved)
    }

    override suspend fun removeClassification(id: String): DomainResult<Unit> {
        stored.remove(id)
        return Result.success(Unit)
    }

    override suspend fun report(): RarityReport =
        RarityReport(counts = emptyList(), pending = emptyList(), variantTotal = 0, exemplarTotal = 0)
}
