package br.com.diecastcollector.feature.catalog

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.os.Looper
import androidx.activity.compose.LocalActivityResultRegistryOwner
import androidx.activity.result.ActivityResultRegistry
import androidx.activity.result.ActivityResultRegistryOwner
import androidx.activity.result.contract.ActivityResultContract
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.app.ActivityOptionsCompat
import androidx.test.platform.app.InstrumentationRegistry
import br.com.diecastcollector.domain.model.PhotoAngle
import br.com.diecastcollector.testing.WindowSizeFrame
import br.com.diecastcollector.ui.theme.DiecastTheme
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.FileOutputStream
import java.io.IOException
import java.io.InputStream
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicReference
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/**
 * Captura pela câmera e recusa de permissão (T045 - US2, FR-020, FR-108).
 *
 * A câmera é outro aplicativo e a permissão é estado do aparelho: mudá-la com `pm grant` /
 * `pm revoke` faz o ActivityManager matar o processo da instrumentação
 * (`Killing ...: permissions revoked`). Por isso o teste injeta as duas bordas que o código
 * de produção usa — a resposta de `checkSelfPermission` (via `LocalContext`) e o resultado
 * dos launchers (via `LocalActivityResultRegistryOwner`) — e não toca no estado do aparelho.
 *
 * O caminho da galeria está coberto pelo `CreateCatalogEntryScreenTest`, que percorre o
 * cadastro completo com uma foto escolhida no Photo Picker.
 */
class PhotoCaptureTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun recusaDePermissaoAvisaATelaSemEntregarBytes() {
        val denied = AtomicInteger()
        val received = AtomicInteger()

        setContent(
            permissionGranted = false,
            registry = FakeCameraRegistry(granted = false),
            onBytes = { _, _ -> received.incrementAndGet() },
            onDenied = { denied.incrementAndGet() },
        )

        composeRule.onNodeWithText("Câmera").performClick()

        composeRule.waitUntil(TIMEOUT_MS) { denied.get() == 1 }
        assertEquals(0, received.get())
    }

    @Test
    fun capturaPelaCameraEntregaOsBytesDoArquivoTemporario() {
        val received = AtomicInteger()
        var bytes: ByteArray = ByteArray(0)
        var angle: PhotoAngle? = null

        setContent(
            permissionGranted = true,
            registry = FakeCameraRegistry(granted = true),
            onBytes = { photo, photoAngle ->
                bytes = photo
                angle = photoAngle
                received.incrementAndGet()
            },
            onDenied = {},
        )

        composeRule.onNodeWithText("Câmera").performClick()

        // A revisão é obrigatória: só depois de uma escolha a foto é associada (FR-201).
        composeRule.waitUntil(TIMEOUT_MS) {
            composeRule.onAllNodesWithText("Salvar sem editar").fetchSemanticsNodes().isNotEmpty()
        }
        assertEquals(0, received.get())
        composeRule.onNodeWithText("Salvar sem editar").performClick()

        composeRule.waitUntil(TIMEOUT_MS) { received.get() == 1 }
        assertTrue("A captura chegou vazia", bytes.isNotEmpty())
        assertEquals(PhotoAngle.BACK, angle)
    }

    @Test
    fun cancelarNaRevisaoDescartaACaptura() {
        val received = AtomicInteger()

        setContent(
            permissionGranted = true,
            registry = FakeCameraRegistry(granted = true),
            onBytes = { _, _ -> received.incrementAndGet() },
            onDenied = {},
        )

        composeRule.onNodeWithText("Câmera").performClick()
        composeRule.waitUntil(TIMEOUT_MS) {
            composeRule.onAllNodesWithText("Cancelar").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Cancelar").performClick()

        composeRule.waitForIdle()
        assertEquals(0, received.get())
    }

    /** T631/SC-607: a leitura dos bytes acontece fora da main thread. */
    @Test
    fun leituraDaImagemAconteceForaDaMainThread() {
        val readThread = AtomicReference<Thread>()
        val received = AtomicInteger()

        setContent(
            permissionGranted = true,
            registry = FakeCameraRegistry(granted = true),
            onBytes = { _, _ -> received.incrementAndGet() },
            onDenied = {},
            openImageStream = {
                readThread.set(Thread.currentThread())
                ByteArrayInputStream(jpegBytes())
            },
        )

        composeRule.onNodeWithText("Câmera").performClick()
        composeRule.waitUntil(TIMEOUT_MS) {
            composeRule.onAllNodesWithText("Salvar sem editar").fetchSemanticsNodes().isNotEmpty()
        }

        assertNotNull("a leitura nem chegou a acontecer", readThread.get())
        assertFalse(
            "a imagem foi lida na main thread",
            readThread.get() === Looper.getMainLooper().thread,
        )
        composeRule.onNodeWithText("Salvar sem editar").performClick()
        composeRule.waitUntil(TIMEOUT_MS) { received.get() == 1 }
    }

    /** T631: enquanto os bytes são lidos, o indicador aparece e os botões ficam travados. */
    @Test
    fun indicadorDeCarregamentoApareceDuranteALeituraEDesaparece() {
        val release = CountDownLatch(1)
        val received = AtomicInteger()

        setContent(
            permissionGranted = true,
            registry = FakeCameraRegistry(granted = true),
            onBytes = { _, _ -> received.incrementAndGet() },
            onDenied = {},
            openImageStream = {
                release.await(TIMEOUT_MS, TimeUnit.MILLISECONDS)
                ByteArrayInputStream(jpegBytes())
            },
        )

        composeRule.onNodeWithText("Câmera").performClick()
        composeRule.waitUntil(TIMEOUT_MS) {
            composeRule.onAllNodesWithText("Lendo imagem…").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Galeria").assertIsNotEnabled()
        composeRule.onNodeWithText("Câmera").assertIsNotEnabled()

        release.countDown()

        composeRule.waitUntil(TIMEOUT_MS) {
            composeRule.onAllNodesWithText("Salvar sem editar").fetchSemanticsNodes().isNotEmpty()
        }
        assertEquals(
            0,
            composeRule.onAllNodesWithText("Lendo imagem…").fetchSemanticsNodes().size,
        )
        composeRule.onNodeWithText("Salvar sem editar").performClick()
        composeRule.waitUntil(TIMEOUT_MS) { received.get() == 1 }
    }

    /** T631: falha de leitura vira mensagem própria, sem revisão vazia e com botões de volta. */
    @Test
    fun falhaDeLeituraMostraMensagemENaoAbreARevisao() {
        val received = AtomicInteger()

        setContent(
            permissionGranted = true,
            registry = FakeCameraRegistry(granted = true),
            onBytes = { _, _ -> received.incrementAndGet() },
            onDenied = {},
            openImageStream = { throw IOException("origem sumiu") },
        )

        composeRule.onNodeWithText("Câmera").performClick()
        composeRule.waitUntil(TIMEOUT_MS) {
            composeRule.onAllNodesWithText("Não foi possível ler a imagem", substring = true)
                .fetchSemanticsNodes().isNotEmpty()
        }

        assertEquals(
            0,
            composeRule.onAllNodesWithText("Salvar sem editar").fetchSemanticsNodes().size,
        )
        composeRule.onNodeWithText("Câmera").assertIsEnabled()
        composeRule.onNodeWithText("Galeria").assertIsEnabled()
        assertEquals(0, received.get())
    }

    /**
     * T370/FR-315: em janela estreita com fonte 200% os botões empilham em vez de cortar.
     *
     * A largura de 240 dp é a de uma janela compacta dividida; nela o rótulo medido na fonte
     * atual mais o padding não cabe duas vezes na mesma linha.
     */
    @Test
    fun botoesDeCapturaEmpilhamEmJanelaEstreitaComFonteDobrada() {
        setContent(
            permissionGranted = true,
            registry = FakeCameraRegistry(granted = true),
            onBytes = { _, _ -> },
            onDenied = {},
            width = 240.dp,
            fontScale = 2f,
        )

        val gallery = composeRule.onNodeWithText("Galeria").getUnclippedBoundsInRoot()
        val camera = composeRule.onNodeWithText("Câmera").getUnclippedBoundsInRoot()

        assertTrue(
            "Esperava Câmera abaixo de Galeria, mas ficou em ${camera.top} × ${gallery.bottom}",
            camera.top.value >= gallery.bottom.value - 1f,
        )
        assertTrue("Galeria saiu da janela: ${gallery.right}", gallery.right.value <= 241f)
        assertTrue("Câmera saiu da janela: ${camera.right}", camera.right.value <= 241f)
    }

    @Test
    fun botoesDeCapturaFicamLadoALadoEmJanelaExpandida() {
        setContent(
            permissionGranted = true,
            registry = FakeCameraRegistry(granted = true),
            onBytes = { _, _ -> },
            onDenied = {},
            width = 700.dp,
        )

        val gallery = composeRule.onNodeWithText("Galeria").getUnclippedBoundsInRoot()
        val camera = composeRule.onNodeWithText("Câmera").getUnclippedBoundsInRoot()

        assertTrue(
            "Esperava os dois botões na mesma linha: ${gallery.right} e ${camera.left}",
            camera.left.value >= gallery.right.value - 1f,
        )
    }

    /** T370/FR-315: em 360 dp com fonte 200% os dois rótulos continuam inteiros na tela. */
    @Test
    fun rotulosDeCapturaCabemEm360ComFonteDobrada() {
        setContent(
            permissionGranted = true,
            registry = FakeCameraRegistry(granted = true),
            onBytes = { _, _ -> },
            onDenied = {},
            width = 360.dp,
            fontScale = 2f,
        )

        listOf("Galeria", "Câmera").forEach { label ->
            composeRule.onNodeWithText(label).assertIsDisplayed()
            val bounds = composeRule.onNodeWithText(label).getUnclippedBoundsInRoot()
            assertTrue("$label saiu da tela: ${bounds.right}", bounds.right.value <= 361f)
        }
    }

    private fun setContent(
        permissionGranted: Boolean,
        registry: FakeCameraRegistry,
        onBytes: (ByteArray, PhotoAngle) -> Unit,
        onDenied: () -> Unit,
        openImageStream: ((android.net.Uri) -> InputStream?)? = null,
        width: Dp = 360.dp,
        fontScale: Float = 1f,
    ) {
        val base = InstrumentationRegistry.getInstrumentation().targetContext
        composeRule.setContent {
            DiecastTheme {
                WindowSizeFrame(width = width, fontScale = fontScale) {
                    CompositionLocalProvider(
                        LocalContext provides PermissionContext(base, permissionGranted),
                        LocalActivityResultRegistryOwner provides RegistryOwner(registry),
                    ) {
                        PhotoCaptureActions(
                            selectedAngle = PhotoAngle.BACK,
                            onPhotoBytesReceived = onBytes,
                            onPermissionDenied = onDenied,
                            openImageStream = openImageStream,
                        )
                    }
                }
            }
        }
    }

    /** Contexto real, com só a resposta de permissão trocada. */
    private class PermissionContext(
        base: Context,
        private val granted: Boolean,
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

    /**
     * Registro falso: a permissão devolve sempre o que o teste mandou e a captura devolve
     * sucesso depois de preencher o arquivo temporário que o app acabou de criar — é dele
     * que `PhotoCaptureActions` lê os bytes (`contentResolver.openInputStream`).
     */
    private class FakeCameraRegistry(
        private val granted: Boolean,
    ) : ActivityResultRegistry() {

        override fun <I, O> onLaunch(
            requestCode: Int,
            contract: ActivityResultContract<I, O>,
            input: I,
            options: ActivityOptionsCompat?,
        ) {
            when (contract) {
                is ActivityResultContracts.TakePicture -> {
                    fillPendingCaptureFile()
                    dispatchResult(requestCode, contract.parseResult(Activity.RESULT_OK, null))
                }

                else -> {
                    val resultCode = if (granted) Activity.RESULT_OK else Activity.RESULT_CANCELED
                    dispatchResult(requestCode, contract.parseResult(resultCode, null))
                }
            }
        }

        private fun fillPendingCaptureFile() {
            val context = InstrumentationRegistry.getInstrumentation().targetContext
            context.cacheDir
                .listFiles { file -> file.name.startsWith("camera_capture_") }
                ?.maxByOrNull { it.lastModified() }
                ?.let { file ->
                    FileOutputStream(file).use { it.write(PhotoCaptureTest.jpegBytes()) }
                }
        }
    }

    private companion object {
        const val TIMEOUT_MS = 10_000L

        fun jpegBytes(): ByteArray {
            val bitmap = Bitmap.createBitmap(64, 64, Bitmap.Config.ARGB_8888)
            Canvas(bitmap).drawColor(Color.BLUE)
            val stream = ByteArrayOutputStream()
            bitmap.compress(Bitmap.CompressFormat.JPEG, 90, stream)
            bitmap.recycle()
            return stream.toByteArray()
        }
    }
}
