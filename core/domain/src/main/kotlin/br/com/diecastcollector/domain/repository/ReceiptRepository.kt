package br.com.diecastcollector.domain.repository

import br.com.diecastcollector.domain.error.DomainResult
import br.com.diecastcollector.domain.model.Receipt
import br.com.diecastcollector.domain.model.ReceiptEmitRequest
import br.com.diecastcollector.domain.model.ReceiptEmitResult
import br.com.diecastcollector.domain.model.ReceiptIdentity
import br.com.diecastcollector.domain.model.ReceiptOptions
import br.com.diecastcollector.domain.model.ReceiptPreferences
import br.com.diecastcollector.domain.model.ReceiptPreview
import br.com.diecastcollector.domain.model.ReceiptRevision
import br.com.diecastcollector.domain.model.ReceiptSummary
import kotlinx.coroutines.flow.Flow

/**
 * Repositório de comprovantes.
 *
 * Nenhum método escreve em negociação, acervo, fotos, ofertas, anúncios, financeiro ou
 * relatórios. `preparePreview` é somente leitura; a primeira emissão confirmada cria o
 * comprovante e a revisão 1; reemissões criam a próxima revisão.
 */
public interface ReceiptRepository {

    /** Resumos de comprovantes dos exemplares de uma variante/exemplar (histórico). */
    public fun observeReceiptForExemplar(exemplarId: String): Flow<List<ReceiptSummary>>

    public suspend fun getReceiptForNegotiation(negotiationId: String): Receipt?

    public suspend fun getRevision(revisionId: String): ReceiptRevision?

    public suspend fun getRevisions(receiptId: String): List<ReceiptRevision>

    /** Somente leitura: não cria snapshot, comprovante nem revisão. */
    public suspend fun preparePreview(
        negotiationId: String,
        options: ReceiptOptions,
        identity: ReceiptIdentity,
    ): DomainResult<ReceiptPreview>

    public suspend fun emit(request: ReceiptEmitRequest): DomainResult<ReceiptEmitResult>

    public fun observePreferences(): Flow<ReceiptPreferences>

    public suspend fun savePreferences(preferences: ReceiptPreferences): DomainResult<ReceiptPreferences>

    /** Exclusão total de dados (controle de dados): remove comprovantes e arquivos privados. */
    public suspend fun clearAllReceiptData(): DomainResult<Unit>
}
