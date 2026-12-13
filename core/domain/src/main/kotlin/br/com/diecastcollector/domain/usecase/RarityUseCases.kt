package br.com.diecastcollector.domain.usecase

import br.com.diecastcollector.domain.error.DomainError
import br.com.diecastcollector.domain.error.DomainResult
import br.com.diecastcollector.domain.model.RarityClassification
import br.com.diecastcollector.domain.model.RarityClassificationDraft
import br.com.diecastcollector.domain.model.RarityStatus
import br.com.diecastcollector.domain.model.RarityTargetScope
import br.com.diecastcollector.domain.model.RarityType
import br.com.diecastcollector.domain.repository.RarityRepository
import java.util.UUID
import kotlinx.coroutines.flow.first

/**
 * Grava uma classificação depois das regras do contrato §1 (FR-3060, FR-3070–FR-3073).
 *
 * `CONFIRMED` sem fonte elegível nunca chega ao banco: a situação é validada aqui e de novo
 * no repositório, porque a importação usa o mesmo caminho.
 */
public class SaveRarityClassification (
    private val repository: RarityRepository,
) {

    public suspend operator fun invoke(
        draft: RarityClassificationDraft,
        type: RarityType? = null,
    ): DomainResult<RarityClassification> = try {
        val resolved = type ?: repository.findType(draft.typeId) ?: throw DomainError.NotFound
        if (!resolved.isActive && draft.id == null) {
            throw DomainError.Blocked("Este tipo de raridade está desativado.")
        }
        RarityRules.requireValidDraft(draft, resolved)
        val exemplarId = draft.exemplarId
        if (exemplarId != null) {
            val owner = repository.exemplarVariantId(exemplarId)
            if (owner != null && owner != draft.variantId) {
                throw DomainError.Validation("O exemplar escolhido não é desta variante.")
            }
        }
        repository.saveClassification(draft)
    } catch (error: Throwable) {
        Result.failure(error.asDomainError("Falha ao salvar a classificação."))
    }
}

/** Remove a classificação e deixa o histórico; nada mais do acervo é tocado (FR-3091). */
public class RemoveRarityClassification (
    private val repository: RarityRepository,
) {

    public suspend operator fun invoke(id: String): DomainResult<Unit> = try {
        repository.removeClassification(id)
    } catch (error: Throwable) {
        Result.failure(error.asDomainError("Falha ao remover a classificação."))
    }
}

/** Cria ou edita um tipo do catálogo local, sem duplicar nome (FR-3062). */
public class SaveRarityType (
    private val repository: RarityRepository,
) {

    public suspend operator fun invoke(type: RarityType): DomainResult<RarityType> = try {
        val name = RarityRules.requireValidTypeName(type.name)
        val code = type.code.trim().ifEmpty { "USER_${type.id.take(8)}" }
        val repeated = repository.observeTypes(includeInactive = true).first().any {
            it.id != type.id && RarityRules.normalizeName(it.name) == RarityRules.normalizeName(name)
        }
        if (repeated) throw DomainError.Duplicate
        repository.saveType(type.copy(name = name, code = code))
    } catch (error: Throwable) {
        Result.failure(error.asDomainError("Falha ao salvar o tipo de raridade."))
    }
}

/** Novo tipo de usuário com id e ordem padrão. */
public class CreateRarityType (
    private val saveRarityType: SaveRarityType,
) {

    public suspend operator fun invoke(
        name: String,
        family: br.com.diecastcollector.domain.model.RarityFamily,
        scope: RarityTargetScope = RarityTargetScope.VARIANT,
        description: String? = null,
    ): DomainResult<RarityType> {
        val draft = RarityType(
            id = UUID.randomUUID().toString(),
            code = name.trim().uppercase().replace(Regex("[^A-Z0-9]+"), "_").take(40),
            name = name,
            family = family,
            targetScope = scope,
            description = description,
            isSystem = false,
            isActive = true,
            sortOrder = 900,
        )
        return saveRarityType(draft)
    }
}

/** Ativa/desativa tipo; desativar não apaga classificações (FR-3101). */
public class SetRarityTypeActive (
    private val repository: RarityRepository,
) {

    public suspend operator fun invoke(id: String, active: Boolean): DomainResult<Unit> = try {
        repository.setTypeActive(id, active)
    } catch (error: Throwable) {
        Result.failure(error.asDomainError("Falha ao atualizar o tipo de raridade."))
    }
}

/** Exclui tipo de usuário sem uso (RN-06). */
public class DeleteRarityType (
    private val repository: RarityRepository,
) {

    public suspend operator fun invoke(id: String): DomainResult<Unit> = try {
        repository.deleteType(id)
    } catch (error: Throwable) {
        Result.failure(error.asDomainError("Falha ao excluir o tipo de raridade."))
    }
}

/** Rebaixa para informada quando a fonte elegível some (data-model.md §6). */
public fun RarityStatus.withoutConfirmation(): RarityStatus =
    if (this == RarityStatus.CONFIRMED) RarityStatus.REPORTED else this

internal fun Throwable.asDomainError(fallback: String): DomainError =
    this as? DomainError ?: DomainError.Storage(message ?: fallback)
