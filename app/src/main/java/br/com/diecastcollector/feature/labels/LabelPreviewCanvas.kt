package br.com.diecastcollector.feature.labels

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.sp
import androidx.compose.runtime.Composable
import br.com.diecastcollector.domain.label.LabelPage

/**
 * Desenho da página de etiquetas na prévia (T025, FR-4027, FR-4028, FR-4031, D-07).
 *
 * Recebe a página já calculada pelo domínio e só a desenha: não há segundo cálculo de layout.
 * A folha é papel claro, nos dois temas (NFR-4006).
 */
@Composable
public fun LabelPreviewCanvas(
    page: LabelPage,
    modifier: Modifier = Modifier,
) {
    val medidor = rememberTextMeasurer()
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(page.widthMm / page.heightMm)
            .testTag("labels_paper"),
    ) {
        // Papel: sempre claro, mesmo no tema escuro.
        drawRect(color = Color.White)
        val escala = size.width / page.widthMm

        page.labels.forEach { etiqueta ->
            val x = etiqueta.xMm * escala
            val y = etiqueta.yMm * escala
            val largura = etiqueta.widthMm * escala
            val altura = etiqueta.heightMm * escala

            if (page.cutGuides) {
                drawRect(
                    color = Color(0xFFBDBDBD),
                    topLeft = Offset(x, y),
                    size = Size(largura, altura),
                    style = Stroke(width = 1f),
                )
            }

            val internoX = x + PADDING * escala
            val internoY = y + PADDING * escala

            etiqueta.qr?.let { qr ->
                val modulo = qr.sideMm * escala / qr.matrix.size
                for (linha in 0 until qr.matrix.size) {
                    for (coluna in 0 until qr.matrix.size) {
                        if (!qr.matrix.isDark(coluna, linha)) continue
                        drawRect(
                            color = Color.Black,
                            topLeft = Offset(internoX + coluna * modulo, internoY + linha * modulo),
                            size = Size(modulo, modulo),
                        )
                    }
                }
            }

            val deslocamento: Float = etiqueta.qr?.let { (it.sideMm + PADDING) * escala } ?: 0f
            val textoX = internoX + deslocamento
            var textoY = internoY
            val blocos = buildList {
                etiqueta.code?.let { add(it) }
                addAll(etiqueta.lines)
            }
            blocos.forEach { bloco ->
                desenharTexto(
                    medidor = medidor,
                    texto = bloco.text,
                    tamanho = bloco.sizePt * 0.3528f * escala,
                    negrito = bloco.bold,
                    x = textoX,
                    y = textoY,
                )
                textoY += bloco.sizePt * 1.35f * 0.3528f * escala
            }
        }
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.desenharTexto(
    medidor: TextMeasurer,
    texto: String,
    tamanho: Float,
    negrito: Boolean,
    x: Float,
    y: Float,
) {
    val resultado = medidor.measure(
        text = texto,
        style = TextStyle(
            color = Color.Black,
            fontSize = tamanho.coerceAtLeast(1f).toSp(),
            fontWeight = if (negrito) androidx.compose.ui.text.font.FontWeight.Bold else null,
        ),
    )
    drawText(textLayoutResult = resultado, topLeft = Offset(x, y))
}

/** Margem interna da etiqueta, a mesma do PDF (2 mm). */
private const val PADDING: Float = 2f
