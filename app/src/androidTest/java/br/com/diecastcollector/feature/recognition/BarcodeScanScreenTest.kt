package br.com.diecastcollector.feature.recognition

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.PackageManager
import android.os.Looper
import androidx.activity.compose.LocalActivityResultRegistryOwner
import androidx.activity.result.ActivityResultRegistry
import androidx.activity.result.ActivityResultRegistryOwner
import androidx.activity.result.contract.ActivityResultContract
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.app.ActivityOptionsCompat
import androidx.test.platform.app.InstrumentationRegistry
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import br.com.diecastcollector.domain.error.DomainResult
import br.com.diecastcollector.domain.model.Condition
import br.com.diecastcollector.domain.model.ExemplarStatus
import br.com.diecastcollector.domain.model.RecognitionSource
import br.com.diecastcollector.domain.model.SearchFilterOptions
import br.com.diecastcollector.domain.model.SearchFilters
import br.com.diecastcollector.domain.model.SearchResultItem
import br.com.diecastcollector.domain.recognition.RecognitionApplication
import br.com.diecastcollector.domain.recognition.RecognitionField
import br.com.diecastcollector.domain.recognition.RecognitionInput
import br.com.diecastcollector.domain.recognition.RecognitionProposal
import br.com.diecastcollector.diagnostic.NoopOperationTracker
import br.com.diecastcollector.domain.recognition.RecognitionProvider
import br.com.diecastcollector.domain.recognition.RecognitionSuggestion
import br.com.diecastcollector.domain.repository.RecognitionRepository
import br.com.diecastcollector.domain.repository.SearchRepository
import br.com.diecastcollector.domain.usecase.CatalogMatch
import br.com.diecastcollector.domain.usecase.FindCatalogMatchesUseCase
import br.com.diecastcollector.domain.usecase.RecordRecognitionResultUseCase
import br.com.diecastcollector.testing.WindowSizeFrame
import br.com.diecastcollector.testing.WindowSizeFrameTags
import br.com.diecastcollector.ui.theme.DiecastTheme
import androidx.compose.ui.unit.dp
import java.io.ByteArrayInputStream
import java.io.IOException
import java.io.InputStream
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicReference
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/** T128 — correspondência com origem, ausência com cadastro manual e câmera negada (FR-108–113). */
class BarcodeScanScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val proposal = RecognitionProposal.of(
        source = RecognitionSource.BARCODE,
        provider = "mlkit-barcode",
        rawValue = "HKC25",
        suggestions = listOf(
            RecognitionSuggestion(RecognitionField.CODE, "HKC25", 1.0),
        ),
    )

    private val matches = listOf(
        CatalogMatch(
            variantId = "var-1",
            exemplarId = "ex-1",
            modelName = "Twin Mill",
            manufacturerName = "Hot Wheels",
            seriesName = "Car Culture",
            releaseYear = 2024,
            manufacturerCode = "HKC25",
            confidence = 1.0,
            matchedFields = listOf(RecognitionField.CODE),
        ),
        CatalogMatch(
            variantId = "var-2",
            exemplarId = "ex-2",
            modelName = "Bone Shaker",
            manufacturerName = "Hot Wheels",
            seriesName = null,
            releaseYear = 2020,
            manufacturerCode = "HKC25",
            confidence = 0.8,
            matchedFields = listOf(RecognitionField.CODE),
        ),
    )

    @Test
    fun correspondenciaMostraDadosEUsaAVarianteEscolhida() {
        var usedVariant: String? = null
        var selectedExemplarId by mutableStateOf("ex-1")
        composeRule.setContent {
            DiecastTheme {
                BarcodeScanContent(
                    state = RecognitionViewModel.State(
                        proposal = proposal,
                        matches = matches,
                        selectedExemplarId = selectedExemplarId,
                    ),
                    cameraDenied = false,
                    onBack = {},
                    onTypedCodeChange = {},
                    onReadTypedCode = {},
                    onUseCamera = {},
                    onReview = {},
                    onSaveReading = {},
                    onSelectMatch = { selectedExemplarId = it },
                    onUseVariant = { usedVariant = it },
                    onCreateManual = {},
                    onDismissFailure = {},
                )
            }
        }
        composeRule.waitForIdle()

        // Correspondência mostra os dados e a origem do catálogo local (FR-110).
        composeRule.onNodeWithText("Hot Wheels · Twin Mill").assertIsDisplayed()
        composeRule.onNodeWithText("Car Culture · 2024 · HKC25").assertIsDisplayed()

        composeRule.onNodeWithText("Hot Wheels · Bone Shaker").performClick()
        composeRule.onNodeWithText("Adicionar exemplar desta variante").performClick()

        assertEquals("var-2", usedVariant)
    }

    /**
     * T363 (VII.14): em 360 dp com fonte 200% o valor longo não espreme o rótulo nem sai da
     * moldura; as ações de revisão continuam inteiras.
     */
    @Test
    fun correspondenciaLongaCabeEm360ComFonteDobrada() {
        composeRule.setContent {
            DiecastTheme {
                WindowSizeFrame(width = 360.dp, fontScale = 2f) {
                    BarcodeScanContent(
                        state = RecognitionViewModel.State(
                            typedCode = "7891234567890123456789",
                            proposal = proposal,
                            matches = matches,
                            selectedExemplarId = "ex-1",
                        ),
                        cameraDenied = false,
                        onBack = {},
                        onTypedCodeChange = {},
                        onReadTypedCode = {},
                        onUseCamera = {},
                        onReview = {},
                        onSaveReading = {},
                        onSelectMatch = {},
                        onUseVariant = {},
                        onCreateManual = {},
                        onDismissFailure = {},
                    )
                }
            }
        }

        composeRule.onNodeWithText("Adicionar exemplar desta variante").assertExists()
        val frame = composeRule.onNodeWithTag(WindowSizeFrameTags.FRAME)
            .getUnclippedBoundsInRoot()
        val valor = composeRule.onNodeWithText("7891234567890123456789", substring = true)
            .getUnclippedBoundsInRoot()
        assertTrue(
            "Valor saiu da moldura: ${valor.left}..${valor.right}",
            valor.left.value >= frame.left.value - 1f &&
                valor.right.value <= frame.right.value + 1f,
        )
        val rotulo = composeRule.onNodeWithText("Hot Wheels · Twin Mill").getUnclippedBoundsInRoot()
        assertTrue(
            "Rótulo saiu da moldura: ${rotulo.left}..${rotulo.right}",
            rotulo.left.value >= frame.left.value - 1f &&
                rotulo.right.value <= frame.right.value + 1f,
        )
    }

    @Test
    fun codigoSemCorrespondenciaOfereceCadastroManualComOCodigoLido() {
        var createdWith: String? = null
        composeRule.setContent {
            DiecastTheme {
                BarcodeScanContent(
                    state = RecognitionViewModel.State(proposal = proposal),
                    cameraDenied = false,
                    onBack = {},
                    onTypedCodeChange = {},
                    onReadTypedCode = {},
                    onUseCamera = {},
                    onReview = {},
                    onSaveReading = {},
                    onSelectMatch = {},
                    onUseVariant = {},
                    onCreateManual = { createdWith = it },
                    onDismissFailure = {},
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithText("Nenhuma correspondência no catálogo.").assertIsDisplayed()
        composeRule.onNodeWithText("Cadastrar manualmente").performClick()

        assertEquals("HKC25", createdWith)
    }

    @Test
    fun leituraDeImagemMostraIndicadorEErroLocal() {
        composeRule.setContent {
            DiecastTheme {
                BarcodeScanContent(
                    state = RecognitionViewModel.State(typedCode = "HKC25"),
                    cameraDenied = false,
                    reading = true,
                    readFailed = false,
                    onBack = {},
                    onTypedCodeChange = {},
                    onReadTypedCode = {},
                    onUseCamera = {},
                    onReview = {},
                    onSaveReading = {},
                    onSelectMatch = {},
                    onUseVariant = {},
                    onCreateManual = {},
                    onDismissFailure = {},
                )
            }
        }

        composeRule.onNodeWithText("Lendo imagem…").assertIsDisplayed()
        composeRule.onNodeWithText("Ler código digitado").assertIsNotEnabled()
    }

    @Test
    fun falhaAoLerImagemTemMensagemPropriaSemFalhaDeReconhecimento() {
        composeRule.setContent {
            DiecastTheme {
                BarcodeScanContent(
                    state = RecognitionViewModel.State(typedCode = "HKC25"),
                    cameraDenied = false,
                    reading = false,
                    readFailed = true,
                    onBack = {},
                    onTypedCodeChange = {},
                    onReadTypedCode = {},
                    onUseCamera = {},
                    onReview = {},
                    onSaveReading = {},
                    onSelectMatch = {},
                    onUseVariant = {},
                    onCreateManual = {},
                    onDismissFailure = {},
                )
            }
        }

        composeRule.onNodeWithText("Não foi possível ler a imagem", substring = true)
            .assertIsDisplayed()
        composeRule.onNodeWithText("Ler código digitado").assertIsEnabled()
    }

    /**
     * T632/SC-607: a leitura pela câmera acontece fora da main, mostra o indicador local e
     * entrega os bytes lidos ao ViewModel.
     */
    @Test
    fun leituraDaCameraCarregaForaDaMainEEntregaBytesAoViewModel() {
        val provider = RecordingProvider()
        val viewModel = recognitionViewModel(provider)
        val release = CountDownLatch(1)
        val readThread = AtomicReference<Thread>()
        val bytes = byteArrayOf(1, 2, 3, 4, 5)

        composeRule.setContent {
            DiecastTheme {
                ScannerHost(
                    openImageStream = {
                        readThread.set(Thread.currentThread())
                        release.await(TIMEOUT_MS, TimeUnit.MILLISECONDS)
                        ByteArrayInputStream(bytes)
                    },
                ) {
                    BarcodeScanScreen(
                        onBack = {},
                        onUseVariant = {},
                        onCreateManual = {},
                        openImageStream = it,
                        viewModel = viewModel,
                    )
                }
            }
        }

        composeRule.onNodeWithText("Usar câmera").performClick()
        composeRule.waitUntil(TIMEOUT_MS) {
            composeRule.onAllNodesWithText("Lendo imagem…").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Ler código digitado").assertIsNotEnabled()

        assertNotNull("a leitura nem chegou a acontecer", readThread.get())
        assertFalse(
            "a imagem foi lida na main thread",
            readThread.get() === Looper.getMainLooper().thread,
        )

        release.countDown()
        composeRule.waitUntil(TIMEOUT_MS) { provider.images.size == 1 }
        assertTrue(provider.images.single().contentEquals(bytes))
        composeRule.waitUntil(TIMEOUT_MS) {
            composeRule.onAllNodesWithText("Lendo imagem…").fetchSemanticsNodes().isEmpty()
        }
    }

    /** T632: falha de leitura não chega ao ViewModel e mostra a mensagem própria da leitura. */
    @Test
    fun falhaDaCameraNaoChegaAoViewModelEMostraMensagem() {
        val provider = RecordingProvider()
        val viewModel = recognitionViewModel(provider)

        composeRule.setContent {
            DiecastTheme {
                ScannerHost(openImageStream = { throw IOException("origem sumiu") }) { reader ->
                    BarcodeScanScreen(
                        onBack = {},
                        onUseVariant = {},
                        onCreateManual = {},
                        openImageStream = reader,
                        viewModel = viewModel,
                    )
                }
            }
        }

        composeRule.onNodeWithText("Usar câmera").performClick()
        composeRule.waitUntil(TIMEOUT_MS) {
            composeRule.onAllNodesWithText("Não foi possível ler a imagem", substring = true)
                .fetchSemanticsNodes().isNotEmpty()
        }

        assertTrue(provider.images.isEmpty())
        composeRule.onNodeWithText("Usar câmera").assertIsEnabled()
    }

    @Test
    fun cameraNegadaMantemOCodigoDigitadoUtilizavel() {
        composeRule.setContent {
            DiecastTheme {
                BarcodeScanContent(
                    state = RecognitionViewModel.State(typedCode = "HKC25"),
                    cameraDenied = true,
                    onBack = {},
                    onTypedCodeChange = {},
                    onReadTypedCode = {},
                    onUseCamera = {},
                    onReview = {},
                    onSaveReading = {},
                    onSelectMatch = {},
                    onUseVariant = {},
                    onCreateManual = {},
                    onDismissFailure = {},
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithText("Sem permissão de câmera", substring = true)
            .assertIsDisplayed()
        composeRule.onNodeWithText("Ler código digitado").assertIsDisplayed()
    }

    /** Injeta a permissão concedida e o resultado da câmera, sem tocar no estado do aparelho. */
    @Composable
    private fun ScannerHost(
        openImageStream: (android.net.Uri) -> InputStream?,
        content: @Composable ((android.net.Uri) -> InputStream?) -> Unit,
    ) {
        val base = InstrumentationRegistry.getInstrumentation().targetContext
        CompositionLocalProvider(
            LocalContext provides PermissionContext(base, granted = true),
            LocalActivityResultRegistryOwner provides RegistryOwner(FakeCameraRegistry()),
        ) {
            content(openImageStream)
        }
    }

    private fun recognitionViewModel(provider: RecordingProvider): RecognitionViewModel =
        RecognitionViewModel(
            barcodeProvider = provider,
            findCatalogMatches = FindCatalogMatchesUseCase(EmptySearchRepository()),
            recordRecognitionResult = RecordRecognitionResultUseCase(NoopRecognitionRepository()),
            operations = NoopOperationTracker,
        )

    private class RecordingProvider : RecognitionProvider {
        override val source: RecognitionSource = RecognitionSource.BARCODE
        val images: MutableList<ByteArray> = mutableListOf()

        override suspend fun recognize(input: RecognitionInput): RecognitionProposal {
            if (input is RecognitionInput.Image) images += input.bytes
            return RecognitionProposal.unidentified(source, "fake")
        }
    }

    private class EmptySearchRepository : SearchRepository {
        override fun observeResults(filters: SearchFilters): Flow<List<SearchResultItem>> =
            flowOf(emptyList())

        override fun observeOptions(): Flow<SearchFilterOptions> = flowOf(SearchFilterOptions())

        override suspend fun variantIds(query: String, limit: Int): List<String> = emptyList()

        override suspend fun rebuild(): DomainResult<Unit> = Result.success(Unit)
    }

    private class NoopRecognitionRepository : RecognitionRepository {
        override suspend fun record(
            proposal: RecognitionProposal,
            applied: RecognitionApplication,
            exemplarId: String?,
            draftId: String?,
        ): String = "rec-1"
    }

    private class PermissionContext(
        base: Context,
        granted: Boolean,
    ) : ContextWrapper(base) {
        private val answer: Int =
            if (granted) PackageManager.PERMISSION_GRANTED else PackageManager.PERMISSION_DENIED

        override fun checkSelfPermission(permission: String): Int = answer

        override fun checkPermission(permission: String, pid: Int, uid: Int): Int = answer
    }

    private class RegistryOwner(
        private val registry: ActivityResultRegistry,
    ) : ActivityResultRegistryOwner {
        override val activityResultRegistry: ActivityResultRegistry get() = registry
    }

    private class FakeCameraRegistry : ActivityResultRegistry() {
        override fun <I, O> onLaunch(
            requestCode: Int,
            contract: ActivityResultContract<I, O>,
            input: I,
            options: ActivityOptionsCompat?,
        ) {
            dispatchResult(requestCode, contract.parseResult(Activity.RESULT_OK, null))
        }
    }

    private companion object {
        const val TIMEOUT_MS = 10_000L
    }
}
