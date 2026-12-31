package br.com.diecastcollector.data.receipt

import android.content.Context
import androidx.room.Room
import br.com.diecastcollector.data.db.AppDatabase
import br.com.diecastcollector.data.db.AuditLogWriter
import br.com.diecastcollector.data.db.TransactionRunner
import br.com.diecastcollector.data.db.entity.CarModelEntity
import br.com.diecastcollector.data.db.entity.ExemplarEntity
import br.com.diecastcollector.data.db.entity.ManufacturerEntity
import br.com.diecastcollector.data.db.entity.NegotiationEntity
import br.com.diecastcollector.data.db.entity.PhotoEntity
import br.com.diecastcollector.data.db.entity.ValuationEntity
import br.com.diecastcollector.data.db.entity.VariantEntity
import br.com.diecastcollector.data.repository.NegotiationRepositoryImpl
import br.com.diecastcollector.data.storage.ReceiptFileStore
import br.com.diecastcollector.data.storage.ReceiptTempCleaner
import br.com.diecastcollector.domain.model.Condition
import java.io.File
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset

/** Fixture comum dos testes de comprovante (SPEC 040). */
internal class ReceiptFixture(
    private val context: Context,
    val clock: Clock = Clock.fixed(Instant.parse("2026-05-01T12:00:00Z"), ZoneOffset.UTC),
    private val databaseName: String? = null,
) {
    val database: AppDatabase = if (databaseName == null) {
        Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .addCallback(AppDatabase.CALLBACK)
            .allowMainThreadQueries()
            .build()
    } else {
        context.deleteDatabase(databaseName)
        Room.databaseBuilder(context, AppDatabase::class.java, databaseName)
            .addCallback(AppDatabase.CALLBACK)
            .allowMainThreadQueries()
            .build()
    }
    val runner: TransactionRunner = TransactionRunner(database)
    val fileStore: ReceiptFileStore = ReceiptFileStore(context)
    val cleaner: ReceiptTempCleaner = ReceiptTempCleaner(fileStore)
    val renderer: ReceiptPdfPngRenderer = ReceiptPdfPngRenderer(fileStore)
    val recorder: NegotiationSnapshotRecorder = NegotiationSnapshotRecorder(database, fileStore, clock)
    val repository: ReceiptRepositoryImpl = ReceiptRepositoryImpl(
        database = database,
        transactionRunner = runner,
        fileStore = fileStore,
        tempCleaner = cleaner,
        snapshotRecorder = recorder,
        renderer = renderer,
        clock = clock,
    )
    val negotiations: NegotiationRepositoryImpl = NegotiationRepositoryImpl(
        database = database,
        transactionRunner = runner,
        auditLogWriter = AuditLogWriter(database.historyDao()),
        clock = clock,
        snapshotRecorder = recorder,
    )

    fun close() {
        database.close()
        databaseName?.let { context.deleteDatabase(it) }
        runCatching { fileStore.deleteAll() }
        runCatching { fileStore.cleanCache() }
        runCatching { context.filesDir.resolve("images/receipt-test").deleteRecursively() }
    }

    suspend fun seedCatalog() {
        val t = 0L
        database.manufacturerDao().insert(ManufacturerEntity("m1", "Mattel", null, null, t, t))
        database.carModelDao().insert(
            CarModelEntity(
                id = "model1",
                manufacturerId = "m1",
                name = "Twin Mill",
                scale = "1:64",
                brandId = null,
                realVehicleId = null,
                bodyType = null,
                material = null,
                countryOfManufacture = null,
                notes = null,
                archivedAt = null,
                createdAt = t,
                updatedAt = t,
            ),
        )
        database.variantDao().insert(
            VariantEntity(
                id = "variant1",
                modelId = "model1",
                fingerprint = "fp-variant1",
                seriesId = null,
                primaryColorId = null,
                wheelsType = null,
                baseType = null,
                decoration = null,
                releaseYear = 2024,
                collectionNumber = null,
                seriesNumber = null,
                edition = null,
                manufacturerCode = "HW-001",
                packagingType = null,
                archivedAt = null,
                createdAt = t,
                updatedAt = t,
            ),
        )
        listOf("e1", "e2").forEachIndexed { index, id ->
            database.exemplarDao().insert(
                ExemplarEntity(
                    id = id,
                    variantId = "variant1",
                    internalCode = "HW-%04d".format(index + 1),
                    condition = Condition.LOOSE.name,
                    packagingCondition = null,
                    locationId = null,
                    status = "OWNED",
                    notes = if (index == 0) "Com caixa." else null,
                    rowVersion = 0L,
                    createdAt = index.toLong(),
                    updatedAt = index.toLong(),
                ),
            )
        }
    }

    suspend fun insertNegotiation(
        id: String = "neg-1",
        exemplarId: String = "e1",
        type: String = "SALE",
        status: String = "CLOSED",
        receivedExemplarId: String? = null,
        amountCents: Long? = 12_000,
        closedAt: Long? = 1_777_636_800_000L,
        counterparty: String? = "Ana",
        notes: String? = "Entrega em mãos.",
        startedAt: Long = 1_777_633_200_000L,
    ) {
        database.negotiationDao().insert(
            NegotiationEntity(
                id = id,
                exemplarId = exemplarId,
                type = type,
                counterparty = counterparty,
                channel = "Encontro",
                status = status,
                startedAt = startedAt,
                closedAt = closedAt,
                amountCents = amountCents,
                currency = "BRL",
                notes = notes,
                receivedExemplarId = receivedExemplarId,
            ),
        )
    }

    /** Grava uma foto real (PNG pequeno) no armazenamento de imagens e registra a linha. */
    suspend fun insertPhoto(exemplarId: String, relativePath: String = "images/receipt-test/$exemplarId.jpg"): File {
        val file = File(context.filesDir, relativePath)
        file.parentFile?.mkdirs()
        file.writeBytes(java.util.Base64.getDecoder().decode(TINY_PNG_BASE64))
        database.photoDao().insert(
            PhotoEntity(
                id = "photo-$exemplarId",
                exemplarId = exemplarId,
                angle = "FRONT",
                path = relativePath,
                checksum = "sha",
                isPrimary = true,
                sortOrder = 0,
                width = 1,
                height = 1,
                bytes = file.length(),
                capturedAt = 1_777_600_000_000L,
            ),
        )
        return file
    }

    suspend fun insertValuation(
        exemplarId: String,
        valueCents: Long,
        date: String,
        id: String = "val-$exemplarId-$date",
        createdAt: Long = 1L,
    ) {
        database.valuationDao().insert(
            ValuationEntity(
                id = id,
                exemplarId = exemplarId,
                valueCents = valueCents,
                currency = "BRL",
                date = date,
                source = "REFERENCIA",
                notes = null,
                createdAt = createdAt,
            ),
        )
    }

    companion object {
        /** PNG 1×1 válido. */
        const val TINY_PNG_BASE64: String =
            "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAQAAAC1HAwCAAAAC0lEQVR42mNk+A8AAQUBAScY42YAAAAASUVORK5CYII="
    }
}
