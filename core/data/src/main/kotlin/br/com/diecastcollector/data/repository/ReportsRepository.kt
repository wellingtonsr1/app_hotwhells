package br.com.diecastcollector.data.repository

import br.com.diecastcollector.data.db.AppDatabase
import br.com.diecastcollector.data.db.dao.InventoryReportRow
import br.com.diecastcollector.data.importexport.PdfReportRow
import br.com.diecastcollector.data.importexport.PdfReportSection
import br.com.diecastcollector.data.importexport.PdfReportWriter
import br.com.diecastcollector.data.importexport.ReportFormat
import br.com.diecastcollector.data.importexport.ReportTable
import br.com.diecastcollector.data.importexport.ReportWriters
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Relatório gerado, pronto para ser gravado no destino escolhido (SAF). */
public data class InventoryReport(
    val bytes: ByteArray,
    val format: ReportFormat,
    val fileName: String,
    val totalExemplares: Int,
    val pageCount: Int = 0,
)

/**
 * Fonte de dados dos relatórios (T118/T116).
 *
 * Lê o inventário já agregado pelo banco e monta o arquivo no formato pedido — PDF, CSV ou
 * XLSX (FR-124–FR-126). Fica em `core:data` porque é o único módulo que conhece Room e os
 * escritores; a tela só pede os bytes e o nome sugerido.
 */
@Singleton
public class ReportsRepository @Inject constructor(
    private val database: AppDatabase,
) {

    /** Linhas do inventário: exemplares possuídos com modelo, cor da variante e fotos. */
    public suspend fun inventoryRows(): List<InventoryReportRow> =
        withContext(Dispatchers.IO) { database.exemplarDao().inventoryReportRows() }

    /**
     * Gera o inventário no formato pedido. O total devolvido é o mesmo que o painel usa
     * (SC-007) e o nome do arquivo carrega tipo e data (FR-131). Dados ausentes aparecem
     * como "não informado", nunca como zero (FR-129).
     */
    public suspend fun buildInventoryReport(
        format: ReportFormat,
        generatedAt: Date = Date(),
    ): InventoryReport = withContext(Dispatchers.IO) {
        val rows = database.exemplarDao().inventoryReportRows()
        val fileName = ReportWriters.fileName(
            reportSlug = "colecao-inventario",
            format = format,
            generatedAt = generatedAt.toInstant(),
        )

        when (format) {
            ReportFormat.PDF -> {
                val pdf = PdfReportWriter.write(
                    rows.map { row ->
                        PdfReportRow(
                            internalCode = row.internalCode,
                            model = row.modelName,
                            variant = row.variantLabel ?: NOT_INFORMED,
                            condition = row.condition,
                            photos = row.photoCount,
                        )
                    },
                    generatedAt = generatedAt,
                    // Spec 021, contrato §4.2: resumo, por variante e pendentes em páginas
                    // próprias, depois do inventário.
                    sections = raritySections(),
                )
                InventoryReport(
                    bytes = pdf.bytes,
                    format = format,
                    fileName = fileName,
                    totalExemplares = pdf.totalExemplares,
                    pageCount = pdf.pageCount,
                )
            }

            ReportFormat.CSV -> {
                val table = inventoryTable(rows)
                InventoryReport(
                    bytes = ReportWriters.writeCsv(table),
                    format = format,
                    fileName = fileName,
                    totalExemplares = rows.size,
                )
            }

            ReportFormat.XLSX -> {
                // FR-3086–FR-3088: o recorte de raridades entra como planilha adicional,
                // com contagem distinta por tipo e a lista de pendentes.
                val tables = listOf(inventoryTable(rows)) + rarityTables()
                InventoryReport(
                    bytes = ReportWriters.writeXlsx(tables),
                    format = format,
                    fileName = fileName,
                    totalExemplares = rows.size,
                )
            }
        }
    }

    /**
     * Recorte de raridades já como texto, montado uma vez por relatório e usado tanto nas
     * planilhas quanto nas seções do PDF (contrato §4.2).
     */
    private data class RarityRows(
        val summary: List<List<String>>,
        val byVariant: List<List<String>>,
        val pending: List<List<String>>,
    )

    private suspend fun rarityRows(): RarityRows {
        val dao = database.rarityDao()
        return RarityRows(
            summary = dao.reportCounts().map { row ->
                listOf(
                    row.typeName,
                    familyLabel(row.family),
                    row.variantCount.toString(),
                    row.exemplarCount.toString(),
                )
            },
            byVariant = dao.reportByVariant().map { row ->
                listOf(
                    row.modelName,
                    row.variantLabel.ifEmpty { NOT_INFORMED },
                    row.manufacturerName,
                    row.typeCodes,
                    statusLabel(row.strongestStatus),
                    row.primarySource.orEmpty(),
                )
            },
            pending = dao.reportPending().map { row ->
                listOf(
                    row.variantLabel,
                    row.typeName,
                    statusLabel(row.status),
                    formatDate(row.updatedAt),
                )
            },
        )
    }

    /** Planilhas do XLSX: resumo por tipo, por variante e pendências. */
    private suspend fun rarityTables(): List<ReportTable> {
        val data = rarityRows()
        return listOf(
            ReportTable("Raridades", RESUMO_HEADERS, data.summary),
            ReportTable("Por variante", POR_VARIANTE_HEADERS, data.byVariant),
            ReportTable("Pendentes", PENDENTES_HEADERS, data.pending),
        )
    }

    /** Mesmas três tabelas como páginas do PDF; só o resumo tem rodapé de contagem. */
    private suspend fun raritySections(): List<PdfReportSection> {
        val data = rarityRows()
        return listOf(
            PdfReportSection(
                title = "Raridades - resumo",
                headers = RESUMO_HEADERS,
                widths = listOf(0.40f, 0.24f, 0.18f, 0.18f),
                rows = data.summary,
                footer = "Cada variante é contada uma vez por tipo; os totais gerais não somam tipos.",
            ),
            PdfReportSection(
                title = "Raridades - por variante",
                headers = POR_VARIANTE_HEADERS,
                widths = listOf(0.22f, 0.12f, 0.14f, 0.13f, 0.12f, 0.27f),
                rows = data.byVariant,
            ),
            PdfReportSection(
                title = "Raridades - pendentes",
                headers = PENDENTES_HEADERS,
                widths = listOf(0.40f, 0.24f, 0.18f, 0.18f),
                rows = data.pending,
            ),
        )
    }

    private fun formatDate(time: Long): String =
        SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(Date(time))

    private fun inventoryTable(rows: List<InventoryReportRow>): ReportTable = ReportTable(
        name = "Inventário",
        // Decisão D-10 (spec 021, contrato §4.1): o CSV do inventário volta sem edição, então
        // os cabeçalhos usam os nomes que o importador reconhece e incluem `fabricante`.
        headers = listOf(
            "codigo_interno", "modelo", "fabricante", "variante", "condicao",
            "raridades", "raridade_situacao", "raridade_fonte", "error_cars",
        ),
        rows = rows.map { row ->
            listOf(
                row.internalCode,
                row.modelName,
                row.manufacturerName,
                row.variantLabel ?: NOT_INFORMED,
                row.condition,
                row.rarities.orEmpty(),
                statusLabel(row.rarityStatus),
                row.raritySource.orEmpty(),
                row.errorCars.orEmpty(),
            )
        },
    )

    /** Família com o mesmo rótulo em pt-BR das telas (`rarity_family_*` do app). */
    private fun familyLabel(family: String): String = when (family) {
        "TREASURE_HUNT" -> "Busca de tesouro"
        "CHASE_SPECIAL" -> "Chase e especiais"
        "VARIANT" -> "Variantes"
        "OTHER" -> "Outras"
        else -> family
    }

    /** Situação no vocabulário do importador (`confirmada`, `informada`...). */
    private fun statusLabel(status: String?): String = when (status) {
        "CONFIRMED" -> "confirmada"
        "REPORTED" -> "informada"
        "PENDING" -> "pendente"
        "DISPUTED" -> "contestada"
        else -> ""
    }

    private companion object {
        const val NOT_INFORMED = "não informado"
        val RESUMO_HEADERS = listOf("Tipo", "Família", "Variantes", "Exemplares")
        val POR_VARIANTE_HEADERS =
            listOf("Modelo", "Variante", "Fabricante", "Tipos", "Situação", "Fonte")
        val PENDENTES_HEADERS = listOf("Variante", "Tipo", "Situação", "Atualização")
    }
}
