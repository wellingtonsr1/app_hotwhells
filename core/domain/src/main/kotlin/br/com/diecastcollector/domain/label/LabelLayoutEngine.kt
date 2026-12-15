package br.com.diecastcollector.domain.label

import kotlin.math.floor
import kotlin.math.roundToInt

/**
 * Motor de layout da folha (spec 023, T015, D-07, FR-4021–FR-4034).
 *
 * Converte a configuração e os itens em páginas A4 medidas em milímetros. A prévia e o PDF
 * consomem a mesma lista de páginas: não existe um segundo cálculo de layout.
 */
public class LabelLayoutEngine(private val encoder: QrEncoder) {

    private data class Grid(val columns: Int, val rows: Int)

    /** Conteúdo do QR do item: só versão, tipo e UUID (FR-4008). */
    public fun payloadFor(item: LabelItem): String = LabelPayloadCodec.format(item.type, item.entityId)

    /** Quantidade de etiquetas por página: a grade que cabe, limitada pelo modelo. */
    public fun perPage(config: LabelSheetConfig, template: LabelTemplate): Int {
        val grid = grid(config)
        return minOf(grid.columns * grid.rows, template.maxPerPage)
    }

    public fun layout(
        config: LabelSheetConfig,
        template: LabelTemplate,
        items: List<LabelItem>,
    ): LabelLayoutOutcome {
        val (paperWidth, paperHeight) = paperSize(config.orientation)
        val margin = config.marginMm.coerceAtLeast(0f)
        val usableWidth = paperWidth - 2 * margin
        val usableHeight = paperHeight - 2 * margin

        if (usableWidth <= 0f || usableHeight <= 0f ||
            config.labelWidthMm <= 0f || config.labelHeightMm <= 0f ||
            config.gapXMm < 0f || config.gapYMm < 0f
        ) {
            return LabelLayoutOutcome.Rejected(listOf(LabelLayoutError.NO_SPACE_FOR_LABEL))
        }

        val errors = mutableListOf<LabelLayoutError>()
        if (config.labelWidthMm > usableWidth) errors += LabelLayoutError.LABEL_WIDER_THAN_CONTENT
        if (config.labelHeightMm > usableHeight) errors += LabelLayoutError.LABEL_TALLER_THAN_CONTENT

        val qrSide = qrSide(config, template)
        if (config.showQr && (qrSide < MIN_QR_MM || qrSide > config.labelWidthMm || qrSide > config.labelHeightMm)) {
            errors += LabelLayoutError.QR_TOO_SMALL
        }
        if (!config.showQr && !config.showCode) errors += LabelLayoutError.NOTHING_VISIBLE

        val expanded = items.flatMap { item -> List(item.copies.coerceAtLeast(0)) { item } }
        if (expanded.size > MAX_LABELS) errors += LabelLayoutError.TOO_MANY_LABELS

        if (errors.isNotEmpty()) {
            val suggestion = if (errors.any {
                    it == LabelLayoutError.LABEL_WIDER_THAN_CONTENT || it == LabelLayoutError.LABEL_TALLER_THAN_CONTENT
                }
            ) {
                LabelSize(
                    widthMm = minOf(config.labelWidthMm, usableWidth),
                    heightMm = minOf(config.labelHeightMm, usableHeight),
                )
            } else {
                null
            }
            return LabelLayoutOutcome.Rejected(errors.distinct(), suggestion)
        }

        val grid = grid(config)
        val perPage = minOf(grid.columns * grid.rows, template.maxPerPage)
        if (perPage <= 0) return LabelLayoutOutcome.Rejected(listOf(LabelLayoutError.NO_SPACE_FOR_LABEL))

        val pages = mutableListOf<LabelPage>()
        expanded.chunked(perPage).forEach { pageItems ->
            pages += LabelPage(
                widthMm = paperWidth,
                heightMm = paperHeight,
                labels = pageItems.mapIndexed { indice, item ->
                    val coluna = indice % grid.columns
                    val linha = indice / grid.columns
                    val xMm = margin + coluna * (config.labelWidthMm + config.gapXMm)
                    val yMm = margin + linha * (config.labelHeightMm + config.gapYMm)
                    place(config, template, item, xMm, yMm, qrSide)
                },
                cutGuides = !config.adhesive,
            )
        }
        return LabelLayoutOutcome.Ready(pages, perPage)
    }

    private fun place(
        config: LabelSheetConfig,
        template: LabelTemplate,
        item: LabelItem,
        xMm: Float,
        yMm: Float,
        qrSideMm: Float,
    ): PlacedLabel {
        val truncations = mutableSetOf<LabelField>()
        val qr = if (config.showQr) {
            val sizePx = (qrSideMm / MM_PER_INCH * PRINT_DPI).roundToInt().coerceAtLeast(1)
            QrBlock(matrix = encoder.encode(payloadFor(item), sizePx), sideMm = qrSideMm)
        } else {
            null
        }

        val code = if (config.showCode) {
            // O código é a identidade da etiqueta: nunca é truncado (FR-4024).
            TextBlock(text = item.code, sizePt = CODE_PT, maxChars = Int.MAX_VALUE, bold = true)
        } else {
            null
        }

        val lines = buildList {
            TEXT_ORDER.filter { it in template.fields }.forEach { field ->
                val texto = when (field) {
                    LabelField.NAME -> item.name
                    LabelField.MANUFACTURER -> item.manufacturer
                    LabelField.SERIES -> item.series
                    LabelField.PATH -> item.path
                    LabelField.TYPE -> item.locationTypeName
                    LabelField.ITEM_COUNT -> item.itemCount?.let { "$it itens" }
                    LabelField.QR, LabelField.CODE -> null
                }
                texto?.takeIf { it.isNotBlank() }?.let { cru ->
                    val limitado = limitar(cru, template.limitFor(field))
                    if (limitado.second) truncations += field
                    add(
                        TextBlock(
                            text = limitado.first,
                            sizePt = if (field == LabelField.NAME) NAME_PT else BODY_PT,
                            maxChars = template.limitFor(field),
                            bold = field == LabelField.NAME,
                        ),
                    )
                }
                if (field == LabelField.ITEM_COUNT) {
                    item.countedAt?.takeIf { it.isNotBlank() }?.let { data ->
                        val limitado = limitar(data, template.limitFor(LabelField.ITEM_COUNT))
                        if (limitado.second) truncations += LabelField.ITEM_COUNT
                        add(TextBlock(limitado.first, BODY_PT, template.limitFor(LabelField.ITEM_COUNT)))
                    }
                }
            }
        }

        return PlacedLabel(
            entityId = item.entityId,
            xMm = xMm,
            yMm = yMm,
            widthMm = config.labelWidthMm,
            heightMm = config.labelHeightMm,
            qr = qr,
            code = code,
            lines = lines,
            truncations = truncations,
        )
    }

    private fun limitar(value: String, maxChars: Int): Pair<String, Boolean> {
        if (value.length <= maxChars) return value to false
        return value.take(maxChars - 1).trimEnd() + "…" to true
    }

    private fun qrSide(config: LabelSheetConfig, template: LabelTemplate): Float =
        config.qrSideMm ?: template.qrSideMm

    private fun grid(config: LabelSheetConfig): Grid =
        Grid(columns = colunas(config), rows = linhas(config))

    private fun colunas(config: LabelSheetConfig): Int =
        espacos(config.marginMm, config.labelWidthMm, config.gapXMm, paperSize(config.orientation).first)

    private fun linhas(config: LabelSheetConfig): Int =
        espacos(config.marginMm, config.labelHeightMm, config.gapYMm, paperSize(config.orientation).second)

    private fun espacos(marginMm: Float, labelMm: Float, gapMm: Float, paperMm: Float): Int {
        val utilisavel = paperMm - 2 * marginMm.coerceAtLeast(0f)
        val passo = labelMm + gapMm.coerceAtLeast(0f)
        if (utilisavel <= 0f || passo <= 0f) return 0
        return floor((utilisavel + gapMm.coerceAtLeast(0f)) / passo + 0.0001f).toInt().coerceAtLeast(0)
    }

    private fun paperSize(orientation: LabelOrientation): Pair<Float, Float> = when (orientation) {
        LabelOrientation.PORTRAIT -> A4_WIDTH_MM to A4_HEIGHT_MM
        LabelOrientation.LANDSCAPE -> A4_HEIGHT_MM to A4_WIDTH_MM
    }

    private companion object {
        const val A4_WIDTH_MM: Float = 210f
        const val A4_HEIGHT_MM: Float = 297f
        const val MIN_QR_MM: Float = 20f
        const val MAX_LABELS: Int = 1_000
        const val MM_PER_INCH: Float = 25.4f
        const val PRINT_DPI: Float = 300f
        const val NAME_PT: Float = 7f
        const val CODE_PT: Float = 8f
        const val BODY_PT: Float = 6f

        val TEXT_ORDER: List<LabelField> = listOf(
            LabelField.NAME,
            LabelField.MANUFACTURER,
            LabelField.SERIES,
            LabelField.PATH,
            LabelField.ITEM_COUNT,
            LabelField.TYPE,
        )
    }
}
