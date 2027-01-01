package br.com.diecastcollector.domain.repository

import br.com.diecastcollector.domain.error.DomainResult
import br.com.diecastcollector.domain.model.Acquisition
import br.com.diecastcollector.domain.model.Condition
import br.com.diecastcollector.domain.model.Exemplar
import br.com.diecastcollector.domain.model.InventoryItem
import br.com.diecastcollector.domain.model.IsoDate
import br.com.diecastcollector.domain.model.Location
import br.com.diecastcollector.domain.model.LocationArchivePolicy
import br.com.diecastcollector.domain.model.LocationNode
import br.com.diecastcollector.domain.model.LocationType
import br.com.diecastcollector.domain.model.MoneyCents
import br.com.diecastcollector.domain.model.Movement
import br.com.diecastcollector.domain.model.PageResult
import br.com.diecastcollector.domain.model.PackagingCondition
import br.com.diecastcollector.domain.model.Photo
import br.com.diecastcollector.domain.model.PhotoAngle
import br.com.diecastcollector.domain.model.Valuation
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

/**
 * Exemplar físico (Art. I.1, I.12).
 * `add` grava exemplar + aquisição + movimentação + auditoria numa transação só;
 * `move` grava localização e movimentação na mesma transação (FR-091).
 */
public interface ExemplarRepository {
    public fun observeOwned(): Flow<List<Exemplar>>

    /** Página dos exemplares possuídos (A-01): mais recentes primeiro, sem sobreposição. */
    public fun observeOwnedPage(limit: Int, offset: Int): Flow<PageResult<Exemplar>> =
        observeOwned().map { all ->
            val safeLimit = limit.coerceAtLeast(1)
            val safeOffset = offset.coerceAtLeast(0)
            val items = all.drop(safeOffset).take(safeLimit)
            PageResult(items, safeOffset + items.size < all.size)
        }

    public fun observeByVariant(variantId: String): Flow<List<Exemplar>>
    public suspend fun findById(id: String): Exemplar?
    public suspend fun add(draft: NewExemplar): DomainResult<AddExemplarOutcome>

    /**
     * Edição dos campos do exemplar (FR-036). A versão esperada impede que uma tela
     * sobrescreva a escrita de outra (Art. I.12).
     */
    public suspend fun updateDetails(
        id: String,
        condition: Condition,
        packagingCondition: PackagingCondition?,
        notes: String?,
        expectedRowVersion: Long,
    ): DomainResult<Exemplar>
    /**
     * Move o exemplar conferindo a versão lida (Art. I.12). Versão desatualizada
     * devolve [br.com.diecastcollector.domain.error.DomainError.StaleWrite] e nada é gravado.
     */
    public suspend fun move(
        id: String,
        toLocationId: String?,
        expectedRowVersion: Long,
        note: String? = null,
    ): DomainResult<Unit>

    /**
     * Movimenta vários exemplares em **uma única transação** (FR-824, FR-835–FR-836, FR-838;
     * D-041-11). Tudo ou nada: qualquer falha desfaz o lote inteiro. Cada exemplar gera um
     * `movement` e uma trilha de auditoria. O destino `NULL` é «Sem localização». O destino
     * não pode ser a origem real de nenhum exemplar (D-041-06). A lista não pode ser vazia
     * nem conter IDs repetidos (nesse caso devolve [DomainError.Validation]).
     * Retorna a quantidade movida.
     */
    public suspend fun moveMany(
        requests: List<ExemplarMoveRequest>,
        toLocationId: String?,
        note: String?,
    ): DomainResult<Int>

    /**
     * Corrige a variante de um exemplar sem tocar em aquisição, avaliações, fotos ou
     * movimentações (FR-042). A versão lida é checada na escrita (Art. I.12).
     */
    public suspend fun reassignVariant(id: String, toVariantId: String): DomainResult<Unit>
    public suspend fun countByVariant(variantId: String): Int

    /**
     * Arquiva o exemplar: sai do acervo e das contagens, mas nada é apagado (Art. I.7).
     * A versão lida é checada na escrita (Art. I.12).
     */
    public suspend fun archive(id: String, expectedRowVersion: Long): DomainResult<Unit>

    /** Vínculos que impedem a exclusão física; a tela usa isso para explicar o bloqueio. */
    public suspend fun dependents(id: String): ExemplarDependents

    /**
     * Exclusão física, permitida **somente** quando não há vínculos (FR-028, Art. I.6).
     * Com qualquer dependente, devolve [br.com.diecastcollector.domain.error.DomainError.Blocked]
     * e a alternativa é [archive].
     */
    public suspend fun delete(id: String): DomainResult<Unit>
}

/** Pedido de movimentação de um exemplar em lote (objeto transitório; D-041-09). */
public data class ExemplarMoveRequest(
    val exemplarId: String,
    val expectedRowVersion: Long,
)

/**
 * Dependentes do exemplar, contados nas tabelas com FK `RESTRICT` (Art. I.6).
 *
 * A trilha de auditoria não entra na conta: ela é appende-only e continua válida mesmo
 * depois de uma exclusão permitida, porque registra o que aconteceu, não o que existe.
 */
public data class ExemplarDependents(
    val photos: Int = 0,
    val acquisitions: Int = 0,
    val valuations: Int = 0,
    val movements: Int = 0,
    val negotiations: Int = 0,
    /** Anúncios salvos vinculados ao exemplar (spec 038, FR-043). */
    val ads: Int = 0,
) {
    public val total: Int get() = photos + acquisitions + valuations + movements + negotiations + ads
    public val hasAny: Boolean get() = total > 0
}

/**
 * Rascunho de exemplar. O código interno não vem da tela: é gerado no repositório,
 * que é o único lugar com acesso ao banco para garantir unicidade (FR-038).
 */
public data class NewExemplar(
    val variantId: String,
    val condition: Condition,
    val packagingCondition: PackagingCondition? = null,
    val locationId: String? = null,
    val notes: String? = null,
    val acquisition: NewAcquisition? = null,
)

public data class NewAcquisition(
    val date: IsoDate,
    val price: MoneyCents? = null,
    val shipping: MoneyCents? = null,
    val discount: MoneyCents? = null,
    val store: String? = null,
    val seller: String? = null,
    val method: String? = null,
    val notes: String? = null,
)

/**
 * Resultado do cadastro: o exemplar criado e quantos a variante já tem.
 * A contagem é o que permite avisar "2º exemplar desta variante" sem bloquear (FR-039).
 */
public data class AddExemplarOutcome(
    val exemplar: Exemplar,
    val sameVariantCount: Int,
)

public interface PhotoRepository {
    public fun observeByExemplar(exemplarId: String): Flow<List<Photo>>

    /** Caminho da foto de capa de cada exemplar da variante, por id de exemplar. */
    public fun observePrimaryPathsByVariant(variantId: String): Flow<Map<String, String>>
    public suspend fun add(exemplarId: String, angle: PhotoAngle, source: ByteArray): DomainResult<Photo>
    public suspend fun setPrimary(exemplarId: String, photoId: String): DomainResult<Unit>

    /**
     * Troca só o ângulo da foto. O arquivo da imagem, a ordem, a principal e o exemplar
     * não mudam; nenhuma migração de banco é necessária (`angle` é texto).
     */
    public suspend fun updateAngle(photoId: String, angle: PhotoAngle): DomainResult<Photo>
    public suspend fun remove(photoId: String): DomainResult<Unit>

    /**
     * Substitui a sequência 360° do exemplar (spec 033 em teste). Cada foto vira um quadro
     * com o ângulo [PhotoAngle.TURN_360] e ordem `0..n-1`. Lista vazia remove a sequência.
     * Os arquivos anteriores saem só depois do commit; uma falha no meio não deixa a
     * sequência antiga pela metade.
     */
    public suspend fun replaceTurnFrames(
        exemplarId: String,
        frames: List<ByteArray>,
    ): DomainResult<List<Photo>>

    /**
     * Salva uma versão editada sem destruir o original (FR-214–FR-217).
     *
     * A base é sempre `original_path` (ou o próprio `path`, quando a foto nunca foi
     * editada) — quem processa é a tela, que trabalha sobre o original. A derivada
     * anterior, se houver, é apagada depois do commit: no máximo dois arquivos por foto.
     * Categoria, ordem, principal e vínculo com o exemplar não mudam (FR-218).
     */
    public suspend fun saveEdit(
        photoId: String,
        edited: ByteArray,
        editParams: String,
    ): DomainResult<Photo>

    /**
     * Apaga a derivada e volta a exibir o original (FR-216).
     * Sem original preservado devolve [br.com.diecastcollector.domain.error.DomainError.NotFound].
     */
    public suspend fun restoreOriginal(photoId: String): DomainResult<Photo>
}

/**
 * Localizações hierárquicas (FR-088–FR-095).
 *
 * Arquivar nunca cascateia: com exemplares dentro, a exclusão exige uma
 * [LocationArchivePolicy] explícita, e com sublocalização ativa é recusada.
 */
public interface LocationRepository {
    public fun observeActive(): Flow<List<Location>>

    /** Árvore montada na leitura, com a contagem de exemplares por localização. */
    public fun observeTree(): Flow<List<LocationNode>>

    public suspend fun children(parentId: String): List<Location>
    public suspend fun findById(id: String): Location?

    /**
     * Todas as localizações, inclusive arquivadas.
     *
     * A leitura de etiqueta precisa do código impresso de uma localização arquivada: o
     * código deriva do UUID, então a procura acontece sobre a lista completa (RN-08).
     * A implementação por omissão serve a quem não precisa de arquivadas.
     */
    public suspend fun allIncludingArchived(): List<Location> = observeActive().first()
    public suspend fun add(type: LocationType, name: String, parentId: String? = null): DomainResult<Location>
    public suspend fun rename(id: String, name: String): DomainResult<Unit>

    /**
     * Edita nome e tipo de uma localização existente. Corrige um local gravado com o tipo
     * errado sem apagar nem recriar, para manter exemplares e histórico no mesmo lugar.
     */
    public suspend fun update(
        id: String,
        name: String,
        type: LocationType,
    ): DomainResult<Unit> = rename(id, name)

    /**
     * Arquiva a localização devolvendo quantos exemplares foram tratados (FR-093).
     * Falha com `Blocked` quando há sublocalização ativa ou exemplares sem política.
     */
    public suspend fun archive(
        id: String,
        policy: LocationArchivePolicy = LocationArchivePolicy.None,
    ): DomainResult<Int>

    public suspend fun movements(exemplarId: String): Flow<List<Movement>>

    /** Inventário da localização **e das sublocalizações** (FR-094–FR-095). */
    public fun observeContents(locationId: String): Flow<List<InventoryItem>>
}

/**
 * Aquisição do exemplar (FR-074–FR-076). `save` é upsert por exemplar: uma aquisição por
 * unidade física, e editar não cria uma segunda linha.
 *
 * O total investido sai em `Long` cru: é soma do acervo e pode passar do limite de um item
 * (FR-076), diferente de [MoneyCents], que representa um valor.
 */
public interface AcquisitionRepository {
    public suspend fun findByExemplar(exemplarId: String): Acquisition?
    public suspend fun save(acquisition: Acquisition): DomainResult<Acquisition>
    public fun observeTotalInvested(): Flow<Long>
}

/** Avaliações em ordem decrescente: a primeira é o valor atual (FR-083–FR-084). */
public interface ValuationRepository {
    public fun observeByExemplar(exemplarId: String): Flow<List<Valuation>>
    public suspend fun add(valuation: Valuation): DomainResult<Valuation>

    /** Soma das avaliações mais recentes dos exemplares possuídos, em centavos (FR-085). */
    public fun observeCurrentEstimated(): Flow<Long>
}
