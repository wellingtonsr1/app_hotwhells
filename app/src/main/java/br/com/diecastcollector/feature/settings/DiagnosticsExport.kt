package br.com.diecastcollector.feature.settings

import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

/** MIME do diagnóstico exportado: uma linha JSON por evento (NDJSON). */
internal const val DIAGNOSTICS_EXPORT_MIME: String = "application/x-ndjson"

/** Extensão coerente com o conteúdo JSONL e com o MIME [DIAGNOSTICS_EXPORT_MIME]. */
internal const val DIAGNOSTICS_EXPORT_SUFFIX: String = ".jsonl"

private val EXPORT_FILE_DATE: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd-HHmmss")

/** Nome sugerido do arquivo no seletor de documentos (SAF), igual nas duas telas. */
internal fun diagnosticsExportFileName(now: LocalDateTime = LocalDateTime.now()): String =
    "diagnostico-diecast-${now.format(EXPORT_FILE_DATE)}$DIAGNOSTICS_EXPORT_SUFFIX"
