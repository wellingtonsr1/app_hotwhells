package br.com.diecastcollector.feature.catalog

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import br.com.diecastcollector.domain.model.Condition
import br.com.diecastcollector.domain.model.HistoryEntry
import br.com.diecastcollector.domain.model.Manufacturer
import br.com.diecastcollector.domain.model.Photo
import br.com.diecastcollector.domain.model.PhotoAngle
import br.com.diecastcollector.domain.model.RarityClassification
import br.com.diecastcollector.domain.model.RarityClassificationDraft
import br.com.diecastcollector.domain.model.RarityFamily
import br.com.diecastcollector.domain.model.RarityPhotoEvidence
import br.com.diecastcollector.domain.model.RaritySource
import br.com.diecastcollector.domain.model.RaritySourceCategory
import br.com.diecastcollector.domain.model.RarityStatus
import br.com.diecastcollector.domain.model.RarityTargetScope
import br.com.diecastcollector.domain.model.RarityType
import br.com.diecastcollector.domain.model.Series
import br.com.diecastcollector.ui.theme.DiecastTheme
import java.time.Instant
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/**
 * Folha do editor de raridade (spec 021, T041/T058).
 *
 * T041: fonte inelegível bloqueia «Confirmada». T058: várias fontes, seletor de fotos
 * existentes e campos opcionais vazios.
 */
class RaritySectionTest {

    @get:Rule
    val composeRule = createComposeRule()

    // T041 ---------------------------------------------------------------

    @Test
    fun fonteDeColecionadorMantemConfirmadaBloqueada() {
        showSheet(classification(RaritySourceCategory.COLLECTOR))

        tap("Confirmada")

        composeRule.onNodeWithText(REQUIRES_SOURCE).performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Salvar").assertIsNotEnabled()
    }

    @Test
    fun fonteOficialLiberaConfirmada() {
        showSheet(classification(RaritySourceCategory.MANUFACTURER_OFFICIAL))

        tap("Confirmada")

        composeRule.onNodeWithText(REQUIRES_SOURCE).assertDoesNotExist()
        composeRule.onNodeWithText("Salvar").assertIsEnabled()
    }

    @Test
    fun confirmadaSemFonteNaoSalva() {
        var saved = false
        showSheet(classification(null), onSave = { saved = true })

        tap("Confirmada")
        composeRule.onNodeWithText(REQUIRES_SOURCE).performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Salvar").assertIsNotEnabled().performClick()

        assertFalse("Nada pode ser gravado sem fonte elegível", saved)
    }

    // T058 ---------------------------------------------------------------

    @Test
    fun fontesMultiplasAparecemERemovemIndividualmente() {
        showSheet(
            classification(null).copy(
                sources = listOf(
                    source("s1", RaritySourceCategory.MANUFACTURER_OFFICIAL, "Catálogo oficial 2024"),
                    source("s2", RaritySourceCategory.COLLECTOR, "Fórum de colecionadores"),
                ),
            ),
        )

        composeRule.onNodeWithText("Catálogo oficial 2024", substring = true)
            .performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Fórum de colecionadores", substring = true)
            .performScrollTo().assertIsDisplayed()

        composeRule.onAllNodesWithText("Remover fonte")[0].performScrollTo().performClick()

        composeRule.onNodeWithText("Catálogo oficial 2024", substring = true).assertDoesNotExist()
        composeRule.onNodeWithText("Fórum de colecionadores", substring = true).assertIsDisplayed()
    }

    @Test
    fun seletorDeFotosMostraFotosDoExemplarELegenda() {
        showSheet(
            classification(null).copy(
                exemplarId = "e1",
                photos = listOf(RarityPhotoEvidence(photoId = "p1", caption = "Frente do blister")),
            ),
            photos = listOf(photo("p1", PhotoAngle.FRONT), photo("p2", PhotoAngle.BACK)),
        )

        composeRule.onNodeWithText("Fotos de evidência").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Frente").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Traseira").performScrollTo().assertIsDisplayed()
        // Foto já vinculada traz a legenda preenchida; a outra ainda não tem campo.
        composeRule.onNodeWithText("Frente do blister").performScrollTo().assertIsDisplayed()
        composeRule.onAllNodesWithText("Legenda (opcional)").assertCountEquals(1)

        // Marcar a segunda foto abre o campo de legenda dela.
        composeRule.onAllNodes(isToggleable())[1].performScrollTo().performClick()

        composeRule.onAllNodesWithText("Legenda (opcional)").assertCountEquals(2)
    }

    @Test
    fun camposOpcionaisVaziosSaoPermitidos() {
        var draft: RarityClassificationDraft? = null
        showSheet(initial = null, onSave = { draft = it })

        tap("Chase")
        tap("Salvar")

        val saved = draft
        assertTrue("Salvar deve entregar o draft", saved != null)
        assertEquals("rarity-chase", saved?.typeId)
        assertEquals(RarityStatus.REPORTED, saved?.status)
        assertNull(saved?.editionName)
        assertNull(saved?.year)
        assertNull(saved?.notes)
        assertTrue(saved?.sources.orEmpty().isEmpty())
        assertTrue(saved?.photos.orEmpty().isEmpty())
    }

    // T023 ---------------------------------------------------------------

    @Test
    fun secaoVaziaMostraMensagemEAdicionar() {
        var added = false
        showSection(classifications = emptyList(), onAdd = { added = true })

        composeRule.onNodeWithText("Nenhuma classificação registrada.").assertIsDisplayed()
        composeRule.onNodeWithText("Adicionar classificação").performClick()

        assertTrue(added)
    }

    @Test
    fun varianteAindaNaoSalvaMostraDicaSemAdicionar() {
        showSection(classifications = emptyList(), itemsEnabled = false)

        composeRule.onNodeWithText("Salve a variante para registrar classificações.")
            .assertIsDisplayed()
        composeRule.onNodeWithText("Adicionar classificação").assertDoesNotExist()
    }

    @Test
    fun acoesDaVarianteTemDescricaoComOTipo() {
        showSection(classifications = listOf(classification(null)))

        composeRule.onNodeWithContentDescription("Editar classificação Chase").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Remover classificação Chase").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Ver histórico de Chase").assertIsDisplayed()
    }

    @Test
    fun editarEntregaAClassificacao() {
        var edited: RarityClassification? = null
        val target = classification(null)
        showSection(classifications = listOf(target), onEdit = { edited = it })

        composeRule.onNodeWithText("Editar").performClick()

        assertEquals(target.id, edited?.id)
    }

    @Test
    fun removerSoAposConfirmar() {
        var removed: RarityClassification? = null
        val target = classification(null)
        showSection(classifications = listOf(target), onRemove = { removed = it })

        composeRule.onNodeWithText("Remover").performClick()

        composeRule.onNodeWithText("Remover classificação?").assertIsDisplayed()
        assertNull("A remoção só ocorre depois da confirmação", removed)

        composeRule.onAllNodesWithText("Remover").assertCountEquals(2)
        composeRule.onAllNodesWithText("Remover")[1].performClick()

        assertEquals(target.id, removed?.id)
    }

    @Test
    fun cancelarRemocaoMantemAClassificacao() {
        var removed = false
        showSection(classifications = listOf(classification(null)), onRemove = { removed = true })

        composeRule.onNodeWithText("Remover").performClick()
        composeRule.onNodeWithText("Cancelar").performClick()

        assertFalse(removed)
        composeRule.onNodeWithText("Remover classificação?").assertDoesNotExist()
    }

    @Test
    fun exemplarComErrorCarNaoRegistraDeNovo() {
        val exemplar = VariantExemplarOption("e1", "HC-001", Condition.LOOSE)
        showSection(
            classifications = emptyList(),
            exemplarClassifications = listOf(
                classification(null).copy(
                    id = "ec1",
                    typeCode = "ERROR_CAR",
                    typeName = "Error Car",
                    exemplarId = "e1",
                ),
            ),
            exemplars = listOf(exemplar),
        )

        composeRule.onNodeWithText("Registrar erro").assertIsNotEnabled()
    }

    @Test
    fun exemplarSemErrorCarMostraMensagemDeVazio() {
        showSection(
            classifications = emptyList(),
            exemplars = listOf(VariantExemplarOption("e1", "HC-001", Condition.LOOSE)),
        )

        composeRule.onNodeWithText("Nenhum Error Car registrado nos exemplares.")
            .assertIsDisplayed()
        composeRule.onNodeWithText("Registrar erro").assertIsEnabled()
    }

    // Apoio --------------------------------------------------------------

    private fun showSection(
        classifications: List<RarityClassification>,
        exemplarClassifications: List<RarityClassification> = emptyList(),
        exemplars: List<VariantExemplarOption> = emptyList(),
        itemsEnabled: Boolean = true,
        onAdd: () -> Unit = {},
        onEdit: (RarityClassification) -> Unit = {},
        onRemove: (RarityClassification) -> Unit = {},
    ) {
        composeRule.setContent {
            DiecastTheme {
                RaritySection(
                    classifications = classifications,
                    exemplarClassifications = exemplarClassifications,
                    exemplars = exemplars,
                    itemsEnabled = itemsEnabled,
                    onAdd = onAdd,
                    onEdit = onEdit,
                    onRemove = onRemove,
                    onAddErrorCar = {},
                    historySource = FakeHistorySource(),
                )
            }
        }
    }

    private fun showSheet(
        initial: RarityClassification?,
        photos: List<Photo> = emptyList(),
        onSave: (RarityClassificationDraft) -> Unit = {},
    ) {
        composeRule.setContent {
            DiecastTheme {
                RarityEditorSheet(
                    types = listOf(chase()),
                    initial = initial,
                    onDismiss = {},
                    onSave = onSave,
                    options = FakeEditorOptions(photos),
                )
            }
        }
    }

    private fun tap(text: String) {
        composeRule.onNodeWithText(text).performScrollTo().performClick()
    }

    private fun classification(category: RaritySourceCategory?) = RarityClassification(
        id = "c1",
        typeId = "rarity-chase",
        typeName = "Chase",
        typeCode = "CHASE",
        family = RarityFamily.CHASE_SPECIAL,
        variantId = "v1",
        status = RarityStatus.REPORTED,
        sources = category?.let {
            listOf(
                source(
                    id = "s1",
                    category = it,
                    title = if (it == RaritySourceCategory.COLLECTOR) {
                        "Fórum de colecionadores"
                    } else {
                        "Catálogo oficial 2024"
                    },
                ),
            )
        }.orEmpty(),
        createdAt = Instant.EPOCH,
        updatedAt = Instant.EPOCH,
    )

    private fun source(
        id: String,
        category: RaritySourceCategory,
        title: String,
    ) = RaritySource(
        id = id,
        classificationId = "c1",
        category = category,
        title = title,
        createdAt = Instant.EPOCH,
    )

    private fun photo(id: String, angle: PhotoAngle) = Photo(
        id = id,
        exemplarId = "e1",
        angle = angle,
        path = "images/exemplar/$id.jpg",
        checksum = "checksum-$id",
    )

    private fun chase(): RarityType = RarityType(
        id = "rarity-chase",
        code = "CHASE",
        name = "Chase",
        family = RarityFamily.CHASE_SPECIAL,
        targetScope = RarityTargetScope.VARIANT,
    )

    private class FakeHistorySource : RarityHistorySource {
        override val entries: StateFlow<List<HistoryEntry>> = MutableStateFlow(emptyList())

        override fun load(classificationId: String) = Unit

        override fun clear() = Unit
    }

    private class FakeEditorOptions(
        photos: List<Photo> = emptyList(),
    ) : RarityEditorOptions {
        override val manufacturers: StateFlow<List<Manufacturer>> =
            MutableStateFlow(emptyList())
        override val series: StateFlow<List<Series>> = MutableStateFlow(emptyList())
        override val photos: StateFlow<List<Photo>> = MutableStateFlow(photos)

        override fun onManufacturerSelected(id: String?) = Unit

        override fun loadPhotos(variantId: String?, exemplarId: String?) = Unit
    }

    private companion object {
        const val REQUIRES_SOURCE =
            "Para confirmar, registre uma fonte oficial, de distribuidor ou especializada."
    }
}
