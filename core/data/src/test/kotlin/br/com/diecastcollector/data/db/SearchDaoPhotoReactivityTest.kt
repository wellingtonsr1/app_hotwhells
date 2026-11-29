package br.com.diecastcollector.data.db

import androidx.room.Room
import androidx.test.platform.app.InstrumentationRegistry
import br.com.diecastcollector.data.db.entity.CarModelEntity
import br.com.diecastcollector.data.db.entity.ExemplarEntity
import br.com.diecastcollector.data.db.entity.ManufacturerEntity
import br.com.diecastcollector.data.db.entity.PhotoEntity
import br.com.diecastcollector.data.db.entity.VariantEntity
import br.com.diecastcollector.data.repository.SearchRepositoryImpl
import br.com.diecastcollector.domain.model.SearchFilters
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** T648 — a busca reage a criar, trocar e remover foto (FR-640). */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class SearchDaoPhotoReactivityTest {

    private lateinit var database: AppDatabase
    private lateinit var repository: SearchRepositoryImpl

    @Before
    fun setUp() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        database = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .addCallback(AppDatabase.CALLBACK)
            .allowMainThreadQueries()
            .build()
        repository = SearchRepositoryImpl(database)
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun `trocar e remover foto reemite o resultado com o caminho atual`(): Unit = runBlocking {
        seed()
        val filters = SearchFilters()

        val initial = withTimeout(5_000) { repository.observeResults(filters).first() }
        assertThat(initial).hasSize(1)
        assertThat(initial.single().primaryPhotoPath).isEqualTo("images/ex/p1.jpg")

        database.photoDao().clearPrimary("ex")
        database.photoDao().markPrimary("p2")
        val changed = withTimeout(5_000) { repository.observeResults(filters).first() }
        assertThat(changed.single().primaryPhotoPath).isEqualTo("images/ex/p2.jpg")

        database.photoDao().delete("p2")
        val fallback = withTimeout(5_000) { repository.observeResults(filters).first() }
        assertThat(fallback).hasSize(1)
        assertThat(fallback.single().primaryPhotoPath).isEqualTo("images/ex/p1.jpg")
    }

    private suspend fun seed() {
        val now = 1L
        database.manufacturerDao().insert(
            ManufacturerEntity("mf", "Hot Wheels", null, null, now, now),
        )
        database.carModelDao().insert(
            CarModelEntity(
                id = "mo",
                manufacturerId = "mf",
                name = "Skyline",
                scale = "1:64",
                brandId = null,
                realVehicleId = null,
                bodyType = null,
                material = null,
                countryOfManufacture = null,
                notes = null,
                archivedAt = null,
                createdAt = now,
                updatedAt = now,
            ),
        )
        database.variantDao().insert(
            VariantEntity(
                id = "va",
                modelId = "mo",
                fingerprint = "fp",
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
                createdAt = now,
                updatedAt = now,
            ),
        )
        database.exemplarDao().insert(
            ExemplarEntity(
                id = "ex",
                variantId = "va",
                internalCode = "EX-1",
                condition = "LOOSE",
                packagingCondition = null,
                locationId = null,
                status = "OWNED",
                notes = null,
                rowVersion = 0,
                createdAt = now,
                updatedAt = now,
            ),
        )
        database.photoDao().insert(photo("p1", "images/ex/p1.jpg", primary = true, order = 0))
        database.photoDao().insert(photo("p2", "images/ex/p2.jpg", primary = false, order = 1))
    }

    private fun photo(id: String, path: String, primary: Boolean, order: Int) = PhotoEntity(
        id = id,
        exemplarId = "ex",
        angle = "FRONT",
        path = path,
        checksum = "checksum-$id",
        isPrimary = primary,
        sortOrder = order,
        width = 100,
        height = 100,
        bytes = 10,
        capturedAt = 1L,
    )
}
