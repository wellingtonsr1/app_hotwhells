package br.com.diecastcollector.data.importexport

import androidx.room.withTransaction
import br.com.diecastcollector.data.db.AppDatabase
import br.com.diecastcollector.data.db.AuditLogWriter
import br.com.diecastcollector.data.db.PendingAuditEntry
import br.com.diecastcollector.data.db.entity.AcquisitionEntity
import br.com.diecastcollector.data.db.entity.BrandEntity
import br.com.diecastcollector.data.db.entity.CarModelEntity
import br.com.diecastcollector.data.db.entity.CollectionEntity
import br.com.diecastcollector.data.db.entity.CollectionItemEntity
import br.com.diecastcollector.data.db.entity.ColorEntity
import br.com.diecastcollector.data.db.entity.ExemplarEntity
import br.com.diecastcollector.data.db.entity.LocationEntity
import br.com.diecastcollector.data.db.entity.ManufacturerEntity
import br.com.diecastcollector.data.db.entity.RarityClassificationEntity
import br.com.diecastcollector.data.db.entity.RaritySourceEntity
import br.com.diecastcollector.data.db.entity.RarityTypeEntity
import br.com.diecastcollector.data.db.entity.RealVehicleEntity
import br.com.diecastcollector.data.db.entity.SeriesEntity
import br.com.diecastcollector.data.db.entity.VariantEntity
import br.com.diecastcollector.data.db.entity.VariantSecondaryColorEntity
import br.com.diecastcollector.domain.model.Condition
import br.com.diecastcollector.domain.model.PackagingCondition
import br.com.diecastcollector.domain.model.RarityStatus
import br.com.diecastcollector.domain.usecase.RarityRules
import br.com.diecastcollector.domain.usecase.CreateVariantUseCase
import java.util.Locale
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Resultado da aplicação de um CSV no banco (fase 7 do contrato). */
public data class ImportApplyResult(
    val importedExemplars: Int,
    val skippedDuplicates: Int,
    val invalidRows: Int,
    val createdManufacturers: Int,
    val createdModels: Int,
    val createdVariants: Int,
    val createdColors: Int,
    val createdSeries: Int = 0,
    val createdCollections: Int = 0,
    val createdBrands: Int = 0,
    val createdRealVehicles: Int = 0,
    val createdLocations: Int = 0,
    val createdAcquisitions: Int = 0,
)

/**
 * Aplicação transacional da importação (T610–T625, fase 7, FR-136–FR-139).
 *
 * Lê e valida de novo (nunca confia só na pré-visualização da tela) e grava, numa única
 * transação, tudo o que o contrato mapeia: fabricante, marca, veículo real, modelo, série,
 * cores, coleções, localização, variante, exemplar e aquisição. Linhas com problema ou
 * duplicata não são gravadas; repetir a importação não duplica exemplares porque o
 * `codigo_interno` existente é pulado (FR-138).
 *
 * A resolução das entidades auxiliares usa um índice em memória ([ImportCatalogIndex]),
 * alimentado por uma consulta por tabela — não por linha (NFR-603).
 */
@Singleton
public class CsvImportService @Inject constructor(
    private val database: AppDatabase,
    private val auditLogWriter: AuditLogWriter,
) {

    /** Pré-visualização com os códigos internos existentes e a estimativa de criações. */
    public suspend fun preview(text: String): ImportPreview = withContext(Dispatchers.IO) {
        val existing = database.exemplarDao().allInternalCodes().toSet()
        val preview = withRarityTypes(CsvImportPipeline.preview(text, existing))
        preview.copy(creationEstimate = estimate(preview))
    }

    public suspend fun apply(
        text: String,
        now: Long = System.currentTimeMillis(),
    ): ImportApplyResult = withContext(Dispatchers.IO) {
        val existing = database.exemplarDao().allInternalCodes().toSet()
        val preview = withRarityTypes(CsvImportPipeline.preview(text, existing))
        val counters = ImportCounters()
        val rarityTypes = database.rarityDao().allTypes()

        database.withTransaction {
            val catalog = ImportCatalogIndex.load(database)
            for (row in preview.rows) {
                if (row.isInvalid) {
                    counters.invalid++
                    if (row.duplicate) {
                        counters.skippedDuplicates++
                        // Duplicata só pelo código: o exemplar já existe, mas a raridade da
                        // linha ainda vale (contrato §2.1, item 8). Nada mais é gravado.
                        if (row.problems.all { it.code == ImportErrorCode.DUPLICATE }) {
                            applyRaritiesToExisting(row, now, rarityTypes)
                        }
                    }
                    continue
                }
                if (applyRow(row, catalog, counters, now, rarityTypes)) {
                    counters.imported++
                } else {
                    counters.skippedDuplicates++
                }
            }
        }

        ImportApplyResult(
            importedExemplars = counters.imported,
            skippedDuplicates = counters.skippedDuplicates,
            invalidRows = counters.invalid,
            createdManufacturers = counters.manufacturers,
            createdModels = counters.models,
            createdVariants = counters.variants,
            createdColors = counters.colors,
            createdSeries = counters.series,
            createdCollections = counters.collections,
            createdBrands = counters.brands,
            createdRealVehicles = counters.realVehicles,
            createdLocations = counters.locations,
            createdAcquisitions = counters.acquisitions,
        )
    }

    /**
     * Simula a resolução da mesma forma que [apply], sem gravar nada (FR-624).
     *
     * Como o índice devolve o id real de quem já existe, o fingerprint calculado é
     * comparável ao do banco: só conta variante quando o conjunto realmente seria novo.
     */
    private suspend fun estimate(preview: ImportPreview): ImportCreationEstimate {
        val catalog = ImportCatalogIndex.load(database)
        val knownFingerprints = database.variantDao().allActiveFingerprints().toMutableSet()
        var sequence = 0
        fun synthetic(): String = "preview-${++sequence}"

        var manufacturers = 0
        var models = 0
        var variants = 0
        var colors = 0
        var series = 0
        var collections = 0
        var brands = 0
        var realVehicles = 0
        var locations = 0

        suspend fun colorId(raw: String?): String? = raw.nullable()?.let { name ->
            catalog.colorId(name) {
                colors++
                synthetic()
            }
        }

        for (row in preview.rows) {
            if (row.isInvalid) continue
            val values = row.values
            val manufacturerId = catalog.manufacturerId(values["fabricante"].orEmpty().trim()) {
                manufacturers++
                synthetic()
            }

            values["marca"].nullable()?.let { name ->
                catalog.brandId(manufacturerId, name) {
                    brands++
                    synthetic()
                }
            }

            values["veiculo_real"].nullable()?.let { raw ->
                val parts = raw.split(WHITESPACE)
                catalog.realVehicleId(
                    make = parts.first(),
                    model = parts.drop(1).joinToString(" ").ifEmpty { parts.first() },
                    year = ImportValueParsers.toYear(values["ano_veiculo_real"]),
                ) {
                    realVehicles++
                    synthetic()
                }
            }

            val modelId = catalog.modelId(
                manufacturerId = manufacturerId,
                name = values["modelo"].orEmpty().trim(),
                scale = values["escala"].nullable() ?: "1:64",
            ) {
                models++
                synthetic()
            }

            val seriesId = values["serie"].nullable()?.let { name ->
                catalog.seriesId(manufacturerId, name) {
                    series++
                    synthetic()
                }
            }

            val primaryColorId = colorId(values["cor_principal"])
            val secondaryColorIds = ImportValueParsers
                .splitSecondaryColors(values["cores_secundarias"])
                .mapNotNull { colorId(it) }

            val fingerprint = fingerprintOf(values, modelId, seriesId, primaryColorId, secondaryColorIds)
            if (knownFingerprints.add(fingerprint)) variants++

            var collectionParent: String? = null
            for (name in ImportValueParsers.splitHierarchy(values["colecao"].nullable())) {
                if (name.isEmpty()) continue
                val parent = collectionParent
                collectionParent = catalog.collectionId(parent, manufacturerId, name) {
                    collections++
                    synthetic()
                }
            }

            var locationParent: String? = null
            for (name in ImportValueParsers.splitHierarchy(values["localizacao"].nullable())) {
                if (name.isEmpty()) continue
                val parent = locationParent
                locationParent = catalog.locationId(parent, name) {
                    locations++
                    synthetic()
                }
            }
        }

        return ImportCreationEstimate(
            manufacturers = manufacturers,
            models = models,
            variants = variants,
            colors = colors,
            series = series,
            collections = collections,
            brands = brands,
            realVehicles = realVehicles,
            locations = locations,
        )
    }

    private suspend fun applyRow(
        row: ImportRowResult,
        catalog: ImportCatalogIndex,
        counters: ImportCounters,
        now: Long,
        rarityTypes: List<RarityTypeEntity>,
    ): Boolean {
        val values = row.values
        val audits = ArrayList<PendingAuditEntry>()

        val manufacturerName = values["fabricante"].orEmpty().trim()
        val manufacturerId = catalog.manufacturerId(manufacturerName) {
            val entity = ManufacturerEntity(
                id = newId(),
                name = manufacturerName,
                country = null,
                archivedAt = null,
                createdAt = now,
                updatedAt = now,
            )
            database.manufacturerDao().insert(entity)
            counters.manufacturers++
            entity.id
        }

        val brandId = values["marca"].nullable()?.let { name ->
            catalog.brandId(manufacturerId, name) {
                val entity = BrandEntity(
                    id = newId(),
                    manufacturerId = manufacturerId,
                    name = name,
                    archivedAt = null,
                )
                database.brandDao().insert(entity)
                counters.brands++
                entity.id
            }
        }

        val realVehicleRaw = values["veiculo_real"].nullable()
        val realVehicleId = realVehicleRaw?.let { raw ->
            val parts = raw.split(WHITESPACE)
            val make = parts.first()
            val model = parts.drop(1).joinToString(" ").ifEmpty { parts.first() }
            val year = ImportValueParsers.toYear(values["ano_veiculo_real"])
            catalog.realVehicleId(make, model, year) {
                val entity = RealVehicleEntity(
                    id = newId(),
                    make = make,
                    model = model,
                    year = year,
                    country = null,
                )
                database.realVehicleDao().insert(entity)
                counters.realVehicles++
                entity.id
            }
        }

        val modelName = values["modelo"].orEmpty().trim()
        val scale = values["escala"].nullable() ?: "1:64"
        val bodyType = values["tipo_carroceria"].nullable()
        val material = values["material"].nullable()
        val modelId = catalog.modelId(manufacturerId, modelName, scale) {
            val entity = CarModelEntity(
                id = newId(),
                manufacturerId = manufacturerId,
                name = modelName,
                scale = scale,
                brandId = brandId,
                realVehicleId = realVehicleId,
                bodyType = bodyType,
                material = material,
                countryOfManufacture = null,
                notes = null,
                archivedAt = null,
                createdAt = now,
                updatedAt = now,
            )
            database.carModelDao().insert(entity)
            catalog.putModel(entity)
            counters.models++
            entity.id
        }
        catalog.model(modelId)?.let { stored ->
            val merged = mergeModel(stored, brandId, realVehicleId, bodyType, material, now, audits)
            if (merged != null) {
                database.carModelDao().update(merged)
                catalog.putModel(merged)
            }
        }

        val seriesId = values["serie"].nullable()?.let { name ->
            catalog.seriesId(manufacturerId, name) {
                val entity = SeriesEntity(
                    id = newId(),
                    manufacturerId = manufacturerId,
                    name = name,
                    parentId = null,
                    kind = null,
                    year = null,
                    archivedAt = null,
                    createdAt = now,
                    updatedAt = now,
                )
                database.seriesDao().insert(entity)
                counters.series++
                entity.id
            }
        }

        suspend fun colorId(raw: String?): String? = raw.nullable()?.let { name ->
            catalog.colorId(name) {
                val entity = ColorEntity(id = newId(), name = name, hex = null)
                database.colorDao().insert(entity)
                counters.colors++
                entity.id
            }
        }

        val primaryColorId = colorId(values["cor_principal"])
        val secondaryColorIds = ImportValueParsers
            .splitSecondaryColors(values["cores_secundarias"])
            .mapNotNull { colorId(it) }

        val releaseYear = values["ano_lancamento"].nullable()?.toIntOrNull()
        val manufacturerCode = values["codigo_fabricante"].nullable()
        val collectionNumber = values["numero_colecao"].nullable()
        val packaging = packagingName(values["condicao_embalagem"])
        val fingerprint = fingerprintOf(
            values = values,
            modelId = modelId,
            seriesId = seriesId,
            primaryColorId = primaryColorId,
            secondaryColorIds = secondaryColorIds,
        )

        var variant = database.variantDao().findActiveByFingerprint(fingerprint)
        if (variant == null) {
            val entity = VariantEntity(
                id = newId(),
                modelId = modelId,
                fingerprint = fingerprint,
                seriesId = seriesId,
                primaryColorId = primaryColorId,
                wheelsType = values["rodas"].nullable(),
                baseType = values["base"].nullable(),
                decoration = values["decoracao"].nullable(),
                releaseYear = releaseYear,
                collectionNumber = collectionNumber,
                seriesNumber = null,
                edition = null,
                manufacturerCode = manufacturerCode,
                packagingType = packaging,
                archivedAt = null,
                createdAt = now,
                updatedAt = now,
            )
            database.variantDao().insert(entity)
            counters.variants++
            variant = entity
        } else {
            mergeVariant(variant, collectionNumber, packaging, now, audits)?.let { merged ->
                database.variantDao().update(merged)
                variant = merged
            }
        }

        val existingSecondary = database.variantSecondaryColorDao()
            .findColorIds(variant.id)
            .toSet()
        val missingSecondary = secondaryColorIds.filter { it !in existingSecondary }
        if (missingSecondary.isNotEmpty()) {
            database.variantSecondaryColorDao().insertAll(
                missingSecondary.map { VariantSecondaryColorEntity(variant.id, it) },
            )
        }

        // Spec 021: classificação de escopo variante, idempotente por (tipo, variante).
        applyRarities(row, variant.id, now, audits, rarityTypes)

        val locationPath = ImportValueParsers
            .splitHierarchy(values["localizacao"].nullable())
            .filter { it.isNotEmpty() }
        var locationParent: String? = null
        locationPath.forEachIndexed { depth, name ->
            val parent = locationParent
            locationParent = catalog.locationId(parent, name) {
                val entity = LocationEntity(
                    id = newId(),
                    type = locationType(depth + 1),
                    name = name,
                    parentId = parent,
                    archivedAt = null,
                    createdAt = now,
                    updatedAt = now,
                )
                database.locationDao().insert(entity)
                counters.locations++
                entity.id
            }
        }
        val locationId = locationParent

        val internalCode = values["codigo_interno"].nullable()
            ?: "IMP-${UUID.randomUUID().toString().take(8).uppercase(Locale.ROOT)}"
        if (database.exemplarDao().findByInternalCode(internalCode) != null) {
            return false
        }

        val exemplarId = newId()
        val condition = conditionName(values["condicao"])
        val packagingCondition = packagingName(values["condicao_embalagem"])
        database.exemplarDao().insert(
            ExemplarEntity(
                id = exemplarId,
                variantId = variant.id,
                internalCode = internalCode,
                condition = condition,
                packagingCondition = packagingCondition,
                locationId = locationId,
                status = "OWNED",
                notes = values["observacoes"].nullable(),
                rowVersion = 0,
                createdAt = now,
                updatedAt = now,
            ),
        )
        audits += PendingAuditEntry(
            entityType = "exemplar",
            entityId = exemplarId,
            field = "created",
            oldValue = null,
            newValue = internalCode,
            source = SOURCE_IMPORT,
        )
        audits += PendingAuditEntry(
            entityType = "exemplar",
            entityId = exemplarId,
            field = "variant_id",
            oldValue = null,
            newValue = variant.id,
            source = SOURCE_IMPORT,
        )
        audits += PendingAuditEntry(
            entityType = "exemplar",
            entityId = exemplarId,
            field = "condition",
            oldValue = null,
            newValue = condition,
            source = SOURCE_IMPORT,
        )
        if (locationId != null) {
            audits += PendingAuditEntry(
                entityType = "exemplar",
                entityId = exemplarId,
                field = "location_id",
                oldValue = null,
                newValue = locationId,
                source = SOURCE_IMPORT,
            )
        }

        writeAcquisition(values, exemplarId, now, counters, audits)

        val collectionPath = ImportValueParsers
            .splitHierarchy(values["colecao"].nullable())
            .filter { it.isNotEmpty() }
        var collectionParent: String? = null
        collectionPath.forEach { name ->
            val parent = collectionParent
            collectionParent = catalog.collectionId(parent, manufacturerId, name) {
                val entity = CollectionEntity(
                    id = newId(),
                    name = name,
                    description = null,
                    parentId = parent,
                    manufacturerId = manufacturerId,
                    archivedAt = null,
                    createdAt = now,
                    updatedAt = now,
                )
                database.collectionDao().insert(entity)
                counters.collections++
                entity.id
            }
        }
        collectionParent?.let { collectionId ->
            if (database.collectionItemDao().findByVariant(collectionId, variant.id) == null) {
                val itemId = newId()
                database.collectionItemDao().insert(
                    CollectionItemEntity(
                        id = itemId,
                        collectionId = collectionId,
                        variantId = variant.id,
                        modelId = null,
                        expected = 1,
                        nonCollectible = 0,
                        notes = null,
                    ),
                )
                audits += PendingAuditEntry(
                    entityType = "collection_item",
                    entityId = itemId,
                    field = "added",
                    oldValue = null,
                    newValue = variant.id,
                    source = SOURCE_IMPORT,
                )
            }
        }

        auditLogWriter.recordAll(audits)
        return true
    }


    /**
     * Aplica só a raridade de uma linha duplicada, na variante do exemplar já existente.
     *
     * Sem isso, reimportar o CSV nunca subiria a situação de uma classificação, porque a
     * linha inteira é pulada pela duplicata do `codigo_interno`.
     */
    private suspend fun applyRaritiesToExisting(
        row: ImportRowResult,
        now: Long,
        rarityTypes: List<RarityTypeEntity>,
    ) {
        val code = row.values["codigo_interno"]?.trim().orEmpty()
        if (code.isEmpty()) return
        val exemplar = database.exemplarDao().findByInternalCode(code) ?: return
        val audits = ArrayList<PendingAuditEntry>()
        applyRarities(row, exemplar.variantId, now, audits, rarityTypes)
        auditLogWriter.recordAll(audits)
    }

    /**
     * Acrescenta os erros de raridade que dependem do catálogo: tipo inexistente, tipo
     * desativado e tipo de escopo exemplar (Error Car continua manual na ficha).
     */
    private suspend fun withRarityTypes(preview: ImportPreview): ImportPreview {
        val types = database.rarityDao().allTypes()
        val rows = preview.rows.map { row ->
            row.copy(problems = row.problems + rarityTypeProblems(row, types))
        }
        return preview.copy(
            rows = rows,
            validRows = rows.count { it.isValid },
            invalidRows = rows.count { it.isInvalid },
            duplicateRows = rows.count { it.duplicate },
        )
    }

    private fun rarityTypeProblems(
        row: ImportRowResult,
        types: List<RarityTypeEntity>,
    ): List<ImportProblem> {
        val tokens = RarityImportFormat.typeTokens(row.values[RarityImportFormat.COLUMN_TYPES])
        return tokens.mapNotNull { token ->
            val normalized = RarityImportFormat.normalize(token)
            val type = types.firstOrNull { RarityImportFormat.normalize(it.code) == normalized }
                ?: types.firstOrNull { RarityImportFormat.normalize(it.name) == normalized }
            when {
                type == null -> ImportProblem(
                    row.line,
                    RarityImportFormat.COLUMN_TYPES,
                    ImportErrorCode.RARITY_TYPE_UNKNOWN,
                    "Tipo de raridade desconhecido",
                    token,
                )
                !type.isActive -> ImportProblem(
                    row.line,
                    RarityImportFormat.COLUMN_TYPES,
                    ImportErrorCode.RARITY_TYPE_INACTIVE,
                    "Tipo de raridade desativado; reative antes de importar.",
                    token,
                )
                type.targetScope != "VARIANT" -> ImportProblem(
                    row.line,
                    RarityImportFormat.COLUMN_TYPES,
                    ImportErrorCode.RARITY_TYPE_EXEMPLAR_ONLY,
                    "Este tipo é registrado na ficha do exemplar, não por CSV.",
                    token,
                )
                else -> null
            }
        }
    }

    /**
     * Grava as classificações da linha (contrato §2.1, itens 5–9).
     *
     * `confirmada` só chega ao banco com fonte elegível — a validação já recusou a linha de
     * outro modo. Reimportar não duplica: a chave é (tipo, variante) e a situação só sobe.
     */
    private suspend fun applyRarities(
        row: ImportRowResult,
        variantId: String,
        now: Long,
        audits: MutableList<PendingAuditEntry>,
        rarityTypes: List<RarityTypeEntity>,
    ) {
        val values = row.values
        val tokens = RarityImportFormat.typeTokens(values[RarityImportFormat.COLUMN_TYPES])
        if (tokens.isEmpty()) return

        val source = RarityImportFormat.source(values[RarityImportFormat.COLUMN_SOURCE])
        // A validação já garantiu fonte elegível para «confirmada» e fonte para «contestada»,
        // então a situação pedida é gravada como veio.
        val status = RarityImportFormat.status(values[RarityImportFormat.COLUMN_STATUS])
        val dao = database.rarityDao()

        tokens.forEach { token ->
            val normalized = RarityImportFormat.normalize(token)
            val type = rarityTypes.firstOrNull {
                RarityImportFormat.normalize(it.code) == normalized
            } ?: rarityTypes.firstOrNull {
                RarityImportFormat.normalize(it.name) == normalized
            } ?: return@forEach

            val existing = dao.findVariantClassification(variantId, type.id)
            if (existing == null) {
                val id = newId()
                dao.insertClassification(
                    RarityClassificationEntity(
                        id = id,
                        rarityTypeId = type.id,
                        variantId = variantId,
                        exemplarId = null,
                        status = status.name,
                        createdAt = now,
                        updatedAt = now,
                    ),
                )
                source?.let { draft ->
                    dao.insertSource(
                        RaritySourceEntity(
                            id = newId(),
                            classificationId = id,
                            category = draft.category.name,
                            title = draft.title,
                            reference = draft.reference,
                            consultedAt = null,
                            notes = null,
                            createdAt = now,
                        ),
                    )
                }
                audits += PendingAuditEntry(
                    entityType = "rarity_classification",
                    entityId = id,
                    field = "created",
                    oldValue = null,
                    newValue = type.name,
                    source = "import",
                )
            } else {
                val current = runCatching { RarityStatus.valueOf(existing.status) }
                    .getOrDefault(RarityStatus.PENDING)
                if (RarityRules.compareStrength(status, current) > 0) {
                    dao.updateClassification(existing.copy(status = status.name, updatedAt = now))
                    audits += PendingAuditEntry(
                        entityType = "rarity_classification",
                        entityId = existing.id,
                        field = "status",
                        oldValue = current.name,
                        newValue = status.name,
                        source = "import",
                    )
                }
                if (source != null && dao.sourcesOf(existing.id).none { it.title == source.title }) {
                    dao.insertSource(
                        RaritySourceEntity(
                            id = newId(),
                            classificationId = existing.id,
                            category = source.category.name,
                            title = source.title,
                            reference = source.reference,
                            consultedAt = null,
                            notes = null,
                            createdAt = now,
                        ),
                    )
                }
            }
        }
    }

    private suspend fun writeAcquisition(
        values: Map<String, String>,
        exemplarId: String,
        now: Long,
        counters: ImportCounters,
        audits: MutableList<PendingAuditEntry>,
    ) {
        val date = values["data_aquisicao"].nullable()
            ?.let { ImportValueParsers.parseDate(it) }
            ?.toString()
            ?: return
        val price = ImportValueParsers.toCents(values["preco"].orEmpty())
        val shipping = ImportValueParsers.toCents(values["frete"].orEmpty())
        val discount = ImportValueParsers.toCents(values["desconto"].orEmpty())

        database.acquisitionDao().insert(
            AcquisitionEntity(
                id = newId(),
                exemplarId = exemplarId,
                date = date,
                priceCents = price,
                shippingCents = shipping,
                discountCents = discount,
                currency = values["moeda"].nullable()?.uppercase(Locale.ROOT) ?: "BRL",
                store = values["loja"].nullable(),
                seller = values["vendedor"].nullable(),
                method = null,
                notes = null,
                createdAt = now,
                updatedAt = now,
            ),
        )
        counters.acquisitions++
        if (price != null) {
            audits += PendingAuditEntry(
                entityType = "acquisition",
                entityId = exemplarId,
                field = "price_cents",
                oldValue = null,
                newValue = price.toString(),
                source = SOURCE_IMPORT,
            )
        }
    }

    /**
     * Completa o modelo sem apagar curadoria: marca e veículo real divergentes vêm do
     * arquivo e são registrados; carroceria e material só preenchem o que está nulo.
     */
    private fun mergeModel(
        existing: CarModelEntity,
        brandId: String?,
        realVehicleId: String?,
        bodyType: String?,
        material: String?,
        now: Long,
        audits: MutableList<PendingAuditEntry>,
    ): CarModelEntity? {
        var updated = existing
        // Marca e veículo real identificam o modelo: só preenchem o vazio. Divergência é
        // preservada e registrada — importação nunca sobrescreve curadoria (FR-617/FR-621).
        if (brandId != null && existing.brandId == null) {
            audits += divergence("car_model", existing.id, "brand_id", null, brandId)
            updated = updated.copy(brandId = brandId)
        } else if (brandId != null && brandId != existing.brandId) {
            audits += divergence("car_model", existing.id, "brand_id", existing.brandId, brandId)
        }
        if (realVehicleId != null && existing.realVehicleId == null) {
            audits += divergence(
                "car_model",
                existing.id,
                "real_vehicle_id",
                null,
                realVehicleId,
            )
            updated = updated.copy(realVehicleId = realVehicleId)
        } else if (realVehicleId != null && realVehicleId != existing.realVehicleId) {
            audits += divergence(
                "car_model",
                existing.id,
                "real_vehicle_id",
                existing.realVehicleId,
                realVehicleId,
            )
        }
        if (bodyType != null && existing.bodyType == null) {
            audits += divergence("car_model", existing.id, "body_type", null, bodyType)
            updated = updated.copy(bodyType = bodyType)
        }
        if (material != null && existing.material == null) {
            audits += divergence("car_model", existing.id, "material", null, material)
            updated = updated.copy(material = material)
        }
        return if (updated != existing) updated.copy(updatedAt = now) else null
    }

    /** Número de coleção e embalagem fazem parte do exemplar, não do fingerprint. */
    private fun mergeVariant(
        existing: VariantEntity,
        collectionNumber: String?,
        packaging: String?,
        now: Long,
        audits: MutableList<PendingAuditEntry>,
    ): VariantEntity? {
        var updated = existing
        if (collectionNumber != null && existing.collectionNumber == null) {
            audits += divergence("variant", existing.id, "collection_number", null, collectionNumber)
            updated = updated.copy(collectionNumber = collectionNumber)
        } else if (collectionNumber != null && collectionNumber != existing.collectionNumber) {
            audits += divergence(
                "variant",
                existing.id,
                "collection_number",
                existing.collectionNumber,
                collectionNumber,
            )
        }
        if (packaging != null && existing.packagingType == null) {
            audits += divergence("variant", existing.id, "packaging_type", null, packaging)
            updated = updated.copy(packagingType = packaging)
        } else if (packaging != null && packaging != existing.packagingType) {
            audits += divergence(
                "variant",
                existing.id,
                "packaging_type",
                existing.packagingType,
                packaging,
            )
        }
        return if (updated != existing) updated.copy(updatedAt = now) else null
    }

    private fun divergence(
        entityType: String,
        entityId: String,
        field: String,
        oldValue: String?,
        newValue: String?,
    ): PendingAuditEntry = PendingAuditEntry(
        entityType = entityType,
        entityId = entityId,
        field = field,
        oldValue = oldValue,
        newValue = newValue,
        source = SOURCE_IMPORT,
    )

    private fun fingerprintOf(
        values: Map<String, String>,
        modelId: String,
        seriesId: String?,
        primaryColorId: String?,
        secondaryColorIds: List<String>,
    ): String = CreateVariantUseCase.calculateFingerprint(
        modelId = modelId,
        seriesId = seriesId,
        primaryColorId = primaryColorId,
        secondaryColorIds = secondaryColorIds,
        wheelsType = values["rodas"].nullable(),
        baseType = values["base"].nullable(),
        decoration = values["decoracao"].nullable(),
        releaseYear = values["ano_lancamento"].nullable()?.toIntOrNull(),
        edition = null,
        manufacturerCode = values["codigo_fabricante"].nullable(),
    )

    /** Profundidade 1 = armário, 2 = estante, 3 = caixa; do 4º nível em diante, compartimento. */
    private fun locationType(depth: Int): String = when (depth) {
        1 -> "CABINET"
        2 -> "SHELF"
        3 -> "CRATE"
        else -> "COMPARTMENT"
    }

    private fun String?.nullable(): String? = this?.trim()?.takeUnless { it.isEmpty() }

    private fun conditionName(raw: String?): String =
        when (raw.nullable()?.lowercase(Locale.ROOT)) {
            "lacrado", "sealed" -> Condition.SEALED.name
            "danificado", "damaged" -> Condition.DAMAGED.name
            "restaurado", "restored" -> Condition.RESTORED.name
            "incompleto", "incomplete" -> Condition.INCOMPLETE.name
            else -> Condition.LOOSE.name
        }

    private fun packagingName(raw: String?): String? =
        when (raw.nullable()?.lowercase(Locale.ROOT)) {
            "lacrada" -> PackagingCondition.SEALED.name
            "aberta" -> PackagingCondition.OPENED.name
            "danificada" -> PackagingCondition.DAMAGED.name
            "sem embalagem" -> PackagingCondition.NONE.name
            else -> null
        }

    private fun newId(): String = UUID.randomUUID().toString()

    private class ImportCounters {
        var imported = 0
        var skippedDuplicates = 0
        var invalid = 0
        var manufacturers = 0
        var models = 0
        var variants = 0
        var colors = 0
        var series = 0
        var collections = 0
        var brands = 0
        var realVehicles = 0
        var locations = 0
        var acquisitions = 0
    }

    private companion object {
        const val SOURCE_IMPORT = "import"
        val WHITESPACE = Regex("\\s+")
    }
}
