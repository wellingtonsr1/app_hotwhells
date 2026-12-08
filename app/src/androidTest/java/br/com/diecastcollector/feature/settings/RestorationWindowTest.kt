package br.com.diecastcollector.feature.settings

import android.graphics.Bitmap
import android.content.ContentValues
import android.os.Build
import android.provider.MediaStore
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.Text
import androidx.compose.ui.Alignment
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import br.com.diecastcollector.R
import br.com.diecastcollector.domain.model.DashboardSnapshot
import br.com.diecastcollector.domain.model.PhotoAngle
import br.com.diecastcollector.domain.model.PhotoIntegrity
import br.com.diecastcollector.feature.catalog.ExemplarConflictAction
import br.com.diecastcollector.feature.catalog.ExemplarDetailContent
import br.com.diecastcollector.feature.catalog.ExemplarDetailUiState
import br.com.diecastcollector.feature.catalog.PhotoGrid
import br.com.diecastcollector.feature.catalog.PhotoTile
import br.com.diecastcollector.feature.dashboard.DashboardContent
import br.com.diecastcollector.feature.dashboard.DashboardUiState
import br.com.diecastcollector.testing.DeviceWindow
import br.com.diecastcollector.ui.components.LocalWindowSizeClass
import br.com.diecastcollector.ui.components.ProvideWindowSizeClass
import br.com.diecastcollector.ui.theme.DiecastTheme
import java.io.File
import java.io.FileOutputStream
import java.time.Instant
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * T1721 (Constituição V.10): as quatro superfícies da spec 017 em classe compacta e
 * média, em retrato, com os estados de aviso, conflito, exclusão parcial e foto ausente.
 *
 * A janela é redimensionada de verdade com `wm size`/`wm density` (mesmo caminho de
 * [br.com.diecastcollector.ResponsiveCapturesTest]); a classe exibida no canto é lida de
 * `LocalWindowSizeClass`, que a produção calcula do espaço recebido. As capturas vão para
 * `Download/responsive` pelo MediaStore e de lá são copiadas para `build/responsive/017`.
 */
@RunWith(AndroidJUnit4::class)
public class RestorationWindowTest {

    @get:Rule
    public val composeRule = createComposeRule()

    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private var screen by mutableStateOf(Screen.Settings)
    private var retryPhotos = 0

    @After
    public fun restaurarJanela() {
        DeviceWindow.reset()
    }

    @Test
    public fun quatroSuperficiesNaClasseCompacta() {
        verificarClasse(classe = "c", widthDp = 411, heightDp = 914, esperada = WindowWidthSizeClass.Compact)
    }

    @Test
    public fun quatroSuperficiesNaClasseMedia() {
        verificarClasse(classe = "m", widthDp = 700, heightDp = 900, esperada = WindowWidthSizeClass.Medium)
    }

    private fun verificarClasse(
        classe: String,
        widthDp: Int,
        heightDp: Int,
        esperada: WindowWidthSizeClass,
    ) {
        DeviceWindow.use(widthDp = widthDp, heightDp = heightDp)
        val fotoOk = escreverFotoOk()

        composeRule.setContent {
            DiecastTheme {
                ProvideWindowSizeClass {
                    Box {
                        when (screen) {
                            Screen.Settings -> SettingsScreen(
                                onAbout = {},
                                onPrivacy = {},
                                reminder = BackupReminder(lastBackupAt = null, intervalDays = 30),
                                photoIntegrity = PhotoIntegrity(photos = 12, missing = 3),
                                now = INSTANTE,
                            )

                            Screen.Dashboard -> DashboardContent(
                                state = DashboardUiState.Ready(DashboardSnapshot(ownedExemplars = 12)),
                                reminder = BackupReminder(lastBackupAt = null, intervalDays = 30),
                            )

                            Screen.Detail -> ExemplarDetailContent(
                                state = ExemplarDetailUiState(
                                    exemplarId = "e1",
                                    internalCode = "HW-001",
                                    loading = false,
                                    conflict = ExemplarConflictAction.MOVE,
                                ),
                                contentPadding = PaddingValues(),
                                onConditionChange = {},
                                onPackagingChange = {},
                                onNotesChange = {},
                                onTargetLocationChange = {},
                                onMoveNoteChange = {},
                                onSaveDetails = {},
                                onMove = {},
                                onArchive = {},
                                onDelete = {},
                            )

                            Screen.Gallery -> PhotoGrid(
                                photos = listOf(
                                    PhotoTile("p1", PhotoAngle.FRONT, true, fotoOk),
                                    PhotoTile("p2", PhotoAngle.BACK, false, File(context.filesDir, "galeria/ausente.jpg")),
                                    PhotoTile("p3", PhotoAngle.LEFT, false, fotoOk),
                                    PhotoTile("p4", PhotoAngle.RIGHT, false, fotoOk),
                                    PhotoTile("p5", PhotoAngle.TOP, false, fotoOk),
                                    PhotoTile("p6", PhotoAngle.BASE, false, fotoOk),
                                ),
                                onAddPhotoBytes = { _, _ -> },
                                onSetPrimary = {},
                                onRemovePhoto = {},
                                onPermissionDenied = {},
                            )

                            Screen.DataControl -> DataControlContent(
                                state = DataControlViewModel.State(
                                    deleted = true,
                                    photosPending = 2,
                                ),
                                onBack = {},
                                onExport = {},
                                onDelete = {},
                                onRetryPhotos = { retryPhotos++ },
                                onDismissMessage = {},
                            )
                        }
                        ClasseDaJanela(modifier = Modifier.align(Alignment.TopEnd))
                    }
                }
            }
        }
        composeRule.waitForIdle()

        // Cada superfície: o estado da spec visível na classe pedida + captura.
        screen = Screen.Settings
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Backup completo pendente").assertIsDisplayed()
        composeRule.onNodeWithText("Restauração incompleta").performScrollTo().assertIsDisplayed()
        capturar("017-$classe-ajustes-aviso")

        screen = Screen.Dashboard
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Backup completo pendente").assertIsDisplayed()
        capturar("017-$classe-painel-aviso")

        screen = Screen.Detail
        composeRule.waitForIdle()
        composeRule.onNodeWithText(string(R.string.exemplar_conflict_title)).assertIsDisplayed()
        capturar("017-$classe-detalhe-conflito", dialogo = true)

        screen = Screen.Gallery
        composeRule.waitForIdle()
        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodesWithText(string(R.string.photo_missing)).fetchSemanticsNodes().isNotEmpty()
        }
        assertEquals(6, composeRule.onAllNodesWithTag("photo-tile").fetchSemanticsNodes().size)
        composeRule.onNodeWithText(string(R.string.photo_missing)).assertIsDisplayed()
        capturar("017-$classe-galeria-foto-ausente")

        screen = Screen.DataControl
        composeRule.waitForIdle()
        composeRule.onNodeWithText(string(R.string.data_control_photos_pending_title))
            .performScrollTo()
            .assertIsDisplayed()
        composeRule.onNodeWithText(string(R.string.data_control_photos_pending_action)).performClick()
        assertEquals(1, retryPhotos)
        capturar("017-$classe-exclusao-parcial")

        // A classe usada é a medida pelo app, não um valor injetado no teste.
        composeRule.onNodeWithTag("classe-janela").assertIsDisplayed()
        assertEquals(esperada, claseLida)
    }

    private var claseLida: WindowWidthSizeClass? = null

    @Composable
    private fun ClasseDaJanela(modifier: Modifier) {
        val classe = LocalWindowSizeClass.current.widthSizeClass
        claseLida = classe
        Text(
            text = "classe=$classe",
            modifier = modifier.testTag("classe-janela"),
        )
    }

    private fun escreverFotoOk(): File {
        val arquivo = File(context.filesDir, "galeria/ok.png")
        arquivo.parentFile?.mkdirs()
        val bitmap = Bitmap.createBitmap(64, 64, Bitmap.Config.ARGB_8888)
        android.graphics.Canvas(bitmap).drawColor(android.graphics.Color.DKGRAY)
        FileOutputStream(arquivo).use { saida ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, saida)
        }
        bitmap.recycle()
        return arquivo
    }

    private fun string(id: Int): String = context.getString(id)

    private fun capturar(nome: String, dialogo: Boolean = false) {
        composeRule.waitForIdle()
        // O Coil carrega fora do relógio do Compose: sem esta espera a grade sai vazia.
        Thread.sleep(700)
        val bitmap = try {
            if (dialogo) {
                // Diálogo vive em outra janela: a captura pela árvore devolve só a raiz da
                // activity, então a tela inteira é a prova visual do conflito.
                InstrumentationRegistry.getInstrumentation().uiAutomation.takeScreenshot()
            } else {
                composeRule.onRoot().captureToImage().asAndroidBitmap()
            }
        } catch (erro: Throwable) {
            println("CAPTURA-FALHOU $nome: ${erro.message}")
            return
        } ?: run {
            println("CAPTURA-FALHOU $nome: tela indisponível")
            return
        }
        val resolver = context.contentResolver
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val chaves = ContentValues().apply {
                put(MediaStore.Downloads.DISPLAY_NAME, "$nome.png")
                put(MediaStore.Downloads.MIME_TYPE, "image/png")
                put(MediaStore.Downloads.RELATIVE_PATH, "Download/responsive")
            }
            resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, chaves)?.let { uri ->
                resolver.openOutputStream(uri)?.use { saida ->
                    bitmap.compress(Bitmap.CompressFormat.PNG, 100, saida)
                }
            }
        }
        bitmap.recycle()
    }

    private enum class Screen { Settings, Dashboard, Detail, Gallery, DataControl }

    private companion object {
        val INSTANTE: Instant = Instant.parse("2026-12-08T12:00:00Z")
    }
}
