package br.com.diecastcollector.ui.components

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Categoria de uma ação da interface (SPEC 022, FR-4001…FR-4008).
 *
 * É a única entrada para escolher o peso visual: a tela diz **o que** a ação é, o
 * componente decide **como** ela aparece. Isso evita estilo copiado por tela (FR-4024).
 */
public enum class ActionEmphasis {
    /** Conclui a operação da tela. No máximo uma por bloco (FR-4004). */
    PRIMARY,

    /** Exclui, remove, desiste ou arquiva. Nunca preenchida (FR-4007). */
    DESTRUCTIVE,

    /** Alternativa com corpo de botão. */
    SECONDARY,

    /** Ação principal de um item (cartão ou linha). */
    CONTEXTUAL,

    /** Baixa ênfase: só dentro de bloco que já mostra outra ação ou na barra de diálogo (FR-4003). */
    TERTIARY,
}

/**
 * Padrão de apresentação do botão (SPEC 022, seção 16 — FR-4042).
 *
 * O compacto cabe dentro de cartões, linhas e itens de lista: mesma altura, padding menor.
 * O convencional mantém o peso de ação principal de formulário, tela, folha e diálogo.
 * A largura nunca vem daqui: o botão cresce com o próprio rótulo (FR-4041).
 */
public enum class ActionPresentation {
    COMPACT,
    CONVENTIONAL,
}

/**
 * Medidas do padrão de ação.
 *
 * Ficam no componente para que nenhuma tela defina padding ou altura de botão (FR-4051).
 */
public object AppActionDefaults {
    /** Altura do botão convencional e área de toque mínima (FR-4019, FR-4049). */
    public val MinHeight: Dp = 48.dp

    /** Área de toque do padrão compacto: vale mesmo com a cápsula menor (FR-4053). */
    public val TouchTarget: Dp = 48.dp

    /** Altura visível da cápsula compacta (FR-4053). */
    public val CompactVisibleHeight: Dp = 36.dp

    /** Padding horizontal do padrão compacto (FR-4043). */
    public val CompactHorizontalPadding: Dp = 12.dp

    /** Padding vertical do padrão compacto; a altura visível vem de [CompactVisibleHeight]. */
    public val CompactVerticalPadding: Dp = 4.dp

    /** Espaço entre botões vizinhos, que separa as áreas de toque (FR-4020, FR-4046). */
    public val Spacing: Dp = 8.dp
}

/** Componente do Material 3 que representa a categoria. */
public enum class ActionComponent {
    FILLED,
    OUTLINED,
    TONAL,
    TEXT,
}

/** Papel de cor do tema usado em um estilo. Nenhuma cor fixa (NFR-402). */
public enum class ActionColorRole {
    PRIMARY,
    ON_PRIMARY,
    SECONDARY_CONTAINER,
    ON_SECONDARY_CONTAINER,
    ON_SURFACE,
    ERROR,
    TRANSPARENT,
}

/** Combinação aprovada de componente e papéis de cor para uma categoria. */
public data class ActionStyle(
    public val component: ActionComponent,
    public val labelRole: ActionColorRole,
    public val containerRole: ActionColorRole,
)

/**
 * Traduz a categoria no estilo aprovado no contrato de UI (§1).
 *
 * Função pura, sem Compose: pode ser verificada em teste de JVM.
 */
public fun resolveActionStyle(emphasis: ActionEmphasis): ActionStyle = when (emphasis) {
    ActionEmphasis.PRIMARY -> ActionStyle(
        component = ActionComponent.FILLED,
        labelRole = ActionColorRole.ON_PRIMARY,
        containerRole = ActionColorRole.PRIMARY,
    )

    ActionEmphasis.DESTRUCTIVE -> ActionStyle(
        component = ActionComponent.OUTLINED,
        labelRole = ActionColorRole.ERROR,
        containerRole = ActionColorRole.TRANSPARENT,
    )

    ActionEmphasis.SECONDARY -> ActionStyle(
        component = ActionComponent.OUTLINED,
        labelRole = ActionColorRole.ON_SURFACE,
        containerRole = ActionColorRole.TRANSPARENT,
    )

    ActionEmphasis.CONTEXTUAL -> ActionStyle(
        component = ActionComponent.TONAL,
        labelRole = ActionColorRole.ON_SECONDARY_CONTAINER,
        containerRole = ActionColorRole.SECONDARY_CONTAINER,
    )

    ActionEmphasis.TERTIARY -> ActionStyle(
        component = ActionComponent.TEXT,
        labelRole = ActionColorRole.PRIMARY,
        containerRole = ActionColorRole.TRANSPARENT,
    )
}
