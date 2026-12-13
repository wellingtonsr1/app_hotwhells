package br.com.diecastcollector.feature.catalog

import br.com.diecastcollector.R
import br.com.diecastcollector.domain.model.RarityClassificationDraft
import br.com.diecastcollector.domain.model.RarityFamily
import br.com.diecastcollector.domain.model.RaritySourceCategory
import br.com.diecastcollector.domain.model.RaritySourceDraft
import br.com.diecastcollector.domain.model.RarityStatus
import br.com.diecastcollector.domain.model.RarityTargetScope
import br.com.diecastcollector.domain.model.RarityType
import br.com.diecastcollector.domain.usecase.AddExemplarUseCase
import br.com.diecastcollector.domain.usecase.CreateVariantUseCase
import br.com.diecastcollector.domain.usecase.MergeVariantsUseCase
import br.com.diecastcollector.domain.usecase.RemoveRarityClassification
import br.com.diecastcollector.domain.usecase.SaveRarityClassification
import br.com.diecastcollector.domain.usecase.SplitVariantUseCase
import br.com.diecastcollector.domain.usecase.UpdateVariantUseCase
import br.com.diecastcollector.diagnostic.RecordingOperationTracker
import br.com.diecastcollector.testing.FakeRarityRepository
import com.google.common.truth.Truth.assertThat
import java.time.Clock
import java.time.Instant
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
 * Estado de raridade do cadastro de variante (spec 021, T035).
 *
 * Verifica o que a tela consome: o carregamento traz tipos e classificações, salvar grava e
 * recarrega a ficha, e a confirmação sem fonte elegível é recusada antes de chegar ao banco.
 * Os casos de uso são os reais; o repositório é o falso em memória.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class VariantFormRarityTest {

    private val dispatcher = UnconfinedTestDispatcher()
    private val fixedClock: Clock = Clock.fixed(Instant.parse("2026-12-11T12:00:00Z"), ZoneOffset.UTC)

    private val models = FakeCarModelRepository()
    private val variants = FakeVariantRepository()
    private val exemplars = FakeExemplarRepository()
    private val photos = FakePhotoRepository()
    private val colors = FakeColorRepository()
    private val series = FakeSeriesRepository()
    private val rarities = FakeRarityRepository(types = listOf(sthType()))

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun viewModel(): VariantFormViewModel = VariantFormViewModel(
        createVariant = CreateVariantUseCase(models, variants, fixedClock),
        addExemplar = AddExemplarUseCase(exemplars, fixedClock),
        photoRepository = photos,
        models = models,
        colors = colors,
        seriesRepository = series,
        variants = variants,
        updateVariant = UpdateVariantUseCase(variants, fixedClock),
        exemplarRepository = exemplars,
        mergeVariants = MergeVariantsUseCase(variants),
        splitVariant = SplitVariantUseCase(variants, exemplars),
        rarityRepository = rarities,
        saveRarity = SaveRarityClassification(rarities),
        removeRarity = RemoveRarityClassification(rarities),
        operations = RecordingOperationTracker(),
    )

    private fun load(): VariantFormViewModel {
        variants.editable = variantOf(VARIANT_ID)
        val model = viewModel()
        model.loadForEdit(VARIANT_ID)
        return model
    }

    @Test
    fun `carregar variante expoe tipos e estado de raridade`() = runTest {
        val model = load()
        val state = model.state.value

        assertThat(state.loading).isFalse()
        assertThat(state.variantId).isEqualTo(VARIANT_ID)
        assertThat(state.rarityTypes.map { it.id }).containsExactly(STH_ID)
        assertThat(state.raritySaving).isFalse()
        assertThat(state.rarityClassifications).isEmpty()
    }

    @Test
    fun `salvar raridade grava e recarrega a ficha`() = runTest {
        val model = load()

        model.onSaveRarity(
            RarityClassificationDraft(
                typeId = STH_ID,
                variantId = "",
                status = RarityStatus.REPORTED,
            ),
        )

        val state = model.state.value
        assertThat(state.raritySaving).isFalse()
        assertThat(state.message?.resId).isEqualTo(R.string.rarity_saved)
        assertThat(state.rarityClassifications.map { it.typeId }).containsExactly(STH_ID)
        assertThat(state.rarityClassifications.single().variantId).isEqualTo(VARIANT_ID)
    }

    @Test
    fun `confirmar com fonte de colecionador e recusado sem gravar`() = runTest {
        val model = load()

        model.onSaveRarity(
            RarityClassificationDraft(
                typeId = STH_ID,
                variantId = "",
                status = RarityStatus.CONFIRMED,
                sources = listOf(
                    RaritySourceDraft(
                        category = RaritySourceCategory.COLLECTOR,
                        title = "Colecionador do grupo",
                    ),
                ),
            ),
        )

        val state = model.state.value
        assertThat(state.rarityClassifications).isEmpty()
        assertThat(state.message?.resId).isEqualTo(R.string.error_validation)
        assertThat(state.message?.args?.firstOrNull()?.toString()).contains("fonte")
    }

    @Test
    fun `confirmar com fonte oficial e aceito`() = runTest {
        val model = load()

        model.onSaveRarity(
            RarityClassificationDraft(
                typeId = STH_ID,
                variantId = "",
                status = RarityStatus.CONFIRMED,
                sources = listOf(
                    RaritySourceDraft(
                        category = RaritySourceCategory.MANUFACTURER_OFFICIAL,
                        title = "Catálogo oficial",
                    ),
                ),
            ),
        )

        val state = model.state.value
        assertThat(state.message?.resId).isEqualTo(R.string.rarity_saved)
        assertThat(state.rarityClassifications.single().status)
            .isEqualTo(RarityStatus.CONFIRMED)
    }

    private companion object {
        const val VARIANT_ID: String = "v1"
        const val STH_ID: String = "rarity-sth"

        fun sthType(): RarityType = RarityType(
            id = STH_ID,
            code = "STH",
            name = "Super Treasure Hunt",
            family = RarityFamily.TREASURE_HUNT,
            targetScope = RarityTargetScope.VARIANT,
            isSystem = true,
            isActive = true,
        )
    }
}
