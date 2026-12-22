package br.com.diecastcollector.feature.settings

import com.google.common.truth.Truth.assertThat
import java.time.LocalDateTime
import org.junit.Test

/**
 * A-06 — nome, extensão e MIME do arquivo de diagnóstico exportado nas duas telas.
 */
class DiagnosticsExportTest {

    @Test
    fun `nome sugerido tem data e extensao jsonl`() {
        val name = diagnosticsExportFileName(LocalDateTime.of(2026, 12, 22, 10, 15, 30))

        assertThat(name).isEqualTo("diagnostico-diecast-2026-12-22-101530.jsonl")
        assertThat(name).endsWith(DIAGNOSTICS_EXPORT_SUFFIX)
    }

    @Test
    fun `mime e coerente com jsonl e nao anuncia zip nem json simples`() {
        assertThat(DIAGNOSTICS_EXPORT_MIME).isEqualTo("application/x-ndjson")
        assertThat(DIAGNOSTICS_EXPORT_MIME).isNotEqualTo("application/zip")
        assertThat(DIAGNOSTICS_EXPORT_MIME).isNotEqualTo("application/json")
        assertThat(DIAGNOSTICS_EXPORT_SUFFIX).isEqualTo(".jsonl")
    }
}
