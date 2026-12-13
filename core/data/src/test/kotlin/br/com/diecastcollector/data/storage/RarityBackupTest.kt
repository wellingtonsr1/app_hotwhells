package br.com.diecastcollector.data.storage

import android.content.Context
import androidx.room.Room
import androidx.test.platform.app.InstrumentationRegistry
import br.com.diecastcollector.data.db.AppDatabase
import br.com.diecastcollector.data.db.entity.BrandEntity
import br.com.diecastcollector.data.db.entity.CarModelEntity
import br.com.diecastcollector.data.db.entity.ExemplarEntity
import br.com.diecastcollector.data.db.entity.HistoryEntryEntity
import br.com.diecastcollector.data.db.entity.ManufacturerEntity
import br.com.diecastcollector.data.db.entity.PhotoEntity
import br.com.diecastcollector.data.db.entity.RarityClassificationEntity
import br.com.diecastcollector.data.db.entity.RarityClassificationPhotoEntity
import br.com.diecastcollector.data.db.entity.RaritySourceEntity
import br.com.diecastcollector.data.db.entity.RarityTypeEntity
import br.com.diecastcollector.data.db.entity.VariantEntity
import br.com.diecastcollector.domain.backup.RestoreMode
import com.google.common.truth.Truth.assertThat
import java.io.File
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
 * Persistência das raridades no pacote de backup (T067, FR-3090–FR-3094).
 *
 * O cabeçalho de raridade não pode depender de uma tela: depois de criar o pacote, o
 * usuário apaga a classificação e o tipo próprio, e a restauração precisa devolver os
 * tipos de seed, o tipo do usuário, a classificação, as fontes, o vínculo com a foto do
 * exemplar e a trilha de histórico — sem duplicar os tipos já semeados (quickstart §8.5–6).
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
public class RarityBackupTest {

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
            clock = Clock.fixed(Instant.parse("2026-12-11T12:00:00Z"), ZoneOffset.UTC),
        )

        runBlocking {
            seedCatalog()
            seedRarities()
        }
        writeImage()
    }

    @After
    public fun tearDown() {
        runCatching { database.close() }
        context.deleteDatabase(DB_NAME)
        context.filesDir.resolve("images").deleteRecursively()
        context.cacheDir.listFiles { file -> file.name.startsWith("backup-") }
            ?.forEach { it.deleteRecursively() }
    }

    @Test
    public fun roundtripDevolveTiposClassificacaoFontesFotosEHistorico() = runBlocking {
        val packageFile = createPackage()

        val manifest = JSONObject(readEntry(packageFile, "manifest.json").toString(Charsets.UTF_8))
        val counts = manifest.getJSONObject("counts")
        // 17 tipos de seed + o tipo criado pelo usuário.
        assertThat(counts.getInt("rarity_type")).isEqualTo(18)
        assertThat(counts.getInt("rarity_classification")).isEqualTo(1)
        assertThat(counts.getInt("rarity_source")).isEqualTo(2)
        assertThat(counts.getInt("rarity_classification_photo")).isEqualTo(1)
        // Exportação aberta acompanha as tabelas novas (FR-142).
        assertThat(entryNames(packageFile)).containsAtLeast(
            "data/rarity_type.json",
            "CSV/rarity_type.csv",
            "data/rarity_classification.json",
            "CSV/rarity_source.csv",
        )

        // Depois do backup o usuário perde a classificação (fontes e vínculos caem em
        // cascata) e apaga o tipo próprio; os 17 tipos de seed continuam no banco.
        database.rarityDao().deleteClassification(CLASSIFICATION_ID)
        database.openHelper.writableDatabase.execSQL(
            "DELETE FROM rarity_type WHERE id = ?",
            arrayOf(USER_TYPE_ID),
        )
        assertThat(database.rarityDao().allTypes()).hasSize(17)

        service.restore(packageFile)

        val restored = openDatabase()
        try {
            val dao = restored.rarityDao()

            // Seed preservado e tipo do usuário de volta, sem código repetido.
            val types = dao.allTypes()
            assertThat(types).hasSize(18)
            assertThat(types.map { it.code }).containsNoDuplicates()
            assertThat(dao.findTypeByCode("STH")?.name).isEqualTo("Super Treasure Hunt (STH)")
            val userType = dao.findType(USER_TYPE_ID)
            assertThat(userType?.name).isEqualTo("Série especial da loja")
            assertThat(userType?.isSystem).isFalse()
            assertThat(userType?.description).isEqualTo("Edição de balcão, tiragem curta.")

            val classification = dao.findVariantClassification("v1", "rarity-sth")
            assertThat(classification).isNotNull()
            assertThat(classification?.id).isEqualTo(CLASSIFICATION_ID)
            assertThat(classification?.status).isEqualTo("CONFIRMED")
            assertThat(classification?.variantId).isEqualTo("v1")
            assertThat(classification?.exemplarId).isNull()
            assertThat(classification?.editionName).isEqualTo("Treasure Hunt 2024")
            assertThat(classification?.year).isEqualTo(2024)
            assertThat(classification?.manufacturerId).isEqualTo("m1")
            assertThat(classification?.notes).isEqualTo("Comprada com a embalagem original.")

            // Fontes múltiplas e vínculo com a foto já existente do exemplar.
            val sources = dao.sourcesOf(CLASSIFICATION_ID)
            assertThat(sources.map { it.title }).containsExactly(
                "Catálogo oficial Hot Wheels",
                "Revista Colecionador nº 42",
            )
            assertThat(sources.map { it.category }).containsExactly("OFFICIAL", "PUBLICATION")
            assertThat(dao.photoIdsOf(CLASSIFICATION_ID)).containsExactly("p1")

            // Histórico append-only da classificação acompanha o pacote.
            val history = restored.openHelper.readableDatabase.query(
                "SELECT new_value FROM history_entry " +
                    "WHERE entity_type = 'rarity_classification' AND entity_id = ?",
                arrayOf(CLASSIFICATION_ID),
            ).use { cursor ->
                buildList {
                    while (cursor.moveToNext()) add(cursor.getString(0))
                }
            }
            assertThat(history).containsExactly("CONFIRMED")

            // A foto do exemplar também volta com o pacote.
            assertThat(context.filesDir.resolve(IMAGE_PATH).readBytes()).isEqualTo(IMAGE)
        } finally {
            restored.close()
        }
    }

    @Test
    public fun mesclarSobreBancoComSeedNaoDuplicaTiposNemClassificacoes() = runBlocking {
        val packageFile = createPackage()

        // O banco atual já tem os 17 tipos semeados e a mesma classificação: mesclar não
        // pode criar tipo, classificação, fonte ou vínculo repetidos (quickstart §8.6).
        service.restore(packageFile, RestoreMode.MERGE)
        service.restore(packageFile, RestoreMode.MERGE)

        val restored = openDatabase()
        try {
            val dao = restored.rarityDao()
            val types = dao.allTypes()
            assertThat(types).hasSize(18)
            assertThat(types.map { it.code }).containsNoDuplicates()
            assertThat(dao.findType(USER_TYPE_ID)?.name).isEqualTo("Série especial da loja")

            val classification = dao.findVariantClassification("v1", "rarity-sth")
            assertThat(classification?.id).isEqualTo(CLASSIFICATION_ID)
            assertThat(dao.sourcesOf(CLASSIFICATION_ID)).hasSize(2)
            assertThat(dao.photoIdsOf(CLASSIFICATION_ID)).containsExactly("p1")
            assertThat(count("rarity_classification")).isEqualTo(1)
            assertThat(count("rarity_source")).isEqualTo(2)
            assertThat(count("rarity_type_manufacturer")).isEqualTo(0)
        } finally {
            restored.close()
        }
    }

    private suspend fun seedCatalog() {
        database.manufacturerDao().insert(
            ManufacturerEntity("m1", "Hot Wheels", "EUA", null, 0, 0),
        )
        database.brandDao().insert(BrandEntity("b1", "m1", "Hot Wheels", null))
        database.carModelDao().insert(
            CarModelEntity(
                id = "cm1",
                manufacturerId = "m1",
                name = "Twin Mill",
                scale = "1:64",
                brandId = "b1",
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
        database.exemplarDao().insert(
            ExemplarEntity(
                id = "e1",
                variantId = "v1",
                internalCode = "HW-0001",
                condition = "SEALED",
                packagingCondition = null,
                locationId = null,
                status = "OWNED",
                notes = null,
                rowVersion = 0,
                createdAt = 0,
                updatedAt = 0,
            ),
        )
        database.photoDao().insert(
            PhotoEntity(
                id = "p1",
                exemplarId = "e1",
                angle = "FRONT",
                path = IMAGE_PATH,
                checksum = "abc",
                isPrimary = true,
                sortOrder = 0,
                width = 100,
                height = 100,
                bytes = IMAGE.size.toLong(),
                capturedAt = 0,
            ),
        )
    }

    /** O callback de abertura semeia os 17 tipos; aqui entram o tipo próprio e a classificação. */
    private suspend fun seedRarities() {
        val dao = database.rarityDao()
        dao.insertType(
            RarityTypeEntity(
                id = USER_TYPE_ID,
                code = "LOJA-ESPECIAL",
                name = "Série especial da loja",
                family = "OTHER",
                targetScope = "VARIANT",
                description = "Edição de balcão, tiragem curta.",
                isSystem = false,
                isActive = true,
                sortOrder = 900,
                createdAt = 0,
                updatedAt = 0,
            ),
        )
        dao.insertClassification(
            RarityClassificationEntity(
                id = CLASSIFICATION_ID,
                rarityTypeId = "rarity-sth",
                variantId = "v1",
                status = "CONFIRMED",
                editionName = "Treasure Hunt 2024",
                year = 2024,
                manufacturerId = "m1",
                notes = "Comprada com a embalagem original.",
                createdAt = 0,
                updatedAt = 0,
            ),
        )
        dao.insertSource(
            RaritySourceEntity(
                id = "s1",
                classificationId = CLASSIFICATION_ID,
                category = "OFFICIAL",
                title = "Catálogo oficial Hot Wheels",
                reference = "https://www.hotwheels.com/catalog",
                createdAt = 0,
            ),
        )
        dao.insertSource(
            RaritySourceEntity(
                id = "s2",
                classificationId = CLASSIFICATION_ID,
                category = "PUBLICATION",
                title = "Revista Colecionador nº 42",
                reference = "p. 18",
                createdAt = 1,
            ),
        )
        dao.insertPhotoLink(
            RarityClassificationPhotoEntity(
                classificationId = CLASSIFICATION_ID,
                photoId = "p1",
                caption = "Selo na base",
                sortOrder = 0,
            ),
        )
        database.historyDao().insert(
            HistoryEntryEntity(
                id = "h1",
                entityType = "rarity_classification",
                entityId = CLASSIFICATION_ID,
                field = "status",
                oldValue = "INFORMED",
                newValue = "CONFIRMED",
                at = 0,
                source = "user",
            ),
        )
    }

    private fun writeImage() {
        val file = context.filesDir.resolve(IMAGE_PATH)
        file.parentFile?.mkdirs()
        file.writeBytes(IMAGE)
    }

    private fun openDatabase(): AppDatabase = Room
        .databaseBuilder(context, AppDatabase::class.java, DB_NAME)
        .addCallback(AppDatabase.CALLBACK)
        .addMigrations(
            AppDatabase.MIGRATION_1_2,
            AppDatabase.MIGRATION_2_3,
            AppDatabase.MIGRATION_3_4,
            AppDatabase.MIGRATION_4_5,
        )
        .build()

    private fun count(table: String): Int = database.openHelper.readableDatabase
        .query("SELECT COUNT(*) FROM \"$table\"")
        .use { cursor -> cursor.moveToFirst(); cursor.getInt(0) }

    private fun createPackage(): File {
        val file = temp.newFile("rarity-backup.zip")
        file.outputStream().use { output ->
            runBlocking { service.create(output, "0.1.0 (1)", "Teste") }
        }
        return file
    }

    private fun entryNames(packageFile: File): Set<String> {
        val names = mutableSetOf<String>()
        ZipInputStream(packageFile.inputStream()).use { zip ->
            while (true) {
                val entry = zip.nextEntry ?: break
                if (!entry.isDirectory) names += entry.name
            }
        }
        return names
    }

    private fun readEntry(packageFile: File, name: String): ByteArray {
        ZipInputStream(packageFile.inputStream()).use { zip ->
            while (true) {
                val entry = zip.nextEntry ?: break
                if (entry.name == name) return zip.readBytes()
            }
        }
        error("Entrada $name ausente no pacote.")
    }

    private companion object {
        const val DB_NAME = "rarity-backup-test.db"
        const val IMAGE_PATH = "images/e1/front.jpg"
        const val USER_TYPE_ID = "rarity-user-loja"
        const val CLASSIFICATION_ID = "rc-sth-v1"
        val IMAGE = byteArrayOf(1, 2, 3, 4, 5, 6, 7, 8)
    }
}
