package br.com.diecastcollector.feature.showcase

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import br.com.diecastcollector.domain.model.ShowcaseItem
import br.com.diecastcollector.domain.model.ShowcaseScope
import br.com.diecastcollector.domain.repository.ShowcaseRepository
import br.com.diecastcollector.navigation.RouteArgs
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.Test

/**
 * Regras da vitrine no ViewModel (spec 036, FR-006–FR-013): avanço de 4 s, ciclo,
 * pausa manual e do sistema, legenda, pulo de foto com erro, estado vazio e erro.
 */
@OptIn(ExperimentalCoroutinesApi::class)
public class ShowcaseViewModelTest {

    @Test
    public fun `acervo inteiro carrega itens e comeca no primeiro`() = showcaseTest { repository ->
        val viewModel = viewModel(repository = repository)
        runCurrent()

        assertThat(viewModel.state.value.loading).isFalse()
        assertThat(viewModel.state.value.items).hasSize(3)
        assertThat(viewModel.state.value.currentIndex).isEqualTo(0)
        assertThat(viewModel.state.value.currentItem?.exemplarId).isEqualTo("e1")
    }

    @Test
    public fun `rota com colecao pede o escopo da colecao`() = showcaseTest { repository ->
        val viewModel = viewModel(repository = repository, collectionId = "col1")
        runCurrent()

        assertThat(repository.requestedScopes).containsExactly(ShowcaseScope.Collection("col1"))
        assertThat(viewModel.state.value.items).hasSize(3)
    }

    @Test
    public fun `avanca a cada 4 segundos e volta ao inicio depois do ultimo`() = showcaseTest { repository ->
        val viewModel = viewModel(repository = repository)
        runCurrent()

        advanceTimeBy(3_999)
        runCurrent()
        assertThat(viewModel.state.value.currentIndex).isEqualTo(0)

        advanceTimeBy(1)
        runCurrent()
        assertThat(viewModel.state.value.currentIndex).isEqualTo(1)

        advanceTimeBy(4_000)
        runCurrent()
        assertThat(viewModel.state.value.currentIndex).isEqualTo(2)

        advanceTimeBy(4_000)
        runCurrent()
        assertThat(viewModel.state.value.currentIndex).isEqualTo(0)
    }

    @Test
    public fun `um item nao muda de indice nem reinicia o tempo`() = showcaseTest { repository ->
        repository.items.value = listOf(item("e1"))
        val viewModel = viewModel(repository = repository)
        runCurrent()

        advanceTimeBy(8_000)
        runCurrent()
        assertThat(viewModel.state.value.currentIndex).isEqualTo(0)
    }

    @Test
    public fun `lista vazia gera estado vazio`() = showcaseTest { repository ->
        repository.items.value = emptyList()
        val viewModel = viewModel(repository = repository)
        runCurrent()

        assertThat(viewModel.state.value.loading).isFalse()
        assertThat(viewModel.state.value.items).isEmpty()
        assertThat(viewModel.state.value.currentIndex).isEqualTo(-1)
        assertThat(viewModel.state.value.currentItem).isNull()
    }

    @Test
    public fun `falha de leitura gera estado de erro`() = showcaseTest { repository ->
        repository.failOnObserve = true
        val viewModel = viewModel(repository = repository)
        runCurrent()

        assertThat(viewModel.state.value.loading).isFalse()
        assertThat(viewModel.state.value.error).isTrue()
        assertThat(viewModel.state.value.currentIndex).isEqualTo(-1)
    }

    @Test
    public fun `skipUnloadable avanca com mais de um item e nao faz nada com zero ou um`() = showcaseTest { repository ->
        val viewModel = viewModel(repository = repository)
        runCurrent()

        viewModel.skipUnloadable()
        assertThat(viewModel.state.value.currentIndex).isEqualTo(1)

        repository.items.value = listOf(item("e1"))
        runCurrent()
        viewModel.skipUnloadable()
        assertThat(viewModel.state.value.currentIndex).isEqualTo(0)

        repository.items.value = emptyList()
        runCurrent()
        viewModel.skipUnloadable()
        assertThat(viewModel.state.value.currentIndex).isEqualTo(-1)
    }

    @Test
    public fun `pausar para o avanco e despausar reinicia a espera de 4 segundos`() = showcaseTest { repository ->
        val viewModel = viewModel(repository = repository)
        runCurrent()

        advanceTimeBy(2_000)
        runCurrent()
        viewModel.togglePause()
        assertThat(viewModel.state.value.pausedByUser).isTrue()

        advanceTimeBy(8_000)
        runCurrent()
        assertThat(viewModel.state.value.currentIndex).isEqualTo(0)

        viewModel.togglePause()
        assertThat(viewModel.state.value.pausedByUser).isFalse()
        advanceTimeBy(3_999)
        runCurrent()
        assertThat(viewModel.state.value.currentIndex).isEqualTo(0)

        advanceTimeBy(1)
        runCurrent()
        assertThat(viewModel.state.value.currentIndex).isEqualTo(1)
    }

    @Test
    public fun `voltar do primeiro vai ao ultimo e legenda alterna sem parar o avanco`() = showcaseTest { repository ->
        val viewModel = viewModel(repository = repository)
        runCurrent()

        viewModel.previous()
        assertThat(viewModel.state.value.currentIndex).isEqualTo(2)

        viewModel.toggleLegend()
        assertThat(viewModel.state.value.legendVisible).isFalse()
        advanceTimeBy(4_000)
        runCurrent()
        assertThat(viewModel.state.value.currentIndex).isEqualTo(0)

        viewModel.toggleLegend()
        assertThat(viewModel.state.value.legendVisible).isTrue()
    }

    @Test
    public fun `pausa do sistema para e retoma no mesmo exemplar`() = showcaseTest { repository ->
        val viewModel = viewModel(repository = repository)
        runCurrent()
        viewModel.next()
        assertThat(viewModel.state.value.currentIndex).isEqualTo(1)

        viewModel.onSystemPause()
        advanceTimeBy(8_000)
        runCurrent()
        assertThat(viewModel.state.value.currentIndex).isEqualTo(1)
        assertThat(viewModel.state.value.paused).isTrue()

        viewModel.onSystemResume()
        assertThat(viewModel.state.value.pausedBySystem).isFalse()
        assertThat(viewModel.state.value.currentIndex).isEqualTo(1)
        advanceTimeBy(3_999)
        runCurrent()
        assertThat(viewModel.state.value.currentIndex).isEqualTo(1)
        advanceTimeBy(1)
        runCurrent()
        assertThat(viewModel.state.value.currentIndex).isEqualTo(2)
    }

    @Test
    public fun `retomar do sistema mantem a pausa manual`() = showcaseTest { repository ->
        val viewModel = viewModel(repository = repository)
        runCurrent()
        viewModel.togglePause()
        viewModel.onSystemPause()
        viewModel.onSystemResume()

        assertThat(viewModel.state.value.pausedByUser).isTrue()
        assertThat(viewModel.state.value.pausedBySystem).isFalse()
        assertThat(viewModel.state.value.paused).isTrue()
        advanceTimeBy(8_000)
        runCurrent()
        assertThat(viewModel.state.value.currentIndex).isEqualTo(0)
    }

    @Test
    public fun `mesma lista recebida de novo mantem o exemplar atual`() = showcaseTest { repository ->
        val viewModel = viewModel(repository = repository)
        runCurrent()
        viewModel.next()
        assertThat(viewModel.state.value.currentIndex).isEqualTo(1)

        repository.items.value = repository.items.value.toList()
        runCurrent()

        assertThat(viewModel.state.value.currentIndex).isEqualTo(1)
    }

    private val created: MutableList<ShowcaseViewModel> = mutableListOf()

    private fun viewModel(
        repository: FakeShowcaseRepository,
        collectionId: String? = null,
    ): ShowcaseViewModel {
        val handle = if (collectionId == null) {
            SavedStateHandle()
        } else {
            SavedStateHandle(mapOf(RouteArgs.COLLECTION_ID to collectionId))
        }
        return ShowcaseViewModel(repository = repository, savedStateHandle = handle)
            .also { created += it }
    }

    private fun showcaseTest(
        block: suspend TestScope.(FakeShowcaseRepository) -> Unit,
    ): Unit = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        Dispatchers.setMain(dispatcher)
        try {
            block(FakeShowcaseRepository())
        } finally {
            // O laço de 4 s vive no viewModelScope: cancela antes de devolver o Main.
            created.forEach { it.viewModelScope.cancel() }
            created.clear()
            dispatcher.scheduler.runCurrent()
            Dispatchers.resetMain()
        }
    }

    private fun item(id: String): ShowcaseItem = ShowcaseItem(
        exemplarId = id,
        manufacturerName = "Mattel",
        modelName = "Twin Mill",
        variantLabel = "Vermelho",
        photoPath = "images/$id/a.jpg",
    )

    private class FakeShowcaseRepository : ShowcaseRepository {
        val items: MutableStateFlow<List<ShowcaseItem>> = MutableStateFlow(
            listOf(
                ShowcaseItem("e1", "Mattel", "Twin Mill", "Vermelho", "images/e1/a.jpg"),
                ShowcaseItem("e2", "Mattel", "Twin Mill", "Azul", "images/e2/a.jpg"),
                ShowcaseItem("e3", "Aurora", "Bone Shaker", "Preto", "images/e3/a.jpg"),
            ),
        )
        val requestedScopes: MutableList<ShowcaseScope> = mutableListOf()
        var failOnObserve: Boolean = false

        override fun observe(scope: ShowcaseScope): Flow<List<ShowcaseItem>> {
            requestedScopes += scope
            return if (failOnObserve) {
                flow { throw IllegalStateException("falha de leitura") }
            } else {
                items
            }
        }
    }
}
