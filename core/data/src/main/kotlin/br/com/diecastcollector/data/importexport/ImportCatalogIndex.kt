package br.com.diecastcollector.data.importexport

import br.com.diecastcollector.data.db.AppDatabase
import br.com.diecastcollector.data.db.entity.CarModelEntity
import java.util.Locale

/**
 * Índice em memória do catálogo para a importação (FR-609–FR-627).
 *
 * O arquivo pode ter 10.000 linhas e cada linha referencia até sete entidades auxiliares.
 * Resolver cada referência com uma consulta seria N+1; por isso o índice nasce de **uma
 * consulta por tabela** e passa a conter o que o próprio lote criar. Nada é persistido aqui:
 * o índice vive durante `preview` ou `apply` e é descartado em seguida.
 *
 * A chave compara o nome aparado e sem diferenciar caixa. Acento continua significante: o
 * catálogo distingue "Série" de "Serie", e essa decisão é do usuário (D-12).
 *
 * Homônima **arquivada** não entra no snapshot, portanto não é reutilizada nem reativada; a
 * importação cria uma nova entidade ativa (Art. I.7).
 */
internal class ImportCatalogIndex {

    private val manufacturers: MutableMap<String, String> = LinkedHashMap()
    private val brands: MutableMap<String, String> = LinkedHashMap()
    private val realVehicles: MutableMap<String, String> = LinkedHashMap()
    private val models: MutableMap<String, String> = LinkedHashMap()
    private val modelEntities: MutableMap<String, CarModelEntity> = LinkedHashMap()
    private val series: MutableMap<String, String> = LinkedHashMap()
    private val collections: MutableMap<String, String> = LinkedHashMap()
    private val locations: MutableMap<String, String> = LinkedHashMap()
    private val colors: MutableMap<String, String> = LinkedHashMap()

    suspend fun manufacturerId(name: String, create: suspend () -> String): String =
        manufacturers.reuse(normalize(name), create)

    suspend fun brandId(manufacturerId: String, name: String, create: suspend () -> String): String =
        brands.reuse("$manufacturerId|${normalize(name)}", create)

    suspend fun realVehicleId(
        make: String,
        model: String,
        year: Int?,
        create: suspend () -> String,
    ): String = realVehicles.reuse(
        "${normalize(make)}|${normalize(model)}|${year ?: ""}",
        create,
    )

    suspend fun modelId(
        manufacturerId: String,
        name: String,
        scale: String,
        create: suspend () -> String,
    ): String = models.reuse(
        "$manufacturerId|${normalize(name)}|${normalize(scale)}",
        create,
    )

    suspend fun seriesId(manufacturerId: String, name: String, create: suspend () -> String): String =
        series.reuse("$manufacturerId|${normalize(name)}", create)

    suspend fun collectionId(
        parentId: String?,
        manufacturerId: String?,
        name: String,
        create: suspend () -> String,
    ): String = collections.reuse(
        "${parentId.orEmpty()}|${manufacturerId.orEmpty()}|${normalize(name)}",
        create,
    )

    suspend fun locationId(parentId: String?, name: String, create: suspend () -> String): String =
        locations.reuse("${parentId.orEmpty()}|${normalize(name)}", create)

    suspend fun colorId(name: String, create: suspend () -> String): String =
        colors.reuse(normalize(name), create)

    /** Modelo já carregado/criado, para completar campos sem uma consulta por linha. */
    fun model(id: String): CarModelEntity? = modelEntities[id]

    /** Registra um modelo criado ou atualizado no lote, mantendo o índice coerente. */
    fun putModel(entity: CarModelEntity) {
        modelEntities[entity.id] = entity
    }

    private suspend fun MutableMap<String, String>.reuse(key: String, create: suspend () -> String): String =
        this[key] ?: create().also { this[key] = it }

    private fun normalize(value: String): String = value.trim().lowercase(Locale.ROOT)

    internal companion object {

        suspend fun load(database: AppDatabase): ImportCatalogIndex {
            val index = ImportCatalogIndex()
            database.manufacturerDao().allActive().forEach { entity ->
                index.manufacturers.putIfAbsent(index.normalize(entity.name), entity.id)
            }
            database.brandDao().allActive().forEach { entity ->
                index.brands.putIfAbsent(
                    "${entity.manufacturerId}|${index.normalize(entity.name)}",
                    entity.id,
                )
            }
            database.realVehicleDao().all().forEach { entity ->
                index.realVehicles.putIfAbsent(
                    "${index.normalize(entity.make)}|${index.normalize(entity.model)}|" +
                        "${entity.year ?: ""}",
                    entity.id,
                )
            }
            database.carModelDao().allActive().forEach { entity ->
                index.models.putIfAbsent(
                    "${entity.manufacturerId}|${index.normalize(entity.name)}|" +
                        index.normalize(entity.scale),
                    entity.id,
                )
                index.modelEntities[entity.id] = entity
            }
            database.seriesDao().allActiveRoots().forEach { entity ->
                index.series.putIfAbsent(
                    "${entity.manufacturerId}|${index.normalize(entity.name)}",
                    entity.id,
                )
            }
            database.collectionDao().allActive().forEach { entity ->
                index.collections.putIfAbsent(
                    "${entity.parentId.orEmpty()}|${entity.manufacturerId.orEmpty()}|" +
                        index.normalize(entity.name),
                    entity.id,
                )
            }
            database.locationDao().allActive().forEach { entity ->
                index.locations.putIfAbsent(
                    "${entity.parentId.orEmpty()}|${index.normalize(entity.name)}",
                    entity.id,
                )
            }
            database.colorDao().all().forEach { entity ->
                index.colors.putIfAbsent(index.normalize(entity.name), entity.id)
            }
            return index
        }
    }
}
