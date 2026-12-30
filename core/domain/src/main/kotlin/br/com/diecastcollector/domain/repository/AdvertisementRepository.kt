package br.com.diecastcollector.domain.repository

import br.com.diecastcollector.domain.error.DomainResult
import br.com.diecastcollector.domain.model.AdAvailableExemplar
import br.com.diecastcollector.domain.model.AdDraft
import br.com.diecastcollector.domain.model.AdPreferences
import br.com.diecastcollector.domain.model.AdClosureReason
import br.com.diecastcollector.domain.model.AdClosureTarget
import br.com.diecastcollector.domain.model.Advertisement
import br.com.diecastcollector.domain.model.AdvertisementClosure
import br.com.diecastcollector.domain.model.AdvertisementContent
import br.com.diecastcollector.domain.model.AdvertisementStatus
import kotlinx.coroutines.flow.Flow

/**
 * Anúncios comerciais (spec 038).
 *
 * Nenhum método escreve no acervo: exemplar, oferta, negociação e foto são somente leitura.
 * O estado do anúncio é independente da situação do exemplar (FR-002, FR-040).
 */
public interface AdvertisementRepository {

    /** Anúncios salvos, mais recentes primeiro, com itens e pagamentos. */
    public fun observeAll(): Flow<List<Advertisement>>

    public fun observeById(id: String): Flow<Advertisement?>

    public suspend fun getById(id: String): Advertisement?

    /** Exemplares `OWNED` com oferta `SALE`, `TRADE` ou `BOTH`. */
    public fun observeAvailableExemplars(): Flow<List<AdAvailableExemplar>>

    public suspend fun getAvailableExemplars(ids: List<String>): List<AdAvailableExemplar>

    public suspend fun getExemplar(exemplarId: String): AdAvailableExemplar?

    public suspend fun save(draft: AdDraft, existing: Advertisement? = null): DomainResult<Advertisement>

    public suspend fun updateStatus(
        id: String,
        status: AdvertisementStatus,
        expectedRowVersion: Long,
    ): DomainResult<Advertisement>

    /** Encerra o anúncio sem negociação (`GAVE_UP`/`OTHER`); não altera exemplar nem oferta. */
    public suspend fun closeAd(
        adId: String,
        reason: AdClosureReason,
        description: String? = null,
        expectedRowVersion: Long,
    ): DomainResult<Advertisement>

    /** Histórico append-only de encerramentos do anúncio, mais recente primeiro. */
    public suspend fun closuresFor(adId: String): List<AdvertisementClosure>

    /** Valida que o anúncio está ativo e todos os exemplares vinculados existem e estão `OWNED`. */
    public suspend fun validateShare(adId: String): DomainResult<Unit>

    /** Itens vinculados ao anúncio com o estado real do exemplar (seletor de lote). */
    public suspend fun closureTargets(adId: String): DomainResult<List<AdClosureTarget>>

    public suspend fun loadPreferences(): AdPreferences

    public suspend fun savePreferences(preferences: AdPreferences)

    public suspend fun clearPreferences()

    /** Verdadeiro quando existe anúncio vinculado ao exemplar (bloqueia exclusão, FR-043). */
    public suspend fun hasAdForExemplar(exemplarId: String): Boolean

    /** Monta o conteúdo de renderização lendo as fotos do exemplar em armazenamento privado. */
    public suspend fun buildContent(ad: Advertisement): AdvertisementContent
}
