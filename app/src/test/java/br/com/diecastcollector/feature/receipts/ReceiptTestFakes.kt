package br.com.diecastcollector.feature.receipts

import br.com.diecastcollector.domain.error.DomainError
import br.com.diecastcollector.domain.error.DomainResult
import br.com.diecastcollector.domain.model.IsoDate
import br.com.diecastcollector.domain.model.MoneyCents
import br.com.diecastcollector.domain.model.NegotiationSnapshot
import br.com.diecastcollector.domain.model.NegotiationSnapshotItem
import br.com.diecastcollector.domain.model.NegotiationStatus
import br.com.diecastcollector.domain.model.NegotiationType
import br.com.diecastcollector.domain.model.Receipt
import br.com.diecastcollector.domain.model.ReceiptEmitRequest
import br.com.diecastcollector.domain.model.ReceiptEmitResult
import br.com.diecastcollector.domain.model.ReceiptIdentity
import br.com.diecastcollector.domain.model.ReceiptItemRole
import br.com.diecastcollector.domain.model.ReceiptOptions
import br.com.diecastcollector.domain.model.ReceiptPreferences
import br.com.diecastcollector.domain.model.ReceiptPreview
import br.com.diecastcollector.domain.model.ReceiptRevision
import br.com.diecastcollector.domain.model.ReceiptSnapshotSource
import br.com.diecastcollector.domain.model.ReceiptSummary
import br.com.diecastcollector.domain.repository.ReceiptRepository
import br.com.diecastcollector.domain.usecase.ReceiptContentBuilder
import java.time.Instant
import java.time.LocalDate
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

internal class FakeReceiptRepository : ReceiptRepository {

    val preferences = MutableStateFlow(ReceiptPreferences())
    val emitRequests = mutableListOf<ReceiptEmitRequest>()
    var previewFailure: DomainError? = null
    var emitFailure: DomainError? = null
    var retainEmit: CompletableDeferred<Unit>? = null
    var emitResult: DomainResult<ReceiptEmitResult>? = null

    override fun observeReceiptForExemplar(exemplarId: String): Flow<List<ReceiptSummary>> =
        MutableStateFlow(emptyList())

    override suspend fun getReceiptForNegotiation(negotiationId: String): Receipt? = null

    override suspend fun getRevision(revisionId: String): ReceiptRevision? = null

    override suspend fun getRevisions(receiptId: String): List<ReceiptRevision> = emptyList()

    override suspend fun preparePreview(
        negotiationId: String,
        options: ReceiptOptions,
        identity: ReceiptIdentity,
    ): DomainResult<ReceiptPreview> {
        previewFailure?.let { return Result.failure(it) }
        val now = Instant.parse("2026-05-01T12:00:00Z")
        val snapshot = NegotiationSnapshot(
            negotiationId = negotiationId,
            source = ReceiptSnapshotSource.LEGACY_AT_EMISSION,
            capturedAt = now,
            negotiationType = NegotiationType.SALE,
            negotiationStatus = NegotiationStatus.CLOSED,
            startedAt = now,
            closedAt = now,
            counterparty = "Ana",
            amount = MoneyCents(12_000),
            notes = "Entrega em mãos.",
            items = listOf(
                NegotiationSnapshotItem(
                    id = "i1",
                    negotiationId = negotiationId,
                    role = ReceiptItemRole.DELIVERED,
                    sortOrder = 1,
                    exemplarId = "e1",
                    modelName = "Twin Mill",
                    manufacturerName = "Mattel",
                    condition = br.com.diecastcollector.domain.model.Condition.LOOSE,
                    estimatedValue = MoneyCents(10_000),
                    estimatedValueDate = IsoDate(LocalDate.of(2026, 4, 10)),
                ),
            ),
        )
        val document = ReceiptContentBuilder.build(
            snapshot = snapshot,
            options = options,
            identity = identity,
            displayCode = "CP-A1B2C3D4E5F6",
            revisionNumber = if (emitRequests.isEmpty()) 1 else emitRequests.size + 1,
            logoPath = null,
        )
        return Result.success(
            ReceiptPreview(
                document = document,
                snapshotSource = ReceiptSnapshotSource.LEGACY_AT_EMISSION,
                displayCode = "CP-A1B2C3D4E5F6",
                revisionNumber = 1,
                hasReceipt = emitRequests.isNotEmpty(),
            ),
        )
    }

    override suspend fun emit(request: ReceiptEmitRequest): DomainResult<ReceiptEmitResult> {
        emitRequests += request
        retainEmit?.await()
        emitFailure?.let { return Result.failure(it) }
        emitResult?.let { return it }
        val now = Instant.parse("2026-05-01T12:00:00Z")
        val revisionNumber = emitRequests.size
        val receipt = Receipt(
            id = "r1",
            negotiationId = request.negotiationId,
            displayCode = "CP-A1B2C3D4E5F6",
            createdAt = now,
            updatedAt = now,
            currentRevision = revisionNumber,
        )
        val revision = ReceiptRevision(
            id = "v$revisionNumber",
            requestId = request.requestId,
            receiptId = receipt.id,
            revisionNumber = revisionNumber,
            issuedAt = now,
            format = request.format,
            snapshotSource = ReceiptSnapshotSource.LEGACY_AT_EMISSION,
            options = request.options,
            identity = request.identity,
            contentHash = "hash-$revisionNumber",
        )
        return Result.success(ReceiptEmitResult(receipt, revision))
    }

    override fun observePreferences(): Flow<ReceiptPreferences> = preferences

    override suspend fun savePreferences(preferences: ReceiptPreferences): DomainResult<ReceiptPreferences> {
        this.preferences.value = preferences
        return Result.success(preferences)
    }

    override suspend fun clearAllReceiptData(): DomainResult<Unit> = Result.success(Unit)
}
