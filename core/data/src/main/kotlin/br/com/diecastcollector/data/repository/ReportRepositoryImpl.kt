package br.com.diecastcollector.data.repository

import br.com.diecastcollector.data.db.AppDatabase
import br.com.diecastcollector.data.db.dao.ReportPopulationRow
import br.com.diecastcollector.domain.model.ReportExemplar
import br.com.diecastcollector.domain.model.ReportLocation
import br.com.diecastcollector.domain.model.ReportPopulation
import br.com.diecastcollector.domain.repository.ReportRepository
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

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
