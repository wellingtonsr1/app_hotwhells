package br.com.diecastcollector.feature.search

import android.os.SystemClock
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import br.com.diecastcollector.data.db.AppDatabase
import br.com.diecastcollector.data.db.entity.CarModelEntity
import br.com.diecastcollector.data.db.entity.ExemplarEntity
import br.com.diecastcollector.data.db.entity.ManufacturerEntity
import br.com.diecastcollector.data.db.entity.PhotoEntity
import br.com.diecastcollector.data.db.entity.VariantEntity
import br.com.diecastcollector.data.repository.SearchRepositoryImpl
import br.com.diecastcollector.ui.theme.DiecastTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * T649/SC-612 — com a busca aberta, trocar ou remover a foto principal atualiza o cartão
 * sem ação do usuário, em menos de 300 ms, inclusive com duas buscas abertas.
 *
 * O teste usa Room real (em memória) e o `SearchViewModel` real: a gravação é feita por fora
 * da tela, como acontece quando a foto é editada em outra tela, e só a emissão do `Flow`
 * pode atualizar o estado.
 */
@RunWith(AndroidJUnit4::class)
class SearchPhotoReactivityTest {

    @get:Rule
    val composeRule = createComposeRule()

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
    fun trocaRemocaoEFallbackAtualizamOBuscaEmMenosDe300ms(): Unit = runBlocking {
        seed()
        val viewModel = SearchViewModel(repository)
        viewModel.onViewModeChange(CatalogViewMode.GALLERY)
        show(listOf(viewModel))

        awaitState(viewModel) { it.results.singleOrNull()?.primaryPhotoPath == PRIMARY }
        composeRule.onNodeWithContentDescription("Foto de Skyline").assertIsDisplayed()

        // Troca da foto principal: a gravação parte de fora da tela (outra tela do app).
        val swapStart = SystemClock.uptimeMillis()
        writeOnIo {
            database.photoDao().clearPrimary(EXEMPLAR)
            database.photoDao().markPrimary(SECONDARY_ID)
        }
        awaitState(viewModel, limitMs = UPDATE_LIMIT_MS) {
            it.results.singleOrNull()?.primaryPhotoPath == SECONDARY
        }
        val swapElapsed = SystemClock.uptimeMillis() - swapStart
        assertTrue("a troca levou ${swapElapsed}ms (limite ${UPDATE_LIMIT_MS}ms)", swapElapsed < UPDATE_LIMIT_MS)
        composeRule.onNodeWithContentDescription("Foto de Skyline").assertIsDisplayed()

        // Remover a principal cai para a próxima foto.
        writeOnIo { database.photoDao().delete(SECONDARY_ID) }
        awaitState(viewModel) { it.results.singleOrNull()?.primaryPhotoPath == PRIMARY }

        // Sem nenhuma foto, o cartão mostra o marcador em vez de imagem quebrada.
        writeOnIo {
            database.photoDao().clearPrimary(EXEMPLAR)
            database.photoDao().delete(PRIMARY_ID)
        }
        awaitState(viewModel) { it.results.singleOrNull()?.primaryPhotoPath == null }
        composeRule.onNodeWithText("Sem foto").assertIsDisplayed()
    }

    @Test
    fun duasBuscasAbertasAtualizamJuntas(): Unit = runBlocking {
        seed()
        val left = SearchViewModel(repository)
        val right = SearchViewModel(repository)
        show(listOf(left, right))

        awaitState(left) { it.results.singleOrNull()?.primaryPhotoPath == PRIMARY }
        awaitState(right) { it.results.singleOrNull()?.primaryPhotoPath == PRIMARY }

        writeOnIo {
            database.photoDao().clearPrimary(EXEMPLAR)
            database.photoDao().markPrimary(SECONDARY_ID)
        }

        awaitState(left) { it.results.singleOrNull()?.primaryPhotoPath == SECONDARY }
        awaitState(right) { it.results.singleOrNull()?.primaryPhotoPath == SECONDARY }
    }

    private fun show(viewModels: List<SearchViewModel>) {
        composeRule.setContent {
            DiecastTheme {
                Row(modifier = Modifier.fillMaxSize()) {
                    viewModels.forEach { viewModel ->
                        val state by viewModel.state.collectAsState()
                        SearchContent(
                            state = state,
                            actions = SearchActions(),
                            onBack = {},
                            onOpenExemplar = {},
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }
    }

    private fun awaitState(
        viewModel: SearchViewModel,
        limitMs: Long = 10_000L,
        predicate: (SearchUiState) -> Boolean,
    ) {
        composeRule.waitUntil(limitMs) { predicate(viewModel.state.value) }
    }

    private fun writeOnIo(block: suspend () -> Unit) {
        runBlocking(Dispatchers.IO) { block() }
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
                id = EXEMPLAR,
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
        database.photoDao().insert(
            photo(PRIMARY_ID, PRIMARY, primary = true, order = 0),
        )
        database.photoDao().insert(
            photo(SECONDARY_ID, SECONDARY, primary = false, order = 1),
        )
    }

    private fun photo(id: String, path: String, primary: Boolean, order: Int) = PhotoEntity(
        id = id,
        exemplarId = EXEMPLAR,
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

    private companion object {
        const val EXEMPLAR = "ex"
        const val PRIMARY_ID = "p1"
        const val SECONDARY_ID = "p2"
        const val PRIMARY = "images/ex/p1.jpg"
        const val SECONDARY = "images/ex/p2.jpg"
        const val UPDATE_LIMIT_MS = 300L
    }
}
