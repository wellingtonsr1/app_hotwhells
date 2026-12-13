package br.com.diecastcollector.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.dp
import androidx.test.platform.app.InstrumentationRegistry
import br.com.diecastcollector.R
import br.com.diecastcollector.domain.model.ExemplarStatus
import br.com.diecastcollector.feature.catalog.ExemplarDetailContent
import br.com.diecastcollector.feature.catalog.ExemplarDetailUiState
import br.com.diecastcollector.ui.components.ActionComponent
import br.com.diecastcollector.ui.components.ActionEmphasis
import br.com.diecastcollector.ui.components.AppActionButton
import br.com.diecastcollector.ui.components.resolveActionStyle
import br.com.diecastcollector.ui.theme.DiecastTheme
import br.com.diecastcollector.ui.theme.ThemeMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/**
 * Peso da ação principal (SPEC 022, T015/T016 — FR-4004/FR-4005).
 *
 * A ação que conclui a operação é a única preenchida do bloco e é o mesmo componente em
 * formulário, folha e detalhe. A conferência é por pixel: o fundo do botão principal tem
 * a cor `primary` do tema; o das alternativas fica transparente no contorno.
 */
class PrimaryActionTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val strings: android.content.res.Resources
        get() = InstrumentationRegistry.getInstrumentation().targetContext.resources

    private var corPrincipal: Color = Color.Unspecified

    /** A tela em teste rola: o nó medido tem de estar na janela. */
    private var rolavel = false

    /** Renderiza [conteudo] no tema claro e guarda a cor `primary` do tema. */
    private fun comTemaClaro(conteudo: @Composable () -> Unit) {
        composeRule.setContent {
            DiecastTheme(mode = ThemeMode.LIGHT) {
                corPrincipal = MaterialTheme.colorScheme.primary
                conteudo()
            }
        }
        composeRule.waitForIdle()
    }

    /** Fração dos pixels do botão que têm exatamente [cor]. */
    private fun fracaoDeCor(rotulo: String, cor: Color): Double {
        // Numa tela com rolagem o botão precisa estar visível para ser desenhado.
        if (rolavel) {
            composeRule.onNodeWithText(rotulo).performScrollTo()
            composeRule.waitForIdle()
        }
        val mapa = composeRule.onNodeWithText(rotulo).captureToImage().toPixelMap()
        var iguais = 0
        for (x in 0 until mapa.width) {
            for (y in 0 until mapa.height) {
                if (mapa[x, y] == cor) iguais++
            }
        }
        return iguais.toDouble() / (mapa.width * mapa.height)
    }

    @Test
    fun detalheDoExemplarTemUmaAcaoPrincipalPreenchida() {
        rolavel = true
        comTemaClaro {
            ExemplarDetailContent(
                state = ExemplarDetailUiState(
                    exemplarId = "e1",
                    internalCode = "HW-000001",
                    status = ExemplarStatus.OWNED,
                    loading = false,
                ),
                contentPadding = PaddingValues(0.dp),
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
        }

        val salvar = strings.getString(R.string.exemplar_save)

        // O botão de salvar do bloco de detalhes é preenchido com a cor principal.
        assertTrue(
            "Salvar sem fundo primary: ${fracaoDeCor(salvar, corPrincipal)}",
            fracaoDeCor(salvar, corPrincipal) > 0.3,
        )

        // Arquivar e excluir ficam com contorno: nenhum fundo preenchido.
        listOf(
            strings.getString(R.string.exemplar_archive),
            strings.getString(R.string.exemplar_delete),
        ).forEach { rotulo ->
            assertFalse(
                "$rotulo preenchido como principal",
                fracaoDeCor(rotulo, corPrincipal) > 0.3,
            )
        }
    }

    @Test
    fun salvarUsaOMesmoComponenteEmFormularioFolhaEDetalhe() {
        val rotulos = listOf(
            strings.getString(R.string.variant_form_save),
            strings.getString(R.string.exemplar_save),
            strings.getString(R.string.locations_save),
        )

        comTemaClaro {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                rotulos.forEach { rotulo ->
                    AppActionButton(
                        label = rotulo,
                        emphasis = ActionEmphasis.PRIMARY,
                        onClick = {},
                        modifier = Modifier.size(width = 150.dp, height = 48.dp),
                    )
                }
            }
        }

        rotulos.forEach { rotulo ->
            assertTrue(
                "$rotulo sem fundo primary",
                fracaoDeCor(rotulo, corPrincipal) > 0.3,
            )
        }
        assertEquals(
            ActionComponent.FILLED,
            resolveActionStyle(ActionEmphasis.PRIMARY).component,
        )
    }

    @Test
    fun blocoComPrincipalEAuxiliaresTemUmaSoPreenchida() {
        comTemaClaro {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AppActionButton(
                    label = "Aplicar",
                    emphasis = ActionEmphasis.PRIMARY,
                    onClick = {},
                    modifier = Modifier.size(width = 120.dp, height = 48.dp),
                )
                AppActionButton(
                    label = "Revisar",
                    emphasis = ActionEmphasis.SECONDARY,
                    onClick = {},
                    modifier = Modifier.size(width = 120.dp, height = 48.dp),
                )
            }
        }

        assertTrue(fracaoDeCor("Aplicar", corPrincipal) > 0.3)
        assertFalse(fracaoDeCor("Revisar", corPrincipal) > 0.3)
    }
}
