package br.com.diecastcollector.feature.reports

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.GridOn
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.TableChart
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import br.com.diecastcollector.R
import br.com.diecastcollector.data.importexport.PdfReportSection
import br.com.diecastcollector.data.importexport.PdfReportWriter
import br.com.diecastcollector.data.importexport.ReportFormat
import br.com.diecastcollector.data.importexport.ReportTable
import br.com.diecastcollector.data.importexport.ReportWriters
import br.com.diecastcollector.ui.components.FilterChip
import br.com.diecastcollector.ui.components.FlowChipGroup
import java.time.Instant
import java.util.Date
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Tabela de exportação de um relatório (FR-6282–FR-6284). */
internal data class ExportTable(
    val name: String,
    val headers: List<String>,
    val rows: List<List<String>>,
    val footer: String? = null,
)

/**
 * Conteúdo completo de uma exportação: título, resumo (data, período, filtros, indicadores,
 * ressalvas) e tabelas. O CSV leva o resumo e a tabela principal; PDF e XLSX levam todas.
 */
internal data class ReportExportSpec(
    val title: String,
    val slug: String,
    val summaryLines: List<String>,
    val tables: List<ExportTable>,
)

/** Gera os bytes no formato pedido reutilizando os escritores existentes (FR-6280). */
internal fun buildReportExportBytes(
    spec: ReportExportSpec,
    format: ReportFormat,
    generatedAt: Date,
): ByteArray = when (format) {
    ReportFormat.PDF -> {
        val sections = spec.tables.map { table ->
            PdfReportSection(
                title = table.name,
                headers = table.headers,
                widths = equalWidths(table.headers.size),
                rows = table.rows,
                footer = table.footer,
            )
        }
        PdfReportWriter.writeDocument(
            title = spec.title,
            generatedAt = generatedAt,
            lines = spec.summaryLines,
            sections = sections,
        ).bytes
    }

    ReportFormat.CSV -> {
        val main = spec.tables.firstOrNull() ?: ExportTable("Dados", emptyList(), emptyList())
        val rows = headerLines(spec, generatedAt).map { listOf(it) } + main.rows
        ReportWriters.writeCsv(ReportTable(name = main.name, headers = main.headers, rows = rows))
    }

    ReportFormat.XLSX -> {
        val summaryRows = headerLines(spec, generatedAt).mapIndexed { index, line ->
            listOf((index + 1).toString(), line)
        }
        val summary = ReportTable("Resumo", listOf("Item", "Valor"), summaryRows)
        val tables = spec.tables.map { ReportTable(it.name, it.headers, it.rows) }
        ReportWriters.writeXlsx(listOf(summary) + tables)
    }
}

private fun headerLines(spec: ReportExportSpec, generatedAt: Date): List<String> {
    val stamp = java.text.SimpleDateFormat("dd/MM/yyyy HH:mm", java.util.Locale.getDefault())
        .format(generatedAt)
    return listOf("Relatório: ${spec.title}", "Gerado em: $stamp") + spec.summaryLines
}

private fun equalWidths(count: Int): List<Float> =
    if (count <= 0) emptyList() else List(count) { 1f / count }

@Stable
internal class ReportExportController(
    val format: ReportFormat,
    val busy: Boolean,
    val createdFile: String?,
    val failure: String?,
    val onSelectFormat: (ReportFormat) -> Unit,
    val onLaunch: () -> Unit,
    val onDismiss: () -> Unit,
)

/** Controlador comum de exportação (FR-6280–FR-6288): formato, SAF, progresso e resultado. */
@Composable
internal fun rememberReportExportController(
    specProvider: () -> ReportExportSpec?,
): ReportExportController {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val currentSpec by rememberUpdatedState(specProvider)
    var formatIndex by rememberSaveable { mutableIntStateOf(0) }
    val format = ReportFormat.entries[formatIndex]
    var busy by remember { mutableStateOf(false) }
    var created by remember { mutableStateOf<String?>(null) }
    var failure by remember { mutableStateOf<String?>(null) }

    fun generate(uri: Uri, selected: ReportFormat) {
        if (busy) return
        busy = true
        created = null
        failure = null
        val spec = currentSpec()
        if (spec == null) {
            busy = false
            failure = context.getString(R.string.report_export_disabled)
            return
        }
        scope.launch {
            val outcome = runCatching {
                withContext(Dispatchers.IO) {
                    val bytes = buildReportExportBytes(spec, selected, Date())
                    val stream = context.contentResolver.openOutputStream(uri)
                        ?: throw IllegalStateException(context.getString(R.string.report_export_open_error))
                    stream.use { it.write(bytes) }
                    ReportWriters.fileName(spec.slug, selected, Instant.now())
                }
            }
            outcome.fold(
                onSuccess = { created = it },
                onFailure = { failure = it.message ?: it.javaClass.simpleName },
            )
            busy = false
        }
    }

    val pdfLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument(ReportFormat.PDF.mimeType),
    ) { uri -> uri?.let { generate(it, ReportFormat.PDF) } }
    val csvLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument(ReportFormat.CSV.mimeType),
    ) { uri -> uri?.let { generate(it, ReportFormat.CSV) } }
    val xlsxLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument(ReportFormat.XLSX.mimeType),
    ) { uri -> uri?.let { generate(it, ReportFormat.XLSX) } }

    return ReportExportController(
        format = format,
        busy = busy,
        createdFile = created,
        failure = failure,
        onSelectFormat = { selected -> formatIndex = selected.ordinal },
        onLaunch = {
            val spec = currentSpec() ?: return@ReportExportController
            val name = ReportWriters.fileName(spec.slug, format, Instant.now())
            when (format) {
                ReportFormat.PDF -> pdfLauncher.launch(name)
                ReportFormat.CSV -> csvLauncher.launch(name)
                ReportFormat.XLSX -> xlsxLauncher.launch(name)
            }
        },
        onDismiss = {
            created = null
            failure = null
        },
    )
}

/** Seção de exportação reutilizada pelos seis relatórios (FR-6203, FR-6280). */
@Composable
internal fun ReportExportPanel(
    controller: ReportExportController,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    testTag: String = "report-export",
    compactFormatLabel: String? = null,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (compactFormatLabel == null) {
            ReportSectionTitle(stringResource(R.string.report_export_title))
            Text(
                text = stringResource(R.string.reports_format_label),
                style = MaterialTheme.typography.labelLarge,
            )
            FlowChipGroup {
                ReportFormat.entries.forEach { option ->
                    FilterChip(
                        selected = controller.format == option,
                        onClick = { controller.onSelectFormat(option) },
                        label = { Text(formatLabel(option)) },
                        enabled = !controller.busy,
                    )
                }
            }
        } else if (LocalConfiguration.current.fontScale >= 1.3f) {
            // Fonte grande: rótulo em linha própria para não espremer o texto nem estourar a barra.
            Text(
                text = compactFormatLabel,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            FlowChipGroup {
                ReportFormat.entries.forEach { option ->
                    FilterChip(
                        selected = controller.format == option,
                        onClick = { controller.onSelectFormat(option) },
                        label = { Text(formatLabel(option)) },
                        enabled = !controller.busy,
                    )
                }
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = compactFormatLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ReportFormat.entries.forEach { option ->
                        FilterChip(
                            selected = controller.format == option,
                            onClick = { controller.onSelectFormat(option) },
                            label = { Text(formatLabel(option)) },
                            enabled = !controller.busy,
                        )
                    }
                }
            }
        }
        Button(
            onClick = controller.onLaunch,
            enabled = enabled && !controller.busy,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .testTag(testTag),
        ) {
            Text(stringResource(R.string.report_export))
        }
        if (!enabled) {
            Text(
                text = stringResource(R.string.report_export_disabled),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (controller.busy) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CircularProgressIndicator(modifier = Modifier.padding(4.dp))
                Text(stringResource(R.string.reports_busy))
            }
        }
        controller.createdFile?.let { file ->
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = stringResource(R.string.reports_created_title),
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Text(stringResource(R.string.reports_created_file, file))
                    TextButton(onClick = controller.onDismiss) {
                        Text(stringResource(R.string.reports_dismiss))
                    }
                }
            }
        }
        controller.failure?.let { detail ->
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = stringResource(R.string.reports_error_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.error,
                    )
                    if (detail.isNotBlank()) {
                        Text(
                            text = detail,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    TextButton(onClick = controller.onDismiss) {
                        Text(stringResource(R.string.reports_dismiss))
                    }
                }
            }
        }
    }
}

/**
 * Barra inferior compacta de exportação: só o botão «Exportar relatório». Ao tocar, abre um
 * `ModalBottomSheet` com os formatos PDF/CSV/XLSX e «Continuar exportação».
 */
@Composable
internal fun ReportExportBottomBar(
    controller: ReportExportController,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    testTag: String = "report-export",
    sheetTestTag: String = "report-export-sheet",
    closeTag: String = "report-export-sheet-close",
    optionTag: (ReportFormat) -> String = { "report-export-format-${it.name}" },
    confirmTag: String = "report-export-confirm",
) {
    var sheetOpen by remember { mutableStateOf(false) }
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Button(
            onClick = { sheetOpen = true },
            enabled = enabled && !controller.busy,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .testTag(testTag),
        ) {
            Text(stringResource(R.string.report_export))
        }
        ExportFeedback(controller = controller, enabled = enabled)
    }
    if (sheetOpen) {
        ExportFormatSheet(
            controller = controller,
            enabled = enabled,
            sheetTestTag = sheetTestTag,
            closeTag = closeTag,
            optionTag = optionTag,
            confirmTag = confirmTag,
            onDismiss = { sheetOpen = false },
            onConfirm = {
                sheetOpen = false
                controller.onLaunch()
            },
        )
    }
}

@Composable
private fun ExportFeedback(
    controller: ReportExportController,
    enabled: Boolean,
) {
    if (!enabled) {
        Text(
            text = stringResource(R.string.report_export_disabled),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    if (controller.busy) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CircularProgressIndicator(modifier = Modifier.padding(4.dp))
            Text(stringResource(R.string.reports_busy))
        }
    }
    controller.createdFile?.let { file ->
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = stringResource(R.string.reports_created_title),
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(stringResource(R.string.reports_created_file, file))
                TextButton(onClick = controller.onDismiss) {
                    Text(stringResource(R.string.reports_dismiss))
                }
            }
        }
    }
    controller.failure?.let { detail ->
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = stringResource(R.string.reports_error_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.error,
                )
                if (detail.isNotBlank()) {
                    Text(
                        text = detail,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                TextButton(onClick = controller.onDismiss) {
                    Text(stringResource(R.string.reports_dismiss))
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ExportFormatSheet(
    controller: ReportExportController,
    enabled: Boolean,
    sheetTestTag: String,
    closeTag: String,
    optionTag: (ReportFormat) -> String,
    confirmTag: String,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp)
                .testTag(sheetTestTag),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.report_export),
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.weight(1f),
                )
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag(closeTag),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = stringResource(R.string.report_export_close),
                    )
                }
            }
            Text(
                text = stringResource(R.string.report_export_sheet_hint),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            ReportFormat.entries.forEach { option ->
                val selected = controller.format == option
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp)
                        .selectable(
                            selected = selected,
                            enabled = !controller.busy,
                            role = Role.RadioButton,
                            onClick = { controller.onSelectFormat(option) },
                        )
                        .testTag(optionTag(option)),
                    border = BorderStroke(
                        width = if (selected) 2.dp else 1.dp,
                        color = if (selected) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.outlineVariant
                        },
                    ),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = formatIcon(option),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(24.dp),
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Text(
                                text = formatLabel(option),
                                style = MaterialTheme.typography.titleMedium,
                            )
                            Text(
                                text = formatDescription(option),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        RadioButton(
                            selected = selected,
                            onClick = null,
                            enabled = !controller.busy,
                        )
                    }
                }
            }
            Button(
                onClick = onConfirm,
                enabled = enabled && !controller.busy,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag(confirmTag),
            ) {
                Text(stringResource(R.string.report_export_continue))
            }
        }
    }
}

private fun formatIcon(format: ReportFormat): ImageVector = when (format) {
    ReportFormat.PDF -> Icons.Outlined.PictureAsPdf
    ReportFormat.CSV -> Icons.Outlined.TableChart
    ReportFormat.XLSX -> Icons.Outlined.GridOn
}

@Composable
private fun formatDescription(format: ReportFormat): String = stringResource(
    when (format) {
        ReportFormat.PDF -> R.string.report_export_format_pdf_desc
        ReportFormat.CSV -> R.string.report_export_format_csv_desc
        ReportFormat.XLSX -> R.string.report_export_format_xlsx_desc
    },
)

@Composable
private fun formatLabel(format: ReportFormat): String = stringResource(
    when (format) {
        ReportFormat.PDF -> R.string.reports_format_pdf
        ReportFormat.CSV -> R.string.reports_format_csv
        ReportFormat.XLSX -> R.string.reports_format_xlsx
    },
)
