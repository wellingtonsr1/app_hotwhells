package br.com.diecastcollector.domain.repository

import br.com.diecastcollector.domain.error.DomainResult
import br.com.diecastcollector.domain.model.RarityClassification
import br.com.diecastcollector.domain.model.RarityClassificationDraft
import br.com.diecastcollector.domain.model.RarityReport
import br.com.diecastcollector.domain.model.RaritySummary
import br.com.diecastcollector.domain.model.RarityType
import kotlinx.coroutines.flow.Flow

/**
 * Catálogo de tipos e classificações de raridade (FR-3060–FR-3101).
 *
 * Nenhum método aqui recebe ou devolve valor financeiro (RN-04): classificação e dinheiro
 * são dados independentes.
 */
public interface RarityRepository {

    /** Tipos ativos por família e ordem; `includeInactive` só na tela de gestão. */
    public fun observeTypes(includeInactive: Boolean = false): Flow<List<RarityType>>

    public fun observeByVariant(variantId: String): Flow<List<RarityClassification>>

    public fun observeByExemplar(exemplarId: String): Flow<List<RarityClassification>>

    /** Selos por variante, em uma única consulta (R-04, FR-3080). */
    public fun observeBadges(): Flow<Map<String, RaritySummary>>

    public suspend fun findType(id: String): RarityType?

    public suspend fun findClassification(id: String): RarityClassification?

    /**
     * Variante dona do exemplar; `null` quando o exemplar não existe.
     *
     * Usado pelo domínio para recusar classificação de exemplar de outra variante; a
     * existência continua garantida pela FK no banco.
     */
    public suspend fun exemplarVariantId(exemplarId: String): String?

    public suspend fun saveType(type: RarityType): DomainResult<RarityType>

    public suspend fun setTypeActive(id: String, active: Boolean): DomainResult<Unit>

    /** Exclui tipo de usuário sem uso; com vínculo a operação é bloqueada (FR-3101). */
    public suspend fun deleteType(id: String): DomainResult<Unit>

    public suspend fun saveClassification(
        draft: RarityClassificationDraft,
    ): DomainResult<RarityClassification>

    public suspend fun removeClassification(id: String): DomainResult<Unit>

    /** Recorte do relatório de inventário, sem contagem dupla (FR-3086–FR-3088). */
    public suspend fun report(): RarityReport
}
