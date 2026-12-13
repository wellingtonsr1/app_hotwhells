package br.com.diecastcollector.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.indication
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

/** Resolve o papel de cor no esquema do tema atual (NFR-402). */
public fun resolveActionColor(role: ActionColorRole, scheme: ColorScheme): Color = when (role) {
    ActionColorRole.PRIMARY -> scheme.primary
    ActionColorRole.ON_PRIMARY -> scheme.onPrimary
    ActionColorRole.SECONDARY_CONTAINER -> scheme.secondaryContainer
    ActionColorRole.ON_SECONDARY_CONTAINER -> scheme.onSecondaryContainer
    ActionColorRole.ON_SURFACE -> scheme.onSurface
    ActionColorRole.ERROR -> scheme.error
    ActionColorRole.TRANSPARENT -> Color.Transparent
}

/**
 * Botão único do aplicativo (SPEC 022, contrato §7).
 *
 * Repassa `onClick` e `enabled` sem alteração (FR-4027) e escolhe o componente e as cores
 * pela categoria da ação (FR-4001). Nunca cria cor: só usa papéis do tema.
 *
 * Com `loading = true` a ação fica desabilitada e mostra o andamento, o que impede o toque
 * repetido (FR-4017). Com ícone e sem rótulo, a descrição é obrigatória (FR-4011).
 *
 * [presentation] escolhe o padrão de compactação (seção 16, FR-4042). O compacto é uma
 * cápsula de 36 dp de altura visível, com largura do rótulo, dentro de uma área de toque de
 * 48 dp. O convencional é o botão do Material 3, de ação principal de tela.
 */
@Composable
public fun AppActionButton(
    label: String,
    emphasis: ActionEmphasis,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    loading: Boolean = false,
    icon: ImageVector? = null,
    contentDescription: String? = null,
    presentation: ActionPresentation = ActionPresentation.CONVENTIONAL,
) {
    val style = resolveActionStyle(emphasis)
    val scheme = MaterialTheme.colorScheme
    val labelColor = resolveActionColor(style.labelRole, scheme)
    val containerColor = resolveActionColor(style.containerRole, scheme)
    val interactive = enabled && !loading
    val compact = presentation == ActionPresentation.COMPACT

    require(loading || label.isNotBlank() || !contentDescription.isNullOrBlank()) {
        "AppActionButton sem rótulo exige contentDescription (FR-4011)"
    }

    if (compact) {
        CompactAction(
            onClick = onClick,
            modifier = modifier,
            interactive = interactive,
            containerColor = containerColor,
            contentColor = labelColor,
            // Só a categoria de contorno desenha borda. A tonal já tem preenchimento; com
            // borda ela ficava igual à de contorno quando o fundo é próximo da superfície.
            bordered = style.component == ActionComponent.OUTLINED,
            contentDescription = contentDescription,
        ) {
            ActionLabel(label, loading, icon, contentDescription)
        }
        return
    }

    // Área de toque de 48 dp, medida no próprio botão (FR-4019, FR-4040): o mínimo de
    // interação do Material reserva 48 dp na árvore, mas desenha 40 dp. Com `heightIn` a
    // altura visível também passa de 40 para 48 dp.
    val base = modifier
        .heightIn(min = AppActionDefaults.MinHeight)
        .minimumInteractiveComponentSize()
        .let { if (contentDescription != null) it.semantics { this.contentDescription = contentDescription } else it }

    val body: @Composable RowScope.() -> Unit = { ActionLabel(label, loading, icon, contentDescription) }

    when (style.component) {
        ActionComponent.FILLED -> Button(
            onClick = onClick,
            modifier = base,
            enabled = interactive,
            colors = ButtonDefaults.buttonColors(
                containerColor = containerColor,
                contentColor = labelColor,
            ),
            content = body,
        )

        ActionComponent.OUTLINED -> OutlinedButton(
            onClick = onClick,
            modifier = base,
            enabled = interactive,
            border = BorderStroke(1.dp, labelColor),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = labelColor),
            content = body,
        )

        ActionComponent.TONAL -> FilledTonalButton(
            onClick = onClick,
            modifier = base,
            enabled = interactive,
            colors = ButtonDefaults.filledTonalButtonColors(
                containerColor = containerColor,
                contentColor = labelColor,
            ),
            content = body,
        )

        ActionComponent.TEXT -> TextButton(
            onClick = onClick,
            modifier = base,
            enabled = interactive,
            colors = ButtonDefaults.textButtonColors(contentColor = labelColor),
            content = body,
        )
    }
}

/**
 * Cápsula compacta da seção 16 (FR-4043, FR-4049).
 *
 * A área de toque é o `Box` externo, de 48 × 48 dp (FR-4019). A cápsula desenhada é menor:
 * [AppActionDefaults.CompactVisibleHeight] de altura e o padding horizontal do padrão, o que
 * dá o botão estreito da imagem aprovada. O toque fora da cápsula também aciona a ação, e o
 * ondulado da interação fica preso ao desenho da cápsula.
 */
@Composable
private fun CompactAction(
    onClick: () -> Unit,
    modifier: Modifier,
    interactive: Boolean,
    containerColor: Color,
    contentColor: Color,
    bordered: Boolean,
    contentDescription: String?,
    content: @Composable RowScope.() -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val indication = LocalIndication.current
    val labelColor = if (interactive) contentColor else contentColor.copy(alpha = 0.38f)
    val fillColor = when {
        !interactive -> containerColor.copy(alpha = 0.12f)
        else -> containerColor
    }

    Box(
        modifier = modifier
            .heightIn(min = AppActionDefaults.TouchTarget)
            .widthIn(min = AppActionDefaults.TouchTarget)
            .clickable(
                interactionSource = interaction,
                indication = null,
                enabled = interactive,
                role = Role.Button,
                onClick = onClick,
            )
            .let {
                if (contentDescription != null) {
                    it.semantics { this.contentDescription = contentDescription }
                } else {
                    it
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            shape = CircleShape,
            color = fillColor,
            contentColor = labelColor,
            border = if (bordered) {
                BorderStroke(1.dp, SolidColor(labelColor))
            } else {
                null
            },
            modifier = Modifier.indication(interaction, indication),
        ) {
            CompositionLocalProvider(LocalContentColor provides labelColor) {
                Row(
                    modifier = Modifier
                        .heightIn(min = AppActionDefaults.CompactVisibleHeight)
                        .padding(
                            horizontal = AppActionDefaults.CompactHorizontalPadding,
                            vertical = AppActionDefaults.CompactVerticalPadding,
                        ),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                    content = content,
                )
            }
        }
    }
}

/** Ícone e rótulo. O rótulo fica em uma linha e nenhuma palavra é dividida (FR-4045). */
@Composable
private fun RowScope.ActionLabel(
    label: String,
    loading: Boolean,
    icon: ImageVector?,
    contentDescription: String?,
) {
    if (loading) {
        CircularProgressIndicator(
            modifier = Modifier.size(16.dp),
            strokeWidth = 2.dp,
            color = LocalContentColor.current,
        )
        Spacer(Modifier.size(8.dp))
    } else if (icon != null) {
        Icon(
            imageVector = icon,
            contentDescription = if (label.isBlank()) contentDescription else null,
            modifier = Modifier.size(18.dp),
        )
        Spacer(Modifier.size(8.dp))
    }
    if (label.isNotBlank()) {
        Text(text = label, maxLines = 1, softWrap = false)
    }
}
