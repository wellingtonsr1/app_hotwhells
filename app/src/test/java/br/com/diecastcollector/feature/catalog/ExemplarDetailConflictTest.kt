package br.com.diecastcollector.feature.catalog

import androidx.lifecycle.SavedStateHandle
import br.com.diecastcollector.R
import br.com.diecastcollector.domain.usecase.RemoveRarityClassification
import br.com.diecastcollector.domain.usecase.SaveRarityClassification
import br.com.diecastcollector.testing.FakeRarityRepository
import br.com.diecastcollector.domain.error.DomainError
import br.com.diecastcollector.navigation.RouteArgs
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
 * Escrita concorrente na ficha do exemplar (spec 017, FR-011; Art. I.12).
 *
 * O que o teste protege: versão desatualizada não vira mensagem genérica nem sucesso —
 * vira um conflito nomeado, que bloqueia repetir às cegas, e só a recarga atualiza a
 * versão lida a ponto de a ação concluir.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class ExemplarDetailConflictTest {

    private val clock: Clock = Clock.fixed(NOW, ZoneOffset.UTC)
    private val exemplars = FakeExemplarCatalog()

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun viewModel(): ExemplarDetailViewModel {
        val rarities = FakeRarityRepository()
        return ExemplarDetailViewModel(
            savedStateHandle = SavedStateHandle(mapOf(RouteArgs.EXEMPLAR_ID to "e1")),
            exemplarRepository = exemplars,
            locationRepository = FakeLocations(),
            acquisitionRepository = FakeAcquisitions(),
            valuationRepository = FakeValuations(),
            photoRepository = FakePhotos(),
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
    fun `mover com versao antiga expoe conflito e nao aparenta sucesso`() = runTest {
        exemplars.exemplars.value = listOf(ownedExemplar("e1").copy(rowVersion = 2L))
        exemplars.moveResult = Result.failure(DomainError.StaleWrite)
        val model = viewModel()

        model.onTargetLocationChange("loc2")
        model.onMove()

        assertThat(model.state.value.conflict)
            .isEqualTo(ExemplarConflictAction.MOVE)
        assertThat(model.state.value.message).isNull()
        assertThat(model.state.value.saving).isFalse()
        assertThat(exemplars.lastMoveVersion).isEqualTo(2L)
    }

    @Test
    fun `repetir sem recarregar continua bloqueado`() = runTest {
        exemplars.exemplars.value = listOf(ownedExemplar("e1").copy(rowVersion = 2L))
        exemplars.moveResult = Result.failure(DomainError.StaleWrite)
        val model = viewModel()

        model.onTargetLocationChange("loc2")
        model.onMove()
        val callsAfterFailure = exemplars.moveCalls
        model.onMove()

        assertThat(exemplars.moveCalls).isEqualTo(callsAfterFailure)
        assertThat(model.state.value.conflict)
            .isEqualTo(ExemplarConflictAction.MOVE)
    }

    @Test
    fun `recarregar atualiza a versao e repetir conclui`() = runTest {
        exemplars.exemplars.value = listOf(ownedExemplar("e1").copy(rowVersion = 2L))
        exemplars.moveResult = Result.failure(DomainError.StaleWrite)
        val model = viewModel()
        model.onTargetLocationChange("loc2")
        model.onMove()

        // Outra tela gravou: a versão vigente agora é 5.
        exemplars.exemplars.value = listOf(ownedExemplar("e1").copy(rowVersion = 5L))
        model.reloadAfterConflict()

        assertThat(model.state.value.conflict).isNull()
        assertThat(model.state.value.rowVersion).isEqualTo(5L)

        exemplars.moveResult = Result.success(Unit)
        model.onTargetLocationChange("loc2")
        model.onMove()

        assertThat(exemplars.lastMoveVersion).isEqualTo(5L)
        assertThat(model.state.value.message?.resId)
            .isEqualTo(R.string.exemplar_location_updated)
        assertThat(model.state.value.conflict).isNull()
    }

    @Test
    fun `recarregar e repetir reaplica a acao com a versao vigente`() = runTest {
        exemplars.exemplars.value = listOf(ownedExemplar("e1").copy(rowVersion = 2L))
        exemplars.moveResult = Result.failure(DomainError.StaleWrite)
        val model = viewModel()
        model.onTargetLocationChange("loc2")
        model.onMove()

        exemplars.exemplars.value = listOf(ownedExemplar("e1").copy(rowVersion = 5L))
        exemplars.moveResult = Result.success(Unit)
        model.retryAfterConflict()

        assertThat(exemplars.lastMoveVersion).isEqualTo(5L)
        // A intenção escolhida antes do conflito é preservada, não volta ao destino vazio.
        assertThat(exemplars.lastMoveTarget).isEqualTo("loc2")
        assertThat(model.state.value.message?.resId)
            .isEqualTo(R.string.exemplar_location_updated)
        assertThat(model.state.value.conflict).isNull()
    }

    @Test
    fun `arquivar com versao antiga expoe conflito e mantem o exemplar ativo`() = runTest {
        exemplars.exemplars.value = listOf(ownedExemplar("e1").copy(rowVersion = 4L))
        exemplars.archiveResult = Result.failure(DomainError.StaleWrite)
        val model = viewModel()

        model.onArchive()

        assertThat(model.state.value.conflict)
            .isEqualTo(ExemplarConflictAction.ARCHIVE)
        assertThat(model.state.value.finished).isFalse()
        assertThat(model.state.value.message).isNull()
        assertThat(exemplars.lastArchiveVersion).isEqualTo(4L)
    }
}
