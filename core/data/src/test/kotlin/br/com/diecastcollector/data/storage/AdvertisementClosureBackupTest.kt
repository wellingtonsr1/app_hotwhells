package br.com.diecastcollector.data.storage

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.test.platform.app.InstrumentationRegistry
import br.com.diecastcollector.data.db.AppDatabase
import br.com.diecastcollector.data.db.entity.AdvertisementClosureEntity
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
import java.security.MessageDigest
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * US7 (SPEC 039): backup/restauração preserva motivo, descrição, data/hora, vínculo com a
 * negociação e histórico `advertisement_closure`; pacote antigo restaura como legado; vínculo
 * de negociação inexistente é anulado apenas no vínculo, com aviso `CLOSURE_LINKS`.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
public class AdvertisementClosureBackupTest {

    @get:Rule
    public val temp: TemporaryFolder = TemporaryFolder()

    private lateinit var context: Context
    private lateinit var database: AppDatabase
    private lateinit var service: FileBackupService

    @Before
    public fun setUp() {
        context = InstrumentationRegistry.getInstrumentation().targetContext
        context.deleteDatabase(DB_NAME)
        context.filesDir.resolve("images").deleteRecursively()
        database = openDatabase()
        service = FileBackupService(
            context = context,
            database = database,
            clock = Clock.fixed(Instant.parse("2026-12-28T12:00:00Z"), ZoneOffset.UTC),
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
    public fun roundtripPreservaMotivoDescricaoVinculoEHistorico(): Unit = runBlocking {
        val packageFile = createPackage()
        val manifest = JSONObject(readEntry(packageFile, "manifest.json").toString(Charsets.UTF_8))
        assertThat(manifest.getJSONObject("counts").getInt("advertisement_closure")).isEqualTo(2)

        // Depois do backup o usuário perde os anúncios e o histórico.
        database.openHelper.writableDatabase.execSQL("DELETE FROM advertisement")
        assertThat(count("advertisement_closure")).isEqualTo(0)

        service.restore(packageFile, RestoreMode.REPLACE)

        val restored = openDatabase()
        try {
            val ad = restored.advertisementDao().findById("ad-1")!!
            assertThat(ad.status).isEqualTo("CLOSED")
            assertThat(ad.closureReason).isEqualTo("SOLD")
            assertThat(ad.closureDescription).isNull()
            assertThat(ad.closedAt).isEqualTo(CLOSED_AT)
            assertThat(ad.closedNegotiationId).isEqualTo("n1")

            val closures = restored.advertisementDao().closuresFor("ad-1")
            assertThat(closures).hasSize(1)
            assertThat(closures.single().reason).isEqualTo("SOLD")
            assertThat(closures.single().negotiationId).isEqualTo("n1")
            assertThat(closures.single().closedAt).isEqualTo(CLOSED_AT)

            val other = restored.advertisementDao().closuresFor("ad-2")
            assertThat(other).hasSize(1)
            assertThat(other.single().reason).isEqualTo("OTHER")
            assertThat(other.single().description).isEqualTo("Guardei para mim")
            // Composição do lote preservada.
            assertThat(restored.advertisementDao().itemsFor("ad-2").map { it.exemplarId })
                .containsExactly("e1", "e2")
        } finally {
            restored.close()
        }
    }

    @Test
    public fun pacoteAntigoSemTabelaNovoRestauraComoLegado(): Unit = runBlocking {
        val packageFile = createPackage()

        val oldDbFile = temp.newFile("antigo.db")
        oldDbFile.writeBytes(readEntry(packageFile, "data/diecast.db"))
        SQLiteDatabase.openDatabase(oldDbFile.path, null, SQLiteDatabase.OPEN_READWRITE).use { db ->
            db.execSQL("PRAGMA foreign_keys=OFF")
            // Reconstrói `advertisement` no formato v6 (sem as quatro colunas novas).
            db.execSQL(
                "CREATE TABLE advertisement_v6 (" +
                    "id TEXT NOT NULL, kind TEXT NOT NULL, status TEXT NOT NULL DEFAULT 'AVAILABLE', " +
                    "template TEXT NOT NULL, format TEXT NOT NULL DEFAULT 'VERTICAL', promo_text TEXT, " +
                    "price_mode TEXT NOT NULL, batch_price_cents INTEGER, payment_condition TEXT, " +
                    "payment_condition_text TEXT, payment_other_text TEXT, pickup_phrase TEXT, " +
                    "pickup_city TEXT, pickup_state TEXT, pickup_neighborhood TEXT, pickup_reference TEXT, " +
                    "contact_enabled INTEGER NOT NULL DEFAULT 0, contact_text TEXT, " +
                    "created_at INTEGER NOT NULL, updated_at INTEGER NOT NULL, " +
                    "row_version INTEGER NOT NULL DEFAULT 0, PRIMARY KEY(id))",
            )
            db.execSQL(
                "INSERT INTO advertisement_v6 SELECT id, kind, status, template, format, promo_text, " +
                    "price_mode, batch_price_cents, payment_condition, payment_condition_text, " +
                    "payment_other_text, pickup_phrase, pickup_city, pickup_state, pickup_neighborhood, " +
                    "pickup_reference, contact_enabled, contact_text, created_at, updated_at, row_version " +
                    "FROM advertisement",
            )
            db.execSQL("DROP TABLE advertisement")
            db.execSQL("ALTER TABLE advertisement_v6 RENAME TO advertisement")
            db.execSQL("CREATE INDEX index_advertisement_status ON advertisement(status)")
            db.execSQL("CREATE INDEX index_advertisement_updated_at ON advertisement(updated_at)")
            db.execSQL("DROP TABLE advertisement_closure")
            db.version = 6
        }
        val oldDbBytes = oldDbFile.readBytes()

        val old = temp.newFile("v6.zip")
        rewrite(packageFile, old) { name, bytes ->
            when (name) {
                "data/diecast.db" -> oldDbBytes
                "manifest.json" -> {
                    val manifest = JSONObject(bytes.toString(Charsets.UTF_8))
                    manifest.put("schema_version", 6)
                    manifest.getJSONObject("counts").remove("advertisement_closure")
                    val files = manifest.getJSONArray("files")
                    for (index in 0 until files.length()) {
                        val item = files.getJSONObject(index)
                        if (item.getString("path") == "data/diecast.db") {
                            item.put("bytes", oldDbBytes.size.toLong())
                            item.put("sha256", sha256Of(oldDbBytes))
                        }
                    }
                    manifest.toString().toByteArray()
                }
                else -> bytes
            }
        }

        val report = service.restore(old, RestoreMode.REPLACE)
        assertThat(report.backupSchemaVersion).isEqualTo(6)

        val restored = openDatabase()
        try {
            // O anúncio antigo permanece, sem motivo/data inventados.
            val ad1 = restored.advertisementDao().findById("ad-1")!!
            assertThat(ad1.status).isEqualTo("CLOSED")
            assertThat(ad1.closureReason).isNull()
            assertThat(ad1.closedAt).isNull()
            assertThat(ad1.closedNegotiationId).isNull()
            assertThat(restored.advertisementDao().closuresFor("ad-1")).isEmpty()
        } finally {
            restored.close()
        }
    }

    @Test
    public fun vinculoParaNegociacaoInexistenteViraAvisoEmReplace(): Unit = runBlocking {
        val packageFile = createPackage()
        val broken = temp.newFile("vinculo-quebrado.zip")
        val dbBytes = readEntry(packageFile, "data/diecast.db")
        val dbFile = temp.newFile("quebrado.db")
        dbFile.writeBytes(dbBytes)
        SQLiteDatabase.openDatabase(dbFile.path, null, SQLiteDatabase.OPEN_READWRITE).use { db ->
            db.execSQL("PRAGMA foreign_keys=OFF")
            db.execSQL("DELETE FROM negotiation WHERE id = 'n1'")
        }
        val newBytes = dbFile.readBytes()
        rewrite(packageFile, broken) { name, bytes ->
            when (name) {
                "data/diecast.db" -> newBytes
                "manifest.json" -> {
                    val manifest = JSONObject(bytes.toString(Charsets.UTF_8))
                    manifest.getJSONObject("counts").put("negotiation", 0)
                    val files = manifest.getJSONArray("files")
                    for (index in 0 until files.length()) {
                        val item = files.getJSONObject(index)
                        if (item.getString("path") == "data/diecast.db") {
                            item.put("bytes", newBytes.size.toLong())
                            item.put("sha256", sha256Of(newBytes))
                        }
                    }
                    manifest.toString().toByteArray()
                }
                else -> bytes
            }
        }

        val report = service.restore(broken, RestoreMode.REPLACE)

        assertThat(report.resultState).isEqualTo("success")
        assertThat(report.warnings).isNotEmpty()
        assertThat(report.warningCount).isAtLeast(1)

        val restored = openDatabase()
        try {
            val ad = restored.advertisementDao().findById("ad-1")!!
            assertThat(ad.status).isEqualTo("CLOSED")
            assertThat(ad.closureReason).isEqualTo("SOLD")
            assertThat(ad.closedNegotiationId).isNull()
            val closures = restored.advertisementDao().closuresFor("ad-1")
            assertThat(closures).hasSize(1)
            assertThat(closures.single().reason).isEqualTo("SOLD")
            assertThat(closures.single().negotiationId).isNull()
        } finally {
            restored.close()
        }
    }

    @Test
    public fun mesclagemComVinculoInexistenteInsereSemPerderAnuncio(): Unit = runBlocking {
        val packageFile = createPackage()
        val broken = temp.newFile("mescla-vinculo.zip")
        val dbBytes = readEntry(packageFile, "data/diecast.db")
        val dbFile = temp.newFile("quebrado-merge.db")
        dbFile.writeBytes(dbBytes)
        SQLiteDatabase.openDatabase(dbFile.path, null, SQLiteDatabase.OPEN_READWRITE).use { db ->
            db.execSQL("PRAGMA foreign_keys=OFF")
            db.execSQL("DELETE FROM negotiation WHERE id = 'n1'")
        }
        val newBytes = dbFile.readBytes()
        rewrite(packageFile, broken) { name, bytes ->
            when (name) {
                "data/diecast.db" -> newBytes
                "manifest.json" -> {
                    val manifest = JSONObject(bytes.toString(Charsets.UTF_8))
                    manifest.getJSONObject("counts").put("negotiation", 0)
                    val files = manifest.getJSONArray("files")
                    for (index in 0 until files.length()) {
                        val item = files.getJSONObject(index)
                        if (item.getString("path") == "data/diecast.db") {
                            item.put("bytes", newBytes.size.toLong())
                            item.put("sha256", sha256Of(newBytes))
                        }
                    }
                    manifest.toString().toByteArray()
                }
                else -> bytes
            }
        }

        // No banco atual os anúncios não existem: a mesclagem insere os dois e anula o vínculo.
        database.openHelper.writableDatabase.execSQL("DELETE FROM advertisement")
        database.openHelper.writableDatabase.execSQL("DELETE FROM negotiation")

        service.restore(broken, RestoreMode.MERGE)

        val ad = database.advertisementDao().findById("ad-1")!!
        assertThat(ad.status).isEqualTo("CLOSED")
        assertThat(ad.closedNegotiationId).isNull()
        assertThat(database.advertisementDao().closuresFor("ad-1")).hasSize(1)
        assertThat(database.advertisementDao().closuresFor("ad-1").single().negotiationId).isNull()
    }

    @Test
    public fun roundtripPreservaAnuncioSoDeTrocaSemPrecoNemPriceMode(): Unit = runBlocking {
        database.advertisementDao().insertAdvertisement(
            AdvertisementEntity(
                id = "ad-trade",
                kind = "INDIVIDUAL",
                status = "AVAILABLE",
                template = "SPORT",
                format = "VERTICAL",
                priceMode = null,
                createdAt = 0,
                updatedAt = 0,
            ),
        )
        database.advertisementDao().insertPayments(
            listOf(AdvertisementPaymentEntity(adId = "ad-trade", method = "PIX")),
        )
        database.advertisementDao().insertItems(
            listOf(
                AdvertisementItemEntity(
                    id = "it-trade",
                    adId = "ad-trade",
                    exemplarId = "e1",
                    unitPriceCents = null,
                    quantity = 1,
                    sortOrder = 0,
                ),
            ),
        )
        val packageFile = createPackage()
        database.openHelper.writableDatabase.execSQL("DELETE FROM advertisement")

        service.restore(packageFile, RestoreMode.REPLACE)

        val restored = openDatabase()
        try {
            val ad = restored.advertisementDao().findById("ad-trade")!!
            assertThat(ad.priceMode).isNull()
            val item = restored.advertisementDao().itemsFor("ad-trade").single()
            assertThat(item.unitPriceCents).isNull()
            assertThat(item.exemplarId).isEqualTo("e1")
            assertThat(restored.advertisementDao().paymentsFor("ad-trade").map { it.method })
                .containsExactly("PIX")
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
                id = "cm1",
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
                createdAt = 0,
                updatedAt = 0,
            ),
        )
        database.variantDao().insert(
            VariantEntity(
                id = "v1",
                modelId = "cm1",
                fingerprint = "fp-1",
                seriesId = null,
                primaryColorId = null,
                wheelsType = null,
                baseType = null,
                decoration = null,
                releaseYear = 2024,
                collectionNumber = null,
                seriesNumber = null,
                edition = null,
                manufacturerCode = null,
                packagingType = null,
                archivedAt = null,
                createdAt = 0,
                updatedAt = 0,
            ),
        )
        listOf("e1", "e2").forEach { id ->
            database.exemplarDao().insert(
                ExemplarEntity(
                    id = id,
                    variantId = "v1",
                    internalCode = "HW-$id",
                    condition = "LOOSE",
                    packagingCondition = null,
                    locationId = null,
                    status = "OWNED",
                    notes = null,
                    rowVersion = 0,
                    createdAt = 0,
                    updatedAt = 0,
                ),
            )
        }
        // Negociação existente: o vínculo do encerramento aponta para ela.
        database.openHelper.writableDatabase.execSQL(
            "INSERT INTO negotiation (id, exemplar_id, type, status, started_at) " +
                "VALUES ('n1', 'e1', 'SALE', 'CLOSED', 0)",
        )
        listOf("ad-1" to "INDIVIDUAL", "ad-2" to "BATCH").forEach { (adId, kind) ->
            database.advertisementDao().insertAdvertisement(
                AdvertisementEntity(
                    id = adId,
                    kind = kind,
                    status = "CLOSED",
                    template = if (kind == "BATCH") "BATCH" else "SPORT",
                    format = "VERTICAL",
                    priceMode = "FIXED",
                    createdAt = 0,
                    updatedAt = 0,
                ),
            )
            database.advertisementDao().insertPayments(
                listOf(AdvertisementPaymentEntity(adId = adId, method = "PIX")),
            )
        }
        database.advertisementDao().insertItems(
            listOf(
                AdvertisementItemEntity("i1", "ad-1", "e1", unitPriceCents = 1_000L, quantity = 1, sortOrder = 0),
                AdvertisementItemEntity("i2", "ad-2", "e1", unitPriceCents = 1_000L, quantity = 1, sortOrder = 0),
                AdvertisementItemEntity("i3", "ad-2", "e2", unitPriceCents = 1_000L, quantity = 1, sortOrder = 1),
            ),
        )
        database.advertisementDao().updateAdvertisement(
            database.advertisementDao().findById("ad-1")!!.copy(
                closureReason = "SOLD",
                closedAt = CLOSED_AT,
                closedNegotiationId = "n1",
            ),
        )
        database.advertisementDao().updateAdvertisement(
            database.advertisementDao().findById("ad-2")!!.copy(
                closureReason = "OTHER",
                closureDescription = "Guardei para mim",
                closedAt = CLOSED_AT,
            ),
        )
        database.advertisementDao().insertClosure(
            AdvertisementClosureEntity(
                id = "c1",
                adId = "ad-1",
                reason = "SOLD",
                closedAt = CLOSED_AT,
                negotiationId = "n1",
            ),
        )
        database.advertisementDao().insertClosure(
            AdvertisementClosureEntity(
                id = "c2",
                adId = "ad-2",
                reason = "OTHER",
                description = "Guardei para mim",
                closedAt = CLOSED_AT,
            ),
        )
    }

    private fun createPackage(): File {
        val file = temp.newFile("closure-backup.zip")
        file.outputStream().use { output ->
            runBlocking { service.create(output, "0.1.0 (1)", "Teste") }
        }
        return file
    }

    private fun count(table: String): Int = database.openHelper.readableDatabase
        .query("SELECT COUNT(*) FROM \"$table\"")
        .use { cursor -> cursor.moveToFirst(); cursor.getInt(0) }

    private fun sha256Of(bytes: ByteArray): String =
        MessageDigest.getInstance("SHA-256").digest(bytes)
            .joinToString("") { "%02x".format(it) }

    private fun readEntry(packageFile: File, name: String): ByteArray {
        ZipInputStream(packageFile.inputStream()).use { zip ->
            while (true) {
                val entry = zip.nextEntry ?: break
                if (entry.name == name) return zip.readBytes()
            }
        }
        error("Entrada $name ausente no pacote.")
    }

    private fun rewrite(
        source: File,
        target: File,
        transform: (name: String, bytes: ByteArray) -> ByteArray,
    ) {
        ZipOutputStream(target.outputStream()).use { output ->
            ZipInputStream(source.inputStream()).use { zip ->
                while (true) {
                    val entry = zip.nextEntry ?: break
                    if (entry.isDirectory) continue
                    val bytes = transform(entry.name, zip.readBytes())
                    output.putNextEntry(ZipEntry(entry.name))
                    output.write(bytes)
                    output.closeEntry()
                }
            }
        }
    }

    private companion object {
        const val DB_NAME = "ad-closure-backup-test.db"
        const val CLOSED_AT = 1_767_000_000_000L
    }
}
