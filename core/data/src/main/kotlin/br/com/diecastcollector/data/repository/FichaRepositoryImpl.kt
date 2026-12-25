package br.com.diecastcollector.data.repository

import br.com.diecastcollector.data.db.AppDatabase
import br.com.diecastcollector.data.db.dao.FichaLocationRow
import br.com.diecastcollector.data.db.dao.FichaPhotoRow
import br.com.diecastcollector.data.db.dao.FichaRow
import br.com.diecastcollector.domain.model.Condition
import br.com.diecastcollector.domain.model.ExemplarFicha
import br.com.diecastcollector.domain.model.ExemplarStatus
import br.com.diecastcollector.domain.model.FichaPhoto
import br.com.diecastcollector.domain.model.IsoDate
import br.com.diecastcollector.domain.model.MoneyCents
import br.com.diecastcollector.domain.model.PackagingCondition
import br.com.diecastcollector.domain.model.PhotoAngle
import br.com.diecastcollector.domain.repository.FichaRepository
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Leitura da ficha do exemplar (spec 037, R-001, T007).
 *
 * Somente leitura: duas consultas (exemplar e fotos) mais a lista de localizações para o
 * caminho atual. Devolve `null` quando o exemplar não existe.
 */
@Singleton
public class FichaRepositoryImpl @Inject constructor(
    private val database: AppDatabase,
) : FichaRepository {

    override suspend fun load(exemplarId: String): ExemplarFicha? {
        val dao = database.fichaDao()
        val row = dao.loadExemplar(exemplarId) ?: return null
        val photos = dao.loadPhotos(exemplarId).mapNotNull { it.toDomain() }
        val locations = dao.loadLocations()
        return row.toDomain(
            photos = photos,
            locationPath = buildLocationPath(locations, row.locationId, row.locationName),
        )
    }

    private fun FichaPhotoRow.toDomain(): FichaPhoto? {
        if (path.isBlank()) return null
        return FichaPhoto(
            photoId = photoId,
            angle = runCatching { PhotoAngle.valueOf(angle) }.getOrDefault(PhotoAngle.DETAIL),
            path = path,
            isPrimary = isPrimary,
            width = width,
            height = height,
        )
    }

    private fun FichaRow.toDomain(
        photos: List<FichaPhoto>,
        locationPath: String?,
    ): ExemplarFicha = ExemplarFicha(
        exemplarId = exemplarId,
        internalCode = internalCode,
        status = runCatching { ExemplarStatus.valueOf(status) }.getOrDefault(ExemplarStatus.OWNED),
        condition = runCatching { Condition.valueOf(condition) }.getOrDefault(Condition.LOOSE),
        packagingCondition = packagingCondition?.let {
            runCatching { PackagingCondition.valueOf(it) }.getOrNull()
        },
        notes = notes,
        manufacturerName = manufacturerName,
        modelName = modelName,
        variantName = variantName,
        releaseYear = releaseYear,
        seriesName = seriesName,
        seriesNumber = seriesNumber,
        collectionNumber = collectionNumber,
        locationPath = locationPath,
        acquisitionDate = acquisitionDate?.let { IsoDate.parseIsoOrNull(it) },
        purchaseTotal = purchaseTotalCents(),
        estimatedValue = valuationValueCents?.let { cents -> money(cents) },
        estimatedDate = valuationDate?.let { IsoDate.parseIsoOrNull(it) },
        estimatedSource = valuationSource?.takeIf { it.isNotBlank() },
        photos = photos,
        negotiationOpen = negotiationOpen,
    )

    /** Mesma regra de `Acquisition.totalCost()`: preço + frete − desconto, piso zero. */
    private fun FichaRow.purchaseTotalCents(): MoneyCents? {
        val price = acquisitionPriceCents ?: return null
        val gross = price + (acquisitionShippingCents ?: 0L)
        val net = gross - (acquisitionDiscountCents ?: 0L)
        return if (net >= 0L) money(net) else MoneyCents.ZERO
    }

    private fun money(cents: Long): MoneyCents =
        MoneyCents(cents.coerceIn(0L, MoneyCents.MAX_CENTS))

    /**
     * Caminho da localização atual do nó até a raiz, ex.: «Estante › Prateleira 2».
     * Protege contra ciclo; cai no nome simples se a cadeia não existir.
     */
    private fun buildLocationPath(
        locations: List<FichaLocationRow>,
        locationId: String?,
        fallbackName: String?,
    ): String? {
        if (locationId == null) return null
        val byId = locations.associateBy { it.id }
        val names = mutableListOf<String>()
        val seen = mutableSetOf<String>()
        var current = byId[locationId]
        while (current != null && seen.add(current.id)) {
            names += current.name
            current = current.parentId?.let { byId[it] }
        }
        return names.takeIf { it.isNotEmpty() }?.asReversed()?.joinToString(" › ")
            ?: fallbackName?.takeIf { it.isNotBlank() }
    }
}
