package br.com.diecastcollector.feature.catalog

import androidx.lifecycle.SavedStateHandle
import br.com.diecastcollector.R
import br.com.diecastcollector.domain.model.Condition
import br.com.diecastcollector.domain.model.PackagingCondition
import br.com.diecastcollector.domain.model.Photo
import br.com.diecastcollector.domain.model.PhotoAngle
import br.com.diecastcollector.domain.usecase.RemoveRarityClassification
import br.com.diecastcollector.domain.usecase.SaveRarityClassification
import br.com.diecastcollector.navigation.RouteArgs
import br.com.diecastcollector.testing.FakeRarityRepository
import com.google.common.truth.Truth.assertThat
import java.time.Clock
import java.time.ZoneOffset
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Before
import org.junit.Test

/**
 * Alteração pendente do formulário de edição do exemplar (spec 024, FR-5010/FR-5013).
 *
 * Condição, embalagem, observações e ações de foto entram em «Salvar/Cancelar»
 * (research D4). O botão «Salvar alterações» só habilita quando `hasPendingChanges` é true.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class ExemplarDetailViewModelTest {

    private val clock: Clock = Clock.fixed(
        java.time.Instant.parse("2026-12-15T12:00:00Z"),
        ZoneOffset.UTC,
    )
    private val exemplars = FakeExemplarCatalog()

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun viewModel(photos: FakePhotos = FakePhotos()): ExemplarDetailViewModel {
        val rarities = FakeRarityRepository()
        return ExemplarDetailViewModel(
            savedStateHandle = SavedStateHandle(mapOf(RouteArgs.EXEMPLAR_ID to "e1")),
            exemplarRepository = exemplars,
            locationRepository = FakeLocations(),
            acquisitionRepository = FakeAcquisitions(),
            valuationRepository = FakeValuations(),
            photoRepository = photos,
            duplicates = FakeDuplicates(),
            negotiations = FakeNegotiations(),
            rarityRepository = rarities,
            saveRarity = SaveRarityClassification(rarities),
            removeRarity = RemoveRarityClassification(rarities),
            clock = clock,
            variants = FakeVariantRepository(),
            advertisements = FakeAdvertisements(),
        )
    }

    @Test
    fun `sem mudanca nao ha alteracao pendente`() = runTest {
        exemplars.exemplars.value = listOf(
            ownedExemplar("e1").copy(
                condition = Condition.SEALED,
                packagingCondition = PackagingCondition.SEALED,
                notes = "Caixa original",
            ),
        )
        val model = viewModel()

        assertThat(model.state.value.hasPendingChanges).isFalse()
    }

    @Test
    fun `mudar condicao embalagem ou observacoes marca alteracao pendente`() = runTest {
        exemplars.exemplars.value = listOf(
            ownedExemplar("e1").copy(notes = "Caixa original"),
        )
        val model = viewModel()

        model.onConditionChange(Condition.LOOSE)
        assertThat(model.state.value.hasPendingChanges).isTrue()

        model.onConditionChange(Condition.SEALED)
        assertThat(model.state.value.hasPendingChanges).isFalse()

        model.onPackagingChange(PackagingCondition.OPENED)
        assertThat(model.state.value.hasPendingChanges).isTrue()

        model.onPackagingChange(null)
        model.onNotesChange("Outra observação")
        assertThat(model.state.value.hasPendingChanges).isTrue()

        model.onNotesChange("Caixa original")
        assertThat(model.state.value.hasPendingChanges).isFalse()
    }

    @Test
    fun `espacos nas observacoes nao contam como alteracao`() = runTest {
        exemplars.exemplars.value = listOf(ownedExemplar("e1").copy(notes = "Caixa original"))
        val model = viewModel()

        model.onNotesChange("  Caixa original  ")

        assertThat(model.state.value.hasPendingChanges).isFalse()
    }

    @Test
    fun `salvar com sucesso limpa a alteracao pendente e atualiza os valores originais`() = runTest {
        exemplars.exemplars.value = listOf(
            ownedExemplar("e1").copy(condition = Condition.SEALED, notes = "Antes"),
        )
        val model = viewModel()
        val saved = ownedExemplar("e1").copy(
            condition = Condition.LOOSE,
            packagingCondition = PackagingCondition.OPENED,
            notes = "Depois",
            rowVersion = 2L,
        )
        exemplars.updateResult = Result.success(saved)

        model.onConditionChange(Condition.LOOSE)
        model.onPackagingChange(PackagingCondition.OPENED)
        model.onNotesChange("Depois")
        model.onSaveDetails()

        assertThat(exemplars.updateCalls).isEqualTo(1)
        assertThat(exemplars.lastUpdate).isEqualTo(Triple(Condition.LOOSE, PackagingCondition.OPENED, "Depois"))
        assertThat(model.state.value.hasPendingChanges).isFalse()
        assertThat(model.state.value.originalCondition).isEqualTo(Condition.LOOSE)
        assertThat(model.state.value.originalNotes).isEqualTo("Depois")
        assertThat(model.state.value.message?.resId).isEqualTo(R.string.exemplar_changes_saved)
    }

    @Test
    fun `falha ao salvar mantem a alteracao pendente`() = runTest {
        exemplars.exemplars.value = listOf(ownedExemplar("e1").copy(condition = Condition.SEALED))
        val model = viewModel()

        model.onConditionChange(Condition.DAMAGED)
        model.onSaveDetails()

        assertThat(model.state.value.hasPendingChanges).isTrue()
        assertThat(model.state.value.saving).isFalse()
    }

    @Test
    fun `foto adicionada fica pendente e grava ao salvar`() = runTest {
        exemplars.exemplars.value = listOf(ownedExemplar("e1"))
        val photos = FakePhotos()
        photos.addResult = Result.success(
            Photo(
                id = "p1",
                exemplarId = "e1",
                angle = PhotoAngle.FRONT,
                path = "fotos/p1.jpg",
                checksum = "abc",
                isPrimary = true,
            ),
        )
        exemplars.updateResult = Result.success(ownedExemplar("e1"))
        val model = viewModel(photos)

        model.onAddPhoto(byteArrayOf(1, 2, 3), PhotoAngle.FRONT)

        assertThat(model.state.value.pendingPhotos).hasSize(1)
        assertThat(model.state.value.hasPendingChanges).isTrue()
        assertThat(photos.addCalls).isEqualTo(0)

        model.onSaveDetails()

        assertThat(photos.addCalls).isEqualTo(1)
        assertThat(model.state.value.pendingPhotos).isEmpty()
        assertThat(model.state.value.hasPendingChanges).isFalse()
        assertThat(model.state.value.message?.resId).isEqualTo(R.string.exemplar_changes_saved)
    }

    @Test
    fun `remover foto gravada marca pendencia e apaga ao salvar`() = runTest {
        exemplars.exemplars.value = listOf(ownedExemplar("e1"))
        val photos = FakePhotos()
        photos.removeResult = Result.success(Unit)
        exemplars.updateResult = Result.success(ownedExemplar("e1"))
        val model = viewModel(photos)

        model.onRemovePhoto("p1")

        assertThat(model.state.value.pendingRemovedPhotoIds).contains("p1")
        assertThat(model.state.value.hasPendingChanges).isTrue()
        assertThat(photos.removeCalls).isEqualTo(0)

        model.onSaveDetails()

        assertThat(photos.removeCalls).isEqualTo(1)
        assertThat(model.state.value.pendingRemovedPhotoIds).isEmpty()
        assertThat(model.state.value.hasPendingChanges).isFalse()
    }

    @Test
    fun `foto pendente removida sai da fila sem apagar nada`() = runTest {
        exemplars.exemplars.value = listOf(ownedExemplar("e1"))
        val photos = FakePhotos()
        val model = viewModel(photos)

        model.onAddPhoto(byteArrayOf(1), PhotoAngle.FRONT)
        val pendingId = model.state.value.pendingPhotos.single().id
        model.onRemovePhoto(pendingId)

        assertThat(model.state.value.pendingPhotos).isEmpty()
        assertThat(model.state.value.pendingRemovedPhotoIds).isEmpty()
        assertThat(model.state.value.hasPendingChanges).isFalse()
    }
}
