package br.com.diecastcollector.data.storage

import android.content.Context
import androidx.room.Room
import androidx.test.platform.app.InstrumentationRegistry
import br.com.diecastcollector.data.db.AppDatabase
import br.com.diecastcollector.data.db.entity.AdvertisementEntity
import br.com.diecastcollector.data.db.entity.AdvertisementItemEntity
import br.com.diecastcollector.data.db.entity.AdvertisementPaymentEntity
import br.com.diecastcollector.data.db.entity.CarModelEntity
import br.com.diecastcollector.data.db.entity.ExemplarEntity
import br.com.diecastcollector.data.db.entity.ManufacturerEntity
import br.com.diecastcollector.data.db.entity.VariantEntity
import br.com.diecastcollector.domain.backup.RestoreMode
import com.google.common.truth.Truth.assertThat
import java.io.File
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Harness descartável da AFTC 038 rodada 2: backup/restauração com os 6 novos modelos. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
public class Aftc038Rodada2TempTest {

    @get:Rule
    public val temp: TemporaryFolder = TemporaryFolder()

    private lateinit var context: Context
    private lateinit var database: AppDatabase
    private lateinit var service: FileBackupService

    @Before
    public fun setUp() {
        context = InstrumentationRegistry.getInstrumentation().targetContext
        context.deleteDatabase(DB_NAME)
        database = openDatabase()
        service = FileBackupService(
            context = context,
            database = database,
            clock = Clock.fixed(Instant.parse("2027-01-01T12:00:00Z"), ZoneOffset.UTC),
        )
        runBlocking { seed() }
    }

    @After
    public fun tearDown() {
        runCatching { database.close() }
        context.deleteDatabase(DB_NAME)
        context.cacheDir.listFiles { file -> file.name.startsWith("backup-") }
            ?.forEach { it.deleteRecursively() }
    }

    @Test
    public fun roundtripPreservaOsNovosModelosEOsAntigos(): Unit = runBlocking {
        val models = mapOf(
            "ad-min" to "MINIMAL",
            "ad-fut" to "FUTURISTIC",
            "ad-rac" to "RACING",
            "ad-vin" to "VINTAGE",
            "ad-lux" to "LUXURY",
            "ad-cat" to "CATALOG",
            "ad-old" to "SPORT",
            "ad-batch" to "BATCH",
        )
        val packageFile = temp.newFile("ads-templates-backup.zip")
        packageFile.outputStream().use { output ->
            service.create(output, "0.1.0 (1)", "Teste AFTC 038")
        }
        database.openHelper.writableDatabase.execSQL("DELETE FROM advertisement")

        service.restore(packageFile, RestoreMode.REPLACE)

        val restored = openDatabase()
        try {
            models.forEach { (adId, template) ->
                val ad = restored.advertisementDao().findById(adId)!!
                assertThat(ad.template).isEqualTo(template)
                assertThat(ad.status).isEqualTo("AVAILABLE")
                assertThat(restored.advertisementDao().paymentsFor(adId).map { it.method })
                    .containsExactly("PIX")
                assertThat(restored.advertisementDao().itemsFor(adId).map { it.exemplarId })
                    .containsExactly("e1")
            }
            // Integridade referencial: itens apontam para exemplares existentes e anúncios existentes.
            val violations = restored.openHelper.readableDatabase
                .query("PRAGMA foreign_key_check").use { it.count }
            assertThat(violations).isEqualTo(0)
            assertThat(restored.openHelper.readableDatabase.query("PRAGMA integrity_check").use { cursor ->
                cursor.moveToFirst(); cursor.getString(0)
            }).isEqualTo("ok")
        } finally {
            restored.close()
        }
    }

    private fun openDatabase(): AppDatabase = Room
        .databaseBuilder(context, AppDatabase::class.java, DB_NAME)
        .addCallback(AppDatabase.CALLBACK)
        .addMigrations(
            AppDatabase.MIGRATION_1_2,
            AppDatabase.MIGRATION_2_3,
            AppDatabase.MIGRATION_3_4,
            AppDatabase.MIGRATION_4_5,
            AppDatabase.MIGRATION_5_6,
            AppDatabase.MIGRATION_6_7,
            AppDatabase.MIGRATION_7_8,
            AppDatabase.MIGRATION_8_9,
        )
        .build()

    private suspend fun seed() {
        database.manufacturerDao().insert(ManufacturerEntity("m1", "Mattel", null, null, 0, 0))
        database.carModelDao().insert(
            CarModelEntity(
                id = "cm1", manufacturerId = "m1", name = "Twin Mill", scale = "1:64",
                brandId = null, realVehicleId = null, bodyType = null, material = null,
                countryOfManufacture = null, notes = null, archivedAt = null,
                createdAt = 0, updatedAt = 0,
            ),
        )
        database.variantDao().insert(
            VariantEntity(
                id = "v1", modelId = "cm1", fingerprint = "fp-1", seriesId = null,
                primaryColorId = null, wheelsType = null, baseType = null, decoration = null,
                releaseYear = 2024, collectionNumber = null, seriesNumber = null, edition = null,
                manufacturerCode = null, packagingType = null, archivedAt = null,
                createdAt = 0, updatedAt = 0,
            ),
        )
        database.exemplarDao().insert(
            ExemplarEntity(
                id = "e1", variantId = "v1", internalCode = "HW-e1", condition = "LOOSE",
                packagingCondition = null, locationId = null, status = "OWNED", notes = null,
                rowVersion = 0, createdAt = 0, updatedAt = 0,
            ),
        )
        listOf(
            "ad-min" to "INDIVIDUAL",
            "ad-fut" to "INDIVIDUAL",
            "ad-rac" to "INDIVIDUAL",
            "ad-vin" to "INDIVIDUAL",
            "ad-lux" to "INDIVIDUAL",
            "ad-cat" to "INDIVIDUAL",
            "ad-old" to "INDIVIDUAL",
            "ad-batch" to "BATCH",
        ).forEach { (adId, kind) ->
            database.advertisementDao().insertAdvertisement(
                AdvertisementEntity(
                    id = adId, kind = kind, status = "AVAILABLE",
                    template = "SPORT", format = "VERTICAL", priceMode = "FIXED",
                    createdAt = 0, updatedAt = 0,
                ),
            )
            database.advertisementDao().insertPayments(
                listOf(AdvertisementPaymentEntity(adId = adId, method = "PIX")),
            )
            database.advertisementDao().insertItems(
                listOf(
                    AdvertisementItemEntity(
                        id = "it-$adId", adId = adId, exemplarId = "e1",
                        unitPriceCents = 1_000L, quantity = 1, sortOrder = 0,
                    ),
                ),
            )
        }
        val templates = mapOf(
            "ad-min" to "MINIMAL", "ad-fut" to "FUTURISTIC", "ad-rac" to "RACING",
            "ad-vin" to "VINTAGE", "ad-lux" to "LUXURY", "ad-cat" to "CATALOG",
            "ad-old" to "SPORT", "ad-batch" to "BATCH",
        )
        templates.forEach { (adId, template) ->
            database.advertisementDao().updateAdvertisement(
                database.advertisementDao().findById(adId)!!.copy(template = template),
            )
        }
    }

    private companion object {
        const val DB_NAME = "aftc-038-rodada2-temp.db"
    }
}
