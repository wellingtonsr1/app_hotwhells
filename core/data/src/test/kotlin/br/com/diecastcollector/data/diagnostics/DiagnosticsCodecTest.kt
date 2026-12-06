package br.com.diecastcollector.data.diagnostics

import com.google.common.truth.Truth.assertThat
import java.time.Instant
import java.util.UUID
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class DiagnosticsCodecTest {

    @Test
    fun idaEVoltaPreservaCamposPermitidos() {
        val entry = entry()
        val decoded = DiagnosticCodec.decode(DiagnosticCodec.encode(entry))

        assertThat(decoded).isEqualTo(entry)
    }

    @Test
    fun escapaAspasEQuebraDeLinha() {
        val entry = entry().copy(
            message = "linha 1 \"aspas\"\nlinha 2",
            stack = "java.lang.IllegalStateException: x\n\tat A.b(A.kt:1)",
        )
        val encoded = DiagnosticCodec.encode(entry)

        assertThat(encoded).doesNotContain("\n")
        assertThat(DiagnosticCodec.decode(encoded)?.message).isEqualTo("linha 1 \"aspas\" linha 2")
    }

    @Test
    fun linhaTruncadaEJsonInvalidoSaoIgnorados() {
        assertThat(DiagnosticCodec.decode("""{"schemaVersion":1,"eventId":""")).isNull()
        assertThat(DiagnosticCodec.decode("não é json")).isNull()
    }

    @Test
    fun schemaDesconhecidoEhIgnorado() {
        val encoded = DiagnosticCodec.encode(entry()).replace("\"schemaVersion\":1", "\"schemaVersion\":2")
        assertThat(DiagnosticCodec.decode(encoded)).isNull()
    }

    @Test
    fun campoForaDaAllowlistEhRemovidoNaLeitura() {
        val encoded = DiagnosticCodec.encode(entry())
            .replace(
                "\"fields\":{",
                "\"fields\":{\"preco\":\"999999\",\"nota\":\"SENTINELA\",",
            )

        val decoded = DiagnosticCodec.decode(encoded)

        assertThat(decoded).isNotNull()
        assertThat(decoded!!.fields.keys).contains(DiagnosticField.OPERATION)
        assertThat(DiagnosticCodec.encode(decoded)).doesNotContain("SENTINELA")
        assertThat(DiagnosticCodec.encode(decoded)).doesNotContain("999999")
    }

    @Test
    fun mensagemComSegredoEhSanitizadaNaLeitura() {
        val encoded = DiagnosticCodec.encode(
            entry().copy(message = "senha=SEGREDA SENTINELA-NOTA"),
        )

        val decoded = DiagnosticCodec.decode(encoded)

        assertThat(decoded?.message).doesNotContain("SEGREDA")
        assertThat(decoded?.message).doesNotContain("SENTINELA-NOTA")
    }

    private fun entry(): DiagnosticEntry = DiagnosticEntry(
        eventId = UUID.randomUUID().toString(),
        timestamp = Instant.parse("2026-12-05T17:04:11.482Z").toString(),
        level = DiagnosticLevel.ERROR,
        category = DiagnosticCategory.IMPORT,
        origin = DiagnosticOrigin.APP,
        event = DiagnosticEvent.IMPORT_FAILED,
        correlationId = UUID.randomUUID().toString(),
        occurrenceId = UUID.randomUUID().toString(),
        fields = mapOf(
            DiagnosticField.OPERATION to "import",
            DiagnosticField.ERROR_CODE to "E012",
            DiagnosticField.ROW_COUNT to "0",
        ),
        exceptionType = "br.com.diecastcollector.data.importexport.CsvFormatException",
        message = "Limite do pacote excedido",
        stack = "br.com.diecastcollector.data.importexport.CsvFormatException: limite\n\tat A.b(A.kt:1)",
    )
}
