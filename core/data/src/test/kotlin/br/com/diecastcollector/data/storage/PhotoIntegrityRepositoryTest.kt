package br.com.diecastcollector.data.storage

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import br.com.diecastcollector.data.db.AppDatabase
import br.com.diecastcollector.data.db.entity.CarModelEntity
import br.com.diecastcollector.data.db.entity.ExemplarEntity
import br.com.diecastcollector.data.db.entity.ManufacturerEntity
import br.com.diecastcollector.data.db.entity.PhotoEntity
import br.com.diecastcollector.data.db.entity.VariantEntity
import br.com.diecastcollector.data.db.entity.WishlistItemEntity
import com.google.common.truth.Truth.assertThat
import java.io.File
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Auditoria de fotos (spec 017, FR-007/FR-018).
 *
 * O que o teste protege: referência sem arquivo é **ausente** (não "sem foto"), arquivo
 * sem referência é **órfão** e continua no disco, e a contagem de fotos é a das linhas.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
public class PhotoIntegrityRepositoryTest {

    private lateinit var database: AppDatabase
    private lateinit var repository: PhotoIntegrityRepositoryImpl
    private lateinit var context: Context
    private lateinit var imagesDir: File

    private val clock = Clock.fixed(Instant.parse("2026-12-07T12:00:00Z"), ZoneOffset.UTC)

    @Before
    public fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        imagesDir = File(context.filesDir, "images").apply { deleteRecursively() }
        database = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .addCallback(AppDatabase.CALLBACK)
            .allowMainThreadQueries()
            .build()
        repository = PhotoIntegrityRepositoryImpl(
            photoDao = database.photoDao(),
            imageStore = FileImageStore(context),
            clock = clock,
        )
    }

    @After
    public fun tearDown() {
        database.close()
        imagesDir.deleteRecursively()
    }

    @Test
    public fun `com todas as fotos presentes nao ha ausentes nem orfaos`(): Unit = runBlocking {
        seedExemplar()
        writeFile("images/e1/front.jpg")
        insertPhoto("p1", "images/e1/front.jpg")

        val audit = repository.audit()

        assertThat(audit.photos).isEqualTo(1)
        assertThat(audit.missing).isEqualTo(0)
        assertThat(audit.orphans).isEqualTo(0)
        assertThat(audit.isComplete).isTrue()
        assertThat(audit.checkedAt).isEqualTo(Instant.parse("2026-12-07T12:00:00Z"))
    }

    @Test
    public fun `referencia sem arquivo conta como foto ausente`(): Unit = runBlocking {
        seedExemplar()
        writeFile("images/e1/front.jpg")
        insertPhoto("p1", "images/e1/front.jpg")
        insertPhoto("p2", "images/e1/back.jpg")

        val audit = repository.audit()

        assertThat(audit.photos).isEqualTo(2)
        assertThat(audit.missing).isEqualTo(1)
        assertThat(audit.isComplete).isFalse()
    }

    @Test
    public fun `original preservado de foto editada nao conta como orfao`(): Unit = runBlocking {
        seedExemplar()
        writeFile("images/e1/front.jpg")
        writeFile("images/e1/front_original.jpg")
        insertPhoto("p1", "images/e1/front.jpg", originalPath = "images/e1/front_original.jpg")

        val audit = repository.audit()

        assertThat(audit.photos).isEqualTo(1)
        assertThat(audit.missing).isEqualTo(0)
        assertThat(audit.orphans).isEqualTo(0)
        assertThat(audit.isComplete).isTrue()
    }

    @Test
    public fun `original preservado ausente conta como foto ausente`(): Unit = runBlocking {
        seedExemplar()
        writeFile("images/e1/front.jpg")
        insertPhoto("p1", "images/e1/front.jpg", originalPath = "images/e1/front_original.jpg")

        val audit = repository.audit()

        assertThat(audit.photos).isEqualTo(1)
        assertThat(audit.missing).isEqualTo(1)
        assertThat(audit.isComplete).isFalse()
    }

    @Test
    public fun `foto do desejo nao conta como orfao`(): Unit = runBlocking {
        seedExemplar()
        writeFile("images/wish-w1/front.jpg")
        database.wishlistDao().insert(
            WishlistItemEntity(
                id = "w1",
                modelId = null,
                variantId = null,
                freeText = "Pack Let's Race",
                maxPriceCents = 6000,
                foundPriceCents = null,
                store = null,
                referenceUrl = null,
                notes = null,
                photoPath = "images/wish-w1/front.jpg",
                convertedExemplarId = null,
                createdAt = 0,
                updatedAt = 0,
            ),
        )

        val audit = repository.audit()

        assertThat(audit.photos).isEqualTo(0)
        assertThat(audit.missing).isEqualTo(0)
        assertThat(audit.orphans).isEqualTo(0)
        assertThat(audit.isComplete).isTrue()
    }

    @Test
    public fun `foto do desejo ausente conta como foto ausente`(): Unit = runBlocking {
        database.wishlistDao().insert(
            WishlistItemEntity(
                id = "w1",
                modelId = null,
                variantId = null,
                freeText = "Pack Let's Race",
                maxPriceCents = 6000,
                foundPriceCents = null,
                store = null,
                referenceUrl = null,
                notes = null,
                photoPath = "images/wish-w1/front.jpg",
                convertedExemplarId = null,
                createdAt = 0,
                updatedAt = 0,
            ),
        )

        val audit = repository.audit()

        assertThat(audit.missing).isEqualTo(1)
        assertThat(audit.orphans).isEqualTo(0)
        assertThat(audit.isComplete).isFalse()
    }

    @Test
    public fun `arquivo sem referencia e orfao contado e nao apagado`(): Unit = runBlocking {
        seedExemplar()
        writeFile("images/e1/front.jpg")
        writeFile("images/e1/orphan.jpg")
        insertPhoto("p1", "images/e1/front.jpg")

        val audit = repository.audit()

        assertThat(audit.orphans).isEqualTo(1)
        assertThat(File(imagesDir, "e1/orphan.jpg").exists()).isTrue()
    }

    @Test
    public fun `sem fotos nem arquivos a auditoria e vazia e completa`(): Unit = runBlocking {
        val audit = repository.audit()

        assertThat(audit.photos).isEqualTo(0)
        assertThat(audit.missing).isEqualTo(0)
        assertThat(audit.orphans).isEqualTo(0)
        assertThat(audit.isComplete).isTrue()
    }

    private fun writeFile(relativePath: String): File =
        File(context.filesDir, relativePath).apply {
            parentFile?.mkdirs()
            writeBytes(byteArrayOf(1, 2, 3))
        }

    private suspend fun insertPhoto(
        id: String,
        path: String,
        originalPath: String? = null,
    ) {
        database.photoDao().insert(
            PhotoEntity(
                id = id,
                exemplarId = "e1",
                angle = "FRONT",
                path = path,
                checksum = "abc",
                isPrimary = id == "p1",
                sortOrder = 0,
                width = 1600,
                height = 1200,
                bytes = 3L,
                capturedAt = 0L,
                originalPath = originalPath,
            ),
        )
    }

    private suspend fun seedExemplar() {
        val millis = 0L
        database.manufacturerDao().insert(
            ManufacturerEntity("m1", "Mattel", null, null, millis, millis),
        )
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
                createdAt = millis,
                updatedAt = millis,
            ),
        )
        database.variantDao().insert(
            VariantEntity(
                id = "variant1",
                modelId = "model1",
                fingerprint = "fp-twin-mill-red",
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
                createdAt = millis,
                updatedAt = millis,
            ),
        )
        database.exemplarDao().insert(
            ExemplarEntity(
                id = "e1",
                variantId = "variant1",
                internalCode = "HW-000001",
                condition = "SEALED",
                packagingCondition = null,
                locationId = null,
                status = "OWNED",
                notes = null,
                createdAt = millis,
                updatedAt = millis,
            ),
        )
    }
}
