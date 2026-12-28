package br.com.diecastcollector.feature.catalog

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.dp
import androidx.core.content.IntentCompat
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import br.com.diecastcollector.R
import br.com.diecastcollector.domain.model.Condition
import br.com.diecastcollector.domain.model.ExemplarFicha
import br.com.diecastcollector.domain.model.ExemplarStatus
import br.com.diecastcollector.domain.model.FichaField
import br.com.diecastcollector.domain.model.FichaFile
import br.com.diecastcollector.domain.model.FichaFormat
import br.com.diecastcollector.domain.model.FichaOptions
import br.com.diecastcollector.domain.model.FichaPhoto
import br.com.diecastcollector.domain.model.IsoDate
import br.com.diecastcollector.domain.model.MoneyCents
import br.com.diecastcollector.domain.model.PhotoAngle
import br.com.diecastcollector.ui.UiMessage
import br.com.diecastcollector.ui.theme.DiecastTheme
import com.google.common.truth.Truth.assertThat
import java.io.File
import java.time.LocalDate
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Fluxo de compartilhamento da ficha (spec 037, T015/T024/T029).
 *
 * A folha recebe um estado controlado pelo teste e devolve o `FichaFile` pelo callback
 * `onShare` — o seletor real do Android não abre. O launcher é testado pelo `Intent` e
 * pela leitura do URI do `FileProvider`.
 */
@RunWith(AndroidJUnit4::class)
class FichaShareSheetTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val fichasDir: File get() = File(context.cacheDir, "fichas")

    private fun ficha(
        photos: List<FichaPhoto> = listOf(
            FichaPhoto("p1", PhotoAngle.FRONT, "photos/p1.jpg", isPrimary = true),
        ),
        withExtras: Boolean = true,
    ): ExemplarFicha = ExemplarFicha(
        exemplarId = "11111111-1111-1111-1111-111111111111",
        internalCode = "HW-0001",
        condition = Condition.LOOSE,
        manufacturerName = "Hot Wheels",
        modelName = "Twin Mill",
        variantName = "Azul",
        releaseYear = 2020,
        locationPath = "Estante › Prateleira 2".takeIf { withExtras },
        notes = "Caixa original".takeIf { withExtras },
        acquisitionDate = IsoDate(LocalDate.of(2026, 5, 10)).takeIf { withExtras },
        purchaseTotal = MoneyCents(12345).takeIf { withExtras },
        estimatedValue = MoneyCents(20000).takeIf { withExtras },
        estimatedDate = IsoDate(LocalDate.of(2026, 11, 1)).takeIf { withExtras },
        estimatedSource = "Colecionador".takeIf { withExtras },
        photos = photos,
    )

    private fun detailState(loading: Boolean = false, notFound: Boolean = false) =
        ExemplarDetailUiState(
            exemplarId = "e1",
            internalCode = "HW-000001",
            status = ExemplarStatus.OWNED,
            condition = Condition.SEALED,
            originalCondition = Condition.SEALED,
            loading = loading,
            notFound = notFound,
        )

    @Test
    fun barraDoDetalheMostraCompartilharForaDeLoadingENotFound() {
        var opened = 0
        var state by mutableStateOf(detailState())
        composeRule.setContent {
            DiecastTheme {
                ExemplarDetailContent(
                    state = state,
                    contentPadding = PaddingValues(0.dp),
                    onOpenShare = { opened++ },
                )
            }
        }

        val action = composeRule.onNodeWithTag(FichaTags.SHARE_ACTION)
        action.assertIsDisplayed().assertHasClickAction()
        composeRule.onNodeWithText("Compartilhar").assertExists()
        action.performClick()
        assertThat(opened).isEqualTo(1)

        composeRule.runOnUiThread { state = detailState(loading = true) }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag(FichaTags.SHARE_ACTION).assertDoesNotExist()

        composeRule.runOnUiThread { state = detailState(notFound = true) }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag(FichaTags.SHARE_ACTION).assertDoesNotExist()
    }

    @Test
    fun folhaAbreComPadraoSeguroECamposDisponiveis() {
        val state = FichaShareUiState(
            open = true,
            ficha = ficha(),
            availableFields = setOf(
                FichaField.LOCATION,
                FichaField.NOTES,
                FichaField.ACQUISITION_DATE,
                FichaField.PURCHASE_PRICE,
                FichaField.ESTIMATED_VALUE,
            ),
        )
        composeRule.setContent {
            DiecastTheme {
                FichaShareSheet(
                    state = state,
                    onToggleField = {},
                    onSelectFormat = {},
                    onGenerate = {},
                    onCancel = {},
                    onRetry = {},
                )
            }
        }

        composeRule.onNodeWithTag(FichaTags.SHEET).assertIsDisplayed()
        composeRule.onNodeWithText("Compartilhar ficha").assertExists()
        composeRule.onNodeWithText("Ficha de Hot Wheels · Twin Mill · Azul").assertExists()
        composeRule.onNodeWithTag(FichaTags.ALWAYS).assertExists()

        // Todos os opcionais começam desmarcados.
        FichaField.entries.forEach { field ->
            composeRule.onNodeWithTag("${FichaTags.OPTIONAL_PREFIX}${field.name}")
                .performScrollTo()
                .assertIsOff()
        }
        composeRule.onNodeWithTag("${FichaTags.FORMAT_PREFIX}PDF")
            .performScrollTo()
            .assertIsSelected()
        composeRule.onNodeWithText(
            "Valores financeiros, localização, notas e data de aquisição só entram se você marcar acima.",
        ).performScrollTo().assertExists()
    }

    @Test
    fun opcionaisSemDadoNaoAparecemENaoMostramAvisoSemFotos() {
        val state = FichaShareUiState(
            open = true,
            ficha = ficha(photos = emptyList(), withExtras = false),
            availableFields = emptySet(),
        )
        composeRule.setContent {
            DiecastTheme {
                FichaShareSheet(
                    state = state,
                    onToggleField = {},
                    onSelectFormat = {},
                    onGenerate = {},
                    onCancel = {},
                    onRetry = {},
                )
            }
        }

        composeRule.onNodeWithTag(FichaTags.NO_PHOTOS).assertExists()
        composeRule.onNodeWithText("Este exemplar não tem fotos. A ficha será gerada sem fotos.")
            .assertExists()
        FichaField.entries.forEach { field ->
            composeRule.onNodeWithTag("${FichaTags.OPTIONAL_PREFIX}${field.name}")
                .assertDoesNotExist()
        }
    }

    @Test
    fun marcarOpcaoEescolherImagemAtualizaOestado() {
        var state by mutableStateOf(
            FichaShareUiState(
                open = true,
                ficha = ficha(),
                availableFields = FichaField.entries.toSet(),
            ),
        )
        composeRule.setContent {
            DiecastTheme {
                FichaShareSheet(
                    state = state,
                    onToggleField = { field ->
                        val enabled = state.options.enabledFields
                        val next = if (field in enabled) enabled - field else enabled + field
                        state = state.copy(options = state.options.copy(enabledFields = next))
                    },
                    onSelectFormat = { format ->
                        state = state.copy(options = state.options.copy(format = format))
                    },
                    onGenerate = {},
                    onCancel = {},
                    onRetry = {},
                )
            }
        }

        val location = composeRule.onNodeWithTag("${FichaTags.OPTIONAL_PREFIX}LOCATION")
            .performScrollTo()
        location.performClick()
        composeRule.waitForIdle()
        assertThat(state.options.enabledFields).contains(FichaField.LOCATION)
        composeRule.onNodeWithTag("${FichaTags.OPTIONAL_PREFIX}LOCATION").assertIsOn()

        composeRule.onNodeWithTag("${FichaTags.FORMAT_PREFIX}IMAGE").performScrollTo().performClick()
        composeRule.waitForIdle()
        assertThat(state.options.format).isEqualTo(FichaFormat.IMAGE)
        composeRule.onNodeWithTag("${FichaTags.FORMAT_PREFIX}IMAGE").assertIsSelected()
        composeRule.onNodeWithTag("${FichaTags.FORMAT_PREFIX}PDF").assertIsNotSelected()
    }

    @Test
    fun confirmarEntregaArquivoExistenteComMimeEscolhidoECancelarNaoEntrega() {
        var state by mutableStateOf(
            FichaShareUiState(
                open = true,
                ficha = ficha(),
                options = FichaOptions(format = FichaFormat.IMAGE),
            ),
        )
        var shared: FichaFile? = null
        var cancelled = 0
        composeRule.setContent {
            DiecastTheme {
                FichaShareSheet(
                    state = state,
                    onToggleField = {},
                    onSelectFormat = {},
                    onGenerate = {
                        fichasDir.mkdirs()
                        val format = state.options.format
                        val file = File(fichasDir, if (format == FichaFormat.PDF) "ficha-HW-0001.pdf" else "ficha-HW-0001.png")
                        file.writeBytes(byteArrayOf(1, 2, 3))
                        state = state.copy(
                            shareEvent = FichaShareEvent(
                                FichaFile(
                                    file = file,
                                    mimeType = if (format == FichaFormat.PDF) "application/pdf" else "image/png",
                                    displayName = file.name,
                                ),
                            ),
                        )
                    },
                    onCancel = {
                        cancelled++
                        state = FichaShareUiState()
                    },
                    onRetry = {},
                    onShareHandled = { state = state.copy(shareEvent = null) },
                    onShare = { shared = it },
                )
            }
        }

        composeRule.onNodeWithTag(FichaTags.GENERATE).performClick()
        composeRule.waitForIdle()

        val delivered = shared
        assertThat(delivered).isNotNull()
        assertThat(delivered!!.mimeType).isEqualTo("image/png")
        assertThat(delivered.displayName).isEqualTo("ficha-HW-0001.png")
        assertThat(delivered.file.isFile).isTrue()
        assertThat(state.shareEvent).isNull()

        composeRule.onNodeWithTag(FichaTags.CANCEL).performClick()
        composeRule.waitForIdle()
        assertThat(cancelled).isEqualTo(1)
        assertThat(state.open).isFalse()
        composeRule.onNodeWithTag(FichaTags.SHEET).assertDoesNotExist()
    }

    @Test
    fun erroMostraMensagemETentarDeNovo() {
        var retried = 0
        val state = FichaShareUiState(
            open = true,
            loading = false,
            ficha = ficha(),
            error = UiMessage(R.string.ficha_error_generate),
            errorKind = FichaShareErrorKind.GENERATE,
        )
        composeRule.setContent {
            DiecastTheme {
                FichaShareSheet(
                    state = state,
                    onToggleField = {},
                    onSelectFormat = {},
                    onGenerate = {},
                    onCancel = {},
                    onRetry = { retried++ },
                )
            }
        }

        composeRule.onNodeWithText("Não foi possível gerar a ficha. Tente de novo.")
            .assertIsDisplayed()
        composeRule.onNodeWithTag(FichaTags.RETRY).assertIsDisplayed().performClick()
        assertThat(retried).isEqualTo(1)
    }

    @Test
    fun launcherMontaIntentComUriDoFileProviderELeOsBytes() {
        try {
            fichasDir.mkdirs()
            val file = File(fichasDir, "ficha-HW-0001.pdf")
            val payload = "%PDF-1.4 teste".toByteArray()
            file.writeBytes(payload)
            val fichaFile = FichaFile(file, "application/pdf", file.name)

            val intent = FichaShareLauncher.buildShareIntent(context, fichaFile)

            assertThat(intent.action).isEqualTo(Intent.ACTION_SEND)
            assertThat(intent.type).isEqualTo("application/pdf")
            assertThat(intent.flags and Intent.FLAG_GRANT_READ_URI_PERMISSION)
                .isNotEqualTo(0)
            val uri = IntentCompat.getParcelableExtra(intent, Intent.EXTRA_STREAM, Uri::class.java)
            assertThat(uri).isNotNull()
            assertThat(uri!!.authority).endsWith(".fileprovider")
            val read = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            assertThat(read).isEqualTo(payload)
        } finally {
            fichasDir.deleteRecursively()
        }
    }
}
