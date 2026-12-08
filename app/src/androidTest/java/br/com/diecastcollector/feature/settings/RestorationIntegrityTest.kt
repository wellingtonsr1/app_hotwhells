package br.com.diecastcollector.feature.settings

import androidx.compose.foundation.layout.Row
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import br.com.diecastcollector.domain.model.PhotoAngle
import br.com.diecastcollector.domain.model.PhotoIntegrity
import br.com.diecastcollector.feature.catalog.PhotoGrid
import br.com.diecastcollector.feature.catalog.PhotoTile
import br.com.diecastcollector.ui.components.ItemThumbnail
import br.com.diecastcollector.ui.theme.DiecastTheme
import java.io.File
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * T1719 (FR-007, FR-008, FR-009, FR-015, SC-002, SC-003, SC-007): a restauração
 * que trouxe o banco sem as fotos precisa aparecer como tal na miniatura, na galeria
 * e no aviso de restauração incompleta — sem confundir com «sem foto».
 *
 * Roda no aparelho, onde o Coil resolve o arquivo de verdade: o marcador só aparece
 * quando o arquivo referenciado não existe. Executado em API 26 e API 36.
 */
@RunWith(AndroidJUnit4::class)
public class RestorationIntegrityTest {

    @get:Rule
    public val composeRule = createComposeRule()

    private val context = InstrumentationRegistry.getInstrumentation().targetContext

    @Test
    public fun cartaoDeRestauracaoIncompletaMostraContagemEAcao() {
        var restored = false

        composeRule.setContent {
            DiecastTheme {
                PhotoMissingCard(
                    integrity = PhotoIntegrity(photos = 10, missing = 3),
                    onRestoreBackup = { restored = true },
                )
            }
        }

        composeRule.onNodeWithText("Restauração incompleta").assertIsDisplayed()
        composeRule
            .onNodeWithText("3 fotos do acervo não estão no aparelho", substring = true)
            .assertIsDisplayed()
        composeRule.onNodeWithText("Restaurar backup").performClick()

        assertTrue(restored)
    }

    @Test
    public fun cartaoSomeQuandoTodasAsFotosEstaoNoAparelho() {
        composeRule.setContent {
            DiecastTheme {
                PhotoMissingCard(
                    integrity = PhotoIntegrity(photos = 10, missing = 0),
                    onRestoreBackup = {},
                )
            }
        }

        composeRule.onNodeWithText("Restauração incompleta").assertDoesNotExist()
    }

    @Test
    public fun miniaturaDistingueFotoAusenteDeSemFoto() {
        val ausente = "restauracao/foto-fora-do-aparelho.jpg"

        composeRule.setContent {
            DiecastTheme {
                Row {
                    ItemThumbnail(photoPath = null, contentDescription = "Exemplar sem foto")
                    ItemThumbnail(photoPath = ausente, contentDescription = "Exemplar com foto")
                }
            }
        }

        val descricaoAusente = "Foto ausente — restaure o backup manual para recuperá-la"
        composeRule.onNodeWithContentDescription("Sem foto do carrinho").assertIsDisplayed()
        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule
                .onAllNodesWithContentDescription(descricaoAusente)
                .fetchSemanticsNodes()
                .isNotEmpty()
        }
        composeRule.onNodeWithContentDescription(descricaoAusente).assertIsDisplayed()
    }

    @Test
    public fun galeriaMarcaFotoAusenteComTextoProprio() {
        val ausente = File(context.filesDir, "restauracao/galeria-fora-do-aparelho.jpg")

        composeRule.setContent {
            DiecastTheme {
                PhotoGrid(
                    photos = listOf(
                        PhotoTile(
                            id = "p1",
                            angle = PhotoAngle.FRONT,
                            isPrimary = true,
                            source = ausente,
                        ),
                    ),
                    onAddPhotoBytes = { _, _ -> },
                    onSetPrimary = {},
                    onRemovePhoto = {},
                    onPermissionDenied = {},
                )
            }
        }

        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule
                .onAllNodesWithText("Foto ausente")
                .fetchSemanticsNodes()
                .isNotEmpty()
        }
        composeRule.onNodeWithText("Foto ausente").assertIsDisplayed()
        composeRule
            .onNodeWithContentDescription("Foto ausente — restaure o backup manual para recuperá-la")
            .assertIsDisplayed()
    }
}
