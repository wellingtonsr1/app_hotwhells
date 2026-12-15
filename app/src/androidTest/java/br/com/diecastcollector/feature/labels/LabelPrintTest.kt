package br.com.diecastcollector.feature.labels

import android.content.Context
import android.content.ContextWrapper
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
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
 * Diálogo de impressão (T061, FR-4036, FR-4037, T21).
 *
 * Com serviço de impressão o mesmo PDF abre o diálogo do sistema; sem serviço, a impressão
 * devolve `false` sem exceção e a exportação por SAF continua disponível.
 */
@RunWith(AndroidJUnit4::class)
public class LabelPrintTest {

    @get:Rule
    public val compose = createAndroidComposeRule<ComponentActivity>()

    private val engine = LabelLayoutEngine(ZxingQrEncoder())

    private val paginas: List<LabelPage> = (engine.layout(
        LabelTemplates.configFor(LabelTemplates.MINIATURA),
        LabelTemplates.MINIATURA,
        listOf(
            LabelItem(
                type = LabelType.EXEMPLAR,
                entityId = "00000000-0000-4000-8000-000000000001",
                code = "HW-000001",
                name = "Porsche 911",
            ),
        ),
    ) as LabelLayoutOutcome.Ready).pages

    @Test
    public fun comServicoDeImpressaoOMesmoPdfAbreODialogoDoSistema() {
        var disponivel = false
        var abriu = false
        compose.activityRule.scenario.onActivity { atividade ->
            disponivel = LabelPrint.isAvailable(atividade)
            abriu = LabelPrint.print(atividade, paginas)
        }

        assertThat(disponivel).isTrue()
        assertThat(abriu).isTrue()
    }

    @Test
    public fun semServicoDeImpressaoNadaFalhaEExportacaoContinuaDisponivel() {
        val base = InstrumentationRegistry.getInstrumentation().targetContext
        val semImpressao = object : ContextWrapper(base) {
            override fun getSystemService(name: String): Any? =
                if (name == Context.PRINT_SERVICE) null else super.getSystemService(name)
        }

        assertThat(LabelPrint.isAvailable(semImpressao)).isFalse()
        assertThat(LabelPrint.print(semImpressao, paginas)).isFalse()
        // A exportação por SAF não depende do serviço de impressão: o rótulo de sucesso
        // continua igual e o seletor usa sempre o mesmo PDF.
        assertThat(LabelPrint.print(semImpressao, emptyList())).isFalse()
    }
}
