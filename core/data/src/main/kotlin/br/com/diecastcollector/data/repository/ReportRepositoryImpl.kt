package br.com.diecastcollector.data.repository

import br.com.diecastcollector.data.db.AppDatabase
import br.com.diecastcollector.data.db.dao.CompletionItemRow
import br.com.diecastcollector.data.db.dao.ReportPopulationRow
import br.com.diecastcollector.domain.model.CollectionItemStatus
import br.com.diecastcollector.domain.model.PageResult
import br.com.diecastcollector.domain.model.CompletionCollectionSource
import br.com.diecastcollector.domain.model.CompletionSeries
import br.com.diecastcollector.domain.model.CompletionSource
import br.com.diecastcollector.domain.model.ReportExemplar
import br.com.diecastcollector.domain.model.ReportLocation
import br.com.diecastcollector.domain.model.ReportPopulation
import br.com.diecastcollector.domain.repository.ReportRepository
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map

/**
 * População dos relatórios (T010): a consulta única do `ReportDao` mais as localizações
 * ativas para o filtro de localização com sublocalizações (FR-6160, FR-6329).
 */
@Singleton
public class ReportRepositoryImpl @Inject constructor(
    private val database: AppDatabase,
) : ReportRepository {

    override fun observePopulation(): Flow<ReportPopulation> = combine(
        database.reportDao().observePopulation(),
        database.locationDao().observeActive(),
    ) { rows, locations ->
        ReportPopulation(
            exemplars = rows.map { it.toDomain() },
            locations = locations.map { ReportLocation(it.id, it.name, it.parentId) },
        )
    }

    override fun observePopulationPage(limit: Int, offset: Int): Flow<PageResult<ReportExemplar>> {
        val safeLimit = limit.coerceAtLeast(1)
        val safeOffset = offset.coerceAtLeast(0)
        return database.reportDao().observePopulationPage(safeLimit + 1, safeOffset).map { rows ->
            PageResult(
                items = rows.take(safeLimit).map { it.toDomain() },
                hasMore = rows.size > safeLimit,
            )
        }
    }

    override fun observeCompletionSource(): Flow<CompletionSource> = combine(
        database.collectionDao().observeActive(),
        database.reportDao().observeCompletionItems(),
        database.reportDao().observeActiveSeries(),
    ) { collections, items, series ->
        val byCollection = items.groupBy { it.collectionId }
        CompletionSource(
            collections = collections.map { entity ->
                val rows = byCollection[entity.id].orEmpty()
                CompletionCollectionSource(
                    id = entity.id,
                    name = entity.name,
                    parentId = entity.parentId,
                    items = rows.map { it.toStatus() },
                    targetMissingItemIds = rows
                        .filter { it.targetMissing != 0 }
                        .map { it.id }
                        .toSet(),
                    seriesIds = rows.mapNotNull { it.seriesId }.toSet(),
                )
            },
            series = series.map { CompletionSeries(it.id, it.name, it.manufacturerName) },
        )
    }

    private fun CompletionItemRow.toStatus(): CollectionItemStatus = CollectionItemStatus(
        itemId = id,
        collectionId = collectionId,
        variantId = variantId,
        modelId = modelId,
        label = label,
        expected = expected,
        nonCollectible = nonCollectible != 0,
        ownedExemplars = owned,
        photoPath = photoPath,
    )

    private fun ReportPopulationRow.toDomain(): ReportExemplar = ReportExemplar(
        exemplarId = exemplarId,
        internalCode = internalCode,
        modelId = modelId,
        modelName = modelName,
        manufacturerId = manufacturerId,
        manufacturerName = manufacturerName,
        seriesId = seriesId,
        seriesName = seriesName,
        scale = scale,
        variantId = variantId,
        colorName = colorName,
        releaseYear = releaseYear,
        condition = condition,
        status = status,
        locationId = locationId,
        locationName = locationName,
        primaryPhotoPath = primaryPhotoPath,
        acquisitionDate = acquisitionDate,
        acquisitionPriceCents = acquisitionPriceCents,
        acquisitionShippingCents = acquisitionShippingCents,
        acquisitionDiscountCents = acquisitionDiscountCents,
        valuationValueCents = valuationValueCents,
        valuationDate = valuationDate,
        valuationSource = valuationSource,
        offerAvailability = offerAvailability,
        offerAskingPriceCents = offerAskingPriceCents,
        activeNegotiationType = activeNegotiationType,
        activeNegotiationStatus = activeNegotiationStatus,
    )
}
