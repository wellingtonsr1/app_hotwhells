package br.com.diecastcollector.feature.labels

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.sp
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.semantics.contentDescription
import kotlin.math.roundToInt
import androidx.compose.ui.semantics.semantics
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
    // Rótulos semânticos para leitores de tela: QR, código e demais campos (T052, NFR-4005).
    val descricao = remember(page) {
        page.labels.joinToString(" | ") { etiqueta ->
            buildList {
                if (etiqueta.qr != null) add("QR")
                etiqueta.code?.let { add("Código ${it.text}") }
                addAll(etiqueta.lines.map { it.text })
            }.joinToString(", ")
        }
    }
    // QR renderizado uma vez por página (T058, NFR-4002): a prévia desenha o bitmap em
    // todo quadro, sem milhares de retângulos por módulo. O PDF continua vetorial.
    val qrBitmaps: List<ImageBitmap?> = remember(page) {
        page.labels.map { etiqueta ->
            val qr = etiqueta.qr ?: return@map null
            val lado = qr.matrix.size
            val pixels = IntArray(lado * lado) { indice ->
                val coluna = indice % lado
                val linha = indice / lado
                if (qr.matrix.isDark(coluna, linha)) {
                    android.graphics.Color.BLACK
                } else {
                    android.graphics.Color.TRANSPARENT
                }
            }
            android.graphics.Bitmap.createBitmap(pixels, lado, lado, android.graphics.Bitmap.Config.ARGB_8888)
                .asImageBitmap()
        }
    }
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(page.widthMm / page.heightMm)
            .semantics { contentDescription = descricao }
            .testTag("labels_paper"),
    ) {
        // Papel: sempre claro, mesmo no tema escuro.
        drawRect(color = Color.White)
        val escala = size.width / page.widthMm

        page.labels.forEachIndexed { indice, etiqueta ->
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
                val bitmap = qrBitmaps[indice]
                val ladoPx = (qr.sideMm * escala).roundToInt()
                if (bitmap != null && ladoPx > 0) {
                    drawImage(
                        image = bitmap,
                        dstOffset = IntOffset(internoX.roundToInt(), internoY.roundToInt()),
                        dstSize = IntSize(ladoPx, ladoPx),
                        filterQuality = FilterQuality.None,
                    )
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
