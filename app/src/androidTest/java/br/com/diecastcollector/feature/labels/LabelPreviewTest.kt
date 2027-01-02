package br.com.diecastcollector.feature.labels

import androidx.activity.ComponentActivity
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.dp
import androidx.core.graphics.Insets
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.test.ext.junit.runners.AndroidJUnit4
import br.com.diecastcollector.testing.WindowSizeFrame
import br.com.diecastcollector.ui.TestMeasures
import br.com.diecastcollector.ui.theme.DiecastTheme
import br.com.diecastcollector.ui.theme.ThemeMode
import br.com.diecastcollector.data.label.ZxingQrEncoder
import br.com.diecastcollector.domain.label.LabelItem
import br.com.diecastcollector.domain.label.LabelLayoutEngine
import br.com.diecastcollector.domain.label.LabelLayoutOutcome
import br.com.diecastcollector.domain.label.LabelPage
import br.com.diecastcollector.domain.label.LabelTemplates
import br.com.diecastcollector.domain.label.LabelType
import com.google.common.truth.Truth.assertThat
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Prévia do lote (T032, T16, SC-4006).
 *
 * A prévia mostra a mesma composição que o PDF exporta: a contagem de etiquetas e de páginas
 * tem de coincidir com o resultado do motor de layout.
 */
@RunWith(AndroidJUnit4::class)
public class LabelPreviewTest {

    @get:Rule
    public val compose = createAndroidComposeRule<ComponentActivity>()

    private val engine = LabelLayoutEngine(ZxingQrEncoder())

    private fun itens(quantidade: Int): List<LabelItem> = (1..quantidade).map { indice ->
        LabelItem(
            type = LabelType.EXEMPLAR,
            entityId = "00000000-0000-4000-8000-%012d".format(indice),
            code = "HW-%06d".format(indice),
            name = "Porsche 911 $indice",
        )
    }

    private fun paginas(itens: List<LabelItem>): List<LabelPage> {
        val config = LabelTemplates.configFor(LabelTemplates.MINIATURA)
        return (engine.layout(config, LabelTemplates.MINIATURA, itens) as LabelLayoutOutcome.Ready).pages
    }

    @Test
    public fun previaMostraAContagemIgualADoPdf() {
        val itens = itens(30)
        val paginas = paginas(itens)

        compose.setContent {
            LabelPreviewContent(
                pages = paginas,
                state = LabelsUiState(available = itens, selectedIds = itens.map { it.entityId }),
                onExport = {},
                onAdjust = {},
                onPageChange = {},
            )
        }

        assertThat(paginas).hasSize(2)
        compose.onNodeWithTag("labels_preview_summary").assertTextEquals("30 etiquetas · 2 páginas")
        compose.onNodeWithTag("labels_preview_page_1").assertExists()
    }

    @Test
    public fun trocaDePaginaMostraAProximaFolha() {
        val itens = itens(30)
        val paginas = paginas(itens)
        var pedida = 0

        compose.setContent {
            LabelPreviewContent(
                pages = paginas,
                state = LabelsUiState(
                    available = itens,
                    selectedIds = itens.map { it.entityId },
                    pageIndex = 0,
                ),
                onExport = {},
                onAdjust = {},
                onPageChange = { pedida = it },
            )
        }

        compose.onNodeWithTag("labels_next_page").performClick()

        assertThat(pedida).isEqualTo(1)
        compose.onNodeWithText("Página 1 de 2").assertExists()
    }

    @Test
    public fun ajustarVoltaSemPerderAConfiguracao() {
        val itens = itens(2)
        var voltou = false
        val config = LabelTemplates.configFor(LabelTemplates.MINIATURA).copy(marginMm = 8f)

        compose.setContent {
            LabelPreviewContent(
                pages = paginas(itens),
                state = LabelsUiState(
                    available = itens,
                    selectedIds = itens.map { it.entityId },
                    config = config,
                ),
                onExport = {},
                onAdjust = { voltou = true },
                onPageChange = {},
            )
        }

        compose.onNodeWithTag("labels_adjust").performClick()

        assertThat(voltou).isTrue()
        assertThat(config.marginMm).isWithin(0.01f).of(8f)
    }

    @Test
    public fun avisoDeTruncamentoApareceNaPrevia() {
        val itens = listOf(
            itens(1).single().copy(name = "Ferrari 250 GTO Berlinetta vermelha edição limitada 1962"),
        )
        val paginas = paginas(itens)

        assertThat(paginas.single().labels.single().truncations).isNotEmpty()

        compose.setContent {
            LabelPreviewContent(
                pages = paginas,
                state = LabelsUiState(available = itens, selectedIds = itens.map { it.entityId }),
                onExport = {},
                onAdjust = {},
                onPageChange = {},
            )
        }

        compose.onNodeWithTag("labels_truncation_warning").assertExists()
    }

    private fun fracaoDaCor(tag: String, cor: Color): Double {
        val mapa = compose.onNodeWithTag(tag).captureToImage().toPixelMap()
        var iguais = 0
        for (x in 0 until mapa.width) {
            for (y in 0 until mapa.height) {
                if (mapa[x, y] == cor) iguais++
            }
        }
        return iguais.toDouble() / (mapa.width * mapa.height)
    }

    @Test
    public fun previaTemUmSoBotaoPrincipalEAjustarSecundario() {
        val itens = itens(2)
        val paginas = paginas(itens)
        var principal = Color.Unspecified

        compose.setContent {
            DiecastTheme(mode = ThemeMode.LIGHT) {
                principal = MaterialTheme.colorScheme.primary
                LabelPreviewContent(
                    pages = paginas,
                    state = LabelsUiState(available = itens, selectedIds = itens.map { it.entityId }),
                    onExport = {},
                    onAdjust = {},
                    onPageChange = {},
                )
            }
        }
        compose.waitForIdle()

        assertThat(fracaoDaCor("labels_export", principal)).isGreaterThan(0.3)
        assertThat(fracaoDaCor("labels_adjust", principal)).isAtMost(0.3)
    }

    @Test
    public fun rotulosDasAcoesFicamEmUmaLinhaECabemNoBotao() {
        val itens = itens(2)
        val paginas = paginas(itens)

        compose.setContent {
            DiecastTheme(mode = ThemeMode.LIGHT) {
                WindowSizeFrame(width = 360.dp, height = 800.dp) {
                    LabelPreviewContent(
                        pages = paginas,
                        state = LabelsUiState(available = itens, selectedIds = itens.map { it.entityId }),
                        onExport = {},
                        onAdjust = {},
                        onPageChange = {},
                    )
                }
            }
        }

        listOf("Exportar PDF" to "labels_export", "Ajustar" to "labels_adjust").forEach { (rotulo, tag) ->
            val layouts = mutableListOf<TextLayoutResult>()
            compose.onNodeWithText(rotulo)
                .performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(layouts) }
            assertThat(layouts.single().lineCount).isEqualTo(1)

            val botao = compose.onNodeWithTag(tag).getUnclippedBoundsInRoot()
            val texto = compose.onNodeWithText(rotulo).getUnclippedBoundsInRoot()
            assertThat(texto.left.value).isAtLeast(botao.left.value)
            assertThat(texto.right.value).isAtMost(botao.right.value)
            assertThat(texto.top.value).isAtLeast(botao.top.value)
            assertThat(texto.bottom.value).isAtMost(botao.bottom.value)
        }
    }

    @Test
    public fun voltarDoTopoTemDescricaoESegueAjustar() {
        val itens = itens(2)
        val paginas = paginas(itens)
        var voltou = false

        compose.setContent {
            LabelPreviewContent(
                pages = paginas,
                state = LabelsUiState(available = itens, selectedIds = itens.map { it.entityId }),
                onExport = {},
                onAdjust = { voltou = true },
                onPageChange = {},
            )
        }

        compose.onNodeWithContentDescription("Voltar").assertExists().performClick()

        assertThat(voltou).isTrue()
    }

    @Test
    public fun cabecalhoFicaAbaixoDaBarraDeEstadoEmFonte200() {
        val itens = itens(2)
        val paginas = paginas(itens)
        val insetDp = 40

        compose.setContent {
            DiecastTheme(mode = ThemeMode.LIGHT) {
                WindowSizeFrame(width = 360.dp, height = 800.dp, fontScale = 2f) {
                    LabelPreviewContent(
                        pages = paginas,
                        state = LabelsUiState(available = itens, selectedIds = itens.map { it.entityId }),
                        onExport = {},
                        onAdjust = {},
                        onPageChange = {},
                    )
                }
            }
        }
        compose.waitForIdle()
        compose.runOnUiThread {
            val densidade = compose.activity.resources.displayMetrics.density
            val insets = WindowInsetsCompat.Builder()
                .setInsets(
                    WindowInsetsCompat.Type.statusBars(),
                    Insets.of(0, (insetDp * densidade).toInt(), 0, 0),
                )
                .build()
            ViewCompat.dispatchApplyWindowInsets(compose.activity.window.decorView, insets)
        }
        compose.waitForIdle()

        val titulo = compose.onNodeWithText("Prévia").getUnclippedBoundsInRoot()
        assertThat(titulo.top.value).isAtLeast(insetDp.toFloat())
    }

    @Test
    public fun folhaDaPreviaCabeNaAreaSemSobreporAsAcoes() {
        val itens = itens(30)
        val paginas = paginas(itens)

        compose.setContent {
            DiecastTheme(mode = ThemeMode.DARK) {
                WindowSizeFrame(width = 360.dp, height = 800.dp) {
                    LabelPreviewContent(
                        pages = paginas,
                        state = LabelsUiState(available = itens, selectedIds = itens.map { it.entityId }),
                        onExport = {},
                        onAdjust = {},
                        onPageChange = {},
                    )
                }
            }
        }
        compose.waitForIdle()

        val folha = compose.onNodeWithTag("labels_paper").getUnclippedBoundsInRoot()
        listOf("labels_previous_page", "labels_next_page", "labels_adjust", "labels_export").forEach { tag ->
            val acao = compose.onNodeWithTag(tag).getUnclippedBoundsInRoot()
            val sobrepoe = folha.left.value < acao.right.value && acao.left.value < folha.right.value &&
                folha.top.value < acao.bottom.value && acao.top.value < folha.bottom.value
            assertThat(sobrepoe).isFalse()
        }
        assertThat(folha.bottom.value).isAtMost(800f)
    }

    @Test
    public fun ajustarEExportarFicamEmUmaLinhaEm360Dp() {
        val itens = itens(30)
        val paginas = paginas(itens)

        compose.setContent {
            DiecastTheme(mode = ThemeMode.LIGHT) {
                WindowSizeFrame(width = 360.dp, height = 800.dp) {
                    LabelPreviewContent(
                        pages = paginas,
                        state = LabelsUiState(available = itens, selectedIds = itens.map { it.entityId }),
                        onExport = {},
                        onAdjust = {},
                        onPageChange = {},
                    )
                }
            }
        }
        compose.waitForIdle()

        val tags = listOf(
            "labels_previous_page",
            "labels_next_page",
            "labels_adjust",
            "labels_export",
        )
        val caixas = tags.associateWith { compose.onNodeWithTag(it).getUnclippedBoundsInRoot() }
        listOf("labels_adjust", "labels_export").forEach { tag ->
            val caixa = caixas.getValue(tag)
            assertThat(caixa.top.value).isWithin(1f).of(caixas.getValue("labels_adjust").top.value)
            assertThat(caixa.left.value).isAtLeast(0f)
            assertThat(caixa.right.value).isAtMost(360f)
        }
        val pagina = compose.onNodeWithTag("labels_page_label").getUnclippedBoundsInRoot()
        listOf("labels_previous_page", "labels_next_page").forEach { tag ->
            val seta = caixas.getValue(tag)
            assertThat(seta.top.value).isAtMost(pagina.bottom.value)
            assertThat(seta.bottom.value).isAtLeast(pagina.top.value)
        }
    }

    @Test
    public fun grupoDeAcoesQuebraEmLinhasSemSobreporEm360Dp() {
        val itens = itens(30)
        val paginas = paginas(itens)

        compose.setContent {
            DiecastTheme(mode = ThemeMode.LIGHT) {
                WindowSizeFrame(width = 360.dp, height = 800.dp, fontScale = 2f) {
                    LabelPreviewContent(
                        pages = paginas,
                        state = LabelsUiState(available = itens, selectedIds = itens.map { it.entityId }),
                        onExport = {},
                        onAdjust = {},
                        onPageChange = {},
                    )
                }
            }
        }

        val tags = listOf(
            "labels_previous_page",
            "labels_next_page",
            "labels_adjust",
            "labels_export",
        )
        tags.forEach { tag ->
            compose.onNodeWithTag(tag).assertIsDisplayed()
            TestMeasures.assertTouchTarget(tag, compose.onNodeWithTag(tag))
        }
        val caixas = tags.associateWith { compose.onNodeWithTag(it).getUnclippedBoundsInRoot() }
        val ajustar = caixas.getValue("labels_adjust")
        val exportar = caixas.getValue("labels_export")
        // Sem espaço, o grupo quebra: «Exportar PDF» desce para a linha seguinte.
        assertThat(exportar.top.value).isAtLeast(ajustar.bottom.value - 1f)
        for (i in tags.indices) {
            for (j in i + 1 until tags.size) {
                val a = caixas.getValue(tags[i])
                val b = caixas.getValue(tags[j])
                val sobrepoe = a.left.value < b.right.value && b.left.value < a.right.value &&
                    a.top.value < b.bottom.value && b.top.value < a.bottom.value
                assertThat(sobrepoe).isFalse()
            }
        }
    }
}
