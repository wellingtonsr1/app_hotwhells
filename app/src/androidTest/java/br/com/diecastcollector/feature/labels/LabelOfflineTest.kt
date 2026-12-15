package br.com.diecastcollector.feature.labels

import android.content.pm.PackageManager
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import br.com.diecastcollector.data.label.ZxingQrEncoder
import br.com.diecastcollector.domain.label.LabelItem
import br.com.diecastcollector.domain.label.LabelLayoutEngine
import br.com.diecastcollector.domain.label.LabelLayoutOutcome
import br.com.diecastcollector.domain.label.LabelTemplates
import br.com.diecastcollector.domain.label.LabelType
import br.com.diecastcollector.ui.theme.DiecastTheme
import com.google.common.truth.Truth.assertThat
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Fluxo offline (T053, T22, FR-4042, NFR-4001).
 *
 * O app não declara permissão de internet; gerar, pré-visualizar, exportar e ler não pedem
 * rede nem permissão nova (só a câmera, já usada pelo código de barras).
 */
@RunWith(AndroidJUnit4::class)
public class LabelOfflineTest {

    @get:Rule
    public val compose = createComposeRule()

    private val engine = LabelLayoutEngine(ZxingQrEncoder())

    private val item = LabelItem(
        type = LabelType.EXEMPLAR,
        entityId = "00000000-0000-4000-8000-000000000001",
        code = "HW-000001",
        name = "Porsche 911",
    )

    @Test
    public fun manifestNaoDeclaraInternetNemNovaPermissao() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val info = context.packageManager.getPackageInfo(
            context.packageName,
            PackageManager.GET_PERMISSIONS,
        )
        val permissões = info.requestedPermissions?.toList().orEmpty()

        assertThat(permissões).doesNotContain("android.permission.INTERNET")
        assertThat(permissões).doesNotContain("android.permission.ACCESS_NETWORK_STATE")
        assertThat(permissões).containsAtLeast(
            "android.permission.CAMERA",
            "android.permission.FOREGROUND_SERVICE",
        )
    }

    @Test
    public fun selecaoFuncionaSemRede() {
        compose.setContent {
            DiecastTheme {
                LabelSelectionContent(
                    state = LabelsUiState(available = listOf(item), selectedIds = listOf(item.entityId)),
                    onToggle = {},
                    onCopiesChange = { _, _ -> },
                    onPreview = {},
                    onBack = {},
                )
            }
        }
        compose.onNodeWithTag("labels_total").assertExists()
    }

    @Test
    public fun previaFuncionaSemRede() {
        val paginas = (engine.layout(
            LabelTemplates.configFor(LabelTemplates.MINIATURA),
            LabelTemplates.MINIATURA,
            listOf(item),
        ) as LabelLayoutOutcome.Ready).pages

        compose.setContent {
            DiecastTheme {
                LabelPreviewContent(
                    pages = paginas,
                    state = LabelsUiState(available = listOf(item), selectedIds = listOf(item.entityId)),
                    onExport = {},
                    onAdjust = {},
                    onPageChange = {},
                )
            }
        }
        compose.onNodeWithTag("labels_preview_summary").assertExists()
        assertThat(paginas.single().labels).hasSize(1)
    }

    @Test
    public fun leituraFuncionaSemRede() {
        compose.setContent {
            DiecastTheme {
                LabelScanContent(
                    state = LabelScanUiState(text = "HW-000001"),
                    onTextChange = {},
                    onRead = {},
                    onOpenExemplar = {},
                    onOpenLocation = {},
                    onBack = {},
                )
            }
        }
        compose.onNodeWithTag("scan_field").assertExists()
    }
}
