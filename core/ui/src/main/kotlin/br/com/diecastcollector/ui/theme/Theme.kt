package br.com.diecastcollector.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

private val LightColors = lightColorScheme(
    primary = FlameRed,
    onPrimary = PureWhite,
    primaryContainer = HotOrangeLight,
    onPrimaryContainer = InkBlack,
    secondary = HotOrange,
    onSecondary = PureWhite,
    background = Chalk,
    onBackground = InkBlack,
    surface = PureWhite,
    onSurface = InkBlack,
    surfaceVariant = Chalk,
    onSurfaceVariant = MutedGrey,
    // Papéis que os componentes do Material 3 usam por padrão (cartão, barra de navegação,
    // indicador, contornos). Sem eles, o componente cai na paleta lavanda do Material 3 e
    // sai da identidade do app (FR-408, T414).
    surfaceBright = PureWhite,
    surfaceDim = Chalk,
    surfaceContainerLowest = PureWhite,
    surfaceContainerLow = PureWhite,
    surfaceContainer = Chalk,
    surfaceContainerHigh = PureWhite,
    surfaceContainerHighest = PureWhite,
    inverseSurface = InkBlack,
    inverseOnSurface = Chalk,
    outline = MutedGrey,
    outlineVariant = MutedGrey.copy(alpha = 0.4f),
    secondaryContainer = HotOrangeLight,
    onSecondaryContainer = InkBlack,
    tertiary = MutedGrey,
    onTertiary = PureWhite,
    errorContainer = Chalk,
    onErrorContainer = FlameRed,
)

private val DarkColors = darkColorScheme(
    primary = FlameRedDark,
    onPrimary = InkBlack,
    primaryContainer = FlameRed,
    onPrimaryContainer = PureWhite,
    secondary = HotOrangeLight,
    onSecondary = InkBlack,
    background = InkBlack,
    onBackground = Chalk,
    surface = Graphite,
    onSurface = Chalk,
    surfaceVariant = SmokyGrey,
    onSurfaceVariant = Chalk,
    // Mesmos papéis do modo claro, com os tokens escuros: cartão em grafite sobre o fundo
    // tinta, barra em grafite e contorno legível — nenhuma superfície lavanda (T414).
    surfaceBright = SmokyGrey,
    surfaceDim = InkBlack,
    surfaceContainerLowest = InkBlack,
    surfaceContainerLow = Graphite,
    surfaceContainer = Graphite,
    surfaceContainerHigh = SmokyGrey,
    surfaceContainerHighest = Graphite,
    inverseSurface = Chalk,
    inverseOnSurface = InkBlack,
    outline = MutedGrey,
    outlineVariant = SmokyGrey,
    secondaryContainer = SmokyGrey,
    onSecondaryContainer = Chalk,
    tertiary = MutedGrey,
    onTertiary = InkBlack,
    errorContainer = SmokyGrey,
    onErrorContainer = FlameRedDark,
)

/**
 * Cores de **opção selecionada**, separadas das cores de ação.
 *
 * O vermelho continua sendo a identidade de ação (Salvar, Excluir, Confirmar). Opções
 * marcadas — chips de condição, embalagem, fotos, filtros, categorias e seleção única —
 * usam o mesmo laranja nos dois temas, então a seleção nunca se confunde com um botão
 * principal e a cor não muda entre claro e escuro. Opção não marcada segue o contorno/cinza
 * do Material.
 */
@Immutable
public data class SelectionColors(
    public val container: Color,
    public val content: Color,
    public val unselectedContent: Color,
)

public val LocalSelectionColors: androidx.compose.runtime.ProvidableCompositionLocal<SelectionColors> =
    staticCompositionLocalOf { SelectionColors(HotOrange, InkBlack, MutedGrey) }

/** Cores de estado (sucesso e atenção), separadas das cores de ação e de seleção. */
@Immutable
public data class StatusColors(
    public val success: Color,
    public val warning: Color,
)

public val LocalStatusColors: androidx.compose.runtime.ProvidableCompositionLocal<StatusColors> =
    staticCompositionLocalOf { StatusColors(SuccessGreen, AlertAmber) }

/**
 * Tema do aplicativo (Spec 006).
 *
 * A resolução da aparência acontece só aqui: [ThemeMode.SYSTEM] consulta o tema do
 * Android (inclusive mudanças com o app aberto); [ThemeMode.LIGHT] e [ThemeMode.DARK]
 * prevalecem sobre ele. As únicas paletas são `LightColors` e `DarkColors` — não existe
 * segunda tabela de cores nem segunda função de tema (FR-405).
 *
 * Cores dinâmicas ficam desligadas de propósito: a identidade visual é parte do produto.
 * O padrão [ThemeMode.SYSTEM] mantém previews e testes existentes compilando sem mudança
 * (FR-429).
 */
@Composable
fun DiecastTheme(
    mode: ThemeMode = ThemeMode.SYSTEM,
    content: @Composable () -> Unit,
) {
    val darkTheme = mode.isDark(isSystemInDarkTheme())
    val selection = if (darkTheme) {
        SelectionColors(HotOrange, InkBlack, SelectionGrey)
    } else {
        SelectionColors(HotOrange, InkBlack, MutedGrey)
    }
    val status = if (darkTheme) {
        StatusColors(SuccessGreenDark, AlertAmberDark)
    } else {
        StatusColors(SuccessGreen, AlertAmber)
    }
    CompositionLocalProvider(
        LocalSelectionColors provides selection,
        LocalStatusColors provides status,
    ) {
        MaterialTheme(
            colorScheme = if (darkTheme) DarkColors else LightColors,
            typography = DiecastTypography,
            content = content,
        )
    }
}
