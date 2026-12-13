package br.com.diecastcollector.feature.settings

import br.com.diecastcollector.R
import br.com.diecastcollector.domain.model.RarityFamily
import br.com.diecastcollector.domain.model.RarityTargetScope
import br.com.diecastcollector.domain.model.RarityType
import br.com.diecastcollector.domain.usecase.CreateRarityType
import br.com.diecastcollector.domain.usecase.DeleteRarityType
import br.com.diecastcollector.domain.usecase.SaveRarityType
import br.com.diecastcollector.domain.usecase.SetRarityTypeActive
import br.com.diecastcollector.testing.FakeRarityRepository
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Before
import org.junit.Test

/**
 * Gestão do catálogo de tipos de raridade (spec 021, T036).
 *
 * Ativar/desativar preserva o tipo, nome repetido é recusado pela regra de domínio e a
 * exclusão de tipo em uso é bloqueada com mensagem — o ViewModel só apresenta o resultado.
 * Os casos de uso são os reais; o repositório é o falso em memória.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class RarityTypesViewModelTest {

    private val dispatcher = UnconfinedTestDispatcher()

    private val types = FakeRarityRepository(
        types = listOf(userType()),
        inUseTypeIds = setOf(USER_TYPE_ID),
    )
    private val saveType = SaveRarityType(types)

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun viewModel(): RarityTypesViewModel = RarityTypesViewModel(
        repository = types,
        createType = CreateRarityType(saveType),
        saveType = saveType,
        setActive = SetRarityTypeActive(types),
        deleteType = DeleteRarityType(types),
    )

    /** Liga o `stateIn` e deixa o estado inicial assentar, como a tela faz. */
    private fun TestScope.observe(viewModel: RarityTypesViewModel) {
        backgroundScope.launch { viewModel.state.collect { } }
        advanceUntilIdle()
    }

    @Test
    fun `desativar tipo mantem o cadastro e confirma`() = runTest {
        val model = viewModel()
        observe(model)

        model.onToggle(userType())
        advanceUntilIdle()

        val state = model.state.value
        assertThat(state.types.single().isActive).isFalse()
        assertThat(state.message?.resId).isEqualTo(R.string.rarity_saved)
        assertThat(state.busy).isFalse()
    }

    @Test
    fun `nome repetido e recusado e nenhum tipo e criado`() = runTest {
        val model = viewModel()
        observe(model)

        model.onCreate("super chase", RarityFamily.CHASE_SPECIAL)
        advanceUntilIdle()

        val state = model.state.value
        assertThat(state.types).hasSize(1)
        assertThat(state.message?.resId).isEqualTo(R.string.error_duplicate)
        assertThat(state.busy).isFalse()
    }

    @Test
    fun `exclusao de tipo em uso e bloqueada`() = runTest {
        val model = viewModel()
        observe(model)

        model.onDelete(userType())
        advanceUntilIdle()

        val state = model.state.value
        assertThat(state.types.map { it.id }).containsExactly(USER_TYPE_ID)
        assertThat(types.deletedTypeIds).isEmpty()
        assertThat(state.message?.resId).isEqualTo(R.string.error_blocked)
    }

    private companion object {
        const val USER_TYPE_ID: String = "user-1"

        fun userType(): RarityType = RarityType(
            id = USER_TYPE_ID,
            code = "USER_1",
            name = "Super Chase",
            family = RarityFamily.CHASE_SPECIAL,
            targetScope = RarityTargetScope.VARIANT,
            isSystem = false,
            isActive = true,
            sortOrder = 900,
        )
    }
}
