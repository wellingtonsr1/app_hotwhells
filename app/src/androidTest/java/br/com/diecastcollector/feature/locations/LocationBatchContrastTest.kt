package br.com.diecastcollector.feature.locations

import androidx.compose.material3.AlertDialogDefaults
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.surfaceColorAtElevation
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import br.com.diecastcollector.ContrastAssert
import br.com.diecastcollector.ui.theme.DiecastTheme
import br.com.diecastcollector.ui.theme.ThemeMode
import java.util.Locale
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * T082 (FR-852–FR-853; CA-827; NFR-811): contraste WCAG 2.1 dos textos e estados do modo de
 * seleção e do diálogo de confirmação, nos temas claro e escuro.
 *
 * Mede as cores reais dos componentes do Material 3 aplicados pela tela (Card da linha,
 * Checkbox, Surface da barra inferior com tonalElevation de 3 dp, Button e AlertDialog),
 * lidas dentro do [DiecastTheme] de cada tema. O cálculo é sobre as cores, não sobre as
 * capturas, como no [ContrastAssert] do projeto (T371, FR-326): é determinístico e não
 * depende de antialiasing. Limiares: texto normal ≥ 4,5:1; componente/indicador de estado
 * ≥ 3:1 (WCAG 1.4.11). O botão desabilitado («Mover 0 exemplares») é medido e registrado,
 * mas não tem mínimo: a WCAG 1.4.3 isenta componentes inativos.
 */
@RunWith(AndroidJUnit4::class)
class LocationBatchContrastTest {

    @get:Rule
    val composeRule = createComposeRule()

    private data class Medidas(
        val scheme: ColorScheme,
        val card: Color,
        val dialogContainer: Color,
        val dialogTitle: Color,
        val dialogText: Color,
        val checkboxChecked: Color,
        val checkboxCheckmark: Color,
        val checkboxUnchecked: Color,
        val buttonContainer: Color,
        val buttonContent: Color,
        val buttonDisabledContainer: Color,
        val buttonDisabledContent: Color,
        val bottomBar: Color,
    )

    @Test
    fun textosEEstadosDoModoDeSelecaoEConfirmacaoAtendemNosTemasClaroEEscuro() {
        var mode by mutableStateOf(ThemeMode.LIGHT)
        val coletadas = mutableMapOf<String, Medidas>()
        composeRule.setContent {
            DiecastTheme(mode = mode) {
                val scheme = MaterialTheme.colorScheme
                val button = ButtonDefaults.buttonColors()
                coletadas[mode.name] = Medidas(
                    scheme = scheme,
                    card = CardDefaults.cardColors().containerColor,
                    dialogContainer = AlertDialogDefaults.containerColor,
                    dialogTitle = AlertDialogDefaults.titleContentColor,
                    dialogText = AlertDialogDefaults.textContentColor,
                    // Cores padrão do Checkbox do Material 3: caixa marcada = primary,
                    // marca = onPrimary, contorno não marcado = onSurfaceVariant.
                    checkboxChecked = scheme.primary,
                    checkboxCheckmark = scheme.onPrimary,
                    checkboxUnchecked = scheme.onSurfaceVariant,
                    buttonContainer = button.containerColor,
                    buttonContent = button.contentColor,
                    buttonDisabledContainer = button.disabledContainerColor,
                    buttonDisabledContent = button.disabledContentColor,
                    bottomBar = scheme.surfaceColorAtElevation(3.dp),
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.runOnIdle { mode = ThemeMode.DARK }
        composeRule.waitForIdle()

        listOf("LIGHT" to "claro", "DARK" to "escuro").forEach { (chave, label) ->
            val m = requireNotNull(coletadas[chave]) { "Tema $chave não expôs as cores" }
            val s = m.scheme
            // Linha do exemplar no modo de seleção: Card preenchido com título (titleMedium,
            // onSurface), subtítulo (bodySmall, onSurfaceVariant) e Checkbox.
            medir("$label título da linha sobre o card", s.onSurface, m.card, 4.5)
            medir("$label subtítulo da linha sobre o card", s.onSurfaceVariant, m.card, 4.5)
            medir("$label contorno do checkbox não marcado", m.checkboxUnchecked, m.card, 3.0)
            medir("$label marca do checkbox selecionado", m.checkboxCheckmark, m.checkboxChecked, 3.0)
            // Barra inferior fixa (Surface com tonalElevation = 3 dp) e botão «Mover N».
            medir("$label contagem selecionada sobre a barra", s.onSurface, m.bottomBar, 4.5)
            medir("$label botão Mover habilitado", m.buttonContent, m.buttonContainer, 4.5)
            // Diálogo de confirmação (AlertDialog): título, corpo e botões de texto.
            medir("$label título do diálogo", m.dialogTitle, m.dialogContainer, 4.5)
            medir("$label texto do diálogo", m.dialogText, m.dialogContainer, 4.5)
            medir("$label botões do diálogo", s.primary, m.dialogContainer, 4.5)
            // Botão «Mover 0 exemplares» desabilitado: sem mínimo (WCAG 1.4.3, componente inativo).
            val containerDesabilitado = m.buttonDisabledContainer.compositeOver(m.bottomBar)
            val textoDesabilitado = m.buttonDisabledContent.compositeOver(containerDesabilitado)
            val razaoDesabilitado = ContrastAssert.ratio(textoDesabilitado, containerDesabilitado)
            println(
                String.format(
                    Locale.US,
                    "CONTRASTE: %s botão Mover desabilitado = %.2f:1 (isento: componente inativo, WCAG 1.4.3)",
                    label,
                    razaoDesabilitado,
                ),
            )
        }
    }

    private fun medir(descricao: String, frente: Color, fundo: Color, minimo: Double) {
        val razao = ContrastAssert.ratio(frente, fundo)
        println(
            String.format(Locale.US, "CONTRASTE: %s = %.2f:1 (mínimo %.1f:1)", descricao, razao, minimo),
        )
        ContrastAssert.assertContrast(descricao, frente, fundo, minimo)
    }
}
